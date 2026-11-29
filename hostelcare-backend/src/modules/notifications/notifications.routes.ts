import { Router } from 'express';
import { notificationsController } from './notifications.controller';
import { authenticate } from '../../middleware/authenticate';
import { validate } from '../../middleware/validate';
import { queryNotificationsSchema, updateFcmTokenSchema } from './notifications.schema';

const router = Router();

// All notification endpoints require authenticated session
router.use(authenticate);

router.get(
  '/',
  validate(queryNotificationsSchema, 'query'),
  notificationsController.getNotifications,
);

router.get('/unread-count', notificationsController.getUnreadCount);

router.patch('/read-all', notificationsController.markAllAsRead);

router.patch('/:id/read', notificationsController.markAsRead);

router.post('/fcm-token', validate(updateFcmTokenSchema), notificationsController.updateFcmToken);

export { router as notificationsRouter };
