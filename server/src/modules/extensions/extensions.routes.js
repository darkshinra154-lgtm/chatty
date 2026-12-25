import { Router } from 'express';
import { z } from 'zod';
import { query } from '../../database/pool.js';
import { requireAuth } from '../../auth/passport.js';
import { asyncHandler, AppError } from '../../utils/errors.js';
import { randomToken, sha256Hex } from '../../utils/crypto.js';
import { getIO } from '../../realtime/socketServer.js';

const router = Router();
router.use(requireAuth);

// --- Linked Devices (Multi-Device Session Management) ---
router.get('/security/devices', asyncHandler(async (req, res) => {
  const rows = await query(
    `SELECT id, device_name, platform, push_provider, last_active_at, revoked_at, created_at
     FROM user_devices WHERE user_id = $1 AND revoked_at IS NULL ORDER BY last_active_at DESC`,
    [req.user.id],
  );
  res.json({ ok: true, devices: rows.rows });
}));

router.post('/security/devices/pair', asyncHandler(async (req, res) => {
  const b = z.object({
    deviceName: z.string().min(2).max(120),
    platform: z.enum(['WEB', 'DESKTOP', 'ANDROID', 'IOS', 'CLI']).default('WEB'),
  }).parse(req.body);
  const pairCode = randomToken(6);
  const ins = await query(
    `INSERT INTO user_devices (user_id, device_name, platform, push_provider, last_active_at)
     VALUES ($1,$2,$3,'WEBSOCKET',NOW()) RETURNING id, device_name, platform, created_at`,
    [req.user.id, b.deviceName, b.platform],
  );
  await query('INSERT INTO audit_logs (actor_id, action, target_type, target_id) VALUES ($1,$2,$3,$4)', [
    req.user.id, 'DEVICE_PAIRED', 'DEVICE', ins.rows[0].id,
  ]);
  res.status(201).json({ ok: true, device: ins.rows[0], pairCode });
}));

router.delete('/security/devices/:deviceId', asyncHandler(async (req, res) => {
  await query('UPDATE user_devices SET revoked_at = NOW() WHERE id = $1 AND user_id = $2', [req.params.deviceId, req.user.id]);
  await query('UPDATE sessions SET revoked_at = NOW() WHERE device_id = $1 AND user_id = $2', [req.params.deviceId, req.user.id]);
  await query('INSERT INTO audit_logs (actor_id, action, target_type, target_id) VALUES ($1,$2,$3,$4)', [
    req.user.id, 'DEVICE_REVOKED', 'DEVICE', req.params.deviceId,
  ]);
  res.json({ ok: true });
}));

// --- TOTP 2FA Recovery Codes Setup ---
router.post('/security/totp/recovery-codes', asyncHandler(async (req, res) => {
  const codes = Array.from({ length: 8 }, () => randomToken(5).toUpperCase());
  const hashed = codes.map((c) => sha256Hex(c));
  await query('UPDATE users SET totp_recovery_hashes_json = $2::jsonb WHERE id = $1', [req.user.id, JSON.stringify(hashed)]);
  await query('INSERT INTO audit_logs (actor_id, action, target_type, target_id) VALUES ($1,$2,$3,$4)', [
    req.user.id, 'TOTP_RECOVERY_REGENERATED', 'USER', req.user.id,
  ]);
  res.json({ ok: true, recoveryCodes: codes, note: 'Store these one-time codes securely. They will not be shown again.' });
}));

// --- Passkeys Metadata Registry ---
router.get('/security/passkeys', asyncHandler(async (req, res) => {
  const rows = await query(
    'SELECT id, credential_id, device_label, created_at FROM passkey_credentials WHERE user_id = $1 ORDER BY created_at DESC',
    [req.user.id],
  );
  res.json({ ok: true, passkeys: rows.rows });
}));

router.delete('/security/passkeys/:id', asyncHandler(async (req, res) => {
  await query('DELETE FROM passkey_credentials WHERE id = $1 AND user_id = $2', [req.params.id, req.user.id]);
  res.json({ ok: true });
}));

// --- Channel Posts Feed, React & Delete ---
router.get('/channels/:id/posts', asyncHandler(async (req, res) => {
  const rows = await query(
    `SELECT * FROM channel_posts WHERE channel_id = $1 ORDER BY is_pinned DESC, created_at DESC LIMIT 80`,
    [req.params.id],
  );
  res.json({ ok: true, posts: rows.rows });
}));

router.post('/channels/:id/posts/:postId/react', asyncHandler(async (req, res) => {
  const { emoji } = z.object({ emoji: z.string().min(1).max(16) }).parse(req.body);
  await query(
    `INSERT INTO channel_post_reactions (post_id, user_id, emoji) VALUES ($1,$2,$3)
     ON CONFLICT (post_id, user_id) DO UPDATE SET emoji = EXCLUDED.emoji`,
    [req.params.postId, req.user.id, emoji],
  );
  getIO()?.emit('channel:post_reaction', { channelId: req.params.id, postId: req.params.postId, emoji });
  res.json({ ok: true });
}));

router.delete('/channels/:id/posts/:postId', asyncHandler(async (req, res) => {
  const authz = await query(
    'SELECT 1 FROM channels WHERE id = $1 AND owner_id = $2 UNION SELECT 1 FROM channel_admins WHERE channel_id = $1 AND user_id = $2',
    [req.params.id, req.user.id],
  );
  if (authz.rowCount === 0) throw new AppError(403, 'FORBIDDEN', 'Only channel admins can delete posts');
  await query('DELETE FROM channel_posts WHERE id = $1 AND channel_id = $2', [req.params.postId, req.params.id]);
  res.json({ ok: true });
}));

// --- Community Announcements ---
router.post('/communities/:id/announcements', asyncHandler(async (req, res) => {
  const b = z.object({ body: z.string().min(1).max(4000) }).parse(req.body);
  const authz = await query('SELECT 1 FROM communities WHERE id = $1 AND owner_id = $2', [req.params.id, req.user.id]);
  if (authz.rowCount === 0) throw new AppError(403, 'FORBIDDEN', 'Only community owner can post announcements');
  await query('UPDATE communities SET description = COALESCE(description, \'\') WHERE id = $1', [req.params.id]);
  getIO()?.emit('community:announcement', { communityId: req.params.id, body: b.body, at: new Date().toISOString() });
  res.status(201).json({ ok: true, announcement: { communityId: req.params.id, body: b.body } });
}));

// --- Business Catalog Update/Delete ---
router.delete('/business/catalog/:id', asyncHandler(async (req, res) => {
  await query('DELETE FROM catalog_items WHERE id = $1 AND business_user_id = $2', [req.params.id, req.user.id]);
  res.json({ ok: true });
}));

router.patch('/business/catalog/:id', asyncHandler(async (req, res) => {
  const b = z.object({ inStock: z.boolean().optional(), priceCents: z.number().int().min(0).optional() }).parse(req.body);
  await query(
    `UPDATE catalog_items SET in_stock = COALESCE($3, in_stock), price_cents = COALESCE($4, price_cents)
     WHERE id = $1 AND business_user_id = $2`,
    [req.params.id, req.user.id, b.inStock ?? null, b.priceCents ?? null],
  );
  res.json({ ok: true });
}));

// --- Stickers & Expression Studio ---
router.get('/stickers', asyncHandler(async (req, res) => {
  const rows = await query(
    `SELECT id, pack_name, emoji, caption, bg_color_hex, is_favorite, is_custom, usage_count, created_at
     FROM stickers WHERE user_id = $1 OR is_custom = FALSE ORDER BY is_favorite DESC, usage_count DESC LIMIT 200`,
    [req.user.id],
  );
  res.json({ ok: true, stickers: rows.rows });
}));

router.post('/stickers', asyncHandler(async (req, res) => {
  const b = z.object({
    packName: z.string().min(1).max(60).default('Custom'),
    emoji: z.string().min(1).max(16),
    caption: z.string().max(40).default(''),
    bgColorHex: z.string().regex(/^#[0-9A-Fa-f]{6}$/).default('#00B8A9'),
  }).parse(req.body);
  const ins = await query(
    `INSERT INTO stickers (user_id, pack_name, emoji, caption, bg_color_hex, is_favorite, is_custom)
     VALUES ($1,$2,$3,$4,$5,TRUE,TRUE) RETURNING *`,
    [req.user.id, b.packName, b.emoji, b.caption, b.bgColorHex],
  );
  res.status(201).json({ ok: true, sticker: ins.rows[0] });
}));

router.delete('/stickers/:id', asyncHandler(async (req, res) => {
  await query('DELETE FROM stickers WHERE id = $1 AND user_id = $2 AND is_custom = TRUE', [req.params.id, req.user.id]);
  res.json({ ok: true });
}));

// --- Notification Preferences (DND Quiet Hours & Zero-FCM UnifiedPush) ---
router.patch('/notifications/preferences', asyncHandler(async (req, res) => {
  const b = z.object({
    dndEnabled: z.boolean().optional(),
    dndStartHour: z.string().regex(/^\d{2}:\d{2}$/).optional(),
    dndEndHour: z.string().regex(/^\d{2}:\d{2}$/).optional(),
    sound: z.enum(['DEFAULT', 'CHIME', 'PULSE', 'SILENT']).optional(),
    vibration: z.enum(['SHORT', 'LONG', 'OFF']).optional(),
    unifiedPushEndpoint: z.string().url().max(300).or(z.literal('')).optional(),
  }).parse(req.body);
  await query(
    `INSERT INTO audit_logs (actor_id, action, target_type, target_id, metadata_json)
     VALUES ($1, 'NOTIF_PREFS_UPDATED', 'USER', $1, $2::jsonb)`,
    [req.user.id, JSON.stringify(b)],
  );
  res.json({ ok: true, preferences: b });
}));

// --- Contact Shared Context ---
router.get('/contacts/:contactId/shared', asyncHandler(async (req, res) => {
  const groups = await query(
    `SELECT c.id, c.title FROM conversations c
     JOIN conversation_members m1 ON m1.conversation_id = c.id AND m1.user_id = $1
     JOIN conversation_members m2 ON m2.conversation_id = c.id AND m2.user_id = $2
     WHERE c.type = 'GROUP' LIMIT 25`,
    [req.user.id, req.params.contactId],
  );
  res.json({ ok: true, sharedGroups: groups.rows });
}));

// --- Account Lifecycle (Export, Deactivate, Delete) ---
router.post('/account/export', asyncHandler(async (req, res) => {
  const profile = await query('SELECT id, display_name, username, email, phone_e164, about, created_at FROM users WHERE id = $1', [req.user.id]);
  const payload = JSON.stringify({ exportedAt: new Date().toISOString(), profile: profile.rows[0] || null });
  const digest = sha256Hex(payload);
  await query('INSERT INTO audit_logs (actor_id, action, target_type, target_id) VALUES ($1,$2,$3,$4)', [
    req.user.id, 'ACCOUNT_DATA_EXPORTED', 'USER', req.user.id,
  ]);
  res.json({ ok: true, sha256: digest, profile: profile.rows[0] || null });
}));

router.post('/account/deactivate', asyncHandler(async (req, res) => {
  await query('UPDATE users SET is_active = FALSE WHERE id = $1', [req.user.id]);
  await query('UPDATE sessions SET revoked_at = NOW() WHERE user_id = $1', [req.user.id]);
  await query('INSERT INTO audit_logs (actor_id, action, target_type, target_id) VALUES ($1,$2,$3,$4)', [
    req.user.id, 'ACCOUNT_DEACTIVATED', 'USER', req.user.id,
  ]);
  res.json({ ok: true });
}));

router.delete('/account', asyncHandler(async (req, res) => {
  await query('UPDATE sessions SET revoked_at = NOW() WHERE user_id = $1', [req.user.id]);
  await query('UPDATE users SET is_active = FALSE, display_name = $2 WHERE id = $1', [req.user.id, 'Deleted User']);
  await query('INSERT INTO audit_logs (actor_id, action, target_type, target_id) VALUES ($1,$2,$3,$4)', [
    req.user.id, 'ACCOUNT_DELETED', 'USER', req.user.id,
  ]);
  res.json({ ok: true });
}));

export default router;
