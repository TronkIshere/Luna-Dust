# P7 — Canto I Hardening and Release (Detailed Phase Plan)

> Source: [PHASE_BREAKDOWN.md](../PHASE_BREAKDOWN.md) §4 P7 · G2 criteria: [ROADMAP.md](../../ROADMAP.md) §4 · Issues: [PHASE_ISSUE_INDEX.md](../execution/PHASE_ISSUE_INDEX.md#p7--canto-i-hardening-and-release) · Estimate 4–8 weeks (provisional)

## 1. Overview

| Item | Content |
|------|---------|
| Purpose | Release-grade quality, then the launch of Canto I |
| Objectives | Regression consolidation. Security review. Load tests. Ledger sanity. Release operations. Distribution decision and preparation. Closed beta. Release candidate. G2. |
| Why it exists | Trust in permadeath and burning depends on stable saves, settlement and security |
| Expected outcomes | Canto I live, with monitoring and recovery in place |
| Entry criteria | [#116](https://github.com/TronkIshere/Luna-Dust/issues/116) `P6-GATE-01` accepted |
| Exit criteria | ROADMAP G2: Canto I complete start to finish, accepted #306 human pacing evidence against the approximately 90-minute target, no duplicate settlement or item duplication under chaos tests, saves migrate, beta stability acceptable, monitoring and backups in place |
| Phase-level acceptance | [#125](https://github.com/TronkIshere/Luna-Dust/issues/125) `P7-INT-01` then [#126](https://github.com/TronkIshere/Luna-Dust/issues/126) `P7-GATE-G2` |
| Definition of Done | The owner's launch decision is recorded. Release notes published. |

## 2. Scope

- **In scope:** QA, security, performance, ledger sanity, operations, distribution, closed beta, release.
- **Out of scope:** new features or content. Blockchain features.
- **Assumptions:** OQ-05 decided before any storefront commitment.
- **Constraints:** release-grade gates. No bypassing failed checks.
- **Open:** OQ-05 (until [#122](https://github.com/TronkIshere/Luna-Dust/issues/122) `P7-DEC-05`), OQ-21 implications.
- **Replanning triggers:** critical security or settlement findings → G2 delayed until fixed.

## 3. Workstreams

| Workstream | Issues |
|-----------|--------|
| Quality assurance | [#117](https://github.com/TronkIshere/Luna-Dust/issues/117) `P7-QA-01`, [#118](https://github.com/TronkIshere/Luna-Dust/issues/118) `P7-QA-02`, [#119](https://github.com/TronkIshere/Luna-Dust/issues/119) `P7-QA-03`, [#120](https://github.com/TronkIshere/Luna-Dust/issues/120) `P7-QA-04`, [#124](https://github.com/TronkIshere/Luna-Dust/issues/124) `P7-QA-05`, [#306](https://github.com/TronkIshere/Luna-Dust/issues/306) `P7-QA-06` (human new-player data owed by the P6 run; gates G2) |
| Operations | [#121](https://github.com/TronkIshere/Luna-Dust/issues/121) `P7-OPS-01`, [#123](https://github.com/TronkIshere/Luna-Dust/issues/123) `P7-OPS-02` |
| Decisions | [#122](https://github.com/TronkIshere/Luna-Dust/issues/122) `P7-DEC-05`, [#99](https://github.com/TronkIshere/Luna-Dust/issues/99) `P7-DEC-21` (moved from P6 on 2026-11-26; gates #123) |
| Integration and release | [#125](https://github.com/TronkIshere/Luna-Dust/issues/125) `P7-INT-01`, [#126](https://github.com/TronkIshere/Luna-Dust/issues/126) `P7-GATE-G2` |

## 4. Task dependencies

| Task | Hard | Soft | Feeds |
|------|------|------|-------|
| QA-01…QA-04 | [#116](https://github.com/TronkIshere/Luna-Dust/issues/116) `P6-GATE-01` | — | QA-05 |
| [#121](https://github.com/TronkIshere/Luna-Dust/issues/121) `P7-OPS-01` | [#98](https://github.com/TronkIshere/Luna-Dust/issues/98) `P5-GATE-01` | [#116](https://github.com/TronkIshere/Luna-Dust/issues/116) `P6-GATE-01` | QA-05 |
| [#122](https://github.com/TronkIshere/Luna-Dust/issues/122) `P7-DEC-05` | [#7](https://github.com/TronkIshere/Luna-Dust/issues/7) `P0-GATE-01` | — | OPS-02 |
| [#123](https://github.com/TronkIshere/Luna-Dust/issues/123) `P7-OPS-02` | DEC-05, [#116](https://github.com/TronkIshere/Luna-Dust/issues/116) `P6-GATE-01` | — | INT-01 |
| [#124](https://github.com/TronkIshere/Luna-Dust/issues/124) `P7-QA-05` | QA-01…04, OPS-01 | — | INT-01 |
| [#125](https://github.com/TronkIshere/Luna-Dust/issues/125) `P7-INT-01` | QA-05, OPS-02 | — | G2 |

## 5. Parallel development

QA-01, QA-02, QA-03 and QA-04 start together after P6. OPS-01 can start once P5 is done (parallel with P6). DEC-05 can be decided anytime after P0. **Shared:** the release pipeline (owned by QA-01). Changes to it are coordinated. **Checkpoint:** QA-05 (closed beta), then INT-01.

## 6. Integration checkpoints

| Checkpoint | Upstream | Result | Tests | Failure/recovery |
|-----------|----------|--------|-------|------------------|
| [#124](https://github.com/TronkIshere/Luna-Dust/issues/124) `P7-QA-05` Closed beta | QA-01…04, OPS-01 | Real players on production-like infrastructure | Stability thresholds agreed before the beta | Fix cycle. Owner may accept non-critical risks. |
| [#125](https://github.com/TronkIshere/Luna-Dust/issues/125) `P7-INT-01` IP-5 Release candidate | QA-05, OPS-02 | RC proven end-to-end | Full regression, beta-save migration, playthrough | No release until green |

## 7. Testing strategy

Include two-client regression coverage on the release candidate for the shared Sanctuary, direct trade and co-op expeditions. Exercise concurrent offers, retries and disconnects, ledger and inventory reconciliation, timer races, reconnect to separate encounters, and solo play. Use the [P5 acceptance flow](P5_ONLINE_BACKEND_FOUNDATION.md#61-two-client-online-play) with production content. Repeat the [bounty payout and ineligibility checks](P5_ONLINE_BACKEND_FOUNDATION.md#62-abandonment-bounties) against the release ledger.

- Full regression: functional, integration, determinism, contract, migration, E2E.
- Security review and dependency scan.
- Load tests at 2× expected concurrency.
- Ledger reconciliation across ≥ 1,000 simulated sessions.
- Restore drill.
- Closed-beta stability metrics.

## 8. Risks

| Risk | P/I | Warning signs | Mitigation | Fallback | Gate |
|------|-----|---------------|-----------|----------|------|
| Late settlement/persistence bugs | L/Critical | Beta reconciliation errors | Tested since P5 | Delay G2 | [#126](https://github.com/TronkIshere/Luna-Dust/issues/126) `P7-GATE-G2` |
| Storefront rejection | M/H | Policy conflicts | Decide OQ-05 early | Alternative channel | [#122](https://github.com/TronkIshere/Luna-Dust/issues/122) `P7-DEC-05` |
| Ops immaturity | M/H | Restore drill fails | OPS-01 early | Delay launch | [#121](https://github.com/TronkIshere/Luna-Dust/issues/121) `P7-OPS-01` |

## 9. Deliverables

Release pipeline · security, load, ledger, beta reports · runbook · channel-ready builds · RC evidence · G2 record · release notes.

## 10. Phase closure

[#126](https://github.com/TronkIshere/Luna-Dust/issues/126) `P7-GATE-G2` accepted: every G2 criterion has evidence and the owner records the launch decision.
