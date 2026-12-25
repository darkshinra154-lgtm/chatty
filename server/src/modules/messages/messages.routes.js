import { Router } from 'express';
import { z } from 'zod';
import { query } from '../../database/pool.js';
import { requireAuth } from '../../auth/passport.js';
import { asyncHandler, AppError } from '../../utils/errors.js';
import { assertGroupPermission, recordAudit } from '../../middleware/permissions.js';
import { getIO } from '../../realtime/socketServer.js';

const router = Router();
router.use(requireAuth);

// Edit own message within server edit window
router.patch('/:id', asyncHandler(async (req, res) => {
  const { body } = z.object({ body: z.string().min(1).max(10_000) }).parse(req.body);
  const mRes = await query('SELECT * FROM messages WHERE id = $1', [req.params.id]);
  if (mRes.rowCount === 0) throw new AppError(404, 'MESSAGE_NOT_FOUND', 'Message not found');
  const msg = mRes.rows[0];
  if (msg.sender_id !== req.user.id) throw new AppError(403, 'FORBIDDEN', 'Only the sender can edit a message');
  if (msg.deleted_for_everyone_at) throw new AppError(400, 'DELETED_MESSAGE', 'Cannot edit a deleted message');

  const ageSeconds = (Date.now() - new Date(msg.created_at).getTime()) / 1000;
  if (ageSeconds > 900) throw new AppError(403, 'EDIT_WINDOW_EXPIRED', 'Edit window (15 minutes) has expired');

  const upd = await query(
    'UPDATE messages SET body = $2, edited_at = NOW() WHERE id = $1 RETURNING *',
    [req.params.id, body],
  );
  getIO()?.to(`conv:${msg.conversation_id}`).emit('message:updated', upd.rows[0]);
  res.json({ ok: true, message: upd.rows[0] });
}));

// Delete message (for me or for everyone)
router.delete('/:id', asyncHandler(async (req, res) => {
  const scope = String(req.query.scope || 'me').toLowerCase();
  const mRes = await query(
    `SELECT m.*, g.id AS group_id
     FROM messages m LEFT JOIN groups g ON g.conversation_id = m.conversation_id
     WHERE m.id = $1`,
    [req.params.id],
  );
  if (mRes.rowCount === 0) throw new AppError(404, 'MESSAGE_NOT_FOUND', 'Message not found');
  const msg = mRes.rows[0];

  if (scope === 'everyone') {
    if (msg.sender_id !== req.user.id) {
      if (!msg.group_id) throw new AppError(403, 'FORBIDDEN', 'Cannot delete another user message for everyone');
      await assertGroupPermission(msg.group_id, req.user.id, 'delete_others_messages');
    }
    await query(
      "UPDATE messages SET deleted_for_everyone_at = NOW(), body = 'This message was deleted' WHERE id = $1",
      [req.params.id],
    );
    getIO()?.to(`conv:${msg.conversation_id}`).emit('message:deleted', { id: msg.id, scope: 'everyone' });
    await recordAudit(req.user.id, 'MESSAGE_DELETED_ALL', 'MESSAGE', msg.id, {}, req.ip);
  } else {
    await query(
      'INSERT INTO message_deletions (message_id, user_id) VALUES ($1,$2) ON CONFLICT DO NOTHING',
      [req.params.id, req.user.id],
    );
  }
  res.json({ ok: true, scope });
}));

// Add/toggle/remove reaction
router.post('/:id/reactions', asyncHandler(async (req, res) => {
  const { emoji } = z.object({ emoji: z.string().min(1).max(16) }).parse(req.body);
  const mRes = await query('SELECT conversation_id FROM messages WHERE id = $1', [req.params.id]);
  if (mRes.rowCount === 0) throw new AppError(404, 'MESSAGE_NOT_FOUND', 'Message not found');

  const existing = await query(
    'SELECT emoji FROM message_reactions WHERE message_id = $1 AND user_id = $2',
    [req.params.id, req.user.id],
  );
  if (existing.rowCount > 0 && existing.rows[0].emoji === emoji) {
    await query('DELETE FROM message_reactions WHERE message_id = $1 AND user_id = $2', [req.params.id, req.user.id]);
  } else {
    await query(
      `INSERT INTO message_reactions (message_id, user_id, emoji) VALUES ($1,$2,$3)
       ON CONFLICT (message_id, user_id) DO UPDATE SET emoji = EXCLUDED.emoji, created_at = NOW()`,
      [req.params.id, req.user.id, emoji],
    );
  }
  getIO()?.to(`conv:${mRes.rows[0].conversation_id}`).emit('message:reaction', {
    messageId: req.params.id,
    userId: req.user.id,
    emoji,
  });
  res.json({ ok: true });
}));

// Pin / unpin
router.post('/:id/pin', asyncHandler(async (req, res) => {
  const { expiresInHours } = z.object({ expiresInHours: z.number().int().positive().max(720).optional() }).parse(req.body || {});
  const mRes = await query(
    `SELECT m.conversation_id, g.id AS group_id
     FROM messages m LEFT JOIN groups g ON g.conversation_id = m.conversation_id
     WHERE m.id = $1`,
    [req.params.id],
  );
  if (mRes.rowCount === 0) throw new AppError(404, 'MESSAGE_NOT_FOUND', 'Message not found');
  const row = mRes.rows[0];
  if (row.group_id) await assertGroupPermission(row.group_id, req.user.id, 'pin_messages');

  const expiresAt = expiresInHours ? new Date(Date.now() + expiresInHours * 3_600_000) : null;
  await query(
    `INSERT INTO message_pins (conversation_id, message_id, pinned_by, expires_at)
     VALUES ($1,$2,$3,$4)
     ON CONFLICT (conversation_id, message_id) DO UPDATE SET expires_at = EXCLUDED.expires_at`,
    [row.conversation_id, req.params.id, req.user.id, expiresAt],
  );
  res.json({ ok: true });
}));

router.delete('/:id/pin', asyncHandler(async (req, res) => {
  await query('DELETE FROM message_pins WHERE message_id = $1', [req.params.id]);
  res.json({ ok: true });
}));

// Star / unstar + list starred
router.get('/starred', asyncHandler(async (req, res) => {
  const rows = await query(
    `SELECT m.*, sm.label AS star_label, sm.created_at AS starred_at
     FROM starred_messages sm JOIN messages m ON m.id = sm.message_id
     WHERE sm.user_id = $1 ORDER BY sm.created_at DESC LIMIT 100`,
    [req.user.id],
  );
  res.json({ ok: true, messages: rows.rows });
}));

router.post('/:id/star', asyncHandler(async (req, res) => {
  await query(
    `INSERT INTO starred_messages (user_id, message_id, label) VALUES ($1,$2,$3)
     ON CONFLICT (user_id, message_id) DO UPDATE SET label = EXCLUDED.label`,
    [req.user.id, req.params.id, req.body?.label || null],
  );
  res.json({ ok: true });
}));

router.delete('/:id/star', asyncHandler(async (req, res) => {
  await query('DELETE FROM starred_messages WHERE user_id = $1 AND message_id = $2', [req.user.id, req.params.id]);
  res.json({ ok: true });
}));

// Delivery / Read / Played receipt
router.post('/:id/receipt', asyncHandler(async (req, res) => {
  const { status } = z.object({ status: z.enum(['DELIVERED', 'READ', 'PLAYED']) }).parse(req.body);
  await query(
    `INSERT INTO message_receipts (message_id, user_id, status) VALUES ($1,$2,$3)
     ON CONFLICT (message_id, user_id) DO UPDATE SET status = EXCLUDED.status, updated_at = NOW()`,
    [req.params.id, req.user.id, status],
  );
  res.json({ ok: true });
}));

// Open View-Once message (single use)
router.post('/:id/view-once', asyncHandler(async (req, res) => {
  const mRes = await query('SELECT * FROM messages WHERE id = $1', [req.params.id]);
  if (mRes.rowCount === 0) throw new AppError(404, 'MESSAGE_NOT_FOUND', 'Message not found');
  const msg = mRes.rows[0];
  if (!msg.is_view_once) throw new AppError(400, 'NOT_VIEW_ONCE', 'Message is not view-once');
  if (msg.view_once_opened_at) throw new AppError(410, 'ALREADY_OPENED', 'View-once message already opened');

  await query('UPDATE messages SET view_once_opened_at = NOW() WHERE id = $1', [req.params.id]);
  res.json({ ok: true, openedAt: new Date().toISOString() });
}));

// Forward message (enforces Restricted Chat prohibition)
router.post('/:id/forward', asyncHandler(async (req, res) => {
  const { targetConversationIds } = z.object({
    targetConversationIds: z.array(z.string().uuid()).min(1).max(20),
  }).parse(req.body);

  const srcRes = await query(
    `SELECT m.*, c.is_restricted FROM messages m
     JOIN conversations c ON c.id = m.conversation_id
     WHERE m.id = $1`,
    [req.params.id],
  );
  if (srcRes.rowCount === 0) throw new AppError(404, 'MESSAGE_NOT_FOUND', 'Source message not found');
  const src = srcRes.rows[0];
  if (src.is_restricted || src.is_view_once) {
    throw new AppError(403, 'FORWARD_FORBIDDEN', 'Forwarding is disabled for restricted or view-once messages');
  }

  const createdIds = [];
  for (const convId of targetConversationIds) {
    const member = await query(
      'SELECT 1 FROM conversation_members WHERE conversation_id = $1 AND user_id = $2',
      [convId, req.user.id],
    );
    if (member.rowCount === 0) continue;
    const ins = await query(
      `INSERT INTO messages (conversation_id, sender_id, message_type, body, metadata_json, forwarded_from_message_id)
       VALUES ($1,$2,$3,$4,$5::jsonb,$6) RETURNING id`,
      [convId, req.user.id, src.message_type, src.body, JSON.stringify(src.metadata_json || {}), src.id],
    );
    createdIds.push(ins.rows[0].id);
    getIO()?.to(`conv:${convId}`).emit('message:new', { id: ins.rows[0].id, conversation_id: convId, forwarded: true });
  }
  res.status(201).json({ ok: true, forwardedCount: createdIds.length, messageIds: createdIds });
}));

export default router;
