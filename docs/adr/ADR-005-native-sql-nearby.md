# ADR-005: Native SQL for the nearby-villages query

- Status: Accepted
- Date: 2026-11-28
- Owner: Rawan Mohammad (Member 1, Villages & Identity)

## Context
The API must list villages close to a given village, within a radius, sorted by distance. The project
requires ORM for normal data access and native SQL for selected cases. Distance needs trigonometric
functions, and the result is a ranked, limited list.

## Decision
`VillageRepository.findNearby` is a PostgreSQL native query (`@Query(nativeQuery = true)`), called by
`VillageService.nearby` and exposed as `GET /api/v1/villages/{id}/nearby?radiusKm=&limit=`.
- The spherical law of cosines is computed in the database; filtering, ordering and `LIMIT` also happen
  there, so only the final rows reach the application.
- The result is a small interface projection (`id`, `nameAr`, `nameEn`, `distanceKm`), not an entity.
- `LEAST(1.0, ...)` protects `acos` from rounding errors above 1.
- A subquery lets the `distanceKm` alias be filtered in `WHERE`.
- Values are bound with `@Param`, never concatenated, so there is no SQL injection risk.
- Soft-deleted villages and villages without coordinates are excluded.
- Input is validated in the service: `radiusKm` in (0, 200], `limit` in [1, 50]; the reference village
  must exist and have coordinates.
- Everything else stays on JPA (Specifications, entity graphs).

## Alternatives considered
1. **JPQL / Criteria API:** no portable `acos`/`radians`, so the logic does not fit.
2. **Load all villages and compute in Java:** moves the whole table to the application on every request.
3. **PostGIS (`ST_DWithin`, GiST index):** best at scale, but adds a DB extension and a custom image.
4. **Bounding-box pre-filter on indexed latitude/longitude:** cheaper than a full scan, more query logic.

## Consequences
- Good: one round trip, a small result, a clear example of justified raw SQL.
- Cost: PostgreSQL-specific syntax (`::numeric`), so not database-portable. The distance is computed for
  every non-deleted village (no index use): acceptable for hundreds or a few thousand villages.
  It was not load-tested.
- Revisit: bounding box or PostGIS if the number of villages grows; add k6 coverage for this endpoint.