# P2 — Core Foundations and First Vertical Slice (Detailed Phase Plan)

> Source: [PHASE_BREAKDOWN.md](../PHASE_BREAKDOWN.md) §4 P2 · Issues: [PHASE_ISSUE_INDEX.md](../execution/PHASE_ISSUE_INDEX.md#p2--core-foundations-and-first-vertical-slice) · Estimate 6–9 weeks (provisional)
> **Architecture baseline:** ADR-01 A applies. Java resolves outcomes and Godot presents them. [P1 architecture baseline](../ARCHITECTURE_BASELINE.md)

## 1. Overview

| Item | Content |
|------|---------|
| Purpose | Build reusable client and rules foundations on contract v0 and prove them together in vertical slice 1 |
| Objectives | Godot project and presentation foundations. Rules-layer foundation per ADR-01. Content pipeline v1. Contract v1. Runtime packaging per ADR-05. First modifier hooks (ADR-12). IP-1. |
| Why it exists | A thin end-to-end slice validates the chosen architecture before feature volume grows |
| Expected outcomes | One fight, end-to-end, reproducible and extensible through data |
| Entry criteria | [#39](https://github.com/TronkIshere/Luna-Dust/issues/39) `P1-GATE-01` accepted (ADR-01…05 recorded, contract v0, format v0). **Exception:** [#44](https://github.com/TronkIshere/Luna-Dust/issues/44) `P2-ART-01` may start after G0 ([#38](https://github.com/TronkIshere/Luna-Dust/issues/38) `P1-GATE-G0`), because the art pipeline does not depend on the rules architecture. |
| Exit criteria | Slice runs on Windows and Linux. AM-1 supplied both platform runs. Independent clean machines remain [#209](https://github.com/TronkIshere/Luna-Dust/issues/209) under the owner disposition. Replay reproduces the state hash. The outcome authority per ADR-01 is verified by tests. Visuals don't change outcomes. Data-only extension works. One modifier works. |
| Phase-level acceptance | [#53](https://github.com/TronkIshere/Luna-Dust/issues/53) `P2-QA-01` then [#54](https://github.com/TronkIshere/Luna-Dust/issues/54) `P2-GATE-01` |
| Definition of Done | IP-1 ([#52](https://github.com/TronkIshere/Luna-Dust/issues/52) `P2-INT-01`) accepted, validation report accepted, contract v1 frozen for P3 |

## 2. Scope

- **In scope:** see the workstreams below. One room type, room transitions, 1 vs. 1 combat, one skill per side, intents, damage, death.
- **Out of scope:** full classes, stress, items, hub, dungeon generation, persistence, accounts, World Director activation and world state.
- **Deferred:** game systems (P3). Online (P5). Live ops (P6/P8).
- **Assumptions:** ADR-01/02/04/05 decided in P1. Contract v0 frozen.
- **Constraints:** Java owns rules and previews. Rules never depend on presentation.
- **Open:** dungeon generation approach (P3). The modifier vocabulary beyond the first hooks.
- **Replanning triggers:** the vertical slice cannot meet a P1 threshold in practice (e.g., latency) → reopen ADR-01/05 with the owner.

**P2 implementation under ADR-01 A**

| Area | Implementation |
|------|----------------|
| [#45](https://github.com/TronkIshere/Luna-Dust/issues/45) `P2-RL-01` | Framework-free Java rules module. |
| [#48](https://github.com/TronkIshere/Luna-Dust/issues/48) `P2-RL-03` | Contract tests across both consuming runtimes. |
| [#51](https://github.com/TronkIshere/Luna-Dust/issues/51) `P2-RT-01` | Bundle the Java runtime with loopback HTTP/JSON. |

## 3. Workstreams

| Workstream | Objective | Issues | Contracts | Integration requirement |
|-----------|-----------|--------|-----------|------------------------|
| Godot client | Project, rendering/exploration, event queue, UI | [#40](https://github.com/TronkIshere/Luna-Dust/issues/40) `P2-GD-01`, [#41](https://github.com/TronkIshere/Luna-Dust/issues/41) `P2-GD-02`, [#42](https://github.com/TronkIshere/Luna-Dust/issues/42) `P2-GD-03`, [#43](https://github.com/TronkIshere/Luna-Dust/issues/43) `P2-GD-04` | Session interface, contract v0 | Consumes only contract data |
| Art and animation | Pipeline + first animation sets | [#44](https://github.com/TronkIshere/Luna-Dust/issues/44) `P2-ART-01` | Naming/import conventions | Used by GD-02/03 |
| Authoritative rules | Foundation, combat skeleton, modifier hooks | [#45](https://github.com/TronkIshere/Luna-Dust/issues/45) `P2-RL-01`, [#47](https://github.com/TronkIshere/Luna-Dust/issues/47) `P2-RL-02`, [#49](https://github.com/TronkIshere/Luna-Dust/issues/49) `P2-RL-04`, [#50](https://github.com/TronkIshere/Luna-Dust/issues/50) `P2-ADR-12` | Contract v0 → v1, ADR-07 | Deterministic replay |
| Data and content | Pipeline v1 | [#46](https://github.com/TronkIshere/Luna-Dust/issues/46) `P2-DATA-01` | Format v0 | Same content hash on both sides |
| Contract | v1 + tests | [#48](https://github.com/TronkIshere/Luna-Dust/issues/48) `P2-RL-03` | ADR-03 | Both CIs |
| Tooling | Runtime packaging | [#51](https://github.com/TronkIshere/Luna-Dust/issues/51) `P2-RT-01` | ADR-05 | Clean-machine start |
| Integration and QA | IP-1, validation | [#52](https://github.com/TronkIshere/Luna-Dust/issues/52) `P2-INT-01`, [#53](https://github.com/TronkIshere/Luna-Dust/issues/53) `P2-QA-01`, [#54](https://github.com/TronkIshere/Luna-Dust/issues/54) `P2-GATE-01` | All above | Combined AC |

## 4. Task dependencies

| Task | Hard prerequisites | Soft | Feeds |
|------|-------------------|------|-------|
| [#40](https://github.com/TronkIshere/Luna-Dust/issues/40) `P2-GD-01` | [#39](https://github.com/TronkIshere/Luna-Dust/issues/39) `P1-GATE-01` | — | GD-02/03/04, RL-03, RT-01 |
| [#45](https://github.com/TronkIshere/Luna-Dust/issues/45) `P2-RL-01` | [#39](https://github.com/TronkIshere/Luna-Dust/issues/39) `P1-GATE-01` | — | RL-02/03/04, RT-01 |
| [#46](https://github.com/TronkIshere/Luna-Dust/issues/46) `P2-DATA-01` | [#39](https://github.com/TronkIshere/Luna-Dust/issues/39) `P1-GATE-01` | — | RL-02, RL-04, INT-01 |
| [#44](https://github.com/TronkIshere/Luna-Dust/issues/44) `P2-ART-01` | [#38](https://github.com/TronkIshere/Luna-Dust/issues/38) `P1-GATE-G0` | — | GD-02 (soft), INT-01 |
| [#42](https://github.com/TronkIshere/Luna-Dust/issues/42) `P2-GD-03`, [#43](https://github.com/TronkIshere/Luna-Dust/issues/43) `P2-GD-04` | GD-01 + [#32](https://github.com/TronkIshere/Luna-Dust/issues/32) `P1-ADR-03` (decision) | — | INT-01 |
| [#47](https://github.com/TronkIshere/Luna-Dust/issues/47) `P2-RL-02` | RL-01, DATA-01 | — | INT-01 |
| [#48](https://github.com/TronkIshere/Luna-Dust/issues/48) `P2-RL-03` | RL-01, GD-01, [#32](https://github.com/TronkIshere/Luna-Dust/issues/32) `P1-ADR-03` | RL-02 | INT-01 |
| [#49](https://github.com/TronkIshere/Luna-Dust/issues/49) `P2-RL-04` → [#50](https://github.com/TronkIshere/Luna-Dust/issues/50) `P2-ADR-12` | RL-01, DATA-01 | — | QA-01, P3, P6 |
| [#51](https://github.com/TronkIshere/Luna-Dust/issues/51) `P2-RT-01` | [#34](https://github.com/TronkIshere/Luna-Dust/issues/34) `P1-ADR-05`, GD-01, RL-01 | — | INT-01 |
| [#52](https://github.com/TronkIshere/Luna-Dust/issues/52) `P2-INT-01` | GD-02, GD-03, GD-04, RL-02, RL-03, DATA-01, RT-01, ART-01 | — | QA-01 |

## 5. Parallel development

**G0 follow-up:** [#197](https://github.com/TronkIshere/Luna-Dust/issues/197) tracks the three unmeasured combat-observation and minimum-PC checks. The owner approved moving them to an open follow-up where the people or hardware are unavailable. P2 QA retains the technical checks and packaged IP-1 evidence. [Owner decision](https://github.com/TronkIshere/Luna-Dust/issues/54#issuecomment-7113038037) · [Original handoff and thresholds](https://github.com/TronkIshere/Luna-Dust/issues/53#issuecomment-7112468538)

| Group | Tasks | Shared contract | Ownership boundary | Coordinate before changing | Checkpoint |
|-------|-------|-----------------|--------------------|---------------------------|-----------|
| G1 | GD-01, RL-01, DATA-01, ART-01 | contract v0, format v0 | Client vs. rules vs. content vs. art folders | `contracts/`, `content/schemas/` | — |
| G2 | GD-02, GD-03, GD-04, RL-02, RL-03, RL-04, RT-01 | contract v0→v1 | Rules owner owns schema changes, via change notes | `contracts/` (change note required) | [#52](https://github.com/TronkIshere/Luna-Dust/issues/52) `P2-INT-01` |
| G3 | INT-01 → QA-01 → GATE | contract v1 | Integration owner role | — | [#54](https://github.com/TronkIshere/Luna-Dust/issues/54) `P2-GATE-01` |

Merge conditions: every PR keeps contract tests green on both sides. Contract changes need a change note approved by the client and rules owners.

## 6. Integration checkpoints

| Checkpoint | Upstream | Result | Contract checks | Integration tests | Failure/recovery |
|-----------|----------|--------|-----------------|-------------------|------------------|
| IP-1 [#52](https://github.com/TronkIshere/Luna-Dust/issues/52) `P2-INT-01` | 8 issues (see §4) | Playable slice in a packaged build | Contract v1 tests both sides (and conformance under B) | Win/loss runs + replay hash | Defects fixed in small PRs referencing IP-1. Contract mismatch → change note. |
| Validation [#53](https://github.com/TronkIshere/Luna-Dust/issues/53) `P2-QA-01` | IP-1, ADR-12 | Exit evidence | — | ≥ 20 replays, effects on/off invariance, data-only extension, modifier demo | Failures block the gate |

## 7. Testing strategy

- Unit tests per formula.
- Golden replays in CI (Windows and Linux).
- Contract tests on both sides. [IP-1 (#52)](https://github.com/TronkIshere/Luna-Dust/issues/52) verifies contract compatibility on the packaged integrated build and runs the complete win/loss scenarios.
- Presentation-queue tests (order, skip, speed, interruption).
- Clean-machine package tests.
- Manual slice play.

## 8. Risks

| Risk | P/I | Warning signs | Mitigation | Fallback | Gate |
|------|-----|---------------|-----------|----------|------|
| Over-built foundations | M/M | Abstractions without a slice use | "Only what slice 1 needs" review rule | Cut back in review | [#54](https://github.com/TronkIshere/Luna-Dust/issues/54) `P2-GATE-01` |
| Contract churn | M/M | Many change notes | Freeze v0. Batch changes. | Owner arbitration | [#48](https://github.com/TronkIshere/Luna-Dust/issues/48) `P2-RL-03` |
| Java capacity contention (A/C) | M/H | RL-01 and P5 platform work stall each other | Keep the P5 platform track small | Re-sequence P5 platform work | owner |
| Packaging issues (local runtime) | M/M | Clean-machine failures | Early RT-01 | Revisit ADR-05 | [#51](https://github.com/TronkIshere/Luna-Dust/issues/51) `P2-RT-01` |

## 9. Deliverables

- game/ foundation, rules layer, content pipeline v1, contract v1.
- Runtime packages for Windows and Linux.
- ART_PIPELINE.md.
- E-15 report and ADR-12 decision.
- Vertical slice 1 and its validation report.

## 10. Phase closure

[#54](https://github.com/TronkIshere/Luna-Dust/issues/54) `P2-GATE-01` accepted with: IP-1 recordings, replay and invariance evidence, data-only extension proof, the modifier demo, and contract v1 frozen. Closing component issues is not sufficient without IP-1 and [#53](https://github.com/TronkIshere/Luna-Dust/issues/53) `P2-QA-01`.

### 10.1 Closure record — 2026-11-24

| Criterion | Disposition |
|---|---|
| Packaged IP-1 | [Accepted](evidence/P2_IP1_VALIDATION.md). Four outcome runs cover Windows and Ubuntu/WSL. |
| Replay and presentation invariance | [Accepted](evidence/P2_SLICE_VALIDATION.md). Twenty distinct recorded runs reproduced. Normal, off and skip have identical outputs. |
| Authority, data-only extension, light modifier | [Accepted](evidence/P2_SLICE_VALIDATION.md) under owner delegation for both roles. |
| Wire v1 | [Frozen for P3](https://github.com/TronkIshere/Luna-Dust/blob/f3f0f9b9dda6f0f184dff069d1b86ac6277d5802/contracts/v1/README.md) after actual packaged compatibility and both consumer suites. |
| External observations and independent hardware | Open in [#197](https://github.com/TronkIshere/Luna-Dust/issues/197) and [#209](https://github.com/TronkIshere/Luna-Dust/issues/209), with [owner disposition](https://github.com/TronkIshere/Luna-Dust/issues/54#issuecomment-7113038037). |

All P2 component issues and QA were closed before gate processing. The gate closes with this record. The milestone can close once GitHub confirms no open P2 issues.
