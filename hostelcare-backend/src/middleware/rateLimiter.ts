import { Request, Response, NextFunction } from 'express';
import { isRedisReady, redis } from '../config/redis';
import { RATE_LIMITS } from '../shared/constants';
import { TooManyRequestsError } from '../shared/errors';
import { logger } from '../utils/logger';

interface RateLimitOptions {
  windowMs: number;
  max: number;
  keyGenerator?: (req: Request) => string;
  enableSlowDown?: boolean;
}

// In-memory fallback if Redis is offline (e.g. unit tests or local setup without Redis)
const memoryStore = new Map<string, { count: number; resetAt: number }>();
const banMemoryStore = new Map<string, number>();

/**
 * Clean expired keys from memory fallback store periodically.
 */
setInterval(() => {
  const now = Date.now();
  for (const [key, value] of memoryStore.entries()) {
    if (now > value.resetAt) memoryStore.delete(key);
  }
  for (const [ip, unbanAt] of banMemoryStore.entries()) {
    if (now > unbanAt) banMemoryStore.delete(ip);
  }
}, 60000).unref();

function getClientIp(req: Request): string {
  const forwarded = req.headers['x-forwarded-for'];
  if (typeof forwarded === 'string') {
    return forwarded.split(',')[0].trim();
  }
  return req.ip || req.socket.remoteAddress || '127.0.0.1';
}

/**
 * Generic sliding window rate limiter backed by Redis with in-memory fallback.
 */
export function createRateLimiter(options: RateLimitOptions) {
  const { windowMs, max, keyGenerator, enableSlowDown = false } = options;

  return async (req: Request, res: Response, next: NextFunction): Promise<void> => {
    const ip = getClientIp(req);
    const customKey = keyGenerator ? keyGenerator(req) : ip;
    const redisKey = `ratelimit:${customKey}`;
    const banKey = `ban:ip:${ip}`;
    const violationKey = `violations:ip:${ip}`;

    try {
      // 1. Check IP Ban
      let isBanned = false;
      let banTtl = 0;

      if (redis && isRedisReady()) {
        const banned = await redis.get(banKey);
        if (banned) {
          isBanned = true;
          banTtl = await redis.ttl(banKey);
        }
      } else {
        const unbanAt = banMemoryStore.get(ip);
        if (unbanAt && unbanAt > Date.now()) {
          isBanned = true;
          banTtl = Math.ceil((unbanAt - Date.now()) / 1000);
        }
      }

      if (isBanned) {
        res.setHeader('Retry-After', String(Math.max(banTtl, 60)));
        return next(
          new TooManyRequestsError('IP temporarily banned due to repeated violations', banTtl),
        );
      }

      // 2. Increment request count
      let currentCount = 0;
      let ttlSeconds = Math.ceil(windowMs / 1000);

      if (redis && isRedisReady()) {
        const pipeline = redis.pipeline();
        pipeline.incr(redisKey);
        pipeline.ttl(redisKey);
        const results = await pipeline.exec();

        if (results && results[0] && results[1]) {
          currentCount = results[0][1] as number;
          const currentTtl = results[1][1] as number;

          if (currentTtl === -1) {
            // First time key was created, set expire
            await redis.expire(redisKey, ttlSeconds);
          } else {
            ttlSeconds = currentTtl;
          }
        }
      } else {
        // Fallback to memory
        const now = Date.now();
        const record = memoryStore.get(redisKey);
        if (!record || now > record.resetAt) {
          memoryStore.set(redisKey, { count: 1, resetAt: now + windowMs });
          currentCount = 1;
        } else {
          record.count += 1;
          currentCount = record.count;
          ttlSeconds = Math.ceil((record.resetAt - now) / 1000);
        }
      }

      // Rate limit headers
      res.setHeader('X-RateLimit-Limit', String(max));
      res.setHeader('X-RateLimit-Remaining', String(Math.max(0, max - currentCount)));
      res.setHeader('X-RateLimit-Reset', String(ttlSeconds));

      // 3. Exceeded max limit
      if (currentCount > max) {
        // Track violation count for possible ban
        let violations = 1;
        if (redis && isRedisReady()) {
          violations = await redis.incr(violationKey);
          if (violations === 1) {
            await redis.expire(violationKey, 3600); // 1 hour window for violations
          }
          if (violations >= RATE_LIMITS.IP_BAN_THRESHOLD) {
            await redis.set(banKey, '1', 'PX', RATE_LIMITS.IP_BAN_DURATION_MS);
            logger.warn({ ip, violations }, '🚨 IP banned due to excessive rate limit violations');
          }
        } else {
          banMemoryStore.set(ip, Date.now() + RATE_LIMITS.IP_BAN_DURATION_MS);
        }

        res.setHeader('Retry-After', String(ttlSeconds));
        return next(
          new TooManyRequestsError(
            `Rate limit exceeded. Try again in ${ttlSeconds} seconds.`,
            ttlSeconds,
          ),
        );
      }

      // 4. Progressive Slow-down
      if (enableSlowDown && currentCount > 3) {
        const delayMs = Math.min((currentCount - 3) * 250, 2000);
        await new Promise((resolve) => setTimeout(resolve, delayMs));
      }

      next();
    } catch (err) {
      logger.error({ err }, 'Rate limiter error, permitting request as fallback');
      next();
    }
  };
}

/**
 * Global rate limiter: 100 requests per 15 minutes per IP.
 */
export const globalRateLimiter = createRateLimiter({
  windowMs: RATE_LIMITS.GLOBAL.windowMs,
  max: RATE_LIMITS.GLOBAL.max,
});

/**
 * Login / OTP rate limiter: 5 attempts per 15 min per IP + email.
 */
export const loginRateLimiter = createRateLimiter({
  windowMs: RATE_LIMITS.LOGIN.windowMs,
  max: RATE_LIMITS.LOGIN.max,
  keyGenerator: (req) => {
    const ip = getClientIp(req);
    const email = (req.body?.email || 'anonymous').toLowerCase().trim();
    return `login:${ip}:${email}`;
  },
  enableSlowDown: true,
});

/**
 * OTP Request / Verify limiter: 5 attempts per 15 min per IP + email.
 */
export const otpRateLimiter = createRateLimiter({
  windowMs: RATE_LIMITS.OTP.windowMs,
  max: RATE_LIMITS.OTP.max,
  keyGenerator: (req) => {
    const ip = getClientIp(req);
    const email = (req.body?.email || 'anonymous').toLowerCase().trim();
    return `otp:${ip}:${email}`;
  },
  enableSlowDown: true,
});

/**
 * Per-user complaint creation rate limiter: 10 complaints per day per student.
 */
export const complaintCreationLimiter = createRateLimiter({
  windowMs: RATE_LIMITS.CREATE_COMPLAINT.windowMs,
  max: RATE_LIMITS.CREATE_COMPLAINT.max,
  keyGenerator: (req) => {
    const userId = req.user?.id || 'anonymous';
    const today = new Date().toISOString().slice(0, 10);
    return `complaint:daily:${userId}:${today}`;
  },
});

/**
 * File upload limiter: 5 uploads per hour per user.
 */
export const fileUploadRateLimiter = createRateLimiter({
  windowMs: RATE_LIMITS.FILE_UPLOAD.windowMs,
  max: RATE_LIMITS.FILE_UPLOAD.max,
  keyGenerator: (req) => {
    const userId = req.user?.id || 'anonymous';
    return `upload:${userId}`;
  },
});
