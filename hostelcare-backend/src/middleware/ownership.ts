import { Request, Response, NextFunction } from 'express';
import { prisma } from '../config/database';
import { Role } from '../shared/enums';
import { ForbiddenError, NotFoundError, UnauthorizedError } from '../shared/errors';

/**
 * Ensures the authenticated user is accessing their own record, unless they are ADMIN.
 */
export function requireSameUserOrAdmin(paramKey = 'userId') {
  return (req: Request, _res: Response, next: NextFunction): void => {
    if (!req.user) {
      return next(new UnauthorizedError('Authentication required'));
    }

    if (req.user.role === Role.ADMIN) {
      return next();
    }

    const targetUserId = req.params[paramKey] || req.body[paramKey];
    if (req.user.id !== targetUserId) {
      return next(new ForbiddenError('You can only access or modify your own records'));
    }

    next();
  };
}

/**
 * Ensures the user only accesses resources within their assigned hostel block.
 * - ADMIN: unrestricted
 * - WARDEN: must be the assigned warden for the target block
 * - MESS_MANAGER: must be the assigned mess manager for the target block
 * - STUDENT: must have an active allocation in the target block
 * - STAFF: evaluated on ticket assignment
 */
export function requireBlockScope(paramKey = 'blockId') {
  return async (req: Request, _res: Response, next: NextFunction): Promise<void> => {
    try {
      if (!req.user) {
        return next(new UnauthorizedError('Authentication required'));
      }

      // ADMIN has unrestricted global access
      if (req.user.role === Role.ADMIN) {
        return next();
      }

      const blockId = req.params[paramKey] || req.body[paramKey] || (req.query[paramKey] as string);
      if (!blockId) {
        return next(new ForbiddenError('Block identifier is required for scope verification'));
      }

      const block = await prisma.block.findUnique({
        where: { id: blockId },
        select: {
          id: true,
          wardenId: true,
          messManagerId: true,
        },
      });

      if (!block) {
        return next(new NotFoundError('Hostel block not found'));
      }

      if (req.user.role === Role.WARDEN) {
        if (block.wardenId !== req.user.id) {
          return next(
            new ForbiddenError(
              'Access denied: You are not the assigned warden for this hostel block',
            ),
          );
        }
        return next();
      }

      if (req.user.role === Role.MESS_MANAGER) {
        if (block.messManagerId !== req.user.id) {
          return next(
            new ForbiddenError(
              'Access denied: You are not the assigned mess manager for this hostel block',
            ),
          );
        }
        return next();
      }

      if (req.user.role === Role.STUDENT) {
        const allocation = await prisma.userRoomAllocation.findFirst({
          where: {
            userId: req.user.id,
            blockId: block.id,
            isActive: true,
          },
        });

        if (!allocation) {
          return next(
            new ForbiddenError('Access denied: You are not a resident of this hostel block'),
          );
        }
        return next();
      }

      next();
    } catch (err) {
      next(err);
    }
  };
}
