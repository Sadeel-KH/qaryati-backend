# Qaryati - Palestinian Villages Knowledge Platform

Qaryati is an API-centric backend that organizes reliable, structured information about Palestinian villages: names and origins, geography, population history, heritage and landmarks, agriculture and economy, and public facilities. Every important record can reference its source, and important changes are auditable.

This project is built for the Advanced Software Engineering course (Fall 2026).

## Tech Stack

- Java 21, Spring Boot 4 (Maven)
- PostgreSQL 16
- Flyway (database migrations)
- Spring Security with JWT (HS256)
- Docker and Docker Compose
- springdoc-openapi (Swagger UI)

See [ADR-001](docs/adr/ADR-001-technology-stack.md) for why we chose this stack and [ADR-004](docs/adr/ADR-004-security.md) for the security design.

## Documentation

| Document | Content |
|---|---|
| [docs/adr/](docs/adr/README.md) | Architecture Decision Records (stack, architecture, native SQL, security) |
| [docs/architecture.md](docs/architecture.md) | Architecture diagrams and component boundaries |
| [docs/erd-villages.md](docs/erd-villages.md) | Database schema (ERD): villages, names, administrative affiliation |
| [docs/erd-content-and-provenance.md](docs/erd-content-and-provenance.md) | Database schema (ERD): population, sources, content, audit and users |
| [docs/openapi.json](docs/openapi.json) | OpenAPI 3.1 specification of the API |
| [docs/external-api-integration.md](docs/external-api-integration.md) | Geocoding integration design |
| [docs/performance-baseline.md](docs/performance-baseline.md) | Load-test results, bottleneck and optimization |

## Project Structure

The code is organized as a modular monolith, package-by-feature, under `src/main/java/com/qaryati/` (see [ADR-002](docs/adr/ADR-002-architecture.md) and the [architecture diagrams](docs/architecture.md)):

| Package | Responsibility |
|---|---|
| `village` | Identity, names, administrative affiliation, location |
| `population` | Historical population records |
| `heritage` | History, events, landmarks, culture |
| `economy` | Agriculture, local economy, facilities |
| `provenance` | Sources and audit trail |
| `security` | Authentication and authorization |
| `integration` | External APIs behind an abstraction (geocoding) |
| `common` | Shared error model, rate limiting and utilities |
| `config` | Application configuration |

Feature packages are split into `api`, `domain`, `application`, and `infra`.

## Getting Started

### Requirements

- Docker Desktop
- Git
- (Optional, to run without Docker) JDK 21

### Run with Docker

1. Clone the repository.
2. Copy the environment template:
   ```
   cp .env.example .env
   ```
   On Windows PowerShell: `Copy-Item .env.example .env`
3. Edit `.env` and set the values described in [Environment variables](#environment-variables). At minimum:
   - replace `change_me` in `POSTGRES_PASSWORD`
   - set `JWT_SECRET` to a random string of at least 32 characters (**the container will not start without it**)
4. Start everything:
   ```
   docker compose up --build
   ```
5. The app runs on `http://localhost:8080` (or the port set in `SERVER_PORT`).

To stop: `docker compose down` (add `-v` to also delete the database data).

### Build without Docker

```
./mvnw clean package -DskipTests
```

## Environment variables

All variables live in `.env`, which is git-ignored. Never commit it. `.env.example` is the template.

| Variable | Required | Description |
|---|---|---|
| `POSTGRES_DB`, `POSTGRES_USER`, `POSTGRES_PASSWORD` | Yes | Database name and credentials |
| `DB_URL` | Yes | JDBC URL of the database |
| `SERVER_PORT` | Yes | Port published on the host |
| `JWT_SECRET` | Yes | Signing key for JWT tokens. **At least 32 characters**, otherwise the application refuses to start |
| `CORS_ALLOWED_ORIGINS` | No | Comma-separated list of allowed browser origins (empty = none) |
| `ADMIN_USERNAME`, `ADMIN_PASSWORD` | No | Credentials for an initial admin account (empty = no admin is created) |
| `RATE_LIMIT_ENABLED` | No | Defaults to `true`. Set to `false` **only** for load testing (see [Performance testing](#performance-testing)) |
| `GEOCODING_CONTACT` | No | Contact email sent in the User-Agent to the geocoding provider (Nominatim usage policy) |

Generate a random `JWT_SECRET` in PowerShell:

```powershell
-join ((48..57)+(65..90)+(97..122) | Get-Random -Count 48 | ForEach-Object {[char]$_})
```

Or on Linux/macOS:

```
openssl rand -base64 36
```

After changing `.env`, recreate the container so the new values are read:

```
docker compose up -d --force-recreate app
```

## Configuration

Settings are split by environment using Spring profiles:

| Profile | Purpose |
|---|---|
| `dev` (default) | SQL logging, DEBUG logs, Swagger enabled |
| `prod` | INFO logs, Swagger disabled |

Set the profile with the `SPRING_PROFILES_ACTIVE` environment variable.

Application settings (security, rate limiting, geocoding) are under the `qaryati:` key in `application.yaml`. It must be a top-level key: indenting it under another key silently stops those settings from being read.

### Environment variables

Defined in `.env` (template: `.env.example`). Variables marked **required** have no default.

| Variable | Required | Default | Purpose |
|---|---|---|---|
| `POSTGRES_DB`, `POSTGRES_USER`, `POSTGRES_PASSWORD` | yes | - | Database name and credentials |
| `DB_URL` | yes | - | JDBC URL (`jdbc:postgresql://db:5432/qaryati` inside Docker) |
| `SERVER_PORT` | yes | - | Host port mapped to the app's port 8080 |
| `JWT_SECRET` | yes | - | Signing key for JWT tokens. Use a long random value |
| `JWT_ACCESS_TOKEN_MINUTES` | no | `15` | Access token lifetime |
| `JWT_REFRESH_TOKEN_DAYS` | no | `7` | Refresh token lifetime |
| `CORS_ALLOWED_ORIGINS` | no | empty | Allowed browser origins |
| `ADMIN_EMAIL`, `ADMIN_PASSWORD` | no | empty | Initial admin account |
| `GEOCODING_BASE_URL` | no | `https://nominatim.openstreetmap.org` | Geocoding provider URL |
| `GEOCODING_API_KEY` | no | empty | Geocoding provider key, if the provider needs one |
| `GEOCODING_CONTACT` | no | `unset` | Contact sent to the geocoding provider in the User-Agent. Use a real email: Nominatim rejects requests with a missing or fake contact (HTTP 403) |
| `RATE_LIMIT_ENABLED` | no | `true` | Set to `false` **only** for load testing |

## Database

Schema changes are managed only by Flyway migrations in `src/main/resources/db/migration`. Hibernate only validates the schema (`ddl-auto: validate`). The schema diagrams are in [docs/erd-villages.md](docs/erd-villages.md) (villages, names, administrative affiliation) and [docs/erd-content-and-provenance.md](docs/erd-content-and-provenance.md) (population, sources, content, audit, users), including the main modeling decisions.

**Migration numbering:** a new migration must have a version higher than the highest one already applied on any shared database. Flyway refuses to start if a lower-numbered migration has not been applied. If you ever need to reset your local database: `docker compose down -v`.

**Data access:** the project uses JPA (Spring Data repositories, Specifications, entity graphs) for normal access. One case uses native SQL: `VillageRepository.findNearby` computes the distance between villages in PostgreSQL (`GET /api/v1/villages/{id}/nearby`). The reasons, alternatives and limits are in [ADR-005](docs/adr/ADR-005-native-sql-nearby.md).

## Security

Authentication uses JWT bearer tokens (HS256, 30-minute expiry). Passwords are hashed with BCrypt. Full design: [ADR-004](docs/adr/ADR-004-security.md).

### Auth endpoints

| Method | Path | Access | Description |
|---|---|---|---|
| POST | `/api/v1/auth/register` | Public | Self-register (always creates a `CONTRIBUTOR`) |
| POST | `/api/v1/auth/login` | Public | Returns an access token |
| GET | `/api/v1/auth/me` | Authenticated | Current user (id, username, roles) |

Passwords must be 8-72 characters with at least one letter and one digit.

Example (PowerShell):

```powershell
$base = "http://localhost:8080/api/v1"
$body = @{ username = "demo.user"; password = "Demo12345" } | ConvertTo-Json
Invoke-RestMethod -Method Post -Uri "$base/auth/register" -ContentType "application/json" -Body $body
$login = Invoke-RestMethod -Method Post -Uri "$base/auth/login" -ContentType "application/json" -Body $body
Invoke-RestMethod -Uri "$base/auth/me" -Headers @{ Authorization = "Bearer $($login.accessToken)" }
```

### Roles and permissions

| Action | Required role |
|---|---|
| Read (`GET`) on `/api/v1/**` | Public (no token) |
| `POST` / `PUT` / `PATCH` on content resources | `CONTRIBUTOR`, `EDITOR`, `REVIEWER` or `ADMIN` |
| `POST` / `PUT` / `PATCH` on `/villages`, `PUT` on `/sources` | `EDITOR` or `ADMIN` |
| Verify / reject a population record | `REVIEWER` or `ADMIN` |
| Geocoding endpoints | `EDITOR`, `REVIEWER` or `ADMIN` |
| `DELETE` | `ADMIN` |
| User management (`/users`) | `ADMIN` |

The authoritative rules are in `SecurityConfig`. Order matters: the first matching rule wins.

### Rate limiting

Requests are throttled per client with a token bucket:

| Scope | Limit |
|---|---|
| API | 100 requests per minute |
| Login | 5 requests per minute |

When the limit is exceeded the API returns `429 Too Many Requests` with a `Retry-After` header.

## API

All endpoints are under `/api/v1`. Interactive documentation is available in Swagger UI when running with the `dev` profile: `http://localhost:<SERVER_PORT>/swagger-ui.html` (see [API documentation](#api-documentation)).

### Village endpoints

| Method | Path | Description |
|---|---|---|
| POST | `/villages` | Create a village |
| GET | `/villages/{id}` | Get one village |
| PUT | `/villages/{id}` | Update a village |
| GET | `/villages/{id}/nearby?radiusKm=20&limit=10` | Nearby villages sorted by distance (`radiusKm` in (0, 200], `limit` in [1, 50]) |

### Content endpoints

Each content resource supports the same operations:

| Method | Path | Description |
|---|---|---|
| GET | `/villages/{villageId}/<resource>` | List the resource for a village (paginated) |
| GET | `/<resource>/{id}` | Get one record |
| POST | `/<resource>` | Create a record |
| PUT | `/<resource>/{id}` | Update a record |
| DELETE | `/<resource>/{id}` | Soft delete a record |

Resources:

| Resource | Path | Package | Category field | Source |
|---|---|---|---|---|
| Landmarks | `landmarks` | `heritage` | `landmarkType` | Optional |
| Historical events | `events` | `heritage` | none | Required |
| Heritage items | `heritage-items` | `heritage` | `category` | Optional |
| Economic activities | `economic-activities` | `economy` | `category` | Optional |
| Facilities | `facilities` | `economy` | `facilityType` | Optional |

Example: list the landmarks of village 1, 20 per page, sorted by Arabic name:

```
GET /api/v1/villages/1/landmarks?page=0&size=20&sort=nameAr
```

Deleted records are only marked with a `deleted` flag, so they are hidden from the API but kept in the database.

### Geocoding

The `integration` package wraps an external geocoding provider (OpenStreetMap Nominatim) behind a `GeocodingProvider` interface, with retry and exponential backoff, a request-rate limit that respects the provider's usage policy, and a cache. Set `GEOCODING_CONTACT` so requests identify the project.

Full design (timeouts, retry, rate limit, cache, failure handling, testing): [docs/external-api-integration.md](docs/external-api-integration.md).

### Error model

Every error uses the same JSON body (`ErrorResponse`), produced by one `@RestControllerAdvice` (`GlobalExceptionHandler`). Security errors (401, 403, 429) use the same format.

```json
{
  "timestamp": "2026-11-28T16:59:28.856Z",
  "status": 404,
  "error": "Not Found",
  "code": "RESOURCE_NOT_FOUND",
  "message": "Landmark with id 99999999 was not found",
  "path": "/api/v1/landmarks/99999999",
  "requestId": "b5eb9f6c-8a45-42df-bfb5-c7bbd024653f"
}
```

Validation errors (`VALIDATION_FAILED`) also include a `fieldErrors` list (each item has `field` and `message`). `requestId` matches the request id in the logs, so a client can report it. Internal details (stack traces, provider errors, SQL messages) are logged, never returned.

| HTTP | `code` | When |
|---|---|---|
| 400 | `VALIDATION_FAILED` | Bean validation on the body or on request parameters failed |
| 400 | `BAD_REQUEST` | Malformed JSON, wrong parameter type, missing parameter, or an invalid argument (for example `radiusKm` out of range) |
| 401 | `UNAUTHORIZED` | Missing, invalid or expired token (`WWW-Authenticate: Bearer`) |
| 401 | `INVALID_CREDENTIALS` | Wrong username or password at login |
| 403 | `ACCESS_DENIED` | Authenticated but the role is not allowed |
| 404 | `RESOURCE_NOT_FOUND` | The record does not exist or was soft-deleted |
| 404 | `ENDPOINT_NOT_FOUND` | No endpoint at this path |
| 405 | `METHOD_NOT_ALLOWED` | HTTP method not supported for the path |
| 409 | `INVALID_RESOURCE_STATE` | Operation not allowed in the current state |
| 409 | `CONCURRENT_MODIFICATION` | Optimistic-lock conflict: someone else changed the record (version mismatch) |
| 409 | `DATA_INTEGRITY_VIOLATION` | A database constraint was violated |
| 429 | `RATE_LIMIT_EXCEEDED` | Too many requests (`Retry-After` header) |
| 500 | `INTERNAL_ERROR` | Unexpected failure |
| 503 | `EXTERNAL_SERVICE_UNAVAILABLE` | The geocoding provider failed or timed out |
| 503 | `REVIEWER_CONTEXT_UNAVAILABLE` | The reviewer identity could not be resolved |

### API documentation

The API is documented with OpenAPI 3.1 (springdoc). Three ways to read it:

| Way | How |
|---|---|
| Swagger UI | Run with the `dev` profile and open `http://localhost:<SERVER_PORT>/swagger-ui.html` |
| Live JSON | `http://localhost:<SERVER_PORT>/v3/api-docs` (dev only) |
| Static file | [docs/openapi.json](docs/openapi.json), committed so it can be read or imported without running the app |

To import into API-Dog or Postman, use **Import** and choose `docs/openapi.json`.

The documentation lists every endpoint with its request and response schemas and the possible error responses (400, 401, 403, 404, 409, 429, 500), all using the `ErrorResponse` schema described in [Error model](#error-model). The error responses are added by a global customizer in `OpenApiConfig`, so they show the errors an endpoint can return, not only the ones it always returns.

**Authentication flow**

1. `POST /api/v1/auth/register` with a username and password (creates a `CONTRIBUTOR`).
2. `POST /api/v1/auth/login` returns `accessToken` (valid 30 minutes).
3. Send it on every protected request: `Authorization: Bearer <accessToken>`. In Swagger UI, click **Authorize** and paste the token.
4. Expired or invalid tokens return `401 UNAUTHORIZED`; a role without permission returns `403 ACCESS_DENIED`. See [Roles and permissions](#roles-and-permissions).

To refresh `docs/openapi.json` after API changes, run the app in `dev` and:

```powershell
Invoke-WebRequest -Uri http://localhost:<SERVER_PORT>/v3/api-docs -OutFile docs\openapi.json
```

## Testing

Run the full test suite (unit and integration tests, no external services needed):

```
./mvnw test
```

Run only the content service unit tests:

```
./mvnw test -Dtest="*ServiceTest"
```

Controller tests (MockMvc and Mockito) run against the real security filter chain with the `test` profile (H2 in-memory database, services mocked). They verify HTTP behavior: public reads (200), missing token (401), missing permission (403), validation errors (400), not found (404), created (201) and no content (204):

```
./mvnw test -Dtest="*ControllerTest"
```

## Operations

### Health check

The `app` container has a Docker healthcheck: it requests `/api/v1/villages` and treats any HTTP response as "up" (only a refused connection fails). Check it with:

```
docker ps --format "table {{.Names}}\t{{.Status}}"
```

`qaryati-app` shows `(health: starting)` for up to 60 seconds, then `(healthy)`. A dedicated Actuator endpoint would give a more precise check and is a possible future improvement.

### Load testing

k6 scripts are in `k6/`. Results and analysis: `docs/performance-baseline.md`.

- Set `RATE_LIMIT_ENABLED=false` in `.env` before measuring, otherwise requests get throttled. Re-enable it afterwards.
- On Windows, port forwarding can drop connections under high load. Run k6 from inside the Docker network for stable results.
- Seed test data (a test source plus 200 landmarks, 200 historical events and 200 heritage items per village) before measuring. Run it **once**: it is not idempotent, so running it twice duplicates the rows.

  ```
  Get-Content k6\seed.sql -Raw -Encoding UTF8 | docker exec -i qaryati-db psql -U qaryati -d qaryati
  ```

## Performance testing

Tool: [k6](https://k6.io/). Two scenarios are provided in `k6/`. Full numbers, root-cause analysis and limitations are in [docs/performance-baseline.md](docs/performance-baseline.md).

| Scenario | Script | Load |
|---|---|---|
| Read-heavy | `k6/read-stress.js` | 30 VUs, no sleep, 90 s: random pages of landmarks, events and heritage items for villages 1-5 |
| Write (authenticated) | `k6/write-scenario.js` | 10 VUs, 70 s: `POST /landmarks` then `PUT /landmarks/{id}`, JWT obtained once in `setup()` |

### Results summary

Read scenario, median of 3 runs, before and after caching paged lists (`@Cacheable` on the list queries, `@CacheEvict` on writes):

| Metric | Before | After | Change |
|---|---|---|---|
| Average response time | 55.6 ms | 20.2 ms | -64% |
| p95 latency | 126.5 ms | 47.5 ms | -62% |
| Throughput | 449 req/s | 1222 req/s | +172% |
| Error rate | 0% | 0% | none |

Write scenario (two warm runs): create p95 about 39 ms, update p95 about 41 ms, about 370 req/s, 0% errors. No bottleneck was observed under this load.

Limitations: the app, PostgreSQL and k6 ran on the same machine; the baseline was measured before the security and rate-limiting merge; every write evicts all cached lists, which the read-only scenario does not measure.

### How to run

1. Disable rate limiting for the measurement only. Set `RATE_LIMIT_ENABLED=false` in `.env`, then:
   ```
   docker compose up -d --force-recreate app
   ```
   Otherwise k6 (which sends far more than 100 requests per minute from one machine) receives `429` responses.
2. Run a warm-up round, then the measured rounds.

   Read scenario:
   ```
   k6 run k6/read-stress.js
   k6 run --summary-export=k6-run-1.json k6/read-stress.js
   ```
   Write scenario (needs an existing account; register one first, see [Auth endpoints](#auth-endpoints)):
   ```
   k6 run -e K6_USER=<username> -e K6_PASS=<password> -e LANDMARK_TYPE=OTHER k6/write-scenario.js
   ```
   Do not pass `--duration`: it overrides the stages defined in the scripts. Never put credentials inside the script.
3. The write scenario creates tens of thousands of landmarks named `k6-load-*`, which changes the read results. Delete them afterwards:
   ```
   docker compose exec db psql -U qaryati -d qaryati -c "DELETE FROM landmarks WHERE name_ar LIKE 'k6-load-%';"
   ```
4. **Restore rate limiting afterwards**: remove the `RATE_LIMIT_ENABLED=false` line from `.env` and recreate the container.

Result files (`k6-*.json`) are measurement artifacts and are git-ignored.

## Team Workflow

- Every change goes through a Pull Request reviewed by another member.
- No direct pushes to `main`.
- No passwords or sensitive data in the repository.
- Important design decisions are recorded as ADRs in `docs/adr/`.