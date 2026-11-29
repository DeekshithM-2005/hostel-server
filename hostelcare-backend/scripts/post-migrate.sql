-- ============================================================
-- HostelCare: Additional CHECK constraints & indexes
-- Run after initial Prisma migration:
--   psql -U postgres -d hostelcare -f scripts/post-migrate.sql
-- ============================================================

-- 1. Complaint category must match type
ALTER TABLE complaints
  ADD CONSTRAINT chk_complaint_category CHECK (
    (type = 'MESS' AND category IN ('FOOD_QUALITY', 'HYGIENE', 'QUANTITY', 'TIMING', 'MENU_ISSUE', 'OTHER'))
    OR
    (type = 'ROOM' AND category IN ('PLUMBING', 'ELECTRICAL', 'WIFI', 'CLEANING', 'FURNITURE', 'PEST_CONTROL', 'OTHER'))
  );

-- 2. ROOM complaints must have a room_id; MESS complaints must not
ALTER TABLE complaints
  ADD CONSTRAINT chk_complaint_room CHECK (
    (type = 'ROOM' AND room_id IS NOT NULL)
    OR
    (type = 'MESS' AND room_id IS NULL)
  );

-- 3. Only MESS complaints can be anonymous
ALTER TABLE complaints
  ADD CONSTRAINT chk_anonymous_mess_only CHECK (
    (is_anonymous = false) OR (type = 'MESS')
  );

-- 4. Mess rating must be 1–5
ALTER TABLE mess_ratings
  ADD CONSTRAINT chk_rating_range CHECK (rating >= 1 AND rating <= 5);

-- 5. Attachment size must be <= 2 MB (2097152 bytes)
ALTER TABLE complaint_attachments
  ADD CONSTRAINT chk_attachment_size CHECK (size_bytes > 0 AND size_bytes <= 2097152);

-- 6. Attachment mime type must be image/jpeg or image/png
ALTER TABLE complaint_attachments
  ADD CONSTRAINT chk_attachment_mime CHECK (mime_type IN ('image/jpeg', 'image/png'));

-- 7. Room floor must be non-negative
ALTER TABLE rooms
  ADD CONSTRAINT chk_room_floor CHECK (floor >= 0);

-- 8. Room capacity must be positive
ALTER TABLE rooms
  ADD CONSTRAINT chk_room_capacity CHECK (capacity >= 1);

-- 9. Failed login attempts must be non-negative
ALTER TABLE users
  ADD CONSTRAINT chk_failed_attempts CHECK (failed_login_attempts >= 0);

-- 10. OTP attempts must be non-negative and capped
ALTER TABLE otp_records
  ADD CONSTRAINT chk_otp_attempts CHECK (attempts >= 0 AND attempts <= 5);

-- 11. Violation count must be positive
ALTER TABLE rate_limit_violations
  ADD CONSTRAINT chk_violation_count CHECK (violation_count >= 1);

-- 12. Grant app user access to existing tables (idempotent)
GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA public TO hostelcare_app;
GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA public TO hostelcare_app;
