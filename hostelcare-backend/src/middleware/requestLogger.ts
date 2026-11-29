import { Request, Response, NextFunction } from 'express';
import { winstonLogger } from '../utils/winstonLogger';

export function requestLoggerMiddleware(req: Request, res: Response, next: NextFunction): void {
  const start = Date.now();

  res.on('finish', () => {
    const duration = Date.now() - start;
    const ip = req.headers['x-forwarded-for'] || req.socket.remoteAddress || '127.0.0.1';

    const logData = {
      requestId: req.id,
      method: req.method,
      url: req.originalUrl || req.url,
      statusCode: res.statusCode,
      durationMs: duration,
      ip: String(ip),
    };

    if (res.statusCode >= 500) {
      winstonLogger.error('Request completed with server error', logData);
    } else if (res.statusCode >= 400) {
      winstonLogger.warn('Request completed with client error', logData);
    } else {
      winstonLogger.info('Request completed', logData);
    }
  });

  next();
}
