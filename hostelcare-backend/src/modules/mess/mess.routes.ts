import { Router } from 'express';
import { messController } from './mess.controller';
import { authenticate } from '../../middleware/authenticate';
import { authorize } from '../../middleware/authorize';
import { validate } from '../../middleware/validate';
import { complaintCreationLimiter } from '../../middleware/rateLimiter';
import { Role } from '../../shared/enums';
import {
  createMenuSchema,
  updateMenuSchema,
  rateMealSchema,
  createMessComplaintSchema,
  queryMenuSchema,
} from './mess.schema';

const router = Router();

// All routes require authentication
router.use(authenticate);

// ─── Menu Management ──────────────────────────────────────────

/**
 * @route   GET /api/v1/mess/menu
 * @desc    Get mess menu for date and block (auto-detected for student/manager/warden)
 * @access  Private (All authenticated roles)
 */
router.get('/menu', validate(queryMenuSchema, 'query'), messController.getMenu);

/**
 * @route   POST /api/v1/mess/menu
 * @desc    Create menu entry for a meal (MESS_MANAGER of that block or ADMIN)
 * @access  Private (MESS_MANAGER, ADMIN)
 */
router.post(
  '/menu',
  authorize(Role.MESS_MANAGER, Role.ADMIN),
  validate(createMenuSchema),
  messController.createMenu,
);

/**
 * @route   PATCH /api/v1/mess/menu/:id
 * @desc    Update menu items for a meal entry
 * @access  Private (MESS_MANAGER, ADMIN)
 */
router.patch(
  '/menu/:id',
  authorize(Role.MESS_MANAGER, Role.ADMIN),
  validate(updateMenuSchema),
  messController.updateMenu,
);

/**
 * @route   DELETE /api/v1/mess/menu/:id
 * @desc    Delete a menu entry
 * @access  Private (MESS_MANAGER, ADMIN)
 */
router.delete('/menu/:id', authorize(Role.MESS_MANAGER, Role.ADMIN), messController.deleteMenu);

// ─── Meal Ratings ─────────────────────────────────────────────

/**
 * @route   POST /api/v1/mess/menu/:menuId/rate
 * @desc    Rate a meal (1–5 + comment, single rating per meal per student)
 * @access  Private (STUDENT)
 */
router.post(
  '/menu/:menuId/rate',
  authorize(Role.STUDENT),
  validate(rateMealSchema),
  messController.rateMeal,
);

/**
 * @route   GET /api/v1/mess/menu/:menuId/ratings
 * @desc    Get aggregated meal ratings, star distribution, and recent comments
 * @access  Private (All authenticated roles)
 */
router.get('/menu/:menuId/ratings', messController.getAggregatedRatings);

// ─── Food / Mess Complaints ───────────────────────────────────

/**
 * @route   POST /api/v1/mess/complaints
 * @desc    Raise a mess/food quality complaint with optional anonymity
 * @access  Private (STUDENT)
 */
router.post(
  '/complaints',
  authorize(Role.STUDENT),
  complaintCreationLimiter,
  validate(createMessComplaintSchema),
  messController.createMessComplaint,
);

/**
 * @route   POST /api/v1/mess/complaints/:id/upvote
 * @desc    Upvote a public mess complaint (1 per user, same block only)
 * @access  Private (STUDENT)
 */
router.post('/complaints/:id/upvote', authorize(Role.STUDENT), messController.upvoteComplaint);

/**
 * @route   DELETE /api/v1/mess/complaints/:id/upvote
 * @desc    Remove an upvote from a mess complaint
 * @access  Private (STUDENT)
 */
router.delete('/complaints/:id/upvote', authorize(Role.STUDENT), messController.removeUpvote);

// ─── SLA Auto-Escalation ──────────────────────────────────────

/**
 * @route   POST /api/v1/mess/escalate-overdue
 * @desc    Trigger auto-escalation check for complaints unresolved >48 hours
 * @access  Private (ADMIN)
 */
router.post('/escalate-overdue', authorize(Role.ADMIN), messController.triggerAutoEscalation);

export { router as messRouter };
