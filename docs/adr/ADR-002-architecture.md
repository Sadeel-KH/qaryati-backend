# ADR-002: Modular Monolith with api / application / domain / infra layers

- Status: Accepted
- Date: 2026-10-30
- Owner: Member 1 (Villages & Identity)

## Context
Qaryati is a backend-only system built by four people in about eight weeks.
It needs clear module boundaries, testable business rules, and simple
deployment. The project spec requires a justified architecture, controlled
dependencies, and domain rules independent from infrastructure concerns.

## Decision
We use a **Modular Monolith**: one deployable application, split into modules
(village, population, provenance, heritage, economy, security, integration).
Inside each module the packages are:

- `api`: controllers and DTOs (request/response records, Bean Validation)
- `application`: services, use cases, transaction boundaries
- `domain`: entities and domain rules
- `infra`: repositories (Spring Data JPA, Specifications, native SQL)

Dependency direction: `api -> application -> domain`, `infra -> domain`.
`domain` depends on no other package. Other modules reference villages only by
`village_id`.

Cross-cutting code lives in `common` (unified error model, request-id filter)
and `config` (cache and other configuration).

## Key decisions inside the village module
- **Unified error model:** `ErrorResponse` with code, message, path,
  requestId and field errors, produced by one `@RestControllerAdvice`.
- **Request tracing:** `X-Request-Id` accepted only if it matches a safe
  pattern, otherwise generated; stored in MDC and printed in every log line.
- **Optimistic locking:** `version` column; updates must send the version and
  conflicts return 409.
- **Soft delete:** `deleted` flag, so history is never lost.
- **Search:** JPA Specifications, whitelist of sortable fields, page size
  capped at 100, `@EntityGraph` to avoid N+1.
- **Native SQL:** nearby villages use a Haversine query in PostgreSQL, so
  distance is computed in the database instead of loading all villages.
- - **Caching:** Caffeine in-memory cache for village search results,
  TTL 5 minutes, max 500 entries.
  Composite cache keys include all search, filtering, pagination,
  and sorting parameters to prevent hash collision errors.
  Full cache eviction is applied when villages are created,
  updated, or deleted, and when alternative names are added
  or deleted.
- **Schema:** Flyway migrations only; Hibernate runs with `ddl-auto: validate`.

## Alternatives considered
1. **Microservices:** rejected, too much operational cost for four people and
   no independent scaling need.
2. **Classic layered (controller/service/repository by type):** simpler, but
   groups code by technical type and makes module ownership unclear.
3. **Full hexagonal (ports and adapters):** strongest isolation, but extra
   interfaces and mapping for little gain at this size. We keep JPA entities
   in `domain` as a deliberate trade-off.
4. **Redis cache:** rejected for now, a single instance does not need a
   distributed cache. Revisit if the app is scaled horizontally.

## Consequences
- Good: simple deployment, clear ownership per module, services testable with
  mocks (21 unit tests), easy to extract a module later.
- Cost: JPA annotations in domain classes; the cache is lost on restart and is
  not shared between instances; eviction is coarse (all search entries).