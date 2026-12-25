# Digital Chat — Database Design (`DATABASE_DESIGN.md`)

Primary DBMS: **PostgreSQL 16+**  
Migration file: `server/migrations/001_initial_schema.sql`  
Seed file: `server/seeds/001_seed.sql`

## Core Entity Groups (50+ normalized tables)

- **Identity & Auth:** `users`, `user_profiles`, `user_settings`, `user_identities`, `auth_providers`, `sessions`, `user_devices`, `otp_codes`, `totp_secrets`, `passkeys`, `oauth_states`, `data_exports`
- **Social Graph:** `contacts`, `blocks`, `privacy_settings`, `reports`
- **Messaging:** `conversations`, `conversation_members`, `custom_lists`, `custom_list_items`, `messages`, `message_attachments`, `message_reactions`, `message_receipts`, `message_pins`, `starred_messages`, `disappearing_settings`
- **Groups:** `groups`, `group_members`, `group_permissions`, `group_invites`, `group_join_requests`, `group_member_tags`, `group_polls`, `group_poll_votes`, `group_audit_logs`
- **Events:** `events`, `event_rsvps`
- **Communities:** `communities`, `community_groups`, `community_members`
- **Channels:** `channels`, `channel_admins`, `channel_followers`, `channel_posts`, `channel_reactions`, `channel_subscriptions`
- **Statuses:** `statuses`, `status_views`, `status_reactions`
- **Calls:** `calls`, `call_participants`, `call_links`
- **Media, Backup & Notifications:** `media_files`, `backups`, `notifications`, `notification_preferences`, `push_endpoints`
- **Business & Commerce:** `business_profiles`, `catalogs`, `catalog_items`, `carts`, `orders`, `quick_replies`, `auto_reply_rules`, `labels`, `customer_labels`, `broadcasts`, `support_assignments`
- **Expression:** `sticker_packs`, `stickers`, `avatar_configs`
- **Platform Admin & Security:** `admin_roles`, `moderation_actions`, `audit_logs`, `platform_settings`, `security_logs`, `device_keys`

All tables use UUID primary keys, strict foreign key constraints with cascading rules where appropriate, composite indexes on query hot paths (e.g., `(conversation_id, created_at DESC)`, `(user_id, expires_at)`), and `client_idempotency_key` unique constraints on `messages` to prevent duplicate delivery during offline retries.
