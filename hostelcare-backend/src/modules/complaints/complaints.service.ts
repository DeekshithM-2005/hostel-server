import { complaintsRepository, ComplaintsRepository } from './complaints.repository';
import { prisma } from '../../config/database';
import {
  CreateRoomComplaintInput,
  UpdateComplaintStatusInput,
  QueryComplaintsInput,
} from './complaints.schema';
import { uploadService } from '../../services/upload.service';
import { notificationsService } from '../notifications/notifications.service';
import { createAuditLog } from '../../utils/audit';
import { UPLOAD, COMPLAINT } from '../../shared/constants';
import { Role, ComplaintStatus, ComplaintType, Prisma } from '@prisma/client';
import { BadRequestError, ForbiddenError, NotFoundError } from '../../shared/errors';

// Valid status transitions map
const VALID_TRANSITIONS: Record<ComplaintStatus, ComplaintStatus[]> = {
  [ComplaintStatus.OPEN]: [
    ComplaintStatus.ASSIGNED,
    ComplaintStatus.IN_PROGRESS,
    ComplaintStatus.ESCALATED,
    ComplaintStatus.CLOSED,
  ],
  [ComplaintStatus.ASSIGNED]: [
    ComplaintStatus.IN_PROGRESS,
    ComplaintStatus.ESCALATED,
    ComplaintStatus.RESOLVED,
  ],
  [ComplaintStatus.IN_PROGRESS]: [ComplaintStatus.RESOLVED, ComplaintStatus.ESCALATED],
  [ComplaintStatus.RESOLVED]: [ComplaintStatus.CLOSED, ComplaintStatus.REOPENED],
  [ComplaintStatus.REOPENED]: [
    ComplaintStatus.IN_PROGRESS,
    ComplaintStatus.ASSIGNED,
    ComplaintStatus.RESOLVED,
  ],
  [ComplaintStatus.ESCALATED]: [
    ComplaintStatus.IN_PROGRESS,
    ComplaintStatus.RESOLVED,
    ComplaintStatus.ASSIGNED,
  ],
  [ComplaintStatus.CLOSED]: [], // terminal
};

export class ComplaintsService {
  constructor(private readonly repo: ComplaintsRepository = complaintsRepository) {}

  /**
   * Create a room maintenance complaint. Auto-routes to the student's assigned warden.
   */
  async createRoomComplaint(
    studentId: string,
    input: CreateRoomComplaintInput,
    files: Express.Multer.File[] = [],
  ) {
    // 1. Resolve student's active room allocation
    const allocation = await this.repo.findStudentActiveAllocation(studentId);
    if (!allocation) {
      throw new BadRequestError(
        'You must have an active hostel room allocation to raise a room issue complaint.',
      );
    }

    // 2. Validate attachments (max 3, max 2MB, magic bytes)
    if (files.length > UPLOAD.MAX_ATTACHMENTS_PER_COMPLAINT) {
      throw new BadRequestError(
        `Maximum ${UPLOAD.MAX_ATTACHMENTS_PER_COMPLAINT} attachments allowed per complaint.`,
      );
    }

    const processedAttachments: {
      storageKey: string;
      originalName: string;
      mimeType: string;
      sizeBytes: number;
    }[] = [];

    for (const file of files) {
      const processed = await uploadService.processAndSaveImage(file, 'complaints');
      processedAttachments.push({
        storageKey: processed.storageKey,
        originalName: processed.originalName,
        mimeType: processed.mimeType,
        sizeBytes: processed.sizeBytes,
      });
    }

    // 3. Create complaint
    const complaint = await this.repo.createComplaint({
      type: ComplaintType.ROOM,
      studentId,
      blockId: allocation.blockId,
      roomId: allocation.roomId,
      category: input.category,
      subcategory: input.subcategory,
      title: input.title,
      description: input.description,
      priority: input.priority,
      isAnonymous: false,
      attachments: processedAttachments,
    });

    await createAuditLog({
      userId: studentId,
      action: 'ROOM_COMPLAINT_CREATED',
      entityType: 'complaint',
      entityId: complaint.id,
      details: {
        category: complaint.category,
        priority: complaint.priority,
        blockId: allocation.blockId,
        roomId: allocation.roomId,
        attachmentsCount: processedAttachments.length,
      },
    });

    // 4. Trigger FCM & In-App Notification to Block Warden
    await notificationsService.notifyComplaintCreated({
      id: complaint.id,
      type: ComplaintType.ROOM,
      title: complaint.title,
      category: complaint.category,
      priority: complaint.priority,
      blockId: allocation.blockId,
      studentId,
    });

    return complaint;
  }

  /**
   * List complaints with pagination, filtering, and strict role scoping.
   */
  async getComplaints(user: { id: string; role: Role }, query: QueryComplaintsInput) {
    const where: Prisma.ComplaintWhereInput = {};

    // 1. Role-based scoping
    if (user.role === Role.STUDENT) {
      where.studentId = user.id;
    } else if (user.role === Role.WARDEN) {
      // Find all blocks where user is warden
      const blocks = await prisma.block.findMany({
        where: { wardenId: user.id },
        select: { id: true },
      });
      where.blockId = { in: blocks.map((b) => b.id) };
    } else if (user.role === Role.STAFF) {
      where.assignedTo = user.id;
    } else if (user.role === Role.MESS_MANAGER) {
      const blocks = await prisma.block.findMany({
        where: { messManagerId: user.id },
        select: { id: true },
      });
      where.blockId = { in: blocks.map((b) => b.id) };
      where.type = ComplaintType.MESS;
    }
    // ADMIN has unrestricted view

    // 2. Query filters
    if (query.type) where.type = query.type;
    if (query.status) where.status = query.status;
    if (query.category) where.category = query.category;
    if (query.priority) where.priority = query.priority;
    if (query.blockId) {
      // If warden specified a blockId, ensure it belongs to their scope
      if (user.role === Role.WARDEN) {
        where.blockId = query.blockId;
      } else if (user.role === Role.ADMIN) {
        where.blockId = query.blockId;
      }
    }

    // 3. Pagination & Sorting
    const page = query.page;
    const limit = query.limit;
    const skip = (page - 1) * limit;

    const orderBy: Prisma.ComplaintOrderByWithRelationInput = {
      [query.sortBy]: query.sortOrder,
    };

    const { total, items } = await this.repo.findComplaints({
      where,
      skip,
      take: limit,
      orderBy,
    });

    // Anonymize mess complaints if requester is not ADMIN
    const sanitizedItems = items.map((item) => {
      if (item.isAnonymous && user.role !== Role.ADMIN) {
        return {
          ...item,
          student: item.student
            ? { id: null, firstName: 'Anonymous', lastName: 'Student', email: null }
            : null,
        };
      }
      return item;
    });

    return {
      items: sanitizedItems,
      meta: {
        page,
        limit,
        total,
        totalPages: Math.ceil(total / limit),
      },
    };
  }

  /**
   * Get complaint detail with ownership and role-based scope checks (anti-IDOR).
   */
  async getComplaintById(id: string, user: { id: string; role: Role }) {
    const complaint = await this.repo.findComplaintById(id);
    if (!complaint) {
      throw new NotFoundError('Complaint not found');
    }

    // Verify scope
    if (user.role === Role.STUDENT) {
      if (complaint.studentId !== user.id) {
        throw new ForbiddenError('You can only view your own complaints');
      }
    } else if (user.role === Role.WARDEN) {
      if (complaint.block.wardenId !== user.id) {
        throw new ForbiddenError('You are not the assigned warden for this hostel block');
      }
    } else if (user.role === Role.MESS_MANAGER) {
      if (complaint.type !== ComplaintType.MESS || complaint.block.messManagerId !== user.id) {
        throw new ForbiddenError('You are not the assigned mess manager for this hostel block');
      }
    } else if (user.role === Role.STAFF) {
      if (complaint.assignedTo !== user.id) {
        throw new ForbiddenError('You can only view complaints assigned to you');
      }
    }

    // Anonymize mess complaint identity for non-admin roles
    if (complaint.isAnonymous && user.role !== Role.ADMIN) {
      complaint.studentId = null;
      if (complaint.student) {
        complaint.student = {
          id: 'anonymous-id',
          firstName: 'Anonymous',
          lastName: 'Student',
          email: 'anonymous@hostelcare.internal',
          phone: null,
        };
      }
    }

    // If requester is a student, strip internal notes from comments
    if (user.role === Role.STUDENT) {
      complaint.comments = complaint.comments.filter((c) => !c.isInternal);
    }

    // Generate signed URLs for attachments
    const attachmentsWithSignedUrls = (complaint.attachments || []).map((att) => ({
      ...att,
      signedUrl: uploadService.generateSignedUrl(att.storageKey),
    }));

    return {
      ...complaint,
      attachments: attachmentsWithSignedUrls,
    };
  }

  /**
   * Update complaint status with strict state machine transition validation.
   */
  async updateStatus(
    complaintId: string,
    user: { id: string; role: Role },
    input: UpdateComplaintStatusInput,
  ) {
    const complaint = await this.repo.findComplaintById(complaintId);
    if (!complaint) {
      throw new NotFoundError('Complaint not found');
    }

    // 1. Role permission to update status
    if (user.role === Role.STUDENT) {
      // Students can only CLOSE a resolved complaint
      if (input.status !== ComplaintStatus.CLOSED || complaint.studentId !== user.id) {
        throw new ForbiddenError('Students can only close their own resolved complaints');
      }
    } else if (user.role === Role.WARDEN) {
      if (complaint.block.wardenId !== user.id) {
        throw new ForbiddenError('You are not the assigned warden for this block');
      }
    } else if (user.role === Role.MESS_MANAGER) {
      if (complaint.type !== ComplaintType.MESS || complaint.block.messManagerId !== user.id) {
        throw new ForbiddenError('You are not the assigned mess manager for this block');
      }
    } else if (user.role === Role.STAFF) {
      if (complaint.assignedTo !== user.id) {
        throw new ForbiddenError('You are not assigned to this complaint');
      }
    } else if (user.role !== Role.ADMIN) {
      throw new ForbiddenError('Unauthorized to update complaint status');
    }

    // 2. Validate state machine transition
    const allowedNextStatuses = VALID_TRANSITIONS[complaint.status] || [];
    if (!allowedNextStatuses.includes(input.status)) {
      throw new BadRequestError(
        `Invalid status transition from '${complaint.status}' to '${input.status}'.`,
      );
    }

    // 3. Additional transition-specific validations
    let assignedTo = undefined;
    let resolvedBy = undefined;
    let resolvedAt = undefined;

    if (input.status === ComplaintStatus.ASSIGNED) {
      if (!input.assignedTo) {
        throw new BadRequestError('Assignee staff user ID is required when assigning a ticket');
      }
      const staffUser = await prisma.user.findUnique({ where: { id: input.assignedTo } });
      if (!staffUser || staffUser.role !== Role.STAFF) {
        throw new BadRequestError('Assigned user must exist and have the STAFF role');
      }
      assignedTo = input.assignedTo;
    }

    if (input.status === ComplaintStatus.RESOLVED) {
      resolvedBy = user.id;
      resolvedAt = new Date();
    }

    // 4. Update status and record history
    await this.repo.updateComplaintStatus(complaintId, {
      oldStatus: complaint.status,
      newStatus: input.status,
      changedBy: user.id,
      comment: input.comment,
      assignedTo,
      resolvedBy,
      resolvedAt,
    });

    await createAuditLog({
      userId: user.id,
      action: 'COMPLAINT_STATUS_UPDATED',
      entityType: 'complaint',
      entityId: complaintId,
      details: {
        oldStatus: complaint.status,
        newStatus: input.status,
        comment: input.comment,
        assignedTo,
      },
    });

    // 5. Trigger In-App & FCM Push Notification on status change
    await notificationsService.notifyStatusChanged({
      complaintId,
      studentId: complaint.studentId,
      assignedTo: assignedTo ?? complaint.assignedTo,
      oldStatus: complaint.status,
      newStatus: input.status,
      changedByUserId: user.id,
      comment: input.comment,
    });

    return this.getComplaintById(complaintId, user);
  }

  /**
   * Reopen a resolved complaint within 7 days (max 1 reopen allowed).
   */
  async reopenComplaint(complaintId: string, studentId: string, comment: string) {
    const complaint = await this.repo.findComplaintById(complaintId);
    if (!complaint) {
      throw new NotFoundError('Complaint not found');
    }

    if (complaint.studentId !== studentId) {
      throw new ForbiddenError('You can only reopen your own complaints');
    }

    if (complaint.status !== ComplaintStatus.RESOLVED) {
      throw new BadRequestError(
        `Only RESOLVED complaints can be reopened. Current status: '${complaint.status}'`,
      );
    }

    // 7-day SLA check
    if (!complaint.resolvedAt) {
      throw new BadRequestError('Complaint does not have a recorded resolution timestamp');
    }

    const elapsedMs = Date.now() - complaint.resolvedAt.getTime();
    const maxElapsedMs = COMPLAINT.AUTO_CLOSE_DAYS * 24 * 60 * 60 * 1000; // 7 days

    if (elapsedMs > maxElapsedMs) {
      throw new BadRequestError(
        'Complaints can only be reopened within 7 days of resolution. Please submit a new complaint.',
      );
    }

    // Max reopens check (max 1)
    const reopensCount = await this.repo.countReopenTransitions(complaintId);
    if (reopensCount >= COMPLAINT.MAX_REOPENS) {
      throw new BadRequestError(
        'This complaint has already been reopened once. Please submit a new complaint.',
      );
    }

    await this.repo.updateComplaintStatus(complaintId, {
      oldStatus: ComplaintStatus.RESOLVED,
      newStatus: ComplaintStatus.REOPENED,
      changedBy: studentId,
      comment,
    });

    await createAuditLog({
      userId: studentId,
      action: 'COMPLAINT_REOPENED',
      entityType: 'complaint',
      entityId: complaintId,
      details: { comment },
    });

    // Notify staff & warden
    await notificationsService.notifyStatusChanged({
      complaintId,
      studentId,
      assignedTo: complaint.assignedTo,
      oldStatus: ComplaintStatus.RESOLVED,
      newStatus: ComplaintStatus.REOPENED,
      changedByUserId: studentId,
      comment,
    });

    return this.getComplaintById(complaintId, { id: studentId, role: Role.STUDENT });
  }

  /**
   * Add a comment to a complaint.
   */
  async addComment(
    complaintId: string,
    user: { id: string; role: Role },
    content: string,
    isInternal = false,
  ) {
    // Verify caller has permission to view the complaint
    await this.getComplaintById(complaintId, user);

    // Students can NEVER post internal notes
    const safeInternal = user.role === Role.STUDENT ? false : isInternal;

    const comment = await this.repo.addComment(complaintId, user.id, content, safeInternal);

    await createAuditLog({
      userId: user.id,
      action: 'COMPLAINT_COMMENT_ADDED',
      entityType: 'complaint_comment',
      entityId: comment.id,
      details: { complaintId, isInternal: safeInternal },
    });

    // Trigger Notification & FCM push
    await notificationsService.notifyCommentAdded({
      complaintId,
      authorId: user.id,
      authorName: `${comment.user?.firstName || 'User'}`,
      isInternal: safeInternal,
      content,
    });

    return comment;
  }

  /**
   * List comments for a complaint.
   */
  async getComments(complaintId: string, user: { id: string; role: Role }) {
    await this.getComplaintById(complaintId, user);
    const includeInternal = user.role !== Role.STUDENT;
    return this.repo.findComments(complaintId, includeInternal);
  }

  /**
   * Upload additional attachments to an existing complaint.
   */
  async addAttachments(
    complaintId: string,
    user: { id: string; role: Role },
    files: Express.Multer.File[] = [],
  ) {
    const complaint = await this.getComplaintById(complaintId, user);
    if (!complaint) throw new NotFoundError('Complaint not found');

    if (complaint.status === ComplaintStatus.CLOSED) {
      throw new BadRequestError('Cannot add attachments to a closed complaint');
    }

    if (!files || files.length === 0) {
      throw new BadRequestError('At least one attachment file is required');
    }

    const currentCount = await this.repo.countAttachments(complaintId);
    if (currentCount + files.length > UPLOAD.MAX_ATTACHMENTS_PER_COMPLAINT) {
      throw new BadRequestError(
        `Adding ${files.length} file(s) exceeds maximum allowed ${UPLOAD.MAX_ATTACHMENTS_PER_COMPLAINT} attachments per complaint (current: ${currentCount})`,
      );
    }

    const savedAttachments = [];
    for (const file of files) {
      const processed = await uploadService.processAndSaveImage(file, 'complaints');
      const attachment = await this.repo.addAttachment(complaintId, {
        storageKey: processed.storageKey,
        originalName: processed.originalName,
        mimeType: processed.mimeType,
        sizeBytes: processed.sizeBytes,
      });

      savedAttachments.push({
        ...attachment,
        signedUrl: processed.signedUrl,
      });
    }

    await createAuditLog({
      userId: user.id,
      action: 'COMPLAINT_ATTACHMENTS_ADDED',
      entityType: 'complaint',
      entityId: complaintId,
      details: { addedCount: files.length },
    });

    return savedAttachments;
  }

  /**
   * List attachments with fresh signed URLs.
   */
  async getAttachments(complaintId: string, user: { id: string; role: Role }) {
    await this.getComplaintById(complaintId, user);
    const attachments = await this.repo.findAttachments(complaintId);
    return attachments.map((att) => ({
      ...att,
      signedUrl: uploadService.generateSignedUrl(att.storageKey),
    }));
  }
}

export const complaintsService = new ComplaintsService();
