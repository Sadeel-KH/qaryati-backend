# Qaryati - Palestinian Villages Knowledge Platform

Qaryati is an API-centric backend that organizes reliable, structured information about Palestinian villages: names and origins, geography, population history, heritage and landmarks, agriculture and economy, and public facilities. Every important record can reference its source, and important changes are auditable.

This project is built for the Advanced Software Engineering course (Fall 2026).

## Tech Stack

- Java 21, Spring Boot 4 (Maven)
- PostgreSQL 16
- Flyway (database migrations)
- Docker and Docker Compose
- springdoc-openapi (Swagger UI)

See [ADR-001](docs/adr/ADR-001-technology-stack.md) for why we chose this stack.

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
| `integration` | External APIs behind an abstraction |
| `common` | Shared error model and utilities |
| `config` | Application configuration |

Feature packages are split into `api`, `domain`, `application`, and `infra`.

## Getting Started

### Requirements

- Docker Desktop
- Git
- (Optional, to run without Docker) JDK 21

### Run with Docker

1. Clone the repository.
2. Copy the environment template and set a password:
   ```
   cp .env.example .env
   ```
   On Windows PowerShell: `Copy-Item .env.example .env`
3. Edit `.env` and replace `change_me` with your own password.
4. Start everything:
   ```
   docker compose up --build
   ```
5. The app runs on `http://localhost:8080`.

To stop: `docker compose down` (add `-v` to also delete the database data).

### Build without Docker

```
./mvnw clean package -DskipTests
```

## Configuration

Settings are split by environment using Spring profiles:

| Profile | Purpose |
|---|---|
| `dev` (default) | SQL logging, DEBUG logs, Swagger enabled |
| `prod` | INFO logs, Swagger disabled |

Set the profile with the `SPRING_PROFILES_ACTIVE` environment variable. Secrets live in `.env`, which is git-ignored. Never commit it.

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

Schema changes are managed only by Flyway migrations in `src/main/resources/db/migration`. Hibernate only validates the schema (`ddl-auto: validate`).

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

## Testing

Unit tests for the content services use JUnit 5 and Mockito and do not need a database:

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

## Team Workflow

- Every change goes through a Pull Request reviewed by another member.
- No direct pushes to `main`.
- No passwords or sensitive data in the repository.
- Important design decisions are recorded as ADRs in `docs/adr/`.