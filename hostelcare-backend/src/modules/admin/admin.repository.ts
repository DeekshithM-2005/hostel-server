import { prisma } from '../../config/database';
import { ComplaintStatus, Prisma } from '@prisma/client';

export class AdminRepository {
  async findAuditLogs(params: { where: Prisma.AuditLogWhereInput; skip: number; take: number }) {
    const [total, items] = await Promise.all([
      prisma.auditLog.count({ where: params.where }),
      prisma.auditLog.findMany({
        where: params.where,
        skip: params.skip,
        take: params.take,
        orderBy: { createdAt: 'desc' },
        include: {
          user: {
            select: { id: true, email: true, firstName: true, lastName: true, role: true },
          },
        },
      }),
    ]);

    return { total, items };
  }

  async findUsers(params: { where: Prisma.UserWhereInput; skip: number; take: number }) {
    const [total, items] = await Promise.all([
      prisma.user.count({ where: params.where }),
      prisma.user.findMany({
        where: params.where,
        skip: params.skip,
        take: params.take,
        orderBy: { createdAt: 'desc' },
        select: {
          id: true,
          email: true,
          firstName: true,
          lastName: true,
          phone: true,
          role: true,
          isActive: true,
          isEmailVerified: true,
          createdAt: true,
        },
      }),
    ]);

    return { total, items };
  }

  async updateUserStatus(id: string, isActive: boolean) {
    return prisma.user.update({
      where: { id },
      data: { isActive },
      select: {
        id: true,
        email: true,
        firstName: true,
        lastName: true,
        role: true,
        isActive: true,
      },
    });
  }

  async findEscalatedComplaints(skip = 0, take = 50) {
    const [total, items] = await Promise.all([
      prisma.complaint.count({ where: { status: ComplaintStatus.ESCALATED } }),
      prisma.complaint.findMany({
        where: { status: ComplaintStatus.ESCALATED },
        skip,
        take,
        orderBy: { escalatedAt: 'desc' },
        include: {
          block: { select: { id: true, name: true, wardenId: true } },
          student: { select: { id: true, firstName: true, lastName: true, email: true } },
          assignee: { select: { id: true, firstName: true, lastName: true } },
        },
      }),
    ]);

    return { total, items };
  }

  async findComplaintById(id: string) {
    return prisma.complaint.findUnique({
      where: { id },
      include: {
        student: {
          select: { id: true, firstName: true, lastName: true, email: true, phone: true },
        },
        block: { select: { id: true, name: true } },
      },
    });
  }

  async getAnalyticsOverview() {
    const [totalComplaints, open, inProgress, resolved, escalated] = await Promise.all([
      prisma.complaint.count(),
      prisma.complaint.count({ where: { status: ComplaintStatus.OPEN } }),
      prisma.complaint.count({
        where: { status: { in: [ComplaintStatus.ASSIGNED, ComplaintStatus.IN_PROGRESS] } },
      }),
      prisma.complaint.count({
        where: { status: { in: [ComplaintStatus.RESOLVED, ComplaintStatus.CLOSED] } },
      }),
      prisma.complaint.count({ where: { status: ComplaintStatus.ESCALATED } }),
    ]);

    // Average resolution time in hours for resolved complaints
    const resolvedComplaints = await prisma.complaint.findMany({
      where: { resolvedAt: { not: null } },
      select: { createdAt: true, resolvedAt: true },
      take: 1000,
    });

    let avgResolutionHours = 0;
    if (resolvedComplaints.length > 0) {
      const totalHours = resolvedComplaints.reduce((acc, curr) => {
        const ms = curr.resolvedAt!.getTime() - curr.createdAt.getTime();
        return acc + ms / (1000 * 60 * 60);
      }, 0);
      avgResolutionHours = Number((totalHours / resolvedComplaints.length).toFixed(1));
    }

    return {
      totalComplaints,
      open,
      inProgress,
      resolved,
      escalated,
      avgResolutionHours,
    };
  }

  async getComplaintsByCategory() {
    const complaints = await prisma.complaint.findMany({
      select: {
        category: true,
        status: true,
        createdAt: true,
        resolvedAt: true,
      },
    });

    const categoryMap: Record<
      string,
      {
        category: string;
        total: number;
        open: number;
        inProgress: number;
        resolved: number;
        escalated: number;
        totalResolutionMs: number;
        resolvedCount: number;
      }
    > = {};

    for (const c of complaints) {
      if (!categoryMap[c.category]) {
        categoryMap[c.category] = {
          category: c.category,
          total: 0,
          open: 0,
          inProgress: 0,
          resolved: 0,
          escalated: 0,
          totalResolutionMs: 0,
          resolvedCount: 0,
        };
      }

      const cat = categoryMap[c.category];
      cat.total++;

      if (c.status === ComplaintStatus.OPEN) cat.open++;
      else if (c.status === ComplaintStatus.ASSIGNED || c.status === ComplaintStatus.IN_PROGRESS) {
        cat.inProgress++;
      } else if (c.status === ComplaintStatus.RESOLVED || c.status === ComplaintStatus.CLOSED) {
        cat.resolved++;
        if (c.resolvedAt) {
          cat.totalResolutionMs += c.resolvedAt.getTime() - c.createdAt.getTime();
          cat.resolvedCount++;
        }
      } else if (c.status === ComplaintStatus.ESCALATED) {
        cat.escalated++;
      }
    }

    return Object.values(categoryMap).map((cat) => ({
      category: cat.category,
      total: cat.total,
      open: cat.open,
      inProgress: cat.inProgress,
      resolved: cat.resolved,
      escalated: cat.escalated,
      avgResolutionHours:
        cat.resolvedCount > 0
          ? Number((cat.totalResolutionMs / (cat.resolvedCount * 3600000)).toFixed(1))
          : 0,
    }));
  }

  async getSlaBreaches() {
    const complaints = await prisma.complaint.findMany({
      select: {
        id: true,
        title: true,
        priority: true,
        status: true,
        createdAt: true,
        escalatedAt: true,
        resolvedAt: true,
        block: { select: { name: true } },
      },
    });

    const slaLimits: Record<string, number> = {
      CRITICAL: 12,
      HIGH: 24,
      MEDIUM: 72,
      LOW: 120,
    };

    let totalBreaches = 0;
    const breachesByPriority: Record<string, { total: number; breached: number }> = {
      CRITICAL: { total: 0, breached: 0 },
      HIGH: { total: 0, breached: 0 },
      MEDIUM: { total: 0, breached: 0 },
      LOW: { total: 0, breached: 0 },
    };

    const recentBreaches: {
      id: string;
      title: string;
      priority: string;
      blockName: string;
      status: string;
      hoursToResolutionOrEscalation: number;
      slaThresholdHours: number;
    }[] = [];

    const now = Date.now();

    for (const c of complaints) {
      const priority = c.priority;
      const limitHours = slaLimits[priority] || 72;

      if (!breachesByPriority[priority]) {
        breachesByPriority[priority] = { total: 0, breached: 0 };
      }
      breachesByPriority[priority].total++;

      const endMs = c.resolvedAt
        ? c.resolvedAt.getTime()
        : c.escalatedAt
          ? c.escalatedAt.getTime()
          : now;
      const elapsedHours = (endMs - c.createdAt.getTime()) / 3600000;

      const isBreached = c.status === ComplaintStatus.ESCALATED || elapsedHours > limitHours;

      if (isBreached) {
        totalBreaches++;
        breachesByPriority[priority].breached++;

        if (recentBreaches.length < 50) {
          recentBreaches.push({
            id: c.id,
            title: c.title,
            priority,
            blockName: c.block.name,
            status: c.status,
            hoursToResolutionOrEscalation: Number(elapsedHours.toFixed(1)),
            slaThresholdHours: limitHours,
          });
        }
      }
    }

    const breachRate =
      complaints.length > 0 ? Number(((totalBreaches / complaints.length) * 100).toFixed(1)) : 0;

    return {
      totalComplaints: complaints.length,
      totalBreaches,
      breachRatePercentage: breachRate,
      breachesByPriority,
      recentBreaches,
    };
  }

  async getMessRatingTrends() {
    const blocks = await prisma.block.findMany({
      include: {
        hostel: { select: { id: true, name: true, code: true } },
        messMenus: {
          include: {
            ratings: {
              select: { rating: true, createdAt: true },
            },
          },
        },
        complaints: {
          where: { type: 'MESS' },
          select: { id: true, category: true, status: true },
        },
      },
    });

    return blocks.map((b) => {
      let totalRatingSum = 0;
      let totalRatingCount = 0;
      const mealSums: Record<string, { sum: number; count: number }> = {
        BREAKFAST: { sum: 0, count: 0 },
        LUNCH: { sum: 0, count: 0 },
        SNACKS: { sum: 0, count: 0 },
        DINNER: { sum: 0, count: 0 },
      };

      for (const menu of b.messMenus) {
        for (const r of menu.ratings) {
          totalRatingSum += r.rating;
          totalRatingCount++;
          if (mealSums[menu.mealType]) {
            mealSums[menu.mealType].sum += r.rating;
            mealSums[menu.mealType].count++;
          }
        }
      }

      const mealTypeAverages: Record<string, number> = {};
      for (const [meal, data] of Object.entries(mealSums)) {
        mealTypeAverages[meal] = data.count > 0 ? Number((data.sum / data.count).toFixed(2)) : 0;
      }

      return {
        hostelId: b.hostel.id,
        hostelName: b.hostel.name,
        hostelCode: b.hostel.code,
        blockId: b.id,
        blockName: b.name,
        averageRating:
          totalRatingCount > 0 ? Number((totalRatingSum / totalRatingCount).toFixed(2)) : 0,
        totalRatings: totalRatingCount,
        mealTypeAverages,
        messComplaintsCount: b.complaints.length,
      };
    });
  }
}

export const adminRepository = new AdminRepository();
