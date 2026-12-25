export class AppError extends Error {
  constructor(status, code, message, details = undefined) {
    super(message);
    this.status = status;
    this.code = code;
    this.details = details;
  }
}

export function errorHandler(err, _req, res, _next) {
  const status = err.status || (err.name === 'ZodError' ? 400 : 500);
  const code = err.code || (err.name === 'ZodError' ? 'VALIDATION_ERROR' : 'INTERNAL_ERROR');
  const message =
    err.name === 'ZodError'
      ? 'Invalid request payload'
      : status >= 500 && process.env.NODE_ENV === 'production'
        ? 'Internal server error'
        : err.message || 'Unexpected error';

  if (status >= 500) {
    console.error('[server:error]', err);
  }

  res.status(status).json({
    ok: false,
    error: {
      code,
      message,
      ...(err.name === 'ZodError' ? { issues: err.issues } : {}),
      ...(err.details ? { details: err.details } : {}),
    },
  });
}

export function asyncHandler(fn) {
  return (req, res, next) => Promise.resolve(fn(req, res, next)).catch(next);
}
