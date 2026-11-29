import { prisma } from '../../config/database';
import { Hostel, Block, Room, UserRoomAllocation, User } from '@prisma/client';

export class HostelsRepository {
  // ─── Hostel Queries ──────────────────────────────────────────

  async findAllHostels(): Promise<(Hostel & { blocks: Block[] })[]> {
    return prisma.hostel.findMany({
      where: { isActive: true },
      include: { blocks: true },
      orderBy: { name: 'asc' },
    });
  }

  async findHostelById(id: string): Promise<(Hostel & { blocks: Block[] }) | null> {
    return prisma.hostel.findUnique({
      where: { id },
      include: {
        blocks: {
          include: {
            warden: { select: { id: true, firstName: true, lastName: true, email: true } },
            messManager: { select: { id: true, firstName: true, lastName: true, email: true } },
          },
        },
      },
    });
  }

  async findHostelByCode(code: string): Promise<Hostel | null> {
    return prisma.hostel.findUnique({
      where: { code: code.toUpperCase() },
    });
  }

  async createHostel(data: { name: string; code: string; address?: string }): Promise<Hostel> {
    return prisma.hostel.create({
      data: {
        name: data.name,
        code: data.code.toUpperCase(),
        address: data.address || null,
      },
    });
  }

  async updateHostel(id: string, data: Partial<Hostel>): Promise<Hostel> {
    return prisma.hostel.update({
      where: { id },
      data,
    });
  }

  async deleteHostel(id: string): Promise<Hostel> {
    return prisma.hostel.update({
      where: { id },
      data: { isActive: false },
    });
  }

  // ─── Block Queries ───────────────────────────────────────────

  async findBlocksByHostelId(hostelId: string): Promise<Block[]> {
    return prisma.block.findMany({
      where: { hostelId, isActive: true },
      include: {
        warden: { select: { id: true, firstName: true, lastName: true, email: true } },
        messManager: { select: { id: true, firstName: true, lastName: true, email: true } },
        _count: { select: { rooms: true, complaints: true } },
      },
      orderBy: { name: 'asc' },
    });
  }

  async findBlockById(
    id: string,
  ): Promise<(Block & { rooms: Room[]; warden: User | null; messManager: User | null }) | null> {
    return prisma.block.findUnique({
      where: { id },
      include: {
        rooms: { where: { isActive: true }, orderBy: { number: 'asc' } },
        warden: true,
        messManager: true,
      },
    });
  }

  async findBlockByCode(code: string): Promise<Block | null> {
    return prisma.block.findUnique({
      where: { code: code.toUpperCase() },
    });
  }

  async createBlock(
    hostelId: string,
    data: { name: string; code: string; wardenId?: string; messManagerId?: string },
  ): Promise<Block> {
    return prisma.block.create({
      data: {
        hostelId,
        name: data.name,
        code: data.code.toUpperCase(),
        wardenId: data.wardenId || null,
        messManagerId: data.messManagerId || null,
      },
    });
  }

  async updateBlock(id: string, data: Partial<Block>): Promise<Block> {
    return prisma.block.update({
      where: { id },
      data,
    });
  }

  async deleteBlock(id: string): Promise<Block> {
    return prisma.block.update({
      where: { id },
      data: { isActive: false },
    });
  }

  // ─── Room Queries ────────────────────────────────────────────

  async findRoomsByBlockId(
    blockId: string,
  ): Promise<(Room & { roomAllocations: UserRoomAllocation[] })[]> {
    return prisma.room.findMany({
      where: { blockId, isActive: true },
      include: {
        roomAllocations: {
          where: { isActive: true },
          include: {
            user: { select: { id: true, firstName: true, lastName: true, email: true } },
          },
        },
      },
      orderBy: { number: 'asc' },
    });
  }

  async findRoomById(
    id: string,
  ): Promise<(Room & { block: Block; roomAllocations: UserRoomAllocation[] }) | null> {
    return prisma.room.findUnique({
      where: { id },
      include: {
        block: true,
        roomAllocations: {
          where: { isActive: true },
          include: {
            user: { select: { id: true, firstName: true, lastName: true, email: true } },
          },
        },
      },
    });
  }

  async findRoomByBlockAndNumber(blockId: string, number: string): Promise<Room | null> {
    return prisma.room.findUnique({
      where: { blockId_number: { blockId, number } },
    });
  }

  async createRoom(
    blockId: string,
    data: { number: string; floor: number; capacity: number },
  ): Promise<Room> {
    return prisma.room.create({
      data: {
        blockId,
        number: data.number,
        floor: data.floor,
        capacity: data.capacity,
      },
    });
  }

  async updateRoom(id: string, data: Partial<Room>): Promise<Room> {
    return prisma.room.update({
      where: { id },
      data,
    });
  }

  async deleteRoom(id: string): Promise<Room> {
    return prisma.room.update({
      where: { id },
      data: { isActive: false },
    });
  }

  async countActiveRoomAllocations(roomId: string): Promise<number> {
    return prisma.userRoomAllocation.count({
      where: { roomId, isActive: true },
    });
  }

  // ─── Allocations ─────────────────────────────────────────────

  async findActiveAllocationByStudentId(
    studentId: string,
  ): Promise<(UserRoomAllocation & { room: Room; block: Block }) | null> {
    return prisma.userRoomAllocation.findFirst({
      where: { userId: studentId, isActive: true },
      include: { room: true, block: true },
    });
  }

  async createAllocation(
    studentId: string,
    roomId: string,
    blockId: string,
  ): Promise<UserRoomAllocation> {
    // Inactivate any previous allocation for this student
    await prisma.userRoomAllocation.updateMany({
      where: { userId: studentId, isActive: true },
      data: { isActive: false, deallocatedAt: new Date() },
    });

    return prisma.userRoomAllocation.create({
      data: {
        userId: studentId,
        roomId,
        blockId,
        isActive: true,
      },
    });
  }

  async deallocateStudent(studentId: string): Promise<number> {
    const res = await prisma.userRoomAllocation.updateMany({
      where: { userId: studentId, isActive: true },
      data: { isActive: false, deallocatedAt: new Date() },
    });
    return res.count;
  }
}

export const hostelsRepository = new HostelsRepository();
