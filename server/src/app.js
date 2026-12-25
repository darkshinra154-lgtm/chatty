import express from 'express';
import cors from 'cors';
import helmet from 'helmet';
import rateLimit from 'express-rate-limit';
import { env } from './config/env.js';
import { configurePassport } from './auth/passport.js';
import { checkDatabaseHealth } from './database/pool.js';
import { checkStorageHealth } from './storage/storageAdapter.js';
import { getIO } from './realtime/socketServer.js';
import { errorHandler } from './utils/errors.js';
import authRoutes from './modules/auth/auth.routes.js';
import conversationRoutes from './modules/conversations/conversations.routes.js';
import messageRoutes from './modules/messages/messages.routes.js';
import groupRoutes from './modules/groups/groups.routes.js';
import contactRoutes from './modules/contacts/contacts.routes.js';
import socialRoutes from './modules/social/social.routes.js';
import businessRoutes from './modules/business/business.routes.js';
import adminRoutes from './modules/admin/admin.routes.js';
import platformRoutes from './modules/platform/platform.routes.js';
import extensionsRoutes from './modules/extensions/extensions.routes.js';

export function createApp() {
  const app = express();
  app.set('trust proxy', 1);

  app.use(helmet());
  app.use(cors({
    origin: env.allowedOrigins,
    credentials: true,
    methods: ['GET', 'POST', 'PUT', 'PATCH', 'DELETE', 'OPTIONS'],
  }));
  app.use(express.json({ limit: '5mb' }));

  const globalLimiter = rateLimit({
    windowMs: 60_000,
    max: 180,
    standardHeaders: true,
    legacyHeaders: false,
  });
  const authLimiter = rateLimit({
    windowMs: 15 * 60_000,
    max: 40,
    standardHeaders: true,
    legacyHeaders: false,
  });

  app.use(globalLimiter);
  app.use(configurePassport().initialize());

  app.get('/health', async (_req, res) => {
    const [db, storage] = await Promise.all([checkDatabaseHealth(), checkStorageHealth()]);
    res.json({
      ok: db.status === 'ok' && storage.status === 'ok',
      service: 'digital-chat-server',
      timestamp: new Date().toISOString(),
      database: db,
      storage,
      realtime: getIO() ? 'ok' : 'not_initialized',
      pushProvider: env.pushProvider,
    });
  });

  app.get('/api/v1/openapi.json', (_req, res) => {
    res.json({
      openapi: '3.1.0',
      info: { title: 'Digital Chat API', version: '1.3.0' },
      servers: [{ url: `${env.appBaseUrl}/api/v1` }],
      paths: {
        '/auth/providers': { get: { summary: 'List Passport.js providers' } },
        '/auth/register': { post: { summary: 'Register account' } },
        '/auth/login': { post: { summary: 'Passport Local login' } },
        '/auth/otp/request': { post: { summary: 'Request OTP code' } },
        '/auth/otp/verify': { post: { summary: 'Verify OTP code' } },
        '/auth/refresh': { post: { summary: 'Rotate refresh token' } },
        '/contacts': { get: { summary: 'List contacts' }, post: { summary: 'Add contact' } },
        '/blocks': { get: { summary: 'List blocked users' } },
        '/privacy': { get: { summary: 'Get privacy settings' }, patch: { summary: 'Update privacy settings' } },
        '/conversations': { get: { summary: 'List filtered conversations' } },
        '/conversations/{id}/messages': { get: { summary: 'List messages' }, post: { summary: 'Send message' } },
        '/messages/{id}': { patch: { summary: 'Edit message' }, delete: { summary: 'Delete message (me/everyone)' } },
        '/messages/{id}/forward': { post: { summary: 'Forward message (enforces restricted chats)' } },
        '/groups': { post: { summary: 'Create group' } },
        '/groups/{id}/permissions': { put: { summary: 'Update 26 granular permissions' } },
        '/polls': { post: { summary: 'Create poll' } },
        '/events': { get: { summary: 'List events' }, post: { summary: 'Create event' } },
        '/business/profile': { get: { summary: 'Get business profile' }, put: { summary: 'Update business profile' } },
        '/business/orders': { get: { summary: 'List orders' }, post: { summary: 'Create order' } },
        '/security/devices': { get: { summary: 'List linked devices' } },
        '/security/passkeys': { get: { summary: 'List passkeys' } },
        '/security/totp/recovery-codes': { post: { summary: 'Generate 2FA recovery codes' } },
        '/channels/{id}/posts': { get: { summary: 'List channel posts' }, post: { summary: 'Publish post' } },
        '/stickers': { get: { summary: 'List stickers' }, post: { summary: 'Create custom sticker' } },
        '/notifications/preferences': { patch: { summary: 'Update DND & UnifiedPush preferences' } },
        '/account/export': { post: { summary: 'Export account JSON digest' } },
        '/account/deactivate': { post: { summary: 'Pause/deactivate account' } },
        '/account': { delete: { summary: 'Delete account' } },
        '/admin/overview': { get: { summary: 'Owner/Admin analytics overview' } },
        '/admin/providers': { get: { summary: 'Manage Passport providers' } },
      },
    });
  });

  app.use('/api/v1/auth', authLimiter, authRoutes);
  app.use('/api/v1/conversations', conversationRoutes);
  app.use('/api/v1/messages', messageRoutes);
  app.use('/api/v1/groups', groupRoutes);
  app.use('/api/v1/admin', adminRoutes);
  app.use('/api/v1', contactRoutes);
  app.use('/api/v1', socialRoutes);
  app.use('/api/v1', businessRoutes);
  app.use('/api/v1', platformRoutes);
  app.use('/api/v1', extensionsRoutes);

  app.use((_req, res) => {
    res.status(404).json({ ok: false, error: { code: 'NOT_FOUND', message: 'Endpoint not found' } });
  });
  app.use(errorHandler);
  return app;
}
