import winston from 'winston';
import { env } from '../config';

const SENSITIVE_KEYS = new Set([
  'password',
  'passwordhash',
  'password_hash',
  'token',
  'accesstoken',
  'refreshtoken',
  'authorization',
  'otp',
  'otphash',
  'otp_hash',
]);

/**
 * Custom Winston formatter to redact sensitive fields and PII.
 */
const redactSensitive = winston.format((info) => {
  const sanitize = (obj: unknown): unknown => {
    if (!obj || typeof obj !== 'object') return obj;
    if (Array.isArray(obj)) return obj.map(sanitize);

    const result: Record<string, unknown> = {};
    for (const [key, val] of Object.entries(obj as Record<string, unknown>)) {
      if (SENSITIVE_KEYS.has(key.toLowerCase())) {
        result[key] = '[REDACTED]';
      } else if (typeof val === 'object' && val !== null) {
        result[key] = sanitize(val);
      } else {
        result[key] = val;
      }
    }
    return result;
  };

  return sanitize(info) as winston.Logform.TransformableInfo;
});

export const winstonLogger = winston.createLogger({
  level: env.NODE_ENV === 'production' ? 'info' : 'debug',
  format: winston.format.combine(
    winston.format.timestamp({ format: 'YYYY-MM-DD HH:mm:ss.SSS' }),
    winston.format.errors({ stack: true }),
    redactSensitive(),
    winston.format.printf(({ timestamp, level, message, requestId, ...meta }) => {
      const reqIdStr = requestId ? ` [${requestId}]` : '';
      const metaStr = Object.keys(meta).length ? ` ${JSON.stringify(meta)}` : '';
      return `${timestamp} [${level.toUpperCase()}]${reqIdStr}: ${message}${metaStr}`;
    }),
  ),
  transports: [
    new winston.transports.Console({
      silent: env.NODE_ENV === 'test', // Silent during Jest test runs
    }),
  ],
});
