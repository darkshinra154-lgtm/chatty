import { Router } from 'express';
import { z } from 'zod';
import { query } from '../../database/pool.js';
import { requireAuth } from '../../auth/passport.js';
import { asyncHandler, AppError } from '../../utils/errors.js';
import { recordAudit } from '../../middleware/permissions.js';

const router = Router();
router.use(requireAuth);

// --- Profile Management ---
router.patch('/users/me', asyncHandler(async (req, res) => {
  const body = z.object({
    displayName: z.string().min(2).max(120).optional(),
    about: z.string().max(500).optional(),
    username: z.string().regex(/^[a-zA-Z0-9_]{3,32}$/).optional(),
    availabilityStatus: z.enum(['AVAILABLE', 'BUSY', 'AWAY', 'DO_NOT_DISTURB']).optional(),
    links: z.array(z.string().url().max(255)).max(10).optional(),
    avatarUrl: z.string().url().max(500).nullable().optional(),
    coverUrl: z.string().url().max(500).nullable().optional(),
  }).parse(req.body);

  if (body.username) {
    const taken = await query('SELECT 1 FROM users WHERE LOWER(username) = $1 AND id <> $2', [
      body.username.toLowerCase(),
      req.user.id,
    ]);
    if (taken.rowCount > 0) throw new AppError(409, 'USERNAME_TAKEN', 'Username is already taken');
    await query('UPDATE users SET username = $2, updated_at = NOW() WHERE id = $1', [
      req.user.id,
      body.username.toLowerCase(),
    ]);
    await query('UPDATE user_profiles SET username_changed_at = NOW() WHERE user_id = $1', [req.user.id]);
  }

  await query(
    `UPDATE user_profiles
     SET display_name = COALESCE($2, display_name),
         about = COALESCE($3, about),
         availability_status = COALESCE($4, availability_status),
         links_json = COALESCE($5::jsonb, links_json),
         avatar_url = CASE WHEN $6::text = '__KEEP__' THEN avatar_url ELSE $6 END,
         cover_url = CASE WHEN $7::text = '__KEEP__' THEN cover_url ELSE $7 END,
         updated_at = NOW()
     WHERE user_id = $1`,
    [
      req.user.id,
      body.displayName ?? null,
      body.about ?? null,
      body.availabilityStatus ?? null,
      body.links ? JSON.stringify(body.links) : null,
      body.avatarUrl === undefined ? '__KEEP__' : body.avatarUrl,
      body.coverUrl === undefined ? '__KEEP__' : body.coverUrl,
    ],
  );
  res.json({ ok: true });
}));

router.delete('/users/me', asyncHandler(async (req, res) => {
  await query("UPDATE users SET account_status = 'DELETED', updated_at = NOW() WHERE id = $1", [req.user.id]);
  await query('UPDATE sessions SET revoked_at = NOW() WHERE user_id = $1', [req.user.id]);
  await recordAudit(req.user.id, 'ACCOUNT_DELETED', 'USER', req.user.id, {}, req.ip);
  res.json({ ok: true });
}));

// Search users by name, username, or phone (privacy filtered)
router.get('/users/search', asyncHandler(async (req, res) => {
  const q = String(req.query.q || '').trim().toLowerCase();
  if (q.length < 2) return res.json({ ok: true, users: [] });
  const rows = await query(
    `SELECT u.id, u.username, u.is_verified_badge, up.display_name, up.about, up.avatar_url, up.is_online
     FROM users u
     JOIN user_profiles up ON up.user_id = u.id
     WHERE u.account_status = 'ACTIVE'
       AND u.id <> $1
       AND (LOWER(COALESCE(u.username, '')) LIKE '%' || $2 || '%'
            OR LOWER(up.display_name) LIKE '%' || $2 || '%'
            OR u.phone_e164 = $3)
     LIMIT 30`,
    [req.user.id, q, String(req.query.q || '').trim()],
  );
  res.json({ ok: true, users: rows.rows });
}));

// --- Contacts CRUD & Sync ---
router.get('/contacts', asyncHandler(async (req, res) => {
  const rows = await query(
    `SELECT c.*, up.avatar_url, up.about, up.is_online, up.last_seen_at
     FROM contacts c
     LEFT JOIN user_profiles up ON up.user_id = c.contact_user_id
     WHERE c.owner_id = $1
     ORDER BY c.is_favorite DESC, c.display_name ASC`,
    [req.user.id],
  );
  res.json({ ok: true, contacts: rows.rows });
}));

router.post('/contacts', asyncHandler(async (req, res) => {
  const body = z.object({
    displayName: z.string().min(1).max(120),
    phoneE164: z.string().max(32).optional(),
    username: z.string().max(40).optional(),
    contactUserId: z.string().uuid().optional(),
    isFavorite: z.boolean().optional(),
    notes: z.string().max(500).optional(),
  }).parse(req.body);

  let resolvedUserId = body.contactUserId || null;
  if (!resolvedUserId && (body.username || body.phoneE164)) {
    const match = await query(
      'SELECT id FROM users WHERE LOWER(username) = $1 OR phone_e164 = $2 LIMIT 1',
      [(body.username || '').toLowerCase(), body.phoneE164 || ''],
    );
    if (match.rowCount > 0) resolvedUserId = match.rows[0].id;
  }

  const ins = await query(
    `INSERT INTO contacts (owner_id, contact_user_id, display_name, phone_e164, username, is_favorite, notes)
     VALUES ($1,$2,$3,$4,$5,$6,$7)
     ON CONFLICT (owner_id, contact_user_id) DO UPDATE SET
       display_name = EXCLUDED.display_name,
       is_favorite = EXCLUDED.is_favorite,
       notes = EXCLUDED.notes
     RETURNING *`,
    [req.user.id, resolvedUserId, body.displayName, body.phoneE164 || null, body.username?.toLowerCase() || null, Boolean(body.isFavorite), body.notes || null],
  );
  res.status(201).json({ ok: true, contact: ins.rows[0] });
}));

router.patch('/contacts/:id', asyncHandler(async (req, res) => {
  const body = z.object({
    displayName: z.string().min(1).max(120).optional(),
    isFavorite: z.boolean().optional(),
    isImportant: z.boolean().optional(),
    notes: z.string().max(500).nullable().optional(),
  }).parse(req.body);

  await query(
    `UPDATE contacts
     SET display_name = COALESCE($3, display_name),
         is_favorite = COALESCE($4, is_favorite),
         is_important = COALESCE($5, is_important),
         notes = COALESCE($6, notes)
     WHERE id = $1 AND owner_id = $2`,
    [req.params.id, req.user.id, body.displayName ?? null, body.isFavorite ?? null, body.isImportant ?? null, body.notes ?? null],
  );
  res.json({ ok: true });
}));

router.delete('/contacts/:id', asyncHandler(async (req, res) => {
  await query('DELETE FROM contacts WHERE id = $1 AND owner_id = $2', [req.params.id, req.user.id]);
  res.json({ ok: true });
}));

router.post('/contacts/sync', asyncHandler(async (req, res) => {
  const { phoneNumbers } = z.object({
    phoneNumbers: z.array(z.string().max(32)).max(500),
  }).parse(req.body);

  const matched = await query(
    `SELECT u.id, u.phone_e164, u.username, up.display_name, up.avatar_url
     FROM users u
     JOIN user_profiles up ON up.user_id = u.id
     WHERE u.phone_e164 = ANY($1::text[]) AND u.account_status = 'ACTIVE'`,
    [phoneNumbers],
  );
  res.json({ ok: true, matchedUsers: matched.rows });
}));

// --- Blocks ---
router.get('/blocks', asyncHandler(async (req, res) => {
  const rows = await query(
    `SELECT b.blocked_id, b.reason, b.created_at, up.display_name, u.username
     FROM blocks b
     JOIN users u ON u.id = b.blocked_id
     LEFT JOIN user_profiles up ON up.user_id = b.blocked_id
     WHERE b.blocker_id = $1 ORDER BY b.created_at DESC`,
    [req.user.id],
  );
  res.json({ ok: true, blocks: rows.rows });
}));

router.post('/blocks/:userId', asyncHandler(async (req, res) => {
  if (req.params.userId === req.user.id) throw new AppError(400, 'SELF_BLOCK', 'Cannot block yourself');
  await query(
    'INSERT INTO blocks (blocker_id, blocked_id, reason) VALUES ($1,$2,$3) ON CONFLICT DO NOTHING',
    [req.user.id, req.params.userId, req.body?.reason || null],
  );
  await recordAudit(req.user.id, 'USER_BLOCKED', 'USER', req.params.userId, {}, req.ip);
  res.status(201).json({ ok: true });
}));

router.delete('/blocks/:userId', asyncHandler(async (req, res) => {
  await query('DELETE FROM blocks WHERE blocker_id = $1 AND blocked_id = $2', [req.user.id, req.params.userId]);
  res.json({ ok: true });
}));

// --- Privacy Settings ---
router.get('/privacy', asyncHandler(async (req, res) => {
  const row = await query('SELECT * FROM privacy_settings WHERE user_id = $1', [req.user.id]);
  res.json({ ok: true, privacy: row.rows[0] || {} });
}));

router.patch('/privacy', asyncHandler(async (req, res) => {
  const visEnum = z.enum(['EVERYONE', 'CONTACTS', 'EXCEPT', 'ONLY', 'NOBODY']);
  const b = z.object({
    profilePhotoVisibility: visEnum.optional(),
    aboutVisibility: visEnum.optional(),
    lastSeenVisibility: visEnum.optional(),
    onlineVisibility: visEnum.optional(),
    statusVisibility: visEnum.optional(),
    linksVisibility: visEnum.optional(),
    groupsAddVisibility: visEnum.optional(),
    readReceiptsEnabled: z.boolean().optional(),
    silenceUnknownCallers: z.boolean().optional(),
    scamAlertEnabled: z.boolean().optional(),
  }).parse(req.body);

  await query(
    `UPDATE privacy_settings
     SET profile_photo_visibility = COALESCE($2, profile_photo_visibility),
         about_visibility = COALESCE($3, about_visibility),
         last_seen_visibility = COALESCE($4, last_seen_visibility),
         online_visibility = COALESCE($5, online_visibility),
         status_visibility = COALESCE($6, status_visibility),
         links_visibility = COALESCE($7, links_visibility),
         groups_add_visibility = COALESCE($8, groups_add_visibility),
         read_receipts_enabled = COALESCE($9, read_receipts_enabled),
         silence_unknown_callers = COALESCE($10, silence_unknown_callers),
         scam_alert_enabled = COALESCE($11, scam_alert_enabled),
         updated_at = NOW()
     WHERE user_id = $1`,
    [
      req.user.id, b.profilePhotoVisibility ?? null, b.aboutVisibility ?? null,
      b.lastSeenVisibility ?? null, b.onlineVisibility ?? null, b.statusVisibility ?? null,
      b.linksVisibility ?? null, b.groupsAddVisibility ?? null, b.readReceiptsEnabled ?? null,
      b.silenceUnknownCallers ?? null, b.scamAlertEnabled ?? null,
    ],
  );
  res.json({ ok: true });
}));

export default router;
