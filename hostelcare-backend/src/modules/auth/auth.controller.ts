import { Request, Response, NextFunction } from 'express';
import { authService, AuthService } from './auth.service';
import { sendCreated, sendSuccess } from '../../shared/response';

export class AuthController {
  constructor(private readonly service: AuthService = authService) {}

  register = async (req: Request, res: Response, next: NextFunction): Promise<void> => {
    try {
      const meta = { ip: req.ip, userAgent: req.headers['user-agent'] };
      const result = await this.service.register(req.body, meta);
      sendCreated(res, {
        message: result.message,
        data: {
          email: result.email,
          userId: result.userId,
          ...(result.devOtp ? { devOtp: result.devOtp } : {}),
        },
      });
    } catch (err) {
      next(err);
    }
  };

  verifyOtp = async (req: Request, res: Response, next: NextFunction): Promise<void> => {
    try {
      const meta = { ip: req.ip, userAgent: req.headers['user-agent'] };
      const result = await this.service.verifyOtp(req.body, meta);
      sendSuccess(res, {
        message: 'Account verified successfully',
        data: result,
      });
    } catch (err) {
      next(err);
    }
  };

  resendOtp = async (req: Request, res: Response, next: NextFunction): Promise<void> => {
    try {
      const result = await this.service.resendOtp(req.body);
      sendSuccess(res, {
        message: result.message,
        data: result.devOtp ? { devOtp: result.devOtp } : {},
      });
    } catch (err) {
      next(err);
    }
  };

  login = async (req: Request, res: Response, next: NextFunction): Promise<void> => {
    try {
      const meta = { ip: req.ip, userAgent: req.headers['user-agent'] };
      const result = await this.service.login(req.body, meta);
      sendSuccess(res, {
        message: 'Authentication successful',
        data: result,
      });
    } catch (err) {
      next(err);
    }
  };

  refresh = async (req: Request, res: Response, next: NextFunction): Promise<void> => {
    try {
      const meta = { ip: req.ip, userAgent: req.headers['user-agent'] };
      const rawToken = req.body.refreshToken;
      const tokens = await this.service.refreshTokens(rawToken, meta);
      sendSuccess(res, {
        message: 'Tokens refreshed successfully',
        data: { tokens },
      });
    } catch (err) {
      next(err);
    }
  };

  logout = async (req: Request, res: Response, next: NextFunction): Promise<void> => {
    try {
      const meta = { ip: req.ip, userAgent: req.headers['user-agent'] };
      const userId = req.user!.id;
      const jti = req.user!.jti;
      const refreshToken = req.body?.refreshToken;

      const result = await this.service.logout(userId, jti, refreshToken, meta);
      sendSuccess(res, {
        message: result.message,
        data: null,
      });
    } catch (err) {
      next(err);
    }
  };

  forgotPassword = async (req: Request, res: Response, next: NextFunction): Promise<void> => {
    try {
      const meta = { ip: req.ip, userAgent: req.headers['user-agent'] };
      const result = await this.service.forgotPassword(req.body, meta);
      sendSuccess(res, {
        message: result.message,
        data: result.devOtp ? { devOtp: result.devOtp } : {},
      });
    } catch (err) {
      next(err);
    }
  };

  resetPassword = async (req: Request, res: Response, next: NextFunction): Promise<void> => {
    try {
      const meta = { ip: req.ip, userAgent: req.headers['user-agent'] };
      const result = await this.service.resetPassword(req.body, meta);
      sendSuccess(res, {
        message: result.message,
        data: null,
      });
    } catch (err) {
      next(err);
    }
  };
}

export const authController = new AuthController();
