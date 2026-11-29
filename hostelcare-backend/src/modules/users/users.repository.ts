import { prisma } from '../../config/database';
import { User, UserRoomAllocation, Room, Block, Hostel } from '@prisma/client';

export type UserProfile = User & {
  roomAllocations: (UserRoomAllocation & {
    room: Room;
    block: Block & { hostel: Hostel };
  })[];
};

export class UsersRepository {
  async findUserProfile(userId: string): Promise<UserProfile | null> {
    return prisma.user.findUnique({
      where: { id: userId },
      include: {
        roomAllocations: {
          where: { isActive: true },
          include: {
            room: true,
            block: {
              include: { hostel: true },
            },
          },
        },
      },
    });
  }

  async updateUser(userId: string, data: Partial<User>): Promise<User> {
    return prisma.user.update({
      where: { id: userId },
      data,
    });
  }

  async findStaffUsers(): Promise<
    Pick<User, 'id' | 'email' | 'firstName' | 'lastName' | 'phone' | 'role' | 'isActive'>[]
  > {
    return prisma.user.findMany({
      where: { role: 'STAFF', isActive: true },
      select: {
        id: true,
        email: true,
        firstName: true,
        lastName: true,
        phone: true,
        role: true,
        isActive: true,
      },
      orderBy: { firstName: 'asc' },
    });
  }
}

export const usersRepository = new UsersRepository();
