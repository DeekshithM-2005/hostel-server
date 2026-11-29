import { z } from 'zod';
import { ComplaintStatus, Priority, ComplaintType } from '@prisma/client';
import { ROOM_CATEGORIES } from '../../shared/enums';

export const createRoomComplaintSchema = z
  .object({
    category: z.enum(ROOM_CATEGORIES, {
      errorMap: () => ({
        message: `Category must be one of: ${ROOM_CATEGORIES.join(', ')}`,
      }),
    }),
    subcategory: z.string().max(100).trim().optional(),
    title: z
      .string()
      .min(3, 'Title must be at least 3 characters')
      .max(200, 'Title cannot exceed 200 characters')
      .trim(),
    description: z
      .string()
      .min(10, 'Description must be at least 10 characters')
      .max(2000, 'Description cannot exceed 2000 characters')
      .trim(),
    priority: z.nativeEnum(Priority).default(Priority.MEDIUM),
  })
  .strict();

export const updateComplaintStatusSchema = z
  .object({
    status: z.nativeEnum(ComplaintStatus),
    comment: z.string().max(500).trim().optional(),
    assignedTo: z.string().uuid('Invalid staff assignee UUID').optional(),
  })
  .strict();

export const reopenComplaintSchema = z
  .object({
    comment: z.string().min(5, 'Reopening reason must be at least 5 characters').max(500).trim(),
  })
  .strict();

export const addCommentSchema = z
  .object({
    content: z
      .string()
      .min(1, 'Comment cannot be empty')
      .max(1000, 'Comment cannot exceed 1000 characters')
      .trim(),
    isInternal: z.boolean().default(false),
  })
  .strict();

export const queryComplaintsSchema = z
  .object({
    page: z.coerce.number().int().min(1).default(1),
    limit: z.coerce.number().int().min(1).max(100).default(20),
    type: z.nativeEnum(ComplaintType).optional(),
    status: z.nativeEnum(ComplaintStatus).optional(),
    category: z.string().optional(),
    priority: z.nativeEnum(Priority).optional(),
    blockId: z.string().uuid().optional(),
    sortBy: z.enum(['createdAt', 'priority', 'status']).default('createdAt'),
    sortOrder: z.enum(['asc', 'desc']).default('desc'),
  })
  .strict();

export type CreateRoomComplaintInput = z.infer<typeof createRoomComplaintSchema>;
export type UpdateComplaintStatusInput = z.infer<typeof updateComplaintStatusSchema>;
export type ReopenComplaintInput = z.infer<typeof reopenComplaintSchema>;
export type AddCommentInput = z.infer<typeof addCommentSchema>;
export type QueryComplaintsInput = z.infer<typeof queryComplaintsSchema>;
