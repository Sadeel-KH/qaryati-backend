# Baseline: Read Scenario (before optimization)

Tool: k6 | Scenario: k6/read-scenario.js | Load: up to 20 VUs, 2 minutes
Resources: landmarks, events, heritage-items (villages 1-5, pages 0-9, size 20)

| Metric | Value |
|---|---|
| Average response time | 54.42 ms |
| Median | 22.47 ms |
| p(90) | 122.1 ms |
| p(95) | 183.07 ms |
| Max | 1.54 s |
| Throughput | 13.8 req/s |
| Error rate | 0.00% |
| Total requests | 1659 |

## Observations
- p95 (183 ms) is much higher than the median (22 ms): the tail is slow.
- Throughput is capped by `sleep(1)` in the script (about 20 req/s max for 20 VUs),
  so this run does not show the system's real limit.
- App, PostgreSQL and k6 ran on the same machine, which affects the numbers.


---

# Baseline 2: Stress Scenario (before optimization)

Tool: k6 | Scenario: k6/read-stress.js | Load: 30 VUs, no sleep, 90 seconds
Resources: landmarks, events, heritage-items (villages 1-5, pages 0-9, size 20)

Three runs were executed and the median is reported.

| Run | avg | p95 | Throughput |
|---|---|---|---|
| 1 | 55.6 ms | 126.5 ms | 449 req/s |
| 2 | 52.2 ms | 118.8 ms | 478 req/s |
| 3 | 58.2 ms | 139.0 ms | 429 req/s |
| **Median** | **55.6 ms** | **126.5 ms** | **449 req/s** |

Error rate: 0.00% in all runs.

## Per-resource breakdown (single run)

| Resource | avg | p95 |
|---|---|---|
| landmarks | 67.2 ms | 146.3 ms |
| events | 61.0 ms | 138.3 ms |
| heritage-items | 65.8 ms | 146.6 ms |

## Observations
- The three resources perform almost the same, so the bottleneck is shared, not specific to one resource.
- Indexes on `village_id` already exist for all three tables, so adding an index is not the right optimization.
- Each list request runs two queries (`count(*)` plus the data query with `offset`).
- Run-to-run variation is about 8%, and the first runs were after only a partial JVM warm-up.
  Any improvement must be larger than this variation to be considered real.
- App, PostgreSQL and k6 ran on the same machine.


---

# After optimization: caching paged lists

Change: `@Cacheable` on `listByVillage` for landmarks, events and heritage items, with `@CacheEvict` on writes (PR #13).
Root cause addressed: each list request ran two queries (`count(*)` + data query with `offset`), repeated for the same 150 village/page combinations.

Tool: k6 | Scenario: k6/read-stress.js | Load: 30 VUs, no sleep, 90 seconds (same as baseline)
Rate limiting disabled during measurement. One warm-up run (not counted), then three runs; median reported.

| Run | avg | p95 | Throughput |
|---|---|---|---|
| 1 | 20.2 ms | 47.5 ms | 1222 req/s |
| 2 | 21.9 ms | 50.0 ms | 1129 req/s |
| 3 | 19.7 ms | 45.8 ms | 1257 req/s |
| **Median** | **20.2 ms** | **47.5 ms** | **1222 req/s** |

Error rate: 0.00% in all runs.

## Before / After (median)

| Metric | Before | After | Change |
|---|---|---|---|
| avg | 55.6 ms | 20.2 ms | -64% |
| p95 | 126.5 ms | 47.5 ms | -62% |
| Throughput | 449 req/s | 1222 req/s | +172% |

## Limitations
- Run-to-run variation in the after runs is about 11% in throughput; the improvement is far larger.
- App, PostgreSQL and k6 ran on the same machine.
- The baseline was measured before the security/rate-limiting merge; the after run was measured on the current code with rate limiting disabled.
- Every write evicts all cached lists (`allEntries = true`); this read-only scenario does not measure that cost.

# Write scenario (authenticated create/update)

Tool: k6 | Scenario: k6/write-scenario.js | Load: up to 10 VUs, 70 seconds, JWT auth (login once in setup), rate limiting disabled
Each iteration: POST /landmarks then PUT /landmarks/{id}. Two runs reported (run 1 was colder and excluded; a warm-up run was also excluded).

| Run | create avg / p95 | update avg / p95 | Throughput |
|---|---|---|---|
| 2 | 18.2 ms / 39.8 ms | 19.0 ms / 40.8 ms | 379 req/s |
| 3 | 19.0 ms / 38.9 ms | 19.9 ms / 40.5 ms | 362 req/s |

Error rate: 0.00%. No bottleneck was observed under this load. Test data (k6-load-*) was deleted afterwards.


---

# Appendix: Measurements from a Docker run (not comparable to the tables above)

These numbers come from a different setup and must not be mixed with the before/after comparison.

Setup: k6 stress scenario, 50 VUs, run from inside the Docker network (the app and PostgreSQL also ran in Docker). The `dev` profile was active, so SQL and DEBUG logging added overhead. Rate limiting was disabled.

| Metric | Value |
|---|---|
| Throughput | 190 req/s |
| Average response time | 219 ms |
| p95 | 531 ms |

Why these numbers are higher than the main results: the load is higher (50 vs 30 VUs), the `dev` profile logs every SQL statement, and the app runs in a container. A `prod` profile run would be needed for a fair comparison.

## Cost of authentication

Runs with authentication enabled show an average of about 19 ms and a p95 of about 42 ms. This is consistent with the write scenario above (about 18-20 ms average, about 40 ms p95), so JWT validation adds little latency under this load.

## Notes for anyone repeating the measurements

- On Windows, port forwarding from the host to Docker dropped connections under high load. Running k6 inside the Docker network avoided this.
- p99 is not reported: the k6 summary export used here did not include it. Only avg, median, p90 and p95 are available.
- Set `RATE_LIMIT_ENABLED=false` only while measuring, and re-enable it afterwards.