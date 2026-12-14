# Linkly Architecture & Database Design (Phase 1)

## 1. High-Level System Architecture

Linkly follows a modular, layered backend architecture (Spring Boot 3.5 + PostgreSQL + Redis) paired with a decoupled React + TypeScript SPA frontend.

```
[ React + TypeScript SPA (Vite / Nginx) ]
                  |
                  v  HTTP / REST + JWT
[ Spring Boot API & Redirect Engine ]
   ├── Security & Rate Limiting (JWT + BCrypt + Token Bucket)
   ├── URL Management & Short Code Generator (Base62 / Collision-safe)
   ├── Redirect Engine (Redis Cache-Aside -> PostgreSQL fallback)
   ├── Async Analytics Pipeline (Spring Events -> Visitor Hash + UA Parser)
   ├── QR Code Generator (ZXing PNG stream)
   └── Admin & Actuator Operations
        |                      |
        v                      v
[ PostgreSQL 16 ]        [ Redis 7 ]
 (Flyway-managed)      (URL cache & TTL)
```

## 2. Backend Package Structure (`com.linkly`)

- `config` — Spring Security, Redis, OpenAPI/Swagger, CORS, Async executor, AppProperties
- `controller` — `AuthController`, `UrlController`, `RedirectController`, `AnalyticsController`, `QrCodeController`, `AdminController`, `UserController`
- `service` — `AuthService`, `UserService`, `UrlService`, `ShortCodeGeneratorService`, `RedirectService`, `AnalyticsService`, `QrCodeService`, `CacheService`, `PasswordResetService`
- `repository` — Spring Data JPA repositories for `User`, `ShortUrl`, `ClickEvent`, `RefreshToken`, `PasswordResetToken`
- `entity` — JPA entities mapped to Flyway-managed PostgreSQL tables
- `dto` — Request/Response records & `ApiResponse<T>` / `PageResponse<T>` wrappers
- `mapper` — Entity-to-DTO mappers
- `security` — JWT provider/filter, `CustomUserDetailsService`, `SecurityUtils`, `RateLimitingFilter`
- `exception` — `@RestControllerAdvice` global exception handler and domain exceptions
- `analytics` — `UserAgentParser`, `VisitorHashService`, async `ClickTrackedEvent` & listener
- `redirect` — Fast redirect resolution DTOs and error page rendering
- `url` — URL syntax, scheme (`http`/`https` only), and SSRF/open-redirect safety validation
- `user` — Profile & password update handling
- `util` — `Base62Encoder`, `TokenHashUtils`, `IpUtils`

## 3. Database Schema & Relationships

- **`users` (1) ---> (N) `short_urls`**: Each registered user owns zero or more short URLs (`user_id` nullable only for optional rate-limited public demo links, or required for authenticated API).
- **`users` (1) ---> (N) `refresh_tokens`**: Supports multi-device sessions and refresh token rotation with SHA-256 hashed tokens (`token_hash`).
- **`users` (1) ---> (N) `password_reset_tokens`**: Supports secure time-limited password reset flows with hashed single-use tokens.
- **`short_urls` (1) ---> (N) `click_events`**: Records anonymized click analytics (`visitor_hash`, `device_type`, `browser`, `operating_system`, `referrer`, `country`, `clicked_at`).

### Key Constraints & Indexes
- `short_urls.short_code`: `UNIQUE` constraint + B-tree index (`idx_short_urls_short_code`)
- `short_urls.user_id`: Foreign key + B-tree index (`idx_short_urls_user_id`)
- `click_events.short_url_id`: Foreign key + composite index (`idx_click_events_short_url_clicked_at`)
- `click_events.clicked_at`: B-tree index (`idx_click_events_clicked_at`)
- `refresh_tokens.token_hash`: `UNIQUE` constraint + index (`idx_refresh_tokens_token_hash`)
- `refresh_tokens.user_id`: B-tree index (`idx_refresh_tokens_user_id`)

## 4. Directory Structure

```
Linkly/
├── backend/                  # Spring Boot 3.5 (Java 21, Maven)
├── frontend/                 # React 18 + TypeScript + Vite + Tailwind CSS
├── docs/                     # Architecture documentation
├── docker-compose.yml        # PostgreSQL, Redis, Backend, Frontend
├── .env.example              # Environment variable template
└── README.md
```
