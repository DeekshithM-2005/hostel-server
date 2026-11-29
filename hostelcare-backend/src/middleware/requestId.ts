/* eslint-disable @typescript-eslint/no-namespace */
import { Request, Response, NextFunction } from 'express';
import { v4 as uuidv4 } from 'uuid';

// Augment express Request interface to include id
declare global {
  namespace Express {
    interface Request {
      id?: string;
    }
  }
}

const REQUEST_ID_REGEX = /^[a-zA-Z0-9_-]{1,100}$/;

export function requestIdMiddleware(req: Request, res: Response, next: NextFunction): void {
  const existing = req.headers['x-request-id'];

  let requestId: string;
  if (typeof existing === 'string' && REQUEST_ID_REGEX.test(existing)) {
    requestId = existing;
  } else {
    requestId = uuidv4();
  }

  req.id = requestId;
  res.setHeader('X-Request-Id', requestId);
  next();
}
