import test from 'node:test';
import assert from 'node:assert/strict';
import crypto from 'node:crypto';
import {
  hashPassword,
  verifyPassword,
  passwordPolicyCheck,
  verifyPkceS256,
  generateOtp,
} from '../src/utils/crypto.js';
import { evaluateGroupScope } from '../src/middleware/permissions.js';
import { validateProviderConfig } from '../src/auth/strategyRegistry.js';
import { isAllowedMime, createSignedMediaToken, verifySignedMediaToken } from '../src/storage/storageAdapter.js';

test('scrypt password hashing & verification', async () => {
  const hash = await hashPassword('StrongPass123');
  assert.ok(hash.startsWith('scrypt$'));
  assert.equal(await verifyPassword('StrongPass123', hash), true);
  assert.equal(await verifyPassword('WrongPass123', hash), false);
});

test('password policy rejects weak passwords', () => {
  assert.equal(passwordPolicyCheck('short').valid, false);
  assert.equal(passwordPolicyCheck('alllowercase1').valid, false);
  assert.equal(passwordPolicyCheck('GoodPass1').valid, true);
});

test('PKCE S256 verification succeeds and rejects tampering', () => {
  const verifier = 'digital_chat_pkce_verifier_1234567890';
  const challenge = crypto.createHash('sha256').update(verifier).digest('base64url');
  assert.equal(verifyPkceS256(verifier, challenge), true);
  assert.equal(verifyPkceS256('tampered_verifier_1234567890', challenge), false);
});

test('group permission scope enforces role hierarchy and mute state', () => {
  assert.equal(evaluateGroupScope('ADMINS', 'MEMBER'), false);
  assert.equal(evaluateGroupScope('ADMINS', 'ADMIN'), true);
  assert.equal(evaluateGroupScope('OWNER', 'ADMIN'), false);
  assert.equal(evaluateGroupScope('OWNER', 'OWNER'), true);
  assert.equal(evaluateGroupScope('ALL', 'RESTRICTED'), false);
  const futureMute = new Date(Date.now() + 60_000).toISOString();
  assert.equal(evaluateGroupScope('ALL', 'MEMBER', futureMute), false);
});

test('Passport provider registry blocks enabling unconfigured providers', () => {
  const bad = validateProviderConfig('google', { clientId: 'only-id' });
  assert.equal(bad.valid, false);
  assert.ok(bad.missing.includes('clientSecret'));
  const ok = validateProviderConfig('google', {
    clientId: 'id',
    clientSecret: 'secret',
    callbackUrl: 'https://example.com/callback',
  });
  assert.equal(ok.valid, true);
});

test('OTP generation & signed media URL token round-trip', () => {
  const otp = generateOtp(6);
  assert.match(otp, /^\d{6}$/);
  assert.equal(isAllowedMime('image/png'), true);
  assert.equal(isAllowedMime('application/x-msdownload'), false);
  const token = createSignedMediaToken('file-1', 'user-1', 60);
  const parsed = verifySignedMediaToken(token);
  assert.deepEqual(parsed, { mediaId: 'file-1', userId: 'user-1' });
  assert.equal(verifySignedMediaToken(token + 'x'), null);
});
