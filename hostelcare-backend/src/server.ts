import { createApp } from './app';
import { env } from './config';
import { connectDatabase, disconnectDatabase } from './config/database';
import { disconnectRedis } from './config/redis';
import { startEscalationScheduler, stopEscalationScheduler } from './utils/scheduler';
import { logger } from './utils/logger';

async function main(): Promise<void> {
  // 1. Connect to PostgreSQL
  await connectDatabase();

  // 2. Redis connects automatically on import (lazyConnect: false)

  // 3. Start background SLA escalation scheduler
  startEscalationScheduler();

  // 4. Create Express app
  const app = createApp();

  // 5. Start HTTP server
  const server = app.listen(env.PORT, () => {
    logger.info(
      {
        port: env.PORT,
        env: env.NODE_ENV,
        api: `/api/${env.API_VERSION}`,
      },
      `🚀 HostelCare server running on port ${env.PORT}`,
    );
  });

  // ── Graceful shutdown ──────────────────────────────────

  const shutdown = async (signal: string) => {
    logger.info({ signal }, 'Shutdown signal received, closing gracefully…');

    server.close(async () => {
      logger.info('HTTP server closed');
      stopEscalationScheduler();
      await disconnectDatabase();
      await disconnectRedis();
      logger.info('All connections closed. Exiting.');
      process.exit(0);
    });

    // Force exit if graceful shutdown takes too long
    setTimeout(() => {
      logger.error('Forceful shutdown — timeout exceeded');
      process.exit(1);
    }, 10_000);
  };

  process.on('SIGTERM', () => shutdown('SIGTERM'));
  process.on('SIGINT', () => shutdown('SIGINT'));

  // Catch unhandled rejections and uncaught exceptions
  process.on('unhandledRejection', (reason) => {
    logger.fatal({ reason }, 'Unhandled rejection');
    process.exit(1);
  });

  process.on('uncaughtException', (error) => {
    logger.fatal({ error }, 'Uncaught exception');
    process.exit(1);
  });
}

main().catch((error) => {
  logger.fatal({ error }, 'Failed to start server');
  process.exit(1);
});
