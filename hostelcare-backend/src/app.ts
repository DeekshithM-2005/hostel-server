import express, { Application } from 'express';
import helmet from 'helmet';
import cors from 'cors';
import hpp from 'hpp';
import { env } from './config';
import { globalErrorHandler } from './middleware/errorHandler';
import { healthRouter } from './modules/health/health.routes';
import { authRouter } from './modules/auth/auth.routes';
import {
  hostelsRouter,
  blockRouter,
  roomRouter,
  allocationRouter,
} from './modules/hostels/hostels.routes';
import { usersRouter } from './modules/users/users.routes';
import { complaintsRouter } from './modules/complaints/complaints.routes';
import { messRouter } from './modules/mess/mess.routes';
import { notificationsRouter } from './modules/notifications/notifications.routes';
import { uploadsRouter } from './modules/uploads/uploads.routes';
import { adminRouter } from './modules/admin/admin.routes';
import { docsRouter } from './docs/swagger.routes';
import { requestIdMiddleware } from './middleware/requestId';
import { requestLoggerMiddleware } from './middleware/requestLogger';
import { globalRateLimiter } from './middleware/rateLimiter';
import { logger } from './utils/logger';
import { BODY_LIMIT } from './shared/constants';

/**
 * Create and configure the Express application.
 * Middleware order matters — security first, then parsing, then routes.
 */
export function createApp(): Application {
  const app = express();

  // ── 1. Request ID Tracking (Correlates logs, errors, and traces) ──
  app.use(requestIdMiddleware);

  // ── 2. Request Logger (Winston with Request-ID and duration) ──
  app.use(requestLoggerMiddleware);

  // ── 3. Trust proxy (for rate limiting behind Nginx / LB) ──
  app.set('trust proxy', 1);

  // ── 4. Security headers ──
  app.use(
    helmet({
      contentSecurityPolicy: {
        directives: {
          defaultSrc: ["'self'"],
          scriptSrc: ["'self'"],
          styleSrc: ["'self'"],
          imgSrc: ["'self'", 'data:'],
          connectSrc: ["'self'"],
          fontSrc: ["'self'"],
          objectSrc: ["'none'"],
          frameSrc: ["'none'"],
        },
      },
      hsts: {
        maxAge: 31536000, // 1 year
        includeSubDomains: true,
        preload: true,
      },
      referrerPolicy: { policy: 'strict-origin-when-cross-origin' },
    }),
  );

  // ── 3. CORS (strict origin, supports comma-separated origins) ──
  const allowedOrigins = env.CORS_ORIGIN.split(',')
    .map((o) => o.trim())
    .filter(Boolean);

  app.use(
    cors({
      origin: allowedOrigins.length === 1 ? allowedOrigins[0] : allowedOrigins,
      methods: ['GET', 'POST', 'PUT', 'PATCH', 'DELETE', 'OPTIONS'],
      allowedHeaders: ['Content-Type', 'Authorization', 'X-Request-Id'],
      exposedHeaders: ['Retry-After', 'X-Request-Id'],
      credentials: true,
      maxAge: 600, // 10 min preflight cache
    }),
  );

  // ── 4. HTTP parameter pollution ──
  app.use(hpp());

  // ── 5. Body parsing with size limit ──
  app.use(express.json({ limit: BODY_LIMIT }));
  app.use(express.urlencoded({ extended: false, limit: BODY_LIMIT }));

  // ── 6. Request logging (development) ──
  if (env.NODE_ENV === 'development') {
    app.use((req, _res, next) => {
      logger.debug({ method: req.method, url: req.url }, 'Incoming request');
      next();
    });
  }

  // ── 7. Global rate limiter ──
  app.use(globalRateLimiter);

  // ── 8. API routes ──
  const apiBase = `/api/${env.API_VERSION}`;

  app.use(`${apiBase}/health`, healthRouter);
  app.use(`${apiBase}/auth`, authRouter);
  app.use(`${apiBase}/hostels`, hostelsRouter);
  app.use(`${apiBase}/blocks`, blockRouter);
  app.use(`${apiBase}/rooms`, roomRouter);
  app.use(`${apiBase}/allocations`, allocationRouter);
  app.use(`${apiBase}/users`, usersRouter);
  app.use(`${apiBase}/complaints`, complaintsRouter);
  app.use(`${apiBase}/mess`, messRouter);
  app.use(`${apiBase}/notifications`, notificationsRouter);
  app.use(`${apiBase}/uploads`, uploadsRouter);
  app.use(`${apiBase}/admin`, adminRouter);

  // ── Swagger UI Documentation ──
  app.use('/docs', docsRouter);
  app.use(`${apiBase}/docs`, docsRouter);

  // ── 404 handler for unknown routes ──
  app.use((_req, res) => {
    res.status(404).json({
      success: false,
      message: 'Route not found',
      code: 'ROUTE_NOT_FOUND',
    });
  });

  // ── 9. Global error handler (must be last) ──
  app.use(globalErrorHandler);

  return app;
}
