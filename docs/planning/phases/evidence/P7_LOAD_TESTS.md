# P7 representative load test

[#119](https://github.com/TronkIshere/Luna-Dust/issues/119) · 2026-11-28 ICT · Source baseline `025e7f4ef5f31d673a2297029aafb28e131dbb56`

## Plan and environment

The [pre-registered plan](https://github.com/TronkIshere/Luna-Dust/issues/119#issuecomment-7236274410) sets expected concurrency at two active players in this private staging profile. Four authenticated clients ran the same workload concurrently on the existing loopback staging service and PostgreSQL 18.7. Each client ran three warm-up sessions and 24 measured sessions. Each session sent a hosted expedition start, a read of its current view, and an early retreat that triggers settlement. The four lanes started together and waited 50 ms after each request. The measurement includes that pacing. It excludes setup, the warm-up and database-statistics collection. Public capacity remains unmeasured.

The first warm-up exposed a driver error. The server sequences commands per account but revisions restart per expedition. The driver was corrected before the single measured batch. The plan, workload and thresholds stayed in place.

## Results

| Metric | Threshold | Measured |
|---|---:|---:|
| Concurrent clients | 4, or 2× expected | 4 |
| Hosted command p95, nearest rank | <250 ms | 36.055 ms |
| Unexpected request errors | ≤1% | 0 / 288 (0%) |
| Settlements | 96, one per measured session | 96 |
| Ledger reconciliation discrepancies | 0 | 0 |

The batch took **5.116 s** and settled **18.765 sessions/s**. Individual p95 timings were **35.179 ms** for start, **27.154 ms** for view and **41.225 ms** for settlement. The three warm-up sessions per client produced 36 untimed requests. The [raw measured samples](P7_119_LOAD_SAMPLES.csv) contain the ordinal client and session, operation, response time, status and correctness check.

| PostgreSQL statistic | Change across the measured batch |
|---|---:|
| Transactions committed / rolled back | 700 / 0 |
| Blocks read / buffer hits | 24 / 15,239 |
| Temporary bytes / deadlocks | 0 / 0 |
| Database backends at the two boundaries | 11 / 11 |

Database counters include background staging activity in the measurement window. The throughput figure is specific to early-retreat settlements on loopback. The [existing staging and smoke harness](../../../../scripts/ci/validate_online_loop.py) supplied staging and SQL helpers. The request pattern came from the [existing expedition API cases](../../../../server/service/src/test/java/lunadust/server/expeditions/ExpeditionApiTest.java). The temporary load driver records only synthetic sample identifiers and timing data.

Both acceptance criteria are supported by the pre-registered plan, the completed run and the attached samples.
