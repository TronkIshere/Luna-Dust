# P9 simulation test suite: plan, results and evidence

> Issue [#142](https://github.com/TronkIshere/Luna-Dust/issues/142) (P9-QA-01). Simulation only: local validator and approved devnet, no real value ([ADR-10](../../ARCHITECTURE_DECISIONS_TO_RESOLVE.md#adr-10-final-decision-and-evidence-p9)). Load testing is out of scope.

## 1. Plan

Pass rule: every scenario below passes in one run on the same commit, and the full gameplay suite passes with the chain disabled (the default).

| Area | Scenario | Test | Environment |
|---|---|---|---|
| Independence | Chain off by default; no intent written; game plays | `ChainDisabledTest.theChainIsOffByDefault`; full service suite, staging and online E2E in `validate_local.py` | PostgreSQL (Testcontainers) |
| Outbox | Intents commit and roll back with the game transaction | `ChainOutboxTest.intentsCommitAndRollBackWithTheGameTransaction` | PostgreSQL |
| Outbox | Submitted once, followed to finality | `ChainOutboxTest.theWorkerSubmitsOnceAndFollowsTheChainToFinality` | PostgreSQL + mock |
| Outbox | Ambiguous submit parked as `unknown` with its attempt ID, never resubmitted | `ChainOutboxTest.anAmbiguousSubmitIsParkedAndNotResubmitted` | PostgreSQL + mock |
| Outbox | Definite failures and unreadable statuses recorded; interrupted claim becomes `unknown`; invalid intents rejected | `ChainOutboxTest.definiteFailuresAndUnreadableStatusesAreRecorded`, `anInterruptedClaimBecomesUnknown`, `invalidIntentsAreRejected` | PostgreSQL + mock |
| Mock adapter | Every lifecycle state and failure mode reachable (finalized, failed, expired, dropped, lost ack, timeout before send, unknown status, status error); retries never duplicate effects | `MockChainAdapterTest.everyStateAndFailureModeIsReachable`, `retriesNeverDuplicateEffects`; `MockChainFlowTest.anIntentLandsOnTheMockChainExactlyOnce` | Mock |
| Reconciliation | Clean state: zero mismatches; injected mismatch detected and alerted; unknown intents resolved or reported; unreadable chain reported | `ChainReconcilerTest` (4 tests) | PostgreSQL + mock |
| IP-6 | 40 settlements with crashes, duplicate deliveries and mixed chain failures | `Ip6FlowTest.settlementRewardsReachTheChainOnceUnderInjectedFailures` | HTTP + PostgreSQL + mock |
| Solana adapter | RPC down: no success, nothing sent; lost send reply carries the signature and resolves by status (submitted, expired, finalized); failed preflight is a definite failure; executed-but-failed transaction is failed | `SolanaFailureTest` (4 tests) | Scripted JSON-RPC on 127.0.0.1 |
| Solana adapter | Endpoint guard: local always, devnet only when approved, mainnet and others never | `SolanaEndpointTest.onlyLocalValidatorsAndApprovedDevnetAreAllowed` | None |
| Solana adapter | Mint, transfer, burn, freeze and thaw on a real validator; frozen Core asset cannot move; invalid, non-positive and over-balance intents fail; unseen signature is `unknown` | `SolanaLocalValidatorTest` (2 tests) | Agave 4.4.1 `solana-test-validator`, Core program cloned |
| Wallet linking | Valid signature links and a replay is rejected; altered, wrong-key, malformed and expired requests rejected; one wallet per account and per address with audited relink and unlink; signing page served without login | `WalletTest` (4 tests) | HTTP + PostgreSQL |

## 2. How to run

The local validator cannot run in hosted CI (the project validates locally, [GITHUB_WORKFLOW.md](../../execution/GITHUB_WORKFLOW.md)), so the validator scenarios are a documented manual run. Everything else runs in `scripts/ci/validate_local.py`.

1. In WSL: `solana-test-validator --reset --clone-upgradeable-program CoREENxT6tW1HoK8ypY1SxRMZTcVPm7R94rH4PZNhX7d --url https://api.devnet.solana.com` ([DEVELOPMENT_ENVIRONMENT.md §4.7](../../../DEVELOPMENT_ENVIRONMENT.md#47-backend-service-and-local-staging)).
2. From `server/`:

```text
LUNA_SOLANA_TEST_RPC=http://127.0.0.1:8899 ./mvnw -pl service -am verify -Dsurefire.failIfNoSpecifiedTests=false \
  -Dtest='SolanaLocalValidatorTest,SolanaFailureTest,SolanaEndpointTest,MockChainAdapterTest,MockChainFlowTest,ChainOutboxTest,ChainDisabledTest,ChainReconcilerTest,WalletTest,Ip6FlowTest'
```

## 3. Results (2026-11-26, Agave 4.4.1, branch `feature/142-p9-qa-01`)

All 26 tests pass, `BUILD SUCCESS`.

```text
Tests run: 1  ChainDisabledTest
Tests run: 6  ChainOutboxTest
Tests run: 4  ChainReconcilerTest
Tests run: 2  MockChainAdapterTest
Tests run: 1  MockChainFlowTest
Tests run: 1  SolanaEndpointTest
Tests run: 4  SolanaFailureTest
Tests run: 2  SolanaLocalValidatorTest (178.2 s)
Tests run: 1  Ip6FlowTest
Tests run: 4  WalletTest
Tests run: 26, Failures: 0, Errors: 0, Skipped: 0
```

Local validator transactions (all through the port):

```text
MINT {owner=not-a-key, amount=1} -> FAILED invalid:...
MINT {amount=0} -> FAILED invalid:...
TRANSFER {amount=1000000} -> FAILED rejected:... (preflight)
MINT 5 -> FINALIZED 2X8ZY3DAE9qWcyQDs57Y5CeoytD8fLyMe6L4jWnQt5zsYvoWBv4ysHapsynxgY3k3MQCAgKvfUD3MXgvz2TWPW8U
MINT 10 (treasury) -> FINALIZED 2novecaUWSUwhY8qBBx6SHg5zBSSnozVFCsaTvX2F4unPsK7Jtb5hDwsgLSTTyrFxTQ7XnTsTkkrmohPciJi8fjY
TRANSFER 3 -> FINALIZED 42HFwb1MZgNceNPVtQkMEmQdhCySZqyL1UiWbpxb8s89TRWYs1kjwvqwUj8FWp9gHYDRqSxuktkdbF2sWbYRQRPo
BURN 2 -> FINALIZED 4GLQowXqxoUqJ4FJgyR9Ry4tuxaZSXUje5rsgQUAAvPLz7ycreK2R9DwXzJk1otgUU3D2GdUELmFm2VkdSmyobpq
FREEZE Core asset -> FINALIZED 23ukmwF3Q3LPYS89qVFdpRfwFttwVL4nU4mtjEuNPX77XZfomkd5WHsyZW7UgndxdYuXGixtoYN755BLDqAJCghE
THAW Core asset -> FINALIZED 4WrvbxfKenvCDq5RuQj2z3bSKxesLNWKUMzVCWcJ9d8BhzCMnkAZ3nRtxrPvuPRJd1Dagi6kLNdfqSHb5KfpVwJ7
```

IP-6 under injected failures:

```text
IP6 runs=40 awarded=378 on-chain=189 landed=189 resolved_unknown=10, 4 x not_landed (intents never sent; operator decision)
```

Devnet (approved, opt-in `SolanaDevnetSmokeTest`, #141): 3 tLD minted on the official devnet mint `HVSSbCtMCoC5HGKp3V5ZoprjeSHVEMSAA1kjXVt2FB6i`, FINALIZED, balance read back 3.

Independence: the PR's local validation run (chain disabled by default) passes the full service suite, staging health and the online end-to-end loop.

## 4. Known limits

- A signature whose send reply was lost reads `unknown` after a service restart (its expiry is held in memory). Reconciliation reports it `not_landed`; it is never finalized without proof.
- `unknown` intents without an attempt ID (never identifiably sent) wait for an operator decision; nothing replays them automatically.
- No load testing (excluded by #142).
