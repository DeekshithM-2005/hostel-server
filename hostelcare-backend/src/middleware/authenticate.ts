import { Request, Response, NextFunction } from 'express';
import { verifyAccessToken } from '../utils/jwt';
import { isRedisReady, redis } from '../config/redis';
import { UnauthorizedError } from '../shared/errors';
import { logger } from '../utils/logger';

const BLACKLIST_PREFIX = 'blacklist:jti:';

// In-memory TTL fallback when Redis is disabled/offline (e.g. Supabase standalone mode)
const memoryBlacklist = new Map<string, number>();

setInterval(() => {
  const now = Date.now();
  for (const [jti, expiresAt] of memoryBlacklist.entries()) {
    if (now > expiresAt) {
      memoryBlacklist.delete(jti);
    }
  }
}, 60_000).unref();

/**
 * Add a token's JTI to the blacklist (Redis when ready, plus in-memory fallback).
 */
export async function blacklistToken(jti: string, ttlSeconds: number): Promise<void> {
  if (ttlSeconds <= 0) return;

  // Always record in local memory fallback so revocation holds even without Redis
  memoryBlacklist.set(jti, Date.now() + ttlSeconds * 1000);

  try {
    if (redis && isRedisReady()) {
      await redis.set(`${BLACKLIST_PREFIX}${jti}`, 'revoked', 'EX', ttlSeconds);
    }
  } catch (err) {
    logger.error({ err, jti }, 'Failed to write to Redis token blacklist');
  }
}

/**
 * Check if a token's JTI is blacklisted in Redis or local memory fallback.
 */
export async function isTokenBlacklisted(jti: string): Promise<boolean> {
  const localExpiresAt = memoryBlacklist.get(jti);
  if (localExpiresAt !== undefined) {
    if (Date.now() <= localExpiresAt) {
      return true;
    }
    memoryBlacklist.delete(jti);
  }

  try {
    if (redis && isRedisReady()) {
      const result = await redis.get(`${BLACKLIST_PREFIX}${jti}`);
      return result !== null;
    }
    return false;
  } catch (err) {
    logger.warn({ err, jti }, 'Redis blacklist check skipped due to error');
    return false;
  }
}

/**
 * Authentication middleware.
 * Verifies Bearer JWT and ensures it has not been logged out/blacklisted.
 */
export async function authenticate(
  req: Request,
  _res: Response,
  next: NextFunction,
): Promise<void> {
  try {
    const authHeader = req.headers.authorization;
    if (!authHeader || !authHeader.startsWith('Bearer ')) {
      throw new UnauthorizedError('Missing or malformed Authorization header', 'AUTH_REQUIRED');
    }

    const token = authHeader.split(' ')[1];
    const claims = verifyAccessToken(token);

    const blacklisted = await isTokenBlacklisted(claims.jti);
    if (blacklisted) {
      throw new UnauthorizedError('Token has been revoked', 'TOKEN_REVOKED');
    }

    req.user = {
      id: claims.sub,
      email: claims.email,
      role: claims.role,
      jti: claims.jti,
    };
    req.rawToken = token;

    next();
  } catch (err) {
    next(err);
  }
}
