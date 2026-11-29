# HostelCare Backend API

> **HostelCare** is an enterprise-grade, security-hardened backend service for college hostel room maintenance and mess food quality complaint tracking.

Built with **Node.js, Express, TypeScript, PostgreSQL (Prisma ORM), and Redis**.

---

## 1. System Architecture

```
[ Android App / Web Client ]
              │  (HTTPS / TLS 1.3 + Request-ID Correlation)
              ▼
    [ Reverse Proxy / Nginx ]
              │
              ▼
    [ Express.js REST API (v1) ]
    ├── Security Middlewares (Helmet, Strict CORS, HPP, Body Limit 100kb)
    ├── Request ID & Winston Logger (Credential & PII Redaction)
    ├── Rate Limiters (Redis Sliding Window, Slow-down, IP Temp-Ban)
    ├── Authentication Guard (JWT 15m + Redis Token Blacklist)
    ├── Authorization Middleware (RBAC + Block Scope Ownership Guard)
    └── Centralized Error Handler (Zero Stack Trace Leakage)
              │
    ┌─────────┴─────────┐
    ▼                   ▼
[ PostgreSQL 16 ]   [ Redis 7 ]
- Parameterized     - Token Blacklist
- Least-Privilege   - Sliding Rate Limits
- UUID Primary Keys - Lockout Cache
- Status Histories  - In-memory Fallback
- Audit Logs
```

---

## 2. Mandatory Security Implementations

| Security Domain | Defense Mechanism | Implementation Details |
| :--- | :--- | :--- |
| **SQL Injection** | Zero Raw SQL / Parameterized Only | All database interactions strictly execute via Prisma ORM parameterized queries. Application runs under least-privilege DB role (`hostelcare_app`) with zero DDL/DROP rights. |
| **Authentication** | Multi-Factor & Rotation | College domain email validation (`@college.edu`), 6-digit numeric OTP, bcrypt password hashing (12 rounds), 15-min JWT access token, 7-day rotating refresh tokens in DB with reuse detection, and Redis token blacklist on logout. |
| **Account Lockout** | Anti-Brute-Force | Automatically locks user accounts for 30 minutes after 5 consecutive failed login attempts. |
| **Authorization** | Strict RBAC & Anti-IDOR | Middleware verifies user role (`STUDENT`, `WARDEN`, `MESS_MANAGER`, `STAFF`, `ADMIN`). Block-scope guards ensure wardens cannot view other hostel blocks, and students can only access their own room issues. |
| **Privacy & Anonymity** | PII Masking & Audit Trail | Mess food complaints support anonymous submission. The student's identity is masked to `"Anonymous Student"` for Wardens, Mess Managers, and Staff. Only Admins can reveal identity via audited endpoint `GET /admin/complaints/:id/reveal-identity`. |
| **File Uploads** | Binary Inspection & Signed URLs | Strict MIME whitelist (`image/jpeg`, `image/png`), 2MB limit, binary magic-byte inspection (`FF D8 FF`, `89 50 4E`), polyglot script/executable payload scanning, randomized UUID filenames outside web root, and HMAC-SHA256 signed URLs (15-min expiry). |
| **Rate Limiting** | Multi-Tier Redis Limiter | Global: 100 req / 15m per IP; Login/OTP: 5 attempts / 15m; Complaint: 10 / day per student; Upload: 5 / hour per user. Exceeding 20 violations triggers an automatic 1-hour IP ban with `Retry-After: 3600`. |
| **Security Headers** | Transport & Injection Defense | Helmet configured with HSTS (1 year, preload), CSP, nosniff, strict referrer policy, strict CORS origin check, HPP parameter pollution sanitizer, and 100kb body limit. |
| **Auditing & Tracing** | Immutable Audit Logs | Permanent audit logs for all logins, status changes, assignments, escalations, deanonymizations, and admin actions. `X-Request-Id` UUID attached to all requests for distributed tracing. |

---

## 3. Role-Based Access Control (RBAC)

* **`STUDENT`**:
  * Create, view, and track own room complaints (auto-routed to block warden via active room allocation).
  * Rate daily mess meals (1–5 stars + optional review).
  * Submit food complaints with optional anonymity.
  * Upvote mess complaints from students in the same hostel block.
  * Reopen resolved complaints within 7 days (max 1 reopen).
* **`WARDEN`**:
  * Scope-restricted strictly to their assigned hostel block.
  * Update room & mess complaint statuses (`OPEN` → `ASSIGNED` → `IN_PROGRESS` → `RESOLVED` → `CLOSED`).
  * Assign tickets to maintenance staff members.
  * Post public and internal work notes.
* **`MESS_MANAGER`**:
  * Manage daily meal menus for their hostel block (`BREAKFAST`, `LUNCH`, `SNACKS`, `DINNER`).
  * View meal ratings and aggregate statistics.
  * Resolve food quality, hygiene, and service complaints.
* **`STAFF`**:
  * View and resolve maintenance tickets assigned specifically to them.
* **`ADMIN`**:
  * Unrestricted college-wide view and management.
  * System-wide analytics (categories, avg turnaround, SLA breaches, mess trends).
  * Hostel, block, room, and student allocation management (including bulk CSV import).
  * Trace anonymous complaints (audit logged).
  * User management and account deactivation.

---

## 4. Multi-Tier SLA Escalation Engine

SLA resolution windows by priority:
* **`CRITICAL`**: 12 hours
* **`HIGH`**: 24 hours
* **`MEDIUM`**: 72 hours
* **`LOW`**: 120 hours (5 days)

**Escalation Tiers:**
1. **Tier 1 (50% Warning):** If an unresolved complaint in `OPEN` status reaches 50% of its SLA threshold, an alert notification is sent to the Block Warden.
2. **Tier 2 (100% Breach Escalation):** If a complaint exceeds 100% of its SLA without resolution, the background scheduler automatically transitions the complaint to `ESCALATED`, sets `escalatedAt`, writes status history and audit log entries, and dispatches high-priority push & in-app notifications to College Administration, Block Warden, and Student.

---

## 5. API Endpoints Overview

Interactive Swagger UI documentation is available at **`/docs`** or **`/api/v1/docs`**. Raw OpenAPI 3.0 specification is available at **`/docs/openapi.json`**.

### Authentication (`/api/v1/auth`)
* `POST /register`: Register student account with college email domain
* `POST /verify-otp`: Verify 6-digit OTP and activate account
* `POST /resend-otp`: Resend OTP
* `POST /login`: Authenticate user (rate limited, 5-failure lockout)
* `POST /refresh`: Rotate refresh token and issue fresh access JWT
* `POST /logout`: Logout user and blacklist JWT in Redis
* `POST /forgot-password`: Request password reset OTP
* `POST /reset-password`: Reset password with verified OTP

### Complaints (`/api/v1/complaints`)
* `POST /`: Create room issue complaint (auto-routed to warden via allocation)
* `GET /`: List complaints (paginated, role-scoped)
* `GET /:id`: Complaint detail (ownership & Anti-IDOR verified)
* `PATCH /:id/status`: Update status (state machine validated)
* `POST /:id/reopen`: Reopen resolved complaint within 7 days
* `POST /:id/comments`: Add comment (students cannot view internal notes)
* `GET /:id/comments`: List comments
* `POST /:id/attachments`: Upload up to 3 attachments (magic-byte validated)
* `GET /:id/attachments`: List attachments with fresh signed URLs

### Mess & Food Module (`/api/v1/mess`)
* `GET /menu`: Get daily mess menu
* `POST /menu`: Create daily menu (Mess Manager / Admin)
* `PUT /menu/:id`: Update menu entry
* `DELETE /menu/:id`: Delete menu entry
* `POST /menu/:id/rate`: Rate meal (1–5 stars)
* `GET /menu/:id/ratings`: Aggregated meal ratings
* `POST /complaints`: Create mess complaint (optional anonymity)
* `POST /complaints/:id/upvote`: Upvote a mess complaint
* `DELETE /complaints/:id/upvote`: Remove upvote

### Secure Uploads (`/api/v1/uploads`)
* `GET /file`: Download file via HMAC-SHA256 signed URL (`?key=...&expires=...&signature=...`)

### Notifications (`/api/v1/notifications`)
* `GET /`: List user notifications (paginated, unread filter)
* `GET /unread-count`: Badge count
* `PATCH /:id/read`: Mark single notification as read
* `PATCH /read-all`: Mark all notifications as read
* `POST /fcm-token`: Register/update mobile FCM device token

### Admin & Analytics (`/api/v1/admin`)
* `GET /analytics/overview`: High-level system overview
* `GET /analytics/categories`: Breakdown & avg turnaround by category
* `GET /analytics/sla-breaches`: SLA breach statistics & priority breakdown
* `GET /analytics/mess-trends`: Mess rating trends per hostel
* `POST /escalations/trigger`: Manually trigger SLA escalation evaluation
* `GET /escalations`: List all escalated complaints
* `GET /complaints/:id/reveal-identity`: Trace anonymous complainant (audit logged)
* `GET /audit-logs`: Filterable audit log trail
* `GET /users`: List users with role filtering
* `PATCH /users/:id/status`: Toggle user active status

---

## 6. Getting Started

### Prerequisites
* Node.js >= 18.0.0
* Docker & Docker Compose (or local PostgreSQL 16 + Redis 7)

### Local Development Setup

1. **Clone and install dependencies:**
   ```bash
   cd hostelcare-backend
   npm install
   ```

2. **Configure environment:**
   ```bash
   cp .env.example .env
   # Edit .env with your local credentials
   ```

3. **Run database migrations and seed:**
   ```bash
   npm run db:migrate
   npm run db:seed
   ```

4. **Start the development server:**
   ```bash
   npm run dev
   ```

5. **Run test suite:**
   ```bash
   npm test
   ```

---

## 7. Docker Deployment

Launch PostgreSQL, Redis, and the HostelCare REST API using Docker Compose:

```bash
# Build and start all services in the background
docker compose up -d --build

# View container logs
docker compose logs -f api

# Stop all services
docker compose down
```

The API will be available at `http://localhost:3000`.
Health check endpoints:
* Liveness: `http://localhost:3000/api/v1/health`
* Readiness: `http://localhost:3000/api/v1/health/ready`
* Swagger UI Docs: `http://localhost:3000/docs`

---

## 8. Supabase Setup Guide (Database + Storage + API Keys)

Run all backend features directly against **Supabase** (`supabase.com`) without changing any Android client features:

### Step 1: Run the SQL Scripts in Supabase SQL Editor
Open your Supabase Dashboard → **SQL Editor → New query**, and execute these files in order:
1. [`supabase/01_schema.sql`](supabase/01_schema.sql) — Creates all 7 enums, 17 tables, indexes, foreign keys, CHECK constraints, and `updated_at` triggers.
2. [`supabase/02_storage_and_rls.sql`](supabase/02_storage_and_rls.sql) — Creates the private `hostelcare-uploads` Storage bucket (2 MB max, JPEG/PNG) and enables Row Level Security (RLS) on all public tables to block direct `anon` PostgREST access.
3. [`supabase/03_seed.sql`](supabase/03_seed.sql) — *(Optional)* Inserts sample Admin, Wardens, Mess Manager, Staff, Hostel/Blocks/Rooms, 10 Students, and today's mess menus (password `HostelCare@123`).

### Step 2: Add Your Supabase Keys & Connection Strings to `.env`
Copy `.env.example` → `.env` and fill in values from **Supabase Dashboard → Connect** & **Project Settings → API**:
* `DATABASE_URL`: Transaction Pooler URI (`port 6543`, `?pgbouncer=true&sslmode=require`)
* `DIRECT_URL`: Direct / Session URI (`port 5432`, `?sslmode=require`)
* `SUPABASE_URL`: Project URL (`https://<project-ref>.supabase.co`)
* `SUPABASE_ANON_KEY`: Project `anon` public key
* `SUPABASE_SERVICE_ROLE_KEY`: Project `service_role` secret key (backend only, never commit or put in the Android APK)
* `SUPABASE_STORAGE_BUCKET`: `hostelcare-uploads`
* `REDIS_URL`: Leave blank for standalone in-memory rate limiting & JWT blacklist, or paste an external `rediss://` URL.

### Step 3: Generate Prisma Client & Start API
```bash
cd hostelcare-backend
npm install
npx prisma generate
npm run dev
```

---

## 9. Automatic Startup (Zero Manual Terminal Needed)

### A. Automatic Windows Background Service (Local PC)
Run once to register the Windows `AtLogOn` task (`HostelCareBackend`) and launch `dist/server.js` silently in the background on port `3000`:
```powershell
cd hostelcare-backend
npm.cmd run build
npm.cmd run service:install
```
Useful management commands:
* `npm.cmd run service:status` — Check `/api/v1/health/ready`
* `npm.cmd run service:start` / `npm.cmd run service:stop` — Start or stop background server
* `npm.cmd run service:uninstall` — Remove Windows logon auto-start

Additionally, `hostelcare-android` automatically checks port `3000` before `assembleDebug` / `installDebug` on Windows and starts the background service if it isn't running.

### B. 24/7 Cloud Hosting (Render / Railway — Works Without Your PC)
Deploy the API online so physical Android devices work from anywhere:
1. Push this repo to GitHub (never commit `.env`).
2. **Render:** Open `dashboard.render.com` → **New → Blueprint**, select this repo (`render.yaml` at repo root), and enter your Supabase env vars (`DATABASE_URL`, `DIRECT_URL`, `SUPABASE_URL`, `SUPABASE_ANON_KEY`, `SUPABASE_SERVICE_ROLE_KEY`).
3. **Railway:** Create a service from `hostelcare-backend` (`railway.json` + `Dockerfile`) and add the same env vars.
4. Rebuild Android pointing to your deployed HTTPS URL:
   ```powershell
   cd hostelcare-android
   .\gradlew.bat installDebug -PDEBUG_BASE_URL="https://hostelcare-api.onrender.com/api/v1/"
   ```
   For production release APK/AAB, pass `-PRELEASE_BASE_URL`, `-PPINNED_HOST`, `-PCERT_PIN_PRIMARY`, and `-PCERT_PIN_BACKUP` per the Android README.
