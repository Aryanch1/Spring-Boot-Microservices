# Spring Boot Microservices

A reference microservices system built with **Java 17 and Spring Boot 3.3**: an API gateway with routing, rate limiting and request tracing in front of three independent services — auth, inventory and orders — each owning its own database. It is small enough to read in one sitting and complete enough to show the patterns that matter in production systems: stateless JWT authentication, database-per-service, service-to-service calls with token propagation, one consistent error format, and health endpoints everywhere.

## Architecture

```mermaid
flowchart LR
    Client([Client]) -->|HTTPS| GW[API Gateway :8080<br/>routing, rate limit,<br/>X-Request-Id]
    GW -->|/api/auth/**| AUTH[Auth Service :8081<br/>register, login, JWT issue]
    GW -->|/api/inventory/**| INV[Inventory Service :8082<br/>products, stock reserve]
    GW -->|/api/orders/**| ORD[Order Service :8083<br/>place order, my orders]
    ORD -->|reserve stock<br/>Bearer token + request id| INV
    AUTH --- ADB[(auth-db)]
    INV --- IDB[(inventory-db)]
    ORD --- ODB[(order-db)]
```

Every request enters through the gateway. The gateway strips the matched prefix (`/api/orders/orders` becomes `/orders` upstream), forwards the `Authorization` and `X-Request-Id` headers, and returns the upstream response untouched. Placing an order triggers a second hop: the order service calls the inventory service to reserve stock first, propagating the caller's token and request id, and only a successful reservation becomes a confirmed order.

## Modules

| Module | Port | Responsibility |
| --- | --- | --- |
| `gateway` | 8080 | Reverse proxy routing (`/api/auth`, `/api/inventory`, `/api/orders`), per-client token-bucket rate limiting (429), `X-Request-Id` assignment/propagation, 502 when an upstream is down |
| `auth-service` | 8081 | Register/login with PBKDF2 password hashing, HS256 JWT issuing, `GET /me` |
| `inventory-service` | 8082 | Product catalog and atomic stock reservation; rejects overselling with 409 |
| `order-service` | 8083 | Places orders against reserved stock, computes totals, lists the caller's orders |
| `common` | — | Shared library: `ApiError` shape, global error handler, JWT issue/validate, auth filter, request-id filter, health controller |

Each service has its own embedded H2 file database (`./data/<service>-db`) so the system runs anywhere with zero setup. Because all persistence goes through Spring Data JPA, moving a service to PostgreSQL is a configuration change only — point `spring.datasource.url` at `jdbc:postgresql://...`, add the PostgreSQL driver dependency, and no code changes. Services never share tables or join across databases; they communicate over HTTP only.

## Tech stack

- Java 17, Spring Boot 3.3.5 (Spring MVC, Spring Data JPA, Bean Validation)
- Maven multi-module build (reactor: `common` → `gateway`, `auth-service`, `inventory-service`, `order-service`)
- H2 embedded database per service (PostgreSQL-swappable, see above)
- JWT (HS256) and PBKDF2-HMAC-SHA256 implemented on JDK cryptography (`javax.crypto`), no extra security dependencies
- JUnit 5, AssertJ and MockMvc for tests

## Running it

Prerequisites: JDK 17 and Maven 3.9+.

```bash
mvn clean package -DskipTests

java -jar auth-service/target/auth-service-1.0.0.jar &
java -jar inventory-service/target/inventory-service-1.0.0.jar &
java -jar order-service/target/order-service-1.0.0.jar &
java -jar gateway/target/gateway-1.0.0.jar &
```

Or use the helper script, which builds and starts all four processes with logs under `logs/`:

```bash
./scripts/run-all.sh
```

Set a real signing secret outside local development (the same value for every service):

```bash
export JWT_SECRET="a-long-random-secret-at-least-32-characters"
```

Health checks: `GET http://localhost:8080/health` (and `:8081`, `:8082`, `:8083`) return `{"status":"UP","service":"...","timestamp":"..."}`.

## Demo walkthrough

Everything below goes through the gateway on port 8080. Response bodies are the real shapes returned by the services (verified by the test suite; ids, tokens and timestamps will differ on your run).

Register and capture the token:

```bash
curl -s -X POST localhost:8080/api/auth/register \
  -H 'Content-Type: application/json' \
  -d '{"displayName":"Ada","email":"ada@example.com","password":"correct-horse"}'
```

```json
{"accessToken":"eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiI2ZTI1ZmJkMC0yODVhLTQ1YzYtODhjMS0yNjE3YzcyZjE0ZTUiLCJlbWFpbCI6ImFkYUBleGFtcGxlLmNvbSIsImlhdCI6...","tokenType":"Bearer","expiresInSeconds":3600,"user":{"id":"6e25fbd0-285a-45c6-88c1-2617c72f14e5","displayName":"Ada","email":"ada@example.com"}}
```

```bash
TOKEN=<accessToken from the response above>
```

Create a product, then order two of them:

```bash
curl -s -X POST localhost:8080/api/inventory/products \
  -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
  -d '{"name":"Widget","sku":"SKU-Widget","price":12.50,"stock":5}'

curl -s -X POST localhost:8080/api/orders/orders \
  -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
  -d '{"productId":"<id from the product response>","quantity":2}'
```

```json
{"id":"...","productId":"...","productName":"Widget","quantity":2,"unitPrice":12.50,"total":25.00,"status":"CONFIRMED","createdAt":"..."}
```

Ordering more than the available stock is rejected by the inventory service and surfaced unchanged — every error in the system uses the same shape:

```json
{"timestamp":"2026-12-17T14:42:12Z","status":409,"error":"Conflict","message":"Insufficient stock for Widget: requested 4, available 3","path":"/orders","requestId":"37352224-d85c-41f9-91b4-1c3152df84e3"}
```

A wrong password at login returns the same shape with status 401 and message `Invalid email or password` (deliberately identical for unknown emails, so accounts cannot be enumerated).

## API reference

| Method and path (via gateway) | Auth | Description |
| --- | --- | --- |
| `POST /api/auth/register` | — | Create account, returns JWT (201) |
| `POST /api/auth/login` | — | Log in, returns JWT |
| `GET /api/auth/me` | Bearer | Current user profile |
| `POST /api/inventory/products` | Bearer | Create product (201) |
| `GET /api/inventory/products` | Bearer | List products |
| `GET /api/inventory/products/{id}` | Bearer | One product |
| `POST /api/inventory/products/{id}/reserve` | Bearer | Atomically reserve stock |
| `POST /api/orders/orders` | Bearer | Place an order (201) |
| `GET /api/orders/orders` | Bearer | The caller's orders, newest first |
| `GET /health` on every service | — | Liveness probe |

## Tests

```bash
mvn test
```

26 tests across the five modules, all passing:

| Module | Tests | What is covered |
| --- | --- | --- |
| `common` | 5 | JWT issue/validate, tampered signature, wrong secret, expiry, malformed token |
| `gateway` | 7 | Token-bucket burst/refill/per-client budgets, prefix stripping, header propagation, 502 on dead upstream, 404 error shape, public health |
| `auth-service` | 5 | Register → login → `/me` flow, PBKDF2 hash storage (never plaintext), duplicate email 409, wrong password 401, validation 400 |
| `inventory-service` | 5 | Create/list/reserve decrements stock, oversell 409 with stock unchanged, 404, unauthenticated 401, public health |
| `order-service` | 4 | Order reserves stock and computes total, token + request-id propagation to inventory, insufficient stock 409, unknown product 404, unauthenticated 401 |

Outbound calls sit behind small interfaces (`UpstreamClient` in the gateway, `InventoryClient` in the order service), so routing, propagation and error mapping are tested in-process with fakes that enforce the real rules, while production adapters speak HTTP.

## Design decisions

- **Stateless auth.** The auth service issues a short-lived HS256 JWT; inventory and order services validate it locally with the shared secret. No session store, no per-request call back to auth.
- **Passwords.** PBKDF2-HMAC-SHA256 with a per-user random salt and 120,000 iterations, stored as `iterations:salt:hash` so the cost factor can rise later without invalidating old hashes. Comparisons are constant-time.
- **Database per service.** Each service owns its schema and its H2 file. The only cross-service interaction is HTTP, which keeps the boundary honest and each service independently deployable.
- **Reserve before confirm.** An order exists only after inventory has decremented stock in its own transaction, so two concurrent orders cannot both claim the last unit. Inventory's 404/409 decisions propagate to the client unchanged.
- **One error shape.** `ApiError {timestamp, status, error, message, path, requestId}` for validation failures, domain errors, auth rejections, rate limiting and gateway failures alike — clients write one error parser.
- **Traceability.** The gateway assigns or propagates `X-Request-Id`; it is echoed on every response, forwarded on every hop (including order → inventory), and embedded in error bodies.
- **Rate limiting at the edge.** A per-client token bucket (burst 60, refill 10/second by default, configurable in `gateway/src/main/resources/application.yml`) protects all upstreams with 429 plus `Retry-After`; health checks are exempt.
- **No framework magic for security primitives.** JWT signing/validation and password hashing use JDK cryptography directly, keeping the dependency surface small and the mechanics visible — the right trade for a reference build. In a larger production system these would typically come from Spring Security and a dedicated identity provider.

## Project layout

```
spring-boot-microservices/
├── pom.xml                  parent POM, module reactor
├── common/                  shared error shape, JWT, filters, health
├── gateway/                 routing, rate limiting, request ids
├── auth-service/            accounts, PBKDF2, JWT issuing
├── inventory-service/       products and stock reservation
├── order-service/           orders, calls inventory to reserve
└── scripts/run-all.sh       build and start everything locally
```

## License

MIT License. Copyright (c) 2026 Aryanmouli Cherupalli. See [LICENSE](LICENSE).
