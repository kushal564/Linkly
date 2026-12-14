# Linkly — Production-Ready URL Shortener & Analytics Platform

Linkly is a full-stack SaaS URL shortening, redirection, QR code generation, and click analytics platform built with **Spring Boot 3.5 (Java 21)**, **PostgreSQL**, **Redis**, **Flyway**, and **React 18 + TypeScript + Tailwind CSS**.

---

## Architecture Overview

```
React + TypeScript SPA (Vite / Nginx)
           │  REST + JWT Bearer Auth
           ▼
Spring Boot 3.5 API & Redirect Engine
  ├── Security & Rate Limiting (BCrypt, JWT + Refresh Token Rotation, Token Bucket)
  ├── URL Management & Base62 Short Code Generator (Collision-checked + DB unique constraint)
  ├── Cache-Aside Redirect Engine (Redis -> PostgreSQL fallback, HTTP 302)
  ├── Async Analytics Pipeline (Spring Events -> Privacy-hashed Visitors + UA Parsing)
  ├── QR Code Service (ZXing PNG generation)
  └── Admin Moderation & Platform Monitoring
           │                    │
           ▼                    ▼
     PostgreSQL 16           Redis 7
   (Flyway-managed)     (URL Mapping Cache)
```

For full entity relationships and package breakdown, see [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md).

---

## Core Features

- **Authentication & Security**: User registration, login, JWT access tokens, refresh token rotation with reuse detection, logout, forgot/reset password flow, BCrypt password hashing, RBAC (`USER` / `ADMIN`), IDOR ownership checks, malicious URL scheme protection (`javascript:`, `file:`, `data:`), and per-IP rate limiting.
- **URL Shortening**: Base62 short code generation with collision handling, optional custom aliases, expiration dates, link metadata (`title`, `description`), activate/deactivate toggles, search, status filtering, and pagination.
- **Fast Redirection (`GET /{shortCode}`)**: Redis cache-aside lookup with TTL aligned to link expiration, graceful PostgreSQL fallback when Redis is unavailable, HTTP 302 redirect, and styled HTTP 404/410 error pages for invalid, expired, or disabled links.
- **Analytics System**: Tracks total clicks, privacy-conscious hashed unique visitors (no raw IPs persisted), daily timelines, device types, browsers, operating systems, referrers, and trusted geolocation headers when available.
- **QR Code Generation**: Preview and download PNG QR codes for any shortened URL (`GET /api/urls/{id}/qr`).
- **Admin Dashboard**: View registered users, inspect all platform links, disable/re-enable suspicious links, delete inappropriate links, and monitor platform-wide statistics.
- **Modern SaaS UI**: Responsive light/dark mode interface with Recharts visualizations, React Hook Form + Zod validation, loading/empty/error states, and toast notifications.

---

## Tech Stack

- **Backend**: Java 21, Spring Boot 3.5, Spring Web, Spring Data JPA, Spring Security, JJWT, PostgreSQL, Redis, Flyway, ZXing, SpringDoc OpenAPI, Actuator, Lombok, JUnit 5, Mockito, Testcontainers.
- **Frontend**: React 18, TypeScript, Vite, Tailwind CSS, React Router, Axios, TanStack Query, Recharts, React Hook Form, Zod, Lucide React, Vitest, Testing Library.
- **Infrastructure**: Docker, Docker Compose, Nginx, PostgreSQL 16, Redis 7.

---

## Prerequisites

- **Docker & Docker Compose** (recommended for one-command startup)
- Or for local development without containers:
  - Java 21
  - Node.js 20+
  - PostgreSQL 16 & Redis 7

---

## Docker Setup (Recommended)

1. Copy `.env.example` to `.env` and adjust secrets if desired:
   ```bash
   cp .env.example .env
   ```
2. Build and start the entire stack (PostgreSQL, Redis, Backend, Frontend):
   ```bash
   docker compose up --build
   ```
3. Open the services:
   - **Frontend App**: http://localhost:3000
   - **Backend API & Redirects**: http://localhost:8080
   - **Swagger / OpenAPI Docs**: http://localhost:8080/swagger-ui.html
   - **Actuator Health**: http://localhost:8080/actuator/health

---

## Local Development Setup

### Backend
```bash
cd backend
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
```
(On Windows PowerShell: `.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=dev"`)

Run backend tests:
```bash
cd backend
./mvnw test
```

### Frontend
```bash
cd frontend
npm install
npm run dev
```
The Vite dev server starts on http://localhost:5173 and proxies `/api/*` to `http://localhost:8080`.

Run frontend build & tests:
```bash
cd frontend
npm run build
npm test
```

---

## Environment Variables

| Variable | Description | Default |
| --- | --- | --- |
| `DB_NAME` | PostgreSQL database name | `linkly` |
| `DB_USERNAME` | PostgreSQL username | `linkly` |
| `DB_PASSWORD` | PostgreSQL password | _(required in `.env`)_ |
| `DB_PORT` | PostgreSQL host port | `5432` |
| `REDIS_HOST` | Redis hostname | `localhost` |
| `REDIS_PORT` | Redis port | `6379` |
| `BACKEND_PORT` | Backend HTTP port | `8080` |
| `FRONTEND_PORT` | Frontend HTTP port | `3000` |
| `PUBLIC_BASE_URL` | Public base URL used for generated short links | `http://localhost:8080` |
| `APP_FRONTEND_URL` | Frontend origin for CORS and redirect error links | `http://localhost:3000` |
| `JWT_SECRET` | Base64-encoded HMAC secret (>= 32 bytes) | _(required in `.env`)_ |
| `JWT_ACCESS_EXPIRATION_MS` | Access token TTL in ms | `900000` (15m) |
| `JWT_REFRESH_EXPIRATION_MS` | Refresh token TTL in ms | `604800000` (7d) |
| `VISITOR_HASH_SALT` | Salt for anonymizing visitor hashes | _(required in `.env`)_ |
| `EXPOSE_RESET_TOKEN` | Return reset token in forgot-password response (dev only) | `false` |

---

## API Documentation

Interactive Swagger UI is available when the backend is running:
- **Swagger UI**: `http://localhost:8080/swagger-ui.html`
- **OpenAPI JSON**: `http://localhost:8080/v3/api-docs`

### Key Endpoints
- **Auth**: `POST /api/auth/register`, `POST /api/auth/login`, `POST /api/auth/refresh`, `POST /api/auth/logout`, `POST /api/auth/forgot-password`, `POST /api/auth/reset-password`
- **Public Shortener**: `POST /api/public/shorten`
- **URLs**: `POST /api/urls`, `GET /api/urls`, `GET /api/urls/{id}`, `PUT /api/urls/{id}`, `DELETE /api/urls/{id}`, `PATCH /api/urls/{id}/status`
- **QR Code**: `GET /api/urls/{id}/qr`
- **Analytics**: `GET /api/analytics/overview`, `GET /api/analytics/urls/{id}`, `GET /api/analytics/urls/{id}/timeline`, `GET /api/analytics/top-links`
- **Redirection**: `GET /{shortCode}`
- **Admin**: `GET /api/admin/overview`, `GET /api/admin/users`, `GET /api/admin/urls`, `PATCH /api/admin/urls/{id}/disable`, `PATCH /api/admin/urls/{id}/enable`, `DELETE /api/admin/urls/{id}`

---

## Screenshots

> Add screenshots of the Landing Page, Analytics Dashboard, My Links Table, QR Code Modal, and Admin Console after running `docker compose up --build`.

- `docs/screenshots/landing.png` — Hero URL shortener & feature highlights
- `docs/screenshots/dashboard.png` — Click activity charts & device/browser breakdowns
- `docs/screenshots/links.png` — Link management table & QR code modal
- `docs/screenshots/admin.png` — Platform admin moderation console

---

## Future Enhancements

- Custom domain mapping (`CNAME` verification per workspace)
- Bulk CSV/JSON link import and export
- Webhook notifications for click milestones and link expiration
- Optional MaxMind GeoLite2 offline database integration for city/country resolution
- Team workspaces with shared link folders and granular permissions
