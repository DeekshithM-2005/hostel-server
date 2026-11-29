import { escalationService } from '../modules/complaints/escalation.service';
import { SCHEDULER } from '../shared/constants';
import { logger } from './logger';

let schedulerInterval: NodeJS.Timeout | null = null;

/**
 * Start the periodic background escalation scheduler.
 */
export function startEscalationScheduler(intervalMs = SCHEDULER.ESCALATION_INTERVAL_MS): void {
  if (schedulerInterval) {
    logger.warn('Escalation scheduler is already running');
    return;
  }

  logger.info({ intervalMs }, 'Starting SLA background escalation scheduler');

  schedulerInterval = setInterval(async () => {
    try {
      logger.info('Running periodic SLA escalation check...');
      const result = await escalationService.runSlaEscalationCheck();
      logger.info(
        {
          escalated: result.escalatedCount,
          warned: result.warnedCount,
          checked: result.totalChecked,
        },
        'Periodic SLA escalation check completed',
      );
    } catch (err) {
      logger.error({ err }, 'Error during background SLA escalation check');
    }
  }, intervalMs);

  // Do not block process termination if this is the only active timer
  schedulerInterval.unref();
}

/**
 * Stop the periodic background escalation scheduler.
 */
export function stopEscalationScheduler(): void {
  if (schedulerInterval) {
    clearInterval(schedulerInterval);
    schedulerInterval = null;
    logger.info('Stopped SLA background escalation scheduler');
  }
}
