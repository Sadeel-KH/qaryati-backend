# ADR-001: Technology Stack

**Status:** Accepted
**Date:** 2026-10-24
**Author:** Member 4 (Content & Operations)

## Context

Qaryati is a backend system that stores structured information about Palestinian villages (names, population history, heritage, landmarks, and more). The project requires a relational database, versioned REST APIs, authentication and authorization, and Docker. The course allows us to choose one backend technology (Spring Boot, Node.js with Express or NestJS, or Django/FastAPI), but we must justify our choice.

Our data is highly connected. A village has many names, population records, landmarks, events, and sources. We also need strong security, clear audit trails, and good testing support.

## Decision

We will use:

- **Backend:** Spring Boot 4 with Java 21 (Maven)
- **Database:** PostgreSQL 16
- **Schema migrations:** Flyway
- **Containerization:** Docker and Docker Compose
- **API documentation:** springdoc-openapi (Swagger UI)

## Reasons

| Quality | Why this stack fits |
|---|---|
| Maintainability | Static typing in Java catches many errors at compile time. Spring's package-by-feature structure keeps modules separated. |
| Security | Spring Security is mature and supports JWT, roles, password hashing, and CORS. |
| Testability | Spring Boot Test, JUnit, Mockito, and Testcontainers make unit and integration tests easy. Dependency injection makes mocking simple. |
| Scalability | The app is stateless, so we can run more instances. PostgreSQL supports indexing and query tuning. Caching is easy to add. |
| Development efficiency | Spring Initializr, Spring Data JPA, and Bean Validation reduce boilerplate. Docker Compose starts everything with one command. |

PostgreSQL was chosen because our data is relational and we need foreign keys, constraints, and transactions. It also lets us write native SQL for statistics, which the project requires.

Flyway keeps the database schema under version control, so every team member gets the same database. Hibernate only validates the schema (`ddl-auto: validate`) and never changes it.

## Alternatives Considered

- **NestJS (Node.js):** Fast to develop and has good TypeScript support. But our team knows Java better, and Spring has stronger built-in security and testing tools.
- **Django REST Framework / FastAPI (Python):** Very quick to start. But we prefer strict typing and a clear layered structure for complex domain rules.
- **MySQL:** Also relational, but PostgreSQL has richer features and better support for advanced queries.
- **MongoDB:** Flexible, but our data has many relationships and needs strong consistency, so a document database is not a good fit.

## Consequences

**Positive**
- Strong security, testing, and tooling out of the box.
- Same environment for everyone through Docker.
- Database changes are tracked and reviewable in Pull Requests.

**Negative**
- Java has more boilerplate than Node.js or Python.
- Spring Boot uses more memory and starts slower.
- Team members need to learn Flyway and Docker if they have not used them before.