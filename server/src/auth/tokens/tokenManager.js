import jwt from 'jsonwebtoken';
import { env } from '../config/env.js';
import { query } from '../database/pool.js';
import { randomToken, sha256 } from '../utils/crypto.js';

export function signAccessToken(user) {
  return jwt.sign(
    {
      sub: user.id,
      role: user.platform_role || 'USER',
      username: user.username || null,
    },
    env.jwtAccessSecret,
    { expiresIn: env.jwtAccessTtl },
  );
}

export async function createSessionTokens(user, deviceMeta = {}, reqIp = null) {
  const accessToken = signAccessToken(user);
  const rawRefresh = randomToken(48);
  const refreshHash = sha256(rawRefresh);
  const expiresAt = new Date(Date.now() + env.jwtRefreshTtlDays * 24 * 60 * 60 * 1000);

  const deviceRes = await query(
    `INSERT INTO user_devices (user_id, device_name, platform, app_version, last_ip)
     VALUES ($1, $2, $3, $4, $5)
     RETURNING id`,
    [
      user.id,
      deviceMeta.deviceName || 'Android Device',
      deviceMeta.platform || 'ANDROID',
      deviceMeta.appVersion || '1.0.0',
      reqIp || null,
    ],
  );
  const deviceId = deviceRes.rows[0].id;

  const sessionRes = await query(
    `INSERT INTO sessions (user_id, device_id, refresh_token_hash, expires_at)
     VALUES ($1, $2, $3, $4)
     RETURNING id`,
    [user.id, deviceId, refreshHash, expiresAt],
  );

  return {
    accessToken,
    refreshToken: rawRefresh,
    sessionId: sessionRes.rows[0].id,
    deviceId,
    expiresIn: env.jwtAccessTtl,
  };
}

export async function rotateRefreshToken(rawRefresh) {
  const currentHash = sha256(rawRefresh);
  const res = await query(
    `SELECT s.id, s.user_id, s.device_id, s.expires_at, s.revoked_at,
            u.username, u.platform_role, u.account_status
     FROM sessions s
     JOIN users u ON u.id = s.user_id
     WHERE s.refresh_token_hash = $1`,
    [currentHash],
  );

  if (res.rowCount === 0) return null;
  const session = res.rows[0];
  if (session.revoked_at || new Date(session.expires_at) < new Date()) return null;
  if (session.account_status !== 'ACTIVE') return null;

  const nextRefresh = randomToken(48);
  const nextHash = sha256(nextRefresh);
  const nextExpires = new Date(Date.now() + env.jwtRefreshTtlDays * 24 * 60 * 60 * 1000);

  await query(
    `UPDATE sessions
     SET refresh_token_hash = $1, expires_at = $2, last_rotated_at = NOW()
     WHERE id = $3`,
    [nextHash, nextExpires, session.id],
  );
  if (session.device_id) {
    await query('UPDATE user_devices SET last_active_at = NOW() WHERE id = $1', [session.device_id]);
  }

  return {
    accessToken: signAccessToken({
      id: session.user_id,
      platform_role: session.platform_role,
      username: session.username,
    }),
    refreshToken: nextRefresh,
    sessionId: session.id,
    deviceId: session.device_id,
  };
}
