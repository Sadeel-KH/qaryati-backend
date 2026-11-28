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

## Project Structure

The code is organized as a modular monolith, package-by-feature, under `src/main/java/com/qaryati/`:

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

## Database

Schema changes are managed only by Flyway migrations in `src/main/resources/db/migration`. Hibernate only validates the schema (`ddl-auto: validate`).

**Migration numbering:** a new migration must have a version higher than the highest one already applied on any shared database. Flyway refuses to start if a lower-numbered migration has not been applied. If you ever need to reset your local database: `docker compose down -v`.

## Security

Authentication uses JWT bearer tokens (HS256, 30-minute expiry). Passwords are hashed with BCrypt.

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

All endpoints are under `/api/v1`. Interactive documentation is available in Swagger UI when running with the `dev` profile: `http://localhost:8080/swagger-ui.html`.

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

Example: list the landmarks of village 1, 20 per page, sorted by name:

```
GET /api/v1/villages/1/landmarks?page=0&size=20&sort=name
```

Deleted records are only marked with a `deleted` flag, so they are hidden from the API but kept in the database.

### Geocoding

The `integration` package wraps an external geocoding provider (OpenStreetMap Nominatim) behind a `GeocodingProvider` interface, with retry and exponential backoff, a request-rate limit that respects the provider's usage policy, and a cache. Set `GEOCODING_CONTACT` so requests identify the project.

## Testing

Run the full test suite (unit and integration tests, no external services needed):

```
./mvnw test
```

Run only the content service unit tests:

```
./mvnw test -Dtest="*ServiceTest"
```

## Performance testing

The read-stress scenario is in `k6/read-stress.js`: ramp up to 30 virtual users over 90 seconds, reading random pages of landmarks, events and heritage items for villages 1-5. Thresholds: error rate below 1% and p95 latency below 500 ms.

Requirements: [k6](https://k6.io/).

1. Disable rate limiting for the measurement only. Set `RATE_LIMIT_ENABLED=false` in `.env`, then:
   ```
   docker compose up -d --force-recreate app
   ```
   Otherwise k6 (which sends far more than 100 requests per minute from one machine) receives `429` responses.
2. Run a warm-up round, then the measured rounds:
   ```
   k6 run k6/read-stress.js
   k6 run --summary-export=k6-run-1.json k6/read-stress.js
   ```
   Do not pass `--duration`: it overrides the stages defined in the script.
3. **Restore rate limiting afterwards**: remove the `RATE_LIMIT_ENABLED=false` line from `.env` and recreate the container.

Result files (`k6-*.json`) are measurement artifacts and are not committed.

## Team Workflow

- Every change goes through a Pull Request reviewed by another member.
- No direct pushes to `main`.
- No passwords or sensitive data in the repository.
- Important design decisions are recorded as ADRs in `docs/adr/`.