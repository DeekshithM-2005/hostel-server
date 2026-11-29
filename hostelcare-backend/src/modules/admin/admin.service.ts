import { adminRepository, AdminRepository } from './admin.repository';
import { escalationService, EscalationService } from '../complaints/escalation.service';
import { createAuditLog } from '../../utils/audit';
import { NotFoundError, BadRequestError } from '../../shared/errors';
import { QueryAuditLogsInput, QueryAdminUsersInput } from './admin.schema';
import { Prisma } from '@prisma/client';

export class AdminService {
  constructor(
    private readonly repo: AdminRepository = adminRepository,
    private readonly escalation: EscalationService = escalationService,
  ) {}

  async triggerEscalationCheck(adminId: string) {
    const result = await this.escalation.runSlaEscalationCheck(adminId);
    await createAuditLog({
      userId: adminId,
      action: 'MANUAL_SLA_ESCALATION_TRIGGERED',
      entityType: 'system',
      details: {
        escalatedCount: result.escalatedCount,
        warnedCount: result.warnedCount,
      },
    });
    return result;
  }

  async getEscalatedComplaints(page = 1, limit = 20) {
    const skip = (page - 1) * limit;
    const { total, items } = await this.repo.findEscalatedComplaints(skip, limit);
    return {
      items,
      meta: {
        page,
        limit,
        total,
        totalPages: Math.ceil(total / limit),
      },
    };
  }

  async revealAnonymousIdentity(complaintId: string, adminId: string) {
    const complaint = await this.repo.findComplaintById(complaintId);
    if (!complaint) {
      throw new NotFoundError('Complaint not found');
    }

    if (!complaint.isAnonymous) {
      throw new BadRequestError('Complaint was not submitted anonymously');
    }

    if (!complaint.student) {
      throw new NotFoundError('Complainant student record not found');
    }

    // MANDATORY AUDIT TRAIL: Every deanonymization must be permanently logged
    await createAuditLog({
      userId: adminId,
      action: 'ANONYMOUS_IDENTITY_REVEALED',
      entityType: 'complaint',
      entityId: complaintId,
      details: {
        revealedStudentId: complaint.student.id,
        revealedStudentEmail: complaint.student.email,
        complaintTitle: complaint.title,
      },
    });

    return {
      complaintId,
      isAnonymous: true,
      student: complaint.student,
    };
  }

  async getAuditLogs(query: QueryAuditLogsInput) {
    const page = query.page;
    const limit = query.limit;
    const skip = (page - 1) * limit;

    const where: Prisma.AuditLogWhereInput = {};
    if (query.action) where.action = { contains: query.action, mode: 'insensitive' };
    if (query.entityType) where.entityType = query.entityType;
    if (query.userId) where.userId = query.userId;

    const { total, items } = await this.repo.findAuditLogs({ where, skip, take: limit });

    return {
      items,
      meta: {
        page,
        limit,
        total,
        totalPages: Math.ceil(total / limit),
      },
    };
  }

  async getUsers(query: QueryAdminUsersInput) {
    const page = query.page;
    const limit = query.limit;
    const skip = (page - 1) * limit;

    const where: Prisma.UserWhereInput = {};
    if (query.role) where.role = query.role;
    if (query.isActive !== undefined) where.isActive = query.isActive;

    const { total, items } = await this.repo.findUsers({ where, skip, take: limit });

    return {
      items,
      meta: {
        page,
        limit,
        total,
        totalPages: Math.ceil(total / limit),
      },
    };
  }

  async updateUserStatus(userId: string, isActive: boolean, adminId: string) {
    const updated = await this.repo.updateUserStatus(userId, isActive);

    await createAuditLog({
      userId: adminId,
      action: isActive ? 'USER_ACCOUNT_ACTIVATED' : 'USER_ACCOUNT_DEACTIVATED',
      entityType: 'user',
      entityId: userId,
      details: { isActive },
    });

    return updated;
  }

  async getAnalyticsOverview() {
    return this.repo.getAnalyticsOverview();
  }

  async getComplaintsByCategory() {
    return this.repo.getComplaintsByCategory();
  }

  async getSlaBreaches() {
    return this.repo.getSlaBreaches();
  }

  async getMessRatingTrends() {
    return this.repo.getMessRatingTrends();
  }
}

export const adminService = new AdminService();
