import dotenv from 'dotenv';
import crypto from 'node:crypto';
import path from 'node:path';

dotenv.config();

const runtimeJwtAccessSecret = process.env.JWT_ACCESS_SECRET || crypto.randomBytes(48).toString('hex');
const runtimeJwtRefreshSecret = process.env.JWT_REFRESH_SECRET || crypto.randomBytes(48).toString('hex');

export const env = {
  nodeEnv: process.env.NODE_ENV || 'development',
  isProd: process.env.NODE_ENV === 'production',
  port: Number(process.env.PORT || 3000),
  appBaseUrl: process.env.APP_BASE_URL || 'http://localhost:3000',
  androidDeepLink: process.env.ANDROID_DEEP_LINK_SCHEME || 'digitalchat://auth/callback',
  allowedOrigins: (process.env.ALLOWED_ORIGINS || 'http://localhost:3000,http://localhost:5173,http://10.0.2.2:3000')
    .split(',')
    .map((s) => s.trim())
    .filter(Boolean),
  databaseUrl: process.env.DATABASE_URL || '',
  jwtAccessSecret: runtimeJwtAccessSecret,
  jwtRefreshSecret: runtimeJwtRefreshSecret,
  jwtAccessTtl: process.env.JWT_ACCESS_TTL || '15m',
  jwtRefreshTtlDays: Number(process.env.JWT_REFRESH_TTL_DAYS || 30),
  storageDriver: process.env.STORAGE_DRIVER || 'local',
  localStorageDir: path.resolve(process.env.LOCAL_STORAGE_DIR || './uploads'),
  maxUploadBytes: Number(process.env.MAX_UPLOAD_MB || 50) * 1024 * 1024,
  platformOwnerEmail: process.env.PLATFORM_OWNER_EMAIL || '',
  platformOwnerPasscode: process.env.PLATFORM_OWNER_PASSCODE || '',
  stunUrls: (process.env.STUN_URLS || 'stun:stun.l.google.com:19302').split(',').map((s) => s.trim()).filter(Boolean),
  turnUrls: (process.env.TURN_URLS || '').split(',').map((s) => s.trim()).filter(Boolean),
  turnUsername: process.env.TURN_USERNAME || '',
  turnCredential: process.env.TURN_CREDENTIAL || '',
  pushProvider: process.env.PUSH_PROVIDER || 'none',
  pushEndpointUrl: process.env.PUSH_ENDPOINT_URL || '',
  aiProvider: process.env.AI_PROVIDER || 'disabled',
  aiApiEndpoint: process.env.AI_API_ENDPOINT || '',
  aiApiKey: process.env.AI_API_KEY || '',
  smtp: {
    host: process.env.SMTP_HOST || '',
    port: Number(process.env.SMTP_PORT || 587),
    secure: process.env.SMTP_SECURE === 'true',
    user: process.env.SMTP_USER || '',
    pass: process.env.SMTP_PASS || '',
    from: process.env.SMTP_FROM || 'noreply@digitalchat.local',
  },
  sms: {
    provider: process.env.SMS_PROVIDER || 'disabled',
    apiUrl: process.env.SMS_API_URL || '',
    apiKey: process.env.SMS_API_KEY || '',
    senderId: process.env.SMS_SENDER_ID || 'DigitalChat',
  },
};
