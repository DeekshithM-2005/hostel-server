import { usersRepository, UsersRepository } from './users.repository';
import { UpdateProfileInput } from './users.schema';
import { NotFoundError } from '../../shared/errors';
import { createAuditLog } from '../../utils/audit';
import { Role } from '@prisma/client';

export interface StudentProfileResponse {
  id: string;
  email: string;
  firstName: string;
  lastName: string;
  role: Role;
  phone: string | null;
  isActive: boolean;
  isEmailVerified: boolean;
  allocation?: {
    allocationId: string;
    allocatedAt: Date;
    room: {
      id: string;
      number: string;
      floor: number;
    };
    block: {
      id: string;
      name: string;
      code: string;
    };
    hostel: {
      id: string;
      name: string;
      code: string;
    };
  } | null;
}

export class UsersService {
  constructor(private readonly repo: UsersRepository = usersRepository) {}

  async getProfile(userId: string): Promise<StudentProfileResponse> {
    const user = await this.repo.findUserProfile(userId);
    if (!user) {
      throw new NotFoundError('User profile not found');
    }

    const activeAlloc = user.roomAllocations?.[0];

    return {
      id: user.id,
      email: user.email,
      firstName: user.firstName,
      lastName: user.lastName,
      role: user.role,
      phone: user.phone,
      isActive: user.isActive,
      isEmailVerified: user.isEmailVerified,
      allocation: activeAlloc
        ? {
            allocationId: activeAlloc.id,
            allocatedAt: activeAlloc.allocatedAt,
            room: {
              id: activeAlloc.room.id,
              number: activeAlloc.room.number,
              floor: activeAlloc.room.floor,
            },
            block: {
              id: activeAlloc.block.id,
              name: activeAlloc.block.name,
              code: activeAlloc.block.code,
            },
            hostel: {
              id: activeAlloc.block.hostel.id,
              name: activeAlloc.block.hostel.name,
              code: activeAlloc.block.hostel.code,
            },
          }
        : null,
    };
  }

  async updateProfile(userId: string, input: UpdateProfileInput): Promise<StudentProfileResponse> {
    await this.repo.updateUser(userId, input);

    await createAuditLog({
      userId,
      action: 'USER_PROFILE_UPDATED',
      entityType: 'user',
      entityId: userId,
      details: input,
    });

    return this.getProfile(userId);
  }

  async getStaff() {
    return this.repo.findStaffUsers();
  }
}

export const usersService = new UsersService();
