# P4 — Prototype Integration and Fun Validation (Detailed Phase Plan)

> Source: [PHASE_BREAKDOWN.md](../PHASE_BREAKDOWN.md) §4 P4 · Gate G1 criteria: [ROADMAP.md](../../ROADMAP.md) §3 · Issues: [PHASE_ISSUE_INDEX.md](../execution/PHASE_ISSUE_INDEX.md#p4--prototype-integration-and-fun-validation) · Estimate 3–5 weeks (provisional)

## 1. Overview

| Item | Content |
|------|---------|
| Purpose | Establish with evidence whether the core loop is fun, before expensive content production |
| Objectives | Playtest build. Measurable protocol. 30–60 testers. Analysis. G1 decision. |
| Why it exists | P6 content and P5 game-specific authority are the biggest costs. Validating first avoids waste. |
| Expected outcomes | G1 pass, or a time-boxed iteration/pivot plan |
| Entry criteria | [#72](https://github.com/TronkIshere/Luna-Dust/issues/72) `P3-GATE-01` accepted |
| Exit criteria | G1 criteria met per metrics, **or** a documented iterate/pivot decision |
| Phase-level acceptance | [#78](https://github.com/TronkIshere/Luna-Dust/issues/78) `P4-GATE-01` |
| Definition of Done | G1 recorded. D-03…D-08 and OQ-37 statuses recorded. Change list handed to P5/P6 planning. |

## 2. Scope

- **In scope:** tuning, UX, onboarding, playtest operations, analysis, decision.
- **Out of scope:** new systems (unless G1 evidence requires them and the owner approves). Content production.
- **Assumptions:** testers available (30–60). Consent and data handling approved.
- **Constraints:** measured criteria. No build changes mid-test except recorded blocking-crash hotfixes.
- **Open:** OQ-37. Which mechanics survive.
- **Replanning triggers:** G1 = iterate → a time-boxed repeat of P3/P4 (PHASE_STATUS updated). G1 = pivot → owner-led re-planning of P5–P7.

## 3. Workstreams

| Workstream | Issues | Deliverables |
|-----------|--------|--------------|
| Playtest preparation | [#73](https://github.com/TronkIshere/Luna-Dust/issues/73) `P4-QA-02` (can start during P3), [#74](https://github.com/TronkIshere/Luna-Dust/issues/74) `P4-QA-01` | Protocol, playtest build |
| Playtest operation | [#75](https://github.com/TronkIshere/Luna-Dust/issues/75) `P4-QA-03` | Logs, interviews |
| Analysis and decision | [#76](https://github.com/TronkIshere/Luna-Dust/issues/76) `P4-QA-04`, [#77](https://github.com/TronkIshere/Luna-Dust/issues/77) `P4-DEC-01`, [#78](https://github.com/TronkIshere/Luna-Dust/issues/78) `P4-GATE-01` | Report, G1 record |

## 4. Task dependencies

| Task | Hard | Soft | Feeds |
|------|------|------|-------|
| [#73](https://github.com/TronkIshere/Luna-Dust/issues/73) `P4-QA-02` | [#7](https://github.com/TronkIshere/Luna-Dust/issues/7) `P0-GATE-01` | [#72](https://github.com/TronkIshere/Luna-Dust/issues/72) `P3-GATE-01` | QA-03 |
| [#74](https://github.com/TronkIshere/Luna-Dust/issues/74) `P4-QA-01` | [#72](https://github.com/TronkIshere/Luna-Dust/issues/72) `P3-GATE-01` | — | QA-03 |
| [#75](https://github.com/TronkIshere/Luna-Dust/issues/75) `P4-QA-03` | QA-01, QA-02 | — | QA-04 |
| [#76](https://github.com/TronkIshere/Luna-Dust/issues/76) `P4-QA-04` | QA-03 | — | DEC-01 |
| [#77](https://github.com/TronkIshere/Luna-Dust/issues/77) `P4-DEC-01` | QA-04 (owner decision) | — | GATE, [#90](https://github.com/TronkIshere/Luna-Dust/issues/90) `P5-BE-07`, [#100](https://github.com/TronkIshere/Luna-Dust/issues/100) `P6-DEC-01` |

## 5. Parallel development

[#73](https://github.com/TronkIshere/Luna-Dust/issues/73) `P4-QA-02` runs in parallel with late P3 ([#70](https://github.com/TronkIshere/Luna-Dust/issues/70) `P3-INT-03`). [#74](https://github.com/TronkIshere/Luna-Dust/issues/74) `P4-QA-01` runs in parallel with QA-02. The P5 platform track continues in parallel. P5 game-specific work waits for G1.

## 6. Integration checkpoints

The integration in this phase is **end-to-end validation with real players**. The integrated build is the input to [#75](https://github.com/TronkIshere/Luna-Dust/issues/75) `P4-QA-03`. The required evidence is the metrics defined in the protocol. Failure → the iterate/pivot path in [#77](https://github.com/TronkIshere/Luna-Dust/issues/77) `P4-DEC-01`.

## 7. Testing strategy

- Internal onboarding tests with 3 new people.
- A 2-hour soak session.
- External playtests with log collection (≥ 90% of sessions).
- Structured interviews: "a character you lost", "when and why did you extract", "anything unfair".

## 8. Risks

| Risk | P/I | Warning signs | Mitigation | Fallback | Gate |
|------|-----|---------------|-----------|----------|------|
| Not fun | M/Critical | Low continuation, no named characters | This phase exists to find out | Iterate/pivot | [#77](https://github.com/TronkIshere/Luna-Dust/issues/77) `P4-DEC-01` |
| Too few testers | M/M | Recruitment < 30 | Start recruiting in P3 | Extend P4 | [#75](https://github.com/TronkIshere/Luna-Dust/issues/75) `P4-QA-03` |
| Data unusable | L/M | Missing log fields | Protocol mapped to log schema | Interview-weighted decision, recorded | [#76](https://github.com/TronkIshere/Luna-Dust/issues/76) `P4-QA-04` |

## 9. Deliverables

Protocol · playtest build · raw data (per consent) · report · G1 decision record.

## 10. Phase closure

[#78](https://github.com/TronkIshere/Luna-Dust/issues/78) `P4-GATE-01` closes only with G1 = pass recorded by the owner. Otherwise it stays open with the iteration plan linked.

### 10.1 Closure record — 2026-11-25

**G1 = pass, human data owed.** The Project Owner decided this on 2026-11-25 ([decision](https://github.com/TronkIshere/Luna-Dust/issues/78#issuecomment-7159112440)). It follows the time-boxed iteration [#257](https://github.com/TronkIshere/Luna-Dust/issues/257) ordered by [#77](https://github.com/TronkIshere/Luna-Dust/issues/77).

| Exit criterion | Evidence | Disposition |
|---|---|---|
| G1 criteria met per metrics, or a documented iterate/pivot decision | [P4 report](evidence/P4_PLAYTEST_REPORT.md) §2: M3 passes on the machine baseline. M5m trace coverage is 98.1 %, and the remaining gaps were fixed in `p4-74-playtest-3`. M4 is a timing baseline only. M1a, M1b, M2 and M5 were **not measured** with people. §6.1 records the owner's own play sessions and their fixes. | **Accepted by owner decision, with a recorded deviation.** G1 is not met per metrics. The owner passed it on the machine baseline and their own play. The human metrics are owed before G2 in [#265](https://github.com/TronkIshere/Luna-Dust/issues/265), which blocks #126 `P7-GATE-G2`. |
| Playtest build | `p4-74-playtest-3` ([#74](https://github.com/TronkIshere/Luna-Dust/issues/74), [build evidence](evidence/P4_74_PLAYTEST_BUILD.md) §7). The fixes from the owner's play are merged in [#257](https://github.com/TronkIshere/Luna-Dust/issues/257) (PR #264). | Accepted |
| Measurable protocol | [P4 playtest protocol](evidence/P4_PLAYTEST_PROTOCOL.md) ([#73](https://github.com/TronkIshere/Luna-Dust/issues/73)) and `scripts/ci/g1_metrics.py` ([#75](https://github.com/TronkIshere/Luna-Dust/issues/75)) | Accepted |
| Testers | 8 labelled machine sessions ([P4_75](evidence/P4_75_PLAYTEST_SESSIONS.md)) and the owner's play. There were not 30–60 people, under the [owner direction](https://github.com/TronkIshere/Luna-Dust/issues/73#issuecomment-7140713783) for P4 | Accepted under owner direction |
| D-03…D-08 and OQ-37 statuses | All six D-items are confirmed, and OQ-37 is resolved as 4 classes ([#77](https://github.com/TronkIshere/Luna-Dust/issues/77)). | Accepted |
| Change list to P5/P6 planning | [P4 report](evidence/P4_PLAYTEST_REPORT.md) §4. Ranks 2 and 3 are withdrawn (§6). The P5 server must re-verify `approach.initiative` (GDD §3). | Handed over |

**Milestone issues.** #73–#77, #235, #239, #240 and #257 are closed. These are deferred, each with a reason:
- [#237](https://github.com/TronkIshere/Luna-Dust/issues/237): first-run onboarding with new people. Moved to P7 by the owner.
- [#265](https://github.com/TronkIshere/Luna-Dust/issues/265): human G1 metrics, owed before G2.

