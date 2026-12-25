# Digital Chat — Authentication Design (`AUTHENTICATION_DESIGN.md`)

Central engine: **Passport.js** (`https://www.passportjs.org/`) running inside the independent Node.js Express server.

## Modular Strategy & Provider Registry

- `server/src/auth/passport.js` — Initializes Passport, registers active strategies dynamically from environment + database `auth_providers` table.
- `server/src/auth/strategyRegistry.js` — Pluggable loader supporting:
  - `local` (Email / Phone / Username + password using `crypto.scrypt` with per-user 16-byte salt and `timingSafeEqual`).
  - `jwt` (`passport-jwt` Bearer access tokens, short-lived 15m TTL).
  - `oidc` (Generic OpenID Connect / OAuth 2.0 Authorization Code + PKCE strategy template).
  - Named provider descriptors for Google, Apple, Facebook, GitHub, Microsoft, Discord, LinkedIn, X/Twitter, GitLab, Slack, Yahoo, Amazon — each validated before activation so no provider can be enabled without `clientId`, `clientSecret`, and `callbackUrl`.
- **Android Native Flow:**
  1. App opens system browser (Custom Tabs) to `/api/v1/auth/oauth/:provider/start?code_challenge=...&state=...`.
  2. Server validates `state`, stores PKCE challenge in PostgreSQL `oauth_states`, redirects to provider.
  3. Provider returns to `/api/v1/auth/oauth/:provider/callback`; server verifies `state`, maps profile, enforces no unsafe auto-link on unverified emails, generates one-time exchange code, and redirects to `digitalchat://auth/callback?code=...`.
  4. App exchanges code + `code_verifier` via `POST /api/v1/auth/oauth/exchange` and stores tokens using Android Keystore / DataStore.
- **OTP & Magic Links:** Stored as SHA-256 hashes in `otp_codes` with expiry (10m), max attempts (5), and cooldown rate limiting. Never returned in production API responses.
- **2FA (TOTP):** Standard RFC 6238 secret generation + SHA-256 hashed single-use recovery codes.
- **Passkeys / WebAuthn:** Schema & challenge/verification API endpoints ready for hardware biometric registration via Android `CredentialManager` WebAuthn.
- **Sessions & Devices:** Rotating refresh tokens stored hashed in `sessions` table with device metadata, last activity, IP/approx location, and single/all revocation.
