import { Router } from 'express';
import multer from 'multer';
import { hostelsController } from './hostels.controller';
import { authenticate } from '../../middleware/authenticate';
import { authorize } from '../../middleware/authorize';
import { requireBlockScope } from '../../middleware/ownership';
import { validate } from '../../middleware/validate';
import { Role } from '../../shared/enums';
import {
  createHostelSchema,
  updateHostelSchema,
  createBlockSchema,
  updateBlockSchema,
  createRoomSchema,
  updateRoomSchema,
  assignWardenSchema,
  assignMessManagerSchema,
  allocateStudentSchema,
  deallocateStudentSchema,
} from './hostels.schema';

const upload = multer({
  storage: multer.memoryStorage(),
  limits: { fileSize: 2 * 1024 * 1024 }, // 2 MB max
});

const router = Router();

// All routes in this module require authentication
router.use(authenticate);

// ─── Hostel Routes ───────────────────────────────────────────

router.get('/', hostelsController.getAllHostels);
router.get('/:id', hostelsController.getHostelById);

router.post(
  '/',
  authorize(Role.ADMIN),
  validate(createHostelSchema),
  hostelsController.createHostel,
);

router.patch(
  '/:id',
  authorize(Role.ADMIN),
  validate(updateHostelSchema),
  hostelsController.updateHostel,
);

router.delete('/:id', authorize(Role.ADMIN), hostelsController.deleteHostel);

// ─── Block Routes ────────────────────────────────────────────

router.get('/:hostelId/blocks', hostelsController.getBlocksByHostel);

export { router as hostelsRouter };

// ─── Dedicated Block Router for /blocks/* ────────────────────

const blockRouter = Router();
blockRouter.use(authenticate);

blockRouter.get('/:id', requireBlockScope('id'), hostelsController.getBlockById);

router.post(
  '/:hostelId/blocks',
  authorize(Role.ADMIN),
  validate(createBlockSchema),
  hostelsController.createBlock,
);

blockRouter.patch(
  '/:id',
  authorize(Role.ADMIN),
  validate(updateBlockSchema),
  hostelsController.updateBlock,
);

blockRouter.patch(
  '/:id/assign-warden',
  authorize(Role.ADMIN),
  validate(assignWardenSchema),
  hostelsController.assignWarden,
);

blockRouter.patch(
  '/:id/assign-mess-manager',
  authorize(Role.ADMIN),
  validate(assignMessManagerSchema),
  hostelsController.assignMessManager,
);

blockRouter.delete('/:id', authorize(Role.ADMIN), hostelsController.deleteBlock);

// ─── Room Routes ─────────────────────────────────────────────

blockRouter.get('/:blockId/rooms', requireBlockScope('blockId'), hostelsController.getRoomsByBlock);

blockRouter.post(
  '/:blockId/rooms',
  authorize(Role.ADMIN),
  validate(createRoomSchema),
  hostelsController.createRoom,
);

export { blockRouter };

// ─── Dedicated Rooms & Allocations Router ────────────────────

const roomRouter = Router();
roomRouter.use(authenticate);

roomRouter.get('/:id', hostelsController.getRoomById);

roomRouter.patch(
  '/:id',
  authorize(Role.ADMIN),
  validate(updateRoomSchema),
  hostelsController.updateRoom,
);

roomRouter.delete('/:id', authorize(Role.ADMIN), hostelsController.deleteRoom);

export { roomRouter };

// ─── Dedicated Allocations Router ────────────────────────────

const allocationRouter = Router();
allocationRouter.use(authenticate, authorize(Role.ADMIN));

allocationRouter.post('/', validate(allocateStudentSchema), hostelsController.allocateStudent);

allocationRouter.post(
  '/deallocate',
  validate(deallocateStudentSchema),
  hostelsController.deallocateStudent,
);

allocationRouter.post('/bulk-import', upload.single('file'), hostelsController.bulkImport);

export { allocationRouter };
