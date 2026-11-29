import { z } from 'zod';
import { MealType, Priority } from '@prisma/client';
import { MESS_CATEGORIES } from '../../shared/enums';

export const createMenuSchema = z
  .object({
    blockId: z.string().uuid('Invalid block UUID').optional(),
    menuDate: z.string().regex(/^\d{4}-\d{2}-\d{2}$/, 'menuDate must be in YYYY-MM-DD format'),
    mealType: z.nativeEnum(MealType),
    items: z
      .array(z.string().min(1, 'Item name cannot be empty').max(100).trim())
      .min(1, 'Menu must include at least one food item'),
  })
  .strict();

export const updateMenuSchema = z
  .object({
    items: z
      .array(z.string().min(1, 'Item name cannot be empty').max(100).trim())
      .min(1, 'Menu must include at least one food item'),
  })
  .strict();

export const rateMealSchema = z
  .object({
    rating: z.coerce
      .number()
      .int()
      .min(1, 'Rating must be between 1 and 5')
      .max(5, 'Rating must be between 1 and 5'),
    comment: z.string().max(500).trim().optional(),
  })
  .strict();

export const createMessComplaintSchema = z
  .object({
    blockId: z.string().uuid('Invalid block UUID').optional(),
    category: z.enum(MESS_CATEGORIES, {
      errorMap: () => ({
        message: `Category must be one of: ${MESS_CATEGORIES.join(', ')}`,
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
    isAnonymous: z.boolean().default(false),
    priority: z.nativeEnum(Priority).default(Priority.MEDIUM),
  })
  .strict();

export const queryMenuSchema = z
  .object({
    date: z
      .string()
      .regex(/^\d{4}-\d{2}-\d{2}$/, 'Date must be in YYYY-MM-DD format')
      .optional(),
    blockId: z.string().uuid().optional(),
  })
  .strict();

export type CreateMenuInput = z.infer<typeof createMenuSchema>;
export type UpdateMenuInput = z.infer<typeof updateMenuSchema>;
export type RateMealInput = z.infer<typeof rateMealSchema>;
export type CreateMessComplaintInput = z.infer<typeof createMessComplaintSchema>;
export type QueryMenuInput = z.infer<typeof queryMenuSchema>;
