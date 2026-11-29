import { Response } from 'express';

interface SuccessPayload<T> {
  data: T;
  message?: string;
  meta?: Record<string, unknown>;
}

interface PaginatedPayload<T> extends SuccessPayload<T[]> {
  meta: {
    page: number;
    limit: number;
    total: number;
    totalPages: number;
  };
}

/**
 * Standard JSON response helpers.
 * Every API response follows { success, message, data?, meta?, errors? }.
 */
export function sendSuccess<T>(res: Response, payload: SuccessPayload<T>, statusCode = 200) {
  return res.status(statusCode).json({
    success: true,
    message: payload.message ?? 'OK',
    data: payload.data,
    ...(payload.meta ? { meta: payload.meta } : {}),
  });
}

export function sendPaginated<T>(res: Response, payload: PaginatedPayload<T>) {
  return res.status(200).json({
    success: true,
    message: payload.message ?? 'OK',
    data: payload.data,
    meta: payload.meta,
  });
}

export function sendCreated<T>(res: Response, payload: SuccessPayload<T>) {
  return sendSuccess(res, payload, 201);
}

export function sendNoContent(res: Response) {
  return res.status(204).send();
}

export function sendError(
  res: Response,
  statusCode: number,
  message: string,
  code: string,
  errors?: unknown,
) {
  return res.status(statusCode).json({
    success: false,
    message,
    code,
    ...(errors ? { errors } : {}),
  });
}
