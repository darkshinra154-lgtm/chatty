import http from 'node:http';
import { createApp } from './app.js';
import { env } from './config/env.js';
import { initRealtime } from './realtime/socketServer.js';
import { query } from './database/pool.js';

const app = createApp();
const server = http.createServer(app);
initRealtime(server);

// Background expiry job: purge expired 24h statuses and disappearing messages every 15 minutes
setInterval(async () => {
  try {
    await query('DELETE FROM statuses WHERE expires_at <= NOW()');
    await query('DELETE FROM messages WHERE expires_at IS NOT NULL AND expires_at <= NOW()');
  } catch (err) {
    console.warn('[worker:expiry]', err.message);
  }
}, 15 * 60 * 1000).unref();

server.listen(env.port, () => {
  console.log(`[digital-chat-server] listening on port ${env.port} (${env.nodeEnv})`);
  console.log(`[digital-chat-server] health check: ${env.appBaseUrl}/health`);
});
