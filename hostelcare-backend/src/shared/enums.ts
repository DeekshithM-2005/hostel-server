// ─── Re-export Prisma enums + app-level constants ────────

export {
  Role,
  ComplaintType,
  ComplaintStatus,
  Priority,
  MealType,
  OtpPurpose,
  NotificationType,
} from '@prisma/client';

/** Complaint categories per type — used for Zod validation */
export const MESS_CATEGORIES = [
  'FOOD_QUALITY',
  'HYGIENE',
  'QUANTITY',
  'TIMING',
  'MENU_ISSUE',
  'OTHER',
] as const;

export const ROOM_CATEGORIES = [
  'PLUMBING',
  'ELECTRICAL',
  'WIFI',
  'CLEANING',
  'FURNITURE',
  'PEST_CONTROL',
  'OTHER',
] as const;

export type MessCategory = (typeof MESS_CATEGORIES)[number];
export type RoomCategory = (typeof ROOM_CATEGORIES)[number];
