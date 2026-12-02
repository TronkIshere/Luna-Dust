# P5 online failure, security and consistency tests (P5-QA-01)

Issue [#94](https://github.com/TronkIshere/Luna-Dust/issues/94) · 2026-11-25

All scenarios run against the service over HTTP with real PostgreSQL (Testcontainers `postgres:18.7`) in `server/mvnw verify`, which `scripts/ci/validate_local.py` runs on every change. The online loop with the exported Godot client runs in the same validation (step "Online end-to-end loop").

## Test plan and results

| Scenario | Test | Result |
|---|---|---|
| Replayed command (same seq) | `OnlineFailureSuiteTest.duplicateReplayedAndConcurrentCommandsHaveOneEffect` | Stored reply returned byte-identical |
| Concurrent duplicate commands | Same test (two parallel deliveries of one seq) | One reply, `last_seq` advanced once |
| Sequence gap | Same test | 409 `seq_gap` with `last_seq` |
| Duplicate and concurrent requests on idempotency keys | `EffectivelyOnceTest` (1,000 injected runs each for keys and seq) | Zero duplicate effects, zero partial writes |
| Crash mid-settlement, every step | `SettlementTest.aCrashAfterAnyStepRollsBackAndTheRetryReachesTheSameState` (ledger, Chronicle, burns, settlement, audit) and `anExpeditionEndingThroughTheApiSettlesOnceAndSurvivesACrash` | Nothing persists after a crash; the retry equals a clean run |
| Disconnect at every lifecycle state | `aDisconnectAtEveryLifecycleStateResumesTheCommittedView`: Sanctuary, after Embark, after a move, after the ending; each time the server-side authority is dropped and rebuilt from the log | `last_seq` and the resumed view equal the last committed reply |
| Client disconnect and lost response | `game/tests/remote_session_test.gd` (lost reply after commit, client restart, seq gap) against staging | Recovered once, resumed at `last_seq + 1` |
| Hidden-information leakage | `noEndpointReturnsHiddenFields`: every GET endpoint called as admin and player, plus every body seen by the suite, scanned for `seed`, `rng_state`, `layout`, `secret`, `password_hash`, `token_hash`, `request_hash`, `argon2`; v2 replies validated against `contracts/wire/schema.json` in `ExpeditionApiTest` | No hidden field in any response |
| Authorization | `authorizationIsEnforcedOnEveryProtectedEndpoint`: no token and forged token → 401 on protected endpoints; player → 403 on admin endpoints; another account cannot read a run | Enforced |
| Ledger reconciliation | `OnlineFailureSuiteTest` `@AfterAll`, `LedgerTest`, `PlatformFlowTest`, and the online loop's database check | 0 discrepancies |
| Online loop, 3 expeditions | `scripts/ci/validate_online_loop.py` | Endings, deaths, burns and Luna Dust in the database match the client; 0 discrepancies |

## Limits

- Crashes are in-process aborts before commit; real JVM halts were measured in E-10.
- One service node; a second node relies on the seq check to rebuild its cache (shortcut noted in `Expeditions`).
- Load testing is out of scope (P7).
