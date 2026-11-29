import crypto from 'crypto';
import bcrypt from 'bcryptjs';

/**
 * Generate a cryptographically secure 6-digit numeric OTP.
 */
export function generateOtp(): string {
  return crypto.randomInt(100000, 999999).toString();
}

/**
 * Hash the OTP before storing in the database.
 */
export async function hashOtp(otp: string): Promise<string> {
  return bcrypt.hash(otp, 8); // 8 rounds is fast yet secure for short-lived 5-min OTP
}

/**
 * Verify plain text OTP against the stored hash.
 */
export async function verifyOtp(plainOtp: string, hash: string): Promise<boolean> {
  return bcrypt.compare(plainOtp, hash);
}
