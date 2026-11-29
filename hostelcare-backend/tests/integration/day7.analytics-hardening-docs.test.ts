import request from 'supertest';
import { createApp } from '../../src/app';
import { signAccessToken } from '../../src/utils/jwt';
import { Role, ComplaintStatus } from '@prisma/client';
import { adminRepository } from '../../src/modules/admin/admin.repository';
import { prisma } from '../../src/config/database';
import { createRateLimiter } from '../../src/middleware/rateLimiter';

const app = createApp();

describe('Day 7: Analytics, Hardening and Docs — Integration Tests', () => {
  const adminId = '55555555-5555-5555-5555-555555555555';
  const studentId = '11111111-1111-1111-1111-111111111111';
  const wardenId = '33333333-3333-3333-3333-333333333333';

  const adminToken = signAccessToken({ id: adminId, email: 'admin@college.edu', role: Role.ADMIN }).token;
  const studentToken = signAccessToken({ id: studentId, email: 'student@college.edu', role: Role.STUDENT }).token;
  const wardenToken = signAccessToken({ id: wardenId, email: 'warden@college.edu', role: Role.WARDEN }).token;

  // ─── 1. Admin Analytics Endpoints ──────────────────────────────

  describe('1. Admin Analytics Endpoints', () => {
    it('GET /api/v1/admin/analytics/overview should return system metrics', async () => {
      jest.spyOn(adminRepository, 'getAnalyticsOverview').mockResolvedValueOnce({
        totalComplaints: 100,
        open: 20,
        inProgress: 30,
        resolved: 45,
        escalated: 5,
        avgResolutionHours: 8.5,
      });

      const res = await request(app)
        .get('/api/v1/admin/analytics/overview')
        .set('Authorization', `Bearer ${adminToken}`);

      expect(res.status).toBe(200);
      expect(res.body.success).toBe(true);
      expect(res.body.data.totalComplaints).toBe(100);
      expect(res.body.data.escalated).toBe(5);
      expect(res.body.data.avgResolutionHours).toBe(8.5);
    });

    it('GET /api/v1/admin/analytics/categories should return breakdown by category with avg turnaround', async () => {
      jest.spyOn(adminRepository, 'getComplaintsByCategory').mockResolvedValueOnce([
        {
          category: 'PLUMBING',
          total: 40,
          open: 5,
          inProgress: 10,
          resolved: 23,
          escalated: 2,
          avgResolutionHours: 6.2,
        },
        {
          category: 'ELECTRICAL',
          total: 30,
          open: 4,
          inProgress: 6,
          resolved: 19,
          escalated: 1,
          avgResolutionHours: 4.8,
        },
      ]);

      const res = await request(app)
        .get('/api/v1/admin/analytics/categories')
        .set('Authorization', `Bearer ${adminToken}`);

      expect(res.status).toBe(200);
      expect(res.body.success).toBe(true);
      expect(res.body.data).toHaveLength(2);
      expect(res.body.data[0].category).toBe('PLUMBING');
      expect(res.body.data[0].avgResolutionHours).toBe(6.2);
    });

    it('GET /api/v1/admin/analytics/sla-breaches should return breach metrics and priority breakdown', async () => {
      jest.spyOn(adminRepository, 'getSlaBreaches').mockResolvedValueOnce({
        totalComplaints: 80,
        totalBreaches: 8,
        breachRatePercentage: 10.0,
        breachesByPriority: {
          CRITICAL: { total: 10, breached: 1 },
          HIGH: { total: 30, breached: 4 },
          MEDIUM: { total: 30, breached: 3 },
          LOW: { total: 10, breached: 0 },
        },
        recentBreaches: [
          {
            id: 'c-breach-1',
            title: 'Water pipe leak',
            priority: 'HIGH',
            blockName: 'Block A',
            status: 'ESCALATED',
            hoursToResolutionOrEscalation: 26.5,
            slaThresholdHours: 24,
          },
        ],
      });

      const res = await request(app)
        .get('/api/v1/admin/analytics/sla-breaches')
        .set('Authorization', `Bearer ${adminToken}`);

      expect(res.status).toBe(200);
      expect(res.body.success).toBe(true);
      expect(res.body.data.totalBreaches).toBe(8);
      expect(res.body.data.breachRatePercentage).toBe(10.0);
      expect(res.body.data.breachesByPriority.HIGH.breached).toBe(4);
    });

    it('GET /api/v1/admin/analytics/mess-trends should return mess ratings per hostel & meal type', async () => {
      jest.spyOn(adminRepository, 'getMessRatingTrends').mockResolvedValueOnce([
        {
          hostelId: 'h-1',
          hostelName: 'Mandakini Hostel',
          hostelCode: 'MH1',
          blockId: 'b-1',
          blockName: 'Block A',
          averageRating: 4.15,
          totalRatings: 120,
          mealTypeAverages: {
            BREAKFAST: 4.3,
            LUNCH: 3.9,
            SNACKS: 4.2,
            DINNER: 4.2,
          },
          messComplaintsCount: 3,
        },
      ]);

      const res = await request(app)
        .get('/api/v1/admin/analytics/mess-trends')
        .set('Authorization', `Bearer ${adminToken}`);

      expect(res.status).toBe(200);
      expect(res.body.success).toBe(true);
      expect(res.body.data[0].hostelName).toBe('Mandakini Hostel');
      expect(res.body.data[0].mealTypeAverages.BREAKFAST).toBe(4.3);
      expect(res.body.data[0].messComplaintsCount).toBe(3);
    });

    it('Access Control: Non-admin (Student/Warden) cannot access analytics endpoints (403 Forbidden)', async () => {
      const studentRes = await request(app)
        .get('/api/v1/admin/analytics/overview')
        .set('Authorization', `Bearer ${studentToken}`);
      expect(studentRes.status).toBe(403);

      const wardenRes = await request(app)
        .get('/api/v1/admin/analytics/categories')
        .set('Authorization', `Bearer ${wardenToken}`);
      expect(wardenRes.status).toBe(403);
    });
  });

  // ─── 2. Hardening, Security Headers & Request Correlation ─────

  describe('2. Hardening, Security Headers & Request Correlation', () => {
    it('should generate and return X-Request-Id header when client does not supply one', async () => {
      const res = await request(app).get('/api/v1/health');

      expect(res.status).toBe(200);
      expect(res.headers['x-request-id']).toBeDefined();
      expect(res.headers['x-request-id']).toMatch(
        /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i,
      );
    });

    it('should echo back valid client-supplied X-Request-Id for distributed tracing', async () => {
      const clientTraceId = 'client-trace-id-abc-12345';
      const res = await request(app)
        .get('/api/v1/health')
        .set('X-Request-Id', clientTraceId);

      expect(res.status).toBe(200);
      expect(res.headers['x-request-id']).toBe(clientTraceId);
    });

    it('should apply Helmet security headers (no-sniff, HSTS, referrer-policy)', async () => {
      const res = await request(app).get('/api/v1/health');

      expect(res.headers['x-content-type-options']).toBe('nosniff');
      expect(res.headers['strict-transport-security']).toContain('max-age=31536000');
      expect(res.headers['referrer-policy']).toBe('strict-origin-when-cross-origin');
    });

    it('should reject request body exceeding 100kb limit with 413 Payload Too Large', async () => {
      // 101 KB body exceeds 100kb BODY_LIMIT
      const oversizedPayload = {
        data: 'x'.repeat(105 * 1024),
      };

      const res = await request(app)
        .post('/api/v1/auth/login')
        .send(oversizedPayload);

      expect(res.status).toBe(413);
    });

    it('should enforce IP temporary ban after repeated violations', async () => {
      // Create a test limiter with low threshold to verify ban behavior
      const testLimiter = createRateLimiter({
        windowMs: 60000,
        max: 2,
      });

      const mockReq = {
        ip: '192.168.1.99',
        headers: {},
        socket: { remoteAddress: '192.168.1.99' },
      } as any;

      const mockRes = {
        setHeader: jest.fn(),
      } as any;

      const nextFn = jest.fn();

      // Trigger 2 allowed requests
      await testLimiter(mockReq, mockRes, nextFn);
      await testLimiter(mockReq, mockRes, nextFn);

      // Trigger 21 violations to cross IP_BAN_THRESHOLD (20)
      for (let i = 0; i < 22; i++) {
        await testLimiter(mockReq, mockRes, nextFn);
      }

      // Check that the last call passed TooManyRequestsError
      const lastError = nextFn.mock.calls[nextFn.mock.calls.length - 1][0];
      expect(lastError).toBeDefined();
      expect(lastError.statusCode).toBe(429);
      expect(mockRes.setHeader).toHaveBeenCalledWith('Retry-After', expect.any(String));
    });
  });

  // ─── 3. OpenAPI / Swagger Documentation ────────────────────────

  describe('3. OpenAPI / Swagger Documentation', () => {
    it('GET /docs should serve interactive Swagger UI HTML', async () => {
      const res = await request(app).get('/docs/');

      expect(res.status).toBe(200);
      expect(res.text).toContain('swagger-ui');
    });

    it('GET /api/v1/docs should also serve Swagger UI HTML', async () => {
      const res = await request(app).get('/api/v1/docs/');

      expect(res.status).toBe(200);
      expect(res.text).toContain('swagger-ui');
    });

    it('GET /docs/openapi.json should return valid OpenAPI 3.0.3 specification JSON', async () => {
      const res = await request(app).get('/docs/openapi.json');

      expect(res.status).toBe(200);
      expect(res.body.openapi).toBe('3.0.3');
      expect(res.body.info.title).toBe('HostelCare REST API');
      expect(res.body.components.securitySchemes.BearerAuth).toBeDefined();
      expect(res.body.paths['/auth/register']).toBeDefined();
      expect(res.body.paths['/complaints']).toBeDefined();
      expect(res.body.paths['/mess/menu']).toBeDefined();
      expect(res.body.paths['/notifications']).toBeDefined();
      expect(res.body.paths['/uploads/file']).toBeDefined();
      expect(res.body.paths['/admin/analytics/overview']).toBeDefined();
    });
  });
});
