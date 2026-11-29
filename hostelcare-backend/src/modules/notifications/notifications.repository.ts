import { prisma } from '../../config/database';
import { Notification, NotificationType, Prisma } from '@prisma/client';

export interface CreateNotificationParams {
  userId: string;
  title: string;
  body: string;
  type: NotificationType;
  referenceId?: string | null;
}

export class NotificationsRepository {
  async createNotification(data: CreateNotificationParams): Promise<Notification> {
    return prisma.notification.create({
      data: {
        userId: data.userId,
        title: data.title,
        body: data.body,
        type: data.type,
        referenceId: data.referenceId || null,
        isRead: false,
      },
    });
  }

  async createManyNotifications(data: CreateNotificationParams[]): Promise<number> {
    if (data.length === 0) return 0;
    const res = await prisma.notification.createMany({
      data: data.map((d) => ({
        userId: d.userId,
        title: d.title,
        body: d.body,
        type: d.type,
        referenceId: d.referenceId || null,
        isRead: false,
      })),
    });
    return res.count;
  }

  async findUserNotifications(params: {
    userId: string;
    unreadOnly?: boolean;
    skip: number;
    take: number;
  }): Promise<{ total: number; items: Notification[]; unreadCount: number }> {
    const where: Prisma.NotificationWhereInput = {
      userId: params.userId,
      ...(params.unreadOnly ? { isRead: false } : {}),
    };

    const [total, items, unreadCount] = await Promise.all([
      prisma.notification.count({ where }),
      prisma.notification.findMany({
        where,
        skip: params.skip,
        take: params.take,
        orderBy: { createdAt: 'desc' },
      }),
      prisma.notification.count({
        where: { userId: params.userId, isRead: false },
      }),
    ]);

    return { total, items, unreadCount };
  }

  async findNotificationById(id: string): Promise<Notification | null> {
    return prisma.notification.findUnique({
      where: { id },
    });
  }

  async markAsRead(id: string): Promise<Notification> {
    return prisma.notification.update({
      where: { id },
      data: { isRead: true },
    });
  }

  async markAllAsRead(userId: string): Promise<number> {
    const res = await prisma.notification.updateMany({
      where: { userId, isRead: false },
      data: { isRead: true },
    });
    return res.count;
  }

  async getUnreadCount(userId: string): Promise<number> {
    return prisma.notification.count({
      where: { userId, isRead: false },
    });
  }

  async updateUserFcmToken(userId: string, fcmToken: string): Promise<void> {
    await prisma.user.update({
      where: { id: userId },
      data: { fcmToken },
    });
  }

  async findUserById(userId: string) {
    return prisma.user.findUnique({
      where: { id: userId },
      select: { id: true, fcmToken: true, role: true, firstName: true, email: true },
    });
  }
}

export const notificationsRepository = new NotificationsRepository();
