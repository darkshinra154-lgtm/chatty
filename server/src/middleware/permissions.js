import { query } from '../database/pool.js';
import { AppError } from '../utils/errors.js';

const ROLE_RANK = {
  RESTRICTED: 0,
  MEMBER: 1,
  MODERATOR: 2,
  ADMIN: 3,
  OWNER: 4,
};

const PLATFORM_RANK = {
  USER: 0,
  SUPPORT_AGENT: 1,
  PLATFORM_MODERATOR: 2,
  PLATFORM_ADMIN: 3,
  PLATFORM_OWNER: 4,
};

export function requirePlatformRole(minRole) {
  const needed = PLATFORM_RANK[minRole] ?? 99;
  return (req, _res, next) => {
    if (!req.user) return next(new AppError(401, 'UNAUTHORIZED', 'Authentication required'));
    const actual = PLATFORM_RANK[req.user.platform_role] ?? 0;
    if (actual < needed) {
      return next(new AppError(403, 'FORBIDDEN', 'Insufficient platform permissions'));
    }
    return next();
  };
}

/**
 * Evaluates a group permission scope ('ALL', 'MODERATORS', 'ADMINS', 'OWNER', 'NOBODY')
 * against the caller's server-stored role and mute/restrict state.
 */
export function evaluateGroupScope(scope, role, mutedUntil = null) {
  if (mutedUntil && new Date(mutedUntil) > new Date()) return false;
  if (scope === 'NOBODY') return false;
  if (role === 'RESTRICTED' && scope === 'ALL') return false;
  const userRank = ROLE_RANK[role] ?? 0;
  switch (scope) {
    case 'ALL': return userRank >= ROLE_RANK.MEMBER;
    case 'MODERATORS': return userRank >= ROLE_RANK.MODERATOR;
    case 'ADMINS': return userRank >= ROLE_RANK.ADMIN;
    case 'OWNER': return userRank >= ROLE_RANK.OWNER;
    default: return false;
  }
}

export async function assertGroupPermission(groupId, userId, permissionColumn) {
  const ALLOWED_COLUMNS = new Set([
    'send_messages', 'send_images', 'send_videos', 'send_documents', 'send_links',
    'send_stickers', 'send_polls', 'create_events', 'pin_messages',
    'delete_others_messages', 'edit_info', 'change_avatar', 'change_name',
    'change_description', 'add_members', 'remove_members', 'create_invites',
    'share_invite_link', 'approve_join_requests', 'assign_admins', 'remove_admins',
    'change_permissions', 'send_announcements', 'use_mention_all',
    'share_history_new_members', 'start_group_calls',
  ]);
  if (!ALLOWED_COLUMNS.has(permissionColumn)) {
    throw new AppError(400, 'INVALID_PERMISSION', 'Unknown group permission');
  }

  const res = await query(
    `SELECT gm.role, gm.muted_until, gp.${permissionColumn} AS scope, g.is_suspended
     FROM groups g
     JOIN group_members gm ON gm.group_id = g.id AND gm.user_id = $2
     JOIN group_permissions gp ON gp.group_id = g.id
     WHERE g.id = $1`,
    [groupId, userId],
  );
  if (res.rowCount === 0) {
    throw new AppError(403, 'NOT_GROUP_MEMBER', 'You are not a member of this group');
  }
  const row = res.rows[0];
  if (row.is_suspended) {
    throw new AppError(403, 'GROUP_SUSPENDED', 'This group is suspended by platform moderation');
  }
  if (!evaluateGroupScope(row.scope, row.role, row.muted_until)) {
    throw new AppError(403, 'PERMISSION_DENIED', `Action denied by group policy (${permissionColumn})`);
  }
  return row;
}

export async function assertNotBlocked(userA, userB) {
  const res = await query(
    `SELECT 1 FROM blocks
     WHERE (blocker_id = $1 AND blocked_id = $2)
        OR (blocker_id = $2 AND blocked_id = $1)
     LIMIT 1`,
    [userA, userB],
  );
  if (res.rowCount > 0) {
    throw new AppError(403, 'USER_BLOCKED', 'Interaction is blocked between these users');
  }
}

export async function recordAudit(actorId, action, entityType, entityId, details = {}, ip = null) {
  try {
    await query(
      `INSERT INTO audit_logs (actor_id, action, entity_type, entity_id, details_json, ip_address)
       VALUES ($1, $2, $3, $4, $5::jsonb, $6)`,
      [actorId || null, action, entityType || null, entityId ? String(entityId) : null, JSON.stringify(details), ip || null],
    );
  } catch (err) {
    console.warn('[audit] failed to log event:', err.message);
  }
}
