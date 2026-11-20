# P6 — Canto I Production (Detailed Phase Plan)

> Source: [PHASE_BREAKDOWN.md](../PHASE_BREAKDOWN.md) §4 P6 · Canto framework: [WORLD_AND_CANTOS.md](../../WORLD_AND_CANTOS.md) §5 · Issues: [PHASE_ISSUE_INDEX.md](../execution/PHASE_ISSUE_INDEX.md#p6--canto-i-production) · Estimate 16–24 weeks (provisional)
> **The team owns all canonical content** (story, characters, dialogue, quests, music). The issues here track and integrate that work. They do not prescribe it. The Canto I envelope (D-34) is an estimate until [#100](https://github.com/TronkIshere/Luna-Dust/issues/100) `P6-DEC-01`.

## 1. Overview

| Item | Content |
|------|---------|
| Purpose | Produce the ≈ 1-hour Canto I on the production architecture, with the World Director foundation |
| Objectives | Entry decisions. The team's Canto I plan. Pack setup. Systems content. Level design. Art. Audio. Narrative. Onboarding/accessibility. World Director foundation. Telemetry. Integration. Playthrough validation. |
| Why it exists | C-10: Canto I is the first public release |
| Expected outcomes | A content-complete Canto I on the online backend |
| Entry criteria | **Pre-production** (team planning page [#103](https://github.com/TronkIshere/Luna-Dust/issues/103) `P6-NAR-01`, art [#107](https://github.com/TronkIshere/Luna-Dust/issues/107) `P6-ART-01`, audio [#108](https://github.com/TronkIshere/Luna-Dust/issues/108) `P6-AUD-01`): G1 passed and D-34 confirmed ([#100](https://github.com/TronkIshere/Luna-Dust/issues/100) `P6-DEC-01`). Narrative also needs D-32 ([#101](https://github.com/TronkIshere/Luna-Dust/issues/101) `P6-DEC-32`). **Pack-dependent production and integration:** [#102](https://github.com/TronkIshere/Luna-Dust/issues/102) `P6-GATE-ENTRY` — G1 passed, P5 DONE (IP-3, IP-4a), D-34 confirmed, OQ-21 decided, D-32 confirmed. |
| Exit criteria | New players finish in ≈ 1 hour. Migration on real Canto I content. A modifier can be activated without a client update. Creative sign-off. |
| Phase-level acceptance | [#115](https://github.com/TronkIshere/Luna-Dust/issues/115) `P6-QA-02` then [#116](https://github.com/TronkIshere/Luna-Dust/issues/116) `P6-GATE-01` |
| Definition of Done | IP-4b ([#114](https://github.com/TronkIshere/Luna-Dust/issues/114) `P6-INT-02`) and the content integration ([#113](https://github.com/TronkIshere/Luna-Dust/issues/113) `P6-INT-01`) accepted |

## 2. Scope

- **In scope:** the D-34 envelope (to be confirmed). The World Director **foundation** only.
- **Out of scope:** more regions or Cantos. Factions with standing. Crafting. Moonmark and Bonds. Event scheduler. Community goals. Dashboard. Marketplace and chain.
- **Deferred:** live events (P8). Next Canto (P8).
- **Assumptions:** capacity and asset budget from [#100](https://github.com/TronkIshere/Luna-Dust/issues/100) `P6-DEC-01`.
- **Constraints:** human control of canon (D-32). Content within the pack conventions (ADR-04 part 2).
- **Open:** OQ-41 (if not settled in P1), OQ-39 (only before the first canonical event, in P8), OQ-05.
- **Replanning triggers:** asset budget overrun > 15% → apply the cut order (ROADMAP §8). Playthrough far from 1 hour → creative review.

## 3. Workstreams

| Workstream | Issues | Owner type |
|-----------|--------|-----------|
| Entry decisions | [#99](https://github.com/TronkIshere/Luna-Dust/issues/99) `P6-DEC-21`, [#100](https://github.com/TronkIshere/Luna-Dust/issues/100) `P6-DEC-01`, [#101](https://github.com/TronkIshere/Luna-Dust/issues/101) `P6-DEC-32`, [#102](https://github.com/TronkIshere/Luna-Dust/issues/102) `P6-GATE-ENTRY` | Owner |
| Narrative and content pipeline | [#103](https://github.com/TronkIshere/Luna-Dust/issues/103) `P6-NAR-01`, [#109](https://github.com/TronkIshere/Luna-Dust/issues/109) `P6-NAR-02` | Team narrative owners |
| Data and content | [#104](https://github.com/TronkIshere/Luna-Dust/issues/104) `P6-DATA-01` | Content pipeline owner |
| Authoritative rules (systems content) | [#105](https://github.com/TronkIshere/Luna-Dust/issues/105) `P6-RL-01` | Rules owner |
| Level design | [#106](https://github.com/TronkIshere/Luna-Dust/issues/106) `P6-LD-01` | Design |
| Art and animation | [#107](https://github.com/TronkIshere/Luna-Dust/issues/107) `P6-ART-01` | Art |
| Audio | [#108](https://github.com/TronkIshere/Luna-Dust/issues/108) `P6-AUD-01` | Audio (team-authored) |
| Godot client | [#110](https://github.com/TronkIshere/Luna-Dust/issues/110) `P6-GD-01` | Client |
| Live operations | [#111](https://github.com/TronkIshere/Luna-Dust/issues/111) `P6-LO-01` | Backend + client |
| QA and integration | [#112](https://github.com/TronkIshere/Luna-Dust/issues/112) `P6-QA-01`, [#113](https://github.com/TronkIshere/Luna-Dust/issues/113) `P6-INT-01`, [#114](https://github.com/TronkIshere/Luna-Dust/issues/114) `P6-INT-02`, [#115](https://github.com/TronkIshere/Luna-Dust/issues/115) `P6-QA-02`, [#116](https://github.com/TronkIshere/Luna-Dust/issues/116) `P6-GATE-01` | Integration owner role |

## 4. Task dependencies

| Task | Hard | Soft | Feeds |
|------|------|------|-------|
| [#102](https://github.com/TronkIshere/Luna-Dust/issues/102) `P6-GATE-ENTRY` | [#78](https://github.com/TronkIshere/Luna-Dust/issues/78) `P4-GATE-01`, [#98](https://github.com/TronkIshere/Luna-Dust/issues/98) `P5-GATE-01`, DEC-01, DEC-21, DEC-32 | — | all production |
| [#103](https://github.com/TronkIshere/Luna-Dust/issues/103) `P6-NAR-01` | DEC-01, DEC-32 (pre-production; does not wait for P5) | — | DATA-01 (soft), LD-01, NAR-02 |
| [#104](https://github.com/TronkIshere/Luna-Dust/issues/104) `P6-DATA-01` | GATE-ENTRY, [#96](https://github.com/TronkIshere/Luna-Dust/issues/96) `P5-ADR-04B` | NAR-01 | RL-01, LD-01, NAR-02 |
| [#105](https://github.com/TronkIshere/Luna-Dust/issues/105) `P6-RL-01` | DATA-01 | NAR-01 | INT-01 |
| [#106](https://github.com/TronkIshere/Luna-Dust/issues/106) `P6-LD-01`, [#109](https://github.com/TronkIshere/Luna-Dust/issues/109) `P6-NAR-02` | DATA-01, NAR-01 | — | INT-01 |
| [#107](https://github.com/TronkIshere/Luna-Dust/issues/107) `P6-ART-01`, [#108](https://github.com/TronkIshere/Luna-Dust/issues/108) `P6-AUD-01` | DEC-01 (pre-production; does not wait for P5) | — | INT-01 |
| [#110](https://github.com/TronkIshere/Luna-Dust/issues/110) `P6-GD-01`, [#112](https://github.com/TronkIshere/Luna-Dust/issues/112) `P6-QA-01` | GATE-ENTRY | — | INT-01 / QA-02 |
| [#111](https://github.com/TronkIshere/Luna-Dust/issues/111) `P6-LO-01` | GATE-ENTRY, [#50](https://github.com/TronkIshere/Luna-Dust/issues/50) `P2-ADR-12` | — | INT-02 |
| [#113](https://github.com/TronkIshere/Luna-Dust/issues/113) `P6-INT-01` | RL-01, LD-01, NAR-02, ART-01, AUD-01, GD-01 | — | INT-02 |
| [#114](https://github.com/TronkIshere/Luna-Dust/issues/114) `P6-INT-02` | INT-01, LO-01 | — | QA-02 |

## 5. Parallel development

| Group | Tasks | Shared | Coordinate |
|-------|-------|--------|-----------|
| Decisions | DEC-21, DEC-32 (anytime after P0). DEC-01 (after G1). | — | — |
| Production | RL-01, LD-01, ART-01, AUD-01, NAR-02, GD-01, LO-01, QA-01 | Canto I pack, IDs | The pack ID registry has one owner. The narrative lead approves story-bearing content. |
| Integration | INT-01 → INT-02 → QA-02 → GATE | — | Integration owner role |

## 6. Integration checkpoints

| Checkpoint | Upstream | Result | Tests | Failure/recovery |
|-----------|----------|--------|-------|------------------|
| [#113](https://github.com/TronkIshere/Luna-Dust/issues/113) `P6-INT-01` Content | 6 streams | Canto I playable start to ending, beats in order | Playthrough + beat checklist + suites | Cut order if content can't converge |
| [#114](https://github.com/TronkIshere/Luna-Dust/issues/114) `P6-INT-02` IP-4b | INT-01, LO-01 | Server-activated pack, real-save migration, WD modifier on the Canto I region | Activation/version, migration, risk preview | Block release until it passes |

## 7. Testing strategy

- Pack validation in CI.
- Boss simulations (common-gear win rate).
- Generator invariants on Canto I rooms.
- Accessibility invariance.
- Telemetry queries.
- New-player playthroughs (≥ 8).
- Migration on real content.

## 8. Risks

| Risk | P/I | Warning signs | Mitigation | Fallback | Gate |
|------|-----|---------------|-----------|----------|------|
| Scope creep beyond 1 hour | H/H | Plan exceeds the envelope | D-34 envelope, producer check | Cut order | [#100](https://github.com/TronkIshere/Luna-Dust/issues/100) `P6-DEC-01` |
| Art throughput | H/M | Budget burn rate | Early budget, pipeline from P2 | Fallback scaling, cut assets | [#107](https://github.com/TronkIshere/Luna-Dust/issues/107) `P6-ART-01` |
| Canon inconsistency | M/M | Contradicting beats | Canon Bible (D-32) | Narrative lead arbitration | [#103](https://github.com/TronkIshere/Luna-Dust/issues/103) `P6-NAR-01` |
| Content IDs breaking saves | L/H | Validation failures | E-16 conventions | Migration fix before release | [#114](https://github.com/TronkIshere/Luna-Dust/issues/114) `P6-INT-02` |

## 9. Deliverables

The team's Canto I planning page · Canto I content pack (systems, levels, art, audio, narrative) · tutorial and accessibility v1 · World Director foundation · telemetry · integrated build · playthrough report.

## 10. Phase closure

[#116](https://github.com/TronkIshere/Luna-Dust/issues/116) `P6-GATE-01` accepted with the creative-lead sign-off, IP-4b evidence and the playthrough report.
