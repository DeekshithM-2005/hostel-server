import { Router } from 'express';
import { authController } from './auth.controller';
import { validate } from '../../middleware/validate';
import { authenticate } from '../../middleware/authenticate';
import { loginRateLimiter, otpRateLimiter } from '../../middleware/rateLimiter';
import {
  registerSchema,
  verifyOtpSchema,
  resendOtpSchema,
  loginSchema,
  refreshSchema,
  forgotPasswordSchema,
  resetPasswordSchema,
} from './auth.schema';

const router = Router();

/**
 * @route   POST /api/v1/auth/register
 * @desc    Register a new student with college email and trigger verification OTP
 * @access  Public
 */
router.post('/register', otpRateLimiter, validate(registerSchema), authController.register);

/**
 * @route   POST /api/v1/auth/verify-otp
 * @desc    Verify email with OTP to activate account and receive tokens
 * @access  Public
 */
router.post('/verify-otp', otpRateLimiter, validate(verifyOtpSchema), authController.verifyOtp);

/**
 * @route   POST /api/v1/auth/resend-otp
 * @desc    Resend verification OTP
 * @access  Public
 */
router.post('/resend-otp', otpRateLimiter, validate(resendOtpSchema), authController.resendOtp);

/**
 * @route   POST /api/v1/auth/login
 * @desc    Sign in with college email + password (lockout after 5 failures)
 * @access  Public
 */
router.post('/login', loginRateLimiter, validate(loginSchema), authController.login);

/**
 * @route   POST /api/v1/auth/refresh
 * @desc    Rotate refresh token and issue new 15-minute access JWT
 * @access  Public
 */
router.post('/refresh', validate(refreshSchema), authController.refresh);

/**
 * @route   POST /api/v1/auth/logout
 * @desc    Revoke current refresh token and blacklist access token in Redis
 * @access  Private (Authenticated)
 */
router.post('/logout', authenticate, authController.logout);

/**
 * @route   POST /api/v1/auth/forgot-password
 * @desc    Send password reset OTP
 * @access  Public
 */
router.post(
  '/forgot-password',
  otpRateLimiter,
  validate(forgotPasswordSchema),
  authController.forgotPassword,
);

/**
 * @route   POST /api/v1/auth/reset-password
 * @desc    Verify OTP and reset password
 * @access  Public
 */
router.post(
  '/reset-password',
  otpRateLimiter,
  validate(resetPasswordSchema),
  authController.resetPassword,
);

export { router as authRouter };
