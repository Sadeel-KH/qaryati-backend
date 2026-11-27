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

## Team Workflow

- Every change goes through a Pull Request reviewed by another member.
- No direct pushes to `main`.
- No passwords or sensitive data in the repository.
- Important design decisions are recorded as ADRs in `docs/adr/`.