# ADR-004: Authentication and Authorization Architecture

- Status: Accepted
- Owner: Member 3 (Security & External API)

## Context
Qaryati stores data whose quality matters. The spec requires real accounts, role- and permission-based
authorization enforced on the backend, an auditable actor for every change, and a team-wide identity contract.
The API has no UI and may be scaled horizontally, so the server keeps no session state.

## Decision
- **Accounts:** `app_user` (normalized email, BCrypt hash with strength 12, status ACTIVE/DISABLED/LOCKED).
  Registration always assigns CONTRIBUTOR; roles change only through `PUT /users/{id}/roles` which needs
  `USER_MANAGE` and is refused for the caller's own account.
- **RBAC with permissions:** tables `app_role`, `app_permission`, `app_user_role`, `app_role_permission`, seeded  and migrated by
  Flyway (V13). Authorization is by permission (`hasAuthority('POPULATION_VERIFY')`), roles are just named bundles.
- **Enforcement:** `SecurityConfig` allows only the explicit `PublicEndpoints` allowlist and requires a token for
  everything else; each handler carries `@PreAuthorize`. `EndpointSecurityInventoryTest` fails the build if any
  endpoint is neither allowlisted nor annotated, so new modules are covered automatically.
- **Tokens:** access token = JWT (HS256, 15 min) with `sub` = user database id, `email`, `roles`, `permissions`.
  Refresh token = opaque 256-bit random value, 7 days, stored only as SHA-256 hash, rotated on every use;
  presenting a revoked token revokes its whole family (theft detection). Logout, role change and account disable
  revoke refresh tokens.
- **Identity contract:** the principal is `AuthenticatedUser(Long id, ...)`. `CurrentUserProvider` and
  `AuditActorProvider` read it; no module accepts `createdBy`/`changedBy`/reviewer from a request body.
- **Secrets:** `JWT_SECRET` from the environment (>= 32 bytes, app refuses to start otherwise). First admin from
  `ADMIN_EMAIL`/`ADMIN_PASSWORD`.
- **API protection:** explicit CORS allow-list (no wildcard, no credentials), in-memory token-bucket rate limiting
  (login/register/refresh 5/min per IP, API 100/min per IP), security headers, generic error messages.

## Alternatives considered
Server sessions (needs shared store); external IdP such as Keycloak (too heavy here); RS256 (no second verifier);
roles-only checks (too coarse for the matrix); refresh tokens as JWTs (cannot be revoked individually);
Redis/Bucket4j rate limiting (needed only with several instances).

## Consequences
- Good: stateless, least privilege through permissions, secure by default, rotation limits token theft.
- Cost: role/status changes reach an already issued access token only after it expires (max 15 min);
  rate-limit counters are per instance; expired refresh-token rows are not purged yet;
  GET of draft population records is public (data-quality decision to revisit with Member 2).