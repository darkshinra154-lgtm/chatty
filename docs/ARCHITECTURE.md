# Digital Chat — System Architecture (`ARCHITECTURE.md`)

```text
┌─────────────────────────────────────────────────────────────────────────┐
│                    Native Android App (Kotlin + Compose)                │
│  Material 3 • Arabic RTL / English LTR • Offline-First Room DB + Outbox │
│  Retrofit/Moshi REST Client • OkHttp WebSocket • Keystore Token Storage │
│  Adaptive Launcher Icon • Deep Links (OAuth PKCE & Invite QR)           │
└───────────────────────────────┬─────────────────────────────────────────┘
                                │ HTTPS REST (/api/v1/*) + WSS (Socket.IO)
                                │ WebRTC Signaling + DTLS-SRTP Media
┌───────────────────────────────▼─────────────────────────────────────────┐
│                  Independent Node.js LTS Server (/server)               │
│  Express ES Modules • Passport.js Strategy Registry • RBAC Middleware   │
│  Rate Limiter • Zod Validation • Central Error Handler • Winston Logger │
│  Socket.IO Realtime Gateway • WebRTC Signaling • Cron Expiry Worker     │
└───────┬───────────────────────┬──────────────────────────┬──────────────┘
        │                       │                          │
┌───────▼────────┐   ┌──────────▼──────────┐    ┌──────────▼──────────┐
│   PostgreSQL   │   │  Storage Adapter    │    │   coturn STUN/TURN  │
│  (Migrations,  │   │ Local Dev / MinIO   │    │  Self-Hosted NAT    │
│   Seeds, FK,   │   │  S3-Compatible      │    │  Traversal Server   │
│   Indexes)     │   │  Private Signed URLs│    │                     │
└────────────────┘   └─────────────────────┘    └─────────────────────┘
                                ▲
┌───────────────────────────────┴─────────────────────────────────────────┐
│                  Web Owner & Admin Dashboard (/admin)                   │
│   Strict RBAC (PLATFORM_OWNER / PLATFORM_ADMIN / MODERATOR / SUPPORT)   │
│   Auth Provider Registry • Reports Queue • Analytics • Audit Logs       │
└─────────────────────────────────────────────────────────────────────────┘
```

## Key Architectural Guarantees

1. **Zero BaaS Lock-In:** No Firebase, no Firestore, no Supabase, no FCM.
2. **Server-Enforced Permissions:** Every group, community, channel, privacy, block, restricted-chat, and platform-admin check executes in PostgreSQL-backed middleware before mutating or returning data.
3. **Offline-First Android Client:** Every user action writes to Room first (`PENDING` status with UUID idempotency key) and syncs when connected to the Node.js server.
4. **Honest Connection State:** When the backend server is unreachable, the UI surfaces a clear offline/standalone banner while keeping all local screens, drafts, and settings usable.
5. **Independent Deployment:** All backend services launch via `docker compose up -d` on any Linux VPS.
