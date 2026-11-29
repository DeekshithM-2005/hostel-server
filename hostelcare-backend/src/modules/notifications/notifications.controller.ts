import { Request, Response, NextFunction } from 'express';
import { notificationsService, NotificationsService } from './notifications.service';
import { QueryNotificationsInput } from './notifications.schema';
import { sendSuccess } from '../../shared/response';

export class NotificationsController {
  constructor(private readonly service: NotificationsService = notificationsService) {}

  getNotifications = async (req: Request, res: Response, next: NextFunction): Promise<void> => {
    try {
      const result = await this.service.getUserNotifications(
        req.user!.id,
        req.query as unknown as QueryNotificationsInput,
      );
      sendSuccess(res, {
        data: result.items,
        meta: result.meta,
      });
    } catch (err) {
      next(err);
    }
  };

  getUnreadCount = async (req: Request, res: Response, next: NextFunction): Promise<void> => {
    try {
      const result = await this.service.getUnreadCount(req.user!.id);
      sendSuccess(res, { data: result });
    } catch (err) {
      next(err);
    }
  };

  markAsRead = async (req: Request, res: Response, next: NextFunction): Promise<void> => {
    try {
      const updated = await this.service.markAsRead(req.user!.id, req.params.id as string);
      sendSuccess(res, {
        message: 'Notification marked as read',
        data: updated,
      });
    } catch (err) {
      next(err);
    }
  };

  markAllAsRead = async (req: Request, res: Response, next: NextFunction): Promise<void> => {
    try {
      const result = await this.service.markAllAsRead(req.user!.id);
      sendSuccess(res, {
        message: 'All notifications marked as read',
        data: result,
      });
    } catch (err) {
      next(err);
    }
  };

  updateFcmToken = async (req: Request, res: Response, next: NextFunction): Promise<void> => {
    try {
      const result = await this.service.updateFcmToken(req.user!.id, req.body.fcmToken);
      sendSuccess(res, {
        message: result.message,
        data: null,
      });
    } catch (err) {
      next(err);
    }
  };
}

export const notificationsController = new NotificationsController();
