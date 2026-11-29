// Jest environment setup
process.env.NODE_ENV = 'test';
process.env.PORT = '3001';
process.env.API_VERSION = 'v1';
process.env.DATABASE_URL = 'postgresql://postgres:postgres@localhost:5432/hostelcare_test';
process.env.DIRECT_URL = 'postgresql://postgres:postgres@localhost:5432/hostelcare_test';
process.env.REDIS_URL = '';
process.env.SUPABASE_URL = '';
process.env.SUPABASE_ANON_KEY = '';
process.env.SUPABASE_SERVICE_ROLE_KEY = '';
process.env.SUPABASE_STORAGE_BUCKET = '';
process.env.STORAGE_PROVIDER = 'local';
process.env.JWT_ACCESS_SECRET = 'test-access-secret-minimum-32-chars-long-security!';
process.env.JWT_REFRESH_SECRET = 'test-refresh-secret-minimum-32-chars-long-security!';
process.env.JWT_ACCESS_EXPIRY = '15m';
process.env.JWT_REFRESH_EXPIRY = '7d';
process.env.OTP_EXPIRY_MINUTES = '5';
process.env.SMTP_HOST = 'localhost';
process.env.SMTP_PORT = '587';
process.env.SMTP_USER = 'test';
process.env.SMTP_PASS = 'test';
process.env.STORAGE_BUCKET = 'test-bucket';
process.env.STORAGE_REGION = 'ap-south-1';
process.env.AWS_ACCESS_KEY_ID = 'test';
process.env.AWS_SECRET_ACCESS_KEY = 'test';
process.env.CORS_ORIGIN = 'http://localhost:3000';
process.env.BCRYPT_ROUNDS = '10';
process.env.RATE_LIMIT_WINDOW_MS = '900000';
process.env.RATE_LIMIT_MAX = '100';
process.env.ALLOWED_EMAIL_DOMAIN = 'college.edu';

// Mock audit logger so unit tests don't attempt DB writes to unreachable host
jest.mock('../../src/utils/audit', () => ({
  createAuditLog: jest.fn().mockResolvedValue(undefined),
}));

// Mock notification background triggers to prevent unmocked DB lookups during unit tests
jest.mock('../../src/modules/notifications/notifications.service', () => {
  const actual = jest.requireActual('../../src/modules/notifications/notifications.service');
  actual.notificationsService.notifyComplaintCreated = jest.fn().mockResolvedValue(undefined);
  actual.notificationsService.notifyStatusChanged = jest.fn().mockResolvedValue(undefined);
  actual.notificationsService.notifyCommentAdded = jest.fn().mockResolvedValue(undefined);
  actual.notificationsService.notifyEscalation = jest.fn().mockResolvedValue(undefined);
  return actual;
});
