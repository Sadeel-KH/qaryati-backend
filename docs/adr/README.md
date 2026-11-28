## Security

- Login: `POST /api/v1/auth/login` → `{ "accessToken": "...", "tokenType": "Bearer", ... }`.
  Send it as `Authorization: Bearer <token>`. In Swagger UI use the **Authorize** button.
- Register: `POST /api/v1/auth/register` (always creates a `CONTRIBUTOR`). Admins change roles via
  `PATCH /api/v1/users/{id}/role`.
- First admin: set `ADMIN_USERNAME` and `ADMIN_PASSWORD` in `.env` before the first start.
- `JWT_SECRET` (>= 32 chars) is required outside the `dev` profile.

| Resource | Read | Create | Update | Verify / Reject | Delete |
|---|---|---|---|---|---|
| Villages (+ names, relations) | Public | EDITOR, ADMIN | EDITOR, ADMIN | — | ADMIN |
| Population records | Public | CONTRIBUTOR and above | CONTRIBUTOR and above (DRAFT only) | REVIEWER, ADMIN | ADMIN |
| Sources | Public | CONTRIBUTOR and above | EDITOR, ADMIN | — | ADMIN |
| Geocoding helper | EDITOR, REVIEWER, ADMIN | | | | |
| User management | ADMIN | | ADMIN | | |

Rate limits: 100 requests/min per IP (API), 5/min per IP for login/register. See [ADR-004](docs/adr/ADR-004-security.md).

## External API Integration (Geocoding)

**Purpose:** help editors find coordinates for a village name (`GET /api/v1/geocoding/search?q=`) or the
place for a coordinate (`/reverse?lat=&lon=`). Results are *suggestions only*: nothing is written to village
data automatically, so external data can never silently overwrite verified data.

**Provider:** OpenStreetMap Nominatim (free, no key). Its policy requires an identifying `User-Agent`,
max 1 request/second and caching, which drives the design below.

```
GeocodingController ──► GeocodingService ──► GeocodingProvider (interface) ◄── NominatimGeocodingProvider
   (api, role check)     cache (Caffeine)       replace the provider by adding            RestClient with
                         outgoing rate limit    one implementation, nothing else          timeouts, error mapping
                         retry with backoff     changes
```

| Concern | Decision |
|---|---|
| Abstraction | `GeocodingProvider` port + provider-independent `GeoLocation`. Provider JSON never leaves `NominatimGeocodingProvider`. |
| Timeouts | connect 2 s, read 3 s (configurable). |
| Retry | up to 3 attempts, exponential backoff (1 s, 2 s) + jitter, **only** for timeouts, network errors, HTTP 5xx and 429. Never for other 4xx or unparsable answers. Safe because these are idempotent GET calls. Worst case about 10 s, acceptable for an editor-only helper that is not on the hot read path. |
| Rate limit | token bucket, default 1 request/second to the provider; every real call (including retries) takes a token. |
| Cache | Caffeine, 24 h, max 1000 entries, key = normalized query / rounded coordinates. Failures and empty results are not cached. |
| Failure handling | every provider failure becomes `ExternalServiceException` → HTTP 503 `EXTERNAL_SERVICE_UNAVAILABLE` in the unified error format. Details go to the log only. The rest of the API is unaffected. |
| Testing | provider tested with `MockRestServiceServer` (500, 429, 400, timeout, bad data); service tested with a mocked provider (retry, give-up, rate limit); caching tested in a Spring context. No test calls the real internet. |