-- ============================================================
-- HostelCare: Least-privilege DB roles
-- Executed automatically by docker-entrypoint on first run
-- ============================================================

-- 1. Create the app role (SELECT, INSERT, UPDATE, DELETE only)
DO $$
BEGIN
  IF NOT EXISTS (SELECT FROM pg_catalog.pg_roles WHERE rolname = 'hostelcare_app') THEN
    CREATE ROLE hostelcare_app WITH LOGIN PASSWORD 'hostelcare_pass';
  END IF;
END
$$;

-- 2. Grant connect
GRANT CONNECT ON DATABASE hostelcare TO hostelcare_app;

-- 3. Default privileges so future tables/sequences created by
--    postgres (migration user) are accessible to the app role
ALTER DEFAULT PRIVILEGES IN SCHEMA public
  GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO hostelcare_app;

ALTER DEFAULT PRIVILEGES IN SCHEMA public
  GRANT USAGE, SELECT ON SEQUENCES TO hostelcare_app;

-- 4. Grant schema usage
GRANT USAGE ON SCHEMA public TO hostelcare_app;

-- 5. The app user must NEVER have DDL (CREATE, DROP, ALTER, TRUNCATE)
--    Migrations run under the default postgres superuser via DATABASE_MIGRATION_URL
