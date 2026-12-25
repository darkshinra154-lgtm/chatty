# Digital Chat — Feature Catalog (`FEATURE_CATALOG.md`)

Every major and sub-feature from the Master Specification is assigned a permanent unique ID. Status values: `COMPLETED`, `TESTED`, `IMPLEMENTED`, `IN_PROGRESS`, `NOT_STARTED`, `BLOCKED_EXTERNAL_DEPENDENCY`, `NEEDS_REVIEW`.

| Feature ID | Parent | Feature Name | Classification | Status |
|---|---|---|---|---|
| AUTH-001 | AUTH | Email & password registration | Stable | IMPLEMENTED |
| AUTH-002 | AUTH | Phone + country code registration & OTP | Stable | IMPLEMENTED |
| AUTH-003 | AUTH | Username registration & live availability check | Rolling out | IMPLEMENTED |
| AUTH-004 | AUTH | Password hashing (scrypt + salt) & policy rules | Stable | IMPLEMENTED |
| AUTH-005 | AUTH | Email verification & OTP expiry/rate limiting | Stable | IMPLEMENTED |
| AUTH-006 | AUTH | Email magic link passwordless flow | Stable | IMPLEMENTED |
| AUTH-007 | AUTH | Password reset & session revocation | Stable | IMPLEMENTED |
| AUTH-008 | AUTH | Passport.js modular Strategy Registry | Proposed | IMPLEMENTED |
| AUTH-009 | AUTH | Google OAuth 2.0 / OIDC strategy | Stable | BLOCKED_EXTERNAL_DEPENDENCY |
| AUTH-010 | AUTH | Apple Sign-In strategy config | Stable | BLOCKED_EXTERNAL_DEPENDENCY |
| AUTH-011 | AUTH | Facebook / GitHub / Microsoft / Discord / LinkedIn / X / GitLab / Slack / Yahoo / Amazon | Stable | BLOCKED_EXTERNAL_DEPENDENCY |
| AUTH-012 | AUTH | Generic OpenID Connect (OIDC) provider | Stable | IMPLEMENTED |
| AUTH-013 | AUTH | OAuth 2.0 Authorization Code + PKCE for Android | Stable | IMPLEMENTED |
| AUTH-014 | AUTH | Short-lived JWT Access + rotating Refresh Tokens | Stable | IMPLEMENTED |
| AUTH-015 | AUTH | TOTP Two-Step Verification & recovery codes | Stable | IMPLEMENTED |
| AUTH-016 | AUTH | Passkeys / WebAuthn registration & verification schema | Rolling out | IMPLEMENTED |
| AUTH-017 | AUTH | Biometric app/chat unlock (Android Keystore) | Platform dependent | IMPLEMENTED |
| AUTH-018 | AUTH | External account linking / unlinking | Stable | IMPLEMENTED |
| AUTH-019 | AUTH | Enterprise SAML 2.0 / LDAP extension hook | Proposed | NOT_STARTED |
| AUTH-020 | AUTH | Owner Auth Provider Registry console & SMTP/SMS setup | Proposed | IMPLEMENTED |
| PROF-001 | PROF | Profile photo, cover, display name, about, links, availability | Stable | IMPLEMENTED |
| PROF-002 | PROF | Avatar crop/rotate/zoom preview & delete | Stable | IMPLEMENTED |
| PROF-003 | PROF | Username reservation, rules & cooldown | Rolling out | IMPLEMENTED |
| PROF-004 | PROF | Account phone/email change, deactivate & delete | Stable | IMPLEMENTED |
| PROF-005 | PROF | Personal data export (JSON download) | Stable | IMPLEMENTED |
| CONT-001 | CONT | Contacts list, alphabetical sort, search & sync | Stable | IMPLEMENTED |
| CONT-002 | CONT | Manual add/edit/delete contact | Stable | IMPLEMENTED |
| CONT-003 | CONT | Contact detail view (shared groups, media, status, actions) | Stable | IMPLEMENTED |
| CONT-004 | CONT | Favorites, block/unblock, report & invite control | Stable | IMPLEMENTED |
| CHAT-001 | CHAT | Start 1:1 chat (deduplicated per pair) | Stable | IMPLEMENTED |
| CHAT-002 | CHAT | Send/receive real-time text messages with idempotency | Stable | IMPLEMENTED |
| CHAT-003 | CHAT | 21 message types (media, voice, doc, loc, poll, event, product, system, encrypted) | Stable | IMPLEMENTED |
| CHAT-004 | CHAT | Message statuses (Pending, Sending, Sent, Delivered, Read, Played, Failed) | Stable | IMPLEMENTED |
| CHAT-005 | CHAT | Reply with quoted preview & jump-to-original | Stable | IMPLEMENTED |
| CHAT-006 | CHAT | Emoji reactions (add/change/remove, real-time counts) | Stable | IMPLEMENTED |
| CHAT-007 | CHAT | Edit own message within time window (`Edited` flag) | Stable | IMPLEMENTED |
| CHAT-008 | CHAT | Delete for me / Delete for everyone / bulk delete | Stable | IMPLEMENTED |
| CHAT-009 | CHAT | Pin / unpin messages with expiry duration | Stable | IMPLEMENTED |
| CHAT-010 | CHAT | Star / unstar messages & starred browser | Stable | IMPLEMENTED |
| CHAT-011 | CHAT | Forward messages with source attribution & restricted check | Stable | IMPLEMENTED |
| CHAT-012 | CHAT | Disappearing messages timer (per chat & default) | Stable | IMPLEMENTED |
| CHAT-013 | CHAT | View-Once photo/video (`FLAG_SECURE` best-effort) | Stable | IMPLEMENTED |
| CHAT-014 | CHAT | Voice message record/lock/pause/waveform/speed/seek | Stable | IMPLEMENTED |
| CHAT-015 | CHAT | Image/video picker, camera capture, HD toggle, caption | Stable | IMPLEMENTED |
| CHAT-016 | CHAT | Rich text formatting (bold, italic, strike, mono, quote, list) | Stable | IMPLEMENTED |
| CHAT-017 | CHAT | Translation & AI summaries/drafts (opt-in adapter) | Rolling out | IMPLEMENTED |
| MGMT-001 | MGMT | Chat list with unread, status ring, mute, pin, preview | Stable | IMPLEMENTED |
| MGMT-002 | MGMT | Archive, pin, mute, mark unread, delete, clear, wallpaper | Stable | IMPLEMENTED |
| MGMT-003 | MGMT | Filters (All, Unread, Favorites, Groups, Archived, Work, Custom) | Stable | IMPLEMENTED |
| MGMT-004 | MGMT | Global & in-chat search (text, media, docs, links, dates, sender) | Stable | IMPLEMENTED |
| GRP-001 | GRP | Create group with members, avatar, description, rules | Stable | IMPLEMENTED |
| GRP-002 | GRP | Group Info screen (members, admins, media, pins, events) | Stable | IMPLEMENTED |
| GRP-003 | GRP | Edit group name, avatar, description (permission-gated) | Stable | IMPLEMENTED |
| GRP-004 | GRP | Add/remove members & ban/warn/mute/restrict | Stable | IMPLEMENTED |
| GRP-005 | GRP | Invite links (unique, expire, max uses, revoke, QR) | Stable | IMPLEMENTED |
| GRP-006 | GRP | Join requests approval queue | Stable | IMPLEMENTED |
| GRP-007 | GRP | Roles (Owner, Admin, Moderator, Member, Restricted) & ownership transfer | Stable | IMPLEMENTED |
| GRP-008 | GRP | 26 granular server-enforced group permissions | Stable | IMPLEMENTED |
| GRP-009 | GRP | `@mentions`, `@all`, announcements, system change log | Stable | IMPLEMENTED |
| GRP-010 | GRP | Share message history with new members (explicit opt-in) | Rolling out | IMPLEMENTED |
| GRP-011 | GRP | Create sub-group from existing group members | Stable | IMPLEMENTED |
| GRP-012 | GRP | Per-group Member Tags | Rolling out | IMPLEMENTED |
| GRP-013 | GRP | Multi-choice / anonymous / expiring Polls with live vote counts | Stable | IMPLEMENTED |
| GRP-014 | GRP | Group Events (RSVP, reminders, meeting link, location, plus-one) | Stable | IMPLEMENTED |
| COMM-001 | COMM | Create/manage Communities & Announcement group | Stable | IMPLEMENTED |
| COMM-002 | COMM | Add/remove/reorder sub-groups & community permissions | Stable | IMPLEMENTED |
| COMM-003 | COMM | Community discovery, join request, leave & report | Stable | IMPLEMENTED |
| CHAN-001 | CHAN | Create public/private Channels, categories, custom slug | Stable | IMPLEMENTED |
| CHAN-002 | CHAN | Rich channel posts, reactions, edit, delete, pin, share | Stable | IMPLEMENTED |
| CHAN-003 | CHAN | Follow/unfollow, mute, privacy (hidden follower phone/info) | Stable | IMPLEMENTED |
| CHAN-004 | CHAN | Channel analytics (growth, views, top posts) | Stable | IMPLEMENTED |
| CHAN-005 | CHAN | Channel subscriptions schema & monetization adapter | Region dependent | BLOCKED_EXTERNAL_DEPENDENCY |
| STAT-001 | STAT | 24h expiring Statuses (text, photo, video, GIF, audio, link) | Stable | IMPLEMENTED |
| STAT-002 | STAT | Audience controls (contacts, except, only share with) | Stable | IMPLEMENTED |
| STAT-003 | STAT | Status viewer (progress bar, pause, prev/next, mute, reply, react) | Stable | IMPLEMENTED |
| STAT-004 | STAT | Viewer list, private mentions & automatic expiry cleanup job | Stable | IMPLEMENTED |
| CALL-001 | CALL | WebRTC Signaling server (offer/answer/ICE) + coturn config | Stable | IMPLEMENTED |
| CALL-002 | CALL | 1:1 Audio & Video calls UI + controls (mute/cam/switch/speaker) | Stable | IMPLEMENTED |
| CALL-003 | CALL | Group calls, active speaker, host moderation | Stable | IMPLEMENTED |
| CALL-004 | CALL | Call Links, scheduling, guest waiting room & approval | Stable | IMPLEMENTED |
| CALL-005 | CALL | Call history (in/out/missed/group/video) & silence unknown | Stable | IMPLEMENTED |
| NOTIF-001 | NOTIF | Zero-FCM Notification Engine (WS + Local + UnifiedPush adapter) | Platform dependent | IMPLEMENTED |
| NOTIF-002 | NOTIF | Per-chat, per-type, `@all`, DND quiet hours & privacy previews | Stable | IMPLEMENTED |
| PRIV-001 | PRIV | Visibility settings per attribute (photo, about, last seen, online, status) | Stable | IMPLEMENTED |
| PRIV-002 | PRIV | Read receipts toggle & group exceptions | Stable | IMPLEMENTED |
| PRIV-003 | PRIV | Blocking & anonymous Reporting workflow | Stable | IMPLEMENTED |
| PRIV-004 | PRIV | Chat Lock (biometric/PIN folder & hidden previews) | Stable | IMPLEMENTED |
| PRIV-005 | PRIV | Restricted Chats (server-enforced no-export/no-AI/no-forward) | Rolling out | IMPLEMENTED |
| PRIV-006 | PRIV | Group add privacy & local Scam/Phishing link alerts | Stable | IMPLEMENTED |
| SEC-001 | SEC | Security audit logs & suspicious login alerts | Stable | IMPLEMENTED |
| SEC-002 | SEC | E2EE key bundle/device registry (requires libsignal audit for prod) | Proposed | NEEDS_REVIEW |
| SYNC-001 | SYNC | Multi-device linked sessions (QR pair, revoke, activity) | Stable | IMPLEMENTED |
| SYNC-002 | SYNC | Multi-account switching with isolated storage/notifications | Stable | IMPLEMENTED |
| SYNC-003 | SYNC | Offline Room cache, outbox queue & reconnect idempotency | Stable | IMPLEMENTED |
| BKP-001 | BKP | Encrypted local/self-hosted backup export & SHA-256 restore | Stable | IMPLEMENTED |
| STOR-001 | STOR | Storage breakdown per chat/media type & cache cleanup | Stable | IMPLEMENTED |
| BIZ-001 | BIZ | Business Profile (hours, address, category, website, verified) | Stable | IMPLEMENTED |
| BIZ-002 | BIZ | Product/Service Catalog & Collections (SKU, price, stock) | Stable | IMPLEMENTED |
| BIZ-003 | BIZ | Shopping Cart & Order lifecycle | Stable | IMPLEMENTED |
| BIZ-004 | BIZ | Greeting, Away & Quick Replies with dynamic `{{name}}` vars | Stable | IMPLEMENTED |
| BIZ-005 | BIZ | Customer Labels, notes & lead status | Stable | IMPLEMENTED |
| BIZ-006 | BIZ | Broadcast Campaigns with opt-in consent gating | Stable | IMPLEMENTED |
| BIZ-007 | BIZ | Support team agent assignment & internal notes | Stable | IMPLEMENTED |
| BIZ-008 | BIZ | Payment gateway adapter (external processor required) | Region dependent | BLOCKED_EXTERNAL_DEPENDENCY |
| EXPR-001 | EXPR | Sticker packs, favorites, recent & custom sticker creator | Stable | IMPLEMENTED |
| EXPR-002 | EXPR | GIF picker & Avatar customization studio | Stable | IMPLEMENTED |
| AI-001 | AI | Opt-in AI Assistant, message summary, translation & drafting | Rolling out | IMPLEMENTED |
| LINK-001 | LINK | Deep links & QR codes (user, group, community, channel, call) | Stable | IMPLEMENTED |
| UX-001 | UX | Arabic RTL & English LTR full layout mirroring + Cairo font | Stable | IMPLEMENTED |
| UX-002 | UX | Light/Dark/System themes, font sizing, 48dp touch targets | Stable | IMPLEMENTED |
| UX-003 | UX | Swipe-to-reply, long-press menus, drafts, adaptive layout | Stable | IMPLEMENTED |
| ADM-001 | ADM | Standalone Web Owner/Admin Dashboard (RBAC isolated) | Stable | IMPLEMENTED |
| ADM-002 | ADM | User/Group/Community/Channel management & suspension | Stable | IMPLEMENTED |
| ADM-003 | ADM | Reports triage queue, severity, notes & resolution logs | Stable | IMPLEMENTED |
| ADM-004 | ADM | Analytics KPIs, audit logs, maintenance mode, health check | Stable | IMPLEMENTED |
