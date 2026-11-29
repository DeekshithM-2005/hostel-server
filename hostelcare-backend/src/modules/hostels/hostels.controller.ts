import { Request, Response, NextFunction } from 'express';
import { hostelsService, HostelsService } from './hostels.service';
import { sendCreated, sendSuccess } from '../../shared/response';
import { BadRequestError } from '../../shared/errors';

export class HostelsController {
  constructor(private readonly service: HostelsService = hostelsService) {}

  // ─── Hostels ─────────────────────────────────────────────────

  getAllHostels = async (_req: Request, res: Response, next: NextFunction): Promise<void> => {
    try {
      const hostels = await this.service.getAllHostels();
      sendSuccess(res, { data: hostels });
    } catch (err) {
      next(err);
    }
  };

  getHostelById = async (req: Request, res: Response, next: NextFunction): Promise<void> => {
    try {
      const hostel = await this.service.getHostelById(req.params.id as string);
      sendSuccess(res, { data: hostel });
    } catch (err) {
      next(err);
    }
  };

  createHostel = async (req: Request, res: Response, next: NextFunction): Promise<void> => {
    try {
      const hostel = await this.service.createHostel(req.body, req.user!.id);
      sendCreated(res, { message: 'Hostel created successfully', data: hostel });
    } catch (err) {
      next(err);
    }
  };

  updateHostel = async (req: Request, res: Response, next: NextFunction): Promise<void> => {
    try {
      const hostel = await this.service.updateHostel(
        req.params.id as string,
        req.body,
        req.user!.id,
      );
      sendSuccess(res, { message: 'Hostel updated successfully', data: hostel });
    } catch (err) {
      next(err);
    }
  };

  deleteHostel = async (req: Request, res: Response, next: NextFunction): Promise<void> => {
    try {
      const hostel = await this.service.deleteHostel(req.params.id as string, req.user!.id);
      sendSuccess(res, { message: 'Hostel deactivated successfully', data: hostel });
    } catch (err) {
      next(err);
    }
  };

  // ─── Blocks ──────────────────────────────────────────────────

  getBlocksByHostel = async (req: Request, res: Response, next: NextFunction): Promise<void> => {
    try {
      const blocks = await this.service.getBlocksByHostel(req.params.hostelId as string);
      sendSuccess(res, { data: blocks });
    } catch (err) {
      next(err);
    }
  };

  getBlockById = async (req: Request, res: Response, next: NextFunction): Promise<void> => {
    try {
      const block = await this.service.getBlockById(req.params.id as string);
      sendSuccess(res, { data: block });
    } catch (err) {
      next(err);
    }
  };

  createBlock = async (req: Request, res: Response, next: NextFunction): Promise<void> => {
    try {
      const block = await this.service.createBlock(
        req.params.hostelId as string,
        req.body,
        req.user!.id,
      );
      sendCreated(res, { message: 'Block created successfully', data: block });
    } catch (err) {
      next(err);
    }
  };

  updateBlock = async (req: Request, res: Response, next: NextFunction): Promise<void> => {
    try {
      const block = await this.service.updateBlock(req.params.id as string, req.body, req.user!.id);
      sendSuccess(res, { message: 'Block updated successfully', data: block });
    } catch (err) {
      next(err);
    }
  };

  assignWarden = async (req: Request, res: Response, next: NextFunction): Promise<void> => {
    try {
      const block = await this.service.assignWarden(
        req.params.id as string,
        req.body.wardenId,
        req.user!.id,
      );
      sendSuccess(res, { message: 'Warden assigned to block successfully', data: block });
    } catch (err) {
      next(err);
    }
  };

  assignMessManager = async (req: Request, res: Response, next: NextFunction): Promise<void> => {
    try {
      const block = await this.service.assignMessManager(
        req.params.id as string,
        req.body.messManagerId,
        req.user!.id,
      );
      sendSuccess(res, { message: 'Mess manager assigned to block successfully', data: block });
    } catch (err) {
      next(err);
    }
  };

  deleteBlock = async (req: Request, res: Response, next: NextFunction): Promise<void> => {
    try {
      const block = await this.service.deleteBlock(req.params.id as string, req.user!.id);
      sendSuccess(res, { message: 'Block deactivated successfully', data: block });
    } catch (err) {
      next(err);
    }
  };

  // ─── Rooms ───────────────────────────────────────────────────

  getRoomsByBlock = async (req: Request, res: Response, next: NextFunction): Promise<void> => {
    try {
      const rooms = await this.service.getRoomsByBlock(req.params.blockId as string);
      sendSuccess(res, { data: rooms });
    } catch (err) {
      next(err);
    }
  };

  getRoomById = async (req: Request, res: Response, next: NextFunction): Promise<void> => {
    try {
      const room = await this.service.getRoomById(req.params.id as string);
      sendSuccess(res, { data: room });
    } catch (err) {
      next(err);
    }
  };

  createRoom = async (req: Request, res: Response, next: NextFunction): Promise<void> => {
    try {
      const room = await this.service.createRoom(
        req.params.blockId as string,
        req.body,
        req.user!.id,
      );
      sendCreated(res, { message: 'Room created successfully', data: room });
    } catch (err) {
      next(err);
    }
  };

  updateRoom = async (req: Request, res: Response, next: NextFunction): Promise<void> => {
    try {
      const room = await this.service.updateRoom(req.params.id as string, req.body, req.user!.id);
      sendSuccess(res, { message: 'Room updated successfully', data: room });
    } catch (err) {
      next(err);
    }
  };

  deleteRoom = async (req: Request, res: Response, next: NextFunction): Promise<void> => {
    try {
      const room = await this.service.deleteRoom(req.params.id as string, req.user!.id);
      sendSuccess(res, { message: 'Room deactivated successfully', data: room });
    } catch (err) {
      next(err);
    }
  };

  // ─── Allocations ─────────────────────────────────────────────

  allocateStudent = async (req: Request, res: Response, next: NextFunction): Promise<void> => {
    try {
      const allocation = await this.service.allocateStudent(
        req.body.studentId,
        req.body.roomId,
        req.user!.id,
      );
      sendCreated(res, { message: 'Student successfully allocated to room', data: allocation });
    } catch (err) {
      next(err);
    }
  };

  deallocateStudent = async (req: Request, res: Response, next: NextFunction): Promise<void> => {
    try {
      const result = await this.service.deallocateStudent(req.body.studentId, req.user!.id);
      sendSuccess(res, { message: result.message, data: null });
    } catch (err) {
      next(err);
    }
  };

  // ─── Bulk Import ─────────────────────────────────────────────

  bulkImport = async (req: Request, res: Response, next: NextFunction): Promise<void> => {
    try {
      let csvContent = '';
      if (req.file) {
        csvContent = req.file.buffer.toString('utf-8');
      } else if (req.body?.csvContent) {
        csvContent = req.body.csvContent;
      } else {
        throw new BadRequestError('Either upload a CSV file or provide csvContent in request body');
      }

      const defaultPassword = req.body?.defaultPassword || 'HostelCare@123';
      const result = await this.service.bulkImportStudents(
        csvContent,
        defaultPassword,
        req.user!.id,
      );

      sendSuccess(res, {
        message: `Processed ${result.totalProcessed} records: ${result.successCount} succeeded, ${result.failureCount} failed`,
        data: result,
      });
    } catch (err) {
      next(err);
    }
  };
}

export const hostelsController = new HostelsController();
