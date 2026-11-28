# Architecture

Qaryati is a **modular monolith** (see [ADR-002](adr/ADR-002-architecture.md)): one deployable Spring Boot application, split into feature modules, backed by one PostgreSQL database.

## System context

```mermaid
flowchart LR
    Client["API client<br/>(Swagger UI, k6, other apps)"]
    subgraph Docker["Docker Compose"]
        App["Qaryati backend<br/>Spring Boot 4, Java 21"]
        DB[("PostgreSQL 16")]
    end
    Geo["Nominatim<br/>(OpenStreetMap geocoding)"]

    Client -- "HTTPS /api/v1/** (JWT)" --> App
    App -- "JPA + native SQL<br/>(Flyway migrations)" --> DB
    App -- "HTTP, timeout + retry<br/>behind GeocodingProvider" --> Geo
```

## Request flow

Every request passes through the same cross-cutting pipeline before reaching a module.

```mermaid
flowchart LR
    R["Request"] --> F1["Request-id filter<br/>(X-Request-Id, MDC)"]
    F1 --> F2["Rate limiter<br/>(token bucket)"]
    F2 --> F3["JWT authentication<br/>and role check"]
    F3 --> C["Controller<br/>(api)"]
    C --> S["Service<br/>(application)"]
    S --> D["Entities and rules<br/>(domain)"]
    S --> Re["Repository<br/>(infra)"]
    Re --> DB[("PostgreSQL")]
    C -. "any exception" .-> H["GlobalExceptionHandler<br/>ErrorResponse JSON"]
```

## Modules and layers

```mermaid
flowchart TB
    subgraph Feature["Feature modules: village, population, heritage, economy, provenance"]
        direction LR
        API["api<br/>controllers, DTOs, validation"] --> APP["application<br/>services, transactions"]
        APP --> DOM["domain<br/>entities, rules"]
        INFRA["infra<br/>repositories, native SQL"] --> DOM
        APP --> INFRA
    end

    subgraph INT["integration (geocoding)"]
        direction LR
        GC["GeocodingController"] --> GS["GeocodingService"]
        GS --> GP["GeocodingProvider<br/>(interface)"]
        NP["NominatimGeocodingProvider"] -. implements .-> GP
    end

    SEC["security<br/>JWT, roles, users"]
    COM["common<br/>error model, request id, rate limiting"]
    CFG["config<br/>cache, application settings"]

    Feature -. "use" .-> COM
    Feature -. "use" .-> CFG
    INT -. "use" .-> COM
    SEC -. "use" .-> COM
```

## Boundaries and responsibilities

| Component | Responsibility | May depend on |
|---|---|---|
| `api` | HTTP mapping, DTOs, request validation | `application` |
| `application` | Use cases, transaction boundaries, mapping | `domain`, `infra` |
| `domain` | Entities and business rules | nothing else |
| `infra` | Persistence (Spring Data JPA, Specifications, native SQL) | `domain` |
| `security` | Authentication, authorization, users | `common` |
| `integration` | Own controller and service, with the provider hidden behind the `GeocodingProvider` interface, so Nominatim can be replaced | `common` |
| `common` | Error model, request tracing (`RequestIdFilter`), rate limiting (`RateLimitFilter`) | nothing else |
| `config` | Cache and application configuration | nothing else |

Modules reference villages only by `village_id`, never by direct entity relations, so each module can be changed or extracted independently.