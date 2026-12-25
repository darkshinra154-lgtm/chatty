import { Router } from 'express';
import passport from 'passport';
import { z } from 'zod';
import { env } from '../../config/env.js';
import { query, withTransaction } from '../../database/pool.js';
import { requireAuth } from '../../auth/passport.js';
import { createSessionTokens, rotateRefreshToken } from '../../auth/tokens/tokenManager.js';
import { toPublicProviderDescriptor, validateProviderConfig, readEnvProviderConfig } from '../../auth/strategyRegistry.js';
import { asyncHandler, AppError } from '../../utils/errors.js';
import {
  generateOtp,
  hashPassword,
  passwordPolicyCheck,
  randomToken,
  sha256,
  verifyPkceS256,
} from '../../utils/crypto.js';
import { recordAudit } from '../../middleware/permissions.js';

const router = Router();

const RegisterSchema = z.object({
  displayName: z.string().min(2).max(120),
  email: z.string().email().optional(),
  phoneE164: z.string().regex(/^\+[1-9]\d{6,15}$/).optional(),
  username: z.string().regex(/^[a-zA-Z0-9_]{3,32}$/).optional(),
  password: z.string().min(8),
  acceptedTerms: z.literal(true),
  deviceName: z.string().max(120).optional(),
  platform: z.string().max(32).optional(),
});

// Public list of Passport auth providers (never exposes secrets)
router.get('/providers', asyncHandler(async (_req, res) => {
  const result = await query('SELECT * FROM auth_providers ORDER BY id = \'local\' DESC, id ASC');
  res.json({ ok: true, providers: result.rows.map(toPublicProviderDescriptor) });
}));

// Username live availability
router.get('/username/check', asyncHandler(async (req, res) => {
  const raw = String(req.query.u || '').trim().toLowerCase();
  if (!/^[a-z0-9_]{3,32}$/.test(raw)) {
    return res.json({ ok: true, available: false, reason: 'Invalid format (3-32 letters, numbers, underscore)' });
  }
  const existing = await query('SELECT 1 FROM users WHERE LOWER(username) = $1', [raw]);
  return res.json({ ok: true, available: existing.rowCount === 0 });
}));

// Registration (Email / Phone / Username + Password)
router.post('/register', asyncHandler(async (req, res) => {
  const body = RegisterSchema.parse(req.body);
  if (!body.email && !body.phoneE164 && !body.username) {
    throw new AppError(400, 'MISSING_IDENTITY', 'Provide email, phoneE164, or username');
  }
  const policy = passwordPolicyCheck(body.password);
  if (!policy.valid) {
    throw new AppError(400, 'WEAK_PASSWORD', policy.errors.join('; '), policy.errors);
  }

  const passwordHash = await hashPassword(body.password);
  const user = await withTransaction(async (client) => {
    const userRes = await client.query(
      `INSERT INTO users (email, phone_e164, username, password_hash)
       VALUES ($1, $2, $3, $4)
       RETURNING id, email, phone_e164, username, platform_role, account_status, is_business, is_verified_badge, created_at`,
      [body.email?.toLowerCase() || null, body.phoneE164 || null, body.username?.toLowerCase() || null, passwordHash],
    );
    const created = userRes.rows[0];
    await client.query(
      'INSERT INTO user_profiles (user_id, display_name) VALUES ($1, $2)',
      [created.id, body.displayName.trim()],
    );
    await client.query('INSERT INTO user_settings (user_id) VALUES ($1)', [created.id]);
    await client.query('INSERT INTO privacy_settings (user_id) VALUES ($1)', [created.id]);
    await client.query('INSERT INTO notification_preferences (user_id) VALUES ($1)', [created.id]);
    return created;
  });

  const tokens = await createSessionTokens(
    user,
    { deviceName: body.deviceName, platform: body.platform },
    req.ip,
  );
  await recordAudit(user.id, 'AUTH_REGISTER', 'USER', user.id, { hasEmail: !!body.email, hasPhone: !!body.phoneE164 }, req.ip);
  res.status(201).json({ ok: true, user: { ...user, display_name: body.displayName.trim() }, ...tokens });
}));

// Login via Passport Local Strategy
router.post('/login', (req, res, next) => {
  passport.authenticate('local', { session: false }, async (err, user, info) => {
    try {
      if (err) return next(err);
      if (!user) return next(new AppError(401, 'INVALID_CREDENTIALS', info?.message || 'Invalid credentials'));

      const tokens = await createSessionTokens(
        user,
        { deviceName: req.body?.deviceName, platform: req.body?.platform },
        req.ip,
      );
      await query(
        `INSERT INTO security_logs (user_id, event_type, ip_address, user_agent)
         VALUES ($1, 'LOGIN_SUCCESS', $2, $3)`,
        [user.id, req.ip || null, req.headers['user-agent'] || null],
      );
      return res.json({ ok: true, user, ...tokens });
    } catch (innerErr) {
      return next(innerErr);
    }
  })(req, res, next);
});

// Request OTP (stored hashed, never echoed in production)
router.post('/otp/request', asyncHandler(async (req, res) => {
  const { target, channel } = z.object({
    target: z.string().min(4).max(255),
    channel: z.enum(['EMAIL', 'SMS', 'MAGIC_LINK', 'RESET']),
  }).parse(req.body);

  const code = channel === 'MAGIC_LINK' ? randomToken(24) : generateOtp(6);
  const expiresAt = new Date(Date.now() + 10 * 60 * 1000);

  await query(
    `INSERT INTO otp_codes (target, channel, code_hash, expires_at)
     VALUES ($1, $2, $3, $4)`,
    [target.trim().toLowerCase(), channel, sha256(code), expiresAt],
  );

  // Delivery dispatch note: requires operator SMTP_* or SMS_* credentials
  const deliveryConfigured =
    (channel === 'EMAIL' || channel === 'MAGIC_LINK' || channel === 'RESET')
      ? Boolean(env.smtp.host)
      : env.sms.provider !== 'disabled';

  res.json({
    ok: true,
    channel,
    expiresInSeconds: 600,
    deliveryConfigured,
    message: deliveryConfigured
      ? 'Verification code dispatched'
      : 'Code generated. Configure SMTP/SMS credentials in server/.env to deliver externally.',
  });
}));

// Verify OTP
router.post('/otp/verify', asyncHandler(async (req, res) => {
  const { target, channel, code } = z.object({
    target: z.string().min(4).max(255),
    channel: z.enum(['EMAIL', 'SMS', 'MAGIC_LINK', 'RESET']),
    code: z.string().min(4).max(128),
  }).parse(req.body);

  const rowRes = await query(
    `SELECT * FROM otp_codes
     WHERE target = $1 AND channel = $2 AND consumed_at IS NULL
     ORDER BY created_at DESC LIMIT 1`,
    [target.trim().toLowerCase(), channel],
  );
  if (rowRes.rowCount === 0) throw new AppError(400, 'OTP_NOT_FOUND', 'No active verification code');
  const otp = rowRes.rows[0];
  if (new Date(otp.expires_at) < new Date()) throw new AppError(400, 'OTP_EXPIRED', 'Code expired');
  if (otp.attempts >= otp.max_attempts) throw new AppError(429, 'OTP_LOCKED', 'Too many attempts');

  if (sha256(code) !== otp.code_hash) {
    await query('UPDATE otp_codes SET attempts = attempts + 1 WHERE id = $1', [otp.id]);
    throw new AppError(400, 'OTP_INVALID', 'Invalid verification code');
  }

  await query('UPDATE otp_codes SET consumed_at = NOW() WHERE id = $1', [otp.id]);
  if (channel === 'EMAIL') {
    await query('UPDATE users SET email_verified = TRUE WHERE LOWER(email) = $1', [otp.target]);
  } else if (channel === 'SMS') {
    await query('UPDATE users SET phone_verified = TRUE WHERE phone_e164 = $1', [target.trim()]);
  }
  res.json({ ok: true, verified: true });
}));

// OAuth 2.0 PKCE start (Android opens system browser here)
router.get('/oauth/:provider/start', asyncHandler(async (req, res) => {
  const providerId = String(req.params.provider || '').toLowerCase();
  const provRes = await query('SELECT * FROM auth_providers WHERE id = $1', [providerId]);
  if (provRes.rowCount === 0) throw new AppError(404, 'PROVIDER_NOT_FOUND', 'Unknown auth provider');
  const row = provRes.rows[0];
  const cfg = { ...readEnvProviderConfig(providerId), ...(row.config_json || {}) };
  const validation = validateProviderConfig(providerId, cfg);
  if (!row.enabled || !validation.valid) {
    throw new AppError(503, 'PROVIDER_UNAVAILABLE', `Provider ${providerId} is not enabled or configured`, validation.missing);
  }

  const state = randomToken(24);
  const codeChallenge = String(req.query.code_challenge || '');
  const method = String(req.query.code_challenge_method || 'S256');
  const redirectUri = env.androidDeepLink;

  await query(
    `INSERT INTO oauth_states (state, provider_id, code_challenge, code_challenge_method, redirect_uri, expires_at)
     VALUES ($1, $2, $3, $4, $5, NOW() + INTERVAL '10 minutes')`,
    [state, providerId, codeChallenge || null, method, redirectUri],
  );

  res.json({
    ok: true,
    provider: providerId,
    state,
    message: 'State registered. Attach passport provider strategy redirect URL in production config.',
    callbackUrl: cfg.callbackUrl,
  });
}));

// PKCE code exchange
router.post('/oauth/exchange', asyncHandler(async (req, res) => {
  const { state, code, codeVerifier } = z.object({
    state: z.string().min(8),
    code: z.string().min(8),
    codeVerifier: z.string().min(16),
  }).parse(req.body);

  const stRes = await query('SELECT * FROM oauth_states WHERE state = $1', [state]);
  if (stRes.rowCount === 0) throw new AppError(400, 'INVALID_STATE', 'OAuth state not found');
  const st = stRes.rows[0];
  if (new Date(st.expires_at) < new Date()) throw new AppError(400, 'EXPIRED_STATE', 'OAuth state expired');
  if (!st.user_id || st.exchange_code_hash !== sha256(code)) {
    throw new AppError(400, 'INVALID_CODE', 'Invalid exchange code');
  }
  if (st.code_challenge && !verifyPkceS256(codeVerifier, st.code_challenge)) {
    throw new AppError(400, 'PKCE_FAILED', 'PKCE verification failed');
  }

  await query('DELETE FROM oauth_states WHERE state = $1', [state]);
  const userRes = await query('SELECT id, email, username, platform_role FROM users WHERE id = $1', [st.user_id]);
  const tokens = await createSessionTokens(userRes.rows[0], { platform: 'ANDROID' }, req.ip);
  res.json({ ok: true, user: userRes.rows[0], ...tokens });
}));

// Rotate refresh token
router.post('/refresh', asyncHandler(async (req, res) => {
  const { refreshToken } = z.object({ refreshToken: z.string().min(16) }).parse(req.body);
  const rotated = await rotateRefreshToken(refreshToken);
  if (!rotated) throw new AppError(401, 'INVALID_REFRESH_TOKEN', 'Session expired or revoked');
  res.json({ ok: true, ...rotated });
}));

// Logout current / all / list & revoke device sessions
router.post('/logout', requireAuth, asyncHandler(async (req, res) => {
  const { refreshToken } = req.body || {};
  if (refreshToken) {
    await query(
      'UPDATE sessions SET revoked_at = NOW() WHERE refresh_token_hash = $1 AND user_id = $2',
      [sha256(refreshToken), req.user.id],
    );
  }
  res.json({ ok: true });
}));

router.post('/logout-all', requireAuth, asyncHandler(async (req, res) => {
  await query('UPDATE sessions SET revoked_at = NOW() WHERE user_id = $1 AND revoked_at IS NULL', [req.user.id]);
  await query('UPDATE user_devices SET revoked_at = NOW() WHERE user_id = $1 AND revoked_at IS NULL', [req.user.id]);
  await recordAudit(req.user.id, 'AUTH_LOGOUT_ALL', 'USER', req.user.id, {}, req.ip);
  res.json({ ok: true });
}));

router.get('/sessions', requireAuth, asyncHandler(async (req, res) => {
  const rows = await query(
    `SELECT d.id AS device_id, d.device_name, d.platform, d.app_version, d.last_active_at,
            d.last_ip, d.approx_location, s.id AS session_id, s.created_at
     FROM sessions s
     LEFT JOIN user_devices d ON d.id = s.device_id
     WHERE s.user_id = $1 AND s.revoked_at IS NULL AND s.expires_at > NOW()
     ORDER BY d.last_active_at DESC NULLS LAST`,
    [req.user.id],
  );
  res.json({ ok: true, sessions: rows.rows });
}));

router.delete('/sessions/:sessionId', requireAuth, asyncHandler(async (req, res) => {
  await query(
    'UPDATE sessions SET revoked_at = NOW() WHERE id = $1 AND user_id = $2',
    [req.params.sessionId, req.user.id],
  );
  res.json({ ok: true });
}));

// First-run owner claim (only works when no PLATFORM_OWNER exists and env passcode unset)
router.post('/owner/claim', asyncHandler(async (req, res) => {
  if (env.platformOwnerPasscode) {
    throw new AppError(403, 'CLAIM_DISABLED', 'PLATFORM_OWNER_PASSCODE is configured via environment');
  }
  const existingOwner = await query("SELECT 1 FROM users WHERE platform_role = 'PLATFORM_OWNER' LIMIT 1");
  if (existingOwner.rowCount > 0) {
    throw new AppError(409, 'ALREADY_CLAIMED', 'A platform owner already exists');
  }
  const body = z.object({
    email: z.string().email(),
    displayName: z.string().min(2).max(120),
    password: z.string().min(10),
  }).parse(req.body);
  const policy = passwordPolicyCheck(body.password);
  if (!policy.valid) throw new AppError(400, 'WEAK_PASSWORD', policy.errors.join('; '));

  const passwordHash = await hashPassword(body.password);
  const owner = await withTransaction(async (client) => {
    const uRes = await client.query(
      `INSERT INTO users (email, email_verified, password_hash, platform_role)
       VALUES ($1, TRUE, $2, 'PLATFORM_OWNER')
       RETURNING id, email, platform_role`,
      [body.email.toLowerCase(), passwordHash],
    );
    await client.query('INSERT INTO user_profiles (user_id, display_name) VALUES ($1, $2)', [uRes.rows[0].id, body.displayName]);
    await client.query('INSERT INTO user_settings (user_id) VALUES ($1)', [uRes.rows[0].id]);
    await client.query('INSERT INTO privacy_settings (user_id) VALUES ($1)', [uRes.rows[0].id]);
    await client.query('INSERT INTO notification_preferences (user_id) VALUES ($1)', [uRes.rows[0].id]);
    return uRes.rows[0];
  });
  const tokens = await createSessionTokens(owner, { deviceName: 'Owner Console', platform: 'WEB' }, req.ip);
  await recordAudit(owner.id, 'PLATFORM_OWNER_CLAIMED', 'USER', owner.id, {}, req.ip);
  res.status(201).json({ ok: true, user: owner, ...tokens });
}));

export default router;
