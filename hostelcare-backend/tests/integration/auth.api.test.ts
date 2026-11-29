import request from 'supertest';
import { createApp } from '../../src/app';
import { authService } from '../../src/modules/auth/auth.service';
import { signAccessToken } from '../../src/utils/jwt';
import { Role } from '../../src/shared/enums';

const app = createApp();

describe('Auth API Endpoints (Integration)', () => {
  describe('POST /api/v1/auth/register', () => {
    it('should return 422 when email is not from the authorized college domain', async () => {
      const res = await request(app)
        .post('/api/v1/auth/register')
        .send({
          email: 'attacker@gmail.com',
          password: 'StrongPassword@123',
          firstName: 'Evil',
          lastName: 'User',
        });

      expect(res.status).toBe(422);
      expect(res.body.success).toBe(false);
      expect(res.body.code).toBe('VALIDATION_ERROR');
      expect(res.body.errors.email).toBeDefined();
      expect(res.body.errors.email[0]).toContain('college email');
      // Ensure NO stack trace leak
      expect(res.body.stack).toBeUndefined();
    });

    it('should return 422 when password is weak (missing number and special char)', async () => {
      const res = await request(app)
        .post('/api/v1/auth/register')
        .send({
          email: 'student@college.edu',
          password: 'weakpassword',
          firstName: 'John',
          lastName: 'Doe',
        });

      expect(res.status).toBe(422);
      expect(res.body.success).toBe(false);
      expect(res.body.errors.password).toBeDefined();
    });

    it('should return 422 and reject mass-assignment fields (e.g. role injection)', async () => {
      const res = await request(app)
        .post('/api/v1/auth/register')
        .send({
          email: 'student@college.edu',
          password: 'StrongPassword@123',
          firstName: 'John',
          lastName: 'Doe',
          role: 'ADMIN', // Mass assignment attack
        });

      expect(res.status).toBe(422);
      expect(res.body.success).toBe(false);
      expect(res.body.errors._root || res.body.errors.role).toBeDefined();
    });

    it('should return 201 when payload is valid and college email is used', async () => {
      jest.spyOn(authService, 'register').mockResolvedValueOnce({
        message: 'Registration successful',
        email: 'student@college.edu',
        userId: '11111111-1111-1111-1111-111111111111',
      });

      const res = await request(app)
        .post('/api/v1/auth/register')
        .send({
          email: 'student@college.edu',
          password: 'StrongPassword@123',
          firstName: 'John',
          lastName: 'Doe',
        });

      expect(res.status).toBe(201);
      expect(res.body.success).toBe(true);
      expect(res.body.data.email).toBe('student@college.edu');
    });
  });

  describe('POST /api/v1/auth/verify-otp', () => {
    it('should return 422 if OTP is not 6 digits', async () => {
      const res = await request(app)
        .post('/api/v1/auth/verify-otp')
        .send({
          email: 'student@college.edu',
          otp: '123', // Invalid length
        });

      expect(res.status).toBe(422);
      expect(res.body.errors.otp).toBeDefined();
    });

    it('should return 200 with tokens when OTP is valid', async () => {
      jest.spyOn(authService, 'verifyOtp').mockResolvedValueOnce({
        user: {
          id: '11111111-1111-1111-1111-111111111111',
          email: 'student@college.edu',
          firstName: 'John',
          lastName: 'Doe',
          role: Role.STUDENT,
          phone: null,
          isActive: true,
          isEmailVerified: true,
          createdAt: new Date(),
        },
        tokens: {
          accessToken: 'fake-access-jwt',
          refreshToken: 'fake-refresh-jwt',
          expiresIn: '15m',
        },
      });

      const res = await request(app)
        .post('/api/v1/auth/verify-otp')
        .send({
          email: 'student@college.edu',
          otp: '123456',
        });

      expect(res.status).toBe(200);
      expect(res.body.success).toBe(true);
      expect(res.body.data.tokens.accessToken).toBe('fake-access-jwt');
    });
  });

  describe('POST /api/v1/auth/login', () => {
    it('should return 422 if email or password is missing', async () => {
      const res = await request(app)
        .post('/api/v1/auth/login')
        .send({
          email: 'student@college.edu',
        });

      expect(res.status).toBe(422);
      expect(res.body.errors.password).toBeDefined();
    });

    it('should return 200 and include rate-limiting headers', async () => {
      jest.spyOn(authService, 'login').mockResolvedValueOnce({
        user: {
          id: 'user-id',
          email: 'student@college.edu',
          firstName: 'John',
          lastName: 'Doe',
          role: Role.STUDENT,
          phone: null,
          isActive: true,
          isEmailVerified: true,
          createdAt: new Date(),
        },
        tokens: {
          accessToken: 'jwt.token.here',
          refreshToken: 'refresh.token.here',
          expiresIn: '15m',
        },
      });

      const res = await request(app)
        .post('/api/v1/auth/login')
        .send({
          email: 'student@college.edu',
          password: 'HostelCare@123',
        });

      expect(res.status).toBe(200);
      expect(res.body.success).toBe(true);
      expect(res.headers['x-ratelimit-limit']).toBeDefined();
    });
  });

  describe('POST /api/v1/auth/logout', () => {
    it('should return 401 when Authorization header is missing', async () => {
      const res = await request(app).post('/api/v1/auth/logout').send({});

      expect(res.status).toBe(401);
      expect(res.body.code).toBe('AUTH_REQUIRED');
      // Ensure NO stack trace leaked
      expect(res.body.stack).toBeUndefined();
    });

    it('should return 200 and blacklist token on valid Bearer JWT', async () => {
      const { token } = signAccessToken({
        id: 'user-id-123',
        email: 'student@college.edu',
        role: Role.STUDENT,
      });

      jest.spyOn(authService, 'logout').mockResolvedValueOnce({
        message: 'Successfully logged out',
      });

      const res = await request(app)
        .post('/api/v1/auth/logout')
        .set('Authorization', `Bearer ${token}`)
        .send({});

      expect(res.status).toBe(200);
      expect(res.body.success).toBe(true);
      expect(res.body.message).toBe('Successfully logged out');
    });
  });

  describe('Central Error Handler Stack Leak Prevention', () => {
    it('should never expose stack trace in 500 error responses in production or test', async () => {
      jest.spyOn(authService, 'login').mockImplementationOnce(() => {
        throw new Error('Database connection crashed');
      });

      const res = await request(app)
        .post('/api/v1/auth/login')
        .send({
          email: 'student@college.edu',
          password: 'HostelCare@123',
        });

      expect(res.status).toBe(500);
      expect(res.body.success).toBe(false);
      expect(res.body.code).toBe('INTERNAL_ERROR');
      expect(res.body.stack).toBeUndefined();
    });
  });
});
