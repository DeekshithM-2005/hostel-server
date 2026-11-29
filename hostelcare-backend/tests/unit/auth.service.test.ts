import { AuthService } from '../../src/modules/auth/auth.service';
import { AuthRepository } from '../../src/modules/auth/auth.repository';
import { hashPassword } from '../../src/utils/hash';
import { hashOtp } from '../../src/utils/otp';
import { OtpPurpose, Role, User } from '@prisma/client';
import {
  BadRequestError,
  ConflictError,
  ForbiddenError,
  UnauthorizedError,
} from '../../src/shared/errors';

describe('AuthService (Unit Tests)', () => {
  let service: AuthService;
  let mockRepo: jest.Mocked<AuthRepository>;

  const sampleUser: User = {
    id: '11111111-1111-1111-1111-111111111111',
    email: 'student@college.edu',
    passwordHash: '',
    role: Role.STUDENT,
    firstName: 'John',
    lastName: 'Doe',
    phone: '9876543210',
    isActive: true,
    isEmailVerified: true,
    failedLoginAttempts: 0,
    lockoutUntil: null,
    fcmToken: null,
    createdAt: new Date(),
    updatedAt: new Date(),
  };

  beforeAll(async () => {
    sampleUser.passwordHash = await hashPassword('HostelCare@123');
  });

  beforeEach(() => {
    mockRepo = {
      findUserByEmail: jest.fn(),
      findUserById: jest.fn(),
      createUser: jest.fn(),
      updateUser: jest.fn(),
      createOtpRecord: jest.fn(),
      findLatestValidOtp: jest.fn(),
      incrementOtpAttempts: jest.fn(),
      markOtpAsUsed: jest.fn(),
      createRefreshToken: jest.fn(),
      findRefreshTokenByHash: jest.fn(),
      revokeRefreshToken: jest.fn(),
      revokeRefreshTokenFamily: jest.fn(),
      revokeAllUserRefreshTokens: jest.fn(),
    } as unknown as jest.Mocked<AuthRepository>;

    service = new AuthService(mockRepo);
  });

  describe('register', () => {
    it('should successfully register a student with college email and create an OTP', async () => {
      mockRepo.findUserByEmail.mockResolvedValue(null);
      mockRepo.createUser.mockResolvedValue({
        ...sampleUser,
        isEmailVerified: false,
      });
      mockRepo.createOtpRecord.mockResolvedValue({} as any);

      const result = await service.register({
        email: 'student@college.edu',
        password: 'Password@123',
        firstName: 'John',
        lastName: 'Doe',
      });

      expect(result.email).toBe('student@college.edu');
      expect(result.userId).toBe(sampleUser.id);
      expect(mockRepo.createUser).toHaveBeenCalledWith(
        expect.objectContaining({
          email: 'student@college.edu',
          role: Role.STUDENT,
        }),
      );
      expect(mockRepo.createOtpRecord).toHaveBeenCalledWith(
        'student@college.edu',
        expect.any(String),
        OtpPurpose.REGISTRATION,
        expect.any(Date),
      );
    });

    it('should throw ConflictError if user with email already exists', async () => {
      mockRepo.findUserByEmail.mockResolvedValue(sampleUser);

      await expect(
        service.register({
          email: 'student@college.edu',
          password: 'Password@123',
          firstName: 'John',
          lastName: 'Doe',
        }),
      ).rejects.toThrow(ConflictError);
    });
  });

  describe('verifyOtp', () => {
    it('should successfully verify valid OTP, activate user, and return tokens', async () => {
      const validHashedOtp = await hashOtp('123456');

      mockRepo.findUserByEmail.mockResolvedValue({
        ...sampleUser,
        isEmailVerified: false,
      });
      mockRepo.findLatestValidOtp.mockResolvedValue({
        id: 'otp-id',
        email: 'student@college.edu',
        otpHash: validHashedOtp,
        purpose: OtpPurpose.REGISTRATION,
        attempts: 0,
        isUsed: false,
        expiresAt: new Date(Date.now() + 300000),
        createdAt: new Date(),
      });
      mockRepo.updateUser.mockResolvedValue({
        ...sampleUser,
        isEmailVerified: true,
      });
      mockRepo.createRefreshToken.mockResolvedValue({} as any);

      const result = await service.verifyOtp({
        email: 'student@college.edu',
        otp: '123456',
        purpose: OtpPurpose.REGISTRATION,
      });

      expect(result.user.isEmailVerified).toBe(true);
      expect(result.tokens.accessToken).toBeDefined();
      expect(result.tokens.refreshToken).toBeDefined();
      expect(mockRepo.markOtpAsUsed).toHaveBeenCalledWith('otp-id');
    });

    it('should reject invalid OTP and increment attempt counter', async () => {
      const validHashedOtp = await hashOtp('999999');

      mockRepo.findUserByEmail.mockResolvedValue(sampleUser);
      mockRepo.findLatestValidOtp.mockResolvedValue({
        id: 'otp-id',
        email: 'student@college.edu',
        otpHash: validHashedOtp,
        purpose: OtpPurpose.REGISTRATION,
        attempts: 0,
        isUsed: false,
        expiresAt: new Date(Date.now() + 300000),
        createdAt: new Date(),
      });

      await expect(
        service.verifyOtp({
          email: 'student@college.edu',
          otp: '123456',
          purpose: OtpPurpose.REGISTRATION,
        }),
      ).rejects.toThrow(BadRequestError);

      expect(mockRepo.incrementOtpAttempts).toHaveBeenCalledWith('otp-id');
    });

    it('should reject when maximum attempts (3) are exceeded', async () => {
      mockRepo.findUserByEmail.mockResolvedValue(sampleUser);
      mockRepo.findLatestValidOtp.mockResolvedValue({
        id: 'otp-id',
        email: 'student@college.edu',
        otpHash: 'somehash',
        purpose: OtpPurpose.REGISTRATION,
        attempts: 3,
        isUsed: false,
        expiresAt: new Date(Date.now() + 300000),
        createdAt: new Date(),
      });

      await expect(
        service.verifyOtp({
          email: 'student@college.edu',
          otp: '123456',
          purpose: OtpPurpose.REGISTRATION,
        }),
      ).rejects.toThrow(BadRequestError);

      expect(mockRepo.markOtpAsUsed).toHaveBeenCalledWith('otp-id');
    });
  });

  describe('login & account lockout', () => {
    it('should successfully authenticate user with correct credentials', async () => {
      mockRepo.findUserByEmail.mockResolvedValue(sampleUser);
      mockRepo.createRefreshToken.mockResolvedValue({} as any);

      const result = await service.login({
        email: 'student@college.edu',
        password: 'HostelCare@123',
      });

      expect(result.user.email).toBe(sampleUser.email);
      expect(result.tokens.accessToken).toBeDefined();
      expect(result.tokens.refreshToken).toBeDefined();
    });

    it('should reject invalid password and increment failed attempts', async () => {
      mockRepo.findUserByEmail.mockResolvedValue(sampleUser);

      await expect(
        service.login({
          email: 'student@college.edu',
          password: 'WrongPassword@123',
        }),
      ).rejects.toThrow(UnauthorizedError);

      expect(mockRepo.updateUser).toHaveBeenCalledWith(sampleUser.id, {
        failedLoginAttempts: 1,
      });
    });

    it('should lock account after 5 consecutive failed login attempts', async () => {
      const userNearLockout = {
        ...sampleUser,
        failedLoginAttempts: 4,
      };
      mockRepo.findUserByEmail.mockResolvedValue(userNearLockout);

      await expect(
        service.login({
          email: 'student@college.edu',
          password: 'WrongPassword@123',
        }),
      ).rejects.toThrow(/Account locked due to 5 consecutive failed logins/);

      expect(mockRepo.updateUser).toHaveBeenCalledWith(
        sampleUser.id,
        expect.objectContaining({
          failedLoginAttempts: 5,
          lockoutUntil: expect.any(Date),
        }),
      );
    });

    it('should reject login if account is currently locked', async () => {
      const lockedUser = {
        ...sampleUser,
        lockoutUntil: new Date(Date.now() + 15 * 60 * 1000), // locked for next 15 mins
      };
      mockRepo.findUserByEmail.mockResolvedValue(lockedUser);

      await expect(
        service.login({
          email: 'student@college.edu',
          password: 'HostelCare@123',
        }),
      ).rejects.toThrow(/temporarily locked/);
    });

    it('should reject login if email is not verified', async () => {
      const unverifiedUser = {
        ...sampleUser,
        isEmailVerified: false,
      };
      mockRepo.findUserByEmail.mockResolvedValue(unverifiedUser);

      await expect(
        service.login({
          email: 'student@college.edu',
          password: 'HostelCare@123',
        }),
      ).rejects.toThrow(ForbiddenError);
    });
  });

  describe('refresh token rotation & reuse detection', () => {
    it('should detect reuse of a revoked refresh token and revoke entire family', async () => {
      const { signRefreshToken } = await import('../../src/utils/jwt');
      const fakeFamily = 'test-family-123';
      const signed = signRefreshToken(sampleUser.id, fakeFamily);

      mockRepo.findRefreshTokenByHash.mockResolvedValue({
        id: 'token-1',
        userId: sampleUser.id,
        tokenHash: 'hashed',
        family: fakeFamily,
        isRevoked: true, // ALREADY REVOKED!
        expiresAt: new Date(Date.now() + 86400000),
        createdAt: new Date(),
        user: sampleUser,
      });

      await expect(service.refreshTokens(signed.token)).rejects.toThrow(
        /Token reuse detected/,
      );

      expect(mockRepo.revokeRefreshTokenFamily).toHaveBeenCalledWith(fakeFamily);
    });
  });

  describe('resetPassword', () => {
    it('should reset password, clear lockout, and revoke all active refresh tokens', async () => {
      const resetOtpHash = await hashOtp('654321');
      mockRepo.findUserByEmail.mockResolvedValue(sampleUser);
      mockRepo.findLatestValidOtp.mockResolvedValue({
        id: 'otp-id',
        email: 'student@college.edu',
        otpHash: resetOtpHash,
        purpose: OtpPurpose.PASSWORD_RESET,
        attempts: 0,
        isUsed: false,
        expiresAt: new Date(Date.now() + 300000),
        createdAt: new Date(),
      });

      const result = await service.resetPassword({
        email: 'student@college.edu',
        otp: '654321',
        newPassword: 'BrandNewPassword@123',
      });

      expect(result.message).toContain('Password reset successful');
      expect(mockRepo.updateUser).toHaveBeenCalledWith(
        sampleUser.id,
        expect.objectContaining({
          failedLoginAttempts: 0,
          lockoutUntil: null,
        }),
      );
      expect(mockRepo.revokeAllUserRefreshTokens).toHaveBeenCalledWith(sampleUser.id);
    });
  });
});
