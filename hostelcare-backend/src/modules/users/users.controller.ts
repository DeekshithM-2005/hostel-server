import { Request, Response, NextFunction } from 'express';
import { usersService, UsersService } from './users.service';
import { sendSuccess } from '../../shared/response';

export class UsersController {
  constructor(private readonly service: UsersService = usersService) {}

  getMe = async (req: Request, res: Response, next: NextFunction): Promise<void> => {
    try {
      const profile = await this.service.getProfile(req.user!.id);
      sendSuccess(res, { data: profile });
    } catch (err) {
      next(err);
    }
  };

  updateMe = async (req: Request, res: Response, next: NextFunction): Promise<void> => {
    try {
      const updated = await this.service.updateProfile(req.user!.id, req.body);
      sendSuccess(res, { message: 'Profile updated successfully', data: updated });
    } catch (err) {
      next(err);
    }
  };

  getStaff = async (_req: Request, res: Response, next: NextFunction): Promise<void> => {
    try {
      const staff = await this.service.getStaff();
      sendSuccess(res, { data: staff });
    } catch (err) {
      next(err);
    }
  };
}

export const usersController = new UsersController();
