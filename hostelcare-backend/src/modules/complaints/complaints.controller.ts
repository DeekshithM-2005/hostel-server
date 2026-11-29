import { Request, Response, NextFunction } from 'express';
import { complaintsService, ComplaintsService } from './complaints.service';
import { QueryComplaintsInput } from './complaints.schema';
import { sendCreated, sendSuccess } from '../../shared/response';

export class ComplaintsController {
  constructor(private readonly service: ComplaintsService = complaintsService) {}

  createRoomComplaint = async (req: Request, res: Response, next: NextFunction): Promise<void> => {
    try {
      const files = (req.files as Express.Multer.File[]) || [];
      const complaint = await this.service.createRoomComplaint(req.user!.id, req.body, files);
      sendCreated(res, {
        message: 'Room complaint registered successfully',
        data: complaint,
      });
    } catch (err) {
      next(err);
    }
  };

  getComplaints = async (req: Request, res: Response, next: NextFunction): Promise<void> => {
    try {
      const result = await this.service.getComplaints(
        req.user!,
        req.query as unknown as QueryComplaintsInput,
      );
      sendSuccess(res, {
        data: result.items,
        meta: result.meta,
      });
    } catch (err) {
      next(err);
    }
  };

  getComplaintById = async (req: Request, res: Response, next: NextFunction): Promise<void> => {
    try {
      const complaint = await this.service.getComplaintById(req.params.id as string, req.user!);
      sendSuccess(res, { data: complaint });
    } catch (err) {
      next(err);
    }
  };

  updateStatus = async (req: Request, res: Response, next: NextFunction): Promise<void> => {
    try {
      const updated = await this.service.updateStatus(req.params.id as string, req.user!, req.body);
      sendSuccess(res, {
        message: 'Complaint status updated successfully',
        data: updated,
      });
    } catch (err) {
      next(err);
    }
  };

  reopenComplaint = async (req: Request, res: Response, next: NextFunction): Promise<void> => {
    try {
      const reopened = await this.service.reopenComplaint(
        req.params.id as string,
        req.user!.id,
        req.body.comment,
      );
      sendSuccess(res, {
        message: 'Complaint reopened successfully',
        data: reopened,
      });
    } catch (err) {
      next(err);
    }
  };

  addComment = async (req: Request, res: Response, next: NextFunction): Promise<void> => {
    try {
      const comment = await this.service.addComment(
        req.params.id as string,
        req.user!,
        req.body.content,
        req.body.isInternal,
      );
      sendCreated(res, {
        message: 'Comment added successfully',
        data: comment,
      });
    } catch (err) {
      next(err);
    }
  };

  getComments = async (req: Request, res: Response, next: NextFunction): Promise<void> => {
    try {
      const comments = await this.service.getComments(req.params.id as string, req.user!);
      sendSuccess(res, { data: comments });
    } catch (err) {
      next(err);
    }
  };

  addAttachments = async (req: Request, res: Response, next: NextFunction): Promise<void> => {
    try {
      const files = (req.files as Express.Multer.File[]) || [];
      const attachments = await this.service.addAttachments(
        req.params.id as string,
        req.user!,
        files,
      );
      sendCreated(res, {
        message: 'Attachments added successfully',
        data: attachments,
      });
    } catch (err) {
      next(err);
    }
  };

  getAttachments = async (req: Request, res: Response, next: NextFunction): Promise<void> => {
    try {
      const attachments = await this.service.getAttachments(req.params.id as string, req.user!);
      sendSuccess(res, { data: attachments });
    } catch (err) {
      next(err);
    }
  };
}

export const complaintsController = new ComplaintsController();
