import { z } from 'zod';
import { PAGINATION } from '../../shared/constants';
import { Role } from '@prisma/client';

export const queryAuditLogsSchema = z
  .object({
    page: z.coerce.number().int().min(1).default(PAGINATION.DEFAULT_PAGE),
    limit: z.coerce
      .number()
      .int()
      .min(1)
      .max(PAGINATION.MAX_LIMIT)
      .default(PAGINATION.DEFAULT_LIMIT),
    action: z.string().optional(),
    entityType: z.string().optional(),
    userId: z.string().uuid().optional(),
  })
  .strict();

export type QueryAuditLogsInput = z.infer<typeof queryAuditLogsSchema>;

export const queryAdminUsersSchema = z
  .object({
    page: z.coerce.number().int().min(1).default(PAGINATION.DEFAULT_PAGE),
    limit: z.coerce
      .number()
      .int()
      .min(1)
      .max(PAGINATION.MAX_LIMIT)
      .default(PAGINATION.DEFAULT_LIMIT),
    role: z.nativeEnum(Role).optional(),
    isActive: z
      .enum(['true', 'false'])
      .optional()
      .transform((val) => val === 'true'),
  })
  .strict();

export type QueryAdminUsersInput = z.infer<typeof queryAdminUsersSchema>;

export const updateUserStatusSchema = z
  .object({
    isActive: z.boolean(),
  })
  .strict();

export type UpdateUserStatusInput = z.infer<typeof updateUserStatusSchema>;
