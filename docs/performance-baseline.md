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