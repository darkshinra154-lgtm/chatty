import { Router } from 'express';
import { z } from 'zod';
import { query } from '../../database/pool.js';
import { requireAuth } from '../../auth/passport.js';
import { asyncHandler, AppError } from '../../utils/errors.js';
import { createSignedMediaToken } from '../../storage/storageAdapter.js';

const router = Router();
router.use(requireAuth);

// --- Business Profile ---
router.get('/business/profile', asyncHandler(async (req, res) => {
  const row = await query('SELECT * FROM business_profiles WHERE user_id = $1', [req.user.id]);
  res.json({ ok: true, profile: row.rows[0] || null });
}));

router.put('/business/profile', asyncHandler(async (req, res) => {
  const b = z.object({
    businessName: z.string().min(2).max(160),
    category: z.string().max(60).default('GENERAL'),
    description: z.string().max(1000).default(''),
    address: z.string().max(255).optional(),
    website: z.string().max(255).optional(),
    email: z.string().email().optional(),
    phoneE164: z.string().max(32).optional(),
    hoursJson: z.record(z.unknown()).optional(),
  }).parse(req.body);

  await query(
    `INSERT INTO business_profiles (user_id, business_name, category, description, address, website, email, phone_e164, hours_json)
     VALUES ($1,$2,$3,$4,$5,$6,$7,$8,$9::jsonb)
     ON CONFLICT (user_id) DO UPDATE SET
       business_name = EXCLUDED.business_name, category = EXCLUDED.category,
       description = EXCLUDED.description, address = EXCLUDED.address,
       website = EXCLUDED.website, email = EXCLUDED.email,
       phone_e164 = EXCLUDED.phone_e164, hours_json = EXCLUDED.hours_json, updated_at = NOW()`,
    [req.user.id, b.businessName, b.category, b.description, b.address || null, b.website || null, b.email || null, b.phoneE164 || null, JSON.stringify(b.hoursJson || {})],
  );
  await query('UPDATE users SET is_business = TRUE WHERE id = $1', [req.user.id]);
  res.json({ ok: true });
}));

// --- Orders ---
router.get('/business/orders', asyncHandler(async (req, res) => {
  const rows = await query(
    'SELECT * FROM orders WHERE business_user_id = $1 OR customer_user_id = $1 ORDER BY created_at DESC LIMIT 100',
    [req.user.id],
  );
  res.json({ ok: true, orders: rows.rows });
}));

router.post('/business/orders', asyncHandler(async (req, res) => {
  const b = z.object({
    businessUserId: z.string().uuid(),
    items: z.array(z.object({ itemId: z.string(), title: z.string(), qty: z.number().int().positive(), priceCents: z.number().int().min(0) })).min(1),
    currency: z.string().max(8).default('USD'),
    notes: z.string().max(500).optional(),
  }).parse(req.body);

  const totalCents = b.items.reduce((sum, i) => sum + i.qty * i.priceCents, 0);
  const ins = await query(
    `INSERT INTO orders (business_user_id, customer_user_id, items_json, total_cents, currency, notes)
     VALUES ($1,$2,$3::jsonb,$4,$5,$6) RETURNING *`,
    [b.businessUserId, req.user.id, JSON.stringify(b.items), totalCents, b.currency, b.notes || null],
  );
  res.status(201).json({ ok: true, order: ins.rows[0] });
}));

// --- Quick Replies, Labels & Broadcasts ---
router.post('/business/quick-replies', asyncHandler(async (req, res) => {
  const b = z.object({ shortcut: z.string().min(1).max(40), category: z.string().max(40).default('GENERAL'), content: z.string().min(1).max(2000) }).parse(req.body);
  const sc = b.shortcut.startsWith('/') ? b.shortcut : `/${b.shortcut}`;
  const ins = await query(
    `INSERT INTO quick_replies (user_id, shortcut, category, content) VALUES ($1,$2,$3,$4)
     ON CONFLICT (user_id, shortcut) DO UPDATE SET content = EXCLUDED.content, category = EXCLUDED.category
     RETURNING *`,
    [req.user.id, sc, b.category, b.content],
  );
  res.status(201).json({ ok: true, quickReply: ins.rows[0] });
}));

router.get('/business/labels', asyncHandler(async (req, res) => {
  const rows = await query('SELECT * FROM labels WHERE user_id = $1 ORDER BY name ASC', [req.user.id]);
  res.json({ ok: true, labels: rows.rows });
}));

router.post('/business/labels', asyncHandler(async (req, res) => {
  const b = z.object({ name: z.string().min(1).max(40), color: z.string().max(16).default('#00B8A9') }).parse(req.body);
  const ins = await query('INSERT INTO labels (user_id, name, color) VALUES ($1,$2,$3) RETURNING *', [req.user.id, b.name, b.color]);
  res.status(201).json({ ok: true, label: ins.rows[0] });
}));

router.post('/business/broadcasts', asyncHandler(async (req, res) => {
  const b = z.object({ title: z.string().min(2).max(120), body: z.string().min(1).max(4000), recipientCount: z.number().int().min(0).default(0) }).parse(req.body);
  const ins = await query(
    'INSERT INTO broadcasts (business_user_id, title, body, recipient_count) VALUES ($1,$2,$3,$4) RETURNING *',
    [req.user.id, b.title, b.body, b.recipientCount],
  );
  res.status(201).json({ ok: true, broadcast: ins.rows[0] });
}));

// --- Notifications & Zero-FCM UnifiedPush Registration ---
router.get('/notifications', asyncHandler(async (req, res) => {
  const rows = await query('SELECT * FROM notifications WHERE user_id = $1 ORDER BY created_at DESC LIMIT 60', [req.user.id]);
  res.json({ ok: true, notifications: rows.rows });
}));

router.post('/notifications/push-endpoint', asyncHandler(async (req, res) => {
  const b = z.object({ deviceId: z.string().uuid(), provider: z.enum(['UNIFIED_PUSH', 'WEBSOCKET', 'NONE']), endpoint: z.string().max(500).optional() }).parse(req.body);
  await query(
    'UPDATE user_devices SET push_provider = $2, push_endpoint = $3 WHERE id = $1 AND user_id = $4',
    [b.deviceId, b.provider, b.endpoint || null, req.user.id],
  );
  res.json({ ok: true });
}));

// --- Storage Summary & Signed Media URL ---
router.get('/storage/summary', asyncHandler(async (req, res) => {
  const stats = await query(
    `SELECT COUNT(*)::int AS files_count, COALESCE(SUM(size_bytes), 0)::bigint AS total_bytes
     FROM media_files WHERE owner_id = $1`,
    [req.user.id],
  );
  res.json({ ok: true, storage: stats.rows[0] });
}));

router.get('/media/:id/signed-url', asyncHandler(async (req, res) => {
  const row = await query('SELECT id, owner_id FROM media_files WHERE id = $1', [req.params.id]);
  if (row.rowCount === 0) throw new AppError(404, 'MEDIA_NOT_FOUND', 'File not found');
  const token = createSignedMediaToken(req.params.id, req.user.id, 900);
  res.json({ ok: true, token, expiresInSeconds: 900 });
}));

export default router;
