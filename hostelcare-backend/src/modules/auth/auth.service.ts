import { v4 as uuidv4 } from 'uuid';
import { authRepository, AuthRepository } from './auth.repository';
import {
  RegisterInput,
  VerifyOtpInput,
  ResendOtpInput,
  LoginInput,
  ForgotPasswordInput,
  ResetPasswordInput,
} from './auth.schema';
import { hashPassword, comparePassword, hashToken } from '../../utils/hash';
import { signAccessToken, signRefreshToken, verifyRefreshToken } from '../../utils/jwt';
import { generateOtp, hashOtp, verifyOtp } from '../../utils/otp';
import { blacklistToken } from '../../middleware/authenticate';
import { createAuditLog } from '../../utils/audit';
import { env } from '../../config';
import { AUTH } from '../../shared/constants';
import { OtpPurpose, Role, User } from '@prisma/client';
import {
  BadRequestError,
  ConflictError,
  ForbiddenError,
  NotFoundError,
  UnauthorizedError,
} from '../../shared/errors';
import { logger } from '../../utils/logger';

export interface SanitizedUser {
  id: string;
  email: string;
  firstName: string;
  lastName: string;
  role: Role;
  phone: string | null;
  isActive: boolean;
  isEmailVerified: boolean;
  createdAt: Date;
}

export function sanitizeUser(user: User): SanitizedUser {
  return {
    id: user.id,
    email: user.email,
    firstName: user.firstName,
    lastName: user.lastName,
    role: user.role,
    phone: user.phone,
    isActive: user.isActive,
    isEmailVerified: user.isEmailVerified,
    createdAt: user.createdAt,
  };
}

export class AuthService {
  constructor(private readonly repo: AuthRepository = authRepository) {}

  /**
   * Register a new student account.
   */
  async register(
    input: RegisterInput,
    meta?: { ip?: string; userAgent?: string },
  ): Promise<{ message: string; email: string; userId: string; devOtp?: string }> {
    const existing = await this.repo.findUserByEmail(input.email);
    if (existing) {
      throw new ConflictError('A user with this email address already exists');
    }

    const passwordHash = await hashPassword(input.password);

    const user = await this.repo.createUser({
      email: input.email,
      passwordHash,
      firstName: input.firstName,
      lastName: input.lastName,
      phone: input.phone,
      role: Role.STUDENT,
    });

    // Generate and store OTP
    const rawOtp = generateOtp();
    const hashedOtp = await hashOtp(rawOtp);
    const expiresAt = new Date(Date.now() + env.OTP_EXPIRY_MINUTES * 60 * 1000);

    await this.repo.createOtpRecord(user.email, hashedOtp, OtpPurpose.REGISTRATION, expiresAt);

    await createAuditLog({
      userId: user.id,
      action: 'USER_REGISTERED',
      entityType: 'user',
      entityId: user.id,
      details: { email: user.email, role: user.role },
      ipAddress: meta?.ip,
      userAgent: meta?.userAgent,
    });

    if (env.NODE_ENV === 'development') {
      logger.info({ email: user.email, otp: rawOtp }, '🔑 [DEV OTP] Generated registration OTP');
    }

    return {
      message: `Registration successful. An OTP has been sent to ${user.email}.`,
      email: user.email,
      userId: user.id,
      ...(env.NODE_ENV === 'development' ? { devOtp: rawOtp } : {}),
    };
  }

  /**
   * Verify email OTP and activate account.
   */
  async verifyOtp(
    input: VerifyOtpInput,
    meta?: { ip?: string; userAgent?: string },
  ): Promise<{
    user: SanitizedUser;
    tokens: { accessToken: string; refreshToken: string; expiresIn: string };
  }> {
    const user = await this.repo.findUserByEmail(input.email);
    if (!user) {
      throw new NotFoundError('User not found');
    }

    const otpRecord = await this.repo.findLatestValidOtp(input.email, input.purpose);
    if (!otpRecord) {
      throw new BadRequestError('Invalid or expired OTP. Please request a new code.');
    }

    if (otpRecord.attempts >= AUTH.OTP_MAX_ATTEMPTS) {
      await this.repo.markOtpAsUsed(otpRecord.id);
      throw new BadRequestError(
        'Maximum verification attempts exceeded. Please request a new OTP.',
      );
    }

    const isValid = await verifyOtp(input.otp, otpRecord.otpHash);
    if (!isValid) {
      await this.repo.incrementOtpAttempts(otpRecord.id);
      const remaining = AUTH.OTP_MAX_ATTEMPTS - (otpRecord.attempts + 1);
      throw new BadRequestError(`Invalid OTP. ${Math.max(0, remaining)} attempt(s) remaining.`);
    }

    // OTP verified successfully
    await this.repo.markOtpAsUsed(otpRecord.id);

    const updatedUser = await this.repo.updateUser(user.id, {
      isEmailVerified: true,
      isActive: true,
      failedLoginAttempts: 0,
      lockoutUntil: null,
    });

    // Issue initial tokens
    const family = uuidv4();
    const access = signAccessToken({
      id: updatedUser.id,
      email: updatedUser.email,
      role: updatedUser.role,
    });
    const refresh = signRefreshToken(updatedUser.id, family);

    await this.repo.createRefreshToken(
      updatedUser.id,
      hashToken(refresh.token),
      family,
      refresh.expiresAt,
    );

    await createAuditLog({
      userId: updatedUser.id,
      action: 'EMAIL_VERIFIED',
      entityType: 'user',
      entityId: updatedUser.id,
      ipAddress: meta?.ip,
      userAgent: meta?.userAgent,
    });

    return {
      user: sanitizeUser(updatedUser),
      tokens: {
        accessToken: access.token,
        refreshToken: refresh.token,
        expiresIn: env.JWT_ACCESS_EXPIRY,
      },
    };
  }

  /**
   * Resend OTP for verification.
   */
  async resendOtp(input: ResendOtpInput): Promise<{ message: string; devOtp?: string }> {
    const user = await this.repo.findUserByEmail(input.email);
    if (!user) {
      // Return generic message to prevent email harvesting
      return { message: 'If an account exists, a new OTP has been dispatched.' };
    }

    if (input.purpose === OtpPurpose.REGISTRATION && user.isEmailVerified) {
      throw new BadRequestError('Email address is already verified.');
    }

    const rawOtp = generateOtp();
    const hashedOtp = await hashOtp(rawOtp);
    const expiresAt = new Date(Date.now() + env.OTP_EXPIRY_MINUTES * 60 * 1000);

    await this.repo.createOtpRecord(user.email, hashedOtp, input.purpose, expiresAt);

    if (env.NODE_ENV === 'development') {
      logger.info({ email: user.email, otp: rawOtp }, '🔑 [DEV OTP] Resent OTP');
    }

    return {
      message: 'A new verification code has been dispatched.',
      ...(env.NODE_ENV === 'development' ? { devOtp: rawOtp } : {}),
    };
  }

  /**
   * Authenticate user with password, handle lockouts, return rotating tokens.
   */
  async login(
    input: LoginInput,
    meta?: { ip?: string; userAgent?: string },
  ): Promise<{
    user: SanitizedUser;
    tokens: { accessToken: string; refreshToken: string; expiresIn: string };
  }> {
    const user = await this.repo.findUserByEmail(input.email);

    // Constant-time check to prevent timing attacks when user does not exist
    if (!user) {
      await comparePassword(
        input.password,
        '$2a$12$e8YqJ2mNlR4qK3o7zY4V8e4e7o1u2p3q4r5s6t7u8v9w0x1y2z3a4',
      );
      throw new UnauthorizedError('Invalid email or password');
    }

    // 1. Check account lockout
    if (user.lockoutUntil && user.lockoutUntil > new Date()) {
      const remainingMinutes = Math.ceil((user.lockoutUntil.getTime() - Date.now()) / 60000);
      throw new UnauthorizedError(
        `Account is temporarily locked due to multiple failed login attempts. Try again in ${remainingMinutes} minute(s).`,
        'ACCOUNT_LOCKED',
      );
    }

    // 2. Verify password
    const isPasswordValid = await comparePassword(input.password, user.passwordHash);

    if (!isPasswordValid) {
      const attempts = user.failedLoginAttempts + 1;

      if (attempts >= AUTH.MAX_FAILED_LOGINS) {
        const lockoutUntil = new Date(Date.now() + AUTH.LOCKOUT_DURATION_MS);
        await this.repo.updateUser(user.id, {
          failedLoginAttempts: attempts,
          lockoutUntil,
        });

        await createAuditLog({
          userId: user.id,
          action: 'ACCOUNT_LOCKED',
          entityType: 'user',
          entityId: user.id,
          details: { reason: 'Exceeded 5 failed login attempts', lockoutUntil },
          ipAddress: meta?.ip,
          userAgent: meta?.userAgent,
        });

        throw new UnauthorizedError(
          'Account locked due to 5 consecutive failed logins. Try again in 30 minutes.',
          'ACCOUNT_LOCKED',
        );
      } else {
        await this.repo.updateUser(user.id, {
          failedLoginAttempts: attempts,
        });

        throw new UnauthorizedError('Invalid email or password');
      }
    }

    // 3. User checks
    if (!user.isActive) {
      throw new ForbiddenError('Account is disabled. Please contact hostel administration.');
    }

    if (!user.isEmailVerified) {
      throw new ForbiddenError(
        'Email address not verified. Please verify your OTP to continue.',
        'EMAIL_NOT_VERIFIED',
      );
    }

    // Reset failed login attempts on successful authentication
    if (user.failedLoginAttempts > 0 || user.lockoutUntil) {
      await this.repo.updateUser(user.id, {
        failedLoginAttempts: 0,
        lockoutUntil: null,
      });
    }

    // 4. Issue access token and rotating refresh token
    const family = uuidv4();
    const access = signAccessToken({
      id: user.id,
      email: user.email,
      role: user.role,
    });
    const refresh = signRefreshToken(user.id, family);

    await this.repo.createRefreshToken(
      user.id,
      hashToken(refresh.token),
      family,
      refresh.expiresAt,
    );

    await createAuditLog({
      userId: user.id,
      action: 'USER_LOGIN',
      entityType: 'user',
      entityId: user.id,
      ipAddress: meta?.ip,
      userAgent: meta?.userAgent,
    });

    return {
      user: sanitizeUser(user),
      tokens: {
        accessToken: access.token,
        refreshToken: refresh.token,
        expiresIn: env.JWT_ACCESS_EXPIRY,
      },
    };
  }

  /**
   * Rotate refresh token and issue a fresh access token.
   * Enforces reuse detection across token families.
   */
  async refreshTokens(
    rawRefreshToken: string,
    meta?: { ip?: string; userAgent?: string },
  ): Promise<{ accessToken: string; refreshToken: string; expiresIn: string }> {
    verifyRefreshToken(rawRefreshToken);
    const tokenHash = hashToken(rawRefreshToken);

    const tokenRecord = await this.repo.findRefreshTokenByHash(tokenHash);

    if (!tokenRecord) {
      throw new UnauthorizedError('Invalid refresh token', 'INVALID_REFRESH_TOKEN');
    }

    // Reuse detection: If an already-revoked refresh token is presented, compromise is assumed!
    if (tokenRecord.isRevoked) {
      await this.repo.revokeRefreshTokenFamily(tokenRecord.family);

      await createAuditLog({
        userId: tokenRecord.userId,
        action: 'REFRESH_TOKEN_REUSE_DETECTED',
        entityType: 'refresh_token',
        entityId: tokenRecord.id,
        details: { family: tokenRecord.family },
        ipAddress: meta?.ip,
        userAgent: meta?.userAgent,
      });

      logger.warn(
        { userId: tokenRecord.userId, family: tokenRecord.family },
        '🚨 Refresh token reuse detected! Family revoked.',
      );

      throw new UnauthorizedError(
        'Token reuse detected. All sessions in this chain have been terminated for security.',
        'TOKEN_REUSE_DETECTED',
      );
    }

    if (tokenRecord.expiresAt < new Date()) {
      throw new UnauthorizedError('Refresh token has expired', 'REFRESH_TOKEN_EXPIRED');
    }

    // Revoke old token
    await this.repo.revokeRefreshToken(tokenRecord.id);

    // Issue replacement in the same rotation family
    const newRefresh = signRefreshToken(tokenRecord.userId, tokenRecord.family);
    await this.repo.createRefreshToken(
      tokenRecord.userId,
      hashToken(newRefresh.token),
      tokenRecord.family,
      newRefresh.expiresAt,
    );

    // Issue new access JWT
    const newAccess = signAccessToken({
      id: tokenRecord.user.id,
      email: tokenRecord.user.email,
      role: tokenRecord.user.role,
    });

    return {
      accessToken: newAccess.token,
      refreshToken: newRefresh.token,
      expiresIn: env.JWT_ACCESS_EXPIRY,
    };
  }

  /**
   * Invalidate access token (in Redis blacklist) and revoke refresh token.
   */
  async logout(
    userId: string,
    jti: string,
    refreshToken?: string,
    meta?: { ip?: string; userAgent?: string },
  ): Promise<{ message: string }> {
    // 15 minutes blacklist TTL
    await blacklistToken(jti, 900);

    if (refreshToken) {
      const hashed = hashToken(refreshToken);
      const record = await this.repo.findRefreshTokenByHash(hashed);
      if (record) {
        await this.repo.revokeRefreshToken(record.id);
      }
    }

    await createAuditLog({
      userId,
      action: 'USER_LOGOUT',
      entityType: 'user',
      entityId: userId,
      ipAddress: meta?.ip,
      userAgent: meta?.userAgent,
    });

    return { message: 'Successfully logged out' };
  }

  /**
   * Request password reset OTP.
   */
  async forgotPassword(
    input: ForgotPasswordInput,
    meta?: { ip?: string; userAgent?: string },
  ): Promise<{ message: string; devOtp?: string }> {
    const user = await this.repo.findUserByEmail(input.email);

    // Always return uniform message to prevent account enumeration
    if (!user) {
      return { message: 'If an account exists, a password reset code has been sent.' };
    }

    const rawOtp = generateOtp();
    const hashedOtp = await hashOtp(rawOtp);
    const expiresAt = new Date(Date.now() + env.OTP_EXPIRY_MINUTES * 60 * 1000);

    await this.repo.createOtpRecord(user.email, hashedOtp, OtpPurpose.PASSWORD_RESET, expiresAt);

    await createAuditLog({
      userId: user.id,
      action: 'PASSWORD_RESET_REQUESTED',
      entityType: 'user',
      entityId: user.id,
      ipAddress: meta?.ip,
      userAgent: meta?.userAgent,
    });

    if (env.NODE_ENV === 'development') {
      logger.info({ email: user.email, otp: rawOtp }, '🔑 [DEV OTP] Password reset OTP');
    }

    return {
      message: 'If an account exists, a password reset code has been sent.',
      ...(env.NODE_ENV === 'development' ? { devOtp: rawOtp } : {}),
    };
  }

  /**
   * Reset password with verified OTP.
   */
  async resetPassword(
    input: ResetPasswordInput,
    meta?: { ip?: string; userAgent?: string },
  ): Promise<{ message: string }> {
    const user = await this.repo.findUserByEmail(input.email);
    if (!user) {
      throw new BadRequestError('Invalid reset request');
    }

    const otpRecord = await this.repo.findLatestValidOtp(input.email, OtpPurpose.PASSWORD_RESET);
    if (!otpRecord) {
      throw new BadRequestError('Invalid or expired reset code');
    }

    if (otpRecord.attempts >= AUTH.OTP_MAX_ATTEMPTS) {
      await this.repo.markOtpAsUsed(otpRecord.id);
      throw new BadRequestError('Maximum attempts exceeded. Please request a new reset code.');
    }

    const isValid = await verifyOtp(input.otp, otpRecord.otpHash);
    if (!isValid) {
      await this.repo.incrementOtpAttempts(otpRecord.id);
      throw new BadRequestError('Invalid reset code');
    }

    await this.repo.markOtpAsUsed(otpRecord.id);

    const newPasswordHash = await hashPassword(input.newPassword);
    await this.repo.updateUser(user.id, {
      passwordHash: newPasswordHash,
      failedLoginAttempts: 0,
      lockoutUntil: null,
    });

    // Invalidate ALL active refresh tokens for the user across all devices
    await this.repo.revokeAllUserRefreshTokens(user.id);

    await createAuditLog({
      userId: user.id,
      action: 'PASSWORD_RESET_COMPLETED',
      entityType: 'user',
      entityId: user.id,
      ipAddress: meta?.ip,
      userAgent: meta?.userAgent,
    });

    return { message: 'Password reset successful. Please sign in with your new password.' };
  }
}

export const authService = new AuthService();
