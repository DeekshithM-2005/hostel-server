import { Request, Response, NextFunction } from 'express';
import { messService, MessService } from './mess.service';
import { sendCreated, sendSuccess } from '../../shared/response';

export class MessController {
  constructor(private readonly service: MessService = messService) {}

  getMenu = async (req: Request, res: Response, next: NextFunction): Promise<void> => {
    try {
      const result = await this.service.getMenu(
        req.user!,
        req.query.date as string | undefined,
        req.query.blockId as string | undefined,
      );
      sendSuccess(res, { data: result });
    } catch (err) {
      next(err);
    }
  };

  createMenu = async (req: Request, res: Response, next: NextFunction): Promise<void> => {
    try {
      const menu = await this.service.createMenu(req.user!, req.body);
      sendCreated(res, { message: 'Menu entry created successfully', data: menu });
    } catch (err) {
      next(err);
    }
  };

  updateMenu = async (req: Request, res: Response, next: NextFunction): Promise<void> => {
    try {
      const updated = await this.service.updateMenu(req.user!, req.params.id as string, req.body);
      sendSuccess(res, { message: 'Menu updated successfully', data: updated });
    } catch (err) {
      next(err);
    }
  };

  deleteMenu = async (req: Request, res: Response, next: NextFunction): Promise<void> => {
    try {
      const result = await this.service.deleteMenu(req.user!, req.params.id as string);
      sendSuccess(res, { message: result.message, data: null });
    } catch (err) {
      next(err);
    }
  };

  rateMeal = async (req: Request, res: Response, next: NextFunction): Promise<void> => {
    try {
      const rating = await this.service.rateMeal(
        req.user!.id,
        req.params.menuId as string,
        req.body,
      );
      sendCreated(res, { message: 'Meal rated successfully', data: rating });
    } catch (err) {
      next(err);
    }
  };

  getAggregatedRatings = async (req: Request, res: Response, next: NextFunction): Promise<void> => {
    try {
      const result = await this.service.getAggregatedRatings(req.params.menuId as string);
      sendSuccess(res, { data: result });
    } catch (err) {
      next(err);
    }
  };

  createMessComplaint = async (req: Request, res: Response, next: NextFunction): Promise<void> => {
    try {
      const complaint = await this.service.createMessComplaint(req.user!.id, req.body);
      sendCreated(res, {
        message: 'Mess complaint registered successfully',
        data: complaint,
      });
    } catch (err) {
      next(err);
    }
  };

  upvoteComplaint = async (req: Request, res: Response, next: NextFunction): Promise<void> => {
    try {
      const result = await this.service.upvoteComplaint(req.params.id as string, req.user!.id);
      sendSuccess(res, {
        message: result.message,
        data: { upvotesCount: result.upvotesCount },
      });
    } catch (err) {
      next(err);
    }
  };

  removeUpvote = async (req: Request, res: Response, next: NextFunction): Promise<void> => {
    try {
      const result = await this.service.removeUpvote(req.params.id as string, req.user!.id);
      sendSuccess(res, {
        message: result.message,
        data: { upvotesCount: result.upvotesCount },
      });
    } catch (err) {
      next(err);
    }
  };

  triggerAutoEscalation = async (
    req: Request,
    res: Response,
    next: NextFunction,
  ): Promise<void> => {
    try {
      const result = await this.service.autoEscalateUnresolvedComplaints(req.user!.id);
      sendSuccess(res, {
        message: `Escalated ${result.escalatedCount} overdue complaints`,
        data: result,
      });
    } catch (err) {
      next(err);
    }
  };
}

export const messController = new MessController();
