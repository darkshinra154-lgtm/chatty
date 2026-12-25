# Digital Chat — Security Plan (`SECURITY_PLAN.md`)

1. **Zero Hardcoded Secrets:** All DB credentials, JWT secrets, OAuth client secrets, SMTP/SMS keys, and TURN secrets reside exclusively in server-side `process.env` (`.env.example` documents every key).
2. **Password & Token Security:** Passwords hashed via `crypto.scrypt` with random salt; refresh tokens and OTP codes stored as SHA-256 hashes; constant-time comparison (`crypto.timingSafeEqual`).
3. **Strict Parameterized SQL:** All PostgreSQL queries use `$1, $2, ...` bound parameters (`pg` pool) — zero string interpolation.
4. **Input Validation & Rate Limiting:** Zod schema validation on API payloads; per-IP and per-account rate limiters on auth, OTP, messaging, and uploads.
5. **Server-Side RBAC & Permission Enforcement:** Group permissions (26 flags), community/channel admin rights, blocking, restricted-chat policies, and platform owner/admin roles are enforced inside Node.js middleware on every API call and Socket.IO event.
6. **File Upload Hardening:** MIME allowlist, size limits, UUID filenames, `path.resolve` boundary checks (`resolved.startsWith(baseDir + path.sep)`), no executable serving, private signed download tokens.
7. **Honest Encryption Posture:** Transport uses HTTPS/WSS; calls use WebRTC DTLS-SRTP; backups support AES-256-GCM passphrase encryption. The server explicitly does **not** label plaintext server-indexed messages as End-to-End Encrypted until client-side Signal Protocol (`libsignal`) key negotiation is audited and enabled.
8. **Safe OAuth & Redirects:** State verification, PKCE (`S256`), strict callback URI allowlist, no unsafe email auto-linking for unverified external providers.
9. **Audit Logging:** Every sensitive auth event, role change, permission toggle, ban, and admin action records an immutable row in `audit_logs` / `security_logs`.
10. **Android Security:** `FLAG_SECURE` support for view-once / chat-lock views, Android Keystore-backed token storage, zero broad media storage permissions (Android Photo Picker used instead).
