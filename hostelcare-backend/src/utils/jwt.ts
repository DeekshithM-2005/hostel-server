import jwt, { JwtPayload, SignOptions } from 'jsonwebtoken';
import { v4 as uuidv4 } from 'uuid';
import { env } from '../config';
import { Role } from '../shared/enums';
import { UnauthorizedError } from '../shared/errors';

export interface TokenUserPayload {
  id: string;
  email: string;
  role: Role;
}

export interface AccessTokenClaims extends JwtPayload {
  sub: string;
  email: string;
  role: Role;
  jti: string;
  type: 'access';
}

export interface RefreshTokenClaims extends JwtPayload {
  sub: string;
  jti: string;
  family: string;
  type: 'refresh';
}

/**
 * Sign a short-lived access JWT (15 minutes).
 */
export function signAccessToken(user: TokenUserPayload): { token: string; jti: string } {
  const jti = uuidv4();
  const payload: Omit<AccessTokenClaims, 'iat' | 'exp'> = {
    sub: user.id,
    email: user.email,
    role: user.role,
    jti,
    type: 'access',
  };

  const options: SignOptions = {
    expiresIn: env.JWT_ACCESS_EXPIRY as unknown as number,
  };

  const token = jwt.sign(payload, env.JWT_ACCESS_SECRET, options);
  return { token, jti };
}

/**
 * Sign a rotating refresh JWT (7 days).
 */
export function signRefreshToken(
  userId: string,
  family: string,
): { token: string; jti: string; expiresAt: Date } {
  const jti = uuidv4();
  const payload: Omit<RefreshTokenClaims, 'iat' | 'exp'> = {
    sub: userId,
    jti,
    family,
    type: 'refresh',
  };

  const options: SignOptions = {
    expiresIn: env.JWT_REFRESH_EXPIRY as unknown as number,
  };

  const token = jwt.sign(payload, env.JWT_REFRESH_SECRET, options);

  // Calculate expiration date (7 days from now)
  const decoded = jwt.decode(token) as JwtPayload;
  const expiresAt = decoded?.exp
    ? new Date(decoded.exp * 1000)
    : new Date(Date.now() + 7 * 86400000);

  return { token, jti, expiresAt };
}

/**
 * Verify access token. Throws UnauthorizedError if invalid or expired.
 */
export function verifyAccessToken(token: string): AccessTokenClaims {
  try {
    const claims = jwt.verify(token, env.JWT_ACCESS_SECRET) as AccessTokenClaims;
    if (claims.type !== 'access') {
      throw new UnauthorizedError('Invalid token type', 'INVALID_TOKEN');
    }
    return claims;
  } catch (err: unknown) {
    if (err instanceof UnauthorizedError) throw err;
    if (err instanceof jwt.TokenExpiredError) {
      throw new UnauthorizedError('Access token expired', 'TOKEN_EXPIRED');
    }
    throw new UnauthorizedError('Invalid access token', 'INVALID_TOKEN');
  }
}

/**
 * Verify refresh token.
 */
export function verifyRefreshToken(token: string): RefreshTokenClaims {
  try {
    const claims = jwt.verify(token, env.JWT_REFRESH_SECRET) as RefreshTokenClaims;
    if (claims.type !== 'refresh') {
      throw new UnauthorizedError('Invalid token type', 'INVALID_TOKEN');
    }
    return claims;
  } catch (err: unknown) {
    if (err instanceof UnauthorizedError) throw err;
    if (err instanceof jwt.TokenExpiredError) {
      throw new UnauthorizedError('Refresh token expired', 'REFRESH_TOKEN_EXPIRED');
    }
    throw new UnauthorizedError('Invalid refresh token', 'INVALID_TOKEN');
  }
}
