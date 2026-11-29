import { z } from 'zod';
import { PAGINATION } from '../../shared/constants';

export const queryNotificationsSchema = z
  .object({
    page: z.coerce.number().int().min(1).default(PAGINATION.DEFAULT_PAGE),
    limit: z.coerce
      .number()
      .int()
      .min(1)
      .max(PAGINATION.MAX_LIMIT)
      .default(PAGINATION.DEFAULT_LIMIT),
    unreadOnly: z
      .enum(['true', 'false'])
      .optional()
      .transform((val) => val === 'true'),
  })
  .strict();

export type QueryNotificationsInput = z.infer<typeof queryNotificationsSchema>;

export const updateFcmTokenSchema = z
  .object({
    fcmToken: z.string().min(10).max(500),
  })
  .strict();

export type UpdateFcmTokenInput = z.infer<typeof updateFcmTokenSchema>;
