import { PrismaClient } from '@prisma/client';
import { env } from './index';
import { logger } from '../utils/logger';

// Singleton Prisma client — one instance per process
const prisma = new PrismaClient({
  datasourceUrl: env.DATABASE_URL,
  log:
    env.NODE_ENV === 'development'
      ? [
          { level: 'query', emit: 'event' },
          { level: 'warn', emit: 'stdout' },
          { level: 'error', emit: 'stdout' },
        ]
      : [{ level: 'error', emit: 'stdout' }],
});

// Log slow queries in development
if (env.NODE_ENV === 'development') {
  prisma.$on('query', (e) => {
    if (e.duration > 200) {
      logger.warn({ duration: e.duration, query: e.query }, 'Slow query detected');
    }
  });
}

/**
 * Connect to the database.
 * Called once at server startup.
 */
export async function connectDatabase(): Promise<boolean> {
  try {
    await prisma.$connect();
    logger.info('✅ PostgreSQL connected');
    return true;
  } catch (error) {
    if (env.NODE_ENV === 'production') {
      logger.fatal({ error }, '❌ PostgreSQL connection failed');
      process.exit(1);
    } else {
      logger.warn(
        '⚠️  PostgreSQL is not reachable yet. /health is alive, but /health/ready will report 503 until DB is started.',
      );
      return false;
    }
  }
}

/**
 * Disconnect gracefully.
 * Called on SIGTERM/SIGINT.
 */
export async function disconnectDatabase(): Promise<void> {
  await prisma.$disconnect();
  logger.info('PostgreSQL disconnected');
}

export { prisma };
