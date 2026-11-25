# P5 — Online Backend Foundation (Detailed Phase Plan)

> Source: [PHASE_BREAKDOWN.md](../PHASE_BREAKDOWN.md) §4 P5 · Decisions: ADR-06/07/08/11/04 part 2 · Issues: [PHASE_ISSUE_INDEX.md](../execution/PHASE_ISSUE_INDEX.md#p5--online-backend-foundation) · Estimate 8–12 weeks spread across P2–P6 (provisional)
> Two tracks: a **platform track** (generic, may start once P1 is closed) and an **authority track** (game-specific, **only after G1**). Effectively-once outcomes. No assumption of exactly-once execution.

## 1. Overview

| Item | Content |
|------|---------|
| Purpose | A Java backend (C-13) that is the final authority for persistent and economic outcomes, connected to the real Godot client |
| Objectives | Platform decisions and generic mechanisms. Expedition authority and settlement after G1. Client online integration. Pack conventions + migration (E-16) before P6. |
| Why it exists | C-6, C-13. Canto I planned online (OQ-40, provisional until [#89](https://github.com/TronkIshere/Luna-Dust/issues/89) `P5-DEC-40`). |
| Expected outcomes | The online loop (IP-3) and validated pack conventions (IP-4a) |
| Entry criteria | Platform: [#39](https://github.com/TronkIshere/Luna-Dust/issues/39) `P1-GATE-01` + ADR-06/08/11 decided at platform-track start. Authority: [#78](https://github.com/TronkIshere/Luna-Dust/issues/78) `P4-GATE-01` (G1) + [#72](https://github.com/TronkIshere/Luna-Dust/issues/72) `P3-GATE-01` + [#89](https://github.com/TronkIshere/Luna-Dust/issues/89) `P5-DEC-40`. |
| Exit criteria | Online loop E2E with the real client. No duplicate effects under duplicates/replays/concurrency/crashes. Disconnect resume. Ledger reconciles. No hidden-info leakage. E-16 passes. |
| Phase-level acceptance | [#94](https://github.com/TronkIshere/Luna-Dust/issues/94) `P5-QA-01`, [#97](https://github.com/TronkIshere/Luna-Dust/issues/97) `P5-INT-03`, then [#98](https://github.com/TronkIshere/Luna-Dust/issues/98) `P5-GATE-01` |
| Definition of Done | IP-3 and IP-4a accepted. Guarantee boundaries documented. |

## 2. Scope

- **Platform track (in scope):** framework, persistence, identity, command log/idempotency/deduplication, generic ledger, audit, CI/CD and environments.
- **Authority track (in scope, after G1):** expedition lifecycle per ADR-01, settlement and ownership, client online integration.
- **Out of scope:** game-specific settlement or economy before G1. Marketplace, wallets, chain (P9). Bound Dust and emission controls. World Director activation (P6).
- **Assumptions:** PostgreSQL as the source of truth (ADR-06 to confirm). Online-only Canto I (PA-1, to confirm).
- **Constraints:** effectively-once outcomes via transactions + idempotency + deduplication + recovery.
- **Open:** ADR-06/08/11 (at platform start), OQ-40, OQ-38 (one world-state variable suffices here).
- **Replanning triggers:** OQ-40 = offline mode allowed → re-scope BE-07/08 and P6. Java capacity contention with P2/P3 rules work → pause the platform track (owner).

**Conditional branches by ADR-01**

| Area | A / C | B |
|------|-------|---|
| [#90](https://github.com/TronkIshere/Luna-Dust/issues/90) `P5-BE-07` | Host the authoritative rules module in the backend | Java validation of client-run results + a conformance gate in CI. A tampered-result rejection test. |
| Effort | As estimated | Approx. +6–10 weeks plus an ongoing conformance cost |

## 3. Workstreams

| Workstream | Issues | Contracts | Integration |
|-----------|--------|-----------|-------------|
| Platform decisions | [#79](https://github.com/TronkIshere/Luna-Dust/issues/79) `P5-ADR-08`, [#80](https://github.com/TronkIshere/Luna-Dust/issues/80) `P5-ADR-06`, [#81](https://github.com/TronkIshere/Luna-Dust/issues/81) `P5-ADR-11` | — | Gate platform work |
| Platform implementation | [#82](https://github.com/TronkIshere/Luna-Dust/issues/82) `P5-BE-01`, [#83](https://github.com/TronkIshere/Luna-Dust/issues/83) `P5-BE-02`, [#84](https://github.com/TronkIshere/Luna-Dust/issues/84) `P5-BE-03`, [#85](https://github.com/TronkIshere/Luna-Dust/issues/85) `P5-BE-04`, [#86](https://github.com/TronkIshere/Luna-Dust/issues/86) `P5-BE-05`, [#87](https://github.com/TronkIshere/Luna-Dust/issues/87) `P5-BE-06` | Error model, auth tokens | [#88](https://github.com/TronkIshere/Luna-Dust/issues/88) `P5-INT-01` |
| Authority | [#89](https://github.com/TronkIshere/Luna-Dust/issues/89) `P5-DEC-40`, [#90](https://github.com/TronkIshere/Luna-Dust/issues/90) `P5-BE-07`, [#91](https://github.com/TronkIshere/Luna-Dust/issues/91) `P5-BE-08` | Contract v1+ online fields | [#93](https://github.com/TronkIshere/Luna-Dust/issues/93) `P5-INT-02` |
| Godot client | [#92](https://github.com/TronkIshere/Luna-Dust/issues/92) `P5-GD-01` | Session interface | [#93](https://github.com/TronkIshere/Luna-Dust/issues/93) `P5-INT-02` |
| Content packs | [#95](https://github.com/TronkIshere/Luna-Dust/issues/95) `P5-DATA-01`, [#96](https://github.com/TronkIshere/Luna-Dust/issues/96) `P5-ADR-04B` | Pack manifest | [#97](https://github.com/TronkIshere/Luna-Dust/issues/97) `P5-INT-03` |
| QA | [#94](https://github.com/TronkIshere/Luna-Dust/issues/94) `P5-QA-01` | — | [#98](https://github.com/TronkIshere/Luna-Dust/issues/98) `P5-GATE-01` |

## 4. Task dependencies

| Task | Hard | Decision | Feeds |
|------|------|----------|-------|
| [#82](https://github.com/TronkIshere/Luna-Dust/issues/82) `P5-BE-01` | — | [#79](https://github.com/TronkIshere/Luna-Dust/issues/79) `P5-ADR-08` | BE-02 |
| [#83](https://github.com/TronkIshere/Luna-Dust/issues/83) `P5-BE-02` | BE-01 | [#80](https://github.com/TronkIshere/Luna-Dust/issues/80) `P5-ADR-06` | BE-03/04/05/06, DATA-01 |
| [#84](https://github.com/TronkIshere/Luna-Dust/issues/84) `P5-BE-03` | BE-02 | [#81](https://github.com/TronkIshere/Luna-Dust/issues/81) `P5-ADR-11` | BE-06, GD-01, INT-01 |
| [#85](https://github.com/TronkIshere/Luna-Dust/issues/85) `P5-BE-04` → [#86](https://github.com/TronkIshere/Luna-Dust/issues/86) `P5-BE-05` | BE-02 | — | INT-01 |
| [#88](https://github.com/TronkIshere/Luna-Dust/issues/88) `P5-INT-01` | BE-03, BE-04, BE-05, BE-06 | — | BE-07 |
| [#90](https://github.com/TronkIshere/Luna-Dust/issues/90) `P5-BE-07` | INT-01, [#72](https://github.com/TronkIshere/Luna-Dust/issues/72) `P3-GATE-01` | [#78](https://github.com/TronkIshere/Luna-Dust/issues/78) `P4-GATE-01` (G1), [#89](https://github.com/TronkIshere/Luna-Dust/issues/89) `P5-DEC-40` | BE-08, INT-02 |
| [#91](https://github.com/TronkIshere/Luna-Dust/issues/91) `P5-BE-08` | BE-07, BE-05 | — | INT-02 |
| [#92](https://github.com/TronkIshere/Luna-Dust/issues/92) `P5-GD-01` | BE-03, [#54](https://github.com/TronkIshere/Luna-Dust/issues/54) `P2-GATE-01` | — | INT-02 |
| [#95](https://github.com/TronkIshere/Luna-Dust/issues/95) `P5-DATA-01` | BE-02, [#72](https://github.com/TronkIshere/Luna-Dust/issues/72) `P3-GATE-01` | — | ADR-04B |
| [#97](https://github.com/TronkIshere/Luna-Dust/issues/97) `P5-INT-03` | ADR-04B, INT-02 | — | GATE, P6 |

## 5. Parallel development

| Group | Tasks | Shared | Coordinate |
|-------|-------|--------|-----------|
| Platform G1 | ADR-08, ADR-06, ADR-11 (decisions in parallel), then BE-01 | — | — |
| Platform G2 | BE-03, BE-04, BE-06 (after BE-02). BE-05 after BE-04. | Migrations | One migration owner. Migrations are numbered sequentially, so coordinate before merging. |
| Authority G3 (after G1) | BE-07 ∥ GD-01. Then BE-08. GD-01 may start earlier, after BE-03 + P2 gate (generic login/token/retry client work), and completes after BE-07 (soft). | API contract | API changes need a change note and client + backend owner approval |
| Content G4 | DATA-01 → ADR-04B (in parallel with G3) | Pack manifest | Content schema owner |

## 6. Integration checkpoints

| Checkpoint | Upstream | Result | Tests | Failure/recovery |
|-----------|----------|--------|-------|------------------|
| [#88](https://github.com/TronkIshere/Luna-Dust/issues/88) `P5-INT-01` Platform | BE-03/04/05/06 | Login → idempotent command → ledger → audit | E2E with failure injection | Fix before the authority track |
| [#93](https://github.com/TronkIshere/Luna-Dust/issues/93) `P5-INT-02` IP-3 Online loop | BE-07, BE-08, GD-01 | Real client plays online. State persists. | 3 expeditions + DB check. E2E in CI. | An API passing in isolation is not acceptance |
| [#97](https://github.com/TronkIshere/Luna-Dust/issues/97) `P5-INT-03` IP-4a Packs | ADR-04B, INT-02 | Server activation + save migration in staging | Activation/version tests, migration evidence | Must pass before P6 entry |

## 7. Testing strategy

- Integration tests on real PostgreSQL (Testcontainers).
- Failure injection: duplicates, concurrency, crashes at each settlement step.
- Contract tests, plus conformance under option B.
- Security tests: token reuse, authorization, hidden-field scan.
- Migration tests.
- E2E with the real client.

## 8. Risks

| Risk | P/I | Warning signs | Mitigation | Fallback | Gate |
|------|-----|---------------|-----------|----------|------|
| Settlement duplicates or partial state | M/Critical | Flaky failure tests | E-10 patterns, failure injection per step | Block P6 until fixed | [#94](https://github.com/TronkIshere/Luna-Dust/issues/94) `P5-QA-01` |
| Building game-specific logic before G1 | M/H | Settlement PRs before G1 | Hard dependency on [#78](https://github.com/TronkIshere/Luna-Dust/issues/78) `P4-GATE-01` | Revert to generic | [#90](https://github.com/TronkIshere/Luna-Dust/issues/90) `P5-BE-07` |
| Java capacity contention | M/H | P3 rules or P5 slipping | Owner sequencing | Pause the platform track | owner |
| Late client integration | M/H | API "done", client not connected | IP-3 is required for exit | — | [#93](https://github.com/TronkIshere/Luna-Dust/issues/93) `P5-INT-02` |

## 9. Deliverables

- Backend service, migrations, identity, idempotency infrastructure, ledger, audit.
- Expedition and settlement modules.
- Remote client session.
- E-16 report and ADR-04 part 2.
- P5 failure-test report.

## 10. Phase closure

[#98](https://github.com/TronkIshere/Luna-Dust/issues/98) `P5-GATE-01` accepted with IP-3 and IP-4a evidence, 0 reconciliation discrepancies, and documented guarantee boundaries.

### 10.1 Closure record — 2026-11-25

**P5 = DONE.** The Project Owner accepted the gate on 2026-11-25 ([decision](https://github.com/TronkIshere/Luna-Dust/issues/98#issuecomment-7165360043)).

| Exit criterion | Evidence | Disposition |
|---|---|---|
| Online loop E2E with the real client | [#93](https://github.com/TronkIshere/Luna-Dust/issues/93): the exported Godot client plays three expeditions through staging; endings, deaths, burns and Luna Dust in PostgreSQL match the client, 0 reconciliation discrepancies. It runs in every local validation | Accepted |
| No duplicate effects under duplicates, replays, concurrency and crashes | [#85](https://github.com/TronkIshere/Luna-Dust/issues/85) (1,000 injected runs each for keys and seq), [#91](https://github.com/TronkIshere/Luna-Dust/issues/91) (crash after every settlement step), [#94](https://github.com/TronkIshere/Luna-Dust/issues/94) ([QA results](evidence/P5_ONLINE_QA.md)) | Accepted |
| Disconnect resume | [#92](https://github.com/TronkIshere/Luna-Dust/issues/92) (client resume; 1-hour session with 3 transparent refreshes, 0 errors), [#94](https://github.com/TronkIshere/Luna-Dust/issues/94) (every lifecycle state, authority rebuilt from the log) | Accepted |
| Ledger reconciles | 0 discrepancies after the #94 suite and in the online loop | Accepted |
| No hidden-information leakage | [#94](https://github.com/TronkIshere/Luna-Dust/issues/94): every GET endpoint and every suite response scanned; v2 replies validated against the contract | Accepted |
| E-16 passes | [E-16](../../research/experiments/E-16.md) ([#95](https://github.com/TronkIshere/Luna-Dust/issues/95)); decision [ADR-04 part 2](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md#adr-04-part-2-decision-and-evidence) ([#96](https://github.com/TronkIshere/Luna-Dust/issues/96)) | Accepted |
| IP-3 and IP-4a accepted | [#93](https://github.com/TronkIshere/Luna-Dust/issues/93), [#97](https://github.com/TronkIshere/Luna-Dust/issues/97) (pack activation, update-required gating, pinned runs, version-aware replay) | Accepted |
| Guarantee boundaries documented | [ADR-07 part 2](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md#adr-07-part-2-decision-and-evidence); Javadoc of `Idempotency` and `SequencedCommands`; [TECHNICAL_ARCHITECTURE §6](../../TECHNICAL_ARCHITECTURE.md#6-api-and-communication-a) | Accepted |

**Accepted limitations.**
- Staging is local Docker Compose; hosted staging, TLS and availability targets belong to P7 (OQ-40 consequences).
- One service node; the per-node authority cache relies on the seq check (shortcut noted in `Expeditions`).
- #97 AC 2 is evidenced by the integrated service on PostgreSQL; a staging migration runs with the first released Canto pack (P6).
- The P4 change list asked P5 to re-verify `approach.initiative` on the server: the server hosts the same authority that validates it, but no online-specific test exercises it yet.
- Human G1 metrics stay owed before G2 ([#265](https://github.com/TronkIshere/Luna-Dust/issues/265)).

**Milestone issues.** #79–#98 are closed. No P5 issue is deferred.
