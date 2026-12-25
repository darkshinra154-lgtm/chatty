# Digital Chat — ديجيتال شات

An independent, self-hosted real-time social messaging platform built with:
- **Native Android App (`/app`)**: Kotlin, Jetpack Compose, Material 3, Room offline-first database & outbox queue, DataStore preferences, Retrofit/Moshi, OkHttp WebSocket, full **Arabic (RTL)** & **English (LTR)** support, custom Light/Dark/System themes, and local bundled Google Fonts (`Outfit`, `Plus Jakarta Sans`, `Cairo`).
- **Independent Node.js Backend (`/server`)**: Node.js 22 LTS (ES Modules), Express, **Passport.js** modular strategy registry, **PostgreSQL**, **Socket.IO**, WebRTC signaling, local / S3-compatible MinIO storage adapter, RBAC middleware, Zod validation, rate limiting, and OpenAPI 3.1 contract.
- **Standalone Web Owner/Admin Dashboard (`/admin`)**: Separate RBAC-protected console for managing users, groups, communities, channels, reports, analytics, audit logs, and Passport auth providers.
- **Infrastructure (`/infrastructure`, `/scripts`, `docker-compose.yml`)**: PostgreSQL 16, MinIO object storage, `coturn` STUN/TURN server, backup & restore shell scripts.

**Zero Firebase. Zero Supabase. Zero FCM.**

## Quick Start (Self-Hosted Server)

1. Copy environment variables:
   ```bash
   cp server/.env.example server/.env
   ```
   Set strong values for `POSTGRES_PASSWORD`, `JWT_ACCESS_SECRET`, `JWT_REFRESH_SECRET`, and any optional OAuth/SMTP/SMS providers.
2. Start PostgreSQL, MinIO, coturn, backend server, and admin dashboard:
   ```bash
   docker compose up -d
   ```
3. Or run Node.js server locally for development:
   ```bash
   cd server
   npm install
   npm run migrate
   npm run seed
   npm run dev
   ```
4. Check health:
   ```bash
   curl http://localhost:3000/health
   ```
5. Build the Android app:
   ```bash
   ./gradlew :app:assembleDebug
   ```
   Inside the Android app, open **Settings → Server Connection** and point to your server URL (default `http://10.0.2.2:3000` for Android Emulator).

See `/docs/` for full specifications, Feature Catalog, Traceability Matrix, Database Design, API Spec, Authentication Design, and Security Plan.
