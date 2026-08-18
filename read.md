# Trading App

## Session Handoff

Use this section first in the next session. It is intentionally compact and current.

- Project root: `/Users/sunnysaurav/Documents/com.sunny.notificationservice`
- Git branch: `codex/production-upgrade`
- Remote: `origin = https://github.com/sunnysaurav4u/TradeForge`
- Current HEAD: `9e577a3`
- Working tree status: clean at the time this note was updated
- Main package: `com.sunny.trading`
- App type: Spring Boot monolith designed to split later into microservices
- Infra today: PostgreSQL + Redis via `docker-compose.yml`
- Auth today: JWT access tokens plus refresh tokens with Spring Security, roles `ADMIN` and `TRADER`
- Persistence today: Spring Data JPA + Flyway, `ddl-auto=validate`
- Eventing today: in-process Spring events plus a transactional outbox
- Build status last verified: `mvn test` passed on June 30, 2026 with `26` tests run and `13` skipped because Docker was not reachable from this shell

### What Is Already Done

- Spring Boot migration from the original notification prototype
- Dockerfile and `docker-compose.yml`
- PostgreSQL persistence and Flyway migrations
- JWT login flow and role-based authorization
- Users, instruments, market data, alerts, notifications
- Wallets, ledger entries, deposits, withdrawals
- Order idempotency via `X-Idempotency-Key`
- Market and limit order flows
- Open-order cancellation
- Cash hold and release for open limit buys
- Partial fills with admin execution endpoint
- Holdings with realized and unrealized P&L
- DTO responses, global error handler, correlation id logging, Swagger
- Web-layer authorization tests for `ADMIN` vs `TRADER`
- Testcontainers-backed trading flow tests for wallet/order/portfolio paths
- Testcontainers coverage now includes partial buys, sell execution, open-order cancellation, idempotency, and alert-triggered notifications
- Optimistic locking added for `wallets`, `holdings`, and `trade_orders`
- Concurrency tests now verify stale wallet, holding, and order updates are rejected
- Transactional outbox added for market data, orders, wallets, alerts, and notifications
- Scheduled outbox publisher added with manual integration-test coverage for pending-to-published flow
- Testcontainers upgraded to `1.21.4` so Docker Desktop 29 works correctly
- Fixed missing Flyway migration for `trade_orders.filled_quantity`
- Fixed partial-fill portfolio accounting so each fill applies its actual execution price
- Refresh token persistence added with rotation on `POST /api/auth/refresh`
- Failed login tracking added on `user_accounts.failed_login_attempts`
- Account lockout added after configured failed login attempts
- `enabled` and `locked` account states added to `user_accounts`
- `ADMIN` can now manage user account status through `PUT /api/users/{userId}/status`
- WebMvc coverage now includes admin-only user status updates
- Security audit events now persist to `security_audit_events`
- Explicit logout added on `POST /api/auth/logout`
- `ADMIN` can revoke all refresh tokens for a user through `DELETE /api/users/{userId}/refresh-tokens`
- `ADMIN` can inspect persisted audit events through `GET /api/security-audit-events`
- Disabled and locked accounts now return auth-specific error codes instead of falling through as server errors
- Traders can now list their own refresh-token sessions through `GET /api/auth/sessions`
- Traders can now revoke one of their own sessions through `DELETE /api/auth/sessions/{refreshTokenId}`
- Refresh-token sessions now capture request metadata: `createdIpAddress` and `createdUserAgent`
- Security audit events now capture request metadata: `ipAddress` and `userAgent`
- Security audit `details` are now structured JSON payloads instead of plain strings
- Scheduled security-audit retention cleanup is now available through app config
- Expired security audit events are now archived into `security_audit_event_archive` before deletion
- `ADMIN` can inspect archived audit events through `GET /api/security-audit-events/archive`
- Traders can now assign friendly labels to their own refresh-token sessions through `PUT /api/auth/sessions/{refreshTokenId}/label`
- Archived security audit events can now be exported to newline-delimited JSON files through `POST /api/security-audit-events/archive/exports`
- Scheduled archive export is now configurable in the app config
- Traders can now revoke all other active sessions through `POST /api/auth/sessions/revoke-others`
- Session responses now expose `currentSession` so clients can highlight the active authenticated session
- Admins can now read archive export history through `GET /api/security-audit-events/archive/exports`
- Traders can now rename the current session directly through `PUT /api/auth/sessions/current/label`
- Archive export now sits behind a sink abstraction with both filesystem and real S3-compatible object-storage implementations
- Archive export history now supports repository-backed paging plus `sinkType` filtering, with `page` and `size` query params and `limit` kept as a compatibility alias
- The S3-compatible archive export path now supports bucket, region, key prefix, optional custom endpoint, optional static credentials, and path-style access config
- `docker-compose.yml` now includes an optional MinIO profile plus bucket bootstrap for local S3-compatible archive-export verification

### Important Current Gaps

- Docker-backed integration tests run when Docker is healthy, but are currently skipped from this shell because Testcontainers cannot reach the Docker socket
- No provider-specific deployment runbook exists yet for the new S3-compatible archive export path; bucket policy, IAM, lifecycle policy, and secret handling are still environment work
- There is still no production secret-manager wiring for object-storage credentials; examples currently assume env vars
- Archive export history is paged and filterable now, but not yet wrapped in a richer metadata envelope
- No broker or exchange integration yet
- Redis is provisioned but not meaningfully used yet
- Reliability is still weaker than feature coverage

### Switched Next Phase Plan

The next phase is now focused on reliability and test hardening before adding more domain features.

#### Immediate next implementation order

1. Add production secret-manager wiring or deployment manifests for the S3-compatible sink, including IAM, bucket policy, lifecycle policy, and secret management.
2. Add richer export-history metadata or cursor-style responses if admin tooling needs more than flat paged lists.
3. After that, decide whether to wire the outbox publisher to Kafka/Redis Streams or keep it DB-backed for longer.

#### Concrete next plans

1. Add production deployment manifests or secret-manager examples around the new real S3-compatible sink.
2. Add richer download/discovery ergonomics for admins if paged export history still feels too bare.
3. After the archive/export path is stronger, revisit the outbox and decide whether Kafka or Redis Streams is the right next reliability step.

#### Short next plans

1. External sink:
Harden the new S3-compatible export sink with secret-manager or deployment-manifest guidance, or add a second warehouse-style sink later if needed.

2. Export visibility polish:
Add richer response metadata or cursor-style pagination if export-batch history grows further.

3. Reliability checkpoint:
After the export path is stronger, run a focused review of whether the transactional outbox should stay DB-backed or move to Kafka or Redis Streams.

#### Immediate build order

1. Keep filesystem as the local default and harden the new S3-compatible cloud sink with deployment guidance, secret-manager examples, and optional provider presets.
2. Keep `trading.security.audit.archive.export.sink-type` as the active selection knob and extend it only if provider-specific config needs a cleaner shape later.
3. If admin tooling needs it, add richer response metadata on `GET /api/security-audit-events/archive/exports` beyond today’s `page`, `size`, `limit`, and `sinkType`.
4. Keep tests around the cloud sink adapter and export-history query coverage green.
5. After that, reassess whether the next highest-value move is Kafka/Redis Streams for outbox delivery or deeper order/execution correctness.

#### Why this plan changed

- Core trading behavior is already broad enough to justify test coverage first.
- More features without integration tests will increase regression risk quickly.
- Reliability work is now in a much better place, so a stronger export sink and then the outbox transport decision are the next highest-value moves.

### Resume Checklist For Next Session

1. Read this file first.
2. Run `mvn test`.
3. Start infra with `docker compose up -d postgres redis` if runtime verification is needed.
4. Run `mvn test` to verify both WebMvc and Testcontainers suites stay green.
5. Begin with secret-manager or deployment-manifest guidance for the new cloud sink next.
6. If that is deferred, the next smallest ops step is richer export-history response metadata.

This project is now a Spring Boot trading-platform foundation inspired by apps like Kite. It is not a real broker integration yet; it provides the backend building blocks for instruments, market prices, users, orders, holdings, alerts, and notifications.

## Tech Stack

- Java 17
- Spring Boot 3
- Spring Web
- Spring Data JPA
- Spring Data Redis
- Spring Security
- PostgreSQL
- Docker Compose
- Maven

## Main Capabilities

- Create users
- Create tradable instruments such as stocks, crypto, ETFs, or forex pairs
- Update and read market prices
- Place simulated `MARKET` and `LIMIT` orders
- Deposit funds into user wallets
- Debit wallet cash for buy orders and credit wallet cash for sell orders
- Record wallet ledger entries for deposits and executed orders
- Track holdings after order execution
- Create price alerts
- Send notification records when price alerts trigger
- Persist data in PostgreSQL
- Authenticate users with JWT bearer tokens
- Authorize user-management and admin operations with roles
- Start Redis as shared infra for future cache/session/event use

## Important Design Notes

The app is intentionally structured by business capability so it can later be split into services:

- `user-account-service`: users and KYC/account identity
- `instrument-service`: tradable instruments and exchange metadata
- `market-data-service`: quotes, ticks, candle data, and caches
- `order-service`: order validation, routing, and broker/exchange integration
- `portfolio-service`: holdings, positions, P&L, and ledger
- `alert-service`: price alerts and notification triggers
- `notification-service`: email, push, SMS, or WebSocket delivery

Right now these are packages inside one Spring Boot app. Later, each package boundary can become a separate microservice with its own database and event contracts.

## Event-Driven Flow

The app uses Spring application events internally:

1. A market price is updated through `POST /api/market-data/prices`.
2. `MarketDataService` saves the latest price.
3. It publishes `MarketPriceUpdatedEvent`.
4. `PriceAlertService` listens for that event.
5. Active matching alerts are deactivated and a notification is created.

In a future microservice version, this same event can move to Kafka, RabbitMQ, Redis Streams, or another broker.

## Authentication And Authorization

The app uses Spring Security with JWT bearer tokens and users stored in PostgreSQL.

Roles:

- `ADMIN`: can create users, manage instruments, update market data, and view/delete all notifications
- `TRADER`: can place orders, view their own orders, holdings, alerts, and notifications

A bootstrap admin is created automatically when the app starts if it does not already exist.

Default local credentials:

```text
username: admin
password: admin12345
```

You can override them with:

```text
TRADING_BOOTSTRAP_ADMIN_USER_ID
TRADING_BOOTSTRAP_ADMIN_EMAIL
TRADING_BOOTSTRAP_ADMIN_PASSWORD
TRADING_SECURITY_JWT_SECRET
TRADING_SECURITY_JWT_ISSUER
TRADING_SECURITY_JWT_ACCESS_TOKEN_TTL_MINUTES
```

Login to get access and refresh tokens:

```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"userId":"admin","password":"admin12345"}'
```

Use the `accessToken` value from the response:

```bash
export ADMIN_TOKEN="<accessToken>"
```

Refresh an expired access token:

```bash
curl -X POST http://localhost:8080/api/auth/refresh \
  -H "Content-Type: application/json" \
  -d '{"refreshToken":"<refreshToken>"}'
```

Logout by revoking a refresh token:

```bash
curl -X POST http://localhost:8080/api/auth/logout \
  -H "Content-Type: application/json" \
  -d '{"refreshToken":"<refreshToken>"}'
```

List your current refresh-token sessions:

```bash
curl -H "Authorization: Bearer $USER_TOKEN" \
  http://localhost:8080/api/auth/sessions
```

Each session response now includes:

```text
createdIpAddress
createdUserAgent
deviceLabel
currentSession
```

Revoke one of your own sessions:

```bash
curl -H "Authorization: Bearer $USER_TOKEN" \
  -X DELETE http://localhost:8080/api/auth/sessions/<refreshTokenId>
```

Update a friendly session label:

```bash
curl -H "Authorization: Bearer $USER_TOKEN" \
  -X PUT http://localhost:8080/api/auth/sessions/<refreshTokenId>/label \
  -H "Content-Type: application/json" \
  -d '{"deviceLabel":"Work Laptop"}'
```

Rename the current session directly:

```bash
curl -H "Authorization: Bearer $USER_TOKEN" \
  -X PUT http://localhost:8080/api/auth/sessions/current/label \
  -H "Content-Type: application/json" \
  -d '{"deviceLabel":"Current Laptop"}'
```

Revoke every other active session while keeping the current one:

```bash
curl -H "Authorization: Bearer $USER_TOKEN" \
  -X POST http://localhost:8080/api/auth/sessions/revoke-others
```

## REST APIs

### Users

```http
POST /api/users
GET /api/users
GET /api/users/{userId}
PUT /api/users/{userId}/status
DELETE /api/users/{userId}/refresh-tokens
```

Create user:

```bash
curl -H "Authorization: Bearer $ADMIN_TOKEN" \
  -X POST http://localhost:8080/api/users \
  -H "Content-Type: application/json" \
  -d '{"userId":"user1","email":"user1@gmail.com","fullName":"User One","password":"user12345","role":"TRADER"}'
```

Only `ADMIN` can create and list users. A trader can fetch their own user profile.

Update user status:

```bash
curl -H "Authorization: Bearer $ADMIN_TOKEN" \
  -X PUT http://localhost:8080/api/users/user1/status \
  -H "Content-Type: application/json" \
  -d '{"enabled":true,"locked":false}'
```

Only `ADMIN` can update `enabled` and `locked`. Unlocking also resets failed login attempts.

Revoke all refresh tokens for a user:

```bash
curl -H "Authorization: Bearer $ADMIN_TOKEN" \
  -X DELETE http://localhost:8080/api/users/user1/refresh-tokens
```

### Security Audit

```http
GET /api/security-audit-events
GET /api/security-audit-events?userId={userId}
GET /api/security-audit-events/archive
GET /api/security-audit-events/archive?userId={userId}
POST /api/security-audit-events/archive/exports
GET /api/security-audit-events/archive/exports
```

Read security audit events:

```bash
curl -H "Authorization: Bearer $ADMIN_TOKEN" \
  http://localhost:8080/api/security-audit-events?userId=user1
```

Read archived security audit events:

```bash
curl -H "Authorization: Bearer $ADMIN_TOKEN" \
  http://localhost:8080/api/security-audit-events/archive?userId=user1
```

Export archived security audit events:

```bash
curl -H "Authorization: Bearer $ADMIN_TOKEN" \
  -X POST http://localhost:8080/api/security-audit-events/archive/exports
```

Read archive export history:

```bash
curl -H "Authorization: Bearer $ADMIN_TOKEN" \
  http://localhost:8080/api/security-audit-events/archive/exports
```

Each audit event response now includes:

```text
details
ipAddress
userAgent
```

Retention settings:

```text
TRADING_SECURITY_AUDIT_RETENTION_ENABLED
TRADING_SECURITY_AUDIT_RETENTION_DAYS
TRADING_SECURITY_AUDIT_RETENTION_FIXED_DELAY_MS
TRADING_SECURITY_AUDIT_ARCHIVE_EXPORT_ENABLED
TRADING_SECURITY_AUDIT_ARCHIVE_EXPORT_DIRECTORY
TRADING_SECURITY_AUDIT_ARCHIVE_EXPORT_SCHEDULER_ENABLED
TRADING_SECURITY_AUDIT_ARCHIVE_EXPORT_FIXED_DELAY_MS
```

S3-compatible archive export settings:

```text
TRADING_SECURITY_AUDIT_ARCHIVE_EXPORT_SINK_TYPE
TRADING_SECURITY_AUDIT_ARCHIVE_EXPORT_OBJECT_STORAGE_REGION
TRADING_SECURITY_AUDIT_ARCHIVE_EXPORT_OBJECT_STORAGE_BUCKET
TRADING_SECURITY_AUDIT_ARCHIVE_EXPORT_OBJECT_STORAGE_KEY_PREFIX
TRADING_SECURITY_AUDIT_ARCHIVE_EXPORT_OBJECT_STORAGE_ENDPOINT
TRADING_SECURITY_AUDIT_ARCHIVE_EXPORT_OBJECT_STORAGE_ACCESS_KEY
TRADING_SECURITY_AUDIT_ARCHIVE_EXPORT_OBJECT_STORAGE_SECRET_KEY
TRADING_SECURITY_AUDIT_ARCHIVE_EXPORT_OBJECT_STORAGE_PATH_STYLE_ACCESS
```

AWS S3 example:

```bash
export TRADING_SECURITY_AUDIT_ARCHIVE_EXPORT_SINK_TYPE=object-storage
export TRADING_SECURITY_AUDIT_ARCHIVE_EXPORT_OBJECT_STORAGE_REGION=ap-south-1
export TRADING_SECURITY_AUDIT_ARCHIVE_EXPORT_OBJECT_STORAGE_BUCKET=tradeforge-security-audit
export TRADING_SECURITY_AUDIT_ARCHIVE_EXPORT_OBJECT_STORAGE_KEY_PREFIX=archive-events
export TRADING_SECURITY_AUDIT_ARCHIVE_EXPORT_OBJECT_STORAGE_PATH_STYLE_ACCESS=false
export AWS_ACCESS_KEY_ID="<iam-access-key>"
export AWS_SECRET_ACCESS_KEY="<iam-secret-key>"
```

MinIO example:

```bash
export TRADING_SECURITY_AUDIT_ARCHIVE_EXPORT_SINK_TYPE=object-storage
export TRADING_SECURITY_AUDIT_ARCHIVE_EXPORT_OBJECT_STORAGE_REGION=us-east-1
export TRADING_SECURITY_AUDIT_ARCHIVE_EXPORT_OBJECT_STORAGE_BUCKET=security-audit-archive
export TRADING_SECURITY_AUDIT_ARCHIVE_EXPORT_OBJECT_STORAGE_KEY_PREFIX=archive-events
export TRADING_SECURITY_AUDIT_ARCHIVE_EXPORT_OBJECT_STORAGE_ENDPOINT=http://localhost:9000
export TRADING_SECURITY_AUDIT_ARCHIVE_EXPORT_OBJECT_STORAGE_ACCESS_KEY=minioadmin
export TRADING_SECURITY_AUDIT_ARCHIVE_EXPORT_OBJECT_STORAGE_SECRET_KEY=minioadmin
export TRADING_SECURITY_AUDIT_ARCHIVE_EXPORT_OBJECT_STORAGE_PATH_STYLE_ACCESS=true
```

Start local MinIO with the optional Compose profile:

```bash
docker compose --profile object-storage up -d minio minio-init
```

Then start the application with the MinIO env block above. The bootstrap service creates the `security-audit-archive` bucket automatically.

Recommended IAM and bucket policy baseline:

- Grant only `s3:PutObject`, `s3:GetObject`, and `s3:ListBucket` for the specific audit-export bucket and prefix used by this app.
- Do not grant delete permissions to the application identity unless you intentionally want the app to manage retention in object storage too.
- Keep bucket access private; exported audit data should not be publicly readable.
- Prefer short-lived credentials from an instance profile, task role, IRSA, or workload identity instead of long-lived static secrets in production.
- Add bucket lifecycle rules so old export objects transition or expire according to your audit-retention policy.
- If audit exports are sensitive, enforce server-side encryption such as SSE-S3 or SSE-KMS at the bucket policy level.

### Instruments

```http
POST /api/instruments
GET /api/instruments
GET /api/instruments/{symbol}
```

Create instrument:

```bash
curl -H "Authorization: Bearer $ADMIN_TOKEN" \
  -X POST http://localhost:8080/api/instruments \
  -H "Content-Type: application/json" \
  -d '{"symbol":"BTC-INR","name":"Bitcoin INR","assetType":"CRYPTO","exchange":"BINANCE"}'
```

Only `ADMIN` can create instruments. Authenticated users can read instruments.

### Market Data

```http
POST /api/market-data/prices
GET /api/market-data/prices
GET /api/market-data/prices/{symbol}
```

Update market price:

```bash
curl -H "Authorization: Bearer $ADMIN_TOKEN" \
  -X POST http://localhost:8080/api/market-data/prices \
  -H "Content-Type: application/json" \
  -d '{"symbol":"BTC-INR","lastTradedPrice":65000.0,"dayHigh":66000.0,"dayLow":64000.0,"volume":1000000}'
```

Only `ADMIN` can update prices. Authenticated users can read market data.

### Orders

```http
POST /api/orders
POST /api/orders/{orderId}/executions
GET /api/orders/users/{userId}
DELETE /api/orders/users/{userId}/{orderId}
```

Place buy order:

```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"userId":"user1","password":"user12345"}'
```

```bash
export USER_TOKEN="<accessToken>"
```

```bash
curl -H "Authorization: Bearer $USER_TOKEN" \
  -X POST http://localhost:8080/api/orders \
  -H "X-Idempotency-Key: order-user1-btc-001" \
  -H "Content-Type: application/json" \
  -d '{"userId":"user1","symbol":"BTC-INR","side":"BUY","orderType":"MARKET","quantity":1}'
```

Traders can place and view only their own orders. `ADMIN` can operate across users.

Every order placement requires an `X-Idempotency-Key` header. Reusing the same key for the same user returns the existing order instead of creating a duplicate, which protects clients from retry-related double orders.

Order behavior today:

- `MARKET` orders execute immediately.
- Executable `LIMIT` orders execute immediately.
- Non-executable `LIMIT` orders remain in `PLACED` status.
- Open `LIMIT BUY` orders reserve wallet cash as `reservedCash`.
- `PLACED` or `PARTIALLY_FILLED` orders can receive admin-triggered executions over time.
- Orders now expose `filledQuantity` and `remainingQuantity`.
- `PLACED` and `PARTIALLY_FILLED` orders can be cancelled.
- Cancelling an open `LIMIT BUY` order releases the held cash back to `availableCash`.

Admin execution for an open order:

```bash
curl -H "Authorization: Bearer $ADMIN_TOKEN" \
  -X POST http://localhost:8080/api/orders/<orderId>/executions \
  -H "Content-Type: application/json" \
  -d '{"quantity":1,"executionPrice":64950.00}'
```

Cancel an open order:

```bash
curl -H "Authorization: Bearer $USER_TOKEN" \
  -X DELETE http://localhost:8080/api/orders/users/user1/<orderId>
```

### Portfolio

```http
GET /api/portfolio/users/{userId}/holdings
```

Portfolio position responses now include:

- `quantity`
- `averagePrice`
- `realizedPnl`
- `currentMarketPrice`
- `marketValue`
- `unrealizedPnl`
- `totalPnl`

`unrealizedPnl` is calculated from the latest market price when available. `realizedPnl` accumulates when positions are reduced by sell orders.

### Wallets

```http
POST /api/wallets/deposits
POST /api/wallets/withdrawals
GET /api/wallets/users/{userId}
GET /api/wallets/users/{userId}/ledger
```

Deposit funds as admin:

```bash
curl -H "Authorization: Bearer $ADMIN_TOKEN" \
  -X POST http://localhost:8080/api/wallets/deposits \
  -H "Content-Type: application/json" \
  -d '{"userId":"user1","amount":100000.00}'
```

Wallet responses now expose:

- `availableCash`: free cash available for immediate use
- `heldCash`: cash reserved for open limit buy orders
- `totalCash`: `availableCash + heldCash`

Traders can view only their own wallet and ledger. `ADMIN` can view all wallets and ledgers.

Withdraw funds as admin:

```bash
curl -H "Authorization: Bearer $ADMIN_TOKEN" \
  -X POST http://localhost:8080/api/wallets/withdrawals \
  -H "Content-Type: application/json" \
  -d '{"userId":"user1","amount":5000.00}'
```

### Price Alerts

```http
POST /api/alerts
GET /api/alerts/users/{userId}
```

Create alert:

```bash
curl -H "Authorization: Bearer $USER_TOKEN" \
  -X POST http://localhost:8080/api/alerts \
  -H "Content-Type: application/json" \
  -d '{"userId":"user1","symbol":"BTC-INR","condition":"ABOVE","triggerPrice":70000.0}'
```

Traders can create and view only their own alerts. `ADMIN` can operate across users.

### Notifications

```http
GET /api/notifications
GET /api/notifications/users/{userId}
DELETE /api/notifications/{notificationId}
```

## Run Locally

Start Postgres and Redis:

```bash
docker compose up -d postgres redis
```

Run the app:

```bash
mvn spring-boot:run
```

Build:

```bash
mvn clean install
```

## Run Everything In Docker

```bash
docker compose up --build
```

The application will be available at:

```text
http://localhost:8080
```

PostgreSQL:

```text
localhost:5432
database: trading_app
username: trading
password: trading
```

Redis:

```text
localhost:6379
```

## Current Limitations

- Market orders execute immediately; non-executable limit orders can remain open and be cancelled.
- No real exchange or broker API is connected.
- Wallet cash checks and ledger entries exist, but margin, advanced settlement, and full accounting are not added yet.
- Redis is provisioned for future scaling but not heavily used yet.
- Flyway migrations are enabled and JPA schema validation is used.
- JWT access tokens are used; refresh tokens and OAuth2 integration are still future improvements.
- Notifications are stored as DB records; no email/push provider is integrated yet.

## Production Upgrade Plan

This section is intentionally concise so future development can resume quickly without re-reading the whole codebase.

### Current App Context

- Project root: `/Users/sunnysaurav/Documents/com.sunny.notificationservice`
- Main package: `com.sunny.trading`
- App entry point: `TradingApplication`
- Build: Maven, Java 17, Spring Boot 3.3.5
- Infra: PostgreSQL and Redis via `docker-compose.yml`
- Auth today: Spring Security JWT bearer tokens, DB-backed `UserAccount`, BCrypt password, roles `ADMIN` and `TRADER`
- Bootstrap admin: `admin` / `admin12345`, configurable via env vars
- Persistence today: Spring Data JPA with Flyway migrations and `ddl-auto=validate`
- Eventing today: in-process Spring event `MarketPriceUpdatedEvent`
- Domain areas today: users, instruments, market data, orders, portfolio, wallets, ledgers, price alerts, notifications
- API contract today: response DTO records under `com.sunny.trading.api.response`
- Observability today: `X-Correlation-Id` support, response header propagation, and request logs without request bodies
- API docs today: OpenAPI UI via Springdoc at `/swagger-ui.html`

### Phase 1: Production Baseline

Goal: make the current monolith safer and easier to operate.

- Done: replace `spring.jpa.hibernate.ddl-auto=update` with Flyway migrations.
- Done: add DTO response models so APIs do not expose JPA entities or password hashes.
- Done: add standard API error response with timestamp, path, code, message, field errors, and correlation id.
- Done: add request logging with correlation id.
- Done: add OpenAPI/Swagger documentation dependency.
- Add Testcontainers integration tests for PostgreSQL and Redis.
- Add basic controller/security tests for admin vs trader access.

### Phase 2: Stronger Security

Goal: make auth closer to real app usage.

- Done: replace HTTP Basic with JWT access tokens.
- Done: add login endpoint at `POST /api/auth/login`.
- Done: store JWT secret, issuer, and TTL through env-backed properties.
- Add refresh token flow.
- Move production secrets to a secret manager.
- Add account status fields: `enabled`, `locked`, `failedLoginAttempts`.
- Add permission model if roles become too broad.
- Add audit table for login, user management, order placement, order cancellation, and alert changes.

### Phase 3: Trading Correctness

Goal: move from simulated trading to a realistic order-management core.

- Done: add wallet/funds ledger and block funds before buy order execution.
- Done: add ledger entries for cash deposits, buy debits, and sell credits.
- Done: add idempotency keys for order placement to prevent duplicate orders.
- Done: add richer order lifecycle with `VALIDATED`, `PLACED`, `EXECUTED`, and `CANCELLED`.
- Done: add order cancellation API for open placed orders.
- Done: add wallet cash hold/release flow for open limit buy orders.
- Done: add wallet withdrawal flow.
- Done: add holdings and positions with realized/unrealized P&L.
- Done: add partial fill support and richer exchange/broker execution semantics.
- Add optimistic locking on wallet, holdings, and orders.
- Add clear validation for limit order trigger rules.

### Phase 4: Event-Driven Reliability And Test Hardening

Goal: prepare for scaling and later microservices.

- Done: add controller/security tests for admin vs trader access.
- Done: add Testcontainers-backed trading flow tests for wallet/order/portfolio paths.
- Done: upgrade Testcontainers to `1.21.4` for current Docker Desktop compatibility.
- Done: validate that the Docker-backed integration tests execute successfully.
- Done: expand Testcontainers integration tests for sell, cancellation, and alert-trigger scenarios.
- Done: add optimistic locking for wallet, holdings, and trade orders.
- Done: validate optimistic locking with stale-update integration tests.
- Note: in environments without Docker, those Testcontainers tests still skip automatically instead of breaking the build.
- Add outbox table for reliable event publishing.
- Move internal Spring events to Kafka, RabbitMQ, or Redis Streams.
- Add retry and dead-letter queue behavior for notification delivery.
- Add event contracts for `MarketPriceUpdated`, `OrderPlaced`, `OrderExecuted`, `FundsBlocked`, and `AlertTriggered`.
- Keep one database in the monolith first; split databases only when services are actually separated.

### Phase 5: Observability And Ops

Goal: make the app diagnosable in production.

- Add structured JSON logging.
- Add metrics for order count, rejection count, alert trigger count, and notification delivery count.
- Add distributed tracing support with Micrometer tracing.
- Add readiness/liveness health checks.
- Add Docker Compose profiles for local development and production-like runs.
- Add CI pipeline steps: format/checkstyle, tests, Docker build, vulnerability scan.

### Phase 6: Microservice Extraction Path

Goal: split only after the monolith boundaries are stable.

- Extract `market-data-service` first because it has a natural event publisher boundary.
- Extract `notification-service` next because it can consume events asynchronously.
- Extract `order-service` only after order lifecycle, wallet, and ledger rules are stable.
- Keep APIs versioned before extraction: `/api/v1/...`.
- Use events for cross-service communication and REST only for query/control-plane calls.

### Next Recommended Implementation Order

1. Add outbox events.
2. Add refresh tokens and account lock fields.
