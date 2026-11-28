# P8 — Live Operations and Next Canto (Detailed Phase Plan)

> Source: [PHASE_BREAKDOWN.md](../PHASE_BREAKDOWN.md) §4 P8 · Live ops framework: [LIVE_OPERATIONS.md](../../LIVE_OPERATIONS.md) · Issues: [PHASE_ISSUE_INDEX.md](../execution/PHASE_ISSUE_INDEX.md#p8--live-operations-and-next-canto)

## Temporary pause — 2026-11-28

The project owner has temporarily stopped P8 to give the team more time to develop the story and study established games in which community activity directly influences the shared narrative. The research should examine how those games present collective choices, show their consequences and carry the results into later story beats. The aim is to build anticipation between Cantos by giving players a visible part in what happens next.

For Luna-Dust, the design question is which outcomes players can influence through play and which parts of the story the narrative team authors. One example to explore is a faction effort whose outcome changes the state of a region and is reflected in a later Canto. The team would set the possible outcomes up front and review any change to canon. The authority and sign-off process remain open under OQ-39 ([#128](https://github.com/TronkIshere/Luna-Dust/issues/128)).

P8 implementation is paused. The owner will review the research and narrative direction before deciding when to resume. The [phase status table](../PHASE_STATUS.md) records the current state.
> **P8 is an ongoing phase.** The issues below cover the first cycle (8–12 weeks, provisional) plus World Director v2. Each later cycle is re-planned at its start (rolling wave). An autonomous AI director and a dashboard UI remain deferred.

## 1. Overview

| Item | Content |
|------|---------|
| Purpose | Operate, monitor and balance the live game. Grow the World Director. Prepare the next Canto. |
| Objectives | Monitoring/balancing routine. World Director v1. Canonisation authority. First live event (IP-7). Next Canto planning and cadence. Then v2 (community goals, outcomes, automation). |
| Why it exists | C-11 and C-10: a world that keeps moving between Cantos, under team control of canon |
| Expected outcomes | A safe live-event pipeline and a planned next Canto |
| Entry criteria | [#126](https://github.com/TronkIshere/Luna-Dust/issues/126) `P7-GATE-G2` (Canto I live) |
| Exit criteria (first cycle) | First scheduled event run safely. Next Canto planned. Cadence decided. |
| Phase-level acceptance | [#134](https://github.com/TronkIshere/Luna-Dust/issues/134) `P8-GATE-01` (first cycle). Later cycles define their own gates. |
| Definition of Done (first cycle) | IP-7 accepted. Next-cycle plan recorded. |

## 2. Scope

- **In scope:** the items above.
- **Out of scope:** autonomous AI director (deferred). Dashboard UI until operations justify it ([C]). Real blockchain. A/B tests of fairness-critical values (rejected).
- **Deferred:** World Director v2 is in P8, but beyond the first-cycle gate ([#132](https://github.com/TronkIshere/Luna-Dust/issues/132) `P8-LO-02`, [#131](https://github.com/TronkIshere/Luna-Dust/issues/131) `P8-DEC-38`).
- **Constraints:** events are data within approved ranges. Canonical outcomes require a human approval record. Event rewards stay within approved ranges or the budget.
- **Open:** OQ-33, OQ-36, OQ-38, OQ-39.
- **Replanning triggers:** live metrics outside bands → balancing response per the routine. Every cycle start re-plans scope.

## 3. Workstreams

| Workstream | Issues |
|-----------|--------|
| Operations | [#127](https://github.com/TronkIshere/Luna-Dust/issues/127) `P8-OPS-01` |
| Live operations / World Director | [#129](https://github.com/TronkIshere/Luna-Dust/issues/129) `P8-LO-01`, [#132](https://github.com/TronkIshere/Luna-Dust/issues/132) `P8-LO-02` |
| Decisions | [#128](https://github.com/TronkIshere/Luna-Dust/issues/128) `P8-DEC-39`, [#131](https://github.com/TronkIshere/Luna-Dust/issues/131) `P8-DEC-38` |
| Narrative and content pipeline | [#133](https://github.com/TronkIshere/Luna-Dust/issues/133) `P8-NAR-01` |
| Integration | [#130](https://github.com/TronkIshere/Luna-Dust/issues/130) `P8-INT-01`, [#134](https://github.com/TronkIshere/Luna-Dust/issues/134) `P8-GATE-01` |

## 4. Task dependencies

| Task | Hard | Feeds |
|------|------|-------|
| [#127](https://github.com/TronkIshere/Luna-Dust/issues/127) `P8-OPS-01`, [#129](https://github.com/TronkIshere/Luna-Dust/issues/129) `P8-LO-01`, [#133](https://github.com/TronkIshere/Luna-Dust/issues/133) `P8-NAR-01`, [#131](https://github.com/TronkIshere/Luna-Dust/issues/131) `P8-DEC-38` | [#126](https://github.com/TronkIshere/Luna-Dust/issues/126) `P7-GATE-G2` | INT-01 / LO-02 / GATE |
| [#128](https://github.com/TronkIshere/Luna-Dust/issues/128) `P8-DEC-39` | [#7](https://github.com/TronkIshere/Luna-Dust/issues/7) `P0-GATE-01` (can be decided early) | INT-01 |
| [#130](https://github.com/TronkIshere/Luna-Dust/issues/130) `P8-INT-01` | LO-01, OPS-01, DEC-39 | GATE, LO-02 |
| [#132](https://github.com/TronkIshere/Luna-Dust/issues/132) `P8-LO-02` | INT-01, DEC-38 | next cycle |

## 5. Parallel development

OPS-01, LO-01 and NAR-01 start together after G2. DEC-39 and DEC-38 are owner decisions that can be taken in parallel. **Shared:** world-state and event schemas (owned by LO-01). The narrative team works independently on the next Canto.

## 6. Integration checkpoints

| Checkpoint | Upstream | Result | Tests | Failure/recovery |
|-----------|----------|--------|-------|------------------|
| [#130](https://github.com/TronkIshere/Luna-Dust/issues/130) `P8-INT-01` IP-7 First live event | LO-01, OPS-01, DEC-39 | A real event through all lifecycle states in production | Lifecycle audit, reward-range query, canon approval record | Cancel the event (pinned expeditions unaffected), post-mortem |

## 7. Testing strategy

- Lifecycle tests, including cancellation.
- Pinning invariance.
- Audit completeness.
- Dashboard metric coverage.
- Post-event review.
- Deduplicated goal counters (v2).

## 8. Risks

| Risk | P/I | Warning signs | Mitigation | Fallback | Gate |
|------|-----|---------------|-----------|----------|------|
| Event breaks fairness/economy | M/H | Reward anomalies | Approved ranges, pinning, audit | Cancel the event | [#130](https://github.com/TronkIshere/Luna-Dust/issues/130) `P8-INT-01` |
| Canon drift via live events | M/M | Unapproved canonical claims | OQ-39 process | Narrative correction in the next Canto | [#128](https://github.com/TronkIshere/Luna-Dust/issues/128) `P8-DEC-39` |
| Live-ops overload for a small team | H/M | Missed reviews | Light automated rhythm, small events | Reduce cadence | [#127](https://github.com/TronkIshere/Luna-Dust/issues/127) `P8-OPS-01` |

## 9. Deliverables

Dashboards + live-ops routine · World Director v1 (then v2) · OQ-39/38/33/36 decisions · post-event report · next-Canto planning page · next-cycle plan.

## 10. Phase closure (first cycle)

[#134](https://github.com/TronkIshere/Luna-Dust/issues/134) `P8-GATE-01` accepted with IP-7 evidence, the next-Canto plan, the OQ-36 decision and the next-cycle plan. P8 itself continues.
