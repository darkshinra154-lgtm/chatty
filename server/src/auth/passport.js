import passport from 'passport';
import { Strategy as LocalStrategy } from 'passport-local';
import { Strategy as JwtStrategy, ExtractJwt } from 'passport-jwt';
import { env } from '../config/env.js';
import { query } from '../database/pool.js';
import { verifyPassword } from '../utils/crypto.js';

export function configurePassport() {
  // Local strategy supporting Email, Phone E.164, or Username
  passport.use(
    'local',
    new LocalStrategy(
      {
        usernameField: 'identifier',
        passwordField: 'password',
        session: false,
      },
      async (identifier, password, done) => {
        try {
          const normalized = String(identifier || '').trim();
          const lower = normalized.toLowerCase();
          const res = await query(
            `SELECT u.id, u.email, u.phone_e164, u.username, u.password_hash,
                    u.platform_role, u.account_status, u.two_factor_enabled,
                    u.is_business, u.is_verified_badge,
                    p.display_name, p.about, p.avatar_url
             FROM users u
             LEFT JOIN user_profiles p ON p.user_id = u.id
             WHERE LOWER(u.email) = $1 OR u.phone_e164 = $2 OR LOWER(u.username) = $1
             LIMIT 1`,
            [lower, normalized],
          );

          if (res.rowCount === 0) {
            return done(null, false, { message: 'Invalid credentials' });
          }

          const user = res.rows[0];
          if (user.account_status !== 'ACTIVE') {
            return done(null, false, { message: `Account is ${user.account_status.toLowerCase()}` });
          }

          const ok = await verifyPassword(password, user.password_hash);
          if (!ok) {
            return done(null, false, { message: 'Invalid credentials' });
          }

          delete user.password_hash;
          return done(null, user);
        } catch (err) {
          return done(err);
        }
      },
    ),
  );

  // Bearer JWT strategy for native Android & Web Admin APIs
  passport.use(
    'jwt',
    new JwtStrategy(
      {
        jwtFromRequest: ExtractJwt.fromAuthHeaderAsBearerToken(),
        secretOrKey: env.jwtAccessSecret,
      },
      async (payload, done) => {
        try {
          const res = await query(
            `SELECT id, email, phone_e164, username, platform_role, account_status,
                    two_factor_enabled, is_business, is_verified_badge
             FROM users WHERE id = $1 LIMIT 1`,
            [payload.sub],
          );
          if (res.rowCount === 0) return done(null, false);
          const user = res.rows[0];
          if (user.account_status !== 'ACTIVE') return done(null, false);
          return done(null, user);
        } catch (err) {
          return done(err);
        }
      },
    ),
  );

  return passport;
}

export const requireAuth = passport.authenticate('jwt', { session: false });
