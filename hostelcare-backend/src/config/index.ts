import dotenv from 'dotenv';
import { z } from 'zod';

dotenv.config();

const isPostgresUrl = (value: string): boolean =>
  value.startsWith('postgresql://') || value.startsWith('postgres://');

const isRedisUrl = (value: string): boolean =>
  value === '' || value.startsWith('redis://') || value.startsWith('rediss://');

const isOptionalHttpUrl = (value: string): boolean => {
  if (value === '') return true;
  try {
    const parsedUrl = new URL(value);
    return parsedUrl.protocol === 'https:' || parsedUrl.protocol === 'http:';
  } catch {
    return false;
  }
};

// ── Zod schema that validates every required env var at startup ──

const envSchema = z.object({
  // Server
  NODE_ENV: z.enum(['development', 'production', 'test']).default('development'),
  PORT: z.coerce.number().int().positive().default(3000),
  API_VERSION: z.string().default('v1'),

  // Database (Supabase transaction pooler or standard PostgreSQL)
  DATABASE_URL: z
    .string()
    .refine(isPostgresUrl, 'DATABASE_URL must start with postgresql:// or postgres://'),
  DIRECT_URL: z
    .string()
    .optional()
    .default('')
    .refine(
      (v) => v === '' || isPostgresUrl(v),
      'DIRECT_URL must start with postgresql:// or postgres://',
    ),

  // Supabase API & Storage
  SUPABASE_URL: z
    .string()
    .optional()
    .default('')
    .refine(isOptionalHttpUrl, 'SUPABASE_URL must be a valid http/https URL'),
  SUPABASE_ANON_KEY: z.string().optional().default(''),
  SUPABASE_SERVICE_ROLE_KEY: z.string().optional().default(''),
  SUPABASE_STORAGE_BUCKET: z.string().optional().default(''),

  // Redis (optional — in-memory fallback is active when blank)
  REDIS_URL: z
    .string()
    .optional()
    .default('')
    .refine(isRedisUrl, 'REDIS_URL must start with redis:// or rediss://'),

  // JWT
  JWT_ACCESS_SECRET: z.string().min(32, 'JWT_ACCESS_SECRET must be >= 32 characters'),
  JWT_REFRESH_SECRET: z.string().min(32, 'JWT_REFRESH_SECRET must be >= 32 characters'),
  JWT_ACCESS_EXPIRY: z.string().default('15m'),
  JWT_REFRESH_EXPIRY: z.string().default('7d'),

  // OTP / Email
  OTP_EXPIRY_MINUTES: z.coerce.number().int().positive().default(5),
  SMTP_HOST: z.string().optional().default('smtp.gmail.com'),
  SMTP_PORT: z.coerce.number().int().positive().default(587),
  SMTP_USER: z.string().optional().default(''),
  SMTP_PASS: z.string().optional().default(''),

  // Storage (supports 'auto', 'supabase', or 'local')
  STORAGE_PROVIDER: z.enum(['auto', 'supabase', 'local']).default('auto'),
  STORAGE_BUCKET: z.string().optional().default('hostelcare-uploads'),
  STORAGE_REGION: z.string().optional().default('ap-south-1'),
  AWS_ACCESS_KEY_ID: z.string().optional().default(''),
  AWS_SECRET_ACCESS_KEY: z.string().optional().default(''),

  // Firebase
  FIREBASE_SERVICE_ACCOUNT_PATH: z.string().default('./keys/firebase-sa.json'),

  // Security
  CORS_ORIGIN: z.string().min(1).default('http://localhost:3000'),
  BCRYPT_ROUNDS: z.coerce.number().int().min(10).max(15).default(12),
  RATE_LIMIT_WINDOW_MS: z.coerce.number().int().positive().default(900_000),
  RATE_LIMIT_MAX: z.coerce.number().int().positive().default(100),

  // College
  ALLOWED_EMAIL_DOMAIN: z.string().min(1).default('college.edu'),
});

// ── Parse and fail fast ──

const parsed = envSchema.safeParse(process.env);

if (!parsed.success) {
  const formatted = parsed.error.issues
    .map((issue) => `  x ${issue.path.join('.')}: ${issue.message}`)
    .join('\n');

  // eslint-disable-next-line no-console
  console.error(`\nEnvironment validation failed:\n${formatted}\n`);
  // eslint-disable-next-line no-console
  console.error('Copy .env.example -> .env and fill in all values.\n');
  process.exit(1);
}

// Ensure Prisma schema's DIRECT_URL resolves even when only DATABASE_URL is configured
const resolvedDirectUrl = parsed.data.DIRECT_URL || parsed.data.DATABASE_URL;
if (!process.env.DIRECT_URL) {
  process.env.DIRECT_URL = resolvedDirectUrl;
}

export const env = Object.freeze({
  ...parsed.data,
  DIRECT_URL: resolvedDirectUrl,
});

export type Env = typeof env;
