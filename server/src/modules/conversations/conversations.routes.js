import { Router } from 'express';
import { z } from 'zod';
import { query, withTransaction } from '../../database/pool.js';
import { requireAuth } from '../../auth/passport.js';
import { asyncHandler, AppError } from '../../utils/errors.js';
import { getIO } from '../../realtime/socketServer.js';
import { assertGroupPermission, assertNotBlocked, recordAudit } from '../../middleware/permissions.js';

const router = Router();
router.use(requireAuth);

// List conversations with filters
router.get('/', asyncHandler(async (req, res) => {
  const filter = String(req.query.filter || 'all').toLowerCase();
  const clauses = ['cm.user_id = $1'];
  if (filter === 'unread') clauses.push('(cm.unread_count > 0 OR cm.marked_unread = TRUE)');
  if (filter === 'favorites') clauses.push('cm.is_favorite = TRUE');
  if (filter === 'groups') clauses.push("c.type IN ('GROUP','COMMUNITY_ANNOUNCEMENT')");
  if (filter === 'archived') clauses.push('cm.is_archived = TRUE');
  else clauses.push('cm.is_archived = FALSE');
  if (filter === 'work') clauses.push('cm.is_work = TRUE');
  if (filter === 'locked') clauses.push('cm.is_locked = TRUE');

  const result = await query(
    `SELECT c.id, c.type, c.disappearing_seconds, c.is_restricted, c.last_message_at,
            cm.is_pinned, cm.is_archived, cm.is_favorite, cm.is_locked, cm.is_work,
            cm.muted_until, cm.unread_count, cm.marked_unread,
            g.name AS group_name, g.avatar_url AS group_avatar,
            lm.body AS last_message_body, lm.message_type AS last_message_type
     FROM conversation_members cm
     JOIN conversations c ON c.id = cm.conversation_id
     LEFT JOIN groups g ON g.conversation_id = c.id
     LEFT JOIN messages lm ON lm.id = c.last_message_id
     WHERE ${clauses.join(' AND ')}
     ORDER BY cm.is_pinned DESC, c.last_message_at DESC NULLS LAST, c.created_at DESC`,
    [req.user.id],
  );
  res.json({ ok: true, conversations: result.rows });
}));

// Deduplicated direct conversation
router.post('/direct', asyncHandler(async (req, res) => {
  const { peerUserId } = z.object({ peerUserId: z.string().uuid() }).parse(req.body);
  if (peerUserId === req.user.id) throw new AppError(400, 'SELF_CHAT', 'Cannot chat with yourself here');
  await assertNotBlocked(req.user.id, peerUserId);

  const pairKey = [req.user.id, peerUserId].sort().join(':');
  const existing = await query('SELECT * FROM conversations WHERE direct_pair_key = $1', [pairKey]);
  if (existing.rowCount > 0) return res.json({ ok: true, conversation: existing.rows[0] });

  const conv = await withTransaction(async (client) => {
    const cRes = await client.query(
      `INSERT INTO conversations (type, direct_pair_key, created_by)
       VALUES ('DIRECT', $1, $2) RETURNING *`,
      [pairKey, req.user.id],
    );
    const id = cRes.rows[0].id;
    await client.query(
      'INSERT INTO conversation_members (conversation_id, user_id) VALUES ($1, $2), ($1, $3)',
      [id, req.user.id, peerUserId],
    );
    return cRes.rows[0];
  });
  res.status(201).json({ ok: true, conversation: conv });
}));

// Update conversation member preferences (pin/archive/mute/lock/work/wallpaper/disappearing)
router.patch('/:id', asyncHandler(async (req, res) => {
  const schema = z.object({
    isPinned: z.boolean().optional(),
    isArchived: z.boolean().optional(),
    isFavorite: z.boolean().optional(),
    isLocked: z.boolean().optional(),
    isWork: z.boolean().optional(),
    markedUnread: z.boolean().optional(),
    mutedUntil: z.string().datetime().nullable().optional(),
    customTone: z.string().max(80).nullable().optional(),
    customWallpaper: z.string().max(255).nullable().optional(),
    disappearingSeconds: z.number().int().min(0).max(7_776_000).optional(),
    isRestricted: z.boolean().optional(),
  }).parse(req.body);

  await query(
    `UPDATE conversation_members
     SET is_pinned = COALESCE($3, is_pinned),
         is_archived = COALESCE($4, is_archived),
         is_favorite = COALESCE($5, is_favorite),
         is_locked = COALESCE($6, is_locked),
         is_work = COALESCE($7, is_work),
         marked_unread = COALESCE($8, marked_unread),
         muted_until = CASE WHEN $9::text = '__KEEP__' THEN muted_until ELSE $9::timestamptz END,
         custom_tone = COALESCE($10, custom_tone),
         custom_wallpaper = COALESCE($11, custom_wallpaper)
     WHERE conversation_id = $1 AND user_id = $2`,
    [
      req.params.id, req.user.id, schema.isPinned ?? null, schema.isArchived ?? null,
      schema.isFavorite ?? null, schema.isLocked ?? null, schema.isWork ?? null,
      schema.markedUnread ?? null, schema.mutedUntil === undefined ? '__KEEP__' : schema.mutedUntil,
      schema.customTone ?? null, schema.customWallpaper ?? null,
    ],
  );
  if (schema.disappearingSeconds !== undefined || schema.isRestricted !== undefined) {
    await query(
      `UPDATE conversations
       SET disappearing_seconds = COALESCE($2, disappearing_seconds),
           is_restricted = COALESCE($3, is_restricted)
       WHERE id = $1`,
      [req.params.id, schema.disappearingSeconds ?? null, schema.isRestricted ?? null],
    );
  }
  res.json({ ok: true });
}));

// Paginated messages
router.get('/:id/messages', asyncHandler(async (req, res) => {
  const member = await query(
    'SELECT cleared_at FROM conversation_members WHERE conversation_id = $1 AND user_id = $2',
    [req.params.id, req.user.id],
  );
  if (member.rowCount === 0) throw new AppError(403, 'NOT_MEMBER', 'Not a member of this conversation');
  const limit = Math.min(Number(req.query.limit || 40), 100);
  const before = req.query.before ? new Date(String(req.query.before)) : null;

  const rows = await query(
    `SELECT m.*, up.display_name AS sender_name, up.avatar_url AS sender_avatar,
            (SELECT json_agg(json_build_object('emoji', r.emoji, 'userId', r.user_id))
             FROM message_reactions r WHERE r.message_id = m.id) AS reactions
     FROM messages m
     LEFT JOIN user_profiles up ON up.user_id = m.sender_id
     LEFT JOIN message_deletions md ON md.message_id = m.id AND md.user_id = $2
     WHERE m.conversation_id = $1
       AND md.message_id IS NULL
       AND ($3::timestamptz IS NULL OR m.created_at < $3::timestamptz)
       AND (m.expires_at IS NULL OR m.expires_at > NOW())
     ORDER BY m.created_at DESC
     LIMIT $4`,
    [req.params.id, req.user.id, before, limit],
  );
  res.json({ ok: true, messages: rows.rows });
}));

// Send message (server-enforced group permissions & idempotency)
router.post('/:id/messages', asyncHandler(async (req, res) => {
  const body = z.object({
    messageType: z.enum([
      'TEXT','IMAGE','VIDEO','VOICE','AUDIO','VIDEO_NOTE','DOCUMENT','PDF',
      'ARCHIVE','CONTACT','LOCATION','LIVE_LOCATION','STICKER','GIF','POLL',
      'EVENT','LINK','PRODUCT_CARD','MULTI_MEDIA','SYSTEM','ENCRYPTED',
    ]).default('TEXT'),
    body: z.string().max(10_000).optional(),
    metadata: z.record(z.unknown()).optional(),
    replyToMessageId: z.string().uuid().optional(),
    isViewOnce: z.boolean().optional(),
    clientIdempotencyKey: z.string().max(100).optional(),
  }).parse(req.body);

  const convRes = await query(
    `SELECT c.*, g.id AS group_id
     FROM conversations c
     JOIN conversation_members cm ON cm.conversation_id = c.id AND cm.user_id = $2
     LEFT JOIN groups g ON g.conversation_id = c.id
     WHERE c.id = $1`,
    [req.params.id, req.user.id],
  );
  if (convRes.rowCount === 0) throw new AppError(403, 'NOT_MEMBER', 'Cannot send to this conversation');
  const conv = convRes.rows[0];

  if (conv.group_id) {
    await assertGroupPermission(conv.group_id, req.user.id, 'send_messages');
    const typePermissionMap = {
      IMAGE: 'send_images',
      VIDEO: 'send_videos',
      DOCUMENT: 'send_documents',
      PDF: 'send_documents',
      LINK: 'send_links',
      STICKER: 'send_stickers',
      POLL: 'send_polls',
      EVENT: 'create_events',
    };
    const extraPerm = typePermissionMap[body.messageType];
    if (extraPerm) await assertGroupPermission(conv.group_id, req.user.id, extraPerm);
  }

  // Idempotency replay protection
  if (body.clientIdempotencyKey) {
    const dup = await query(
      'SELECT * FROM messages WHERE sender_id = $1 AND client_idempotency_key = $2',
      [req.user.id, body.clientIdempotencyKey],
    );
    if (dup.rowCount > 0) return res.json({ ok: true, message: dup.rows[0], deduplicated: true });
  }

  const expiresAt = conv.disappearing_seconds > 0
    ? new Date(Date.now() + conv.disappearing_seconds * 1000)
    : null;

  const msg = await withTransaction(async (client) => {
    const ins = await client.query(
      `INSERT INTO messages (conversation_id, sender_id, client_idempotency_key, message_type, body, metadata_json, reply_to_message_id, is_view_once, expires_at)
       VALUES ($1, $2, $3, $4, $5, $6::jsonb, $7, $8, $9)
       RETURNING *`,
      [
        req.params.id, req.user.id, body.clientIdempotencyKey || null,
        body.messageType, body.body || null, JSON.stringify(body.metadata || {}),
        body.replyToMessageId || null, Boolean(body.isViewOnce), expiresAt,
      ],
    );
    const created = ins.rows[0];
    await client.query(
      'UPDATE conversations SET last_message_id = $2, last_message_at = $3 WHERE id = $1',
      [req.params.id, created.id, created.created_at],
    );
    await client.query(
      'UPDATE conversation_members SET unread_count = unread_count + 1 WHERE conversation_id = $1 AND user_id <> $2',
      [req.params.id, req.user.id],
    );
    return created;
  });

  getIO()?.to(`conv:${req.params.id}`).emit('message:new', msg);
  await recordAudit(req.user.id, 'MESSAGE_SENT', 'CONVERSATION', req.params.id, { messageId: msg.id, type: msg.message_type }, req.ip);
  res.status(201).json({ ok: true, message: msg });
}));

export default router;
