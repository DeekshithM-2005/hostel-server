import { prisma } from '../../config/database';
import { Complaint, ComplaintStatus, ComplaintType, Priority, Prisma } from '@prisma/client';

export interface CreateComplaintParams {
  type: ComplaintType;
  studentId: string;
  blockId: string;
  roomId?: string | null;
  category: string;
  subcategory?: string | null;
  title: string;
  description: string;
  isAnonymous?: boolean;
  priority?: Priority;
  attachments?: {
    storageKey: string;
    originalName: string;
    mimeType: string;
    sizeBytes: number;
  }[];
}

export interface ComplaintFilterParams {
  where: Prisma.ComplaintWhereInput;
  skip: number;
  take: number;
  orderBy: Prisma.ComplaintOrderByWithRelationInput;
}

export class ComplaintsRepository {
  async findStudentActiveAllocation(studentId: string) {
    return prisma.userRoomAllocation.findFirst({
      where: { userId: studentId, isActive: true },
      include: {
        room: true,
        block: {
          include: { warden: true },
        },
      },
    });
  }

  async createComplaint(data: CreateComplaintParams): Promise<Complaint> {
    return prisma.complaint.create({
      data: {
        type: data.type,
        studentId: data.studentId,
        blockId: data.blockId,
        roomId: data.roomId || null,
        category: data.category,
        subcategory: data.subcategory || null,
        title: data.title,
        description: data.description,
        isAnonymous: data.isAnonymous ?? false,
        priority: data.priority ?? Priority.MEDIUM,
        status: ComplaintStatus.OPEN,
        attachments:
          data.attachments && data.attachments.length > 0
            ? {
                create: data.attachments.map((att) => ({
                  storageKey: att.storageKey,
                  originalName: att.originalName,
                  mimeType: att.mimeType,
                  sizeBytes: att.sizeBytes,
                })),
              }
            : undefined,
        history: {
          create: {
            oldStatus: ComplaintStatus.OPEN,
            newStatus: ComplaintStatus.OPEN,
            changedBy: data.studentId,
            comment: 'Complaint created',
          },
        },
      },
      include: {
        attachments: true,
        block: true,
        room: true,
      },
    });
  }

  async findComplaintById(id: string) {
    return prisma.complaint.findUnique({
      where: { id },
      include: {
        student: {
          select: { id: true, firstName: true, lastName: true, email: true, phone: true },
        },
        block: {
          select: { id: true, name: true, code: true, wardenId: true, messManagerId: true },
        },
        room: { select: { id: true, number: true, floor: true } },
        assignee: { select: { id: true, firstName: true, lastName: true, email: true } },
        resolver: { select: { id: true, firstName: true, lastName: true, email: true } },
        attachments: true,
        comments: {
          orderBy: { createdAt: 'asc' },
          include: {
            user: { select: { id: true, firstName: true, lastName: true, role: true } },
          },
        },
        history: {
          orderBy: { createdAt: 'desc' },
          include: {
            user: { select: { id: true, firstName: true, lastName: true, role: true } },
          },
        },
        _count: { select: { upvotes: true } },
      },
    });
  }

  async findComplaints(params: ComplaintFilterParams) {
    const [total, items] = await Promise.all([
      prisma.complaint.count({ where: params.where }),
      prisma.complaint.findMany({
        where: params.where,
        skip: params.skip,
        take: params.take,
        orderBy: params.orderBy,
        include: {
          student: { select: { id: true, firstName: true, lastName: true, email: true } },
          block: { select: { id: true, name: true, code: true } },
          room: { select: { id: true, number: true } },
          assignee: { select: { id: true, firstName: true, lastName: true } },
          attachments: { select: { id: true, storageKey: true, mimeType: true } },
          _count: { select: { comments: true, upvotes: true } },
        },
      }),
    ]);

    return { total, items };
  }

  async updateComplaintStatus(
    id: string,
    data: {
      newStatus: ComplaintStatus;
      oldStatus: ComplaintStatus;
      changedBy: string;
      comment?: string;
      assignedTo?: string | null;
      resolvedBy?: string | null;
      resolvedAt?: Date | null;
    },
  ) {
    return prisma.$transaction([
      prisma.complaint.update({
        where: { id },
        data: {
          status: data.newStatus,
          assignedTo: data.assignedTo !== undefined ? data.assignedTo : undefined,
          resolvedBy: data.resolvedBy !== undefined ? data.resolvedBy : undefined,
          resolvedAt: data.resolvedAt !== undefined ? data.resolvedAt : undefined,
          escalatedAt: data.newStatus === ComplaintStatus.ESCALATED ? new Date() : undefined,
        },
      }),
      prisma.complaintStatusHistory.create({
        data: {
          complaintId: id,
          oldStatus: data.oldStatus,
          newStatus: data.newStatus,
          changedBy: data.changedBy,
          comment: data.comment || null,
        },
      }),
    ]);
  }

  async countReopenTransitions(complaintId: string): Promise<number> {
    return prisma.complaintStatusHistory.count({
      where: {
        complaintId,
        newStatus: ComplaintStatus.REOPENED,
      },
    });
  }

  async addComment(complaintId: string, userId: string, content: string, isInternal = false) {
    return prisma.complaintComment.create({
      data: {
        complaintId,
        userId,
        content,
        isInternal,
      },
      include: {
        user: { select: { id: true, firstName: true, lastName: true, role: true } },
      },
    });
  }

  async findComments(complaintId: string, includeInternal = true) {
    return prisma.complaintComment.findMany({
      where: {
        complaintId,
        ...(includeInternal ? {} : { isInternal: false }),
      },
      orderBy: { createdAt: 'asc' },
      include: {
        user: { select: { id: true, firstName: true, lastName: true, role: true } },
      },
    });
  }

  async addAttachment(
    complaintId: string,
    data: { storageKey: string; originalName: string; mimeType: string; sizeBytes: number },
  ) {
    return prisma.complaintAttachment.create({
      data: {
        complaintId,
        storageKey: data.storageKey,
        originalName: data.originalName,
        mimeType: data.mimeType,
        sizeBytes: data.sizeBytes,
      },
    });
  }

  async findAttachments(complaintId: string) {
    return prisma.complaintAttachment.findMany({
      where: { complaintId },
      orderBy: { createdAt: 'asc' },
    });
  }

  async countAttachments(complaintId: string): Promise<number> {
    return prisma.complaintAttachment.count({
      where: { complaintId },
    });
  }
}

export const complaintsRepository = new ComplaintsRepository();
