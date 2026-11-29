import { Request, Response, NextFunction } from 'express';
import { AnyZodObject, ZodError } from 'zod';

type RequestPart = 'body' | 'query' | 'params';

/**
 * Middleware factory that validates incoming request data against a Zod schema.
 * Replaces req[part] with sanitized, type-coerced data.
 */
export function validate(schema: AnyZodObject, part: RequestPart = 'body') {
  return async (req: Request, _res: Response, next: NextFunction): Promise<void> => {
    try {
      const parsed = await schema.parseAsync(req[part]);
      req[part] = parsed;
      next();
    } catch (error) {
      if (error instanceof ZodError) {
        next(error);
      } else {
        next(error);
      }
    }
  };
}
