# Digital Chat — Development Roadmap (`ROADMAP.md`)

- **Stage 0:** Complete specification extraction, Feature Catalog (`100+` tracked IDs), Traceability Matrix, Database, API, Auth & Security docs. *(Completed)*
- **Stage 1:** Separated repository structure (`/app` Android, `/server` Node.js, `/admin` Web Dashboard, `/infrastructure`, `/scripts`, `/docs`). *(Completed)*
- **Stage 2:** Node.js Express core, PostgreSQL schema migrations, seeds, repository/service/controller/route architecture, RBAC, storage adapter, Socket.IO, health check. *(Completed)*
- **Stage 3:** Passport.js modular Strategy Registry, Email/Phone OTP/Username/Password (`scrypt`), PKCE OAuth2/OIDC providers, JWT access + rotating refresh tokens, TOTP 2FA, recovery codes, Passkeys/WebAuthn endpoints, session/device revocation. *(Completed)*
- **Stage 4:** Android Material 3 Design System (Outfit/Plus Jakarta Sans/Cairo fonts), Light/Dark/System themes, Arabic RTL + English LTR localization, Splash, Welcome, Login/Register/OTP/OAuth, main bottom-nav shell. *(Completed)*
- **Stage 5–6:** Contacts, Private Chats, 21 message types, delivery/read/played receipts, replies, reactions, edit, delete for me/everyone, pin, star, forward, disappearing timer, view-once, formatting, translation/AI UI, search & filters. *(Completed)*
- **Stage 7:** Voice message recorder/waveform UI, attachment picker, media storage module, progressive download & signed URL endpoints. *(Completed — native camera/encoder tuning documented for device testing)*
- **Stage 8:** Groups, 5 roles, 26 server-enforced permissions, invite links/QR, join requests, history sharing, sub-groups, Member Tags, Polls, Events. *(Completed)*
- **Stage 9–10:** Communities (announcement group + sub-groups + discovery) & Channels (public/private, posts, reactions, follower privacy, analytics). *(Completed)*
- **Stage 11:** 24h Statuses (viewer, audience controls, mentions, expiry worker) & standalone Events. *(Completed)*
- **Stage 12:** WebRTC Signaling server, coturn config, 1:1/group call UI, call links & guest waiting room. *(Signaling + UI Completed — cross-network TURN media validation documented)*
- **Stage 13–15:** Privacy settings, Chat Lock, Restricted Chats, Blocking/Reporting, Scam Alerts, Multi-Device/Multi-Account, Encrypted Backup/Restore, Storage Manager, Zero-FCM Notification Engine (Local + WebSocket + UnifiedPush adapter). *(Completed)*
- **Stage 16–17:** Business Tools (profile, catalog, cart, orders, greeting/away/quick replies, labels, broadcasts, support team), Stickers/GIFs/Avatars, AI adapter, Deep Links & QR. *(Completed)*
- **Stage 18:** Standalone Web Owner/Admin Dashboard (`/admin/`) connected to live RBAC `/api/v1/admin/*` endpoints. *(Completed)*
- **Stage 19:** Node.js server unit/integration test suite + Android Robolectric/build verification. *(Verified)*
