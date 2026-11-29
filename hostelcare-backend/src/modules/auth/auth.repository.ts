import { prisma } from '../../config/database';
import { User, OtpRecord, RefreshToken, Role, OtpPurpose } from '@prisma/client';

export class AuthRepository {
  async findUserByEmail(email: string): Promise<User | null> {
    return prisma.user.findUnique({
      where: { email: email.toLowerCase() },
    });
  }

  async findUserById(id: string): Promise<User | null> {
    return prisma.user.findUnique({
      where: { id },
    });
  }

  async createUser(data: {
    email: string;
    passwordHash: string;
    firstName: string;
    lastName: string;
    phone?: string;
    role?: Role;
  }): Promise<User> {
    return prisma.user.create({
      data: {
        email: data.email.toLowerCase(),
        passwordHash: data.passwordHash,
        firstName: data.firstName,
        lastName: data.lastName,
        phone: data.phone || null,
        role: data.role ?? Role.STUDENT,
        isEmailVerified: false,
        isActive: true,
      },
    });
  }

  async updateUser(id: string, data: Partial<User>): Promise<User> {
    return prisma.user.update({
      where: { id },
      data,
    });
  }

  async createOtpRecord(
    email: string,
    otpHash: string,
    purpose: OtpPurpose,
    expiresAt: Date,
  ): Promise<OtpRecord> {
    // Invalidate prior unused OTPs for the same email and purpose
    await prisma.otpRecord.updateMany({
      where: { email: email.toLowerCase(), purpose, isUsed: false },
      data: { isUsed: true },
    });

    return prisma.otpRecord.create({
      data: {
        email: email.toLowerCase(),
        otpHash,
        purpose,
        expiresAt,
        attempts: 0,
        isUsed: false,
      },
    });
  }

  async findLatestValidOtp(email: string, purpose: OtpPurpose): Promise<OtpRecord | null> {
    return prisma.otpRecord.findFirst({
      where: {
        email: email.toLowerCase(),
        purpose,
        isUsed: false,
        expiresAt: { gt: new Date() },
      },
      orderBy: { createdAt: 'desc' },
    });
  }

  async incrementOtpAttempts(id: string): Promise<OtpRecord> {
    return prisma.otpRecord.update({
      where: { id },
      data: { attempts: { increment: 1 } },
    });
  }

  async markOtpAsUsed(id: string): Promise<OtpRecord> {
    return prisma.otpRecord.update({
      where: { id },
      data: { isUsed: true },
    });
  }

  async createRefreshToken(
    userId: string,
    tokenHash: string,
    family: string,
    expiresAt: Date,
  ): Promise<RefreshToken> {
    return prisma.refreshToken.create({
      data: {
        userId,
        tokenHash,
        family,
        expiresAt,
        isRevoked: false,
      },
    });
  }

  async findRefreshTokenByHash(tokenHash: string): Promise<(RefreshToken & { user: User }) | null> {
    return prisma.refreshToken.findFirst({
      where: { tokenHash },
      include: { user: true },
    });
  }

  async revokeRefreshToken(id: string): Promise<RefreshToken> {
    return prisma.refreshToken.update({
      where: { id },
      data: { isRevoked: true },
    });
  }

  async revokeRefreshTokenFamily(family: string): Promise<void> {
    await prisma.refreshToken.updateMany({
      where: { family },
      data: { isRevoked: true },
    });
  }

  async revokeAllUserRefreshTokens(userId: string): Promise<void> {
    await prisma.refreshToken.updateMany({
      where: { userId },
      data: { isRevoked: true },
    });
  }
}

export const authRepository = new AuthRepository();
