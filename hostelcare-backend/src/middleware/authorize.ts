import { Request, Response, NextFunction } from 'express';
import { Role } from '../shared/enums';
import { ForbiddenError, UnauthorizedError } from '../shared/errors';

/**
 * Role-Based Access Control (RBAC) middleware factory.
 * Ensures the authenticated user has one of the specified allowed roles.
 */
export function authorize(...allowedRoles: Role[]) {
  return (req: Request, _res: Response, next: NextFunction): void => {
    if (!req.user) {
      return next(new UnauthorizedError('Authentication required before role check'));
    }

    if (!allowedRoles.includes(req.user.role)) {
      return next(
        new ForbiddenError(
          `Access denied. Role '${req.user.role}' is not authorized for this resource.`,
        ),
      );
    }

    next();
  };
}
