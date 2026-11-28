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