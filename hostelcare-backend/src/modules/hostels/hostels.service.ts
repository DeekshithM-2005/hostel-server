import { hostelsRepository, HostelsRepository } from './hostels.repository';
import { prisma } from '../../config/database';
import {
  CreateHostelInput,
  UpdateHostelInput,
  CreateBlockInput,
  UpdateBlockInput,
  CreateRoomInput,
  UpdateRoomInput,
} from './hostels.schema';
import { Role, Hostel, Block, Room, UserRoomAllocation } from '@prisma/client';
import { ConflictError, NotFoundError, BadRequestError } from '../../shared/errors';
import { hashPassword } from '../../utils/hash';
import { createAuditLog } from '../../utils/audit';
import { env } from '../../config';

export class HostelsService {
  constructor(private readonly repo: HostelsRepository = hostelsRepository) {}

  // ─── Hostels ─────────────────────────────────────────────────

  async getAllHostels(): Promise<Hostel[]> {
    return this.repo.findAllHostels();
  }

  async getHostelById(id: string): Promise<Hostel> {
    const hostel = await this.repo.findHostelById(id);
    if (!hostel) throw new NotFoundError('Hostel not found');
    return hostel;
  }

  async createHostel(input: CreateHostelInput, adminId: string): Promise<Hostel> {
    const existing = await this.repo.findHostelByCode(input.code);
    if (existing) {
      throw new ConflictError(`Hostel with code '${input.code}' already exists`);
    }

    const hostel = await this.repo.createHostel(input);

    await createAuditLog({
      userId: adminId,
      action: 'HOSTEL_CREATED',
      entityType: 'hostel',
      entityId: hostel.id,
      details: { name: hostel.name, code: hostel.code },
    });

    return hostel;
  }

  async updateHostel(id: string, input: UpdateHostelInput, adminId: string): Promise<Hostel> {
    await this.getHostelById(id);
    const updated = await this.repo.updateHostel(id, input);

    await createAuditLog({
      userId: adminId,
      action: 'HOSTEL_UPDATED',
      entityType: 'hostel',
      entityId: id,
      details: input,
    });

    return updated;
  }

  async deleteHostel(id: string, adminId: string): Promise<Hostel> {
    await this.getHostelById(id);
    const deleted = await this.repo.deleteHostel(id);

    await createAuditLog({
      userId: adminId,
      action: 'HOSTEL_DELETED',
      entityType: 'hostel',
      entityId: id,
    });

    return deleted;
  }

  // ─── Blocks ──────────────────────────────────────────────────

  async getBlocksByHostel(hostelId: string): Promise<Block[]> {
    await this.getHostelById(hostelId);
    return this.repo.findBlocksByHostelId(hostelId);
  }

  async getBlockById(id: string): Promise<Block> {
    const block = await this.repo.findBlockById(id);
    if (!block) throw new NotFoundError('Hostel block not found');
    return block;
  }

  async createBlock(hostelId: string, input: CreateBlockInput, adminId: string): Promise<Block> {
    await this.getHostelById(hostelId);

    const existing = await this.repo.findBlockByCode(input.code);
    if (existing) {
      throw new ConflictError(`Block with code '${input.code}' already exists`);
    }

    const block = await this.repo.createBlock(hostelId, input);

    await createAuditLog({
      userId: adminId,
      action: 'BLOCK_CREATED',
      entityType: 'block',
      entityId: block.id,
      details: { hostelId, name: block.name, code: block.code },
    });

    return block;
  }

  async updateBlock(id: string, input: UpdateBlockInput, adminId: string): Promise<Block> {
    await this.getBlockById(id);
    const updated = await this.repo.updateBlock(id, input);

    await createAuditLog({
      userId: adminId,
      action: 'BLOCK_UPDATED',
      entityType: 'block',
      entityId: id,
      details: input,
    });

    return updated;
  }

  async assignWarden(blockId: string, wardenId: string, adminId: string): Promise<Block> {
    await this.getBlockById(blockId);

    const warden = await prisma.user.findUnique({
      where: { id: wardenId },
    });

    if (!warden || warden.role !== Role.WARDEN) {
      throw new BadRequestError('Assigned user must exist and have the WARDEN role');
    }

    const updated = await this.repo.updateBlock(blockId, { wardenId });

    await createAuditLog({
      userId: adminId,
      action: 'WARDEN_ASSIGNED',
      entityType: 'block',
      entityId: blockId,
      details: { wardenId, wardenEmail: warden.email },
    });

    return updated;
  }

  async assignMessManager(blockId: string, messManagerId: string, adminId: string): Promise<Block> {
    await this.getBlockById(blockId);

    const manager = await prisma.user.findUnique({
      where: { id: messManagerId },
    });

    if (!manager || manager.role !== Role.MESS_MANAGER) {
      throw new BadRequestError('Assigned user must exist and have the MESS_MANAGER role');
    }

    const updated = await this.repo.updateBlock(blockId, { messManagerId });

    await createAuditLog({
      userId: adminId,
      action: 'MESS_MANAGER_ASSIGNED',
      entityType: 'block',
      entityId: blockId,
      details: { messManagerId, email: manager.email },
    });

    return updated;
  }

  async deleteBlock(id: string, adminId: string): Promise<Block> {
    await this.getBlockById(id);
    const deleted = await this.repo.deleteBlock(id);

    await createAuditLog({
      userId: adminId,
      action: 'BLOCK_DELETED',
      entityType: 'block',
      entityId: id,
    });

    return deleted;
  }

  // ─── Rooms ───────────────────────────────────────────────────

  async getRoomsByBlock(blockId: string): Promise<Room[]> {
    await this.getBlockById(blockId);
    return this.repo.findRoomsByBlockId(blockId);
  }

  async getRoomById(id: string): Promise<Room> {
    const room = await this.repo.findRoomById(id);
    if (!room) throw new NotFoundError('Room not found');
    return room;
  }

  async createRoom(blockId: string, input: CreateRoomInput, adminId: string): Promise<Room> {
    await this.getBlockById(blockId);

    const existing = await this.repo.findRoomByBlockAndNumber(blockId, input.number);
    if (existing) {
      throw new ConflictError(`Room '${input.number}' already exists in this block`);
    }

    const room = await this.repo.createRoom(blockId, input);

    await createAuditLog({
      userId: adminId,
      action: 'ROOM_CREATED',
      entityType: 'room',
      entityId: room.id,
      details: { blockId, number: room.number, capacity: room.capacity },
    });

    return room;
  }

  async updateRoom(id: string, input: UpdateRoomInput, adminId: string): Promise<Room> {
    await this.getRoomById(id);
    const updated = await this.repo.updateRoom(id, input);

    await createAuditLog({
      userId: adminId,
      action: 'ROOM_UPDATED',
      entityType: 'room',
      entityId: id,
      details: input,
    });

    return updated;
  }

  async deleteRoom(id: string, adminId: string): Promise<Room> {
    await this.getRoomById(id);
    const deleted = await this.repo.deleteRoom(id);

    await createAuditLog({
      userId: adminId,
      action: 'ROOM_DELETED',
      entityType: 'room',
      entityId: id,
    });

    return deleted;
  }

  // ─── Room Allocation ─────────────────────────────────────────

  async allocateStudent(
    studentId: string,
    roomId: string,
    adminId: string,
  ): Promise<UserRoomAllocation> {
    const student = await prisma.user.findUnique({
      where: { id: studentId },
    });

    if (!student || student.role !== Role.STUDENT) {
      throw new BadRequestError('User must exist and have the STUDENT role');
    }

    const room = await this.getRoomById(roomId);

    // Check room capacity
    const currentOccupants = await this.repo.countActiveRoomAllocations(roomId);
    if (currentOccupants >= room.capacity) {
      throw new ConflictError(
        `Room ${room.number} has reached its maximum capacity of ${room.capacity} students`,
      );
    }

    const allocation = await this.repo.createAllocation(studentId, roomId, room.blockId);

    await createAuditLog({
      userId: adminId,
      action: 'STUDENT_ROOM_ALLOCATED',
      entityType: 'user_room_allocation',
      entityId: allocation.id,
      details: {
        studentId,
        studentEmail: student.email,
        roomId,
        roomNumber: room.number,
        blockId: room.blockId,
      },
    });

    return allocation;
  }

  async deallocateStudent(studentId: string, adminId: string): Promise<{ message: string }> {
    const count = await this.repo.deallocateStudent(studentId);

    if (count === 0) {
      throw new NotFoundError('No active room allocation found for this student');
    }

    await createAuditLog({
      userId: adminId,
      action: 'STUDENT_ROOM_DEALLOCATED',
      entityType: 'user_room_allocation',
      details: { studentId },
    });

    return { message: 'Student successfully deallocated from room' };
  }

  // ─── Bulk CSV Import ─────────────────────────────────────────

  async bulkImportStudents(
    csvContent: string,
    defaultPassword = 'HostelCare@123',
    adminId: string,
  ): Promise<{
    totalProcessed: number;
    successCount: number;
    failureCount: number;
    errors: { row: number; email?: string; error: string }[];
  }> {
    const lines = csvContent
      .replace(/^\uFEFF/, '') // remove BOM
      .split(/\r?\n/)
      .map((l) => l.trim())
      .filter((l) => l.length > 0);

    if (lines.length < 2) {
      throw new BadRequestError('CSV must contain a header row and at least one data row');
    }

    // Expected Header: email,firstName,lastName,phone,blockCode,roomNumber
    const headers = lines[0].split(',').map((h) => h.trim().toLowerCase());
    const requiredHeaders = ['email', 'firstname', 'lastname', 'blockcode', 'roomnumber'];

    for (const reqH of requiredHeaders) {
      if (!headers.includes(reqH)) {
        throw new BadRequestError(`Missing required CSV header: '${reqH}'`);
      }
    }

    const emailIdx = headers.indexOf('email');
    const firstIdx = headers.indexOf('firstname');
    const lastIdx = headers.indexOf('lastname');
    const phoneIdx = headers.indexOf('phone');
    const blockIdx = headers.indexOf('blockcode');
    const roomIdx = headers.indexOf('roomnumber');

    const errors: { row: number; email?: string; error: string }[] = [];
    let successCount = 0;
    const allowedDomain = env.ALLOWED_EMAIL_DOMAIN.toLowerCase();
    const commonPasswordHash = await hashPassword(defaultPassword);

    for (let i = 1; i < lines.length; i++) {
      const rowNum = i + 1;
      const cols = lines[i].split(',').map((c) => c.trim());

      const email = cols[emailIdx]?.toLowerCase();
      const firstName = cols[firstIdx];
      const lastName = cols[lastIdx];
      const phone = phoneIdx !== -1 ? cols[phoneIdx] : undefined;
      const blockCode = cols[blockIdx]?.toUpperCase();
      const roomNumber = cols[roomIdx];

      if (!email || !firstName || !lastName || !blockCode || !roomNumber) {
        errors.push({ row: rowNum, email, error: 'Missing required field in row' });
        continue;
      }

      // College email domain check
      const domain = email.split('@')[1];
      if (domain !== allowedDomain && !domain?.endsWith(`.${allowedDomain}`)) {
        errors.push({
          row: rowNum,
          email,
          error: `Email domain does not match college policy (@${allowedDomain})`,
        });
        continue;
      }

      try {
        // 1. Resolve block
        const block = await this.repo.findBlockByCode(blockCode);
        if (!block) {
          errors.push({ row: rowNum, email, error: `Hostel block '${blockCode}' not found` });
          continue;
        }

        // 2. Resolve room
        const room = await this.repo.findRoomByBlockAndNumber(block.id, roomNumber);
        if (!room) {
          errors.push({
            row: rowNum,
            email,
            error: `Room '${roomNumber}' not found in block '${blockCode}'`,
          });
          continue;
        }

        // 3. Check capacity
        const occupants = await this.repo.countActiveRoomAllocations(room.id);
        if (occupants >= room.capacity) {
          errors.push({
            row: rowNum,
            email,
            error: `Room '${roomNumber}' is at full capacity (${room.capacity})`,
          });
          continue;
        }

        // 4. Create or update user
        let user = await prisma.user.findUnique({ where: { email } });
        if (!user) {
          user = await prisma.user.create({
            data: {
              email,
              passwordHash: commonPasswordHash,
              firstName,
              lastName,
              phone: phone || null,
              role: Role.STUDENT,
              isEmailVerified: true,
              isActive: true,
            },
          });
        }

        // 5. Allocate to room
        await this.repo.createAllocation(user.id, room.id, block.id);
        successCount++;
      } catch (err: unknown) {
        const errorMsg = err instanceof Error ? err.message : 'Failed to process row';
        errors.push({ row: rowNum, email, error: errorMsg });
      }
    }

    await createAuditLog({
      userId: adminId,
      action: 'BULK_STUDENT_IMPORT',
      entityType: 'user_room_allocation',
      details: {
        totalRows: lines.length - 1,
        successCount,
        failureCount: errors.length,
      },
    });

    return {
      totalProcessed: lines.length - 1,
      successCount,
      failureCount: errors.length,
      errors,
    };
  }
}

export const hostelsService = new HostelsService();
