import { Router } from 'express';
import { adminController } from './admin.controller';
import { authenticate } from '../../middleware/authenticate';
import { authorize } from '../../middleware/authorize';
import { validate } from '../../middleware/validate';
import { Role } from '../../shared/enums';
import {
  queryAuditLogsSchema,
  queryAdminUsersSchema,
  updateUserStatusSchema,
} from './admin.schema';

const router = Router();

// Strictly protect all admin routes with authentication and ADMIN role check
router.use(authenticate, authorize(Role.ADMIN));

router.post('/escalations/trigger', adminController.triggerEscalationCheck);
router.get('/escalations', adminController.getEscalatedComplaints);
router.get('/complaints/:id/reveal-identity', adminController.revealAnonymousIdentity);
router.get('/audit-logs', validate(queryAuditLogsSchema, 'query'), adminController.getAuditLogs);
router.get('/users', validate(queryAdminUsersSchema, 'query'), adminController.getUsers);
router.patch(
  '/users/:id/status',
  validate(updateUserStatusSchema),
  adminController.updateUserStatus,
);
router.get('/analytics/overview', adminController.getAnalyticsOverview);
router.get('/analytics/categories', adminController.getComplaintsByCategory);
router.get('/analytics/sla-breaches', adminController.getSlaBreaches);
router.get('/analytics/mess-trends', adminController.getMessRatingTrends);

export { router as adminRouter };
