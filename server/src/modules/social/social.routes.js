import { Router } from 'express';
import { z } from 'zod';
import { query } from '../../database/pool.js';
import { requireAuth } from '../../auth/passport.js';
import { asyncHandler, AppError } from '../../utils/errors.js';
import { randomToken } from '../../utils/crypto.js';
import { getIO } from '../../realtime/socketServer.js';

const router = Router();
router.use(requireAuth);

// --- Polls ---
router.post('/polls', asyncHandler(async (req, res) => {
  const b = z.object({
    conversationId: z.string().uuid(),
    question: z.string().min(2).max(300),
    options: z.array(z.string().min(1).max(120)).min(2).max(12),
    allowMultiple: z.boolean().default(false),
    isAnonymous: z.boolean().default(false),
    expiresInHours: z.number().int().positive().max(720).optional(),
  }).parse(req.body);

  const expiresAt = b.expiresInHours ? new Date(Date.now() + b.expiresInHours * 3_600_000) : null;
  const ins = await query(
    `INSERT INTO group_polls (conversation_id, creator_id, question, options_json, allow_multiple, max_choices, is_anonymous, expires_at)
     VALUES ($1,$2,$3,$4::jsonb,$5,$6,$7,$8) RETURNING *`,
    [b.conversationId, req.user.id, b.question, JSON.stringify(b.options), b.allowMultiple, b.allowMultiple ? b.options.length : 1, b.isAnonymous, expiresAt],
  );
  getIO()?.to(`conv:${b.conversationId}`).emit('poll:created', ins.rows[0]);
  res.status(201).json({ ok: true, poll: ins.rows[0] });
}));

router.post('/polls/:pollId/vote', asyncHandler(async (req, res) => {
  const { optionIndices } = z.object({ optionIndices: z.array(z.number().int().min(0)).min(1) }).parse(req.body);
  const pRes = await query('SELECT * FROM group_polls WHERE id = $1', [req.params.pollId]);
  if (pRes.rowCount === 0) throw new AppError(404, 'POLL_NOT_FOUND', 'Poll not found');
  const poll = pRes.rows[0];
  if (poll.closed_at || (poll.expires_at && new Date(poll.expires_at) < new Date())) {
    throw new AppError(400, 'POLL_CLOSED', 'This poll is closed');
  }
  if (!poll.allow_multiple && optionIndices.length > 1) {
    throw new AppError(400, 'SINGLE_CHOICE', 'Only one choice allowed');
  }

  await query('DELETE FROM group_poll_votes WHERE poll_id = $1 AND user_id = $2', [poll.id, req.user.id]);
  for (const idx of optionIndices) {
    await query('INSERT INTO group_poll_votes (poll_id, user_id, option_index) VALUES ($1,$2,$3) ON CONFLICT DO NOTHING', [
      poll.id, req.user.id, idx,
    ]);
  }
  const counts = await query(
    'SELECT option_index, COUNT(*)::int AS votes FROM group_poll_votes WHERE poll_id = $1 GROUP BY option_index',
    [poll.id],
  );
  getIO()?.to(`conv:${poll.conversation_id}`).emit('poll:updated', { pollId: poll.id, counts: counts.rows });
  res.json({ ok: true, counts: counts.rows });
}));

// --- Events ---
router.get('/events', asyncHandler(async (_req, res) => {
  const rows = await query('SELECT * FROM events WHERE is_cancelled = FALSE ORDER BY starts_at ASC LIMIT 100');
  res.json({ ok: true, events: rows.rows });
}));

router.post('/events', asyncHandler(async (req, res) => {
  const b = z.object({
    groupId: z.string().uuid().optional(),
    title: z.string().min(2).max(160),
    description: z.string().max(1500).default(''),
    startsAt: z.string().datetime(),
    timezone: z.string().max(64).default('UTC'),
    locationText: z.string().max(255).optional(),
    meetingLink: z.string().max(500).optional(),
    allowPlusOne: z.boolean().default(false),
  }).parse(req.body);

  const ins = await query(
    `INSERT INTO events (group_id, creator_id, title, description, starts_at, timezone, location_text, meeting_link, allow_plus_one)
     VALUES ($1,$2,$3,$4,$5,$6,$7,$8,$9) RETURNING *`,
    [b.groupId || null, req.user.id, b.title, b.description, b.startsAt, b.timezone, b.locationText || null, b.meetingLink || null, b.allowPlusOne],
  );
  res.status(201).json({ ok: true, event: ins.rows[0] });
}));

router.post('/events/:eventId/rsvp', asyncHandler(async (req, res) => {
  const b = z.object({
    response: z.enum(['GOING', 'MAYBE', 'DECLINED']),
    plusOneCount: z.number().int().min(0).max(5).default(0),
    reminderMinutes: z.number().int().min(0).max(10080).optional(),
  }).parse(req.body);

  await query(
    `INSERT INTO event_rsvps (event_id, user_id, response, plus_one_count, reminder_minutes)
     VALUES ($1,$2,$3,$4,$5)
     ON CONFLICT (event_id, user_id) DO UPDATE SET
       response = EXCLUDED.response, plus_one_count = EXCLUDED.plus_one_count,
       reminder_minutes = EXCLUDED.reminder_minutes, updated_at = NOW()`,
    [req.params.eventId, req.user.id, b.response, b.plusOneCount, b.reminderMinutes ?? null],
  );
  res.json({ ok: true });
}));

// --- Channel Follow / Posts / Analytics ---
router.post('/channels/:id/follow', asyncHandler(async (req, res) => {
  const existing = await query('SELECT 1 FROM channel_followers WHERE channel_id = $1 AND user_id = $2', [req.params.id, req.user.id]);
  if (existing.rowCount > 0) {
    await query('DELETE FROM channel_followers WHERE channel_id = $1 AND user_id = $2', [req.params.id, req.user.id]);
    await query('UPDATE channels SET followers_count = GREATEST(followers_count - 1, 0) WHERE id = $1', [req.params.id]);
    return res.json({ ok: true, following: false });
  }
  await query('INSERT INTO channel_followers (channel_id, user_id) VALUES ($1,$2)', [req.params.id, req.user.id]);
  await query('UPDATE channels SET followers_count = followers_count + 1 WHERE id = $1', [req.params.id]);
  return res.json({ ok: true, following: true });
}));

router.post('/channels/:id/posts', asyncHandler(async (req, res) => {
  const b = z.object({ body: z.string().min(1).max(5000), postType: z.string().default('TEXT') }).parse(req.body);
  const authz = await query('SELECT 1 FROM channels WHERE id = $1 AND owner_id = $2 UNION SELECT 1 FROM channel_admins WHERE channel_id = $1 AND user_id = $2', [req.params.id, req.user.id]);
  if (authz.rowCount === 0) throw new AppError(403, 'FORBIDDEN', 'Only channel admins can post');
  const ins = await query('INSERT INTO channel_posts (channel_id, author_id, post_type, body) VALUES ($1,$2,$3,$4) RETURNING *', [req.params.id, req.user.id, b.postType, b.body]);
  getIO()?.emit('channel:post_new', ins.rows[0]);
  res.status(201).json({ ok: true, post: ins.rows[0] });
}));

router.get('/channels/:id/analytics', asyncHandler(async (req, res) => {
  const stats = await query(
    `SELECT c.followers_count,
            (SELECT COUNT(*)::int FROM channel_posts WHERE channel_id = c.id) AS posts_count,
            (SELECT COALESCE(SUM(views_count), 0)::bigint FROM channel_posts WHERE channel_id = c.id) AS total_views
     FROM channels c WHERE c.id = $1`,
    [req.params.id],
  );
  if (stats.rowCount === 0) throw new AppError(404, 'CHANNEL_NOT_FOUND', 'Channel not found');
  res.json({ ok: true, analytics: stats.rows[0] });
}));

// --- Status Views / Reactions / Delete ---
router.post('/statuses/:id/view', asyncHandler(async (req, res) => {
  await query('INSERT INTO status_views (status_id, viewer_id) VALUES ($1,$2) ON CONFLICT DO NOTHING', [req.params.id, req.user.id]);
  res.json({ ok: true });
}));

router.post('/statuses/:id/react', asyncHandler(async (req, res) => {
  const { emoji } = z.object({ emoji: z.string().min(1).max(16) }).parse(req.body);
  await query(
    `INSERT INTO status_reactions (status_id, user_id, emoji) VALUES ($1,$2,$3)
     ON CONFLICT (status_id, user_id) DO UPDATE SET emoji = EXCLUDED.emoji`,
    [req.params.id, req.user.id, emoji],
  );
  res.json({ ok: true });
}));

router.delete('/statuses/:id', asyncHandler(async (req, res) => {
  await query('DELETE FROM statuses WHERE id = $1 AND user_id = $2', [req.params.id, req.user.id]);
  res.json({ ok: true });
}));

// --- Calls Create & Shareable Call Links ---
router.post('/calls', asyncHandler(async (req, res) => {
  const b = z.object({
    conversationId: z.string().uuid().optional(),
    callType: z.enum(['AUDIO', 'VIDEO']),
    isGroup: z.boolean().default(false),
  }).parse(req.body);
  const ins = await query(
    'INSERT INTO calls (conversation_id, caller_id, call_type, is_group, started_at) VALUES ($1,$2,$3,$4,NOW()) RETURNING *',
    [b.conversationId || null, req.user.id, b.callType, b.isGroup],
  );
  res.status(201).json({ ok: true, call: ins.rows[0] });
}));

router.post('/calls/links', asyncHandler(async (req, res) => {
  const b = z.object({
    callType: z.enum(['AUDIO', 'VIDEO']).default('VIDEO'),
    requireApproval: z.boolean().default(true),
    allowGuests: z.boolean().default(true),
  }).parse(req.body || {});
  const code = `call-${randomToken(8)}`;
  const ins = await query(
    `INSERT INTO call_links (code, creator_id, call_type, require_approval, allow_guests, expires_at)
     VALUES ($1,$2,$3,$4,$5, NOW() + INTERVAL '7 days') RETURNING *`,
    [code, req.user.id, b.callType, b.requireApproval, b.allowGuests],
  );
  res.status(201).json({ ok: true, callLink: ins.rows[0] });
}));

export default router;
