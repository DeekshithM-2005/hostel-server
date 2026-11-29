import { z } from 'zod';

export const updateProfileSchema = z
  .object({
    firstName: z.string().min(1).max(100).trim().optional(),
    lastName: z.string().min(1).max(100).trim().optional(),
    phone: z
      .string()
      .regex(/^\+?[0-9]{10,15}$/, 'Phone number must be 10-15 digits')
      .optional(),
    fcmToken: z.string().max(500).optional(),
  })
  .strict();

export type UpdateProfileInput = z.infer<typeof updateProfileSchema>;
