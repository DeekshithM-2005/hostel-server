-- ============================================================
-- HostelCare — Supabase PostgreSQL Schema (SQL Editor Ready)
-- Run 1st in Supabase Dashboard -> SQL Editor -> New query
-- Includes: 7 Enums, 17 Tables, Indexes, FKs, CHECKs, Triggers
-- ============================================================

CREATE SCHEMA IF NOT EXISTS "public";

-- ─── 1. Enums (Idempotent) ──────────────────────────────────

DO $$ BEGIN CREATE TYPE "Role" AS ENUM ('STUDENT', 'WARDEN', 'MESS_MANAGER', 'STAFF', 'ADMIN'); EXCEPTION WHEN duplicate_object THEN NULL; END $$;
DO $$ BEGIN CREATE TYPE "ComplaintType" AS ENUM ('MESS', 'ROOM'); EXCEPTION WHEN duplicate_object THEN NULL; END $$;
DO $$ BEGIN CREATE TYPE "ComplaintStatus" AS ENUM ('OPEN', 'ASSIGNED', 'IN_PROGRESS', 'RESOLVED', 'REOPENED', 'CLOSED', 'ESCALATED'); EXCEPTION WHEN duplicate_object THEN NULL; END $$;
DO $$ BEGIN CREATE TYPE "Priority" AS ENUM ('LOW', 'MEDIUM', 'HIGH', 'CRITICAL'); EXCEPTION WHEN duplicate_object THEN NULL; END $$;
DO $$ BEGIN CREATE TYPE "MealType" AS ENUM ('BREAKFAST', 'LUNCH', 'SNACKS', 'DINNER'); EXCEPTION WHEN duplicate_object THEN NULL; END $$;
DO $$ BEGIN CREATE TYPE "OtpPurpose" AS ENUM ('REGISTRATION', 'PASSWORD_RESET', 'EMAIL_VERIFY'); EXCEPTION WHEN duplicate_object THEN NULL; END $$;
DO $$ BEGIN CREATE TYPE "NotificationType" AS ENUM ('COMPLAINT_UPDATE', 'ASSIGNMENT', 'ESCALATION', 'MENU', 'SYSTEM'); EXCEPTION WHEN duplicate_object THEN NULL; END $$;

-- ─── 2. Tables ──────────────────────────────────────────────

CREATE TABLE IF NOT EXISTS "users" (
    "id" UUID NOT NULL DEFAULT gen_random_uuid(),
    "email" VARCHAR(255) NOT NULL,
    "password_hash" VARCHAR(255) NOT NULL,
    "role" "Role" NOT NULL DEFAULT 'STUDENT',
    "first_name" VARCHAR(100) NOT NULL,
    "last_name" VARCHAR(100) NOT NULL,
    "phone" VARCHAR(15),
    "is_active" BOOLEAN NOT NULL DEFAULT true,
    "is_email_verified" BOOLEAN NOT NULL DEFAULT false,
    "failed_login_attempts" INTEGER NOT NULL DEFAULT 0,
    "lockout_until" TIMESTAMP(3),
    "fcm_token" VARCHAR(500),
    "created_at" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    "updated_at" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT "users_pkey" PRIMARY KEY ("id"),
    CONSTRAINT "chk_failed_attempts" CHECK ("failed_login_attempts" >= 0)
);

CREATE TABLE IF NOT EXISTS "hostels" (
    "id" UUID NOT NULL DEFAULT gen_random_uuid(),
    "name" VARCHAR(100) NOT NULL,
    "code" VARCHAR(20) NOT NULL,
    "address" VARCHAR(500),
    "is_active" BOOLEAN NOT NULL DEFAULT true,
    "created_at" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    "updated_at" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT "hostels_pkey" PRIMARY KEY ("id")
);

CREATE TABLE IF NOT EXISTS "blocks" (
    "id" UUID NOT NULL DEFAULT gen_random_uuid(),
    "hostel_id" UUID NOT NULL,
    "name" VARCHAR(100) NOT NULL,
    "code" VARCHAR(20) NOT NULL,
    "warden_id" UUID,
    "mess_manager_id" UUID,
    "is_active" BOOLEAN NOT NULL DEFAULT true,
    "created_at" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    "updated_at" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT "blocks_pkey" PRIMARY KEY ("id")
);

CREATE TABLE IF NOT EXISTS "rooms" (
    "id" UUID NOT NULL DEFAULT gen_random_uuid(),
    "block_id" UUID NOT NULL,
    "room_number" VARCHAR(20) NOT NULL,
    "floor" INTEGER NOT NULL DEFAULT 0,
    "capacity" INTEGER NOT NULL DEFAULT 1,
    "is_active" BOOLEAN NOT NULL DEFAULT true,
    "created_at" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT "rooms_pkey" PRIMARY KEY ("id"),
    CONSTRAINT "chk_room_floor" CHECK ("floor" >= 0),
    CONSTRAINT "chk_room_capacity" CHECK ("capacity" >= 1)
);

CREATE TABLE IF NOT EXISTS "user_room_allocations" (
    "id" UUID NOT NULL DEFAULT gen_random_uuid(),
    "user_id" UUID NOT NULL,
    "room_id" UUID NOT NULL,
    "block_id" UUID NOT NULL,
    "allocated_at" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    "deallocated_at" TIMESTAMP(3),
    "is_active" BOOLEAN NOT NULL DEFAULT true,

    CONSTRAINT "user_room_allocations_pkey" PRIMARY KEY ("id")
);

CREATE TABLE IF NOT EXISTS "complaints" (
    "id" UUID NOT NULL DEFAULT gen_random_uuid(),
    "type" "ComplaintType" NOT NULL,
    "student_id" UUID,
    "block_id" UUID NOT NULL,
    "room_id" UUID,
    "category" VARCHAR(50) NOT NULL,
    "subcategory" VARCHAR(100),
    "title" VARCHAR(200) NOT NULL,
    "description" VARCHAR(2000) NOT NULL,
    "is_anonymous" BOOLEAN NOT NULL DEFAULT false,
    "status" "ComplaintStatus" NOT NULL DEFAULT 'OPEN',
    "priority" "Priority" NOT NULL DEFAULT 'MEDIUM',
    "assigned_to" UUID,
    "resolved_by" UUID,
    "created_at" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    "updated_at" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    "resolved_at" TIMESTAMP(3),
    "escalated_at" TIMESTAMP(3),

    CONSTRAINT "complaints_pkey" PRIMARY KEY ("id"),
    CONSTRAINT "chk_complaint_category" CHECK (
        ("type" = 'MESS' AND "category" IN ('FOOD_QUALITY', 'HYGIENE', 'QUANTITY', 'TIMING', 'MENU_ISSUE', 'OTHER'))
        OR
        ("type" = 'ROOM' AND "category" IN ('PLUMBING', 'ELECTRICAL', 'WIFI', 'CLEANING', 'FURNITURE', 'PEST_CONTROL', 'OTHER'))
    ),
    CONSTRAINT "chk_complaint_room" CHECK (
        ("type" = 'ROOM' AND "room_id" IS NOT NULL)
        OR
        ("type" = 'MESS' AND "room_id" IS NULL)
    ),
    CONSTRAINT "chk_anonymous_mess_only" CHECK (
        ("is_anonymous" = false) OR ("type" = 'MESS')
    )
);

CREATE TABLE IF NOT EXISTS "complaint_attachments" (
    "id" UUID NOT NULL DEFAULT gen_random_uuid(),
    "complaint_id" UUID NOT NULL,
    "storage_key" VARCHAR(500) NOT NULL,
    "original_name" VARCHAR(255) NOT NULL,
    "mime_type" VARCHAR(50) NOT NULL,
    "size_bytes" INTEGER NOT NULL,
    "created_at" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT "complaint_attachments_pkey" PRIMARY KEY ("id"),
    CONSTRAINT "chk_attachment_size" CHECK ("size_bytes" > 0 AND "size_bytes" <= 2097152),
    CONSTRAINT "chk_attachment_mime" CHECK ("mime_type" IN ('image/jpeg', 'image/png'))
);

CREATE TABLE IF NOT EXISTS "complaint_comments" (
    "id" UUID NOT NULL DEFAULT gen_random_uuid(),
    "complaint_id" UUID NOT NULL,
    "user_id" UUID NOT NULL,
    "content" VARCHAR(1000) NOT NULL,
    "is_internal" BOOLEAN NOT NULL DEFAULT false,
    "created_at" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT "complaint_comments_pkey" PRIMARY KEY ("id")
);

CREATE TABLE IF NOT EXISTS "complaint_status_history" (
    "id" UUID NOT NULL DEFAULT gen_random_uuid(),
    "complaint_id" UUID NOT NULL,
    "old_status" "ComplaintStatus" NOT NULL,
    "new_status" "ComplaintStatus" NOT NULL,
    "changed_by" UUID NOT NULL,
    "comment" VARCHAR(500),
    "created_at" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT "complaint_status_history_pkey" PRIMARY KEY ("id")
);

CREATE TABLE IF NOT EXISTS "complaint_upvotes" (
    "id" UUID NOT NULL DEFAULT gen_random_uuid(),
    "complaint_id" UUID NOT NULL,
    "user_id" UUID NOT NULL,
    "created_at" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT "complaint_upvotes_pkey" PRIMARY KEY ("id")
);

CREATE TABLE IF NOT EXISTS "mess_menus" (
    "id" UUID NOT NULL DEFAULT gen_random_uuid(),
    "block_id" UUID NOT NULL,
    "menu_date" DATE NOT NULL,
    "meal_type" "MealType" NOT NULL,
    "items" JSONB NOT NULL DEFAULT '[]',
    "created_by" UUID NOT NULL,
    "created_at" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    "updated_at" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT "mess_menus_pkey" PRIMARY KEY ("id")
);

CREATE TABLE IF NOT EXISTS "mess_ratings" (
    "id" UUID NOT NULL DEFAULT gen_random_uuid(),
    "menu_id" UUID NOT NULL,
    "student_id" UUID NOT NULL,
    "rating" INTEGER NOT NULL,
    "comment" VARCHAR(500),
    "created_at" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT "mess_ratings_pkey" PRIMARY KEY ("id"),
    CONSTRAINT "chk_rating_range" CHECK ("rating" >= 1 AND "rating" <= 5)
);

CREATE TABLE IF NOT EXISTS "refresh_tokens" (
    "id" UUID NOT NULL DEFAULT gen_random_uuid(),
    "user_id" UUID NOT NULL,
    "token_hash" VARCHAR(255) NOT NULL,
    "family" VARCHAR(255) NOT NULL,
    "is_revoked" BOOLEAN NOT NULL DEFAULT false,
    "expires_at" TIMESTAMP(3) NOT NULL,
    "created_at" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT "refresh_tokens_pkey" PRIMARY KEY ("id")
);

CREATE TABLE IF NOT EXISTS "otp_records" (
    "id" UUID NOT NULL DEFAULT gen_random_uuid(),
    "email" VARCHAR(255) NOT NULL,
    "otp_hash" VARCHAR(255) NOT NULL,
    "purpose" "OtpPurpose" NOT NULL,
    "attempts" INTEGER NOT NULL DEFAULT 0,
    "is_used" BOOLEAN NOT NULL DEFAULT false,
    "expires_at" TIMESTAMP(3) NOT NULL,
    "created_at" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT "otp_records_pkey" PRIMARY KEY ("id"),
    CONSTRAINT "chk_otp_attempts" CHECK ("attempts" >= 0 AND "attempts" <= 5)
);

CREATE TABLE IF NOT EXISTS "notifications" (
    "id" UUID NOT NULL DEFAULT gen_random_uuid(),
    "user_id" UUID NOT NULL,
    "title" VARCHAR(200) NOT NULL,
    "body" VARCHAR(1000) NOT NULL,
    "type" "NotificationType" NOT NULL,
    "reference_id" UUID,
    "is_read" BOOLEAN NOT NULL DEFAULT false,
    "created_at" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT "notifications_pkey" PRIMARY KEY ("id")
);

CREATE TABLE IF NOT EXISTS "audit_logs" (
    "id" UUID NOT NULL DEFAULT gen_random_uuid(),
    "user_id" UUID,
    "action" VARCHAR(100) NOT NULL,
    "entity_type" VARCHAR(50) NOT NULL,
    "entity_id" UUID,
    "details" JSONB DEFAULT '{}',
    "ip_address" VARCHAR(45),
    "user_agent" VARCHAR(500),
    "created_at" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT "audit_logs_pkey" PRIMARY KEY ("id")
);

CREATE TABLE IF NOT EXISTS "rate_limit_violations" (
    "id" UUID NOT NULL DEFAULT gen_random_uuid(),
    "ip_address" VARCHAR(45) NOT NULL,
    "user_id" UUID,
    "endpoint" VARCHAR(200) NOT NULL,
    "violation_count" INTEGER NOT NULL DEFAULT 1,
    "first_violation_at" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    "banned_until" TIMESTAMP(3),

    CONSTRAINT "rate_limit_violations_pkey" PRIMARY KEY ("id"),
    CONSTRAINT "chk_violation_count" CHECK ("violation_count" >= 1)
);

-- ─── 3. Indexes & Unique Constraints ────────────────────────

CREATE UNIQUE INDEX IF NOT EXISTS "users_email_key" ON "users"("email");
CREATE INDEX IF NOT EXISTS "users_email_idx" ON "users"("email");
CREATE INDEX IF NOT EXISTS "users_role_idx" ON "users"("role");
CREATE INDEX IF NOT EXISTS "users_is_active_idx" ON "users"("is_active");

CREATE UNIQUE INDEX IF NOT EXISTS "hostels_name_key" ON "hostels"("name");
CREATE UNIQUE INDEX IF NOT EXISTS "hostels_code_key" ON "hostels"("code");

CREATE UNIQUE INDEX IF NOT EXISTS "blocks_code_key" ON "blocks"("code");
CREATE INDEX IF NOT EXISTS "blocks_hostel_id_idx" ON "blocks"("hostel_id");
CREATE INDEX IF NOT EXISTS "blocks_warden_id_idx" ON "blocks"("warden_id");
CREATE INDEX IF NOT EXISTS "blocks_mess_manager_id_idx" ON "blocks"("mess_manager_id");
CREATE UNIQUE INDEX IF NOT EXISTS "blocks_hostel_id_name_key" ON "blocks"("hostel_id", "name");

CREATE INDEX IF NOT EXISTS "rooms_block_id_idx" ON "rooms"("block_id");
CREATE UNIQUE INDEX IF NOT EXISTS "rooms_block_id_room_number_key" ON "rooms"("block_id", "room_number");

CREATE INDEX IF NOT EXISTS "user_room_allocations_user_id_idx" ON "user_room_allocations"("user_id");
CREATE INDEX IF NOT EXISTS "user_room_allocations_room_id_idx" ON "user_room_allocations"("room_id");
CREATE INDEX IF NOT EXISTS "user_room_allocations_block_id_idx" ON "user_room_allocations"("block_id");
CREATE UNIQUE INDEX IF NOT EXISTS "user_room_allocations_user_id_is_active_key" ON "user_room_allocations"("user_id", "is_active");

CREATE INDEX IF NOT EXISTS "complaints_student_id_idx" ON "complaints"("student_id");
CREATE INDEX IF NOT EXISTS "complaints_block_id_idx" ON "complaints"("block_id");
CREATE INDEX IF NOT EXISTS "complaints_status_idx" ON "complaints"("status");
CREATE INDEX IF NOT EXISTS "complaints_type_idx" ON "complaints"("type");
CREATE INDEX IF NOT EXISTS "complaints_assigned_to_idx" ON "complaints"("assigned_to");
CREATE INDEX IF NOT EXISTS "complaints_created_at_idx" ON "complaints"("created_at");
CREATE INDEX IF NOT EXISTS "complaints_block_id_status_idx" ON "complaints"("block_id", "status");
CREATE INDEX IF NOT EXISTS "complaints_block_id_type_status_idx" ON "complaints"("block_id", "type", "status");

CREATE INDEX IF NOT EXISTS "complaint_attachments_complaint_id_idx" ON "complaint_attachments"("complaint_id");

CREATE INDEX IF NOT EXISTS "complaint_comments_complaint_id_idx" ON "complaint_comments"("complaint_id");
CREATE INDEX IF NOT EXISTS "complaint_comments_user_id_idx" ON "complaint_comments"("user_id");

CREATE INDEX IF NOT EXISTS "complaint_status_history_complaint_id_idx" ON "complaint_status_history"("complaint_id");
CREATE INDEX IF NOT EXISTS "complaint_status_history_created_at_idx" ON "complaint_status_history"("created_at");

CREATE INDEX IF NOT EXISTS "complaint_upvotes_complaint_id_idx" ON "complaint_upvotes"("complaint_id");
CREATE UNIQUE INDEX IF NOT EXISTS "complaint_upvotes_complaint_id_user_id_key" ON "complaint_upvotes"("complaint_id", "user_id");

CREATE INDEX IF NOT EXISTS "mess_menus_block_id_idx" ON "mess_menus"("block_id");
CREATE INDEX IF NOT EXISTS "mess_menus_menu_date_idx" ON "mess_menus"("menu_date");
CREATE UNIQUE INDEX IF NOT EXISTS "mess_menus_block_id_menu_date_meal_type_key" ON "mess_menus"("block_id", "menu_date", "meal_type");

CREATE INDEX IF NOT EXISTS "mess_ratings_menu_id_idx" ON "mess_ratings"("menu_id");
CREATE UNIQUE INDEX IF NOT EXISTS "mess_ratings_menu_id_student_id_key" ON "mess_ratings"("menu_id", "student_id");

CREATE INDEX IF NOT EXISTS "refresh_tokens_user_id_idx" ON "refresh_tokens"("user_id");
CREATE INDEX IF NOT EXISTS "refresh_tokens_token_hash_idx" ON "refresh_tokens"("token_hash");
CREATE INDEX IF NOT EXISTS "refresh_tokens_family_idx" ON "refresh_tokens"("family");
CREATE INDEX IF NOT EXISTS "refresh_tokens_expires_at_idx" ON "refresh_tokens"("expires_at");

CREATE INDEX IF NOT EXISTS "otp_records_email_purpose_idx" ON "otp_records"("email", "purpose");
CREATE INDEX IF NOT EXISTS "otp_records_expires_at_idx" ON "otp_records"("expires_at");

CREATE INDEX IF NOT EXISTS "notifications_user_id_is_read_idx" ON "notifications"("user_id", "is_read");
CREATE INDEX IF NOT EXISTS "notifications_user_id_created_at_idx" ON "notifications"("user_id", "created_at");

CREATE INDEX IF NOT EXISTS "audit_logs_user_id_idx" ON "audit_logs"("user_id");
CREATE INDEX IF NOT EXISTS "audit_logs_action_idx" ON "audit_logs"("action");
CREATE INDEX IF NOT EXISTS "audit_logs_entity_type_entity_id_idx" ON "audit_logs"("entity_type", "entity_id");
CREATE INDEX IF NOT EXISTS "audit_logs_created_at_idx" ON "audit_logs"("created_at");

CREATE INDEX IF NOT EXISTS "rate_limit_violations_ip_address_idx" ON "rate_limit_violations"("ip_address");
CREATE INDEX IF NOT EXISTS "rate_limit_violations_user_id_idx" ON "rate_limit_violations"("user_id");

-- ─── 4. Foreign Keys (Idempotent) ───────────────────────────

DO $$ BEGIN ALTER TABLE "blocks" ADD CONSTRAINT "blocks_hostel_id_fkey" FOREIGN KEY ("hostel_id") REFERENCES "hostels"("id") ON DELETE RESTRICT ON UPDATE CASCADE; EXCEPTION WHEN duplicate_object THEN NULL; END $$;
DO $$ BEGIN ALTER TABLE "blocks" ADD CONSTRAINT "blocks_warden_id_fkey" FOREIGN KEY ("warden_id") REFERENCES "users"("id") ON DELETE SET NULL ON UPDATE CASCADE; EXCEPTION WHEN duplicate_object THEN NULL; END $$;
DO $$ BEGIN ALTER TABLE "blocks" ADD CONSTRAINT "blocks_mess_manager_id_fkey" FOREIGN KEY ("mess_manager_id") REFERENCES "users"("id") ON DELETE SET NULL ON UPDATE CASCADE; EXCEPTION WHEN duplicate_object THEN NULL; END $$;

DO $$ BEGIN ALTER TABLE "rooms" ADD CONSTRAINT "rooms_block_id_fkey" FOREIGN KEY ("block_id") REFERENCES "blocks"("id") ON DELETE RESTRICT ON UPDATE CASCADE; EXCEPTION WHEN duplicate_object THEN NULL; END $$;

DO $$ BEGIN ALTER TABLE "user_room_allocations" ADD CONSTRAINT "user_room_allocations_user_id_fkey" FOREIGN KEY ("user_id") REFERENCES "users"("id") ON DELETE RESTRICT ON UPDATE CASCADE; EXCEPTION WHEN duplicate_object THEN NULL; END $$;
DO $$ BEGIN ALTER TABLE "user_room_allocations" ADD CONSTRAINT "user_room_allocations_room_id_fkey" FOREIGN KEY ("room_id") REFERENCES "rooms"("id") ON DELETE RESTRICT ON UPDATE CASCADE; EXCEPTION WHEN duplicate_object THEN NULL; END $$;
DO $$ BEGIN ALTER TABLE "user_room_allocations" ADD CONSTRAINT "user_room_allocations_block_id_fkey" FOREIGN KEY ("block_id") REFERENCES "blocks"("id") ON DELETE RESTRICT ON UPDATE CASCADE; EXCEPTION WHEN duplicate_object THEN NULL; END $$;

DO $$ BEGIN ALTER TABLE "complaints" ADD CONSTRAINT "complaints_student_id_fkey" FOREIGN KEY ("student_id") REFERENCES "users"("id") ON DELETE SET NULL ON UPDATE CASCADE; EXCEPTION WHEN duplicate_object THEN NULL; END $$;
DO $$ BEGIN ALTER TABLE "complaints" ADD CONSTRAINT "complaints_block_id_fkey" FOREIGN KEY ("block_id") REFERENCES "blocks"("id") ON DELETE RESTRICT ON UPDATE CASCADE; EXCEPTION WHEN duplicate_object THEN NULL; END $$;
DO $$ BEGIN ALTER TABLE "complaints" ADD CONSTRAINT "complaints_room_id_fkey" FOREIGN KEY ("room_id") REFERENCES "rooms"("id") ON DELETE SET NULL ON UPDATE CASCADE; EXCEPTION WHEN duplicate_object THEN NULL; END $$;
DO $$ BEGIN ALTER TABLE "complaints" ADD CONSTRAINT "complaints_assigned_to_fkey" FOREIGN KEY ("assigned_to") REFERENCES "users"("id") ON DELETE SET NULL ON UPDATE CASCADE; EXCEPTION WHEN duplicate_object THEN NULL; END $$;
DO $$ BEGIN ALTER TABLE "complaints" ADD CONSTRAINT "complaints_resolved_by_fkey" FOREIGN KEY ("resolved_by") REFERENCES "users"("id") ON DELETE SET NULL ON UPDATE CASCADE; EXCEPTION WHEN duplicate_object THEN NULL; END $$;

DO $$ BEGIN ALTER TABLE "complaint_attachments" ADD CONSTRAINT "complaint_attachments_complaint_id_fkey" FOREIGN KEY ("complaint_id") REFERENCES "complaints"("id") ON DELETE CASCADE ON UPDATE CASCADE; EXCEPTION WHEN duplicate_object THEN NULL; END $$;
DO $$ BEGIN ALTER TABLE "complaint_comments" ADD CONSTRAINT "complaint_comments_complaint_id_fkey" FOREIGN KEY ("complaint_id") REFERENCES "complaints"("id") ON DELETE CASCADE ON UPDATE CASCADE; EXCEPTION WHEN duplicate_object THEN NULL; END $$;
DO $$ BEGIN ALTER TABLE "complaint_comments" ADD CONSTRAINT "complaint_comments_user_id_fkey" FOREIGN KEY ("user_id") REFERENCES "users"("id") ON DELETE RESTRICT ON UPDATE CASCADE; EXCEPTION WHEN duplicate_object THEN NULL; END $$;
DO $$ BEGIN ALTER TABLE "complaint_status_history" ADD CONSTRAINT "complaint_status_history_complaint_id_fkey" FOREIGN KEY ("complaint_id") REFERENCES "complaints"("id") ON DELETE CASCADE ON UPDATE CASCADE; EXCEPTION WHEN duplicate_object THEN NULL; END $$;
DO $$ BEGIN ALTER TABLE "complaint_status_history" ADD CONSTRAINT "complaint_status_history_changed_by_fkey" FOREIGN KEY ("changed_by") REFERENCES "users"("id") ON DELETE RESTRICT ON UPDATE CASCADE; EXCEPTION WHEN duplicate_object THEN NULL; END $$;
DO $$ BEGIN ALTER TABLE "complaint_upvotes" ADD CONSTRAINT "complaint_upvotes_complaint_id_fkey" FOREIGN KEY ("complaint_id") REFERENCES "complaints"("id") ON DELETE CASCADE ON UPDATE CASCADE; EXCEPTION WHEN duplicate_object THEN NULL; END $$;
DO $$ BEGIN ALTER TABLE "complaint_upvotes" ADD CONSTRAINT "complaint_upvotes_user_id_fkey" FOREIGN KEY ("user_id") REFERENCES "users"("id") ON DELETE RESTRICT ON UPDATE CASCADE; EXCEPTION WHEN duplicate_object THEN NULL; END $$;

DO $$ BEGIN ALTER TABLE "mess_menus" ADD CONSTRAINT "mess_menus_block_id_fkey" FOREIGN KEY ("block_id") REFERENCES "blocks"("id") ON DELETE RESTRICT ON UPDATE CASCADE; EXCEPTION WHEN duplicate_object THEN NULL; END $$;
DO $$ BEGIN ALTER TABLE "mess_menus" ADD CONSTRAINT "mess_menus_created_by_fkey" FOREIGN KEY ("created_by") REFERENCES "users"("id") ON DELETE RESTRICT ON UPDATE CASCADE; EXCEPTION WHEN duplicate_object THEN NULL; END $$;
DO $$ BEGIN ALTER TABLE "mess_ratings" ADD CONSTRAINT "mess_ratings_menu_id_fkey" FOREIGN KEY ("menu_id") REFERENCES "mess_menus"("id") ON DELETE CASCADE ON UPDATE CASCADE; EXCEPTION WHEN duplicate_object THEN NULL; END $$;
DO $$ BEGIN ALTER TABLE "mess_ratings" ADD CONSTRAINT "mess_ratings_student_id_fkey" FOREIGN KEY ("student_id") REFERENCES "users"("id") ON DELETE RESTRICT ON UPDATE CASCADE; EXCEPTION WHEN duplicate_object THEN NULL; END $$;

DO $$ BEGIN ALTER TABLE "refresh_tokens" ADD CONSTRAINT "refresh_tokens_user_id_fkey" FOREIGN KEY ("user_id") REFERENCES "users"("id") ON DELETE CASCADE ON UPDATE CASCADE; EXCEPTION WHEN duplicate_object THEN NULL; END $$;
DO $$ BEGIN ALTER TABLE "notifications" ADD CONSTRAINT "notifications_user_id_fkey" FOREIGN KEY ("user_id") REFERENCES "users"("id") ON DELETE CASCADE ON UPDATE CASCADE; EXCEPTION WHEN duplicate_object THEN NULL; END $$;
DO $$ BEGIN ALTER TABLE "audit_logs" ADD CONSTRAINT "audit_logs_user_id_fkey" FOREIGN KEY ("user_id") REFERENCES "users"("id") ON DELETE SET NULL ON UPDATE CASCADE; EXCEPTION WHEN duplicate_object THEN NULL; END $$;

-- ─── 5. Automatic updated_at Trigger ────────────────────────

CREATE OR REPLACE FUNCTION "public"."set_updated_at"()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    NEW."updated_at" = CURRENT_TIMESTAMP;
    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS "trg_users_updated_at" ON "users";
CREATE TRIGGER "trg_users_updated_at" BEFORE UPDATE ON "users" FOR EACH ROW EXECUTE FUNCTION "public"."set_updated_at"();

DROP TRIGGER IF EXISTS "trg_hostels_updated_at" ON "hostels";
CREATE TRIGGER "trg_hostels_updated_at" BEFORE UPDATE ON "hostels" FOR EACH ROW EXECUTE FUNCTION "public"."set_updated_at"();

DROP TRIGGER IF EXISTS "trg_blocks_updated_at" ON "blocks";
CREATE TRIGGER "trg_blocks_updated_at" BEFORE UPDATE ON "blocks" FOR EACH ROW EXECUTE FUNCTION "public"."set_updated_at"();

DROP TRIGGER IF EXISTS "trg_complaints_updated_at" ON "complaints";
CREATE TRIGGER "trg_complaints_updated_at" BEFORE UPDATE ON "complaints" FOR EACH ROW EXECUTE FUNCTION "public"."set_updated_at"();

DROP TRIGGER IF EXISTS "trg_mess_menus_updated_at" ON "mess_menus";
CREATE TRIGGER "trg_mess_menus_updated_at" BEFORE UPDATE ON "mess_menus" FOR EACH ROW EXECUTE FUNCTION "public"."set_updated_at"();
