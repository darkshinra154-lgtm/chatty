# Digital Chat — Feature Traceability Matrix (`FEATURE_TRACEABILITY.md`)

| Domain | Feature IDs | Android Layer | Server Module | DB Tables | Realtime Events |
|---|---|---|---|---|---|
| Auth & Identity | AUTH-001..020 | `feature/auth/*`, `data/AuthRepository.kt` | `server/src/auth/*`, `modules/auth/*` | `users`, `user_identities`, `auth_providers`, `sessions`, `otp_codes`, `totp_secrets`, `passkeys`, `oauth_states` | `session:revoked`, `security:alert` |
| Profile | PROF-001..005 | `feature/profile/*`, `feature/settings/*` | `modules/users/*` | `users`, `user_profiles`, `user_settings`, `data_exports` | `presence:update`, `profile:updated` |
| Contacts | CONT-001..004 | `feature/contacts/*` | `modules/contacts/*` | `contacts`, `blocks`, `reports` | `contact:updated` |
| Private Chats | CHAT-001..017 | `feature/chats/*`, `data/local/DigitalChatDao.kt` | `modules/conversations/*`, `modules/messages/*` | `conversations`, `conversation_members`, `messages`, `message_reactions`, `message_receipts`, `message_pins`, `starred_messages`, `message_attachments` | `message:new`, `message:updated`, `message:deleted`, `message:receipt`, `message:reaction`, `typing:start`, `typing:stop` |
| Chat Management | MGMT-001..004 | `feature/chats/ChatsScreen.kt`, `SearchScreen.kt` | `modules/conversations/*` | `conversation_members`, `custom_lists`, `custom_list_items` | `conversation:updated` |
| Groups | GRP-001..014 | `feature/groups/*` | `modules/groups/*` | `groups`, `group_members`, `group_permissions`, `group_invites`, `group_join_requests`, `group_member_tags`, `group_polls`, `group_poll_votes`, `events`, `event_rsvps` | `group:updated`, `group:member_changed`, `poll:updated`, `event:updated` |
| Communities | COMM-001..003 | `feature/communities/*` | `modules/communities/*` | `communities`, `community_groups`, `community_members` | `community:updated` |
| Channels | CHAN-001..005 | `feature/channels/*` | `modules/channels/*` | `channels`, `channel_admins`, `channel_followers`, `channel_posts`, `channel_reactions`, `channel_subscriptions` | `channel:post_new`, `channel:reaction` |
| Statuses | STAT-001..004 | `feature/status/*` | `modules/statuses/*` | `statuses`, `status_views`, `status_reactions` | `status:new`, `status:expired` |
| Calls (WebRTC) | CALL-001..005 | `feature/calls/*` | `modules/calls/*`, `realtime/signaling.js` | `calls`, `call_participants`, `call_links` | `call:offer`, `call:answer`, `call:ice`, `call:join_request`, `call:end` |
| Notifications | NOTIF-001..002 | `core/NotificationHelper.kt` | `modules/notifications/*` | `notifications`, `notification_preferences`, `push_endpoints` | `notification:new` |
| Privacy & Security | PRIV-001..006, SEC-001..002 | `feature/settings/*`, `feature/security/*` | `middleware/auth.js`, `modules/reports/*` | `privacy_settings`, `blocks`, `reports`, `security_logs`, `device_keys` | `security:alert` |
| Multi-Device & Backup | SYNC-001..003, BKP-001, STOR-001 | `data/local/*`, `feature/settings/*` | `modules/backups/*`, `modules/media/*` | `user_devices`, `backups`, `media_files` | `sync:delta`, `device:revoked` |
| Business Tools | BIZ-001..008 | `feature/business/*` | `modules/business/*` | `business_profiles`, `catalogs`, `catalog_items`, `carts`, `orders`, `quick_replies`, `auto_reply_rules`, `labels`, `customer_labels`, `broadcasts`, `support_assignments` | `order:updated`, `business:auto_reply` |
| Expression & AI | EXPR-001..002, AI-001 | `feature/expression/*`, `feature/chats/*` | `modules/expression/*`, `modules/ai/*` | `sticker_packs`, `stickers`, `avatar_configs` | — |
| Owner/Admin | ADM-001..004 | — (Dedicated Web Console `/admin/`) | `modules/admin/*` | `admin_roles`, `moderation_actions`, `audit_logs`, `platform_settings`, `auth_providers` | `admin:alert` |
