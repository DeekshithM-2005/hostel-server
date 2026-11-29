import { createClient, SupabaseClient } from '@supabase/supabase-js';
import { env } from './index';
import { logger } from '../utils/logger';
import { BadRequestError, InternalError, NotFoundError } from '../shared/errors';

const PLACEHOLDER_TOKENS = ['<YOUR_', 'your-project-ref', 'changeme', 'replace-with'];

function isConfiguredValue(value: string | undefined): boolean {
  if (!value) return false;
  const trimmed = value.trim();
  if (!trimmed) return false;
  return !PLACEHOLDER_TOKENS.some((token) => trimmed.toLowerCase().includes(token.toLowerCase()));
}

const hasSupabaseUrl = isConfiguredValue(env.SUPABASE_URL);
const hasServiceKey = isConfiguredValue(env.SUPABASE_SERVICE_ROLE_KEY);
const hasAnonKey = isConfiguredValue(env.SUPABASE_ANON_KEY);

/**
 * Server-side Supabase Admin client (uses Service Role key; never expose to mobile/web clients).
 * Used by backend services for private Storage bucket operations and admin verification.
 */
export const supabaseAdmin: SupabaseClient | null =
  hasSupabaseUrl && hasServiceKey
    ? createClient(env.SUPABASE_URL, env.SUPABASE_SERVICE_ROLE_KEY, {
        auth: {
          autoRefreshToken: false,
          persistSession: false,
        },
      })
    : null;

/**
 * Supabase public/anon client (for optional auth/anon operations).
 */
export const supabasePublic: SupabaseClient | null =
  hasSupabaseUrl && hasAnonKey
    ? createClient(env.SUPABASE_URL, env.SUPABASE_ANON_KEY, {
        auth: {
          autoRefreshToken: false,
          persistSession: false,
        },
      })
    : null;

export function getSupabaseBucketName(): string {
  return env.SUPABASE_STORAGE_BUCKET.trim() || env.STORAGE_BUCKET.trim() || 'hostelcare-uploads';
}

/**
 * Determines whether uploaded complaint attachments are persisted in Supabase Storage
 * instead of local disk. In `test` mode with `STORAGE_PROVIDER=auto`, local disk is used
 * so Jest integration tests stay self-contained without network calls.
 */
export function isSupabaseStorageEnabled(): boolean {
  if (env.STORAGE_PROVIDER === 'local') {
    return false;
  }
  if (env.STORAGE_PROVIDER === 'supabase') {
    return true;
  }
  return env.NODE_ENV !== 'test' && supabaseAdmin !== null;
}

export async function uploadToSupabaseStorage(
  storageKey: string,
  buffer: Buffer,
  mimeType: string,
): Promise<void> {
  if (!supabaseAdmin) {
    throw new InternalError(
      'Supabase Storage is enabled but SUPABASE_URL or SUPABASE_SERVICE_ROLE_KEY is missing',
    );
  }

  const bucket = getSupabaseBucketName();
  const { error } = await supabaseAdmin.storage.from(bucket).upload(storageKey, buffer, {
    contentType: mimeType,
    upsert: false,
  });

  if (error) {
    logger.error({ error, bucket, storageKey }, 'Supabase Storage upload failed');
    throw new BadRequestError(`Failed to upload file to Supabase Storage: ${error.message}`);
  }
}

export async function downloadFromSupabaseStorage(storageKey: string): Promise<Buffer> {
  if (!supabaseAdmin) {
    throw new InternalError(
      'Supabase Storage is enabled but SUPABASE_URL or SUPABASE_SERVICE_ROLE_KEY is missing',
    );
  }

  const bucket = getSupabaseBucketName();
  const { data, error } = await supabaseAdmin.storage.from(bucket).download(storageKey);

  if (error || !data) {
    logger.warn({ error, bucket, storageKey }, 'File download from Supabase Storage failed');
    throw new NotFoundError('Requested file not found in Supabase Storage');
  }

  const arrayBuffer = await data.arrayBuffer();
  return Buffer.from(arrayBuffer);
}

export async function checkSupabaseStorageHealth(): Promise<'ok' | 'disabled' | 'failed'> {
  if (!isSupabaseStorageEnabled()) {
    return 'disabled';
  }
  if (!supabaseAdmin) {
    return 'failed';
  }

  try {
    const bucket = getSupabaseBucketName();
    const { error } = await supabaseAdmin.storage.getBucket(bucket);
    if (error) {
      logger.warn({ error, bucket }, 'Supabase Storage bucket check failed');
      return 'failed';
    }
    return 'ok';
  } catch (err) {
    logger.warn({ err }, 'Supabase Storage health check threw exception');
    return 'failed';
  }
}
