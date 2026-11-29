import Redis from 'ioredis';
import { env } from './index';
import { logger } from '../utils/logger';

const hasRedisUrl = Boolean(env.REDIS_URL && env.REDIS_URL.trim().length > 0);

// Create Redis client only when REDIS_URL is configured (otherwise use in-memory fallback)
const redis: Redis | null = hasRedisUrl
  ? new Redis(env.REDIS_URL, {
      maxRetriesPerRequest: 1,
      lazyConnect: true,
      ...(env.REDIS_URL.startsWith('rediss://') ? { tls: {} } : {}),
      retryStrategy(times) {
        if (times > 3) {
          return null;
        }
        return Math.min(times * 500, 2000);
      },
      enableReadyCheck: true,
    })
  : null;

if (redis) {
  redis.on('connect', () => {
    logger.info('Redis connected');
  });

  redis.on('error', (err) => {
    if (env.NODE_ENV === 'development') {
      logger.debug({ error: err.message }, 'Redis error');
    } else {
      logger.error({ error: err.message }, 'Redis error');
    }
  });

  redis.on('close', () => {
    logger.warn('Redis connection closed');
  });
} else {
  logger.info('REDIS_URL not set — using in-memory store for rate limiting and token revocation');
}

export function isRedisConfigured(): boolean {
  return hasRedisUrl;
}

export function isRedisReady(): boolean {
  return redis !== null && redis.status === 'ready';
}

/**
 * Ping Redis to verify connectivity when configured.
 */
export async function checkRedis(): Promise<'ok' | 'disabled' | 'failed'> {
  if (!redis) {
    return 'disabled';
  }
  try {
    if (redis.status !== 'ready' && redis.status !== 'connecting') {
      await redis.connect().catch(() => {});
    }
    const pong = await redis.ping();
    return pong === 'PONG' ? 'ok' : 'failed';
  } catch {
    return 'failed';
  }
}

/**
 * Graceful shutdown.
 */
export async function disconnectRedis(): Promise<void> {
  if (redis && (redis.status === 'ready' || redis.status === 'connecting')) {
    await redis.quit();
    logger.info('Redis disconnected');
  }
}

export { redis };
