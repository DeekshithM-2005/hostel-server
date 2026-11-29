import { prisma } from '../../config/database';
import {
  MessMenu,
  MessRating,
  MealType,
  Complaint,
  Block,
  ComplaintStatus,
  ComplaintUpvote,
  Prisma,
} from '@prisma/client';

export class MessRepository {
  // ─── Menu Operations ──────────────────────────────────────────

  async findMenuById(id: string) {
    return prisma.messMenu.findUnique({
      where: { id },
      include: {
        block: {
          select: { id: true, name: true, code: true, messManagerId: true, wardenId: true },
        },
        creator: { select: { id: true, firstName: true, lastName: true, email: true } },
        ratings: true,
      },
    });
  }

  async findMenuByBlockDateAndType(
    blockId: string,
    menuDate: Date,
    mealType: MealType,
  ): Promise<MessMenu | null> {
    return prisma.messMenu.findUnique({
      where: {
        blockId_menuDate_mealType: {
          blockId,
          menuDate,
          mealType,
        },
      },
    });
  }

  async findMenusByBlockAndDate(blockId: string, menuDate: Date) {
    return prisma.messMenu.findMany({
      where: {
        blockId,
        menuDate,
      },
      include: {
        creator: { select: { id: true, firstName: true, lastName: true } },
        ratings: {
          select: { id: true, rating: true, comment: true, createdAt: true },
        },
      },
      orderBy: { mealType: 'asc' },
    });
  }

  async createMenu(data: {
    blockId: string;
    menuDate: Date;
    mealType: MealType;
    items: string[];
    createdBy: string;
  }): Promise<MessMenu> {
    return prisma.messMenu.create({
      data: {
        blockId: data.blockId,
        menuDate: data.menuDate,
        mealType: data.mealType,
        items: data.items as unknown as Prisma.InputJsonValue,
        createdBy: data.createdBy,
      },
    });
  }

  async updateMenu(id: string, items: string[]): Promise<MessMenu> {
    return prisma.messMenu.update({
      where: { id },
      data: {
        items: items as unknown as Prisma.InputJsonValue,
      },
    });
  }

  async deleteMenu(id: string): Promise<MessMenu> {
    return prisma.messMenu.delete({
      where: { id },
    });
  }

  // ─── Ratings Operations ───────────────────────────────────────

  async findRating(menuId: string, studentId: string): Promise<MessRating | null> {
    return prisma.messRating.findUnique({
      where: {
        menuId_studentId: {
          menuId,
          studentId,
        },
      },
    });
  }

  async upsertRating(
    menuId: string,
    studentId: string,
    rating: number,
    comment?: string,
  ): Promise<MessRating> {
    return prisma.messRating.upsert({
      where: {
        menuId_studentId: {
          menuId,
          studentId,
        },
      },
      update: {
        rating,
        comment: comment || null,
      },
      create: {
        menuId,
        studentId,
        rating,
        comment: comment || null,
      },
    });
  }

  async getAggregatedRatings(menuId: string) {
    const ratings = await prisma.messRating.findMany({
      where: { menuId },
      select: {
        rating: true,
        comment: true,
        createdAt: true,
        student: { select: { firstName: true, lastName: true } },
      },
      orderBy: { createdAt: 'desc' },
    });

    const totalRatings = ratings.length;
    if (totalRatings === 0) {
      return {
        totalRatings: 0,
        averageRating: 0,
        distribution: { 1: 0, 2: 0, 3: 0, 4: 0, 5: 0 },
        recentComments: [],
      };
    }

    const sum = ratings.reduce((acc, r) => acc + r.rating, 0);
    const averageRating = Number((sum / totalRatings).toFixed(2));

    const distribution: Record<number, number> = { 1: 0, 2: 0, 3: 0, 4: 0, 5: 0 };
    for (const r of ratings) {
      distribution[r.rating] = (distribution[r.rating] || 0) + 1;
    }

    const recentComments = ratings
      .filter((r) => r.comment && r.comment.trim().length > 0)
      .slice(0, 10)
      .map((r) => ({
        rating: r.rating,
        comment: r.comment,
        studentName: `${r.student.firstName} ${r.student.lastName.slice(0, 1)}.`,
        createdAt: r.createdAt,
      }));

    return {
      totalRatings,
      averageRating,
      distribution,
      recentComments,
    };
  }

  // ─── Upvotes Operations ───────────────────────────────────────

  async findUpvote(complaintId: string, userId: string): Promise<ComplaintUpvote | null> {
    return prisma.complaintUpvote.findUnique({
      where: {
        complaintId_userId: {
          complaintId,
          userId,
        },
      },
    });
  }

  async createUpvote(complaintId: string, userId: string): Promise<ComplaintUpvote> {
    return prisma.complaintUpvote.create({
      data: {
        complaintId,
        userId,
      },
    });
  }

  async deleteUpvote(complaintId: string, userId: string): Promise<{ count: number }> {
    return prisma.complaintUpvote.deleteMany({
      where: {
        complaintId,
        userId,
      },
    });
  }

  async countUpvotes(complaintId: string): Promise<number> {
    return prisma.complaintUpvote.count({
      where: { complaintId },
    });
  }

  // ─── Escalation Operations ────────────────────────────────────

  async findUnresolvedComplaintsOverdue(
    cutoffDate: Date,
  ): Promise<(Complaint & { block: Block })[]> {
    return prisma.complaint.findMany({
      where: {
        status: {
          in: [ComplaintStatus.OPEN, ComplaintStatus.ASSIGNED, ComplaintStatus.IN_PROGRESS],
        },
        createdAt: { lt: cutoffDate },
      },
      include: {
        block: true,
      },
    });
  }

  async escalateComplaint(
    complaintId: string,
    systemUserId: string,
    reason: string,
  ): Promise<void> {
    const complaint = await prisma.complaint.findUnique({
      where: { id: complaintId },
      select: { status: true },
    });

    if (!complaint) return;

    await prisma.$transaction([
      prisma.complaint.update({
        where: { id: complaintId },
        data: {
          status: ComplaintStatus.ESCALATED,
          escalatedAt: new Date(),
        },
      }),
      prisma.complaintStatusHistory.create({
        data: {
          complaintId,
          oldStatus: complaint.status,
          newStatus: ComplaintStatus.ESCALATED,
          changedBy: systemUserId,
          comment: reason,
        },
      }),
    ]);
  }
}

export const messRepository = new MessRepository();
