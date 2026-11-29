-- ============================================================
-- HostelCare — Supabase Storage Bucket & Row Level Security
-- Run 2nd in Supabase Dashboard -> SQL Editor -> New query
-- ============================================================

-- 1. Create private bucket for complaint photo attachments (2 MB max, JPEG/PNG only)
INSERT INTO "storage"."buckets" ("id", "name", "public", "file_size_limit", "allowed_mime_types")
VALUES (
    'hostelcare-uploads',
    'hostelcare-uploads',
    false,
    2097152,
    ARRAY['image/jpeg', 'image/png']::text[]
)
ON CONFLICT ("id") DO UPDATE
SET
    "public" = EXCLUDED."public",
    "file_size_limit" = EXCLUDED."file_size_limit",
    "allowed_mime_types" = EXCLUDED."allowed_mime_types";

-- 2. Enable Row Level Security (RLS) on every public table
--    Because no permissive anon/authenticated policies are granted below,
--    direct PostgREST calls using the public ANON_KEY are denied by default,
--    while the HostelCare Express + Prisma backend connects as postgres / service_role
--    and continues enforcing RBAC, Anti-IDOR, rate limiting, and signed upload URLs.

ALTER TABLE "public"."users" ENABLE ROW LEVEL SECURITY;
ALTER TABLE "public"."hostels" ENABLE ROW LEVEL SECURITY;
ALTER TABLE "public"."blocks" ENABLE ROW LEVEL SECURITY;
ALTER TABLE "public"."rooms" ENABLE ROW LEVEL SECURITY;
ALTER TABLE "public"."user_room_allocations" ENABLE ROW LEVEL SECURITY;
ALTER TABLE "public"."complaints" ENABLE ROW LEVEL SECURITY;
ALTER TABLE "public"."complaint_attachments" ENABLE ROW LEVEL SECURITY;
ALTER TABLE "public"."complaint_comments" ENABLE ROW LEVEL SECURITY;
ALTER TABLE "public"."complaint_status_history" ENABLE ROW LEVEL SECURITY;
ALTER TABLE "public"."complaint_upvotes" ENABLE ROW LEVEL SECURITY;
ALTER TABLE "public"."mess_menus" ENABLE ROW LEVEL SECURITY;
ALTER TABLE "public"."mess_ratings" ENABLE ROW LEVEL SECURITY;
ALTER TABLE "public"."refresh_tokens" ENABLE ROW LEVEL SECURITY;
ALTER TABLE "public"."otp_records" ENABLE ROW LEVEL SECURITY;
ALTER TABLE "public"."notifications" ENABLE ROW LEVEL SECURITY;
ALTER TABLE "public"."audit_logs" ENABLE ROW LEVEL SECURITY;
ALTER TABLE "public"."rate_limit_violations" ENABLE ROW LEVEL SECURITY;

-- 3. Restrict direct anonymous/authenticated execution on trigger helper if needed
REVOKE ALL ON SCHEMA "public" FROM "anon";
GRANT USAGE ON SCHEMA "public" TO "postgres", "service_role";
