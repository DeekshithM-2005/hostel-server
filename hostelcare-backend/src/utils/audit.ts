import { Prisma } from '@prisma/client';
import { prisma } from '../config/database';
import { logger } from './logger';

export interface AuditLogData {
  userId?: string | null;
  action: string;
  entityType: string;
  entityId?: string | null;
  details?: Record<string, unknown>;
  ipAddress?: string | null;
  userAgent?: string | null;
}

/**
 * Record an entry in the immutable audit log table.
 * Strips any sensitive credentials before storing.
 */
export async function createAuditLog(data: AuditLogData): Promise<void> {
  try {
    // Sanitize details to never persist secrets
    const sanitizedDetails = data.details ? { ...data.details } : {};
    delete sanitizedDetails.password;
    delete sanitizedDetails.passwordHash;
    delete sanitizedDetails.token;
    delete sanitizedDetails.refreshToken;
    delete sanitizedDetails.otp;

    await prisma.auditLog.create({
      data: {
        userId: data.userId || null,
        action: data.action,
        entityType: data.entityType,
        entityId: data.entityId || null,
        details: sanitizedDetails as Prisma.InputJsonValue,
        ipAddress: data.ipAddress || null,
        userAgent: data.userAgent || null,
      },
    });
  } catch (err) {
    // Audit log failure should be logged but not crash the main transaction
    logger.error({ err, action: data.action }, 'Failed to write audit log');
  }
}
