import { Router } from 'express';
import { z } from 'zod';
import { query } from '../../database/pool.js';
import { requireAuth } from '../../auth/passport.js';
import { requirePlatformRole, recordAudit } from '../../middleware/permissions.js';
import { toPublicProviderDescriptor, validateProviderConfig } from '../../auth/strategyRegistry.js';
import { asyncHandler, AppError } from '../../utils/errors.js';

const router = Router();
router.use(requireAuth, requirePlatformRole('SUPPORT_AGENT'));

router.get('/overview', asyncHandler(async (_req, res) => {
  const stats = await query(`
    SELECT
      (SELECT COUNT(*)::int FROM users) AS total_users,
      (SELECT COUNT(*)::int FROM users WHERE account_status = 'ACTIVE') AS active_users,
      (SELECT COUNT(*)::int FROM conversations) AS total_conversations,
      (SELECT COUNT(*)::int FROM messages) AS total_messages,
      (SELECT COUNT(*)::int FROM groups) AS total_groups,
      (SELECT COUNT(*)::int FROM communities) AS total_communities,
      (SELECT COUNT(*)::int FROM channels) AS total_channels,
      (SELECT COUNT(*)::int FROM calls) AS total_calls,
      (SELECT COUNT(*)::int FROM reports WHERE status = 'OPEN') AS open_reports
  `);
  res.json({ ok: true, stats: stats.rows[0] });
}));

router.get('/users', asyncHandler(async (req, res) => {
  const q = String(req.query.q || '').trim().toLowerCase();
  const rows = await query(
    `SELECT u.id, u.email, u.username, u.platform_role, u.account_status,
            u.is_verified_badge, u.is_business, u.created_at, up.display_name
     FROM users u
     LEFT JOIN user_profiles up ON up.user_id = u.id
     WHERE ($1 = '' OR LOWER(COALESCE(u.email,'')) LIKE '%' || $1 || '%'
            OR LOWER(COALESCE(u.username,'')) LIKE '%' || $1 || '%'
            OR LOWER(COALESCE(up.display_name,'')) LIKE '%' || $1 || '%')
     ORDER BY u.created_at DESC LIMIT 100`,
    [q],
  );
  res.json({ ok: true, users: rows.rows });
}));

router.patch('/users/:id', requirePlatformRole('PLATFORM_ADMIN'), asyncHandler(async (req, res) => {
  const { accountStatus, isVerifiedBadge } = z.object({
    accountStatus: z.enum(['ACTIVE', 'SUSPENDED', 'BANNED', 'DEACTIVATED']).optional(),
    isVerifiedBadge: z.boolean().optional(),
  }).parse(req.body);

  await query(
    `UPDATE users
     SET account_status = COALESCE($2, account_status),
         is_verified_badge = COALESCE($3, is_verified_badge),
         updated_at = NOW()
     WHERE id = $1`,
    [req.params.id, accountStatus ?? null, isVerifiedBadge ?? null],
  );
  await recordAudit(req.user.id, 'ADMIN_USER_UPDATE', 'USER', req.params.id, { accountStatus, isVerifiedBadge }, req.ip);
  res.json({ ok: true });
}));

router.get('/reports', asyncHandler(async (_req, res) => {
  const rows = await query('SELECT * FROM reports ORDER BY created_at DESC LIMIT 100');
  res.json({ ok: true, reports: rows.rows });
}));

router.patch('/reports/:id', requirePlatformRole('PLATFORM_MODERATOR'), asyncHandler(async (req, res) => {
  const { status, resolutionNote } = z.object({
    status: z.enum(['OPEN', 'IN_REVIEW', 'RESOLVED', 'DISMISSED']),
    resolutionNote: z.string().max(1000).optional(),
  }).parse(req.body);

  await query(
    `UPDATE reports
     SET status = $2, resolution_note = COALESCE($3, resolution_note),
         assigned_to = $4, resolved_at = CASE WHEN $2 IN ('RESOLVED','DISMISSED') THEN NOW() ELSE NULL END
     WHERE id = $1`,
    [req.params.id, status, resolutionNote ?? null, req.user.id],
  );
  await recordAudit(req.user.id, 'ADMIN_REPORT_UPDATED', 'REPORT', req.params.id, { status }, req.ip);
  res.json({ ok: true });
}));

// Owner Auth Provider Management
router.get('/providers', requirePlatformRole('PLATFORM_ADMIN'), asyncHandler(async (_req, res) => {
  const rows = await query('SELECT * FROM auth_providers ORDER BY id');
  res.json({ ok: true, providers: rows.rows.map(toPublicProviderDescriptor) });
}));

router.put('/providers/:id', requirePlatformRole('PLATFORM_OWNER'), asyncHandler(async (req, res) => {
  const { enabled, config } = z.object({
    enabled: z.boolean(),
    config: z.record(z.unknown()).default({}),
  }).parse(req.body);

  if (enabled && req.params.id !== 'local') {
    const check = validateProviderConfig(req.params.id, config);
    if (!check.valid) {
      throw new AppError(400, 'INCOMPLETE_PROVIDER_CONFIG', `Cannot enable ${req.params.id}: missing ${check.missing.join(', ')}`, check.missing);
    }
  }
  await query(
    `UPDATE auth_providers
     SET enabled = $2, config_json = $3::jsonb,
         status = CASE WHEN $2 THEN 'ACTIVE' ELSE 'DISABLED' END,
         updated_at = NOW()
     WHERE id = $1`,
    [req.params.id, enabled, JSON.stringify(config)],
  );
  await recordAudit(req.user.id, 'OWNER_PROVIDER_UPDATED', 'AUTH_PROVIDER', req.params.id, { enabled }, req.ip);
  res.json({ ok: true });
}));

router.get('/audit-logs', requirePlatformRole('PLATFORM_ADMIN'), asyncHandler(async (_req, res) => {
  const rows = await query('SELECT * FROM audit_logs ORDER BY created_at DESC LIMIT 200');
  res.json({ ok: true, logs: rows.rows });
}));

export default router;
