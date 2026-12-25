import { Router } from 'express';
import { z } from 'zod';
import { query, withTransaction } from '../../database/pool.js';
import { requireAuth } from '../../auth/passport.js';
import { asyncHandler, AppError } from '../../utils/errors.js';
import { assertGroupPermission, recordAudit } from '../../middleware/permissions.js';
import { randomToken } from '../../utils/crypto.js';
import { getIO } from '../../realtime/socketServer.js';

const router = Router();
router.use(requireAuth);

// Create group with owner role & default 26-flag permissions table
router.post('/', asyncHandler(async (req, res) => {
  const body = z.object({
    name: z.string().min(2).max(120),
    description: z.string().max(1000).optional(),
    rules: z.string().max(2000).optional(),
    memberIds: z.array(z.string().uuid()).default([]),
    groupType: z.enum(['STANDARD', 'ANNOUNCEMENT', 'SUBGROUP', 'PRIVATE']).default('STANDARD'),
  }).parse(req.body);

  const created = await withTransaction(async (client) => {
    const convRes = await client.query(
      "INSERT INTO conversations (type, created_by) VALUES ('GROUP', $1) RETURNING id",
      [req.user.id],
    );
    const convId = convRes.rows[0].id;
    const gRes = await client.query(
      `INSERT INTO groups (conversation_id, name, description, rules, group_type, owner_id)
       VALUES ($1, $2, $3, $4, $5, $6) RETURNING *`,
      [convId, body.name, body.description || '', body.rules || '', body.groupType, req.user.id],
    );
    const group = gRes.rows[0];
    await client.query('INSERT INTO group_permissions (group_id) VALUES ($1)', [group.id]);
    await client.query(
      "INSERT INTO group_members (group_id, user_id, role) VALUES ($1, $2, 'OWNER')",
      [group.id, req.user.id],
    );
    await client.query(
      'INSERT INTO conversation_members (conversation_id, user_id) VALUES ($1, $2)',
      [convId, req.user.id],
    );
    for (const uid of new Set(body.memberIds.filter((x) => x !== req.user.id))) {
      await client.query(
        "INSERT INTO group_members (group_id, user_id, role) VALUES ($1, $2, 'MEMBER') ON CONFLICT DO NOTHING",
        [group.id, uid],
      );
      await client.query(
        'INSERT INTO conversation_members (conversation_id, user_id) VALUES ($1, $2) ON CONFLICT DO NOTHING',
        [convId, uid],
      );
    }
    return group;
  });

  await recordAudit(req.user.id, 'GROUP_CREATED', 'GROUP', created.id, { name: created.name }, req.ip);
  res.status(201).json({ ok: true, group: created });
}));

// Get group info + members + permissions
router.get('/:id', asyncHandler(async (req, res) => {
  const gRes = await query('SELECT * FROM groups WHERE id = $1', [req.params.id]);
  if (gRes.rowCount === 0) throw new AppError(404, 'GROUP_NOT_FOUND', 'Group not found');
  const members = await query(
    `SELECT gm.user_id, gm.role, gm.custom_tag, gm.muted_until, gm.warnings_count,
            gm.joined_at, up.display_name, up.avatar_url
     FROM group_members gm
     LEFT JOIN user_profiles up ON up.user_id = gm.user_id
     WHERE gm.group_id = $1 ORDER BY gm.joined_at ASC`,
    [req.params.id],
  );
  const perms = await query('SELECT * FROM group_permissions WHERE group_id = $1', [req.params.id]);
  res.json({ ok: true, group: gRes.rows[0], members: members.rows, permissions: perms.rows[0] || {} });
}));

// Update 26 granular group permissions (server-enforced!)
router.put('/:id/permissions', asyncHandler(async (req, res) => {
  await assertGroupPermission(req.params.id, req.user.id, 'change_permissions');
  const scope = z.enum(['ALL', 'MODERATORS', 'ADMINS', 'OWNER', 'NOBODY']);
  const p = z.object({
    send_messages: scope.optional(),
    send_images: scope.optional(),
    send_videos: scope.optional(),
    send_documents: scope.optional(),
    send_links: scope.optional(),
    send_stickers: scope.optional(),
    send_polls: scope.optional(),
    create_events: scope.optional(),
    pin_messages: scope.optional(),
    delete_others_messages: scope.optional(),
    edit_info: scope.optional(),
    add_members: scope.optional(),
    remove_members: scope.optional(),
    create_invites: scope.optional(),
    approve_join_requests: scope.optional(),
    use_mention_all: scope.optional(),
    share_history_new_members: scope.optional(),
    start_group_calls: scope.optional(),
  }).parse(req.body);

  const keys = Object.keys(p);
  if (keys.length === 0) return res.json({ ok: true });
  const sets = keys.map((k, idx) => `${k} = $${idx + 2}`).join(', ');
  const values = [req.params.id, ...keys.map((k) => p[k])];
  await query(`UPDATE group_permissions SET ${sets}, updated_at = NOW() WHERE group_id = $1`, values);
  await recordAudit(req.user.id, 'GROUP_PERMISSIONS_UPDATED', 'GROUP', req.params.id, p, req.ip);
  getIO()?.emit('group:updated', { groupId: req.params.id, permissionsChanged: true });
  res.json({ ok: true });
}));

// Create invite link
router.post('/:id/invites', asyncHandler(async (req, res) => {
  await assertGroupPermission(req.params.id, req.user.id, 'create_invites');
  const { maxUses, expiresInHours } = z.object({
    maxUses: z.number().int().positive().max(10_000).optional(),
    expiresInHours: z.number().int().positive().max(8760).optional(),
  }).parse(req.body || {});
  const code = `dc-${randomToken(9)}`;
  const expiresAt = expiresInHours ? new Date(Date.now() + expiresInHours * 3_600_000) : null;
  const inv = await query(
    `INSERT INTO group_invites (group_id, code, created_by, max_uses, expires_at)
     VALUES ($1, $2, $3, $4, $5) RETURNING *`,
    [req.params.id, code, req.user.id, maxUses || null, expiresAt],
  );
  res.status(201).json({ ok: true, invite: inv.rows[0] });
}));

// Assign/Update Member Role or Custom Tag
router.patch('/:id/members/:userId/role', asyncHandler(async (req, res) => {
  const { role, customTag } = z.object({
    role: z.enum(['ADMIN', 'MODERATOR', 'MEMBER', 'RESTRICTED']).optional(),
    customTag: z.string().max(40).nullable().optional(),
  }).parse(req.body);

  if (role) {
    await assertGroupPermission(req.params.id, req.user.id, 'assign_admins');
    await query('UPDATE group_members SET role = $3 WHERE group_id = $1 AND user_id = $2', [
      req.params.id, req.params.userId, role,
    ]);
  }
  if (customTag !== undefined) {
    await query('UPDATE group_members SET custom_tag = $3 WHERE group_id = $1 AND user_id = $2', [
      req.params.id, req.params.userId, customTag,
    ]);
  }
  await recordAudit(req.user.id, 'GROUP_MEMBER_UPDATED', 'GROUP', req.params.id, { targetUserId: req.params.userId, role, customTag }, req.ip);
  res.json({ ok: true });
}));

export default router;
