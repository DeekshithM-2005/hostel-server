import { z } from 'zod';
import { env } from '../../config';
import { OtpPurpose } from '../../shared/enums';

// Strong password regex: at least 1 uppercase, 1 lowercase, 1 digit, 1 special char
const PASSWORD_REGEX =
  /^(?=.*[a-z])(?=.*[A-Z])(?=.*\d)(?=.*[@$!%*?&#^()_\-+=<>])[A-Za-z\d@$!%*?&#^()_\-+=<>]{8,}$/;

/**
 * Validates that email belongs to the permitted college domain.
 */
function isCollegeEmail(email: string): boolean {
  const allowed = env.ALLOWED_EMAIL_DOMAIN.toLowerCase().trim();
  const domain = email.split('@')[1]?.toLowerCase().trim();
  return domain === allowed || domain?.endsWith(`.${allowed}`);
}

export const registerSchema = z
  .object({
    email: z
      .string()
      .email('Invalid email address')
      .max(255)
      .toLowerCase()
      .trim()
      .refine(isCollegeEmail, {
        message: `Registration requires an authorized college email (@${env.ALLOWED_EMAIL_DOMAIN})`,
      }),
    password: z
      .string()
      .min(8, 'Password must be at least 8 characters')
      .max(100, 'Password cannot exceed 100 characters')
      .regex(
        PASSWORD_REGEX,
        'Password must contain at least one uppercase letter, one lowercase letter, one number, and one special character',
      ),
    firstName: z.string().min(1, 'First name is required').max(100).trim(),
    lastName: z.string().min(1, 'Last name is required').max(100).trim(),
    phone: z
      .string()
      .regex(/^\+?[0-9]{10,15}$/, 'Phone number must be 10-15 digits')
      .optional(),
  })
  .strict();

export const verifyOtpSchema = z
  .object({
    email: z.string().email('Invalid email address').toLowerCase().trim(),
    otp: z.string().regex(/^\d{6}$/, 'OTP must be a 6-digit number'),
    purpose: z.nativeEnum(OtpPurpose).default(OtpPurpose.REGISTRATION),
  })
  .strict();

export const resendOtpSchema = z
  .object({
    email: z.string().email('Invalid email address').toLowerCase().trim(),
    purpose: z.nativeEnum(OtpPurpose).default(OtpPurpose.REGISTRATION),
  })
  .strict();

export const loginSchema = z
  .object({
    email: z.string().email('Invalid email address').toLowerCase().trim(),
    password: z.string().min(1, 'Password is required').max(100),
  })
  .strict();

export const refreshSchema = z
  .object({
    refreshToken: z.string().min(20, 'Invalid refresh token'),
  })
  .strict();

export const forgotPasswordSchema = z
  .object({
    email: z.string().email('Invalid email address').toLowerCase().trim(),
  })
  .strict();

export const resetPasswordSchema = z
  .object({
    email: z.string().email('Invalid email address').toLowerCase().trim(),
    otp: z.string().regex(/^\d{6}$/, 'OTP must be a 6-digit number'),
    newPassword: z
      .string()
      .min(8, 'Password must be at least 8 characters')
      .max(100, 'Password cannot exceed 100 characters')
      .regex(
        PASSWORD_REGEX,
        'Password must contain at least one uppercase letter, one lowercase letter, one number, and one special character',
      ),
  })
  .strict();

export type RegisterInput = z.infer<typeof registerSchema>;
export type VerifyOtpInput = z.infer<typeof verifyOtpSchema>;
export type ResendOtpInput = z.infer<typeof resendOtpSchema>;
export type LoginInput = z.infer<typeof loginSchema>;
export type RefreshInput = z.infer<typeof refreshSchema>;
export type ForgotPasswordInput = z.infer<typeof forgotPasswordSchema>;
export type ResetPasswordInput = z.infer<typeof resetPasswordSchema>;
