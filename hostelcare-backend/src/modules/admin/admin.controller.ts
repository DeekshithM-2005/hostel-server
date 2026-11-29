import { Request, Response, NextFunction } from 'express';
import { adminService, AdminService } from './admin.service';
import { QueryAuditLogsInput, QueryAdminUsersInput, UpdateUserStatusInput } from './admin.schema';
import { sendSuccess } from '../../shared/response';

export class AdminController {
  constructor(private readonly service: AdminService = adminService) {}

  triggerEscalationCheck = async (
    req: Request,
    res: Response,
    next: NextFunction,
  ): Promise<void> => {
    try {
      const result = await this.service.triggerEscalationCheck(req.user!.id);
      sendSuccess(res, {
        message: 'SLA escalation evaluation completed successfully',
        data: result,
      });
    } catch (err) {
      next(err);
    }
  };

  getEscalatedComplaints = async (
    req: Request,
    res: Response,
    next: NextFunction,
  ): Promise<void> => {
    try {
      const page = req.query.page ? parseInt(req.query.page as string, 10) : 1;
      const limit = req.query.limit ? parseInt(req.query.limit as string, 10) : 20;
      const result = await this.service.getEscalatedComplaints(page, limit);
      sendSuccess(res, {
        data: result.items,
        meta: result.meta,
      });
    } catch (err) {
      next(err);
    }
  };

  revealAnonymousIdentity = async (
    req: Request,
    res: Response,
    next: NextFunction,
  ): Promise<void> => {
    try {
      const result = await this.service.revealAnonymousIdentity(
        req.params.id as string,
        req.user!.id,
      );
      sendSuccess(res, {
        message: 'Complainant identity revealed and audit logged',
        data: result,
      });
    } catch (err) {
      next(err);
    }
  };

  getAuditLogs = async (req: Request, res: Response, next: NextFunction): Promise<void> => {
    try {
      const result = await this.service.getAuditLogs(req.query as unknown as QueryAuditLogsInput);
      sendSuccess(res, {
        data: result.items,
        meta: result.meta,
      });
    } catch (err) {
      next(err);
    }
  };

  getUsers = async (req: Request, res: Response, next: NextFunction): Promise<void> => {
    try {
      const result = await this.service.getUsers(req.query as unknown as QueryAdminUsersInput);
      sendSuccess(res, {
        data: result.items,
        meta: result.meta,
      });
    } catch (err) {
      next(err);
    }
  };

  updateUserStatus = async (req: Request, res: Response, next: NextFunction): Promise<void> => {
    try {
      const { isActive } = req.body as UpdateUserStatusInput;
      const result = await this.service.updateUserStatus(
        req.params.id as string,
        isActive,
        req.user!.id,
      );
      sendSuccess(res, {
        message: `User account ${isActive ? 'activated' : 'deactivated'} successfully`,
        data: result,
      });
    } catch (err) {
      next(err);
    }
  };

  getAnalyticsOverview = async (
    _req: Request,
    res: Response,
    next: NextFunction,
  ): Promise<void> => {
    try {
      const result = await this.service.getAnalyticsOverview();
      sendSuccess(res, { data: result });
    } catch (err) {
      next(err);
    }
  };

  getComplaintsByCategory = async (
    _req: Request,
    res: Response,
    next: NextFunction,
  ): Promise<void> => {
    try {
      const result = await this.service.getComplaintsByCategory();
      sendSuccess(res, { data: result });
    } catch (err) {
      next(err);
    }
  };

  getSlaBreaches = async (_req: Request, res: Response, next: NextFunction): Promise<void> => {
    try {
      const result = await this.service.getSlaBreaches();
      sendSuccess(res, { data: result });
    } catch (err) {
      next(err);
    }
  };

  getMessRatingTrends = async (_req: Request, res: Response, next: NextFunction): Promise<void> => {
    try {
      const result = await this.service.getMessRatingTrends();
      sendSuccess(res, { data: result });
    } catch (err) {
      next(err);
    }
  };
}

export const adminController = new AdminController();
