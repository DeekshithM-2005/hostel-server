import { Router } from 'express';
import { healthCheck, readinessCheck } from './health.controller';

const router = Router();

/** GET /api/v1/health — Liveness probe */
router.get('/', healthCheck);

/** GET /api/v1/health/ready — Readiness probe (DB + Redis) */
router.get('/ready', readinessCheck);

export { router as healthRouter };
