import { env } from '../../src/config';
import {
  checkRedis,
  isRedisConfigured,
  isRedisReady,
  redis,
} from '../../src/config/redis';
import {
  checkSupabaseStorageHealth,
  getSupabaseBucketName,
  isSupabaseStorageEnabled,
  supabaseAdmin,
  supabasePublic,
} from '../../src/config/supabase';
import { blacklistToken, isTokenBlacklisted } from '../../src/middleware/authenticate';

describe('Supabase & Standalone Mode Configuration', () => {
  it('should expose Supabase defaults and directUrl fallback cleanly', () => {
    expect(env.DIRECT_URL).toBe(env.DATABASE_URL);
    expect(getSupabaseBucketName()).toBe('test-bucket');
  });

  it('should fall back cleanly when REDIS_URL is empty without throwing', async () => {
    expect(isRedisConfigured()).toBe(false);
    expect(redis).toBeNull();
    expect(isRedisReady()).toBe(false);
    await expect(checkRedis()).resolves.toBe('disabled');
  });

  it('should support JWT revocation via in-memory blacklist fallback when Redis is absent', async () => {
    const jti = 'test-jti-supabase-standalone';
    await expect(isTokenBlacklisted(jti)).resolves.toBe(false);
    await blacklistToken(jti, 60);
    await expect(isTokenBlacklisted(jti)).resolves.toBe(true);
  });

  it('should fall back to local storage cleanly in test mode or when Supabase keys are unset', async () => {
    expect(supabaseAdmin).toBeNull();
    expect(supabasePublic).toBeNull();
    expect(isSupabaseStorageEnabled()).toBe(false);
    await expect(checkSupabaseStorageHealth()).resolves.toBe('disabled');
  });
});
