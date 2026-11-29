import { z } from 'zod';

export const createHostelSchema = z
  .object({
    name: z.string().min(1, 'Hostel name is required').max(100).trim(),
    code: z.string().min(1, 'Hostel code is required').max(20).toUpperCase().trim(),
    address: z.string().max(500).trim().optional(),
  })
  .strict();

export const updateHostelSchema = z
  .object({
    name: z.string().min(1).max(100).trim().optional(),
    code: z.string().min(1).max(20).toUpperCase().trim().optional(),
    address: z.string().max(500).trim().optional(),
    isActive: z.boolean().optional(),
  })
  .strict();

export const createBlockSchema = z
  .object({
    name: z.string().min(1, 'Block name is required').max(100).trim(),
    code: z.string().min(1, 'Block code is required').max(20).toUpperCase().trim(),
    wardenId: z.string().uuid('Invalid warden user ID').optional(),
    messManagerId: z.string().uuid('Invalid mess manager user ID').optional(),
  })
  .strict();

export const updateBlockSchema = z
  .object({
    name: z.string().min(1).max(100).trim().optional(),
    code: z.string().min(1).max(20).toUpperCase().trim().optional(),
    wardenId: z.string().uuid().nullable().optional(),
    messManagerId: z.string().uuid().nullable().optional(),
    isActive: z.boolean().optional(),
  })
  .strict();

export const createRoomSchema = z
  .object({
    number: z.string().min(1, 'Room number is required').max(20).trim(),
    floor: z.coerce.number().int().min(0, 'Floor must be 0 or higher').default(0),
    capacity: z.coerce.number().int().min(1, 'Capacity must be at least 1').default(2),
  })
  .strict();

export const updateRoomSchema = z
  .object({
    number: z.string().min(1).max(20).trim().optional(),
    floor: z.coerce.number().int().min(0).optional(),
    capacity: z.coerce.number().int().min(1).optional(),
    isActive: z.boolean().optional(),
  })
  .strict();

export const assignWardenSchema = z
  .object({
    wardenId: z.string().uuid('Invalid warden UUID'),
  })
  .strict();

export const assignMessManagerSchema = z
  .object({
    messManagerId: z.string().uuid('Invalid mess manager UUID'),
  })
  .strict();

export const allocateStudentSchema = z
  .object({
    studentId: z.string().uuid('Invalid student UUID'),
    roomId: z.string().uuid('Invalid room UUID'),
  })
  .strict();

export const deallocateStudentSchema = z
  .object({
    studentId: z.string().uuid('Invalid student UUID'),
  })
  .strict();

export const bulkImportCsvSchema = z
  .object({
    csvContent: z.string().min(10, 'CSV content is required'),
    defaultPassword: z.string().min(8).default('HostelCare@123'),
  })
  .strict();

export type CreateHostelInput = z.infer<typeof createHostelSchema>;
export type UpdateHostelInput = z.infer<typeof updateHostelSchema>;
export type CreateBlockInput = z.infer<typeof createBlockSchema>;
export type UpdateBlockInput = z.infer<typeof updateBlockSchema>;
export type CreateRoomInput = z.infer<typeof createRoomSchema>;
export type UpdateRoomInput = z.infer<typeof updateRoomSchema>;
export type AllocateStudentInput = z.infer<typeof allocateStudentSchema>;
export type BulkImportCsvInput = z.infer<typeof bulkImportCsvSchema>;
