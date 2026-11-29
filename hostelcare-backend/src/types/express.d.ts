import { Role } from '../shared/enums';

declare global {
  namespace Express {
    interface Request {
      user?: {
        id: string;
        email: string;
        role: Role;
        jti: string;
      };
      rawToken?: string;
    }
  }
}
