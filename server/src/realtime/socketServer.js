import jwt from 'jsonwebtoken';
import { Server as SocketIOServer } from 'socket.io';
import { env } from '../config/env.js';
import { query } from '../database/pool.js';

let ioInstance = null;

export function getIO() {
  return ioInstance;
}

export function initRealtime(httpServer) {
  const io = new SocketIOServer(httpServer, {
    cors: {
      origin: env.allowedOrigins,
      credentials: true,
    },
    transports: ['websocket', 'polling'],
  });

  // Authenticate every socket connection with JWT access token
  io.use(async (socket, next) => {
    try {
      const token =
        socket.handshake.auth?.token ||
        (socket.handshake.headers.authorization || '').replace(/^Bearer\s+/i, '');
      if (!token) return next(new Error('AUTH_REQUIRED'));
      const payload = jwt.verify(token, env.jwtAccessSecret);
      socket.userId = payload.sub;
      socket.userRole = payload.role;
      return next();
    } catch {
      return next(new Error('INVALID_TOKEN'));
    }
  });

  io.on('connection', async (socket) => {
    const userId = socket.userId;
    socket.join(`user:${userId}`);

    // Mark user online (respecting privacy broadcast on read)
    await query(
      'UPDATE user_profiles SET is_online = TRUE, last_seen_at = NOW() WHERE user_id = $1',
      [userId],
    ).catch(() => {});
    socket.broadcast.emit('presence:update', { userId, isOnline: true, at: new Date().toISOString() });

    // Join conversation rooms owned by this member
    socket.on('conversation:join', async (conversationId) => {
      if (!conversationId) return;
      const member = await query(
        'SELECT 1 FROM conversation_members WHERE conversation_id = $1 AND user_id = $2',
        [conversationId, userId],
      ).catch(() => ({ rowCount: 0 }));
      if (member.rowCount > 0) socket.join(`conv:${conversationId}`);
    });

    socket.on('typing:start', ({ conversationId }) => {
      if (conversationId) socket.to(`conv:${conversationId}`).emit('typing:start', { conversationId, userId });
    });

    socket.on('typing:stop', ({ conversationId }) => {
      if (conversationId) socket.to(`conv:${conversationId}`).emit('typing:stop', { conversationId, userId });
    });

    // WebRTC Signaling Relay (Offer / Answer / ICE / Waiting Room / Hand Raise)
    const relayCallEvent = (event) => (payload = {}) => {
      if (payload.targetUserId) {
        io.to(`user:${payload.targetUserId}`).emit(event, { ...payload, fromUserId: userId });
      } else if (payload.callId) {
        socket.to(`call:${payload.callId}`).emit(event, { ...payload, fromUserId: userId });
      }
    };

    socket.on('call:join_room', ({ callId }) => {
      if (callId) socket.join(`call:${callId}`);
    });
    socket.on('call:offer', relayCallEvent('call:offer'));
    socket.on('call:answer', relayCallEvent('call:answer'));
    socket.on('call:ice', relayCallEvent('call:ice'));
    socket.on('call:hand_raise', relayCallEvent('call:hand_raise'));
    socket.on('call:screen_share', relayCallEvent('call:screen_share'));
    socket.on('call:end', relayCallEvent('call:end'));

    socket.on('disconnect', async () => {
      await query(
        'UPDATE user_profiles SET is_online = FALSE, last_seen_at = NOW() WHERE user_id = $1',
        [userId],
      ).catch(() => {});
      socket.broadcast.emit('presence:update', { userId, isOnline: false, at: new Date().toISOString() });
    });
  });

  ioInstance = io;
  return io;
}
