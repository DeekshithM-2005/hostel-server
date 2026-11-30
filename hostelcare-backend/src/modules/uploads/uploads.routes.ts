import { Router } from 'express';
import { uploadsController } from './uploads.controller';

const router = Router();

// Public endpoint verified by cryptographic HMAC signature and expiration
router.get('/file', uploadsController.streamSignedFile);

export { router as uploadsRouter };
