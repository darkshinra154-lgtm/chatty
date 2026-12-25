-- Digital Chat — Initial Platform Seed (001_seed.sql)
-- Seeds Passport.js provider registry metadata and default platform settings.
-- No hardcoded passwords or admin secrets are inserted here.

INSERT INTO auth_providers (id, display_name, protocol, enabled, status, config_json) VALUES
  ('local', 'Email / Phone / Username', 'LOCAL', TRUE, 'ACTIVE', '{}'::jsonb),
  ('google', 'Google OAuth 2.0', 'OAUTH2', FALSE, 'NOT_CONFIGURED', '{"scope":["openid","email","profile"]}'::jsonb),
  ('apple', 'Apple Sign-In', 'OIDC', FALSE, 'NOT_CONFIGURED', '{"scope":["name","email"]}'::jsonb),
  ('github', 'GitHub OAuth', 'OAUTH2', FALSE, 'NOT_CONFIGURED', '{"scope":["user:email"]}'::jsonb),
  ('facebook', 'Facebook Login', 'OAUTH2', FALSE, 'NOT_CONFIGURED', '{"scope":["email","public_profile"]}'::jsonb),
  ('microsoft', 'Microsoft Identity', 'OIDC', FALSE, 'NOT_CONFIGURED', '{"scope":["openid","email","profile"]}'::jsonb),
  ('discord', 'Discord OAuth', 'OAUTH2', FALSE, 'NOT_CONFIGURED', '{"scope":["identify","email"]}'::jsonb),
  ('linkedin', 'LinkedIn OIDC', 'OIDC', FALSE, 'NOT_CONFIGURED', '{"scope":["openid","profile","email"]}'::jsonb),
  ('x', 'X / Twitter OAuth 2.0', 'OAUTH2', FALSE, 'NOT_CONFIGURED', '{"scope":["users.read","tweet.read"]}'::jsonb),
  ('gitlab', 'GitLab OAuth', 'OAUTH2', FALSE, 'NOT_CONFIGURED', '{"scope":["read_user"]}'::jsonb),
  ('slack', 'Slack OpenID', 'OIDC', FALSE, 'NOT_CONFIGURED', '{"scope":["openid","email","profile"]}'::jsonb),
  ('yahoo', 'Yahoo OpenID', 'OIDC', FALSE, 'NOT_CONFIGURED', '{"scope":["openid","email","profile"]}'::jsonb),
  ('amazon', 'Amazon Login', 'OAUTH2', FALSE, 'NOT_CONFIGURED', '{"scope":["profile"]}'::jsonb),
  ('oidc', 'Generic OpenID Connect', 'OIDC', FALSE, 'NOT_CONFIGURED', '{"scope":["openid","email","profile"]}'::jsonb)
ON CONFLICT (id) DO NOTHING;

INSERT INTO platform_settings (key, value_json) VALUES
  ('maintenance_mode', '{"enabled":false,"message":""}'::jsonb),
  ('app_version', '{"minAndroidVersion":"1.0.0","latestAndroidVersion":"1.0.0"}'::jsonb),
  ('registration', '{"allowEmail":true,"allowPhone":true,"allowUsername":true}'::jsonb),
  ('message_limits', '{"editWindowSeconds":900,"deleteForEveryoneSeconds":172800,"maxUploadMb":50}'::jsonb)
ON CONFLICT (key) DO NOTHING;
