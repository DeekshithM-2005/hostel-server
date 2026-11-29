import fs from 'fs';
import path from 'path';
import crypto from 'crypto';
import { v4 as uuidv4 } from 'uuid';
import { env } from '../config';
import {
  downloadFromSupabaseStorage,
  getSupabaseBucketName,
  isSupabaseStorageEnabled,
  uploadToSupabaseStorage,
} from '../config/supabase';
import { UPLOAD, SIGNED_URL } from '../shared/constants';
import { validateImageMagicBytes } from '../utils/fileValidator';
import { BadRequestError, ForbiddenError, NotFoundError } from '../shared/errors';
import { logger } from '../utils/logger';

export interface ProcessedUpload {
  storageKey: string;
  originalName: string;
  mimeType: string;
  sizeBytes: number;
  signedUrl: string;
}

export class UploadService {
  private readonly storageRoot: string;

  constructor() {
    // Local fallback root is strictly outside public web root
    this.storageRoot = path.resolve(process.cwd(), 'storage', 'uploads');
    this.ensureDirectoryExists(this.storageRoot);
  }

  /**
   * Validate, securely rename, and save an uploaded file to Supabase Storage (or local fallback).
   */
  async processAndSaveImage(
    file: Express.Multer.File,
    subfolder = 'complaints',
  ): Promise<ProcessedUpload> {
    // 1. Size check (<= 2MB)
    if (!file || !file.buffer) {
      throw new BadRequestError('No file data provided');
    }

    if (file.size > UPLOAD.MAX_FILE_SIZE) {
      throw new BadRequestError(
        `File '${file.originalname}' exceeds the maximum allowed size of 2MB`,
      );
    }

    // 2. MIME type whitelist check
    if (!UPLOAD.ALLOWED_MIME_TYPES.includes(file.mimetype)) {
      throw new BadRequestError(
        `File type '${file.mimetype}' is not permitted. Only JPEG and PNG are allowed.`,
      );
    }

    // 3. Binary Magic Bytes Inspection
    const magicResult = validateImageMagicBytes(file.buffer);
    if (!magicResult.isValid || !magicResult.detectedMime) {
      throw new BadRequestError(
        `File validation failed: ${magicResult.error || 'Invalid file binary signature'}`,
      );
    }

    // 4. Polyglot / Executable Payload Inspection
    this.scanForMaliciousSignatures(file.buffer);

    // 5. Random name generation (UUIDv4 + sanitized extension)
    const ext = magicResult.detectedMime === 'image/jpeg' ? '.jpg' : '.png';
    const safeFilename = `${uuidv4()}${ext}`;
    const storageKey = path.posix.join(subfolder, safeFilename);

    // 6. Persist to Supabase Storage when configured, else local disk outside web root
    const useSupabase = isSupabaseStorageEnabled();
    if (useSupabase) {
      await uploadToSupabaseStorage(storageKey, file.buffer, magicResult.detectedMime);
    } else {
      const targetDir = path.resolve(this.storageRoot, subfolder);
      this.ensureDirectoryExists(targetDir);

      const absoluteFilePath = path.resolve(this.storageRoot, storageKey);
      if (!absoluteFilePath.startsWith(this.storageRoot)) {
        throw new ForbiddenError('Path traversal attempt detected');
      }

      await fs.promises.writeFile(absoluteFilePath, file.buffer);
    }

    // 7. Generate HMAC-signed backend URL (keeps storage private across local & Supabase)
    const signedUrl = this.generateSignedUrl(storageKey);

    logger.info(
      {
        storageBackend: useSupabase ? `supabase:${getSupabaseBucketName()}` : 'local',
        storageKey,
        originalName: file.originalname,
        sizeBytes: file.size,
        mimeType: magicResult.detectedMime,
      },
      'File securely stored and signed URL generated',
    );

    return {
      storageKey,
      originalName: path.basename(file.originalname).slice(0, 255),
      mimeType: magicResult.detectedMime,
      sizeBytes: file.size,
      signedUrl,
    };
  }

  /**
   * Generate an HMAC-SHA256 signed URL valid for 15 minutes.
   */
  generateSignedUrl(
    storageKey: string,
    expiresInSeconds: number = SIGNED_URL.EXPIRY_SECONDS,
  ): string {
    const expires = Math.floor(Date.now() / 1000) + expiresInSeconds;
    const dataToSign = `${storageKey}:${expires}`;
    const signature = crypto
      .createHmac('sha256', env.JWT_ACCESS_SECRET)
      .update(dataToSign)
      .digest('hex');

    const apiBase = `/api/${env.API_VERSION}`;
    return `${apiBase}/uploads/file?key=${encodeURIComponent(storageKey)}&expires=${expires}&signature=${signature}`;
  }

  /**
   * Shared verification for signed URL query parameters and path-traversal safety.
   */
  private verifySignedUrlParameters(
    storageKey: string,
    expiresStr: string,
    signature: string,
  ): { normalizedKey: string; absolutePath: string; mimeType: string } {
    if (!storageKey || !expiresStr || !signature) {
      throw new BadRequestError('Missing required signed URL parameters');
    }

    const expires = parseInt(expiresStr, 10);
    if (isNaN(expires)) {
      throw new BadRequestError('Invalid expiration timestamp');
    }

    const now = Math.floor(Date.now() / 1000);
    if (now > expires) {
      throw new ForbiddenError('Signed URL has expired. Please request a fresh URL.');
    }

    const expectedData = `${storageKey}:${expires}`;
    const expectedSignature = crypto
      .createHmac('sha256', env.JWT_ACCESS_SECRET)
      .update(expectedData)
      .digest('hex');

    const sigBuffer = Buffer.from(signature, 'hex');
    const expectedSigBuffer = Buffer.from(expectedSignature, 'hex');

    if (
      sigBuffer.length !== expectedSigBuffer.length ||
      !crypto.timingSafeEqual(sigBuffer, expectedSigBuffer)
    ) {
      throw new ForbiddenError('Invalid signed URL signature');
    }

    // Path traversal defense across both local and Supabase Storage keys
    if (storageKey.includes('\0') || storageKey.startsWith('/') || storageKey.includes('\\')) {
      throw new ForbiddenError('Path traversal attempt detected');
    }

    const absolutePath = path.resolve(this.storageRoot, storageKey);
    if (!absolutePath.startsWith(this.storageRoot)) {
      throw new ForbiddenError('Path traversal attempt detected');
    }

    const normalizedKey = path.posix.normalize(storageKey);
    if (normalizedKey.startsWith('..')) {
      throw new ForbiddenError('Path traversal attempt detected');
    }

    const ext = path.extname(normalizedKey).toLowerCase();
    const mimeType = ext === '.png' ? 'image/png' : 'image/jpeg';

    return { normalizedKey, absolutePath, mimeType };
  }

  /**
   * Verify signed URL parameters and resolve the safe local file path.
   */
  verifyAndResolveFile(
    storageKey: string,
    expiresStr: string,
    signature: string,
  ): { filePath: string; mimeType: string } {
    const { absolutePath, mimeType } = this.verifySignedUrlParameters(
      storageKey,
      expiresStr,
      signature,
    );

    if (!fs.existsSync(absolutePath)) {
      throw new NotFoundError('Requested file not found on disk');
    }

    return { filePath: absolutePath, mimeType };
  }

  /**
   * Verify signed URL parameters and fetch file either from Supabase Storage or local disk.
   */
  async fetchSignedFile(
    storageKey: string,
    expiresStr: string,
    signature: string,
  ): Promise<{ buffer?: Buffer; filePath?: string; mimeType: string }> {
    const { normalizedKey, absolutePath, mimeType } = this.verifySignedUrlParameters(
      storageKey,
      expiresStr,
      signature,
    );

    if (isSupabaseStorageEnabled()) {
      try {
        const buffer = await downloadFromSupabaseStorage(normalizedKey);
        return { buffer, mimeType };
      } catch (err) {
        // Allow fallback to local disk if file was created locally prior to migration
        if (fs.existsSync(absolutePath)) {
          return { filePath: absolutePath, mimeType };
        }
        throw err;
      }
    }

    if (!fs.existsSync(absolutePath)) {
      throw new NotFoundError('Requested file not found on disk');
    }

    return { filePath: absolutePath, mimeType };
  }

  /**
   * Ensure directory exists, creating recursively if required.
   */
  private ensureDirectoryExists(dirPath: string): void {
    if (!fs.existsSync(dirPath)) {
      fs.mkdirSync(dirPath, { recursive: true });
    }
  }

  /**
   * Scans buffer for embedded PHP, HTML script tags, or Windows PE headers.
   */
  private scanForMaliciousSignatures(buffer: Buffer): void {
    // Check for DOS / PE executable header: MZ (4D 5A)
    if (buffer.length > 2 && buffer[0] === 0x4d && buffer[1] === 0x5a) {
      throw new BadRequestError('Malicious binary executable detected (DOS/PE header)');
    }

    // Check for ELF binary executable header: 7F 45 4C 46
    if (
      buffer.length > 4 &&
      buffer[0] === 0x7f &&
      buffer[1] === 0x45 &&
      buffer[2] === 0x4c &&
      buffer[3] === 0x46
    ) {
      throw new BadRequestError('Malicious binary executable detected (ELF header)');
    }

    // Check for script tags or PHP markers within the first 1024 bytes
    const sample = buffer.subarray(0, Math.min(buffer.length, 1024)).toString('utf-8');
    if (
      /<script[\s>]/i.test(sample) ||
      /<\?php/i.test(sample) ||
      /<%[\s=]/i.test(sample) ||
      /<html[\s>]/i.test(sample)
    ) {
      throw new BadRequestError('Disguised script or executable payload detected in image');
    }
  }
}

export const uploadService = new UploadService();
