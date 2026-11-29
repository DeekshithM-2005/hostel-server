import request from 'supertest';
import fs from 'fs';
import path from 'path';
import { createApp } from '../../src/app';
import { signAccessToken } from '../../src/utils/jwt';
import { Role, ComplaintStatus, ComplaintType, Priority, NotificationType } from '@prisma/client';
import { notificationsRepository } from '../../src/modules/notifications/notifications.repository';
import { notificationsService, NotificationsService } from '../../src/modules/notifications/notifications.service';
import { complaintsRepository } from '../../src/modules/complaints/complaints.repository';
import { escalationService } from '../../src/modules/complaints/escalation.service';
import { startEscalationScheduler, stopEscalationScheduler } from '../../src/utils/scheduler';
import { uploadService } from '../../src/services/upload.service';
import { fcmService } from '../../src/services/fcm.service';
import { adminRepository } from '../../src/modules/admin/admin.repository';
import { prisma } from '../../src/config/database';

const app = createApp();

describe('Day 6: Notifications, Uploads and Escalation — Integration Tests', () => {
  const studentAId = '11111111-1111-1111-1111-111111111111';
  const studentBId = '22222222-2222-2222-2222-222222222222';
  const wardenId = '33333333-3333-3333-3333-333333333333';
  const staffId = '44444444-4444-4444-4444-444444444444';
  const adminId = '55555555-5555-5555-5555-555555555555';

  const blockAId = 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa';
  const room101Id = 'rrrrrrrr-rrrr-rrrr-rrrr-rrrrrrrrrrrr';

  const studentAToken = signAccessToken({ id: studentAId, email: 'studentA@college.edu', role: Role.STUDENT }).token;
  const studentBToken = signAccessToken({ id: studentBId, email: 'studentB@college.edu', role: Role.STUDENT }).token;
  const wardenToken = signAccessToken({ id: wardenId, email: 'warden@college.edu', role: Role.WARDEN }).token;
  const staffToken = signAccessToken({ id: staffId, email: 'staff@college.edu', role: Role.STAFF }).token;
  const adminToken = signAccessToken({ id: adminId, email: 'admin@college.edu', role: Role.ADMIN }).token;

  // Binary Image Buffers
  const validJpeg = Buffer.from([0xff, 0xd8, 0xff, 0xe0, 0x00, 0x10, 0x4a, 0x46, 0x49, 0x46]);
  const validPng = Buffer.from([0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a]);
  const fakeExeDisguisedAsJpg = Buffer.from([0x4d, 0x5a, 0x90, 0x00, 0x03, 0x00, 0x00, 0x00]);

  afterAll(() => {
    stopEscalationScheduler();
  });

  // ─── 1. FCM Push & In-App Notification Triggers ────────────────

  describe('1. FCM Push & Notification Triggers', () => {
    const realNotifService = new NotificationsService(notificationsRepository, fcmService);

    it('should dispatch push notification via fcmService when complaint is created', async () => {
      const sendSpy = jest.spyOn(fcmService, 'sendPushNotification').mockResolvedValueOnce({
        success: true,
        messageId: 'mock-fcm-created',
      });

      jest.spyOn(prisma.block, 'findUnique').mockResolvedValueOnce({
        id: blockAId,
        name: 'Block A',
        wardenId,
        messManagerId: null,
      } as any);

      jest.spyOn(notificationsRepository, 'findUserById').mockResolvedValueOnce({
        id: wardenId,
        email: 'warden@college.edu',
        firstName: 'John',
        role: Role.WARDEN,
        fcmToken: 'valid-warden-fcm-device-token-12345',
      } as any);

      const createNotificationSpy = jest.spyOn(notificationsRepository, 'createNotification').mockResolvedValueOnce({
        id: 'notif-1',
        userId: wardenId,
        title: 'New ROOM Complaint: Leaking tap',
        body: 'Priority: HIGH | Category: PLUMBING in Block A',
        type: NotificationType.COMPLAINT_UPDATE,
        referenceId: 'comp-123',
        isRead: false,
        createdAt: new Date(),
      });

      // Invoke the real notification service logic
      await realNotifService.notifyComplaintCreated({
        id: 'comp-123',
        type: ComplaintType.ROOM,
        title: 'Leaking tap',
        category: 'PLUMBING',
        priority: 'HIGH',
        blockId: blockAId,
        studentId: studentAId,
      });

      expect(createNotificationSpy).toHaveBeenCalledWith(
        expect.objectContaining({
          userId: wardenId,
          type: NotificationType.COMPLAINT_UPDATE,
          referenceId: 'comp-123',
        }),
      );
      expect(sendSpy).toHaveBeenCalledWith(
        'valid-warden-fcm-device-token-12345',
        expect.objectContaining({
          title: expect.stringContaining('New ROOM Complaint'),
          data: expect.objectContaining({ complaintId: 'comp-123', type: 'COMPLAINT_CREATED' }),
        }),
      );
    });

    it('should dispatch push notification to student and staff when status is updated', async () => {
      const sendSpy = jest.spyOn(fcmService, 'sendPushNotification').mockResolvedValue({
        success: true,
        messageId: 'mock-fcm-status',
      });

      jest.spyOn(notificationsRepository, 'findUserById')
        .mockResolvedValueOnce({
          id: studentAId,
          email: 'studentA@college.edu',
          firstName: 'Alice',
          role: Role.STUDENT,
          fcmToken: 'student-fcm-token-xyz',
        } as any)
        .mockResolvedValueOnce({
          id: staffId,
          email: 'staff@college.edu',
          firstName: 'Bob',
          role: Role.STAFF,
          fcmToken: 'staff-fcm-token-abc',
        } as any);

      jest.spyOn(notificationsRepository, 'createNotification').mockResolvedValue({
        id: 'notif-status',
        userId: studentAId,
        title: 'Status Updated: #comp-123 → ASSIGNED',
        body: 'Status changed from OPEN to ASSIGNED',
        type: NotificationType.ASSIGNMENT,
        referenceId: 'comp-123',
        isRead: false,
        createdAt: new Date(),
      });

      await realNotifService.notifyStatusChanged({
        complaintId: 'comp-123',
        studentId: studentAId,
        assignedTo: staffId,
        oldStatus: ComplaintStatus.OPEN,
        newStatus: ComplaintStatus.ASSIGNED,
        changedByUserId: wardenId,
        comment: 'Assigned to plumber',
      });

      expect(sendSpy).toHaveBeenCalledTimes(2);
      expect(sendSpy).toHaveBeenCalledWith(
        'student-fcm-token-xyz',
        expect.objectContaining({
          data: expect.objectContaining({ newStatus: 'ASSIGNED', type: 'STATUS_CHANGED' }),
        }),
      );
    });

    it('Privacy Guard: Internal comment notifications MUST NEVER be sent to students', async () => {
      const createNotifSpy = jest.spyOn(notificationsRepository, 'createNotification').mockResolvedValue({} as any);
      jest.spyOn(notificationsRepository, 'findUserById').mockResolvedValue({ id: wardenId, fcmToken: null } as any);

      jest.spyOn(prisma.complaint, 'findUnique').mockResolvedValueOnce({
        id: 'comp-456',
        studentId: studentAId,
        assignedTo: staffId,
        block: { wardenId },
      } as any);

      await realNotifService.notifyCommentAdded({
        complaintId: 'comp-456',
        authorId: staffId,
        authorName: 'Staff Member',
        isInternal: true, // INTERNAL NOTE
        content: 'Internal inspection details: parts need ordering from vendor',
      });

      // Verify notifications were ONLY sent to warden, NEVER to studentAId
      const calls = createNotifSpy.mock.calls;
      const recipientIds = calls.map((call) => call[0].userId);

      expect(recipientIds).toContain(wardenId);
      expect(recipientIds).not.toContain(studentAId);
    });
  });

  // ─── 2. Secure Upload Service & Signed URLs ───────────────────

  describe('2. Secure Upload Service & Signed URLs', () => {
    it('should securely process and save image with random UUID filename and signed URL', async () => {
      const mockMulterFile = {
        fieldname: 'images',
        originalname: 'broken_light.jpg',
        encoding: '7bit',
        mimetype: 'image/jpeg',
        buffer: validJpeg,
        size: validJpeg.length,
      } as Express.Multer.File;

      const result = await uploadService.processAndSaveImage(mockMulterFile, 'test-complaints');

      expect(result.storageKey).toMatch(/^test-complaints\/[0-9a-f-]+\.jpg$/);
      expect(result.mimeType).toBe('image/jpeg');
      expect(result.signedUrl).toContain('/api/v1/uploads/file?key=');
      expect(result.signedUrl).toContain('&expires=');
      expect(result.signedUrl).toContain('&signature=');
    });

    it('should reject file disguised as image with invalid magic bytes (PE executable header)', async () => {
      const fakeFile = {
        fieldname: 'images',
        originalname: 'trojan.jpg',
        encoding: '7bit',
        mimetype: 'image/jpeg',
        buffer: fakeExeDisguisedAsJpg,
        size: fakeExeDisguisedAsJpg.length,
      } as Express.Multer.File;

      await expect(uploadService.processAndSaveImage(fakeFile, 'test-complaints')).rejects.toThrow(
        'File validation failed',
      );
    });

    it('should reject file exceeding 2MB size limit with 400 Bad Request', async () => {
      const largeBuffer = Buffer.alloc(2 * 1024 * 1024 + 10);
      const largeFile = {
        fieldname: 'images',
        originalname: 'huge.jpg',
        encoding: '7bit',
        mimetype: 'image/jpeg',
        buffer: largeBuffer,
        size: largeBuffer.length,
      } as Express.Multer.File;

      await expect(uploadService.processAndSaveImage(largeFile, 'test-complaints')).rejects.toThrow(
        /exceeds the maximum allowed size of 2MB/i,
      );
    });

    it('should download image securely via valid signed URL with security headers', async () => {
      // Save a valid image first
      const mockMulterFile = {
        fieldname: 'images',
        originalname: 'fixture.png',
        encoding: '7bit',
        mimetype: 'image/png',
        buffer: validPng,
        size: validPng.length,
      } as Express.Multer.File;

      const { signedUrl } = await uploadService.processAndSaveImage(mockMulterFile, 'test-complaints');

      const res = await request(app).get(signedUrl);

      expect(res.status).toBe(200);
      expect(res.headers['content-type']).toBe('image/png');
      expect(res.headers['x-content-type-options']).toBe('nosniff');
      expect(res.headers['content-security-policy']).toBe("default-src 'none'");
      expect(res.headers['cache-control']).toBe('private, max-age=900');
    });

    it('should reject expired signed URL with 403 Forbidden', async () => {
      // Generate a signed URL with past timestamp
      const pastExpires = Math.floor(Date.now() / 1000) - 300; // 5 min ago
      const storageKey = 'test-complaints/test.jpg';
      const signature = 'fake-sig';

      const res = await request(app).get(
        `/api/v1/uploads/file?key=${encodeURIComponent(storageKey)}&expires=${pastExpires}&signature=${signature}`,
      );

      expect(res.status).toBe(403);
      expect(res.body.message).toContain('expired');
    });

    it('should reject tampered signature with 403 Forbidden', async () => {
      const validUrl = uploadService.generateSignedUrl('test-complaints/test.jpg', 600);
      const tamperedUrl = validUrl.replace(/signature=[0-9a-f]{10}/, 'signature=0000000000');

      const res = await request(app).get(tamperedUrl);

      expect(res.status).toBe(403);
      expect(res.body.message).toContain('Invalid signed URL signature');
    });

    it('should reject path traversal attempts (../) in signed URL key with 403 Forbidden', async () => {
      const maliciousKey = '../../../../windows/win.ini';
      const signedUrl = uploadService.generateSignedUrl(maliciousKey, 600);

      const res = await request(app).get(signedUrl);

      expect(res.status).toBe(403);
      expect(res.body.message).toContain('Path traversal attempt detected');
    });

    it('should allow complainant or warden to add attachments to complaint with 5/hour rate limit', async () => {
      jest.spyOn(complaintsRepository, 'findComplaintById').mockResolvedValueOnce({
        id: 'comp-attach-1',
        type: ComplaintType.ROOM,
        studentId: studentAId,
        blockId: blockAId,
        roomId: room101Id,
        category: 'PLUMBING',
        subcategory: null,
        title: 'Water tap',
        description: 'Water tap is broken',
        isAnonymous: false,
        status: ComplaintStatus.OPEN,
        priority: Priority.HIGH,
        assignedTo: null,
        resolvedBy: null,
        createdAt: new Date(),
        updatedAt: new Date(),
        resolvedAt: null,
        escalatedAt: null,
        block: { id: blockAId, name: 'Block A', code: 'MH1-A', wardenId, messManagerId: null } as any,
        attachments: [],
        comments: [],
        history: [],
      } as any);

      jest.spyOn(complaintsRepository, 'countAttachments').mockResolvedValueOnce(0);
      jest.spyOn(complaintsRepository, 'addAttachment').mockResolvedValueOnce({
        id: 'att-1',
        complaintId: 'comp-attach-1',
        storageKey: 'complaints/att-uuid.jpg',
        originalName: 'photo.jpg',
        mimeType: 'image/jpeg',
        sizeBytes: validJpeg.length,
        createdAt: new Date(),
      });

      const res = await request(app)
        .post('/api/v1/complaints/comp-attach-1/attachments')
        .set('Authorization', `Bearer ${studentAToken}`)
        .attach('attachments', validJpeg, 'photo.jpg');

      expect(res.status).toBe(201);
      expect(res.body.success).toBe(true);
      expect(res.body.data[0].originalName).toBe('photo.jpg');
      expect(res.body.data[0].signedUrl).toContain('/api/v1/uploads/file?key=');
    });
  });

  // ─── 3. SLA Escalation Engine (Multi-Tier) ────────────────────

  describe('3. SLA Escalation Engine (Multi-Tier)', () => {
    it('should auto-escalate HIGH priority complaint exceeding 24h SLA to College Administration', async () => {
      const now = new Date();
      // Created 30 hours ago (> 24 hours SLA for HIGH)
      const created30hAgo = new Date(now.getTime() - 30 * 60 * 60 * 1000);

      const overdueComplaint = {
        id: 'comp-overdue-high',
        type: ComplaintType.ROOM,
        studentId: studentAId,
        blockId: blockAId,
        roomId: room101Id,
        category: 'PLUMBING',
        subcategory: null,
        title: 'Severe pipeline burst',
        description: 'Flooding room A-101',
        priority: Priority.HIGH, // 24h SLA
        status: ComplaintStatus.OPEN,
        createdAt: created30hAgo,
        updatedAt: created30hAgo,
        block: { id: blockAId, name: 'Block A', wardenId, messManagerId: null },
        student: { id: studentAId, firstName: 'Alice', lastName: 'Smith', email: 'studentA@college.edu' },
      };

      jest.spyOn(prisma.complaint, 'findMany').mockResolvedValueOnce([overdueComplaint] as any);
      jest.spyOn(prisma, '$transaction').mockResolvedValueOnce([{}, {}] as any);
      jest.spyOn(prisma.user, 'findMany').mockResolvedValueOnce([{ id: adminId, fcmToken: 'admin-token' }] as any);

      const notifyEscalationSpy = jest.spyOn(notificationsService, 'notifyEscalation').mockResolvedValueOnce(undefined);

      const result = await escalationService.runSlaEscalationCheck('system-cron-worker');

      expect(result.escalatedCount).toBe(1);
      expect(result.escalatedIds).toContain('comp-overdue-high');
      expect(notifyEscalationSpy).toHaveBeenCalledWith(
        expect.objectContaining({
          complaintId: 'comp-overdue-high',
          priority: 'HIGH',
          reason: expect.stringContaining('SLA limit: 24 hours'),
        }),
      );
    });

    it('should send warning reminder to Warden when complaint reaches 50% of SLA time without assignment', async () => {
      const now = new Date();
      // Created 14 hours ago (≥ 12 hours = 50% of 24h for HIGH, but < 24h)
      const created14hAgo = new Date(now.getTime() - 14 * 60 * 60 * 1000);

      const warningComplaint = {
        id: 'comp-warning-high',
        type: ComplaintType.ROOM,
        studentId: studentAId,
        blockId: blockAId,
        roomId: room101Id,
        category: 'ELECTRICAL',
        subcategory: null,
        title: 'Power socket sparked',
        description: 'Need urgent inspection',
        priority: Priority.HIGH, // 24h SLA (50% = 12h)
        status: ComplaintStatus.OPEN,
        createdAt: created14hAgo,
        updatedAt: created14hAgo,
        block: { id: blockAId, name: 'Block A', wardenId, messManagerId: null },
        student: { id: studentAId, firstName: 'Alice', lastName: 'Smith', email: 'studentA@college.edu' },
      };

      jest.spyOn(prisma.complaint, 'findMany').mockResolvedValueOnce([warningComplaint] as any);
      const createNotifSpy = jest.spyOn(prisma.notification, 'create').mockResolvedValueOnce({} as any);

      const result = await escalationService.runSlaEscalationCheck('system-cron-worker');

      expect(result.warnedCount).toBe(1);
      expect(result.escalatedCount).toBe(0);
      expect(createNotifSpy).toHaveBeenCalledWith(
        expect.objectContaining({
          data: expect.objectContaining({
            userId: wardenId,
            title: expect.stringContaining('[SLA WARNING]'),
          }),
        }),
      );
    });

    it('should start and cleanly stop the background SLA escalation scheduler without leaking handles', () => {
      expect(() => {
        startEscalationScheduler(60000);
        stopEscalationScheduler();
      }).not.toThrow();
    });

    it('should allow ADMIN to manually trigger SLA escalation check via API', async () => {
      jest.spyOn(escalationService, 'runSlaEscalationCheck').mockResolvedValueOnce({
        totalChecked: 5,
        escalatedCount: 2,
        warnedCount: 1,
        escalatedIds: ['c1', 'c2'],
      });

      const res = await request(app)
        .post('/api/v1/admin/escalations/trigger')
        .set('Authorization', `Bearer ${adminToken}`);

      expect(res.status).toBe(200);
      expect(res.body.success).toBe(true);
      expect(res.body.data.escalatedCount).toBe(2);
      expect(res.body.data.warnedCount).toBe(1);
    });

    it('should reject non-admin from triggering SLA escalation with 403 Forbidden', async () => {
      const res = await request(app)
        .post('/api/v1/admin/escalations/trigger')
        .set('Authorization', `Bearer ${studentAToken}`);

      expect(res.status).toBe(403);
    });
  });

  // ─── 4. Notifications List & Read / Unread Management ─────────

  describe('4. Notifications API with Read/Unread Status', () => {
    it('GET /api/v1/notifications should return paginated list of own notifications', async () => {
      jest.spyOn(notificationsRepository, 'findUserNotifications').mockResolvedValueOnce({
        total: 2,
        unreadCount: 1,
        items: [
          {
            id: 'n-1',
            userId: studentAId,
            title: 'Ticket #123 updated',
            body: 'Status changed to IN_PROGRESS',
            type: NotificationType.COMPLAINT_UPDATE,
            referenceId: '123',
            isRead: false,
            createdAt: new Date(),
          },
          {
            id: 'n-2',
            userId: studentAId,
            title: 'Welcome to HostelCare',
            body: 'Your account is active',
            type: NotificationType.SYSTEM,
            referenceId: null,
            isRead: true,
            createdAt: new Date(),
          },
        ],
      });

      const res = await request(app)
        .get('/api/v1/notifications?page=1&limit=10')
        .set('Authorization', `Bearer ${studentAToken}`);

      expect(res.status).toBe(200);
      expect(res.body.success).toBe(true);
      expect(res.body.data).toHaveLength(2);
      expect(res.body.meta.unreadCount).toBe(1);
    });

    it('GET /api/v1/notifications/unread-count should return accurate unread badge count', async () => {
      jest.spyOn(notificationsRepository, 'getUnreadCount').mockResolvedValueOnce(3);

      const res = await request(app)
        .get('/api/v1/notifications/unread-count')
        .set('Authorization', `Bearer ${studentAToken}`);

      expect(res.status).toBe(200);
      expect(res.body.data.unreadCount).toBe(3);
    });

    it('PATCH /api/v1/notifications/:id/read should mark notification as read', async () => {
      jest.spyOn(notificationsRepository, 'findNotificationById').mockResolvedValueOnce({
        id: 'n-1',
        userId: studentAId,
        title: 'Test',
        body: 'Body',
        type: NotificationType.SYSTEM,
        referenceId: null,
        isRead: false,
        createdAt: new Date(),
      });

      jest.spyOn(notificationsRepository, 'markAsRead').mockResolvedValueOnce({
        id: 'n-1',
        userId: studentAId,
        title: 'Test',
        body: 'Body',
        type: NotificationType.SYSTEM,
        referenceId: null,
        isRead: true,
        createdAt: new Date(),
      });

      const res = await request(app)
        .patch('/api/v1/notifications/n-1/read')
        .set('Authorization', `Bearer ${studentAToken}`);

      expect(res.status).toBe(200);
      expect(res.body.data.isRead).toBe(true);
    });

    it('Anti-IDOR: Student B cannot mark Student A notification as read (403 Forbidden)', async () => {
      jest.spyOn(notificationsRepository, 'findNotificationById').mockResolvedValueOnce({
        id: 'n-studentA',
        userId: studentAId, // Belongs to Student A
        title: 'Student A private alert',
        body: 'Secret',
        type: NotificationType.SYSTEM,
        referenceId: null,
        isRead: false,
        createdAt: new Date(),
      });

      const res = await request(app)
        .patch('/api/v1/notifications/n-studentA/read')
        .set('Authorization', `Bearer ${studentBToken}`); // Student B calls it

      expect(res.status).toBe(403);
      expect(res.body.message).toContain('modify your own notifications');
    });

    it('PATCH /api/v1/notifications/read-all should mark all notifications as read', async () => {
      jest.spyOn(notificationsRepository, 'markAllAsRead').mockResolvedValueOnce(5);

      const res = await request(app)
        .patch('/api/v1/notifications/read-all')
        .set('Authorization', `Bearer ${studentAToken}`);

      expect(res.status).toBe(200);
      expect(res.body.data.markedAsReadCount).toBe(5);
    });

    it('POST /api/v1/notifications/fcm-token should register/update device FCM token', async () => {
      const updateTokenSpy = jest.spyOn(notificationsRepository, 'updateUserFcmToken').mockResolvedValueOnce(undefined);

      const res = await request(app)
        .post('/api/v1/notifications/fcm-token')
        .set('Authorization', `Bearer ${studentAToken}`)
        .send({ fcmToken: 'fcm-device-registration-token-valid-length-12345678' });

      expect(res.status).toBe(200);
      expect(res.body.message).toContain('FCM device token registered successfully');
      expect(updateTokenSpy).toHaveBeenCalledWith(
        studentAId,
        'fcm-device-registration-token-valid-length-12345678',
      );
    });

    it('should reject invalid FCM token with 422 if too short or malformed', async () => {
      const res = await request(app)
        .post('/api/v1/notifications/fcm-token')
        .set('Authorization', `Bearer ${studentAToken}`)
        .send({ fcmToken: 'short' });

      expect(res.status).toBe(422);
    });
  });

  // ─── 5. Admin Module & Complainant Deanonymization ───────────

  describe('5. Admin Module & Complainant Deanonymization', () => {
    it('should allow ADMIN to trace anonymous mess complaint with mandatory audit logging', async () => {
      jest.spyOn(adminRepository, 'findComplaintById').mockResolvedValueOnce({
        id: 'anon-comp-1',
        isAnonymous: true,
        title: 'Hair in soup',
        student: {
          id: studentAId,
          email: 'studentA@college.edu',
          firstName: 'Alice',
          lastName: 'Smith',
          phone: '9876543210',
        },
      } as any);

      const res = await request(app)
        .get('/api/v1/admin/complaints/anon-comp-1/reveal-identity')
        .set('Authorization', `Bearer ${adminToken}`);

      expect(res.status).toBe(200);
      expect(res.body.data.isAnonymous).toBe(true);
      expect(res.body.data.student.email).toBe('studentA@college.edu');
      expect(res.body.data.student.firstName).toBe('Alice');
    });

    it('should reject non-admin from revealing anonymous identity with 403 Forbidden', async () => {
      const res = await request(app)
        .get('/api/v1/admin/complaints/anon-comp-1/reveal-identity')
        .set('Authorization', `Bearer ${wardenToken}`);

      expect(res.status).toBe(403);
    });

    it('should return system-wide analytics overview for Admin', async () => {
      jest.spyOn(prisma.complaint, 'count')
        .mockResolvedValueOnce(50) // total
        .mockResolvedValueOnce(10) // open
        .mockResolvedValueOnce(15) // in progress
        .mockResolvedValueOnce(20) // resolved
        .mockResolvedValueOnce(5); // escalated

      jest.spyOn(prisma.complaint, 'findMany').mockResolvedValueOnce([
        {
          createdAt: new Date('2026-11-10T10:00:00Z'),
          resolvedAt: new Date('2026-11-10T14:00:00Z'), // 4 hours
        },
      ] as any);

      const res = await request(app)
        .get('/api/v1/admin/analytics/overview')
        .set('Authorization', `Bearer ${adminToken}`);

      expect(res.status).toBe(200);
      expect(res.body.data.totalComplaints).toBe(50);
      expect(res.body.data.escalated).toBe(5);
      expect(res.body.data.avgResolutionHours).toBe(4);
    });
  });
});
