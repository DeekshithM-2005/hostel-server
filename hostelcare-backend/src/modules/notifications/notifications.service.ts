import { notificationsRepository, NotificationsRepository } from './notifications.repository';
import { fcmService, FcmService } from '../../services/fcm.service';
import { prisma } from '../../config/database';
import { NotificationType, Role, ComplaintStatus, ComplaintType } from '@prisma/client';
import { ForbiddenError, NotFoundError } from '../../shared/errors';
import { logger } from '../../utils/logger';
import { QueryNotificationsInput } from './notifications.schema';

export class NotificationsService {
  constructor(
    private readonly repo: NotificationsRepository = notificationsRepository,
    private readonly fcm: FcmService = fcmService,
  ) {}

  /**
   * 1. Triggered on: Complaint Created.
   * Notifies the assigned block warden (and mess manager if MESS type).
   */
  async notifyComplaintCreated(complaint: {
    id: string;
    type: ComplaintType;
    title: string;
    category: string;
    priority: string;
    blockId: string;
    studentId?: string | null;
  }): Promise<void> {
    try {
      const block = await prisma.block.findUnique({
        where: { id: complaint.blockId },
        select: { name: true, wardenId: true, messManagerId: true },
      });

      if (!block) return;

      const recipientIds: string[] = [];
      if (block.wardenId) recipientIds.push(block.wardenId);
      if (complaint.type === ComplaintType.MESS && block.messManagerId) {
        recipientIds.push(block.messManagerId);
      }

      for (const userId of recipientIds) {
        const title = `New ${complaint.type} Complaint: ${complaint.title.slice(0, 40)}`;
        const body = `Priority: ${complaint.priority} | Category: ${complaint.category} in ${block.name}`;

        await this.repo.createNotification({
          userId,
          title,
          body,
          type: NotificationType.COMPLAINT_UPDATE,
          referenceId: complaint.id,
        });

        // Dispatch FCM Push
        const user = await this.repo.findUserById(userId);
        if (user?.fcmToken) {
          await this.fcm.sendPushNotification(user.fcmToken, {
            title,
            body,
            data: {
              complaintId: complaint.id,
              type: 'COMPLAINT_CREATED',
            },
          });
        }
      }
    } catch (err) {
      logger.error(
        { err, complaintId: complaint.id },
        'Failed to dispatch complaint creation notification',
      );
    }
  }

  /**
   * 2. Triggered on: Status Changed.
   * Notifies the student complainant and assigned staff member.
   */
  async notifyStatusChanged(params: {
    complaintId: string;
    studentId?: string | null;
    assignedTo?: string | null;
    oldStatus: ComplaintStatus;
    newStatus: ComplaintStatus;
    changedByUserId: string;
    comment?: string;
  }): Promise<void> {
    try {
      const recipients: { userId: string; roleType: 'student' | 'staff' }[] = [];

      if (params.studentId && params.studentId !== params.changedByUserId) {
        recipients.push({ userId: params.studentId, roleType: 'student' });
      }
      if (params.assignedTo && params.assignedTo !== params.changedByUserId) {
        recipients.push({ userId: params.assignedTo, roleType: 'staff' });
      }

      for (const recipient of recipients) {
        const title =
          params.newStatus === ComplaintStatus.ASSIGNED
            ? `Complaint Assigned: #${params.complaintId.slice(0, 8)}`
            : `Status Updated: #${params.complaintId.slice(0, 8)} → ${params.newStatus}`;

        const body = params.comment
          ? `Status changed from ${params.oldStatus} to ${params.newStatus}. Note: ${params.comment}`
          : `Status changed from ${params.oldStatus} to ${params.newStatus}.`;

        const type =
          params.newStatus === ComplaintStatus.ASSIGNED
            ? NotificationType.ASSIGNMENT
            : NotificationType.COMPLAINT_UPDATE;

        await this.repo.createNotification({
          userId: recipient.userId,
          title,
          body,
          type,
          referenceId: params.complaintId,
        });

        const user = await this.repo.findUserById(recipient.userId);
        if (user?.fcmToken) {
          await this.fcm.sendPushNotification(user.fcmToken, {
            title,
            body,
            data: {
              complaintId: params.complaintId,
              newStatus: params.newStatus,
              type: 'STATUS_CHANGED',
            },
          });
        }
      }
    } catch (err) {
      logger.error(
        { err, complaintId: params.complaintId },
        'Failed to dispatch status change notification',
      );
    }
  }

  /**
   * 3. Triggered on: Comment Added.
   * Notifies parties while strictly protecting internal notes privacy.
   */
  async notifyCommentAdded(params: {
    complaintId: string;
    authorId: string;
    authorName: string;
    isInternal: boolean;
    content: string;
  }): Promise<void> {
    try {
      const complaint = await prisma.complaint.findUnique({
        where: { id: params.complaintId },
        include: { block: true },
      });

      if (!complaint) return;

      const recipientIds: string[] = [];

      if (params.isInternal) {
        // STRICT PRIVACY: Internal comments notify ONLY staff and warden, never students!
        if (complaint.block.wardenId && complaint.block.wardenId !== params.authorId) {
          recipientIds.push(complaint.block.wardenId);
        }
        if (complaint.assignedTo && complaint.assignedTo !== params.authorId) {
          recipientIds.push(complaint.assignedTo);
        }
      } else {
        // Public comment: notify student if authored by staff/warden, or staff/warden if authored by student
        if (complaint.studentId && complaint.studentId !== params.authorId) {
          recipientIds.push(complaint.studentId);
        }
        if (complaint.block.wardenId && complaint.block.wardenId !== params.authorId) {
          recipientIds.push(complaint.block.wardenId);
        }
        if (complaint.assignedTo && complaint.assignedTo !== params.authorId) {
          recipientIds.push(complaint.assignedTo);
        }
      }

      const title = params.isInternal
        ? `[Internal Note] Complaint #${params.complaintId.slice(0, 8)}`
        : `New Comment: Complaint #${params.complaintId.slice(0, 8)}`;

      const body = `${params.authorName}: ${params.content.slice(0, 100)}`;

      for (const userId of recipientIds) {
        await this.repo.createNotification({
          userId,
          title,
          body,
          type: NotificationType.COMPLAINT_UPDATE,
          referenceId: params.complaintId,
        });

        const user = await this.repo.findUserById(userId);
        if (user?.fcmToken) {
          await this.fcm.sendPushNotification(user.fcmToken, {
            title,
            body,
            data: {
              complaintId: params.complaintId,
              isInternal: String(params.isInternal),
              type: 'COMMENT_ADDED',
            },
          });
        }
      }
    } catch (err) {
      logger.error(
        { err, complaintId: params.complaintId },
        'Failed to dispatch comment notification',
      );
    }
  }

  /**
   * 4. Triggered on: SLA Escalation.
   * Notifies Admins, Block Warden, and Student complainant.
   */
  async notifyEscalation(params: {
    complaintId: string;
    title: string;
    blockName: string;
    priority: string;
    studentId?: string | null;
    wardenId?: string | null;
    reason: string;
  }): Promise<void> {
    try {
      // Find all Admins
      const admins = await prisma.user.findMany({
        where: { role: Role.ADMIN, isActive: true },
        select: { id: true, fcmToken: true },
      });

      const adminTitle = `[ESCALATION] Complaint #${params.complaintId.slice(0, 8)} breached SLA`;
      const adminBody = `Complaint '${params.title}' in ${params.blockName} (${params.priority}) auto-escalated: ${params.reason}`;

      // Notify Admins
      for (const admin of admins) {
        await this.repo.createNotification({
          userId: admin.id,
          title: adminTitle,
          body: adminBody,
          type: NotificationType.ESCALATION,
          referenceId: params.complaintId,
        });

        if (admin.fcmToken) {
          await this.fcm.sendPushNotification(admin.fcmToken, {
            title: adminTitle,
            body: adminBody,
            data: { complaintId: params.complaintId, type: 'ESCALATION' },
          });
        }
      }

      // Notify Block Warden
      if (params.wardenId) {
        const wardenTitle = `[ESCALATION ALERT] Ticket #${params.complaintId.slice(0, 8)} escalated`;
        const wardenBody = `Complaint in your block breached SLA and was escalated to Administration.`;

        await this.repo.createNotification({
          userId: params.wardenId,
          title: wardenTitle,
          body: wardenBody,
          type: NotificationType.ESCALATION,
          referenceId: params.complaintId,
        });

        const warden = await this.repo.findUserById(params.wardenId);
        if (warden?.fcmToken) {
          await this.fcm.sendPushNotification(warden.fcmToken, {
            title: wardenTitle,
            body: wardenBody,
            data: { complaintId: params.complaintId, type: 'ESCALATION' },
          });
        }
      }

      // Notify Student
      if (params.studentId) {
        const studentTitle = `Ticket #${params.complaintId.slice(0, 8)} escalated to Administration`;
        const studentBody = `Your complaint has been escalated to college administration for priority handling.`;

        await this.repo.createNotification({
          userId: params.studentId,
          title: studentTitle,
          body: studentBody,
          type: NotificationType.ESCALATION,
          referenceId: params.complaintId,
        });

        const student = await this.repo.findUserById(params.studentId);
        if (student?.fcmToken) {
          await this.fcm.sendPushNotification(student.fcmToken, {
            title: studentTitle,
            body: studentBody,
            data: { complaintId: params.complaintId, type: 'ESCALATION' },
          });
        }
      }
    } catch (err) {
      logger.error(
        { err, complaintId: params.complaintId },
        'Failed to dispatch escalation notification',
      );
    }
  }

  // ─── Notification Queries & State Management ───────────────────

  async getUserNotifications(userId: string, query: QueryNotificationsInput) {
    const page = query.page;
    const limit = query.limit;
    const skip = (page - 1) * limit;

    const { total, items, unreadCount } = await this.repo.findUserNotifications({
      userId,
      unreadOnly: query.unreadOnly,
      skip,
      take: limit,
    });

    return {
      items,
      meta: {
        page,
        limit,
        total,
        unreadCount,
        totalPages: Math.ceil(total / limit),
      },
    };
  }

  async getUnreadCount(userId: string) {
    const count = await this.repo.getUnreadCount(userId);
    return { unreadCount: count };
  }

  async markAsRead(userId: string, notificationId: string) {
    const notification = await this.repo.findNotificationById(notificationId);
    if (!notification) {
      throw new NotFoundError('Notification not found');
    }

    // Ownership check (Anti-IDOR)
    if (notification.userId !== userId) {
      throw new ForbiddenError('You can only modify your own notifications');
    }

    return this.repo.markAsRead(notificationId);
  }

  async markAllAsRead(userId: string) {
    const count = await this.repo.markAllAsRead(userId);
    return { markedAsReadCount: count };
  }

  async updateFcmToken(userId: string, fcmToken: string) {
    await this.repo.updateUserFcmToken(userId, fcmToken);
    return { message: 'FCM device token registered successfully' };
  }
}

export const notificationsService = new NotificationsService();
