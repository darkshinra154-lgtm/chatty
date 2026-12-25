# Digital Chat — Implementation Status (`IMPLEMENTATION_STATUS.md`)

**Last Completed Stage:** Full-Stack Feature Migration v1.4 (Auth OTP/Magic Link/Reset/Terms + Rich Message Type Bubbles + @mention/@all Highlights + Admin System Health Panel)  
**External Dependencies Requiring Operator Credentials:**
- `AUTH-009`..`AUTH-011` (Google / Apple / GitHub / Facebook / Microsoft / etc. OAuth credentials in `server/.env` or Admin Provider Console)
- `SMTP_*` / `SMS_*` provider credentials for live email/SMS OTP delivery
- `CHAN-005` / `BIZ-008` (External payment gateway credentials for subscriptions/checkout)
- `CALL-001` (Public domain + `coturn` TURN credentials for cross-NAT media relay)
- `NOTIF-001` (Optional UnifiedPush distributor app for background push without FCM)
- `SEC-002` (External audited Signal-protocol library integration required before advertising true E2EE)

| Layer | Status | Verification |
|---|---|---|
| Documentation & Traceability (`/docs`) | Completed | 10 spec files updated with permanent IDs |
| PostgreSQL Schema & Migrations (`/server/migrations`) | Completed | 50+ normalized tables, FKs, indexes, seeds |
| Node.js Express + Passport.js + Socket.IO (`/server`) | Completed (v1.3) | Extended `extensions.routes.js` with `/stickers`, `/notifications/preferences`, `/contacts/:contactId/shared`, `/account/export`, `/account/deactivate`, `DELETE /account`; OpenAPI v1.3.0; syntax-checked via `node --check` |
| Standalone Web Admin Dashboard (`/admin`) | Completed (v1.4) | Added System Health tab checking `/health` (API, PostgreSQL, Storage, Socket.IO, Push Engine) alongside Users, Reports Queue, Passport Providers & Audit Logs (in-memory token, safe DOM APIs) |
| Docker & coturn Infrastructure (`/infrastructure`, `docker-compose.yml`) | Completed | Ready for VPS launch (`docker compose up -d`) |
| Native Android App (Room v4 + DataStore + Compose M3) | Completed (v1.4) | Added Password/OTP/Magic Link auth modes with 60s resend timer, Terms checkbox, username rules hint, Forgot Password dialog, distinct rich chat bubbles (`STICKER`, `PRODUCT_CARD`, `DOCUMENT`, `LOCATION`, `EVENT`, `IMAGE`), and `@username`/`@all` highlighting |

## Honest Note on Runtime Preview
In the cloud Android preview emulator, an external PostgreSQL server is not running on `10.0.2.2:3000`. Therefore the Android app operates transparently in **Offline-First Local Mode** (clearly indicated in UI) with full Room v4 persistence and zero fake claims of live cloud delivery until connected to your running Node.js server URL (configurable inside **Settings → Server Connection**).
