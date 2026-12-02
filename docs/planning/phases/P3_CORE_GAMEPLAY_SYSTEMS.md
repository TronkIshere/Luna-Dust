# P3 — Core Gameplay Systems (Detailed Phase Plan)

> Source: [PHASE_BREAKDOWN.md](../PHASE_BREAKDOWN.md) §4 P3 · Design: [GAME_DESIGN_DOCUMENT.md](../../GAME_DESIGN_DOCUMENT.md) §1–§9 · Issues: [PHASE_ISSUE_INDEX.md](../execution/PHASE_ISSUE_INDEX.md#p3--core-gameplay-systems) · Estimate 10–14 weeks (provisional)
> Architecture-neutral. Rules issues are implemented in the authoritative rules layer per ADR-01. Under option B every new rule also adds conformance vectors.

## 1. Overview

| Item | Content |
|------|---------|
| Purpose | Implement the core-loop systems the prototype must prove fun |
| Objectives | Combat, AI, characters/classes/equipment, exploration, generation, stress and mind, consequences, hub, play logs, simulator. IP-2. |
| Why it exists | These systems are what G1 tests |
| Expected outcomes | A loop playable for 30+ minutes with all systems integrated |
| Entry criteria | [#54](https://github.com/TronkIshere/Luna-Dust/issues/54) `P2-GATE-01` accepted (contract v1 frozen, change-note process active) |
| Exit criteria | Full loop 30+ min without blockers. Every system end-to-end. Simulator bands within tolerance. Determinism/conformance suites pass. |
| Phase-level acceptance | [#71](https://github.com/TronkIshere/Luna-Dust/issues/71) `P3-QA-03` then [#72](https://github.com/TronkIshere/Luna-Dust/issues/72) `P3-GATE-01` |
| Definition of Done | IP-2 ([#70](https://github.com/TronkIshere/Luna-Dust/issues/70) `P3-INT-03`) accepted. D-03…D-08 observations recorded for G1. |

## 2. Scope

- **In scope:** GDD §1–§9 at prototype quality with placeholder content.
- **Out of scope:** Canto I story and content. Moonmark, Bonds, factions, crafting. Online persistence. World Director activation. Any chain work.
- **Deferred:** online settlement and the ledger (P5). Content (P6).
- **Assumptions:** the provisional numbers in the GDD are starting values.
- **Constraints:** systems are done only inside the integrated loop. Enemy AI is part of the authoritative rules.
- **Open (validated here, decided at G1):** D-03…D-08, OQ-01, OQ-37.
- **Replanning triggers:** simulator shows bands unreachable without new systems → owner review before adding scope.

## 3. Workstreams

| Workstream | Objective | Issues | Integration |
|-----------|-----------|--------|-------------|
| Combat and RPG systems | Combat rules, AI, characters/classes/equipment | [#55](https://github.com/TronkIshere/Luna-Dust/issues/55) `P3-RL-01`, [#56](https://github.com/TronkIshere/Luna-Dust/issues/56) `P3-RL-02`, [#57](https://github.com/TronkIshere/Luna-Dust/issues/57) `P3-RL-03` | [#59](https://github.com/TronkIshere/Luna-Dust/issues/59) `P3-INT-01` |
| Godot combat presentation | Presenters, UI, accessibility | [#58](https://github.com/TronkIshere/Luna-Dust/issues/58) `P3-GD-01` | [#59](https://github.com/TronkIshere/Luna-Dust/issues/59) `P3-INT-01` |
| Exploration | Rules, generation, presentation | [#60](https://github.com/TronkIshere/Luna-Dust/issues/60) `P3-RL-04`, [#61](https://github.com/TronkIshere/Luna-Dust/issues/61) `P3-RL-05`, [#62](https://github.com/TronkIshere/Luna-Dust/issues/62) `P3-GD-02` | [#63](https://github.com/TronkIshere/Luna-Dust/issues/63) `P3-INT-02` |
| Stress and mind | Rules + presentation | [#64](https://github.com/TronkIshere/Luna-Dust/issues/64) `P3-RL-06`, [#65](https://github.com/TronkIshere/Luna-Dust/issues/65) `P3-GD-03` | [#70](https://github.com/TronkIshere/Luna-Dust/issues/70) `P3-INT-03` |
| Consequences and hub | Death/items/settlement, hub UI | [#66](https://github.com/TronkIshere/Luna-Dust/issues/66) `P3-RL-07`, [#67](https://github.com/TronkIshere/Luna-Dust/issues/67) `P3-GD-04` | [#70](https://github.com/TronkIshere/Luna-Dust/issues/70) `P3-INT-03` |
| QA | Logs, simulator, loop validation | [#68](https://github.com/TronkIshere/Luna-Dust/issues/68) `P3-QA-01`, [#69](https://github.com/TronkIshere/Luna-Dust/issues/69) `P3-QA-02`, [#71](https://github.com/TronkIshere/Luna-Dust/issues/71) `P3-QA-03` | [#72](https://github.com/TronkIshere/Luna-Dust/issues/72) `P3-GATE-01` |

## 4. Task dependencies

| Task | Hard | Soft | Feeds |
|------|------|------|-------|
| [#55](https://github.com/TronkIshere/Luna-Dust/issues/55) `P3-RL-01`, [#57](https://github.com/TronkIshere/Luna-Dust/issues/57) `P3-RL-03`, [#60](https://github.com/TronkIshere/Luna-Dust/issues/60) `P3-RL-04`, [#61](https://github.com/TronkIshere/Luna-Dust/issues/61) `P3-RL-05`, [#58](https://github.com/TronkIshere/Luna-Dust/issues/58) `P3-GD-01`, [#62](https://github.com/TronkIshere/Luna-Dust/issues/62) `P3-GD-02`, [#67](https://github.com/TronkIshere/Luna-Dust/issues/67) `P3-GD-04`, [#68](https://github.com/TronkIshere/Luna-Dust/issues/68) `P3-QA-01` | [#54](https://github.com/TronkIshere/Luna-Dust/issues/54) `P2-GATE-01` | RL-03→RL-01 | integrations |
| [#56](https://github.com/TronkIshere/Luna-Dust/issues/56) `P3-RL-02` | RL-01 | — | INT-01 |
| [#64](https://github.com/TronkIshere/Luna-Dust/issues/64) `P3-RL-06`, [#66](https://github.com/TronkIshere/Luna-Dust/issues/66) `P3-RL-07` | [#54](https://github.com/TronkIshere/Luna-Dust/issues/54) `P2-GATE-01` | RL-01, RL-04 (event sources) | INT-03 |
| [#59](https://github.com/TronkIshere/Luna-Dust/issues/59) `P3-INT-01` | RL-01, RL-02, RL-03, GD-01 | — | INT-02, INT-03 |
| [#63](https://github.com/TronkIshere/Luna-Dust/issues/63) `P3-INT-02` | RL-04, RL-05, GD-02, INT-01 | — | INT-03 |
| [#69](https://github.com/TronkIshere/Luna-Dust/issues/69) `P3-QA-02` | RL-01, RL-04, RL-05 | RL-02/03/06/07 | QA-03 |
| [#70](https://github.com/TronkIshere/Luna-Dust/issues/70) `P3-INT-03` | INT-01, INT-02, RL-06, GD-03, RL-07, GD-04, QA-01 | — | QA-03 |

## 5. Parallel development

| Group | Tasks | Shared contract | Coordinate |
|-------|-------|-----------------|-----------|
| G1 (start together after P2) | RL-01, RL-03, RL-04, RL-05, RL-06, RL-07, GD-01, GD-02, GD-03, GD-04, QA-01 | frozen v1, [Phase 3 v2](../../../contracts/wire/README.md), content schemas | New events and commands are added to v2 via change notes. Rules owners own `contracts/`. Content schema owner reviews schema PRs. |
| Integration 1 | INT-01 (combat) | combat events | — |
| Integration 2 | INT-02 (exploration + combat transitions) | exploration events | — |
| Final | INT-03 (loop) → QA-03 → GATE | all | — |

Rule: system work merges **at least weekly** into the integrated slice so integration debt stays small. Two issues touching the same contract area must coordinate the change note before either merges.

## 6. Integration checkpoints

| Checkpoint | Upstream | Result | Tests | Failure/recovery |
|-----------|----------|--------|-------|------------------|
| [#59](https://github.com/TronkIshere/Luna-Dust/issues/59) `P3-INT-01` Combat | RL-01, RL-02, RL-03, GD-01 | Any class party fights AI enemies in the client | 10 scripted compositions, replays, contract/conformance | Fix in owning areas via small PRs |
| [#63](https://github.com/TronkIshere/Luna-Dust/issues/63) `P3-INT-02` Exploration | RL-04, RL-05, GD-02, INT-01 | Generated dungeons with encounters | 5 dungeons start to extraction. Desperate Retreat. | Same |
| [#70](https://github.com/TronkIshere/Luna-Dust/issues/70) `P3-INT-03` Loop (IP-2) | INT-01, INT-02, RL-06, GD-03, RL-07, GD-04, QA-01 | Full loop with consequences in the hub | 3 consecutive expeditions, logs, suites | Same. Blocked gate until fixed. |

## 7. Testing strategy

- Unit tests per rule.
- Generator invariants over 10,000 seeds.
- Golden replays. Contract and conformance suites.
- Accessibility-toggle invariance.
- Simulator band report.
- Internal manual sessions of 30+ minutes.

## 8. Risks

| Risk | P/I | Warning signs | Mitigation | Fallback | Gate |
|------|-----|---------------|-----------|----------|------|
| Systems done in isolation | H/H | Integrations slip | Weekly merges, integration issues | Freeze features until integrated | [#70](https://github.com/TronkIshere/Luna-Dust/issues/70) `P3-INT-03` |
| Weak combat feel | M/H | Testers bored | Apply the E-04 toolkit early | Feel pass in P4 | [#78](https://github.com/TronkIshere/Luna-Dust/issues/78) `P4-GATE-01` |
| Balance far off bands | M/M | Simulator outliers | Data-driven tuning | Record deviations for P4 | [#71](https://github.com/TronkIshere/Luna-Dust/issues/71) `P3-QA-03` |
| Java capacity (A/C) | M/H | Rules backlog grows while P5 platform runs | Prioritise P3 over P5 platform | Pause the P5 platform track | owner |

## 9. Deliverables

- Complete prototype systems.
- Integrated prototype build.
- Simulator v1 + report.
- Play-log format.
- Loop validation report.

## 10. Phase closure

[#72](https://github.com/TronkIshere/Luna-Dust/issues/72) `P3-GATE-01` accepted with [#71](https://github.com/TronkIshere/Luna-Dust/issues/71) `P3-QA-03` evidence and the D-03…D-08 observations. Component issues closing do not close P3 unless the three integrations pass.

### 10.1 Closure record — 2026-11-25

| Exit criterion | Evidence | Disposition |
|---|---|---|
| Full loop 30+ min without blockers | [P3 loop validation](evidence/P3_LOOP_VALIDATION.md) §2: three paced machine sessions of 31.25, 31.13 and 32.58 min (115 consecutive expeditions), with no blocking defect | Accepted on machine-run evidence under the [owner direction](https://github.com/TronkIshere/Luna-Dust/issues/71#issuecomment-7140290517) of 2026-11-24. No person played these sessions, and human sessions remain with P4 [#74](https://github.com/TronkIshere/Luna-Dust/issues/74). |
| Every system end-to-end | [IP-2 evidence](evidence/P3_70_CORE_LOOP.md): Sanctuary, prep, Embark, exploration, combat with AI, stress and breaks, deaths, consequences, settlement, memorial and log in one packaged loop. IP-1 combat [#59](https://github.com/TronkIshere/Luna-Dust/issues/59) and exploration [#63](https://github.com/TronkIshere/Luna-Dust/issues/63) feed it. | Accepted |
| Simulator bands within tolerance | [Loop validation §3](evidence/P3_LOOP_VALIDATION.md#3-simulator-bands-gdd-11): extraction and wipe within tolerance. Deaths 0 %, one-round fights and no first death within 10 expeditions deviate. | Accepted with recorded deviations, per the §8 fallback ("Record deviations for P4") and #71 AC 2. Content-pressure tuning is planned in [#74](https://github.com/TronkIshere/Luna-Dust/issues/74). No new system is required, so the §2 replanning trigger does not apply. |
| Determinism and conformance suites pass | `validate_local.py` 5/5 on master (golden replays, shared Java/Godot contract fixtures under ADR-01 A), 115/115 session replays and 3/3 IP-2 replays, simulator digests equal to #69 | Accepted |
| IP-2 accepted | [#70](https://github.com/TronkIshere/Luna-Dust/issues/70), PR [#230](https://github.com/TronkIshere/Luna-Dust/pull/230) | Accepted |

**Provisional decisions D-03…D-08: prototype observations for G1.** These are inputs only. The decisions stay open for G1 ([#77](https://github.com/TronkIshere/Luna-Dust/issues/77)).

| Decision | Implemented in | Prototype observation |
|---|---|---|
| D-03 Fraying at stress 75–99 | [#64](https://github.com/TronkIshere/Luna-Dust/issues/64), [#65](https://github.com/TronkIshere/Luna-Dust/issues/65) | Fraying fractures the combat frame and hides intents, with a plain-text accessible warning. In the sessions, survivors often returned to the Sanctuary at 86–97 stress. Rest at 10 Dust was the only way down. Whether the distortion reads as fair is unmeasured with people. |
| D-04 Temperament-based breaks | #64, #65 | 66 breaks across the three sessions and 350 across the 5,000 novice campaign expeditions, against 0 for the competent agent. Afflicted survivors (Wrathful, Haunted) carry their break back to the hub until treated. |
| D-05 Collapse (second 100 → Last Breath) | #64 | Collapse leads to Last Breath rather than instant death (`ExpeditionSessionsTest`). 21 session deaths happened outside combat (20 on the lingering policy, 1 in an ordinary expedition), consistent with this path. Their log cause is unreported ([#231](https://github.com/TronkIshere/Luna-Dust/issues/231)). |
| D-06 "Fall and Recover" item loss | [#66](https://github.com/TronkIshere/Luna-Dust/issues/66) | Recovery after a won fight costs one pack slot and 5 stress. Unrecovered gear burns into Chronicle tombstones (6 records for one lone wipe in IP-2). The machine policies never chose recovery, so its appeal is untested. |
| D-07 Loadouts fixed at Embark | #66, [#70](https://github.com/TronkIshere/Luna-Dust/issues/70) | Enforced by the authority. With a fixed supply loadout and no shop yet, the preparation tension it protects cannot be observed. |
| D-08 Unsecured loot forfeited, not burned | #66 | 23 Desperate Retreats in the sessions settled with 0 Dust, and found loot was forfeited by the receipt rule (`ExpeditionConsequencesTest` matrix). Hesitation at extraction is logged (`extraction_decided.elapsed_ms`) but was not measured with people. |

All P3 component, integration and QA issues (#55–#71) are closed, and their context §M records the merged state. The only open finding is minor P4 follow-up [#231](https://github.com/TronkIshere/Luna-Dust/issues/231). The gate closes with this record.
