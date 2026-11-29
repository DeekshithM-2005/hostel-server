import request from 'supertest';
import { createApp } from '../../src/app';
import { signAccessToken } from '../../src/utils/jwt';
import { Role } from '../../src/shared/enums';
import { prisma } from '../../src/config/database';
import { hostelsService } from '../../src/modules/hostels/hostels.service';
import { usersService } from '../../src/modules/users/users.service';

const app = createApp();

describe('RBAC & Scope Security (Integration Tests)', () => {
  const studentToken = signAccessToken({
    id: 'student-uuid-1',
    email: 'student1@college.edu',
    role: Role.STUDENT,
  }).token;

  const wardenBlockAToken = signAccessToken({
    id: 'warden-blocka-uuid',
    email: 'warden.blocka@college.edu',
    role: Role.WARDEN,
  }).token;

  const wardenBlockBToken = signAccessToken({
    id: 'warden-blockb-uuid',
    email: 'warden.blockb@college.edu',
    role: Role.WARDEN,
  }).token;

  const adminToken = signAccessToken({
    id: 'admin-uuid-1',
    email: 'admin@college.edu',
    role: Role.ADMIN,
  }).token;

  describe('1. Student Role Enforcement (Cannot call Admin routes)', () => {
    it('should reject STUDENT attempting to create a hostel with 403 Forbidden', async () => {
      const res = await request(app)
        .post('/api/v1/hostels')
        .set('Authorization', `Bearer ${studentToken}`)
        .send({
          name: 'Hacker Hostel',
          code: 'HACK-1',
        });

      expect(res.status).toBe(403);
      expect(res.body.success).toBe(false);
      expect(res.body.message).toContain("Role 'STUDENT' is not authorized");
    });

    it('should reject STUDENT attempting to update a hostel with 403 Forbidden', async () => {
      const res = await request(app)
        .patch('/api/v1/hostels/11111111-1111-1111-1111-111111111111')
        .set('Authorization', `Bearer ${studentToken}`)
        .send({ name: 'Tampered Name' });

      expect(res.status).toBe(403);
      expect(res.body.success).toBe(false);
    });

    it('should reject STUDENT attempting to assign a warden with 403 Forbidden', async () => {
      const res = await request(app)
        .patch('/api/v1/blocks/11111111-1111-1111-1111-111111111111/assign-warden')
        .set('Authorization', `Bearer ${studentToken}`)
        .send({ wardenId: '22222222-2222-2222-2222-222222222222' });

      expect(res.status).toBe(403);
      expect(res.body.success).toBe(false);
    });

    it('should reject STUDENT attempting to allocate a room with 403 Forbidden', async () => {
      const res = await request(app)
        .post('/api/v1/allocations')
        .set('Authorization', `Bearer ${studentToken}`)
        .send({
          studentId: '11111111-1111-1111-1111-111111111111',
          roomId: '22222222-2222-2222-2222-222222222222',
        });

      expect(res.status).toBe(403);
      expect(res.body.success).toBe(false);
    });

    it('should reject STUDENT attempting bulk CSV import with 403 Forbidden', async () => {
      const res = await request(app)
        .post('/api/v1/allocations/bulk-import')
        .set('Authorization', `Bearer ${studentToken}`)
        .send({ csvContent: 'email,firstName,lastName,blockCode,roomNumber' });

      expect(res.status).toBe(403);
      expect(res.body.success).toBe(false);
    });
  });

  describe('2. Object-Level Scope Enforcement (Warden cannot access another block)', () => {
    const blockAId = 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa';
    const blockBId = 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb';

    beforeEach(() => {
      // Mock Prisma block lookup for ownership/scope middleware
      (jest.spyOn(prisma.block, 'findUnique') as any).mockImplementation(async ({ where }: any) => {
        if (where.id === blockAId) {
          return {
            id: blockAId,
            wardenId: 'warden-blocka-uuid', // Assigned to Warden A
            messManagerId: 'mess-a-uuid',
          };
        }
        if (where.id === blockBId) {
          return {
            id: blockBId,
            wardenId: 'warden-blockb-uuid', // Assigned to Warden B
            messManagerId: 'mess-b-uuid',
          };
        }
        return null;
      });
    });

    it('should reject Warden A when trying to inspect Block B details with 403 Forbidden', async () => {
      const res = await request(app)
        .get(`/api/v1/blocks/${blockBId}`)
        .set('Authorization', `Bearer ${wardenBlockAToken}`);

      expect(res.status).toBe(403);
      expect(res.body.success).toBe(false);
      expect(res.body.message).toContain('You are not the assigned warden for this hostel block');
    });

    it('should reject Warden A when trying to list rooms of Block B with 403 Forbidden', async () => {
      const res = await request(app)
        .get(`/api/v1/blocks/${blockBId}/rooms`)
        .set('Authorization', `Bearer ${wardenBlockAToken}`);

      expect(res.status).toBe(403);
      expect(res.body.success).toBe(false);
      expect(res.body.message).toContain('You are not the assigned warden for this hostel block');
    });

    it('should allow Warden A to access their own assigned Block A', async () => {
      jest.spyOn(hostelsService, 'getBlockById').mockResolvedValueOnce({
        id: blockAId,
        hostelId: 'hostel-1',
        name: 'Block A',
        code: 'MH1-A',
        wardenId: 'warden-blocka-uuid',
        messManagerId: null,
        isActive: true,
        createdAt: new Date(),
        updatedAt: new Date(),
      });

      const res = await request(app)
        .get(`/api/v1/blocks/${blockAId}`)
        .set('Authorization', `Bearer ${wardenBlockAToken}`);

      expect(res.status).toBe(200);
      expect(res.body.success).toBe(true);
      expect(res.body.data.id).toBe(blockAId);
    });

    it('should allow ADMIN unrestricted access to any block', async () => {
      jest.spyOn(hostelsService, 'getBlockById').mockResolvedValueOnce({
        id: blockBId,
        hostelId: 'hostel-1',
        name: 'Block B',
        code: 'MH1-B',
        wardenId: 'warden-blockb-uuid',
        messManagerId: null,
        isActive: true,
        createdAt: new Date(),
        updatedAt: new Date(),
      });

      const res = await request(app)
        .get(`/api/v1/blocks/${blockBId}`)
        .set('Authorization', `Bearer ${adminToken}`);

      expect(res.status).toBe(200);
      expect(res.body.success).toBe(true);
      expect(res.body.data.id).toBe(blockBId);
    });
  });

  describe('3. Student Profile API (/api/v1/users/me)', () => {
    it('should return caller own profile and active room allocation', async () => {
      jest.spyOn(usersService, 'getProfile').mockResolvedValueOnce({
        id: 'student-uuid-1',
        email: 'student1@college.edu',
        firstName: 'Aarav',
        lastName: 'Patel',
        role: Role.STUDENT,
        phone: '9876543210',
        isActive: true,
        isEmailVerified: true,
        allocation: {
          allocationId: 'alloc-1',
          allocatedAt: new Date(),
          room: { id: 'room-1', number: 'A-101', floor: 1 },
          block: { id: 'block-1', name: 'Block A', code: 'MH1-A' },
          hostel: { id: 'hostel-1', name: 'Main Hostel', code: 'MH-1' },
        },
      });

      const res = await request(app)
        .get('/api/v1/users/me')
        .set('Authorization', `Bearer ${studentToken}`);

      expect(res.status).toBe(200);
      expect(res.body.success).toBe(true);
      expect(res.body.data.id).toBe('student-uuid-1');
      expect(res.body.data.allocation.room.number).toBe('A-101');
      // Ensure password hash is NOT returned
      expect(res.body.data.passwordHash).toBeUndefined();
      expect(res.body.data.password).toBeUndefined();
    });

    it('should allow student to update their own contact details', async () => {
      jest.spyOn(usersService, 'updateProfile').mockResolvedValueOnce({
        id: 'student-uuid-1',
        email: 'student1@college.edu',
        firstName: 'Aarav',
        lastName: 'Patel',
        role: Role.STUDENT,
        phone: '9998887776',
        isActive: true,
        isEmailVerified: true,
        allocation: null,
      });

      const res = await request(app)
        .patch('/api/v1/users/me')
        .set('Authorization', `Bearer ${studentToken}`)
        .send({ phone: '9998887776' });

      expect(res.status).toBe(200);
      expect(res.body.success).toBe(true);
      expect(res.body.data.phone).toBe('9998887776');
    });

    it('should reject updating profile with invalid phone number format', async () => {
      const res = await request(app)
        .patch('/api/v1/users/me')
        .set('Authorization', `Bearer ${studentToken}`)
        .send({ phone: '123' }); // Invalid length

      expect(res.status).toBe(422);
      expect(res.body.success).toBe(false);
      expect(res.body.errors.phone).toBeDefined();
    });
  });

  describe('4. Admin Bulk CSV Import & Allocation', () => {
    it('should allow Admin to bulk import students with valid CSV format', async () => {
      jest.spyOn(hostelsService, 'bulkImportStudents').mockResolvedValueOnce({
        totalProcessed: 2,
        successCount: 2,
        failureCount: 0,
        errors: [],
      });

      const sampleCsv = `email,firstName,lastName,phone,blockCode,roomNumber
student.a@college.edu,Rahul,Sharma,9876543210,MH1-A,A-101
student.b@college.edu,Sneha,Gupta,9876543211,MH1-A,A-102`;

      const res = await request(app)
        .post('/api/v1/allocations/bulk-import')
        .set('Authorization', `Bearer ${adminToken}`)
        .send({ csvContent: sampleCsv });

      expect(res.status).toBe(200);
      expect(res.body.success).toBe(true);
      expect(res.body.data.successCount).toBe(2);
      expect(res.body.data.failureCount).toBe(0);
    });
  });
});
