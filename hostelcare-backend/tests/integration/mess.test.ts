import request from 'supertest';
import { createApp } from '../../src/app';
import { signAccessToken } from '../../src/utils/jwt';
import { Role, ComplaintStatus, ComplaintType, Priority, MealType } from '@prisma/client';
import { messRepository } from '../../src/modules/mess/mess.repository';
import { complaintsRepository } from '../../src/modules/complaints/complaints.repository';
import { prisma } from '../../src/config/database';

const app = createApp();

describe('Mess / Food Module — Integration Tests', () => {
  const studentId = '11111111-1111-1111-1111-111111111111';
  const otherStudentId = '22222222-2222-2222-2222-222222222222';
  const wardenId = '33333333-3333-3333-3333-333333333333';
  const messManagerId = '44444444-4444-4444-4444-444444444444';
  const adminId = '55555555-5555-5555-5555-555555555555';

  const blockAId = 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa';
  const blockBId = 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb';
  const menuId = 'mmmmmmmm-mmmm-mmmm-mmmm-mmmmmmmmmmmm';

  const studentToken = signAccessToken({ id: studentId, email: 'student1@college.edu', role: Role.STUDENT }).token;
  const otherStudentToken = signAccessToken({ id: otherStudentId, email: 'student2@college.edu', role: Role.STUDENT }).token;
  const wardenToken = signAccessToken({ id: wardenId, email: 'warden.blocka@college.edu', role: Role.WARDEN }).token;
  const messManagerToken = signAccessToken({ id: messManagerId, email: 'mess.blocka@college.edu', role: Role.MESS_MANAGER }).token;
  const adminToken = signAccessToken({ id: adminId, email: 'admin@college.edu', role: Role.ADMIN }).token;

  beforeEach(() => {
    // Default student allocation in Block A
    jest.spyOn(complaintsRepository, 'findStudentActiveAllocation').mockImplementation(async (uid) => {
      if (uid === studentId) {
        return {
          id: 'alloc-1',
          userId: studentId,
          blockId: blockAId,
          roomId: 'r1',
          allocatedAt: new Date(),
          deallocatedAt: null,
          isActive: true,
          room: {} as any,
          block: { id: blockAId, name: 'Block A', wardenId } as any,
        };
      }
      if (uid === otherStudentId) {
        return {
          id: 'alloc-2',
          userId: otherStudentId,
          blockId: blockBId, // In Block B!
          roomId: 'r2',
          allocatedAt: new Date(),
          deallocatedAt: null,
          isActive: true,
          room: {} as any,
          block: { id: blockBId, name: 'Block B', wardenId: 'w2' } as any,
        };
      }
      return null;
    });

    // Default block lookup
    (jest.spyOn(prisma.block, 'findFirst') as any).mockImplementation(async ({ where }: any) => {
      if (where?.messManagerId === messManagerId) {
        return { id: blockAId, name: 'Block A', messManagerId, wardenId };
      }
      return null;
    });
  });

  describe('1. Mess Menu CRUD', () => {
    it('should allow MESS_MANAGER to create a daily menu', async () => {
      jest.spyOn(messRepository, 'findMenuByBlockDateAndType').mockResolvedValueOnce(null);
      jest.spyOn(messRepository, 'createMenu').mockResolvedValueOnce({
        id: menuId,
        blockId: blockAId,
        menuDate: new Date('2026-11-20'),
        mealType: MealType.LUNCH,
        items: ['Rice', 'Dal Tadka', 'Paneer Butter Masala', 'Roti', 'Salad'],
        createdBy: messManagerId,
        createdAt: new Date(),
        updatedAt: new Date(),
      });

      const res = await request(app)
        .post('/api/v1/mess/menu')
        .set('Authorization', `Bearer ${messManagerToken}`)
        .send({
          menuDate: '2026-11-20',
          mealType: 'LUNCH',
          items: ['Rice', 'Dal Tadka', 'Paneer Butter Masala', 'Roti', 'Salad'],
        });

      expect(res.status).toBe(201);
      expect(res.body.success).toBe(true);
      expect(res.body.data.mealType).toBe('LUNCH');
    });

    it('should reject STUDENT attempting to create menu with 403 Forbidden', async () => {
      const res = await request(app)
        .post('/api/v1/mess/menu')
        .set('Authorization', `Bearer ${studentToken}`)
        .send({
          menuDate: '2026-11-20',
          mealType: 'LUNCH',
          items: ['Noodles'],
        });

      expect(res.status).toBe(403);
      expect(res.body.success).toBe(false);
    });

    it('should allow student to view menu for today', async () => {
      jest.spyOn(messRepository, 'findMenusByBlockAndDate').mockResolvedValueOnce([
        {
          id: menuId,
          blockId: blockAId,
          menuDate: new Date(),
          mealType: MealType.LUNCH,
          items: ['Rice', 'Sambar', 'Curd'],
          createdBy: messManagerId,
          createdAt: new Date(),
          updatedAt: new Date(),
          creator: { id: messManagerId, firstName: 'Anil', lastName: 'Verma' },
          ratings: [],
        },
      ]);

      const res = await request(app)
        .get('/api/v1/mess/menu')
        .set('Authorization', `Bearer ${studentToken}`);

      expect(res.status).toBe(200);
      expect(res.body.success).toBe(true);
      expect(res.body.data.meals.length).toBe(1);
      expect(res.body.data.meals[0].mealType).toBe('LUNCH');
    });
  });

  describe('2. Meal Rating (1-5 plus comment)', () => {
    it('should allow student to rate a meal from their assigned hostel block', async () => {
      jest.spyOn(messRepository, 'findMenuById').mockResolvedValueOnce({
        id: menuId,
        blockId: blockAId,
        menuDate: new Date(),
        mealType: MealType.LUNCH,
        items: ['Rice'],
        createdBy: messManagerId,
        createdAt: new Date(),
        updatedAt: new Date(),
        block: { id: blockAId } as any,
        creator: {} as any,
        ratings: [],
      });

      jest.spyOn(messRepository, 'upsertRating').mockResolvedValueOnce({
        id: 'rating-1',
        menuId,
        studentId,
        rating: 4,
        comment: 'Great paneer today!',
        createdAt: new Date(),
      });

      const res = await request(app)
        .post(`/api/v1/mess/menu/${menuId}/rate`)
        .set('Authorization', `Bearer ${studentToken}`)
        .send({
          rating: 4,
          comment: 'Great paneer today!',
        });

      expect(res.status).toBe(201);
      expect(res.body.success).toBe(true);
      expect(res.body.data.rating).toBe(4);
    });

    it('should reject invalid rating value (e.g. 6 or 0) with 422', async () => {
      const res = await request(app)
        .post(`/api/v1/mess/menu/${menuId}/rate`)
        .set('Authorization', `Bearer ${studentToken}`)
        .send({
          rating: 6, // Invalid rating!
        });

      expect(res.status).toBe(422);
      expect(res.body.errors.rating).toBeDefined();
    });

    it('should reject student from another block from rating the meal', async () => {
      jest.spyOn(messRepository, 'findMenuById').mockResolvedValueOnce({
        id: menuId,
        blockId: blockAId, // Menu is for Block A
        block: {} as any,
        creator: {} as any,
        ratings: [],
      } as any);

      // otherStudent is allocated in Block B
      const res = await request(app)
        .post(`/api/v1/mess/menu/${menuId}/rate`)
        .set('Authorization', `Bearer ${otherStudentToken}`)
        .send({ rating: 3 });

      expect(res.status).toBe(403);
      expect(res.body.message).toContain('assigned hostel mess');
    });
  });

  describe('3. Aggregated Ratings Endpoint', () => {
    it('should compute average rating, total count, star breakdown, and comments', async () => {
      jest.spyOn(messRepository, 'findMenuById').mockResolvedValueOnce({
        id: menuId,
      } as any);

      jest.spyOn(messRepository, 'getAggregatedRatings').mockResolvedValueOnce({
        totalRatings: 10,
        averageRating: 4.2,
        distribution: { 1: 0, 2: 1, 3: 1, 4: 3, 5: 5 },
        recentComments: [
          { rating: 5, comment: 'Loved it', studentName: 'Aarav P.', createdAt: new Date() },
        ],
      });

      const res = await request(app)
        .get(`/api/v1/mess/menu/${menuId}/ratings`)
        .set('Authorization', `Bearer ${studentToken}`);

      expect(res.status).toBe(200);
      expect(res.body.data.averageRating).toBe(4.2);
      expect(res.body.data.totalRatings).toBe(10);
      expect(res.body.data.distribution[5]).toBe(5);
    });
  });

  describe('4. Food Complaints & Anonymity Privacy Protection', () => {
    const messComplaintId = 'cccccccc-cccc-cccc-cccc-cccccccccccc';

    it('should create an anonymous mess complaint routed to warden and mess manager', async () => {
      (jest.spyOn(prisma.block, 'findUnique') as any).mockResolvedValueOnce({
        id: blockAId,
        name: 'Block A',
        wardenId,
        messManagerId,
      });

      jest.spyOn(complaintsRepository, 'createComplaint').mockResolvedValueOnce({
        id: messComplaintId,
        type: ComplaintType.MESS,
        studentId,
        blockId: blockAId,
        roomId: null, // MESS complaint must have null roomId
        category: 'FOOD_QUALITY',
        subcategory: null,
        title: 'Dal was stale and sour',
        description: 'The dal served during lunch smelled bad and tasted sour.',
        isAnonymous: true,
        status: ComplaintStatus.OPEN,
        priority: Priority.HIGH,
        assignedTo: null,
        resolvedBy: null,
        createdAt: new Date(),
        updatedAt: new Date(),
        resolvedAt: null,
        escalatedAt: null,
      });

      const res = await request(app)
        .post('/api/v1/mess/complaints')
        .set('Authorization', `Bearer ${studentToken}`)
        .send({
          category: 'FOOD_QUALITY',
          title: 'Dal was stale and sour',
          description: 'The dal served during lunch smelled bad and tasted sour.',
          isAnonymous: true,
          priority: 'HIGH',
        });

      expect(res.status).toBe(201);
      expect(res.body.data.isAnonymous).toBe(true);
      expect(res.body.data.type).toBe('MESS');
    });

    it('Privacy Check: Warden sees "Anonymous Student", but ADMIN sees real identity', async () => {
      const anonymousComplaintDoc = {
        id: messComplaintId,
        type: ComplaintType.MESS,
        studentId,
        blockId: blockAId,
        roomId: null,
        category: 'FOOD_QUALITY',
        title: 'Dal was stale',
        description: 'Description here',
        isAnonymous: true,
        status: ComplaintStatus.OPEN,
        priority: Priority.HIGH,
        student: { id: studentId, firstName: 'Aarav', lastName: 'Patel', email: 'aarav@college.edu', phone: '9876543210' },
        block: { id: blockAId, name: 'Block A', code: 'MH1-A', wardenId, messManagerId },
        room: null,
        assignee: null,
        resolver: null,
        attachments: [],
        comments: [],
        history: [],
        _count: { upvotes: 2 },
      };

      // Warden fetch
      jest.spyOn(complaintsRepository, 'findComplaintById').mockResolvedValueOnce(
        JSON.parse(JSON.stringify(anonymousComplaintDoc)),
      );

      const wardenRes = await request(app)
        .get(`/api/v1/complaints/${messComplaintId}`)
        .set('Authorization', `Bearer ${wardenToken}`);

      expect(wardenRes.status).toBe(200);
      // Warden CANNOT see student identity
      expect(wardenRes.body.data.studentId).toBeNull();
      expect(wardenRes.body.data.student.firstName).toBe('Anonymous');
      expect(wardenRes.body.data.student.email).toBe('anonymous@hostelcare.internal');

      // Admin fetch
      jest.spyOn(complaintsRepository, 'findComplaintById').mockResolvedValueOnce(
        JSON.parse(JSON.stringify(anonymousComplaintDoc)),
      );

      const adminRes = await request(app)
        .get(`/api/v1/complaints/${messComplaintId}`)
        .set('Authorization', `Bearer ${adminToken}`);

      expect(adminRes.status).toBe(200);
      // Admin CAN see real student identity
      expect(adminRes.body.data.studentId).toBe(studentId);
      expect(adminRes.body.data.student.firstName).toBe('Aarav');
      expect(adminRes.body.data.student.email).toBe('aarav@college.edu');
    });
  });

  describe('5. Upvotes on Mess Complaints', () => {
    const complaintId = 'cccccccc-cccc-cccc-cccc-cccccccccccc';

    it('should allow student in the same block to upvote a mess complaint', async () => {
      jest.spyOn(complaintsRepository, 'findComplaintById').mockResolvedValueOnce({
        id: complaintId,
        type: ComplaintType.MESS,
        blockId: blockAId,
      } as any);

      jest.spyOn(messRepository, 'findUpvote').mockResolvedValueOnce(null);
      jest.spyOn(messRepository, 'createUpvote').mockResolvedValueOnce({} as any);
      jest.spyOn(messRepository, 'countUpvotes').mockResolvedValueOnce(5);

      const res = await request(app)
        .post(`/api/v1/mess/complaints/${complaintId}/upvote`)
        .set('Authorization', `Bearer ${studentToken}`);

      expect(res.status).toBe(200);
      expect(res.body.success).toBe(true);
      expect(res.body.data.upvotesCount).toBe(5);
    });

    it('should reject upvoting twice by the same user with 409 Conflict', async () => {
      jest.spyOn(complaintsRepository, 'findComplaintById').mockResolvedValueOnce({
        id: complaintId,
        type: ComplaintType.MESS,
        blockId: blockAId,
      } as any);

      jest.spyOn(messRepository, 'findUpvote').mockResolvedValueOnce({} as any); // Already upvoted!

      const res = await request(app)
        .post(`/api/v1/mess/complaints/${complaintId}/upvote`)
        .set('Authorization', `Bearer ${studentToken}`);

      expect(res.status).toBe(409);
      expect(res.body.message).toContain('already upvoted');
    });

    it('should reject upvote from a student belonging to a different block with 403 Forbidden', async () => {
      jest.spyOn(complaintsRepository, 'findComplaintById').mockResolvedValueOnce({
        id: complaintId,
        type: ComplaintType.MESS,
        blockId: blockAId, // Complaint in Block A
      } as any);

      // otherStudent is in Block B!
      const res = await request(app)
        .post(`/api/v1/mess/complaints/${complaintId}/upvote`)
        .set('Authorization', `Bearer ${otherStudentToken}`);

      expect(res.status).toBe(403);
      expect(res.body.message).toContain('from your own hostel block');
    });

    it('should allow student to remove their upvote', async () => {
      jest.spyOn(complaintsRepository, 'findComplaintById').mockResolvedValueOnce({
        id: complaintId,
        type: ComplaintType.MESS,
      } as any);

      jest.spyOn(messRepository, 'deleteUpvote').mockResolvedValueOnce({ count: 1 });
      jest.spyOn(messRepository, 'countUpvotes').mockResolvedValueOnce(4);

      const res = await request(app)
        .delete(`/api/v1/mess/complaints/${complaintId}/upvote`)
        .set('Authorization', `Bearer ${studentToken}`);

      expect(res.status).toBe(200);
      expect(res.body.data.upvotesCount).toBe(4);
    });
  });

  describe('6. 48-Hour Auto-Escalation Engine', () => {
    it('should escalate complaints unresolved for over 48 hours to Admin', async () => {
      const overdueComplaint = {
        id: 'complaint-overdue-1',
        title: 'Water filter broken in mess',
        blockId: blockAId,
        block: { name: 'Block A' },
        status: ComplaintStatus.OPEN,
      };

      jest.spyOn(messRepository, 'findUnresolvedComplaintsOverdue').mockResolvedValueOnce([overdueComplaint as any]);
      const escalateSpy = jest.spyOn(messRepository, 'escalateComplaint').mockResolvedValueOnce(undefined);
      (jest.spyOn(prisma.user, 'findMany') as any).mockResolvedValueOnce([{ id: adminId }]);
      (jest.spyOn(prisma.notification, 'create') as any).mockResolvedValueOnce({} as any);

      const res = await request(app)
        .post('/api/v1/mess/escalate-overdue')
        .set('Authorization', `Bearer ${adminToken}`);

      expect(res.status).toBe(200);
      expect(res.body.data.escalatedCount).toBe(1);
      expect(escalateSpy).toHaveBeenCalledWith(
        overdueComplaint.id,
        adminId,
        expect.stringContaining('>48 hours'),
      );
    });
  });
});
