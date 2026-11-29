import { messRepository, MessRepository } from './mess.repository';
import { complaintsRepository, ComplaintsRepository } from '../complaints/complaints.repository';
import { prisma } from '../../config/database';
import {
  CreateMenuInput,
  UpdateMenuInput,
  RateMealInput,
  CreateMessComplaintInput,
} from './mess.schema';
import { Role, ComplaintType, Priority, NotificationType } from '@prisma/client';
import { BadRequestError, ConflictError, ForbiddenError, NotFoundError } from '../../shared/errors';
import { createAuditLog } from '../../utils/audit';
import { logger } from '../../utils/logger';
import { notificationsService } from '../notifications/notifications.service';

export class MessService {
  constructor(
    private readonly repo: MessRepository = messRepository,
    private readonly complaintRepo: ComplaintsRepository = complaintsRepository,
  ) {}

  // ─── Menu Operations ──────────────────────────────────────────

  async getMenu(user: { id: string; role: Role }, dateStr?: string, targetBlockId?: string) {
    let blockId = targetBlockId;

    if (!blockId) {
      if (user.role === Role.STUDENT) {
        const alloc = await this.complaintRepo.findStudentActiveAllocation(user.id);
        if (!alloc) throw new BadRequestError('No active hostel block allocation found');
        blockId = alloc.blockId;
      } else if (user.role === Role.MESS_MANAGER) {
        const block = await prisma.block.findFirst({ where: { messManagerId: user.id } });
        if (!block) throw new BadRequestError('No hostel block assigned to this mess manager');
        blockId = block.id;
      } else if (user.role === Role.WARDEN) {
        const block = await prisma.block.findFirst({ where: { wardenId: user.id } });
        if (!block) throw new BadRequestError('No hostel block assigned to this warden');
        blockId = block.id;
      } else {
        const firstBlock = await prisma.block.findFirst();
        if (!firstBlock) throw new NotFoundError('No hostel blocks configured');
        blockId = firstBlock.id;
      }
    }

    const menuDate = dateStr ? new Date(`${dateStr}T00:00:00.000Z`) : new Date();
    menuDate.setUTCHours(0, 0, 0, 0);

    const menus = await this.repo.findMenusByBlockAndDate(blockId, menuDate);
    return {
      blockId,
      date: menuDate.toISOString().slice(0, 10),
      meals: menus,
    };
  }

  async createMenu(user: { id: string; role: Role }, input: CreateMenuInput) {
    let blockId = input.blockId;

    if (user.role === Role.MESS_MANAGER) {
      const assignedBlock = await prisma.block.findFirst({ where: { messManagerId: user.id } });
      if (!assignedBlock) {
        throw new ForbiddenError('You are not assigned as a mess manager to any hostel block');
      }
      if (blockId && blockId !== assignedBlock.id) {
        throw new ForbiddenError('You can only create menus for your assigned hostel block');
      }
      blockId = assignedBlock.id;
    } else if (user.role !== Role.ADMIN) {
      throw new ForbiddenError('Only mess managers and administrators can create menus');
    }

    if (!blockId) {
      throw new BadRequestError('blockId is required');
    }

    const menuDate = new Date(`${input.menuDate}T00:00:00.000Z`);
    menuDate.setUTCHours(0, 0, 0, 0);

    const existing = await this.repo.findMenuByBlockDateAndType(blockId, menuDate, input.mealType);
    if (existing) {
      throw new ConflictError(
        `Menu already exists for ${input.mealType} on ${input.menuDate} in this block`,
      );
    }

    const menu = await this.repo.createMenu({
      blockId,
      menuDate,
      mealType: input.mealType,
      items: input.items,
      createdBy: user.id,
    });

    await createAuditLog({
      userId: user.id,
      action: 'MESS_MENU_CREATED',
      entityType: 'mess_menu',
      entityId: menu.id,
      details: { blockId, menuDate: input.menuDate, mealType: input.mealType },
    });

    return menu;
  }

  async updateMenu(user: { id: string; role: Role }, menuId: string, input: UpdateMenuInput) {
    const menu = await this.repo.findMenuById(menuId);
    if (!menu) throw new NotFoundError('Menu entry not found');

    if (user.role === Role.MESS_MANAGER && menu.block.messManagerId !== user.id) {
      throw new ForbiddenError('You can only edit menus for your assigned hostel block');
    }

    const updated = await this.repo.updateMenu(menuId, input.items);

    await createAuditLog({
      userId: user.id,
      action: 'MESS_MENU_UPDATED',
      entityType: 'mess_menu',
      entityId: menuId,
      details: { items: input.items },
    });

    return updated;
  }

  async deleteMenu(user: { id: string; role: Role }, menuId: string) {
    const menu = await this.repo.findMenuById(menuId);
    if (!menu) throw new NotFoundError('Menu entry not found');

    if (user.role === Role.MESS_MANAGER && menu.block.messManagerId !== user.id) {
      throw new ForbiddenError('You can only delete menus for your assigned hostel block');
    }

    await this.repo.deleteMenu(menuId);

    await createAuditLog({
      userId: user.id,
      action: 'MESS_MENU_DELETED',
      entityType: 'mess_menu',
      entityId: menuId,
    });

    return { message: 'Menu entry successfully deleted' };
  }

  // ─── Rating Operations ────────────────────────────────────────

  async rateMeal(studentId: string, menuId: string, input: RateMealInput) {
    const menu = await this.repo.findMenuById(menuId);
    if (!menu) throw new NotFoundError('Menu not found');

    // Ensure student is allocated to this block
    const alloc = await this.complaintRepo.findStudentActiveAllocation(studentId);
    if (!alloc || alloc.blockId !== menu.blockId) {
      throw new ForbiddenError('You can only rate meals from your assigned hostel mess');
    }

    const rating = await this.repo.upsertRating(menuId, studentId, input.rating, input.comment);

    await createAuditLog({
      userId: studentId,
      action: 'MEAL_RATED',
      entityType: 'mess_rating',
      entityId: rating.id,
      details: { menuId, rating: input.rating },
    });

    return rating;
  }

  async getAggregatedRatings(menuId: string) {
    const menu = await this.repo.findMenuById(menuId);
    if (!menu) throw new NotFoundError('Menu not found');
    return this.repo.getAggregatedRatings(menuId);
  }

  // ─── Mess Complaints (Warden + Mess Manager Routing, Anonymity)

  async createMessComplaint(studentId: string, input: CreateMessComplaintInput) {
    let blockId = input.blockId;

    // Auto-resolve block if student didn't supply
    if (!blockId) {
      const alloc = await this.complaintRepo.findStudentActiveAllocation(studentId);
      if (!alloc) throw new BadRequestError('No active hostel block allocation found');
      blockId = alloc.blockId;
    }

    // Verify block exists
    const block = await prisma.block.findUnique({
      where: { id: blockId },
      include: { warden: true, messManager: true },
    });
    if (!block) throw new NotFoundError('Hostel block not found');

    // Create complaint
    // Note: roomId must be null for MESS complaints as enforced by DB constraint chk_complaint_room
    const complaint = await this.complaintRepo.createComplaint({
      type: ComplaintType.MESS,
      studentId,
      blockId,
      roomId: null,
      category: input.category,
      subcategory: input.subcategory,
      title: input.title,
      description: input.description,
      isAnonymous: input.isAnonymous ?? false,
      priority: input.priority ?? Priority.MEDIUM,
    });

    await createAuditLog({
      userId: studentId,
      action: 'MESS_COMPLAINT_CREATED',
      entityType: 'complaint',
      entityId: complaint.id,
      details: {
        category: complaint.category,
        isAnonymous: complaint.isAnonymous,
        routedToWardenId: block.wardenId,
        routedToMessManagerId: block.messManagerId,
      },
    });

    // Dispatch FCM & In-App Notification to Warden & Mess Manager
    await notificationsService.notifyComplaintCreated({
      id: complaint.id,
      type: ComplaintType.MESS,
      title: complaint.title,
      category: complaint.category,
      priority: complaint.priority,
      blockId,
      studentId: complaint.isAnonymous ? null : studentId,
    });

    return complaint;
  }

  // ─── Upvotes Operations ───────────────────────────────────────

  async upvoteComplaint(complaintId: string, studentId: string) {
    const complaint = await this.complaintRepo.findComplaintById(complaintId);
    if (!complaint) throw new NotFoundError('Complaint not found');

    if (complaint.type !== ComplaintType.MESS) {
      throw new BadRequestError('Upvoting is only available for mess/food quality complaints');
    }

    // Student must belong to the same block
    const alloc = await this.complaintRepo.findStudentActiveAllocation(studentId);
    if (!alloc || alloc.blockId !== complaint.blockId) {
      throw new ForbiddenError('You can only upvote mess complaints from your own hostel block');
    }

    const existing = await this.repo.findUpvote(complaintId, studentId);
    if (existing) {
      throw new ConflictError('You have already upvoted this complaint');
    }

    await this.repo.createUpvote(complaintId, studentId);
    const count = await this.repo.countUpvotes(complaintId);

    return { message: 'Complaint upvoted successfully', upvotesCount: count };
  }

  async removeUpvote(complaintId: string, studentId: string) {
    const complaint = await this.complaintRepo.findComplaintById(complaintId);
    if (!complaint) throw new NotFoundError('Complaint not found');

    await this.repo.deleteUpvote(complaintId, studentId);
    const count = await this.repo.countUpvotes(complaintId);

    return { message: 'Upvote removed successfully', upvotesCount: count };
  }

  // ─── 48h Auto-Escalation Engine ───────────────────────────────

  async autoEscalateUnresolvedComplaints(systemUserId: string) {
    const cutoffDate = new Date(Date.now() - 48 * 60 * 60 * 1000); // 48 hours ago
    const overdue = await this.repo.findUnresolvedComplaintsOverdue(cutoffDate);

    logger.info({ count: overdue.length, cutoffDate }, 'Running SLA auto-escalation check');

    const escalatedIds: string[] = [];

    for (const c of overdue) {
      await this.repo.escalateComplaint(
        c.id,
        systemUserId,
        'Auto-escalated to College Administration: SLA breached (>48 hours unresolved)',
      );

      // Create Admin Notification in DB
      const admins = await prisma.user.findMany({
        where: { role: Role.ADMIN, isActive: true },
        select: { id: true },
      });

      for (const admin of admins) {
        await prisma.notification.create({
          data: {
            userId: admin.id,
            title: `[ESCALATION] Complaint #${c.id.slice(0, 8)} breached SLA`,
            body: `Complaint '${c.title}' in block '${c.block.name}' has been unresolved for >48 hours and is escalated.`,
            type: NotificationType.ESCALATION,
            referenceId: c.id,
          },
        });
      }

      await createAuditLog({
        userId: systemUserId,
        action: 'COMPLAINT_AUTO_ESCALATED',
        entityType: 'complaint',
        entityId: c.id,
        details: { title: c.title, blockId: c.blockId, hoursOverdue: 48 },
      });

      escalatedIds.push(c.id);
    }

    return {
      escalatedCount: escalatedIds.length,
      escalatedIds,
    };
  }
}

export const messService = new MessService();
