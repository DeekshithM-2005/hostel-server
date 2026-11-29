import { Router } from 'express';
import multer from 'multer';
import { complaintsController } from './complaints.controller';
import { messController } from '../mess/mess.controller';
import { authenticate } from '../../middleware/authenticate';
import { authorize } from '../../middleware/authorize';
import { validate } from '../../middleware/validate';
import { complaintCreationLimiter, fileUploadRateLimiter } from '../../middleware/rateLimiter';
import { Role } from '../../shared/enums';
import {
  createRoomComplaintSchema,
  updateComplaintStatusSchema,
  reopenComplaintSchema,
  addCommentSchema,
  queryComplaintsSchema,
} from './complaints.schema';
import { UPLOAD } from '../../shared/constants';

const upload = multer({
  storage: multer.memoryStorage(),
  limits: {
    fileSize: UPLOAD.MAX_FILE_SIZE, // 2MB
    files: UPLOAD.MAX_ATTACHMENTS_PER_COMPLAINT, // 3
  },
});

const router = Router();

// All complaint routes require authentication
router.use(authenticate);

/**
 * @route   POST /api/v1/complaints
 * @desc    Create a room issue complaint (STUDENT only, auto-routed to warden)
 * @access  Private (STUDENT)
 */
router.post(
  '/',
  authorize(Role.STUDENT),
  complaintCreationLimiter,
  upload.array('images', UPLOAD.MAX_ATTACHMENTS_PER_COMPLAINT),
  validate(createRoomComplaintSchema),
  complaintsController.createRoomComplaint,
);

/**
 * @route   GET /api/v1/complaints
 * @desc    List complaints (role-scoped: Student own, Warden block, Staff assigned, Admin all)
 * @access  Private (Authenticated)
 */
router.get('/', validate(queryComplaintsSchema, 'query'), complaintsController.getComplaints);

/**
 * @route   GET /api/v1/complaints/:id
 * @desc    Get complaint detail (ownership & scope-protected)
 * @access  Private (Authenticated)
 */
router.get('/:id', complaintsController.getComplaintById);

/**
 * @route   PATCH /api/v1/complaints/:id/status
 * @desc    Update complaint status (warden/staff/admin with valid state transitions)
 * @access  Private (Warden, Staff, Admin)
 */
router.patch(
  '/:id/status',
  validate(updateComplaintStatusSchema),
  complaintsController.updateStatus,
);

/**
 * @route   POST /api/v1/complaints/:id/reopen
 * @desc    Reopen a resolved complaint within 7 days (STUDENT owner only, max 1 reopen)
 * @access  Private (STUDENT)
 */
router.post(
  '/:id/reopen',
  authorize(Role.STUDENT),
  validate(reopenComplaintSchema),
  complaintsController.reopenComplaint,
);

/**
 * @route   POST /api/v1/complaints/:id/comments
 * @desc    Add comment to complaint (internal notes hidden from students)
 * @access  Private (Participant / Assignee / Warden / Admin)
 */
router.post('/:id/comments', validate(addCommentSchema), complaintsController.addComment);

/**
 * @route   GET /api/v1/complaints/:id/comments
 * @desc    List comments for complaint (internal notes stripped for students)
 * @access  Private (Participant / Assignee / Warden / Admin)
 */
router.get('/:id/comments', complaintsController.getComments);

/**
 * @route   POST /api/v1/complaints/:id/attachments
 * @desc    Upload additional attachment(s) to a complaint (max 3 total, rate limited)
 * @access  Private (Complainant, Warden, Staff, Admin)
 */
router.post(
  '/:id/attachments',
  fileUploadRateLimiter,
  upload.array('attachments', UPLOAD.MAX_ATTACHMENTS_PER_COMPLAINT),
  complaintsController.addAttachments,
);

/**
 * @route   GET /api/v1/complaints/:id/attachments
 * @desc    List attachments for a complaint with signed download URLs
 * @access  Private (Complainant, Warden, Staff, Admin)
 */
router.get('/:id/attachments', complaintsController.getAttachments);

/**
 * @route   POST /api/v1/complaints/:id/upvote
 * @desc    Upvote a mess complaint
 * @access  Private (STUDENT)
 */
router.post('/:id/upvote', authorize(Role.STUDENT), messController.upvoteComplaint);

/**
 * @route   DELETE /api/v1/complaints/:id/upvote
 * @desc    Remove an upvote from a mess complaint
 * @access  Private (STUDENT)
 */
router.delete('/:id/upvote', authorize(Role.STUDENT), messController.removeUpvote);

export { router as complaintsRouter };
