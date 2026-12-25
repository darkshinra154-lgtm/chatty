import { Router } from 'express';
import { z } from 'zod';
import { query } from '../../database/pool.js';
import { requireAuth } from '../../auth/passport.js';
import { asyncHandler, AppError } from '../../utils/errors.js';
import { env } from '../../config/env.js';

const router = Router();
router.use(requireAuth);

// Contacts, Blocks, Privacy & Profile
router.get('/users/me', asyncHandler(async (req, res) => {
  const u = await query(
    `SELECT u.id, u.email, u.email_verified, u.phone_e164, u.phone_verified, u.username,
            u.platform_role, u.is_business, u.is_verified_badge, u.two_factor_enabled,
            p.display_name, p.about, p.avatar_url, p.cover_url, p.availability_status, p.links_json
     FROM users u LEFT JOIN user_profiles p ON p.user_id = u.id WHERE u.id = $1`,
    [req.user.id],
  );
  res.json({ ok: true, user: u.rows[0] });
}));

router.get('/users/me/export', asyncHandler(async (req, res) => {
  const profile = await query('SELECT * FROM user_profiles WHERE user_id = $1', [req.user.id]);
  const contacts = await query('SELECT * FROM contacts WHERE owner_id = $1', [req.user.id]);
  const settings = await query('SELECT * FROM user_settings WHERE user_id = $1', [req.user.id]);
  const privacy = await query('SELECT * FROM privacy_settings WHERE user_id = $1', [req.user.id]);
  res.json({
    ok: true,
    exportedAt: new Date().toISOString(),
    data: {
      profile: profile.rows[0] || null,
      contacts: contacts.rows,
      settings: settings.rows[0] || null,
      privacy: privacy.rows[0] || null,
    },
  });
}));

// Communities
router.get('/communities', asyncHandler(async (_req, res) => {
  const rows = await query('SELECT * FROM communities WHERE is_suspended = FALSE ORDER BY created_at DESC LIMIT 50');
  res.json({ ok: true, communities: rows.rows });
}));

router.post('/communities', asyncHandler(async (req, res) => {
  const body = z.object({
    name: z.string().min(2).max(120),
    description: z.string().max(1000).optional(),
    isDiscoverable: z.boolean().default(true),
  }).parse(req.body);
  const ins = await query(
    'INSERT INTO communities (name, description, owner_id, is_discoverable) VALUES ($1,$2,$3,$4) RETURNING *',
    [body.name, body.description || '', req.user.id, body.isDiscoverable],
  );
  res.status(201).json({ ok: true, community: ins.rows[0] });
}));

// Channels (follower phone numbers are NEVER returned)
router.get('/channels', asyncHandler(async (_req, res) => {
  const rows = await query(
    'SELECT id, name, slug, description, category, is_public, is_verified, followers_count, created_at FROM channels WHERE is_suspended = FALSE AND is_discoverable = TRUE ORDER BY followers_count DESC LIMIT 50',
  );
  res.json({ ok: true, channels: rows.rows });
}));

router.post('/channels', asyncHandler(async (req, res) => {
  const body = z.object({
    name: z.string().min(2).max(120),
    slug: z.string().regex(/^[a-z0-9_-]{3,60}$/).optional(),
    description: z.string().max(1000).optional(),
    category: z.string().max(40).default('NEWS'),
    isPublic: z.boolean().default(true),
  }).parse(req.body);
  const ins = await query(
    'INSERT INTO channels (name, slug, description, category, is_public, owner_id) VALUES ($1,$2,$3,$4,$5,$6) RETURNING *',
    [body.name, body.slug || null, body.description || '', body.category, body.isPublic, req.user.id],
  );
  res.status(201).json({ ok: true, channel: ins.rows[0] });
}));

// Statuses (24h expiring)
router.get('/statuses', asyncHandler(async (_req, res) => {
  const rows = await query(
    `SELECT s.*, up.display_name, up.avatar_url
     FROM statuses s LEFT JOIN user_profiles up ON up.user_id = s.user_id
     WHERE s.expires_at > NOW() ORDER BY s.created_at DESC LIMIT 100`,
  );
  res.json({ ok: true, statuses: rows.rows });
}));

router.post('/statuses', asyncHandler(async (req, res) => {
  const body = z.object({
    statusType: z.enum(['TEXT', 'IMAGE', 'VIDEO', 'GIF', 'AUDIO', 'LINK']).default('TEXT'),
    body: z.string().max(700).optional(),
    bgColor: z.string().max(16).optional(),
    audience: z.enum(['CONTACTS', 'EXCEPT', 'ONLY']).default('CONTACTS'),
  }).parse(req.body);
  const ins = await query(
    `INSERT INTO statuses (user_id, status_type, body, bg_color, audience, expires_at)
     VALUES ($1,$2,$3,$4,$5, NOW() + INTERVAL '24 hours') RETURNING *`,
    [req.user.id, body.statusType, body.body || '', body.bgColor || '#0D2537', body.audience],
  );
  res.status(201).json({ ok: true, status: ins.rows[0] });
}));

// Calls ICE / STUN / TURN config + Call Logs
router.get('/calls/ice-config', (_req, res) => {
  const iceServers = env.stunUrls.map((urls) => ({ urls }));
  if (env.turnUrls.length > 0 && env.turnUsername && env.turnCredential) {
    iceServers.push({ urls: env.turnUrls, username: env.turnUsername, credential: env.turnCredential });
  }
  res.json({ ok: true, iceServers });
});

router.get('/calls', asyncHandler(async (req, res) => {
  const rows = await query(
    `SELECT * FROM calls WHERE caller_id = $1 ORDER BY created_at DESC LIMIT 50`,
    [req.user.id],
  );
  res.json({ ok: true, calls: rows.rows });
}));

// Reports
router.post('/reports', asyncHandler(async (req, res) => {
  const body = z.object({
    targetType: z.enum(['USER', 'GROUP', 'COMMUNITY', 'CHANNEL', 'MESSAGE', 'STATUS', 'LINK']),
    targetId: z.string().uuid(),
    reason: z.string().min(3).max(80),
    details: z.string().max(1000).optional(),
  }).parse(req.body);
  const ins = await query(
    `INSERT INTO reports (reporter_id, target_type, target_id, reason, details)
     VALUES ($1,$2,$3,$4,$5) RETURNING id, status, created_at`,
    [req.user.id, body.targetType, body.targetId, body.reason, body.details || null],
  );
  res.status(201).json({ ok: true, report: ins.rows[0] });
}));

// Business Catalog & Quick Replies
router.get('/business/catalog', asyncHandler(async (req, res) => {
  const rows = await query('SELECT * FROM catalog_items WHERE business_user_id = $1 ORDER BY created_at DESC', [req.user.id]);
  res.json({ ok: true, items: rows.rows });
}));

router.post('/business/catalog', asyncHandler(async (req, res) => {
  const body = z.object({
    title: z.string().min(2).max(160),
    description: z.string().max(1000).default(''),
    sku: z.string().max(64).optional(),
    collection: z.string().max(80).default('General'),
    priceCents: z.number().int().min(0),
    currency: z.string().max(8).default('USD'),
  }).parse(req.body);
  const ins = await query(
    `INSERT INTO catalog_items (business_user_id, title, description, sku, collection, price_cents, currency)
     VALUES ($1,$2,$3,$4,$5,$6,$7) RETURNING *`,
    [req.user.id, body.title, body.description, body.sku || null, body.collection, body.priceCents, body.currency],
  );
  res.status(201).json({ ok: true, item: ins.rows[0] });
}));

router.get('/business/quick-replies', asyncHandler(async (req, res) => {
  const rows = await query('SELECT * FROM quick_replies WHERE user_id = $1 ORDER BY shortcut ASC', [req.user.id]);
  res.json({ ok: true, quickReplies: rows.rows });
}));

// Search across conversations/messages
router.get('/search', asyncHandler(async (req, res) => {
  const q = String(req.query.q || '').trim();
  if (!q) return res.json({ ok: true, messages: [] });
  if (q.length < 2) throw new AppError(400, 'QUERY_TOO_SHORT', 'Search query must be at least 2 characters');
  const rows = await query(
    `SELECT m.id, m.conversation_id, m.body, m.message_type, m.created_at
     FROM messages m
     JOIN conversation_members cm ON cm.conversation_id = m.conversation_id AND cm.user_id = $1
     WHERE m.deleted_for_everyone_at IS NULL AND m.body ILIKE '%' || $2 || '%'
     ORDER BY m.created_at DESC LIMIT 40`,
    [req.user.id, q],
  );
  res.json({ ok: true, messages: rows.rows });
}));

export default router;
