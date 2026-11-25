# P5 — Online Backend Foundation (Detailed Phase Plan)

> Source: [PHASE_BREAKDOWN.md](../PHASE_BREAKDOWN.md) §4 P5 · Decisions: ADR-06/07/08/11/04 part 2 · Issues: [PHASE_ISSUE_INDEX.md](../execution/PHASE_ISSUE_INDEX.md#p5--online-backend-foundation) · Estimate 8–12 weeks spread across P2–P6 (provisional)
> Two tracks: a **platform track** (generic, may start once P1 is closed) and an **authority track** (game-specific, **only after G1**). Effectively-once outcomes. No assumption of exactly-once execution.

## 1. Overview

| Item | Content |
|------|---------|
| Purpose | A Java backend (C-13) that is the final authority for persistent and economic outcomes, connected to the real Godot client |
| Objectives | Platform decisions and generic mechanisms. Expedition authority and settlement after G1. Client online integration. Pack conventions + migration (E-16) before P6. |
| Why it exists | C-6, C-13. Canto I planned online (OQ-40, provisional until [#89](https://github.com/TronkIshere/Luna-Dust/issues/89) `P5-DEC-40`). |
| Expected outcomes | The online loop (IP-3), a playable two-client Sanctuary, trade and co-op flow (§6.1), and validated pack conventions (IP-4a) |
| Entry criteria | Platform: [#39](https://github.com/TronkIshere/Luna-Dust/issues/39) `P1-GATE-01` + ADR-06/08/11 decided at platform-track start. Authority: [#78](https://github.com/TronkIshere/Luna-Dust/issues/78) `P4-GATE-01` (G1) + [#72](https://github.com/TronkIshere/Luna-Dust/issues/72) `P3-GATE-01` + [#89](https://github.com/TronkIshere/Luna-Dust/issues/89) `P5-DEC-40`. |
| Exit criteria | Online loop E2E with the real client. No duplicate effects under duplicates/replays/concurrency/crashes. Disconnect resume. Ledger reconciles. No hidden-info leakage. E-16 passes. |
| Phase-level acceptance | [#94](https://github.com/TronkIshere/Luna-Dust/issues/94) `P5-QA-01`, [#97](https://github.com/TronkIshere/Luna-Dust/issues/97) `P5-INT-03`, then [#98](https://github.com/TronkIshere/Luna-Dust/issues/98) `P5-GATE-01` |
| Definition of Done | IP-3, the two-client online play and bounty checkpoints in §§6.1–6.2, and IP-4a accepted. Guarantee boundaries documented. |

## 2. Scope

- **Platform track (in scope):** framework, persistence, identity, command log/idempotency/deduplication, generic ledger, audit, CI/CD and environments.
- **Authority track (in scope, after G1):** expedition lifecycle per ADR-01, settlement and ownership, client online integration.
- **After G1:** add the Sanctuary hub, direct player trade, two-player expeditions and bounty hunts described in §§6.1–6.2.
- **Out of scope:** game-specific settlement or economy before G1. Public listings, auction houses, wallets, chain (P9), withdrawals, Bound Dust and World Director activation (P6).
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

### 6.1 Two-client online play

Plan the work as three slices after G1. Sanctuary can start once authenticated online sessions are available. Trade needs inventory ownership and the ledger. Co-op needs expedition authority and the remote Godot session. [#90](https://github.com/TronkIshere/Luna-Dust/issues/90) owns server lifecycle, [#91](https://github.com/TronkIshere/Luna-Dust/issues/91) owns trade and settlement, and [#92](https://github.com/TronkIshere/Luna-Dust/issues/92) owns client integration. [#93](https://github.com/TronkIshere/Luna-Dust/issues/93) and [#94](https://github.com/TronkIshere/Luna-Dust/issues/94) supply integration and QA evidence for [#98](https://github.com/TronkIshere/Luna-Dust/issues/98). Re-estimate at P5 entry and use prototype content for the checkpoint.

1. **Shared Sanctuary.** Two accounts enter a walkable shared town, see each other's avatars, invite each other and start a campaign expedition together. Co-op is optional. One player can complete the campaign, including embark and settlement, without a partner, player trade or bounty hunts. Verify the solo path with one Godot client against the Java backend.
2. **Direct trade in Sanctuary.** Two present players may barter or sell eligible carried gear for in-game Luna Dust (LD). Eligible equipped gear may be offered and unequipped as part of a valid transfer. Show both sides the exact offer. Changes invalidate both confirmations. Commit inventory and LD transfers together through the server, with capacity, ownership, balance and item-lock checks. Active expedition gear and bound items are ineligible. Cancelling, disconnecting before commit or retrying a committed request must leave a consistent result. See [economy rules](../../ECONOMY_AND_ITEMS.md#21-direct-player-trade-a).
3. **Two-player expedition.** Each player moves one map avatar representing two characters. The server checks the support range when a fight starts. Nearby partners enter one turn-based encounter with four characters, two controlled by each player. A separated player fights with their own two while their partner may keep exploring or fight a separate encounter. The shared roster must fit the existing four allied slots, counting multi-slot units. Validate this at embark. Freeze the participants and character ownership when combat begins. A partner arriving later can meet the team after the encounter or after a valid retreat. They can join a later encounter.

**Co-op turn deadline.** Each decision has 30 seconds on the server clock. On expiry, the server applies one deterministic legal fallback for the active character, preferring defence where legal and preserving consumables. The next decision receives a fresh 30 seconds. Reconnecting neither pauses nor restarts the deadline. Resolve a race between a manual command and timeout once, and include the accepted action in the replay log. A player may command only their own characters.

**Acceptance with two Godot clients.** Walk in the same Sanctuary, complete a barter and an LD sale, and check both inventories and the ledger. Cover edited offers, cancellation, stale ownership, insufficient balance or capacity, and duplicate confirmation. Embark together, trigger a four-character encounter, split into independent two-character encounters, attempt late reinforcement, let the timer expire on successive turns, reconnect during a turn, regroup and enter a later joint encounter. Verify command ownership, four-slot capacity, visibility, reconnect state and that loot, losses and settlement apply once to the correct account. Define the support range, fallbacks and loot allocation before implementation.

### 6.2 Abandonment bounties

Use the Sanctuary bounty board to let a player take a contract and fight a wanted player in a designated turn-based hunt. The server opens the contract from a verified expedition event. The first supported reason is confirming early extraction while the partner remains in a qualifying danger state after requesting assistance. Show the consequence before that extraction is confirmed. Ordinary split exploration, agreed extraction and interrupted connections during the reconnect window do not qualify. Freeze the exact danger, assistance and reconnect rules before implementation.

For the initial scope, make hunt eligibility visible before entering a designated hunt area. Keep Sanctuary safe. A valid defeat in a hunt can pay a capped in-game LD reward once per contract from a bounded bounty budget, with ledger entries and a link to the qualifying event and encounter. Hunts carry no permanent character death or PvP item transfer. Limit repeat rewards for the same hunter and target pair.

Before [#98](https://github.com/TronkIshere/Luna-Dust/issues/98) closes, show two real Godot clients reaching the board and resolving a valid hunt, and test a legitimate split, agreed extraction, reconnect, ineligible attack, duplicate claim and repeat-pair abuse. A valid hunt must pay once and the ledger must reconcile. Implement after the relevant §6.1 foundations using the same lifecycle, settlement, client and verification issue owners.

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

**Scope added after closure.** The two-client play (§6.1) and abandonment bounty (§6.2) checkpoints were written into this plan after the gate closed and were **not built in P5**. By owner ruling on 2026-11-26 they are built in P6: `P6-BE-01` (shared Sanctuary, direct trade, paired expeditions, co-op turns) and `P6-BE-02` (abandonment bounties and designated hunts). See [the P6 plan](P6_CANTO_I_PRODUCTION.md).
