import { Request, Response, NextFunction } from 'express';
import { prisma } from '../../config/database';
import { checkRedis } from '../../config/redis';
import { checkSupabaseStorageHealth } from '../../config/supabase';
import { sendSuccess } from '../../shared/response';

/**
 * GET /health
 * Liveness check — returns 200 if the process is up.
 */
export async function healthCheck(_req: Request, res: Response, _next: NextFunction) {
  sendSuccess(res, {
    data: {
      status: 'alive',
      timestamp: new Date().toISOString(),
      uptime: process.uptime(),
      memoryUsage: {
        rss: `${Math.round(process.memoryUsage().rss / 1024 / 1024)} MB`,
        heapUsed: `${Math.round(process.memoryUsage().heapUsed / 1024 / 1024)} MB`,
      },
    },
    message: 'HostelCare API is running',
  });
}

/**
 * GET /health/ready
 * Readiness check — checks PostgreSQL (Supabase/local), optional Redis, and optional Supabase Storage.
 */
export async function readinessCheck(_req: Request, res: Response, _next: NextFunction) {
  const checks: Record<string, string> = {
    database: 'failed',
    redis: 'failed',
    supabaseStorage: 'disabled',
  };

  // Check PostgreSQL
  try {
    await prisma.$queryRaw`SELECT 1`;
    checks.database = 'ok';
  } catch {
    checks.database = 'failed';
  }

  // Check Redis (or mark disabled when using in-memory fallback)
  try {
    const redisState = await checkRedis();
    checks.redis = redisState === 'disabled' ? 'disabled (in-memory fallback)' : redisState;
  } catch {
    checks.redis = 'failed';
  }

  // Check Supabase Storage bucket when active
  try {
    const storageState = await checkSupabaseStorageHealth();
    checks.supabaseStorage =
      storageState === 'disabled' ? 'disabled (local disk storage)' : storageState;
  } catch {
    checks.supabaseStorage = 'failed';
  }

  const allHealthy =
    checks.database === 'ok' && checks.redis !== 'failed' && checks.supabaseStorage !== 'failed';

  if (allHealthy) {
    sendSuccess(res, {
      data: { status: 'ready', checks },
      message: 'All dependencies healthy',
    });
  } else {
    res.status(503).json({
      success: false,
      message: 'One or more dependencies unavailable',
      code: 'NOT_READY',
      data: { status: 'not_ready', checks },
    });
  }
}
