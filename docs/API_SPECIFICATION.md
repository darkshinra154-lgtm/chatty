# Digital Chat — API Specification (`API_SPECIFICATION.md`)

Base URL: `/api/v1`  
Format: JSON (`Content-Type: application/json`)  
Auth: `Authorization: Bearer <accessToken>` (short-lived JWT; refresh via `POST /auth/refresh`)  
OpenAPI JSON served live at: `GET /api/v1/openapi.json`

## Key Endpoints

### Health & Meta
- `GET /health` — Server, PostgreSQL, Storage, and Socket.IO health status.
- `GET /api/v1/openapi.json` — OpenAPI 3.1 contract document.

### Auth (Passport.js Modular Registry)
- `GET /api/v1/auth/providers` — List enabled/available Passport strategies (public config only; never secrets).
- `POST /api/v1/auth/register` — Register with email/phone/username + password.
- `POST /api/v1/auth/login` — Login with email, phone, or username + password (Passport Local).
- `POST /api/v1/auth/otp/request` — Request hashed OTP code (email or phone via SMTP/SMS adapter).
- `POST /api/v1/auth/otp/verify` — Verify OTP code and issue tokens.
- `POST /api/v1/auth/magic-link` — Request passwordless magic link.
- `GET /api/v1/auth/oauth/:provider/start` — Start OAuth2/OIDC flow with state + PKCE (`digitalchat://auth/callback`).
- `GET /api/v1/auth/oauth/:provider/callback` — Passport callback handler.
- `POST /api/v1/auth/oauth/exchange` — Exchange PKCE code for JWT access + refresh tokens.
- `POST /api/v1/auth/refresh` — Rotate refresh token & issue new access token.
- `POST /api/v1/auth/logout` — Revoke current session.
- `POST /api/v1/auth/logout-all` — Revoke all user sessions.
- `GET /api/v1/auth/sessions` — List active devices & sessions.
- `DELETE /api/v1/auth/sessions/:sessionId` — Revoke specific device session.
- `POST /api/v1/auth/2fa/setup` & `POST /api/v1/auth/2fa/verify` — TOTP 2FA & recovery codes.
- `POST /api/v1/auth/password/reset-request` & `POST /api/v1/auth/password/reset` — Reset password.
- `GET /api/v1/auth/username/check?u=` — Live username availability check.

### Users, Profile & Contacts
- `GET /api/v1/users/me` | `PATCH /api/v1/users/me` | `DELETE /api/v1/users/me`
- `GET /api/v1/users/me/export` — Export personal account JSON.
- `GET /api/v1/users/search?q=` — Search by username, display name, or phone (privacy filtered).
- `GET /api/v1/contacts` | `POST /api/v1/contacts` | `PATCH /api/v1/contacts/:id` | `DELETE /api/v1/contacts/:id`
- `POST /api/v1/contacts/sync` — Batch sync normalized contacts (respecting privacy).
- `GET /api/v1/blocks` | `POST /api/v1/blocks/:userId` | `DELETE /api/v1/blocks/:userId`
- `GET /api/v1/privacy` | `PATCH /api/v1/privacy`

### Conversations & Messages
- `GET /api/v1/conversations` (filters: `all`, `unread`, `favorites`, `groups`, `archived`, `work`, `locked`)
- `POST /api/v1/conversations/direct` — Get-or-create deduplicated 1:1 chat.
- `PATCH /api/v1/conversations/:id` — Pin, archive, mute, lock, restrict, disappearing timer, wallpaper.
- `GET /api/v1/conversations/:id/messages` — Paginated history (`cursor`, `limit`).
- `POST /api/v1/conversations/:id/messages` — Send message (with `clientIdempotencyKey`).
- `PATCH /api/v1/messages/:id` — Edit own message within edit window.
- `DELETE /api/v1/messages/:id?scope=me|everyone` — Delete message.
- `POST /api/v1/messages/:id/reactions` — Toggle emoji reaction.
- `POST /api/v1/messages/:id/pin` | `DELETE /api/v1/messages/:id/pin`
- `POST /api/v1/messages/:id/star` | `DELETE /api/v1/messages/:id/star`
- `POST /api/v1/messages/:id/receipt` — Update `delivered` / `read` / `played`.
- `POST /api/v1/messages/:id/forward` — Forward respecting Restricted Chat rules.
- `GET /api/v1/search?q=&type=` — Global search across messages/media/links/docs.

### Groups, Polls & Events
- `POST /api/v1/groups` | `GET /api/v1/groups/:id` | `PATCH /api/v1/groups/:id`
- `POST /api/v1/groups/:id/members` | `DELETE /api/v1/groups/:id/members/:userId`
- `PATCH /api/v1/groups/:id/members/:userId/role` — Owner/Admin/Moderator/Member/Restricted + tag.
- `PUT /api/v1/groups/:id/permissions` — Update 26 granular server-enforced flags.
- `POST /api/v1/groups/:id/invites` | `DELETE /api/v1/groups/:id/invites/:inviteId`
- `POST /api/v1/groups/join/:code` — Join or submit join request.
- `GET /api/v1/groups/:id/requests` | `POST /api/v1/groups/:id/requests/:reqId/resolve`
- `POST /api/v1/groups/:id/polls` | `POST /api/v1/polls/:pollId/vote`
- `POST /api/v1/events` | `GET /api/v1/events` | `POST /api/v1/events/:eventId/rsvp`

### Communities, Channels & Statuses
- `GET /api/v1/communities` | `POST /api/v1/communities` | `POST /api/v1/communities/:id/groups`
- `GET /api/v1/channels` | `POST /api/v1/channels` | `POST /api/v1/channels/:id/follow` | `POST /api/v1/channels/:id/posts` | `GET /api/v1/channels/:id/analytics`
- `GET /api/v1/statuses` | `POST /api/v1/statuses` | `POST /api/v1/statuses/:id/view` | `POST /api/v1/statuses/:id/react` | `DELETE /api/v1/statuses/:id`

### Calls, Media, Notifications, Backups, Business & Admin
- `GET /api/v1/calls` | `POST /api/v1/calls` | `POST /api/v1/calls/links` | `PATCH /api/v1/calls/:id`
- `POST /api/v1/media/upload` | `GET /api/v1/media/:id/signed-url` | `DELETE /api/v1/media/:id` | `GET /api/v1/storage/summary`
- `GET /api/v1/notifications` | `PATCH /api/v1/notifications/preferences` | `POST /api/v1/notifications/push-endpoint`
- `GET /api/v1/backups` | `POST /api/v1/backups` | `POST /api/v1/backups/:id/restore`
- `GET /api/v1/business/profile` | `PUT /api/v1/business/profile`
- `GET /api/v1/business/catalog` | `POST /api/v1/business/catalog` | `PATCH /api/v1/business/catalog/:id`
- `POST /api/v1/business/orders` | `GET /api/v1/business/orders`
- `GET /api/v1/business/quick-replies` | `POST /api/v1/business/quick-replies`
- `GET /api/v1/business/labels` | `POST /api/v1/business/labels`
- `POST /api/v1/reports`
- `GET /api/v1/admin/overview` | `GET /api/v1/admin/users` | `PATCH /api/v1/admin/users/:id`
- `GET /api/v1/admin/groups` | `GET /api/v1/admin/reports` | `PATCH /api/v1/admin/reports/:id`
- `GET /api/v1/admin/providers` | `PUT /api/v1/admin/providers/:id` | `POST /api/v1/admin/providers/:id/test`
- `GET /api/v1/admin/audit-logs` | `PUT /api/v1/admin/settings`
