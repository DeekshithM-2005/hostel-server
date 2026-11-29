import { prisma } from '../../config/database';
import { notificationsService } from '../notifications/notifications.service';
import { createAuditLog } from '../../utils/audit';
import { logger } from '../../utils/logger';
import { ComplaintStatus, Priority } from '@prisma/client';
import { SLA_HOURS } from '../../shared/constants';

export interface EscalationCheckResult {
  totalChecked: number;
  escalatedCount: number;
  warnedCount: number;
  escalatedIds: string[];
}

export class EscalationService {
  /**
   * Run the multi-tier SLA escalation evaluation.
   * Warden → Chief Warden / Administration based on SLA thresholds (e.g. HIGH=24h, MEDIUM=72h).
   */
  async runSlaEscalationCheck(systemUserId?: string): Promise<EscalationCheckResult> {
    const actorId = systemUserId || '00000000-0000-0000-0000-000000000000'; // System pseudo-ID
    const now = new Date();

    // Query active unresolved complaints (OPEN, ASSIGNED, IN_PROGRESS)
    const complaints = await prisma.complaint.findMany({
      where: {
        status: {
          in: [ComplaintStatus.OPEN, ComplaintStatus.ASSIGNED, ComplaintStatus.IN_PROGRESS],
        },
      },
      include: {
        block: {
          select: { id: true, name: true, wardenId: true, messManagerId: true },
        },
        student: {
          select: { id: true, firstName: true, lastName: true, email: true },
        },
      },
    });

    const escalatedIds: string[] = [];
    let warnedCount = 0;

    for (const c of complaints) {
      const elapsedMs = now.getTime() - c.createdAt.getTime();
      const elapsedHours = elapsedMs / (1000 * 60 * 60);

      const slaThresholdHours = SLA_HOURS[c.priority as Priority] || SLA_HOURS.MEDIUM;
      const warningThresholdHours = slaThresholdHours / 2; // 50% SLA mark

      // 1. Full SLA Breach (100% SLA threshold exceeded) -> Escalate to Administration
      if (elapsedHours >= slaThresholdHours) {
        logger.warn(
          {
            complaintId: c.id,
            priority: c.priority,
            elapsedHours: elapsedHours.toFixed(1),
            slaThresholdHours,
          },
          'SLA breached! Auto-escalating complaint to College Administration',
        );

        // Update complaint status to ESCALATED
        await prisma.$transaction([
          prisma.complaint.update({
            where: { id: c.id },
            data: {
              status: ComplaintStatus.ESCALATED,
              escalatedAt: now,
            },
          }),
          prisma.complaintStatusHistory.create({
            data: {
              complaintId: c.id,
              oldStatus: c.status,
              newStatus: ComplaintStatus.ESCALATED,
              changedBy: actorId,
              comment: `SLA breached: unresolved after ${elapsedHours.toFixed(1)}h (threshold: ${slaThresholdHours}h). Auto-escalated to College Administration.`,
            },
          }),
        ]);

        await createAuditLog({
          userId: actorId,
          action: 'COMPLAINT_SLA_ESCALATED',
          entityType: 'complaint',
          entityId: c.id,
          details: {
            title: c.title,
            priority: c.priority,
            blockId: c.blockId,
            elapsedHours: Number(elapsedHours.toFixed(1)),
            slaThresholdHours,
          },
        });

        // Trigger notifications to Admin, Warden, and Student
        await notificationsService.notifyEscalation({
          complaintId: c.id,
          title: c.title,
          blockName: c.block.name,
          priority: c.priority,
          studentId: c.studentId,
          wardenId: c.block.wardenId,
          reason: `Unresolved after ${elapsedHours.toFixed(1)} hours (SLA limit: ${slaThresholdHours} hours)`,
        });

        escalatedIds.push(c.id);
      }
      // 2. SLA Warning / Reminder (50% SLA mark reached while still OPEN)
      else if (elapsedHours >= warningThresholdHours && c.status === ComplaintStatus.OPEN) {
        if (c.block.wardenId) {
          logger.info(
            {
              complaintId: c.id,
              elapsedHours: elapsedHours.toFixed(1),
              warningThresholdHours,
            },
            'Sending SLA warning reminder to Warden',
          );

          await prisma.notification.create({
            data: {
              userId: c.block.wardenId,
              title: `[SLA WARNING] Complaint #${c.id.slice(0, 8)} nearing breach`,
              body: `Complaint '${c.title}' in ${c.block.name} (${c.priority}) has remained unassigned for ${elapsedHours.toFixed(1)}h (50% of SLA).`,
              type: 'COMPLAINT_UPDATE',
              referenceId: c.id,
            },
          });

          warnedCount++;
        }
      }
    }

    logger.info(
      {
        totalChecked: complaints.length,
        escalatedCount: escalatedIds.length,
        warnedCount,
      },
      'SLA escalation evaluation completed',
    );

    return {
      totalChecked: complaints.length,
      escalatedCount: escalatedIds.length,
      warnedCount,
      escalatedIds,
    };
  }
}

export const escalationService = new EscalationService();
