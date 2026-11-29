import { Request, Response, NextFunction } from 'express';
import { ZodError } from 'zod';
import { AppError, TooManyRequestsError, ValidationError } from '../shared/errors';
import { sendError } from '../shared/response';
import { logger } from '../utils/logger';
import { env } from '../config';

/**
 * Global error handler — must be the LAST middleware registered.
 *
 * Rules:
 * - Operational errors → structured JSON with correct status code.
 * - Zod validation errors → 422 with field-level details.
 * - Unknown errors → generic 500, stack hidden in production.
 * - NEVER expose internal details, stack traces, or DB errors to the client.
 */
export function globalErrorHandler(
  err: Error,
  _req: Request,
  res: Response,
  _next: NextFunction,
): void {
  // ── Zod validation errors ──
  if (err instanceof ZodError) {
    const fieldErrors: Record<string, string[]> = {};
    for (const issue of err.issues) {
      const path = issue.path.join('.') || '_root';
      if (!fieldErrors[path]) fieldErrors[path] = [];
      fieldErrors[path].push(issue.message);
    }
    sendError(res, 422, 'Validation failed', 'VALIDATION_ERROR', fieldErrors);
    return;
  }

  // ── Custom validation error ──
  if (err instanceof ValidationError) {
    sendError(res, 422, err.message, err.code, err.errors);
    return;
  }

  // ── Rate limit error (include Retry-After header) ──
  if (err instanceof TooManyRequestsError) {
    res.setHeader('Retry-After', String(err.retryAfter));
    sendError(res, 429, err.message, err.code);
    return;
  }

  // ── Body parser / payload too large errors ──
  const anyErr = err as unknown as Record<string, unknown>;
  if (anyErr.type === 'entity.too.large' || anyErr.status === 413) {
    sendError(res, 413, 'Payload too large: request body exceeds 100kb limit', 'PAYLOAD_TOO_LARGE');
    return;
  }

  // ── Known operational errors ──
  if (err instanceof AppError && err.isOperational) {
    sendError(res, err.statusCode, err.message, err.code);
    return;
  }

  // ── Unknown / programmer errors ──
  logger.error(
    {
      err,
      stack: err.stack,
      message: err.message,
    },
    'Unhandled error',
  );

  const message = env.NODE_ENV === 'production' ? 'An unexpected error occurred' : err.message;

  sendError(res, 500, message, 'INTERNAL_ERROR');
}
