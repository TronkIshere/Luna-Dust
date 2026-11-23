# P1 — Research and Technical Spikes (Detailed Phase Plan)

> Source: [PHASE_BREAKDOWN.md](../PHASE_BREAKDOWN.md) §4 P1 · Research: [RESEARCH_AND_REFERENCE_PLAN.md](../RESEARCH_AND_REFERENCE_PLAN.md) · Decisions: [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) · Issues: [PHASE_ISSUE_INDEX.md](../execution/PHASE_ISSUE_INDEX.md#p1--research-and-technical-spikes)
> Time-box: **15 weeks** for the 3-person team (set by [#6](https://github.com/TronkIshere/Luna-Dust/issues/6) `P0-PLN-01`, §3 capacity check). It replaces the provisional 5–8 weeks, which assumed PA-3 (4–6 FTE). Overrun of more than 25 % (past week 19) → Project Owner review. **No ADR is pre-decided.** All experiments are disposable unless deliberately promoted.

## 1. Overview

| Item | Content |
|------|---------|
| Purpose | Learn from real Godot, Java and Solana source code and decide the architecture baseline with measured evidence |
| Objectives | Verified references. Research notes R-1…R-6. Experiments E-01…E-14 with pre-agreed criteria. Decisions ADR-01/02/03 v0/04 part 1/05+09 local/07 part 1/10 initial. Tentative ADR-08. G0. |
| Why it exists | Committing to a rules boundary, client architecture or backend design on assumptions is the highest early risk. Java (C-13) changed the old premise. |
| Expected outcomes | An architecture baseline that P2 can build on, and a team that has read and run real code in every area |
| Entry criteria | [#7](https://github.com/TronkIshere/Luna-Dust/issues/7) `P0-GATE-01` accepted. Experiment criteria agreed **before** implementation ([#8](https://github.com/TronkIshere/Luna-Dust/issues/8) `P1-PLN-01`). |
| Exit criteria | PHASE_BREAKDOWN P1 exit: references verified. All reports complete with six fields. Listed ADRs recorded with evidence. Deterministic replay. Solana spikes done or documented infeasible. G0 passed. |
| Phase-level acceptance | [#39](https://github.com/TronkIshere/Luna-Dust/issues/39) `P1-GATE-01` (and [#38](https://github.com/TronkIshere/Luna-Dust/issues/38) `P1-GATE-G0`) |
| Definition of Done | Baseline note published ([#37](https://github.com/TronkIshere/Luna-Dust/issues/37) `P1-INT-01`), PHASE_STATUS shows P1 DONE |

## 2. Scope

- **In scope:** read-only research of external repositories. Disposable prototypes. Decision records. Contract v0. Content format v0.
- **Out of scope:** production code. Connecting any Solana spike to the game economy. Devnet without explicit approval. Mainnet, real funds, token or NFT launches. Game-specific settlement.
- **Deferred:** ADR-06, ADR-08 final, ADR-11, ADR-07 part 2 (P5 platform start). ADR-12 (P2). ADR-04 part 2 (E-16, P5). ADR-10 final (P9).
- **Assumptions:** the owner roles from [#1](https://github.com/TronkIshere/Luna-Dust/issues/1) `P0-DEC-01` can make ADR decisions within the time-box.
- **Constraints:** licence policy (copyleft = study only). Equal effort for compared options in E-07.
- **Must remain open until evidence exists:** ADR-01 and ADR-05 (no recommendation before E-07 results).
- **Replanning triggers:** E-07 thresholds missed by every option → owner decision on accepting a trade-off or a further spike. A reference area has < 2 verified references → replace or narrow scope. Time-box overrun > 25% → owner review.

## 3. Workstreams

| Workstream | Objective | Issues | Deliverables | Contracts | Integration requirement |
|-----------|-----------|--------|--------------|-----------|------------------------|
| Planning and references | Criteria first, verified sources | [#8](https://github.com/TronkIshere/Luna-Dust/issues/8) `P1-PLN-01`, [#9](https://github.com/TronkIshere/Luna-Dust/issues/9) `P1-REF-01` | Agreed criteria, VERIFIED/DROPPED reference list | — | Gates all research and experiments |
| Godot architecture and RPG systems | Learn real Godot structure | [#10](https://github.com/TronkIshere/Luna-Dust/issues/10) `P1-GD-R1`, [#11](https://github.com/TronkIshere/Luna-Dust/issues/11) `P1-GD-R2`, [#16](https://github.com/TronkIshere/Luna-Dust/issues/16) `P1-GD-E01`, [#17](https://github.com/TronkIshere/Luna-Dust/issues/17) `P1-GD-E02`, [#20](https://github.com/TronkIshere/Luna-Dust/issues/20) `P1-GD-E05` | Notes R-1/R-2, E-01/02/05 reports | E-05 schema draft | Feeds ADR-02/03/04 |
| Combat flow and feedback | Sound, satisfying combat, visuals never change results | [#12](https://github.com/TronkIshere/Luna-Dust/issues/12) `P1-GD-R3`, [#18](https://github.com/TronkIshere/Luna-Dust/issues/18) `P1-GD-E03`, [#19](https://github.com/TronkIshere/Luna-Dust/issues/19) `P1-GD-E04` | Note R-3, E-03/04 reports | Event replay pattern | Feeds ADR-01/03 and G0 |
| Rules boundary | Evidence for ADR-01 | [#22](https://github.com/TronkIshere/Luna-Dust/issues/22) `P1-RB-E07`, [#23](https://github.com/TronkIshere/Luna-Dust/issues/23) `P1-RB-E08`, [#24](https://github.com/TronkIshere/Luna-Dust/issues/24) `P1-RB-E09` | Comparative report, determinism, contract-sync proof | JSON Schema draft | Feeds ADR-01/03/05/07 |
| Java backend and communication | Guarantees and client comms | [#13](https://github.com/TronkIshere/Luna-Dust/issues/13) `P1-BE-R4`, [#25](https://github.com/TronkIshere/Luna-Dust/issues/25) `P1-BE-E10`, [#26](https://github.com/TronkIshere/Luna-Dust/issues/26) `P1-BE-E11` | Note R-4, E-10/11 reports | Error model draft | Feeds ADR-05/09, tentative ADR-08 |
| Solana research and spikes | Learn the real integration shape, safely | [#14](https://github.com/TronkIshere/Luna-Dust/issues/14) `P1-SOL-R5`, [#27](https://github.com/TronkIshere/Luna-Dust/issues/27) `P1-SOL-E12`, [#28](https://github.com/TronkIshere/Luna-Dust/issues/28) `P1-SOL-E13`, [#29](https://github.com/TronkIshere/Luna-Dust/issues/29) `P1-SOL-E14` | Note R-5, E-12/13/14 reports | Port sketch | Feeds ADR-10 initial, and P9 |
| Content tooling | Writer-friendly pipeline | [#15](https://github.com/TronkIshere/Luna-Dust/issues/15) `P1-NAR-R6` | Note R-6, OQ-41 recommendation | — | Feeds baseline |
| Art look | G0 evidence | [#21](https://github.com/TronkIshere/Luna-Dust/issues/21) `P1-ART-E06` | Mood piece | — | Feeds G0 |
| Decisions and integration | Turn evidence into a baseline | [#30](https://github.com/TronkIshere/Luna-Dust/issues/30) `P1-ADR-01`, [#31](https://github.com/TronkIshere/Luna-Dust/issues/31) `P1-ADR-02`, [#32](https://github.com/TronkIshere/Luna-Dust/issues/32) `P1-ADR-03`, [#33](https://github.com/TronkIshere/Luna-Dust/issues/33) `P1-ADR-04`, [#34](https://github.com/TronkIshere/Luna-Dust/issues/34) `P1-ADR-05`, [#35](https://github.com/TronkIshere/Luna-Dust/issues/35) `P1-ADR-07`, [#36](https://github.com/TronkIshere/Luna-Dust/issues/36) `P1-ADR-10`, [#37](https://github.com/TronkIshere/Luna-Dust/issues/37) `P1-INT-01`, [#38](https://github.com/TronkIshere/Luna-Dust/issues/38) `P1-GATE-G0`, [#39](https://github.com/TronkIshere/Luna-Dust/issues/39) `P1-GATE-01` | Decision records, architecture baseline | Contract v0, format v0 | All decisions mutually consistent |

**Assignment table** (filled by [#6](https://github.com/TronkIshere/Luna-Dust/issues/6) `P0-PLN-01`; roles only):

**Roles** (OQ-32, [OPEN_QUESTIONS §3.1](../../OPEN_QUESTIONS_AND_DECISIONS.md#31-oq-32-decision-record)):
- **Team pool:** any of the 3 people. Work is pulled by urgency and suitability, one item per person at a time, so at most 3 items are in progress. There is no permanent owner.
- **Decision owner:** the Project Owner, for every ADR and gate.

Effort is the upper bound of each issue's estimate, in person-weeks (pw): S = 0.6, M = 1.5, L = 3.

| Wave (weeks) | Item | Owner role | Effort (pw) |
|---|---|---|---|
| 0 (1–2) | [#8](https://github.com/TronkIshere/Luna-Dust/issues/8) criteria · [#9](https://github.com/TronkIshere/Luna-Dust/issues/9) references | Team pool | 0.6 · 1.5 |
| 0 (1–2) | E-06 pixel-art look (starts after #8) | Team pool | 1.5 |
| 1 (3–6) | R-1 · R-2 · R-3 · R-4 | Team pool | 1.5 each |
| 1 (3–6) | E-01 · E-02 · E-03 · E-05 | Team pool | 1.5 · 1.5 · 1.5 · 0.6 |
| 2 (7–10) | E-07 rules boundary (both options with equal effort) | Team pool (pair recommended) | 3 |
| 2 (7–10) | E-04 · E-08 · E-09 · E-10 · E-11 · R-6 | Team pool | 1.5 · 1.5 · 0.6 · 1.5 · 1.5 · 0.6 |
| 3 (11–12) | R-5 · E-12 · E-13 · E-14 (standalone Solana track) · then [#36](https://github.com/TronkIshere/Luna-Dust/issues/36) ADR-10 | Team pool; ADR-10: Project Owner | 1.5 · 0.6 · 0.6 · 1.5 · 0.6 |
| 4 (13–15) | [#30](https://github.com/TronkIshere/Luna-Dust/issues/30) ADR-01 first, then #31–#35 ADR-02/03/04/05/07, [#37](https://github.com/TronkIshere/Luna-Dust/issues/37) baseline, [#38](https://github.com/TronkIshere/Luna-Dust/issues/38) G0, [#39](https://github.com/TronkIshere/Luna-Dust/issues/39) closure | Decisions: Project Owner. Preparation: team pool | 0.6 each, ADR-03 1.5 (6.3 total) |

**Capacity check** (3 people, assumed ≈ 1 FTE each: OQ-32 records no hours, so this is the PHASE_BREAKDOWN §8 assumption):

| Wave | Weeks | Capacity (pw) | Planned (pw) | Fits |
|---|---|---|---|---|
| 0 | 2 | 6 | 3.6 | yes |
| 1 | 4 | 12 | 11.1 | yes |
| 2 | 4 | 12 | 10.2 | yes |
| 3 | 2 | 6 | 4.8 | yes |
| 4 | 3 | 9 | 6.3 | yes |
| **P1** | **15** | **45** | **36.0** | yes, with 9 pw (20 %) slack for the unconfirmed-experience risk |

Order rules:
- Waves are a plan, not a gate. An item may start early once its hard prerequisites (§4) are met and a person is free.
- Only #8 and #9 are hard prerequisites.
- The Solana track (wave 3) is the first candidate to defer if P1 runs late. That is a Project Owner decision (PHASE_BREAKDOWN §8).

## 4. Task dependencies

| Task | Hard prerequisites | Decision / evidence | Soft | Feeds |
|------|-------------------|---------------------|------|-------|
| All experiments E-01…E-14 | [#8](https://github.com/TronkIshere/Luna-Dust/issues/8) `P1-PLN-01` | — | Matching research note | Their ADR |
| All research notes | [#9](https://github.com/TronkIshere/Luna-Dust/issues/9) `P1-REF-01` | — | — | ADRs, baseline |
| [#22](https://github.com/TronkIshere/Luna-Dust/issues/22) `P1-RB-E07` | [#8](https://github.com/TronkIshere/Luna-Dust/issues/8) `P1-PLN-01` | — | E-02, E-03, R-4 | [#30](https://github.com/TronkIshere/Luna-Dust/issues/30) `P1-ADR-01`, [#34](https://github.com/TronkIshere/Luna-Dust/issues/34) `P1-ADR-05` |
| [#30](https://github.com/TronkIshere/Luna-Dust/issues/30) `P1-ADR-01` | E-07, E-08, E-02, E-03, R-1…R-4 | Decision owner | — | ADR-02/03/04/05, P2 branches |
| [#31](https://github.com/TronkIshere/Luna-Dust/issues/31) `P1-ADR-02`/[#32](https://github.com/TronkIshere/Luna-Dust/issues/32) `P1-ADR-03`/[#33](https://github.com/TronkIshere/Luna-Dust/issues/33) `P1-ADR-04`/[#34](https://github.com/TronkIshere/Luna-Dust/issues/34) `P1-ADR-05` | [#30](https://github.com/TronkIshere/Luna-Dust/issues/30) `P1-ADR-01` + their experiments | Decision owner | — | [#37](https://github.com/TronkIshere/Luna-Dust/issues/37) `P1-INT-01` |
| [#36](https://github.com/TronkIshere/Luna-Dust/issues/36) `P1-ADR-10` | R-5, E-12, E-13, E-14 | Decision owner | — | [#37](https://github.com/TronkIshere/Luna-Dust/issues/37) `P1-INT-01`, P9 |
| [#37](https://github.com/TronkIshere/Luna-Dust/issues/37) `P1-INT-01` | all P1 ADR issues, E-10, R-6 | — | — | [#39](https://github.com/TronkIshere/Luna-Dust/issues/39) `P1-GATE-01` |

Chronology is not dependency: research notes and experiments run concurrently. Only the agreed criteria and verified references are hard prerequisites.

## 5. Parallel development

| Group | Tasks that start together | Shared interface | Ownership boundary | Do not modify concurrently | Checkpoint |
|-------|---------------------------|------------------|--------------------|---------------------------|-----------|
| G1 Research | R-1, R-2, R-3, R-4, R-5, R-6 | Record template | One note per owner | RESEARCH_AND_REFERENCE_PLAN §4 (owned by [#9](https://github.com/TronkIshere/Luna-Dust/issues/9) `P1-REF-01`) | [#37](https://github.com/TronkIshere/Luna-Dust/issues/37) `P1-INT-01` |
| G2 Godot experiments | E-01, E-02, E-03, E-05, E-06 | None (disposable) | Separate research/ branches | — | ADR-02/03/04, G0 |
| G3 Rules boundary + backend | E-07, E-08, E-09, E-10, E-11 | E-09 schema draft | E-07 owns option prototypes | Shared schema draft (E-09 owner coordinates) | [#30](https://github.com/TronkIshere/Luna-Dust/issues/30) `P1-ADR-01` |
| G4 Solana spikes | E-12, E-13, E-14 | None (standalone) | Separate branches | — | [#36](https://github.com/TronkIshere/Luna-Dust/issues/36) `P1-ADR-10` |

Merge condition: experiment branches are **not merged into production paths**. Reports and decision records merge via docs/ PRs.

## 6. Integration checkpoints

| Checkpoint | Upstream | Integrated result | Contract checks | Tests | Failure/recovery | AC |
|-----------|----------|-------------------|-----------------|-------|------------------|----|
| Decision consistency ([#37](https://github.com/TronkIshere/Luna-Dust/issues/37) `P1-INT-01`) | all ADR issues | One architecture baseline | ADR-03 v0 consistent with ADR-01/04/05 | Pairwise consistency checklist | Contradiction → reopen the later ADR | See issue |
| G0 ([#38](https://github.com/TronkIshere/Luna-Dust/issues/38) `P1-GATE-G0`) | E-06, E-04, E-08 | Look, combat readability and determinism accepted | — | Unfamiliar-viewer test | Fail → listed rework, re-run gate | See issue |

## 7. Testing strategy

Experiment-specific tests as agreed in [#8](https://github.com/TronkIshere/Luna-Dust/issues/8) `P1-PLN-01`:
- determinism (E-08)
- outcome invariance across visual settings (E-04)
- failure injection (E-10, E-12)
- contract-break tests (E-09)
- security note (E-07)
- manual readability and feel tests (E-04, E-06, G0)

## 8. Risks

| Risk | P/I | Warning signs | Mitigation | Fallback | Gate |
|------|-----|---------------|-----------|----------|------|
| Biased rules comparison | M/H | One option gets more effort | Criteria fixed in advance, time logged per option | Extra time-boxed run for the weaker-tested option | [#30](https://github.com/TronkIshere/Luna-Dust/issues/30) `P1-ADR-01` |
| Research sprawl | H/M | Notes without decisions | Time-box, template "decision impact" field | Leftover questions recorded as risks | [#39](https://github.com/TronkIshere/Luna-Dust/issues/39) `P1-GATE-01` |
| Licence misuse | L/H | Copied code in prototypes | Licence policy, review | Remove code, record incident | [#9](https://github.com/TronkIshere/Luna-Dust/issues/9) `P1-REF-01` |
| Local validator infeasible | M/L | E-14 setup fails | Documented alternatives | Document infeasibility (allowed by exit criteria) | [#36](https://github.com/TronkIshere/Luna-Dust/issues/36) `P1-ADR-10` |
| Team new to Godot/Java | M/M | Slow experiments | Pairing | Extend time-box with owner approval | [#39](https://github.com/TronkIshere/Luna-Dust/issues/39) `P1-GATE-01` |

## 9. Deliverables

- Verified reference list.
- Notes R-1…R-6.
- Reports E-01…E-14.
- Decision records ADR-01, 02, 03 v0, 04 part 1, 05 (with 09 local), 07 part 1, 10 initial.
- Tentative ADR-08.
- Contract v0. Content format v0.
- `docs/planning/ARCHITECTURE_BASELINE.md`.
- G0 record.

## 10. Phase closure

[#39](https://github.com/TronkIshere/Luna-Dust/issues/39) `P1-GATE-01` accepted with links to every report, decision record and the baseline. Closed issues alone do not close P1. The decision-consistency integration ([#37](https://github.com/TronkIshere/Luna-Dust/issues/37) `P1-INT-01`) and G0 ([#38](https://github.com/TronkIshere/Luna-Dust/issues/38) `P1-GATE-G0`) must pass.

**G0 record — 2026-11-24:** Accepted for P1 with explicit deferrals by the Project Owner. Individual visual review passed distinctness and lighting. E-04 has individual owner feedback. E-08 reproduced the golden replay in 5,000 runs. Combat readability with unfamiliar viewers, scored combat feel and minimum-target-PC performance move to #53 before P2 gate #54. Their results remain unmeasured. [G0 record](../issue-context/ISSUE-0038.md#m-execution-and-handoff-state) · [Owner disposition](https://github.com/TronkIshere/Luna-Dust/issues/38#issuecomment-7112467891) · [P2 QA handoff](https://github.com/TronkIshere/Luna-Dust/issues/53#issuecomment-7112468538)
