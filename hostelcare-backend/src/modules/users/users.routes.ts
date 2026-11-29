import { Router } from 'express';
import { usersController } from './users.controller';
import { authenticate } from '../../middleware/authenticate';
import { authorize } from '../../middleware/authorize';
import { validate } from '../../middleware/validate';
import { updateProfileSchema } from './users.schema';
import { Role } from '../../shared/enums';

const router = Router();

// All routes require authentication
router.use(authenticate);

/**
 * @route   GET /api/v1/users/me
 * @desc    Get currently authenticated user's profile and active room allocation
 * @access  Private (Own data only)
 */
router.get('/me', usersController.getMe);

/**
 * @route   PATCH /api/v1/users/me
 * @desc    Update own profile (name, phone, fcmToken)
 * @access  Private (Own data only)
 */
router.patch('/me', validate(updateProfileSchema), usersController.updateMe);

/**
 * @route   GET /api/v1/users/staff
 * @desc    Get active maintenance staff members for complaint assignment
 * @access  Private (Warden, Admin, Staff)
 */
router.get('/staff', authorize(Role.WARDEN, Role.ADMIN, Role.STAFF), usersController.getStaff);

export { router as usersRouter };
