import { Request, Response, NextFunction } from 'express';
import fs from 'fs';
import { uploadService, UploadService } from '../../services/upload.service';

export class UploadsController {
  constructor(private readonly service: UploadService = uploadService) {}

  streamSignedFile = async (req: Request, res: Response, next: NextFunction): Promise<void> => {
    try {
      const key = req.query.key as string;
      const expires = req.query.expires as string;
      const signature = req.query.signature as string;

      const { buffer, filePath, mimeType } = await this.service.fetchSignedFile(
        key,
        expires,
        signature,
      );

      // Security headers for file serving
      res.setHeader('Content-Type', mimeType);
      res.setHeader('X-Content-Type-Options', 'nosniff');
      res.setHeader('Content-Security-Policy', "default-src 'none'");
      res.setHeader('Cache-Control', 'private, max-age=900');
      res.setHeader('Content-Disposition', 'inline');

      if (buffer) {
        res.send(buffer);
        return;
      }

      if (filePath) {
        const stream = fs.createReadStream(filePath);
        stream.on('error', (streamErr) => {
          next(streamErr);
        });
        stream.pipe(res);
      }
    } catch (err) {
      next(err);
    }
  };
}

export const uploadsController = new UploadsController();
