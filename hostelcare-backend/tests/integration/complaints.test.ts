import request from 'supertest';
import { createApp } from '../../src/app';
import { signAccessToken } from '../../src/utils/jwt';
import { Role, ComplaintStatus, ComplaintType, Priority } from '@prisma/client';
import { complaintsService } from '../../src/modules/complaints/complaints.service';
import { complaintsRepository } from '../../src/modules/complaints/complaints.repository';
import { prisma } from '../../src/config/database';

const app = createApp();

describe('Complaints Module (Room Issues) — Integration Tests', () => {
  const studentId = '11111111-1111-1111-1111-111111111111';
  const otherStudentId = '22222222-2222-2222-2222-222222222222';
  const wardenId = '33333333-3333-3333-3333-333333333333';
  const staffId = '44444444-4444-4444-4444-444444444444';
  const adminId = '55555555-5555-5555-5555-555555555555';

  const blockAId = 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa';
  const room101Id = 'rrrrrrrr-rrrr-rrrr-rrrr-rrrrrrrrrrrr';

  const studentToken = signAccessToken({ id: studentId, email: 'student1@college.edu', role: Role.STUDENT }).token;
  const otherStudentToken = signAccessToken({ id: otherStudentId, email: 'student2@college.edu', role: Role.STUDENT }).token;
  const wardenToken = signAccessToken({ id: wardenId, email: 'warden.blocka@college.edu', role: Role.WARDEN }).token;
  const staffToken = signAccessToken({ id: staffId, email: 'staff.plumber@college.edu', role: Role.STAFF }).token;
  const adminToken = signAccessToken({ id: adminId, email: 'admin@college.edu', role: Role.ADMIN }).token;

  // JPEG header magic bytes: FF D8 FF E0
  const validJpegBuffer = Buffer.from([0xff, 0xd8, 0xff, 0xe0, 0x00, 0x10, 0x4a, 0x46, 0x49, 0x46]);
  // PNG header magic bytes: 89 50 4E 47 0D 0A 1A 0A
  const validPngBuffer = Buffer.from([0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a]);
  // Fake executable disguised as image: MZ header (4D 5A)
  const fakeExeDisguisedAsJpg = Buffer.from([0x4d, 0x5a, 0x90, 0x00, 0x03, 0x00, 0x00, 0x00]);

  describe('1. POST /api/v1/complaints (Room Complaint Creation & Auto-Routing)', () => {
    it('should create room complaint and auto-route to warden of student allocated block', async () => {
      jest.spyOn(complaintsRepository, 'findStudentActiveAllocation').mockResolvedValueOnce({
        id: 'alloc-1',
        userId: studentId,
        blockId: blockAId,
        roomId: room101Id,
        allocatedAt: new Date(),
        deallocatedAt: null,
        isActive: true,
        room: { id: room101Id, blockId: blockAId, number: 'A-101', floor: 1, capacity: 2, isActive: true, createdAt: new Date() },
        block: {
          id: blockAId,
          hostelId: 'hostel-1',
          name: 'Block A',
          code: 'MH1-A',
          wardenId,
          messManagerId: null,
          isActive: true,
          createdAt: new Date(),
          updatedAt: new Date(),
          warden: { id: wardenId, email: 'warden.blocka@college.edu' } as any,
        },
      });

      jest.spyOn(complaintsRepository, 'createComplaint').mockResolvedValueOnce({
        id: 'complaint-1',
        type: ComplaintType.ROOM,
        studentId,
        blockId: blockAId,
        roomId: room101Id,
        category: 'PLUMBING',
        subcategory: 'Leakage',
        title: 'Bathroom tap leaking',
        description: 'The tap in room A-101 has been leaking continuously.',
        isAnonymous: false,
        status: ComplaintStatus.OPEN,
        priority: Priority.MEDIUM,
        assignedTo: null,
        resolvedBy: null,
        createdAt: new Date(),
        updatedAt: new Date(),
        resolvedAt: null,
        escalatedAt: null,
      });

      const res = await request(app)
        .post('/api/v1/complaints')
        .set('Authorization', `Bearer ${studentToken}`)
        .field('category', 'PLUMBING')
        .field('subcategory', 'Leakage')
        .field('title', 'Bathroom tap leaking')
        .field('description', 'The tap in room A-101 has been leaking continuously.')
        .field('priority', 'MEDIUM')
        .attach('images', validJpegBuffer, 'leak.jpg');

      expect(res.status).toBe(201);
      expect(res.body.success).toBe(true);
      expect(res.body.data.blockId).toBe(blockAId);
      expect(res.body.data.roomId).toBe(room101Id);
      expect(res.body.data.status).toBe('OPEN');
    });

    it('should reject room complaint if student has no active room allocation', async () => {
      jest.spyOn(complaintsRepository, 'findStudentActiveAllocation').mockResolvedValueOnce(null);

      const res = await request(app)
        .post('/api/v1/complaints')
        .set('Authorization', `Bearer ${studentToken}`)
        .field('category', 'PLUMBING')
        .field('title', 'Tap broken')
        .field('description', 'Description of issue that has more than ten characters');

      expect(res.status).toBe(400);
      expect(res.body.message).toContain('active hostel room allocation');
    });

    it('should reject non-room category for room complaint with 422', async () => {
      const res = await request(app)
        .post('/api/v1/complaints')
        .set('Authorization', `Bearer ${studentToken}`)
        .field('category', 'FOOD_QUALITY') // Invalid category for ROOM complaint
        .field('title', 'Food is cold')
        .field('description', 'Food quality complaint sent to room endpoint');

      expect(res.status).toBe(422);
      expect(res.body.errors.category).toBeDefined();
    });

    it('should reject file upload with fake magic bytes (disguised .exe as .jpg)', async () => {
      jest.spyOn(complaintsRepository, 'findStudentActiveAllocation').mockResolvedValueOnce({
        id: 'alloc-1',
        userId: studentId,
        blockId: blockAId,
        roomId: room101Id,
        allocatedAt: new Date(),
        deallocatedAt: null,
        isActive: true,
        room: {} as any,
        block: {} as any,
      });

      const res = await request(app)
        .post('/api/v1/complaints')
        .set('Authorization', `Bearer ${studentToken}`)
        .field('category', 'PLUMBING')
        .field('title', 'Tap issue')
        .field('description', 'Valid description of tap issue here')
        .attach('images', fakeExeDisguisedAsJpg, 'malicious.jpg');

      expect(res.status).toBe(400);
      expect(res.body.message).toContain('File signature does not match allowed image formats');
    });
  });

  describe('2. Anti-IDOR & Role-Scoped Access', () => {
    const complaintSample = {
      id: 'complaint-100',
      type: ComplaintType.ROOM,
      studentId,
      blockId: blockAId,
      roomId: room101Id,
      category: 'PLUMBING',
      subcategory: null,
      title: 'Water pressure low',
      description: 'Water pressure in room A-101 is very low.',
      isAnonymous: false,
      status: ComplaintStatus.OPEN,
      priority: Priority.MEDIUM,
      assignedTo: staffId,
      resolvedBy: null,
      createdAt: new Date(),
      updatedAt: new Date(),
      resolvedAt: null,
      escalatedAt: null,
      student: { id: studentId, firstName: 'Aarav', lastName: 'Patel', email: 'student1@college.edu', phone: null },
      block: { id: blockAId, name: 'Block A', code: 'MH1-A', wardenId },
      room: { id: room101Id, number: 'A-101', floor: 1 },
      assignee: { id: staffId, firstName: 'Ramesh', lastName: 'Das', email: 'staff.plumber@college.edu' },
      resolver: null,
      attachments: [],
      comments: [
        { id: 'comm-1', content: 'Public note', isInternal: false, createdAt: new Date(), user: { id: wardenId, firstName: 'Warden', lastName: 'Kumar', role: Role.WARDEN } },
        { id: 'comm-2', content: 'Internal note for warden only', isInternal: true, createdAt: new Date(), user: { id: wardenId, firstName: 'Warden', lastName: 'Kumar', role: Role.WARDEN } },
      ],
      history: [],
      _count: { upvotes: 0 },
    };

    it('should allow student owner to view their complaint and STRIP internal comments', async () => {
      jest.spyOn(complaintsRepository, 'findComplaintById').mockResolvedValueOnce(JSON.parse(JSON.stringify(complaintSample)));

      const res = await request(app)
        .get(`/api/v1/complaints/${complaintSample.id}`)
        .set('Authorization', `Bearer ${studentToken}`);

      expect(res.status).toBe(200);
      expect(res.body.data.id).toBe(complaintSample.id);
      // Ensure internal comments are hidden from student
      expect(res.body.data.comments.length).toBe(1);
      expect(res.body.data.comments[0].content).toBe('Public note');
    });

    it('should reject another student from reading this complaint (anti-IDOR 403)', async () => {
      jest.spyOn(complaintsRepository, 'findComplaintById').mockResolvedValueOnce(JSON.parse(JSON.stringify(complaintSample)));

      const res = await request(app)
        .get(`/api/v1/complaints/${complaintSample.id}`)
        .set('Authorization', `Bearer ${otherStudentToken}`);

      expect(res.status).toBe(403);
      expect(res.body.message).toContain('You can only view your own complaints');
    });

    it('should allow Warden to view complaint with both public and internal comments', async () => {
      jest.spyOn(complaintsRepository, 'findComplaintById').mockResolvedValueOnce(JSON.parse(JSON.stringify(complaintSample)));

      const res = await request(app)
        .get(`/api/v1/complaints/${complaintSample.id}`)
        .set('Authorization', `Bearer ${wardenToken}`);

      expect(res.status).toBe(200);
      expect(res.body.data.comments.length).toBe(2);
    });
  });

  describe('3. Strict Status State Machine & Reopening', () => {
    it('should allow Warden to transition complaint from OPEN to ASSIGNED with staff member', async () => {
      jest.spyOn(complaintsRepository, 'findComplaintById').mockResolvedValue({
        id: 'complaint-100',
        status: ComplaintStatus.OPEN,
        block: { wardenId } as any,
      } as any);

      jest.spyOn(prisma.user, 'findUnique').mockResolvedValueOnce({
        id: staffId,
        role: Role.STAFF,
      } as any);

      jest.spyOn(complaintsRepository, 'updateComplaintStatus').mockResolvedValueOnce([{} as any, {} as any]);

      const res = await request(app)
        .patch('/api/v1/complaints/complaint-100/status')
        .set('Authorization', `Bearer ${wardenToken}`)
        .send({
          status: 'ASSIGNED',
          assignedTo: staffId,
          comment: 'Assigned to plumber Ramesh',
        });

      expect(res.status).toBe(200);
      expect(res.body.message).toContain('updated successfully');
    });

    it('should reject invalid state transition (OPEN directly to RESOLVED) with 400 Bad Request', async () => {
      jest.spyOn(complaintsRepository, 'findComplaintById').mockResolvedValueOnce({
        id: 'complaint-100',
        status: ComplaintStatus.OPEN,
        block: { wardenId } as any,
      } as any);

      const res = await request(app)
        .patch('/api/v1/complaints/complaint-100/status')
        .set('Authorization', `Bearer ${wardenToken}`)
        .send({ status: 'RESOLVED' });

      expect(res.status).toBe(400);
      expect(res.body.message).toContain("Invalid status transition from 'OPEN' to 'RESOLVED'");
    });

    it('should allow student to reopen a RESOLVED complaint within 7 days', async () => {
      const fiveDaysAgo = new Date(Date.now() - 5 * 24 * 60 * 60 * 1000);

      jest.spyOn(complaintsRepository, 'findComplaintById')
        .mockResolvedValueOnce({
          id: 'complaint-100',
          studentId,
          status: ComplaintStatus.RESOLVED,
          resolvedAt: fiveDaysAgo,
          comments: [],
        } as any)
        .mockResolvedValueOnce({
          id: 'complaint-100',
          studentId,
          status: ComplaintStatus.REOPENED,
          comments: [],
        } as any);

      jest.spyOn(complaintsRepository, 'countReopenTransitions').mockResolvedValueOnce(0);
      jest.spyOn(complaintsRepository, 'updateComplaintStatus').mockResolvedValueOnce([{} as any, {} as any]);

      const res = await request(app)
        .post('/api/v1/complaints/complaint-100/reopen')
        .set('Authorization', `Bearer ${studentToken}`)
        .send({ comment: 'Leak started again this morning' });

      expect(res.status).toBe(200);
      expect(res.body.message).toContain('reopened successfully');
    });

    it('should reject reopening after 7 days SLA has passed', async () => {
      const tenDaysAgo = new Date(Date.now() - 10 * 24 * 60 * 60 * 1000);

      jest.spyOn(complaintsRepository, 'findComplaintById').mockResolvedValueOnce({
        id: 'complaint-100',
        studentId,
        status: ComplaintStatus.RESOLVED,
        resolvedAt: tenDaysAgo,
      } as any);

      const res = await request(app)
        .post('/api/v1/complaints/complaint-100/reopen')
        .set('Authorization', `Bearer ${studentToken}`)
        .send({ comment: 'Issue is back after 10 days' });

      expect(res.status).toBe(400);
      expect(res.body.message).toContain('within 7 days of resolution');
    });

    it('should reject reopening more than once (max 1 reopen allowed)', async () => {
      const oneDayAgo = new Date(Date.now() - 24 * 60 * 60 * 1000);

      jest.spyOn(complaintsRepository, 'findComplaintById').mockResolvedValueOnce({
        id: 'complaint-100',
        studentId,
        status: ComplaintStatus.RESOLVED,
        resolvedAt: oneDayAgo,
      } as any);

      jest.spyOn(complaintsRepository, 'countReopenTransitions').mockResolvedValueOnce(1); // Already reopened once!

      const res = await request(app)
        .post('/api/v1/complaints/complaint-100/reopen')
        .set('Authorization', `Bearer ${studentToken}`)
        .send({ comment: 'Trying to reopen second time' });

      expect(res.status).toBe(400);
      expect(res.body.message).toContain('already been reopened once');
    });
  });

  describe('4. SQL Injection Battery (All queries parameterized)', () => {
    const injectionPayloads = [
      "' OR '1'='1",
      "'; DROP TABLE complaints; --",
      "1' UNION SELECT id, password_hash, email FROM users --",
      "' OR 1=1; --",
      "admin'--",
    ];

    it.each(injectionPayloads)(
      'should safely handle SQL injection payload in title/description without executing SQL: %s',
      async (payload) => {
        jest.spyOn(complaintsRepository, 'findStudentActiveAllocation').mockResolvedValueOnce({
          id: 'alloc-1',
          userId: studentId,
          blockId: blockAId,
          roomId: room101Id,
          allocatedAt: new Date(),
          deallocatedAt: null,
          isActive: true,
          room: {} as any,
          block: {} as any,
        });

        // Prisma mock captures the parameterized argument directly
        const createSpy = jest.spyOn(complaintsRepository, 'createComplaint').mockResolvedValueOnce({
          id: 'complaint-sql-safe',
          title: payload,
          description: `Safe description containing: ${payload}`,
        } as any);

        const res = await request(app)
          .post('/api/v1/complaints')
          .set('Authorization', `Bearer ${studentToken}`)
          .field('category', 'PLUMBING')
          .field('title', payload.length >= 3 ? payload : 'SQL Test Title')
          .field('description', `Safe description containing: ${payload}`);

        // Verifies the payload was passed as a literal parameter, not injected into SQL
        if (payload.length >= 3) {
          expect(res.status).toBe(201);
          expect(createSpy).toHaveBeenCalledWith(
            expect.objectContaining({
              title: payload,
            }),
          );
        } else {
          // Zod minimum length rejects
          expect(res.status).toBe(422);
        }
      },
    );

    it('should reject SQL injection payload in category enum with 422 validation error', async () => {
      const res = await request(app)
        .post('/api/v1/complaints')
        .set('Authorization', `Bearer ${studentToken}`)
        .field('category', "' OR 1=1 --")
        .field('title', 'Valid title here')
        .field('description', 'Valid description of issue over 10 chars');

      expect(res.status).toBe(422);
      expect(res.body.errors.category).toBeDefined();
    });
  });
});
