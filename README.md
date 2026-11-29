# HostelCare — Full-Stack Campus Hostel & Mess Management

[![Deploy to Render](https://render.com/images/deploy-to-render-button.svg)](https://render.com/deploy?repo=https://github.com/DeekshithM-2005/hostel-server)

Monorepo containing:
- **`hostelcare-backend/`** — Security-hardened Node.js + Express + Prisma + PostgreSQL + Supabase Storage REST API
- **`hostelcare-android/`** — Jetpack Compose + Material 3 + Hilt + Room + Retrofit Android App
- **`render.yaml`** & **`hostelcare-backend/railway.json`** — 24/7 Docker cloud deployment configs
- **`.github/workflows/`** — Automated CI tests, Docker image checks, debug APK artifacts, and 10-minute cloud keep-alive

---

## 1-Minute Automatic Cloud Deployment (No Laptop Needed)

1. **Click the Deploy to Render button above** (or open `https://render.com/deploy?repo=https://github.com/DeekshithM-2005/hostel-server`).
2. When Render prompts for the `sync: false` environment variables, paste your **Supabase** values:
   - **`DATABASE_URL`**: Supabase **Transaction pooler** URI (`aws-0-...pooler.supabase.com:6543/postgres?pgbouncer=true&sslmode=require`)
   - **`DIRECT_URL`**: Supabase **Session pooler** URI (`aws-0-...pooler.supabase.com:5432/postgres?sslmode=require`)
   - **`SUPABASE_URL`**, **`SUPABASE_ANON_KEY`**, **`SUPABASE_SERVICE_ROLE_KEY`**
   > **Important:** Use Supabase's **Pooler** hostnames (`*.pooler.supabase.com`) on Render, because `db.<project-ref>.supabase.co` is IPv6-only.
3. Click **Apply** — Render builds `hostelcare-backend/Dockerfile`, launches your API 24/7 at `https://<your-service>.onrender.com`, and auto-redeploys on every push to `main`.
4. **Keep the free tier awake 24/7 (zero sleep):**
   - In GitHub → **Settings → Secrets and variables → Actions → Variables**, add:
     - `BACKEND_HEALTH_URL` = `https://<your-service>.onrender.com/api/v1/health/ready`
     - `API_BASE_URL` = `https://<your-service>.onrender.com/api/v1/`
   - The included [keep-alive workflow](.github/workflows/keep-alive.yml) pings `/api/v1/health/ready` every 10 minutes automatically.
5. **Point Android at your live Cloud URL** (in `hostelcare-android/gradle.properties` or via Gradle flag):
   ```properties
   DEBUG_BASE_URL=https://<your-service>.onrender.com/api/v1/
   ```
   After rebuilding, your Android app works from anywhere even when your laptop is powered off.

---

## Local Development (Automatic Windows Background Service)
For emulator testing on your Windows PC (`http://10.0.2.2:3000/api/v1/`), see:
- [hostelcare-backend/README.md](hostelcare-backend/README.md)
- [hostelcare-android/README.md](hostelcare-android/README.md)
