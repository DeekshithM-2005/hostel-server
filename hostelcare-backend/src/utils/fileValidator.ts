/**
 * Magic bytes validation for uploaded images.
 * Guarantees that files disguised as .jpg/.png (e.g. an .exe renamed to .jpg)
 * are rejected before processing or storage.
 */

export interface MagicByteValidationResult {
  isValid: boolean;
  detectedMime: string | null;
  error?: string;
}

/**
 * Validates buffer headers against known image signatures.
 * Allowed formats:
 * - JPEG/JPG: FF D8 FF
 * - PNG: 89 50 4E 47 0D 0A 1A 0A
 */
export function validateImageMagicBytes(buffer: Buffer): MagicByteValidationResult {
  if (!buffer || buffer.length < 8) {
    return {
      isValid: false,
      detectedMime: null,
      error: 'File is empty or too small to be a valid image',
    };
  }

  // JPEG / JPG check: starts with FF D8 FF
  if (buffer[0] === 0xff && buffer[1] === 0xd8 && buffer[2] === 0xff) {
    return {
      isValid: true,
      detectedMime: 'image/jpeg',
    };
  }

  // PNG check: 89 50 4E 47 0D 0A 1A 0A
  if (
    buffer[0] === 0x89 &&
    buffer[1] === 0x50 &&
    buffer[2] === 0x4e &&
    buffer[3] === 0x47 &&
    buffer[4] === 0x0d &&
    buffer[5] === 0x0a &&
    buffer[6] === 0x1a &&
    buffer[7] === 0x0a
  ) {
    return {
      isValid: true,
      detectedMime: 'image/png',
    };
  }

  return {
    isValid: false,
    detectedMime: null,
    error: 'File signature does not match allowed image formats (JPEG or PNG only)',
  };
}
