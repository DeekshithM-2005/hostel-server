/**
 * Application-wide constants.
 * Centralised so rate-limit windows, size caps, etc. are never magic numbers.
 */

// ─── Rate Limiting ───────────────────────────────────────
export const RATE_LIMITS = {
  GLOBAL: { windowMs: 15 * 60 * 1000, max: 100 }, // 100 req / 15 min per IP
  LOGIN: { windowMs: 15 * 60 * 1000, max: 5 }, // 5 attempts / 15 min
  OTP: { windowMs: 15 * 60 * 1000, max: 5 }, // 5 OTPs / 15 min
  CREATE_COMPLAINT: { windowMs: 24 * 60 * 60 * 1000, max: 10 }, // 10 / day
  FILE_UPLOAD: { windowMs: 60 * 60 * 1000, max: 5 }, // 5 / hour
  IP_BAN_THRESHOLD: 20, // violations before temp ban
  IP_BAN_DURATION_MS: 60 * 60 * 1000, // 1 hour ban
} as const;

// ─── Auth ────────────────────────────────────────────────
export const AUTH = {
  MAX_FAILED_LOGINS: 5,
  LOCKOUT_DURATION_MS: 30 * 60 * 1000, // 30 min lockout
  OTP_LENGTH: 6,
  OTP_MAX_ATTEMPTS: 3,
  REFRESH_TOKEN_FAMILY_LIMIT: 5, // max active refresh tokens per user
} as const;

// ─── Uploads ─────────────────────────────────────────────
export const UPLOAD = {
  MAX_FILE_SIZE: 2 * 1024 * 1024, // 2 MB
  ALLOWED_MIME_TYPES: ['image/jpeg', 'image/png'] as string[],
  MAX_ATTACHMENTS_PER_COMPLAINT: 3,
} as const;

// ─── Body ────────────────────────────────────────────────
export const BODY_LIMIT = '100kb';

// ─── Pagination ──────────────────────────────────────────
export const PAGINATION = {
  DEFAULT_PAGE: 1,
  DEFAULT_LIMIT: 20,
  MAX_LIMIT: 100,
} as const;

// ─── Complaint ───────────────────────────────────────────
export const COMPLAINT = {
  TITLE_MAX_LENGTH: 200,
  DESCRIPTION_MAX_LENGTH: 2000,
  COMMENT_MAX_LENGTH: 1000,
  AUTO_ESCALATE_HOURS: 48,
  AUTO_CLOSE_DAYS: 7,
  MAX_REOPENS: 1,
} as const;

// ─── SLA Thresholds (Hours) ──────────────────────────────
export const SLA_HOURS = {
  CRITICAL: 12,
  HIGH: 24,
  MEDIUM: 72,
  LOW: 120,
} as const;

// ─── Signed URLs ─────────────────────────────────────────
export const SIGNED_URL = {
  EXPIRY_SECONDS: 900, // 15 minutes
} as const;

// ─── Scheduler ───────────────────────────────────────────
export const SCHEDULER = {
  ESCALATION_INTERVAL_MS: 60 * 60 * 1000, // 1 hour
} as const;
