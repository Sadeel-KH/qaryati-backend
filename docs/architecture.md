
# Qaryati – System Architecture

## 1. Architecture Overview

Qaryati follows a Modular Monolith architecture using Spring Boot.
The backend is deployed as a single application with clearly separated
functional modules and a shared PostgreSQL database.

```mermaid
flowchart TD
    Client["API Clients / Interactive Map"]
    API["REST API /api/v1"]
    Security["Spring Security - JWT - RBAC"]
    
    Client --> API
    API --> Security

    subgraph APP["Spring Boot Modular Monolith"]
        Security --> Village["Village & Identity"]
        Security --> Population["Population"]
        Security --> Heritage["Heritage & History"]
        Security --> Economy["Economy & Facilities"]
        Security --> Provenance["Provenance"]
        Security --> Map["Interactive Map"]
        Security --> Integration["Geocoding Integration"]
        Security --> Users["User Management"]

        Village --> Audit["Audit Module"]
        Population --> Audit
        Heritage --> Audit
        Economy --> Audit

        Village --> SearchCache["Village Search Cache"]
        Integration --> GeoCache["Geocoding Cache"]

        Common["Shared Error Handling, Logging and Rate Limiting"]
        Config["Application Configuration"]
    end

    Village --> DB[("PostgreSQL 16")]
    Population --> DB
    Heritage --> DB
    Economy --> DB
    Provenance --> DB
    Map --> DB
    Users --> DB
    Audit --> DB

    Integration --> External["OpenStreetMap Nominatim"]
    Map --> Boundaries["GeoJSON Boundaries"]
    Flyway["Flyway Migrations"] --> DB
```

## 2. Internal Module Structure

Most business modules follow four internal layers.

```mermaid
flowchart TD
    API["API Layer - Controllers and DTOs"]
    Application["Application Layer - Services and Transactions"]
    Domain["Domain Layer - Entities and Business Rules"]
    Infra["Infrastructure Layer - Repositories and SQL"]
    DB[("PostgreSQL")]

    API --> Application
    Application --> Domain
    Application --> Infra
    Infra --> Domain
    Infra --> DB
```

## 3. Deployment Architecture

```mermaid
flowchart TD
    Client["API Client"]

    subgraph Docker["Docker Compose"]
        App["qaryati-app - Spring Boot - Port 8080"]
        DB[("qaryati-db - PostgreSQL 16")]
        Volume[("pgdata Persistent Volume")]

        App --> DB
        DB --> Volume
    end

    Client --> App
    App --> External["Nominatim Geocoding API"]
```

## 4. Module Responsibilities

| Module | Responsibility |
|---|---|
| Village | Village identity, names, administrative information and search |
| Population | Population records and verification |
| Heritage | Historical events, heritage items and landmarks |
| Economy | Economic activities and public facilities |
| Provenance | Sources and reference information |
| Security | Authentication, authorization and user management |
| Audit | Recording important data modifications |
| Map | Map data and governorate boundaries |
| Integration | External geocoding provider integration |
| Common | Error handling, request tracing and rate limiting |
| Config | Shared application configuration |

## 5. Caching Strategy

- Village search: Caffeine, 5-minute TTL, maximum 500 entries.
- Geocoding: Caffeine, 24-hour TTL, maximum 1000 entries.
- Separate caches are used for village search and geocoding.

## 6. Architecture Rationale

The Modular Monolith approach provides:

- Clear functional module boundaries.
- Simple deployment and maintenance.
- Controlled dependencies.
- Testable application services.
- Reduced operational complexity.
- A shared transactional relational database.

See [ADR-002](adr/ADR-002-architecture.md) for the architectural
decision and its trade-offs.
