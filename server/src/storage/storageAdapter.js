import fs from 'node:fs/promises';
import path from 'node:path';
import crypto from 'node:crypto';
import { env } from '../config/env.js';
import { AppError } from '../utils/errors.js';

const ALLOWED_MIME_PREFIXES = ['image/', 'video/', 'audio/'];
const ALLOWED_MIME_EXACT = new Set([
  'application/pdf',
  'application/zip',
  'application/x-zip-compressed',
  'application/msword',
  'application/vnd.openxmlformats-officedocument.wordprocessingml.document',
  'text/plain',
]);

export function isAllowedMime(mimeType) {
  if (!mimeType) return false;
  return (
    ALLOWED_MIME_PREFIXES.some((p) => mimeType.startsWith(p)) ||
    ALLOWED_MIME_EXACT.has(mimeType)
  );
}

export function resolveSafeStoragePath(storageKey) {
  const baseDir = env.localStorageDir;
  const resolved = path.resolve(baseDir, path.basename(storageKey));
  if (!resolved.startsWith(baseDir + path.sep)) {
    throw new AppError(400, 'INVALID_PATH', 'Invalid storage key');
  }
  return resolved;
}

export async function saveLocalBuffer(buffer, originalExt = '.bin') {
  await fs.mkdir(env.localStorageDir, { recursive: true });
  const safeExt = originalExt.replace(/[^a-zA-Z0-9.]/g, '').slice(0, 10) || '.bin';
  const key = `${crypto.randomUUID()}${safeExt}`;
  const target = resolveSafeStoragePath(key);
  await fs.writeFile(target, buffer);
  const sha256 = crypto.createHash('sha256').update(buffer).digest('hex');
  return { storageKey: key, sizeBytes: buffer.length, sha256 };
}

export async function checkStorageHealth() {
  try {
    await fs.mkdir(env.localStorageDir, { recursive: true });
    return { status: 'ok', driver: env.storageDriver, path: env.localStorageDir };
  } catch (err) {
    return { status: 'error', message: err.message };
  }
}

export function createSignedMediaToken(mediaId, userId, ttlSeconds = 900) {
  const exp = Math.floor(Date.now() / 1000) + ttlSeconds;
  const payload = `${mediaId}.${userId}.${exp}`;
  const sig = crypto.createHmac('sha256', env.jwtAccessSecret).update(payload).digest('base64url');
  return `${payload}.${sig}`;
}

export function verifySignedMediaToken(token) {
  if (!token || typeof token !== 'string') return null;
  const parts = token.split('.');
  if (parts.length !== 4) return null;
  const [mediaId, userId, expStr, sig] = parts;
  const exp = Number(expStr);
  if (!Number.isFinite(exp) || exp < Math.floor(Date.now() / 1000)) return null;
  const expected = crypto
    .createHmac('sha256', env.jwtAccessSecret)
    .update(`${mediaId}.${userId}.${expStr}`)
    .digest('base64url');
  const a = Buffer.from(sig);
  const b = Buffer.from(expected);
  if (a.length !== b.length || !crypto.timingSafeEqual(a, b)) return null;
  return { mediaId, userId };
}
