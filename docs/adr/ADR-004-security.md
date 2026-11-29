# ADR-004: Security — stateless JWT, role-based access, rate limiting

- Status: Accepted
- Owner: Member 3 (Security & External API)

## Context
Qaryati stores data whose quality matters (population, history). The spec requires authentication and
authorization, auditable changes, and a definition of who may create/edit/verify/delete each kind of
information. The API is consumed by clients we do not control (no UI), and we want to scale horizontally
later, so the server should not hold session state.

## Decision
- **Authentication:** username + password; passwords hashed with **BCrypt (strength 12**, configurable;
  4 in tests). Input limited to 8–72 chars (BCrypt limit) with one letter and one digit.
- **Tokens:** stateless **JWT signed with HS256**, 30 minutes lifetime, issued at `POST /api/v1/auth/login`.
  Claims: `sub` = user id, `username`, `roles`, `iss`, `iat`, `exp`. The user id in `sub` is what the audit
  log (`changed_by`) and the population reviewer (`reviewed_by`) store. Built on Spring Security's
  resource-server support (Nimbus), no custom crypto.
- **Secret management:** `JWT_SECRET` comes from the environment (`.env`, git-ignored). It must be >= 32 bytes;
  the application refuses to start otherwise. Only the `dev` profile has a clearly-marked non-secret default.
- **Authorization:** four roles (CONTRIBUTOR, EDITOR, REVIEWER, ADMIN) enforced centrally in
  `SecurityConfig` (first match wins, `anyRequest().denyAll()`), so the whole permissions table is in one
  place and new endpoints are protected by default. Reads are public. Self-registration only creates
  CONTRIBUTOR; an ADMIN promotes users. The first ADMIN is created from `ADMIN_USERNAME`/`ADMIN_PASSWORD`.
- **Errors:** 401/403/429 use the same `ErrorResponse` format (with `requestId`) as the rest of the API.
- **Login hardening:** one generic error for unknown user / wrong password / disabled user, dummy hash check
  so timing does not reveal valid usernames, failed logins are logged without the typed username.
- **CORS:** explicit origin allow-list from configuration (empty = no cross-origin access), no credentials.
- **Rate limiting:** in-memory token bucket per client IP: 100 req/min for the API, 5 req/min for
  login/register. Excess requests get 429 + `Retry-After`. Can be switched off (`RATE_LIMIT_ENABLED=false`)
  for load tests.
- **Sensitive data:** passwords/hashes/tokens never appear in logs or audit snapshots.

## Alternatives considered
1. **Server sessions:** simpler revocation, but needs shared session storage when scaling.
2. **External IdP (Keycloak/OAuth2):** most complete, but heavy infrastructure for this project.
3. **RS256 (asymmetric keys):** needed when other services verify tokens; unnecessary for one app.
4. **`@PreAuthorize` on each method:** permissions would be scattered; a central table is easier to review.
5. **Bucket4j / Redis rate limiting:** better for several instances; too much for one instance.
6. **Refresh tokens:** better UX; adds storage and revocation logic. Not needed now.

## Consequences
- Good: stateless, horizontally scalable, one place to review permissions, secure by default.
- Cost: a role change or disabled account only takes effect when the current token expires (max 30 min);
  tokens cannot be revoked early. Rate-limit counters are per instance and lost on restart. Any draft can be
  edited by any contributor (no per-record ownership yet).
- Revisit: refresh tokens + token revocation list, shared rate-limit store, ownership rule for drafts.