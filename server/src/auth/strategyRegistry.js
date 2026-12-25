/**
 * Digital Chat — Modular Passport.js Auth Provider & Strategy Registry
 *
 * Each provider explicitly declares required env/config keys and CANNOT be enabled
 * unless all required fields are configured. Secrets never leave the server.
 */

export const PROVIDER_CATALOG = [
  { id: 'local', displayName: 'Email / Phone / Username', protocol: 'LOCAL', requiredKeys: [] },
  { id: 'google', displayName: 'Google OAuth 2.0', protocol: 'OAUTH2', requiredKeys: ['clientId', 'clientSecret', 'callbackUrl'] },
  { id: 'apple', displayName: 'Apple Sign-In', protocol: 'OIDC', requiredKeys: ['clientId', 'teamId', 'keyId', 'privateKey', 'callbackUrl'] },
  { id: 'github', displayName: 'GitHub OAuth', protocol: 'OAUTH2', requiredKeys: ['clientId', 'clientSecret', 'callbackUrl'] },
  { id: 'facebook', displayName: 'Facebook Login', protocol: 'OAUTH2', requiredKeys: ['clientId', 'clientSecret', 'callbackUrl'] },
  { id: 'microsoft', displayName: 'Microsoft Identity', protocol: 'OIDC', requiredKeys: ['clientId', 'clientSecret', 'callbackUrl'] },
  { id: 'discord', displayName: 'Discord OAuth', protocol: 'OAUTH2', requiredKeys: ['clientId', 'clientSecret', 'callbackUrl'] },
  { id: 'linkedin', displayName: 'LinkedIn OIDC', protocol: 'OIDC', requiredKeys: ['clientId', 'clientSecret', 'callbackUrl'] },
  { id: 'x', displayName: 'X / Twitter OAuth 2.0', protocol: 'OAUTH2', requiredKeys: ['clientId', 'clientSecret', 'callbackUrl'] },
  { id: 'gitlab', displayName: 'GitLab OAuth', protocol: 'OAUTH2', requiredKeys: ['clientId', 'clientSecret', 'callbackUrl'] },
  { id: 'slack', displayName: 'Slack OpenID', protocol: 'OIDC', requiredKeys: ['clientId', 'clientSecret', 'callbackUrl'] },
  { id: 'yahoo', displayName: 'Yahoo OpenID', protocol: 'OIDC', requiredKeys: ['clientId', 'clientSecret', 'callbackUrl'] },
  { id: 'amazon', displayName: 'Amazon Login', protocol: 'OAUTH2', requiredKeys: ['clientId', 'clientSecret', 'callbackUrl'] },
  { id: 'oidc', displayName: 'Generic OpenID Connect', protocol: 'OIDC', requiredKeys: ['issuer', 'clientId', 'clientSecret', 'callbackUrl'] },
];

export function readEnvProviderConfig(providerId) {
  const prefix = `OAUTH_${providerId.toUpperCase()}_`;
  return {
    enabled: process.env[`${prefix}ENABLED`] === 'true',
    issuer: process.env[`${prefix}ISSUER`] || '',
    clientId: process.env[`${prefix}CLIENT_ID`] || '',
    clientSecret: process.env[`${prefix}CLIENT_SECRET`] || '',
    teamId: process.env[`${prefix}TEAM_ID`] || '',
    keyId: process.env[`${prefix}KEY_ID`] || '',
    privateKey: process.env[`${prefix}PRIVATE_KEY`] || '',
    callbackUrl: process.env[`${prefix}CALLBACK_URL`] || '',
  };
}

export function validateProviderConfig(providerId, config = {}) {
  const descriptor = PROVIDER_CATALOG.find((p) => p.id === providerId);
  if (!descriptor) {
    return { valid: false, missing: ['unknown_provider'] };
  }
  const missing = descriptor.requiredKeys.filter((k) => !config[k] || String(config[k]).trim() === '');
  return { valid: missing.length === 0, missing, descriptor };
}

export function toPublicProviderDescriptor(row) {
  const meta = PROVIDER_CATALOG.find((p) => p.id === row.id);
  const envCfg = readEnvProviderConfig(row.id);
  const validation = validateProviderConfig(row.id, { ...envCfg, ...(row.config_json || {}) });
  return {
    id: row.id,
    displayName: row.display_name || meta?.displayName || row.id,
    protocol: row.protocol || meta?.protocol || 'OAUTH2',
    enabled: Boolean(row.enabled && (row.id === 'local' || validation.valid)),
    configured: row.id === 'local' ? true : validation.valid,
    status: row.id === 'local' ? 'ACTIVE' : validation.valid ? (row.enabled ? 'ACTIVE' : 'DISABLED') : 'NOT_CONFIGURED',
    missingKeys: validation.missing,
    lastError: row.last_error || null,
  };
}
