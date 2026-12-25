-- Digital Chat — Complete PostgreSQL Schema Migration (001_initial_schema.sql)
-- Zero Firebase / Zero Supabase. Pure PostgreSQL 16+ schema.

CREATE EXTENSION IF NOT EXISTS pgcrypto;

-- 1. USERS, IDENTITY & PROFILES
CREATE TABLE IF NOT EXISTS users (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  email VARCHAR(255) UNIQUE,
  email_verified BOOLEAN NOT NULL DEFAULT FALSE,
  phone_e164 VARCHAR(32) UNIQUE,
  phone_verified BOOLEAN NOT NULL DEFAULT FALSE,
  username VARCHAR(40) UNIQUE,
  password_hash TEXT,
  platform_role VARCHAR(32) NOT NULL DEFAULT 'USER'
    CHECK (platform_role IN ('USER','SUPPORT_AGENT','PLATFORM_MODERATOR','PLATFORM_ADMIN','PLATFORM_OWNER')),
  account_status VARCHAR(24) NOT NULL DEFAULT 'ACTIVE'
    CHECK (account_status IN ('ACTIVE','SUSPENDED','BANNED','DEACTIVATED','DELETED')),
  is_verified_badge BOOLEAN NOT NULL DEFAULT FALSE,
  is_business BOOLEAN NOT NULL DEFAULT FALSE,
  two_factor_enabled BOOLEAN NOT NULL DEFAULT FALSE,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS user_profiles (
  user_id UUID PRIMARY KEY REFERENCES users(id) ON DELETE CASCADE,
  display_name VARCHAR(120) NOT NULL,
  about TEXT NOT NULL DEFAULT 'Hey there! I am using Digital Chat.',
  avatar_url TEXT,
  cover_url TEXT,
  availability_status VARCHAR(32) NOT NULL DEFAULT 'AVAILABLE'
    CHECK (availability_status IN ('AVAILABLE','BUSY','AWAY','DO_NOT_DISTURB')),
  links_json JSONB NOT NULL DEFAULT '[]'::jsonb,
  last_seen_at TIMESTAMPTZ,
  is_online BOOLEAN NOT NULL DEFAULT FALSE,
  username_changed_at TIMESTAMPTZ,
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS user_settings (
  user_id UUID PRIMARY KEY REFERENCES users(id) ON DELETE CASCADE,
  language VARCHAR(10) NOT NULL DEFAULT 'en',
  theme_mode VARCHAR(16) NOT NULL DEFAULT 'SYSTEM' CHECK (theme_mode IN ('LIGHT','DARK','SYSTEM')),
  accent_color VARCHAR(16) NOT NULL DEFAULT '#00B8A9',
  font_scale REAL NOT NULL DEFAULT 1.0,
  auto_translate BOOLEAN NOT NULL DEFAULT FALSE,
  ai_features_enabled BOOLEAN NOT NULL DEFAULT FALSE,
  default_disappearing_seconds INT NOT NULL DEFAULT 0,
  media_auto_download_wifi BOOLEAN NOT NULL DEFAULT TRUE,
  media_auto_download_cellular BOOLEAN NOT NULL DEFAULT FALSE,
  media_hd_default BOOLEAN NOT NULL DEFAULT FALSE,
  data_saver_mode BOOLEAN NOT NULL DEFAULT FALSE,
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS privacy_settings (
  user_id UUID PRIMARY KEY REFERENCES users(id) ON DELETE CASCADE,
  profile_photo_visibility VARCHAR(24) NOT NULL DEFAULT 'EVERYONE',
  about_visibility VARCHAR(24) NOT NULL DEFAULT 'EVERYONE',
  last_seen_visibility VARCHAR(24) NOT NULL DEFAULT 'CONTACTS',
  online_visibility VARCHAR(24) NOT NULL DEFAULT 'EVERYONE',
  status_visibility VARCHAR(24) NOT NULL DEFAULT 'CONTACTS',
  links_visibility VARCHAR(24) NOT NULL DEFAULT 'CONTACTS',
  groups_add_visibility VARCHAR(24) NOT NULL DEFAULT 'EVERYONE',
  read_receipts_enabled BOOLEAN NOT NULL DEFAULT TRUE,
  silence_unknown_callers BOOLEAN NOT NULL DEFAULT FALSE,
  scam_alert_enabled BOOLEAN NOT NULL DEFAULT TRUE,
  except_user_ids UUID[] NOT NULL DEFAULT '{}',
  only_user_ids UUID[] NOT NULL DEFAULT '{}',
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 2. PASSPORT.JS AUTH PROVIDER REGISTRY, OAUTH, OTP, TOTP, PASSKEYS, SESSIONS
CREATE TABLE IF NOT EXISTS auth_providers (
  id VARCHAR(40) PRIMARY KEY,
  display_name VARCHAR(80) NOT NULL,
  protocol VARCHAR(24) NOT NULL CHECK (protocol IN ('LOCAL','OAUTH2','OIDC','SAML','LDAP')),
  enabled BOOLEAN NOT NULL DEFAULT FALSE,
  config_json JSONB NOT NULL DEFAULT '{}'::jsonb,
  status VARCHAR(32) NOT NULL DEFAULT 'NOT_CONFIGURED',
  last_error TEXT,
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS user_identities (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  provider_id VARCHAR(40) NOT NULL REFERENCES auth_providers(id),
  provider_subject VARCHAR(255) NOT NULL,
  email VARCHAR(255),
  email_verified BOOLEAN NOT NULL DEFAULT FALSE,
  profile_json JSONB NOT NULL DEFAULT '{}'::jsonb,
  linked_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  UNIQUE (provider_id, provider_subject)
);

CREATE TABLE IF NOT EXISTS oauth_states (
  state VARCHAR(128) PRIMARY KEY,
  provider_id VARCHAR(40) NOT NULL,
  code_challenge VARCHAR(256),
  code_challenge_method VARCHAR(16),
  redirect_uri TEXT NOT NULL,
  exchange_code_hash VARCHAR(128),
  user_id UUID REFERENCES users(id) ON DELETE CASCADE,
  expires_at TIMESTAMPTZ NOT NULL,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS otp_codes (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  target VARCHAR(255) NOT NULL,
  channel VARCHAR(16) NOT NULL CHECK (channel IN ('EMAIL','SMS','MAGIC_LINK','RESET')),
  code_hash VARCHAR(128) NOT NULL,
  attempts INT NOT NULL DEFAULT 0,
  max_attempts INT NOT NULL DEFAULT 5,
  consumed_at TIMESTAMPTZ,
  expires_at TIMESTAMPTZ NOT NULL,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_otp_target_channel ON otp_codes(target, channel, created_at DESC);

CREATE TABLE IF NOT EXISTS totp_secrets (
  user_id UUID PRIMARY KEY REFERENCES users(id) ON DELETE CASCADE,
  secret_encrypted TEXT NOT NULL,
  recovery_code_hashes TEXT[] NOT NULL DEFAULT '{}',
  verified_at TIMESTAMPTZ,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS passkeys (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  credential_id TEXT UNIQUE NOT NULL,
  public_key TEXT NOT NULL,
  sign_count BIGINT NOT NULL DEFAULT 0,
  label VARCHAR(80) NOT NULL DEFAULT 'Passkey',
  transports TEXT[] NOT NULL DEFAULT '{}',
  last_used_at TIMESTAMPTZ,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS user_devices (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  device_name VARCHAR(120) NOT NULL,
  platform VARCHAR(32) NOT NULL DEFAULT 'ANDROID',
  app_version VARCHAR(32),
  push_endpoint TEXT,
  push_provider VARCHAR(32) NOT NULL DEFAULT 'NONE',
  last_active_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  last_ip INET,
  approx_location VARCHAR(120),
  revoked_at TIMESTAMPTZ,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS sessions (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  device_id UUID REFERENCES user_devices(id) ON DELETE SET NULL,
  refresh_token_hash VARCHAR(128) UNIQUE NOT NULL,
  expires_at TIMESTAMPTZ NOT NULL,
  revoked_at TIMESTAMPTZ,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  last_rotated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_sessions_user ON sessions(user_id) WHERE revoked_at IS NULL;

CREATE TABLE IF NOT EXISTS device_keys (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  device_id UUID NOT NULL REFERENCES user_devices(id) ON DELETE CASCADE,
  identity_public_key TEXT NOT NULL,
  signed_prekey TEXT,
  one_time_prekeys JSONB NOT NULL DEFAULT '[]'::jsonb,
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  UNIQUE (device_id)
);

CREATE TABLE IF NOT EXISTS data_exports (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  status VARCHAR(24) NOT NULL DEFAULT 'READY',
  file_path TEXT,
  sha256 VARCHAR(64),
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 3. CONTACTS & BLOCKS
CREATE TABLE IF NOT EXISTS contacts (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  owner_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  contact_user_id UUID REFERENCES users(id) ON DELETE SET NULL,
  display_name VARCHAR(120) NOT NULL,
  phone_e164 VARCHAR(32),
  username VARCHAR(40),
  is_favorite BOOLEAN NOT NULL DEFAULT FALSE,
  is_important BOOLEAN NOT NULL DEFAULT FALSE,
  notes TEXT,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  UNIQUE (owner_id, contact_user_id)
);

CREATE TABLE IF NOT EXISTS blocks (
  blocker_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  blocked_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  reason TEXT,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  PRIMARY KEY (blocker_id, blocked_id)
);

-- 4. CONVERSATIONS, LISTS & MESSAGES
CREATE TABLE IF NOT EXISTS conversations (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  type VARCHAR(24) NOT NULL CHECK (type IN ('DIRECT','GROUP','COMMUNITY_ANNOUNCEMENT','SUPPORT')),
  direct_pair_key VARCHAR(80) UNIQUE,
  disappearing_seconds INT NOT NULL DEFAULT 0,
  is_restricted BOOLEAN NOT NULL DEFAULT FALSE,
  created_by UUID REFERENCES users(id) ON DELETE SET NULL,
  last_message_id UUID,
  last_message_at TIMESTAMPTZ,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS conversation_members (
  conversation_id UUID NOT NULL REFERENCES conversations(id) ON DELETE CASCADE,
  user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  is_pinned BOOLEAN NOT NULL DEFAULT FALSE,
  is_archived BOOLEAN NOT NULL DEFAULT FALSE,
  is_favorite BOOLEAN NOT NULL DEFAULT FALSE,
  is_locked BOOLEAN NOT NULL DEFAULT FALSE,
  is_work BOOLEAN NOT NULL DEFAULT FALSE,
  muted_until TIMESTAMPTZ,
  custom_tone VARCHAR(80),
  custom_wallpaper TEXT,
  unread_count INT NOT NULL DEFAULT 0,
  marked_unread BOOLEAN NOT NULL DEFAULT FALSE,
  last_read_message_id UUID,
  cleared_at TIMESTAMPTZ,
  joined_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  PRIMARY KEY (conversation_id, user_id)
);

CREATE TABLE IF NOT EXISTS custom_lists (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  name VARCHAR(60) NOT NULL,
  color VARCHAR(16) NOT NULL DEFAULT '#00B8A9',
  sort_order INT NOT NULL DEFAULT 0,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS custom_list_items (
  list_id UUID NOT NULL REFERENCES custom_lists(id) ON DELETE CASCADE,
  conversation_id UUID NOT NULL REFERENCES conversations(id) ON DELETE CASCADE,
  PRIMARY KEY (list_id, conversation_id)
);

CREATE TABLE IF NOT EXISTS media_files (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  owner_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  original_name VARCHAR(255) NOT NULL,
  storage_key TEXT NOT NULL UNIQUE,
  mime_type VARCHAR(120) NOT NULL,
  size_bytes BIGINT NOT NULL,
  width INT,
  height INT,
  duration_ms INT,
  thumbnail_key TEXT,
  sha256 VARCHAR(64),
  is_private BOOLEAN NOT NULL DEFAULT TRUE,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS messages (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  conversation_id UUID NOT NULL REFERENCES conversations(id) ON DELETE CASCADE,
  sender_id UUID REFERENCES users(id) ON DELETE SET NULL,
  client_idempotency_key VARCHAR(100),
  message_type VARCHAR(32) NOT NULL DEFAULT 'TEXT'
    CHECK (message_type IN (
      'TEXT','IMAGE','VIDEO','VOICE','AUDIO','VIDEO_NOTE','DOCUMENT','PDF',
      'ARCHIVE','CONTACT','LOCATION','LIVE_LOCATION','STICKER','GIF','POLL',
      'EVENT','LINK','PRODUCT_CARD','MULTI_MEDIA','SYSTEM','ENCRYPTED'
    )),
  body TEXT,
  metadata_json JSONB NOT NULL DEFAULT '{}'::jsonb,
  reply_to_message_id UUID REFERENCES messages(id) ON DELETE SET NULL,
  forwarded_from_message_id UUID REFERENCES messages(id) ON DELETE SET NULL,
  is_view_once BOOLEAN NOT NULL DEFAULT FALSE,
  view_once_opened_at TIMESTAMPTZ,
  expires_at TIMESTAMPTZ,
  edited_at TIMESTAMPTZ,
  deleted_for_everyone_at TIMESTAMPTZ,
  is_historical_share BOOLEAN NOT NULL DEFAULT FALSE,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  UNIQUE (sender_id, client_idempotency_key)
);
CREATE INDEX IF NOT EXISTS idx_messages_conv_created ON messages(conversation_id, created_at DESC);

CREATE TABLE IF NOT EXISTS message_attachments (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  message_id UUID NOT NULL REFERENCES messages(id) ON DELETE CASCADE,
  media_file_id UUID NOT NULL REFERENCES media_files(id) ON DELETE CASCADE,
  sort_order INT NOT NULL DEFAULT 0,
  caption TEXT
);

CREATE TABLE IF NOT EXISTS message_reactions (
  message_id UUID NOT NULL REFERENCES messages(id) ON DELETE CASCADE,
  user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  emoji VARCHAR(16) NOT NULL,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  PRIMARY KEY (message_id, user_id)
);

CREATE TABLE IF NOT EXISTS message_receipts (
  message_id UUID NOT NULL REFERENCES messages(id) ON DELETE CASCADE,
  user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  status VARCHAR(16) NOT NULL CHECK (status IN ('DELIVERED','READ','PLAYED')),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  PRIMARY KEY (message_id, user_id)
);

CREATE TABLE IF NOT EXISTS message_deletions (
  message_id UUID NOT NULL REFERENCES messages(id) ON DELETE CASCADE,
  user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  deleted_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  PRIMARY KEY (message_id, user_id)
);

CREATE TABLE IF NOT EXISTS message_pins (
  conversation_id UUID NOT NULL REFERENCES conversations(id) ON DELETE CASCADE,
  message_id UUID NOT NULL REFERENCES messages(id) ON DELETE CASCADE,
  pinned_by UUID REFERENCES users(id) ON DELETE SET NULL,
  expires_at TIMESTAMPTZ,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  PRIMARY KEY (conversation_id, message_id)
);

CREATE TABLE IF NOT EXISTS starred_messages (
  user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  message_id UUID NOT NULL REFERENCES messages(id) ON DELETE CASCADE,
  label VARCHAR(40),
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  PRIMARY KEY (user_id, message_id)
);

-- 5. GROUPS, ROLES, 26 GRANULAR PERMISSIONS, INVITES, POLLS, EVENTS
CREATE TABLE IF NOT EXISTS groups (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  conversation_id UUID UNIQUE NOT NULL REFERENCES conversations(id) ON DELETE CASCADE,
  name VARCHAR(120) NOT NULL,
  description TEXT NOT NULL DEFAULT '',
  rules TEXT NOT NULL DEFAULT '',
  avatar_url TEXT,
  group_type VARCHAR(24) NOT NULL DEFAULT 'STANDARD' CHECK (group_type IN ('STANDARD','ANNOUNCEMENT','SUBGROUP','PRIVATE')),
  parent_group_id UUID REFERENCES groups(id) ON DELETE SET NULL,
  owner_id UUID REFERENCES users(id) ON DELETE SET NULL,
  max_members INT NOT NULL DEFAULT 1024,
  approval_required BOOLEAN NOT NULL DEFAULT FALSE,
  allow_history_share BOOLEAN NOT NULL DEFAULT FALSE,
  is_suspended BOOLEAN NOT NULL DEFAULT FALSE,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS group_members (
  group_id UUID NOT NULL REFERENCES groups(id) ON DELETE CASCADE,
  user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  role VARCHAR(24) NOT NULL DEFAULT 'MEMBER'
    CHECK (role IN ('OWNER','ADMIN','MODERATOR','MEMBER','RESTRICTED')),
  custom_tag VARCHAR(40),
  muted_until TIMESTAMPTZ,
  warnings_count INT NOT NULL DEFAULT 0,
  custom_permissions_json JSONB NOT NULL DEFAULT '{}'::jsonb,
  joined_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  PRIMARY KEY (group_id, user_id)
);

CREATE TABLE IF NOT EXISTS group_permissions (
  group_id UUID PRIMARY KEY REFERENCES groups(id) ON DELETE CASCADE,
  send_messages VARCHAR(20) NOT NULL DEFAULT 'ALL',
  send_images VARCHAR(20) NOT NULL DEFAULT 'ALL',
  send_videos VARCHAR(20) NOT NULL DEFAULT 'ALL',
  send_documents VARCHAR(20) NOT NULL DEFAULT 'ALL',
  send_links VARCHAR(20) NOT NULL DEFAULT 'ALL',
  send_stickers VARCHAR(20) NOT NULL DEFAULT 'ALL',
  send_polls VARCHAR(20) NOT NULL DEFAULT 'ALL',
  create_events VARCHAR(20) NOT NULL DEFAULT 'ALL',
  pin_messages VARCHAR(20) NOT NULL DEFAULT 'ADMINS',
  delete_others_messages VARCHAR(20) NOT NULL DEFAULT 'MODERATORS',
  edit_info VARCHAR(20) NOT NULL DEFAULT 'ADMINS',
  change_avatar VARCHAR(20) NOT NULL DEFAULT 'ADMINS',
  change_name VARCHAR(20) NOT NULL DEFAULT 'ADMINS',
  change_description VARCHAR(20) NOT NULL DEFAULT 'ADMINS',
  add_members VARCHAR(20) NOT NULL DEFAULT 'ALL',
  remove_members VARCHAR(20) NOT NULL DEFAULT 'ADMINS',
  create_invites VARCHAR(20) NOT NULL DEFAULT 'ADMINS',
  share_invite_link VARCHAR(20) NOT NULL DEFAULT 'ALL',
  approve_join_requests VARCHAR(20) NOT NULL DEFAULT 'ADMINS',
  assign_admins VARCHAR(20) NOT NULL DEFAULT 'OWNER',
  remove_admins VARCHAR(20) NOT NULL DEFAULT 'OWNER',
  change_permissions VARCHAR(20) NOT NULL DEFAULT 'OWNER',
  send_announcements VARCHAR(20) NOT NULL DEFAULT 'ADMINS',
  use_mention_all VARCHAR(20) NOT NULL DEFAULT 'ADMINS',
  share_history_new_members VARCHAR(20) NOT NULL DEFAULT 'ADMINS',
  start_group_calls VARCHAR(20) NOT NULL DEFAULT 'ALL',
  member_tag_edit_scope VARCHAR(20) NOT NULL DEFAULT 'SELF_AND_ADMINS',
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS group_invites (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  group_id UUID NOT NULL REFERENCES groups(id) ON DELETE CASCADE,
  code VARCHAR(40) UNIQUE NOT NULL,
  created_by UUID REFERENCES users(id) ON DELETE SET NULL,
  max_uses INT,
  used_count INT NOT NULL DEFAULT 0,
  expires_at TIMESTAMPTZ,
  revoked_at TIMESTAMPTZ,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS group_join_requests (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  group_id UUID NOT NULL REFERENCES groups(id) ON DELETE CASCADE,
  user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  invite_code VARCHAR(40),
  status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING','APPROVED','REJECTED','CANCELLED')),
  reviewed_by UUID REFERENCES users(id) ON DELETE SET NULL,
  reviewed_at TIMESTAMPTZ,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  UNIQUE (group_id, user_id, status)
);

CREATE TABLE IF NOT EXISTS group_polls (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  conversation_id UUID NOT NULL REFERENCES conversations(id) ON DELETE CASCADE,
  message_id UUID REFERENCES messages(id) ON DELETE SET NULL,
  creator_id UUID REFERENCES users(id) ON DELETE SET NULL,
  question TEXT NOT NULL,
  options_json JSONB NOT NULL,
  allow_multiple BOOLEAN NOT NULL DEFAULT FALSE,
  max_choices INT NOT NULL DEFAULT 1,
  is_anonymous BOOLEAN NOT NULL DEFAULT FALSE,
  expires_at TIMESTAMPTZ,
  closed_at TIMESTAMPTZ,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS group_poll_votes (
  poll_id UUID NOT NULL REFERENCES group_polls(id) ON DELETE CASCADE,
  user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  option_index INT NOT NULL,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  PRIMARY KEY (poll_id, user_id, option_index)
);

CREATE TABLE IF NOT EXISTS events (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  group_id UUID REFERENCES groups(id) ON DELETE CASCADE,
  creator_id UUID REFERENCES users(id) ON DELETE SET NULL,
  title VARCHAR(160) NOT NULL,
  description TEXT NOT NULL DEFAULT '',
  cover_url TEXT,
  event_type VARCHAR(32) NOT NULL DEFAULT 'MEETING',
  starts_at TIMESTAMPTZ NOT NULL,
  ends_at TIMESTAMPTZ,
  timezone VARCHAR(64) NOT NULL DEFAULT 'UTC',
  location_text TEXT,
  meeting_link TEXT,
  allow_plus_one BOOLEAN NOT NULL DEFAULT FALSE,
  is_cancelled BOOLEAN NOT NULL DEFAULT FALSE,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS event_rsvps (
  event_id UUID NOT NULL REFERENCES events(id) ON DELETE CASCADE,
  user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  response VARCHAR(16) NOT NULL CHECK (response IN ('GOING','MAYBE','DECLINED')),
  plus_one_count INT NOT NULL DEFAULT 0,
  reminder_minutes INT,
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  PRIMARY KEY (event_id, user_id)
);

-- 6. COMMUNITIES & CHANNELS
CREATE TABLE IF NOT EXISTS communities (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  name VARCHAR(120) NOT NULL,
  description TEXT NOT NULL DEFAULT '',
  avatar_url TEXT,
  announcement_group_id UUID REFERENCES groups(id) ON DELETE SET NULL,
  owner_id UUID REFERENCES users(id) ON DELETE SET NULL,
  is_discoverable BOOLEAN NOT NULL DEFAULT TRUE,
  is_suspended BOOLEAN NOT NULL DEFAULT FALSE,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS community_groups (
  community_id UUID NOT NULL REFERENCES communities(id) ON DELETE CASCADE,
  group_id UUID NOT NULL REFERENCES groups(id) ON DELETE CASCADE,
  sort_order INT NOT NULL DEFAULT 0,
  PRIMARY KEY (community_id, group_id)
);

CREATE TABLE IF NOT EXISTS community_members (
  community_id UUID NOT NULL REFERENCES communities(id) ON DELETE CASCADE,
  user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  role VARCHAR(24) NOT NULL DEFAULT 'MEMBER' CHECK (role IN ('OWNER','ADMIN','MODERATOR','MEMBER')),
  joined_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  PRIMARY KEY (community_id, user_id)
);

CREATE TABLE IF NOT EXISTS channels (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  name VARCHAR(120) NOT NULL,
  slug VARCHAR(80) UNIQUE,
  description TEXT NOT NULL DEFAULT '',
  avatar_url TEXT,
  category VARCHAR(40) NOT NULL DEFAULT 'NEWS',
  is_public BOOLEAN NOT NULL DEFAULT TRUE,
  is_discoverable BOOLEAN NOT NULL DEFAULT TRUE,
  is_verified BOOLEAN NOT NULL DEFAULT FALSE,
  owner_id UUID REFERENCES users(id) ON DELETE SET NULL,
  followers_count INT NOT NULL DEFAULT 0,
  is_suspended BOOLEAN NOT NULL DEFAULT FALSE,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS channel_admins (
  channel_id UUID NOT NULL REFERENCES channels(id) ON DELETE CASCADE,
  user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  role VARCHAR(20) NOT NULL DEFAULT 'ADMIN',
  PRIMARY KEY (channel_id, user_id)
);

CREATE TABLE IF NOT EXISTS channel_followers (
  channel_id UUID NOT NULL REFERENCES channels(id) ON DELETE CASCADE,
  user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  muted BOOLEAN NOT NULL DEFAULT FALSE,
  followed_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  PRIMARY KEY (channel_id, user_id)
);

CREATE TABLE IF NOT EXISTS channel_posts (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  channel_id UUID NOT NULL REFERENCES channels(id) ON DELETE CASCADE,
  author_id UUID REFERENCES users(id) ON DELETE SET NULL,
  post_type VARCHAR(24) NOT NULL DEFAULT 'TEXT',
  body TEXT,
  media_json JSONB NOT NULL DEFAULT '[]'::jsonb,
  is_pinned BOOLEAN NOT NULL DEFAULT FALSE,
  views_count BIGINT NOT NULL DEFAULT 0,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS channel_reactions (
  post_id UUID NOT NULL REFERENCES channel_posts(id) ON DELETE CASCADE,
  user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  emoji VARCHAR(16) NOT NULL,
  PRIMARY KEY (post_id, user_id)
);

CREATE TABLE IF NOT EXISTS channel_subscriptions (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  channel_id UUID NOT NULL REFERENCES channels(id) ON DELETE CASCADE,
  user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  tier VARCHAR(32) NOT NULL DEFAULT 'STANDARD',
  status VARCHAR(24) NOT NULL DEFAULT 'PENDING_PAYMENT',
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 7. STATUSES (24H STORIES) & CALLS (WEBRTC)
CREATE TABLE IF NOT EXISTS statuses (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  status_type VARCHAR(24) NOT NULL DEFAULT 'TEXT',
  body TEXT,
  media_url TEXT,
  bg_color VARCHAR(16) DEFAULT '#0D2537',
  font_style VARCHAR(24) DEFAULT 'OUTFIT',
  audience VARCHAR(24) NOT NULL DEFAULT 'CONTACTS',
  except_user_ids UUID[] NOT NULL DEFAULT '{}',
  only_user_ids UUID[] NOT NULL DEFAULT '{}',
  mentioned_user_ids UUID[] NOT NULL DEFAULT '{}',
  expires_at TIMESTAMPTZ NOT NULL,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_statuses_expires ON statuses(expires_at);

CREATE TABLE IF NOT EXISTS status_views (
  status_id UUID NOT NULL REFERENCES statuses(id) ON DELETE CASCADE,
  viewer_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  viewed_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  PRIMARY KEY (status_id, viewer_id)
);

CREATE TABLE IF NOT EXISTS status_reactions (
  status_id UUID NOT NULL REFERENCES statuses(id) ON DELETE CASCADE,
  user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  emoji VARCHAR(16) NOT NULL,
  PRIMARY KEY (status_id, user_id)
);

CREATE TABLE IF NOT EXISTS calls (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  conversation_id UUID REFERENCES conversations(id) ON DELETE SET NULL,
  caller_id UUID REFERENCES users(id) ON DELETE SET NULL,
  call_type VARCHAR(16) NOT NULL CHECK (call_type IN ('AUDIO','VIDEO')),
  is_group BOOLEAN NOT NULL DEFAULT FALSE,
  status VARCHAR(24) NOT NULL DEFAULT 'RINGING'
    CHECK (status IN ('RINGING','ACTIVE','ENDED','MISSED','DECLINED','SCHEDULED')),
  scheduled_at TIMESTAMPTZ,
  started_at TIMESTAMPTZ,
  ended_at TIMESTAMPTZ,
  duration_seconds INT NOT NULL DEFAULT 0,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS call_participants (
  call_id UUID NOT NULL REFERENCES calls(id) ON DELETE CASCADE,
  user_id UUID REFERENCES users(id) ON DELETE SET NULL,
  guest_name VARCHAR(80),
  state VARCHAR(24) NOT NULL DEFAULT 'INVITED'
    CHECK (state IN ('INVITED','WAITING','JOINED','LEFT','DECLINED','REMOVED')),
  joined_at TIMESTAMPTZ,
  left_at TIMESTAMPTZ,
  PRIMARY KEY (call_id, guest_name, user_id)
);

CREATE TABLE IF NOT EXISTS call_links (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  code VARCHAR(48) UNIQUE NOT NULL,
  creator_id UUID REFERENCES users(id) ON DELETE SET NULL,
  call_type VARCHAR(16) NOT NULL DEFAULT 'VIDEO',
  require_approval BOOLEAN NOT NULL DEFAULT TRUE,
  allow_guests BOOLEAN NOT NULL DEFAULT TRUE,
  expires_at TIMESTAMPTZ,
  revoked_at TIMESTAMPTZ,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 8. NOTIFICATIONS, BACKUPS, BUSINESS & COMMERCE
CREATE TABLE IF NOT EXISTS notifications (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  category VARCHAR(32) NOT NULL,
  title VARCHAR(160) NOT NULL,
  body TEXT NOT NULL,
  payload_json JSONB NOT NULL DEFAULT '{}'::jsonb,
  read_at TIMESTAMPTZ,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS notification_preferences (
  user_id UUID PRIMARY KEY REFERENCES users(id) ON DELETE CASCADE,
  messages_enabled BOOLEAN NOT NULL DEFAULT TRUE,
  groups_enabled BOOLEAN NOT NULL DEFAULT TRUE,
  mentions_enabled BOOLEAN NOT NULL DEFAULT TRUE,
  mention_all_enabled BOOLEAN NOT NULL DEFAULT TRUE,
  reactions_enabled BOOLEAN NOT NULL DEFAULT TRUE,
  calls_enabled BOOLEAN NOT NULL DEFAULT TRUE,
  channels_enabled BOOLEAN NOT NULL DEFAULT TRUE,
  statuses_enabled BOOLEAN NOT NULL DEFAULT TRUE,
  events_enabled BOOLEAN NOT NULL DEFAULT TRUE,
  security_enabled BOOLEAN NOT NULL DEFAULT TRUE,
  show_preview BOOLEAN NOT NULL DEFAULT TRUE,
  vibrate BOOLEAN NOT NULL DEFAULT TRUE,
  dnd_start VARCHAR(8),
  dnd_end VARCHAR(8),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS backups (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  storage_key TEXT NOT NULL,
  size_bytes BIGINT NOT NULL DEFAULT 0,
  sha256 VARCHAR(64) NOT NULL,
  encrypted BOOLEAN NOT NULL DEFAULT TRUE,
  includes_media BOOLEAN NOT NULL DEFAULT FALSE,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS business_profiles (
  user_id UUID PRIMARY KEY REFERENCES users(id) ON DELETE CASCADE,
  business_name VARCHAR(160) NOT NULL,
  category VARCHAR(60) NOT NULL DEFAULT 'GENERAL',
  description TEXT NOT NULL DEFAULT '',
  address TEXT,
  website TEXT,
  email VARCHAR(255),
  phone_e164 VARCHAR(32),
  hours_json JSONB NOT NULL DEFAULT '{}'::jsonb,
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS catalog_items (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  business_user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  sku VARCHAR(64),
  title VARCHAR(160) NOT NULL,
  description TEXT NOT NULL DEFAULT '',
  collection VARCHAR(80) NOT NULL DEFAULT 'General',
  price_cents BIGINT NOT NULL DEFAULT 0,
  currency VARCHAR(8) NOT NULL DEFAULT 'USD',
  media_urls JSONB NOT NULL DEFAULT '[]'::jsonb,
  in_stock BOOLEAN NOT NULL DEFAULT TRUE,
  is_hidden BOOLEAN NOT NULL DEFAULT FALSE,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS orders (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  business_user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  customer_user_id UUID REFERENCES users(id) ON DELETE SET NULL,
  items_json JSONB NOT NULL,
  total_cents BIGINT NOT NULL,
  currency VARCHAR(8) NOT NULL DEFAULT 'USD',
  status VARCHAR(24) NOT NULL DEFAULT 'PENDING'
    CHECK (status IN ('PENDING','CONFIRMED','PROCESSING','SHIPPED','COMPLETED','CANCELLED','REFUNDED')),
  notes TEXT,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS quick_replies (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  shortcut VARCHAR(40) NOT NULL,
  category VARCHAR(40) NOT NULL DEFAULT 'GENERAL',
  content TEXT NOT NULL,
  UNIQUE (user_id, shortcut)
);

CREATE TABLE IF NOT EXISTS labels (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  name VARCHAR(40) NOT NULL,
  color VARCHAR(16) NOT NULL DEFAULT '#00B8A9'
);

CREATE TABLE IF NOT EXISTS broadcasts (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  business_user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  title VARCHAR(120) NOT NULL,
  body TEXT NOT NULL,
  recipient_count INT NOT NULL DEFAULT 0,
  scheduled_at TIMESTAMPTZ,
  sent_at TIMESTAMPTZ,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 9. REPORTS, MODERATION, AUDIT & SECURITY LOGS
CREATE TABLE IF NOT EXISTS reports (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  reporter_id UUID REFERENCES users(id) ON DELETE SET NULL,
  target_type VARCHAR(24) NOT NULL CHECK (target_type IN ('USER','GROUP','COMMUNITY','CHANNEL','MESSAGE','STATUS','LINK')),
  target_id UUID NOT NULL,
  reason VARCHAR(80) NOT NULL,
  details TEXT,
  severity VARCHAR(16) NOT NULL DEFAULT 'MEDIUM' CHECK (severity IN ('LOW','MEDIUM','HIGH','CRITICAL')),
  status VARCHAR(24) NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN','IN_REVIEW','RESOLVED','DISMISSED')),
  assigned_to UUID REFERENCES users(id) ON DELETE SET NULL,
  resolution_note TEXT,
  resolved_at TIMESTAMPTZ,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS audit_logs (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  actor_id UUID REFERENCES users(id) ON DELETE SET NULL,
  action VARCHAR(80) NOT NULL,
  entity_type VARCHAR(40),
  entity_id VARCHAR(80),
  details_json JSONB NOT NULL DEFAULT '{}'::jsonb,
  ip_address INET,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_audit_created ON audit_logs(created_at DESC);

CREATE TABLE IF NOT EXISTS security_logs (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id UUID REFERENCES users(id) ON DELETE CASCADE,
  event_type VARCHAR(60) NOT NULL,
  ip_address INET,
  user_agent TEXT,
  details_json JSONB NOT NULL DEFAULT '{}'::jsonb,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS platform_settings (
  key VARCHAR(80) PRIMARY KEY,
  value_json JSONB NOT NULL,
  updated_by UUID REFERENCES users(id) ON DELETE SET NULL,
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
