# P0 — Alignment and Environment (Detailed Phase Plan)

> Source: [PHASE_BREAKDOWN.md](../PHASE_BREAKDOWN.md) §4 P0 · Status: [PHASE_STATUS.md](../PHASE_STATUS.md) · Issues: [PHASE_ISSUE_INDEX.md](../execution/PHASE_ISSUE_INDEX.md#p0--alignment-and-environment) · Workflow: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md)
> Plan approved by the Project Owner on 2026-11-21 ([record](https://github.com/TronkIshere/Luna-Dust/issues/7#issuecomment-7049041263)). **P0 is DONE** (2026-11-21, [#7](https://github.com/TronkIshere/Luna-Dust/issues/7) `P0-GATE-01`; closure note in §10). OQ-32 is resolved (#1); the three-person re-plan is in PHASE_BREAKDOWN §8.

## 1. Overview

| Item | Content |
|------|---------|
| Purpose | Start P1 with known capacity, assigned research owners, a published planning baseline and working environments |
| Objectives | Resolve OQ-32. Publish the baseline (incl. C-13). Conventions, environment, CI. P1 assignments and time-box. |
| Why it exists | Research must be sized to the real team. Issues reference docs that are not yet committed. Every researcher needs Godot, Java, PostgreSQL and a local Solana validator. |
| Expected outcomes | A team that can begin P1 on day one with no environment blockers |
| Entry criteria | Owner approval of the phase breakdown and of this plan |
| Exit criteria | OQ-32 answered. Baseline published. Environments verified on every machine. Local validation (GITHUB_WORKFLOW §5.2) passes every step on master, including the Godot export; hosted CI is deferred (Project Owner, 2026-11-21). All P1 work has owners. |
| Phase-level acceptance | [#7](https://github.com/TronkIshere/Luna-Dust/issues/7) `P0-GATE-01` passes with evidence for each exit criterion |
| Definition of Done | All P0 issues closed with evidence, [#7](https://github.com/TronkIshere/Luna-Dust/issues/7) `P0-GATE-01` accepted, PHASE_STATUS shows P0 DONE |

## 2. Scope

- **In scope:** capacity decision, publishing the docs baseline, CONTRIBUTING/templates/licence policy, environment guide, CI skeleton, P1 assignment.
- **Out of scope:** any architecture decision (P1). Any gameplay, backend or Solana code beyond empty scaffolding for CI and environment checks.
- **Deferred (provisional until their evidence points):** D-31 pack conventions (E-16), D-33 modifier vocabulary (P2), OQ-40 online-only Canto I (P5), D-34 Canto I envelope (P6 entry).
- **Assumptions:** PA-3 team shape until OQ-32 is answered. GitHub Free private repository (no branch protection, see GITHUB_WORKFLOW).
- **Constraints:** no invented team members. No real-money or network Solana configuration.
- **Decisions that must remain open:** ADR-01…ADR-12.
- **Replanning triggers:** OQ-32 shows < 3 FTE or no Java/Godot capability → re-plan P1 time-box and phase estimates. The owner does not authorise publishing the baseline → issues must embed needed context, and P0-DOC-01 stays open.

## 3. Workstreams

| Workstream | Objective | Issues | Deliverables | Contracts | Integration requirement |
|-----------|-----------|--------|--------------|-----------|------------------------|
| Decisions | Confirm capacity | [#1](https://github.com/TronkIshere/Luna-Dust/issues/1) `P0-DEC-01` | Capacity statement | — | Feeds [#6](https://github.com/TronkIshere/Luna-Dust/issues/6) `P0-PLN-01` |
| Documentation | Publish baseline | [#2](https://github.com/TronkIshere/Luna-Dust/issues/2) `P0-DOC-01` | Merged docs PR | — | Links resolve on GitHub |
| Infrastructure and tooling | Conventions, environment, CI | [#3](https://github.com/TronkIshere/Luna-Dust/issues/3) `P0-ENV-01`, [#4](https://github.com/TronkIshere/Luna-Dust/issues/4) `P0-ENV-02`, [#5](https://github.com/TronkIshere/Luna-Dust/issues/5) `P0-ENV-03` | CONTRIBUTING, templates, env guide, CI | GITHUB_WORKFLOW.md | CI runs on the published baseline |
| Planning | P1 owners and time-box | [#6](https://github.com/TronkIshere/Luna-Dust/issues/6) `P0-PLN-01` | Assignment table in the P1 plan | — | Capacity check against OQ-32 |

## 4. Task dependencies

| Task | Hard prerequisites | Soft / recommended | Feeds |
|------|-------------------|-------------------|-------|
| [#1](https://github.com/TronkIshere/Luna-Dust/issues/1) `P0-DEC-01` | — (owner decision) | — | [#6](https://github.com/TronkIshere/Luna-Dust/issues/6) `P0-PLN-01`, [#7](https://github.com/TronkIshere/Luna-Dust/issues/7) `P0-GATE-01` |
| [#2](https://github.com/TronkIshere/Luna-Dust/issues/2) `P0-DOC-01` | — (needs owner authorisation) | — | [#7](https://github.com/TronkIshere/Luna-Dust/issues/7) `P0-GATE-01` |
| [#3](https://github.com/TronkIshere/Luna-Dust/issues/3) `P0-ENV-01` | — | — | [#5](https://github.com/TronkIshere/Luna-Dust/issues/5) `P0-ENV-03` |
| [#4](https://github.com/TronkIshere/Luna-Dust/issues/4) `P0-ENV-02` | — | [#1](https://github.com/TronkIshere/Luna-Dust/issues/1) `P0-DEC-01` (to know whose machines to verify) | [#7](https://github.com/TronkIshere/Luna-Dust/issues/7) `P0-GATE-01` |
| [#5](https://github.com/TronkIshere/Luna-Dust/issues/5) `P0-ENV-03` | [#3](https://github.com/TronkIshere/Luna-Dust/issues/3) `P0-ENV-01` (workflow conventions) | — | [#7](https://github.com/TronkIshere/Luna-Dust/issues/7) `P0-GATE-01` |
| [#6](https://github.com/TronkIshere/Luna-Dust/issues/6) `P0-PLN-01` | [#1](https://github.com/TronkIshere/Luna-Dust/issues/1) `P0-DEC-01` | — | [#7](https://github.com/TronkIshere/Luna-Dust/issues/7) `P0-GATE-01`, all P1 issues |

## 5. Parallel development

- **Group A (start together):** [#1](https://github.com/TronkIshere/Luna-Dust/issues/1) `P0-DEC-01`, [#2](https://github.com/TronkIshere/Luna-Dust/issues/2) `P0-DOC-01`, [#3](https://github.com/TronkIshere/Luna-Dust/issues/3) `P0-ENV-01`, [#4](https://github.com/TronkIshere/Luna-Dust/issues/4) `P0-ENV-02`. No shared files except README.md (P0-DOC-01 only).
- **Group B:** [#5](https://github.com/TronkIshere/Luna-Dust/issues/5) `P0-ENV-03` after ENV-01. [#6](https://github.com/TronkIshere/Luna-Dust/issues/6) `P0-PLN-01` after DEC-01.
- **Coordination:** `.github/` is owned by ENV-01 (templates) and ENV-03 (workflows). Separate subfolders, no concurrent edits of the same file.
- **Checkpoint:** [#7](https://github.com/TronkIshere/Luna-Dust/issues/7) `P0-GATE-01`.

## 6. Integration checkpoints

| Checkpoint | Upstream | Integrated result | Checks | Failure/recovery |
|-----------|----------|-------------------|--------|------------------|
| P0 readiness ([#7](https://github.com/TronkIshere/Luna-Dust/issues/7) `P0-GATE-01`) | all P0 issues | Team can start P1 | Local validation passes on the published baseline (AM-1). Environment checklist complete for every machine. | Any machine failing → fix within P0. Baseline not authorised → gate stays open. |

## 7. Testing strategy

- Validation self-test: a broken link fails the local validation (ENV-03).
- Environment verification checklist per machine and OS (ENV-02).
- No product tests in P0.

## 8. Risks

| Risk | P/I | Warning signs | Mitigation | Fallback | Gate |
|------|-----|---------------|-----------|----------|------|
| Capacity unknown or smaller than assumed | M/H | OQ-32 unanswered after 1 week | Escalate to the owner | Re-plan P1 time-box | [#1](https://github.com/TronkIshere/Luna-Dust/issues/1) `P0-DEC-01` |
| Planning baseline not published | M/M | No authorisation | Explain the impact (unreadable links in issues) | Embed key context in issue comments | [#2](https://github.com/TronkIshere/Luna-Dust/issues/2) `P0-DOC-01` |
| Local validator or tools fail on Windows | M/L | ENV-02 failures | WSL/Docker alternatives documented | Run Solana spikes on Linux machines only | [#4](https://github.com/TronkIshere/Luna-Dust/issues/4) `P0-ENV-02` |

## 9. Deliverables

Capacity statement · published baseline · CONTRIBUTING.md · issue/PR templates · DEVELOPMENT_ENVIRONMENT.md · docker-compose (dev) · local validation command (hosted CI workflow kept for manual runs only) · P1 assignment table.

## 10. Phase closure

[#7](https://github.com/TronkIshere/Luna-Dust/issues/7) `P0-GATE-01` accepted with links to: OQ-32 record, merged baseline PR, environment checklist, a passing local validation run on master (output linked), and the P1 assignment table. Closing every P0 issue is not sufficient without this evidence.

### 10.1 Closure note (2026-11-21)

Verified against the exit criteria (§1) by Claude in an AI-assisted gate review, under the GITHUB_WORKFLOW §5.1 P0-closure arrangement. This is not a human review.

| Exit criterion | Evidence | Result |
|---|---|---|
| OQ-32 answered | [OPEN_QUESTIONS §3.1](../../OPEN_QUESTIONS_AND_DECISIONS.md#31-oq-32-decision-record), merged `c069ea6` ([#149](https://github.com/TronkIshere/Luna-Dust/pull/149)); [#1](https://github.com/TronkIshere/Luna-Dust/issues/1) closed | PASS |
| Baseline published, C-13 recorded | Baseline commit `08582e5`; C-13 in [OPEN_QUESTIONS §1](../../OPEN_QUESTIONS_AND_DECISIONS.md#1-confirmed-directions); evidence and decisions `f2ee4d6` ([#150](https://github.com/TronkIshere/Luna-Dust/pull/150)); [#2](https://github.com/TronkIshere/Luna-Dust/issues/2) closed | PASS |
| Repository conventions | CONTRIBUTING.md, issue and PR templates, `0ceb21c` ([#146](https://github.com/TronkIshere/Luna-Dust/pull/146)); [#3](https://github.com/TronkIshere/Luna-Dust/issues/3) closed. Review policy `be639d8` ([#152](https://github.com/TronkIshere/Luna-Dust/pull/152)); [#151](https://github.com/TronkIshere/Luna-Dust/issues/151) closed | PASS |
| Environments verified on every machine | Register: AM-1 only. [DEVELOPMENT_ENVIRONMENT §5.3](../../DEVELOPMENT_ENVIRONMENT.md#53-entries): G1–G3, J1–J4, D1–D6, S1–S7 and §4.5 PASS; merged `6ca958b` ([#147](https://github.com/TronkIshere/Luna-Dust/pull/147), [review](https://github.com/TronkIshere/Luna-Dust/pull/147#issuecomment-7060020115)) | PASS |
| Local validation passes every step on master, including the Godot export; hosted CI deferred | `python scripts/ci/validate_local.py` (no `--defer-godot`) on `master` at `6ca958b`: 5/5 PASS, exit 0 ([output](https://github.com/TronkIshere/Luna-Dust/issues/7#issuecomment-7060034589)). Hosted CI not run. Merged `80a574b` ([#153](https://github.com/TronkIshere/Luna-Dust/pull/153)); [#5](https://github.com/TronkIshere/Luna-Dust/issues/5) closed | PASS |
| All P1 work has owners | [P1 plan §3](P1_RESEARCH_AND_TECHNICAL_SPIKES.md#3-workstreams) assignment table, capacity check and 15-week time-box, merged `77105c3` ([#154](https://github.com/TronkIshere/Luna-Dust/pull/154)); [#6](https://github.com/TronkIshere/Luna-Dust/issues/6) closed | PASS |

**Recorded deviations:**
- Reviews used the temporary AI-assisted arrangement (GITHUB_WORKFLOW §5.1).
- The Godot export deferral (§5.2) was used for PRs #153 and #154 only. It ends here: Godot is installed on AM-1, and the gate run above used no deferral.
- The #7 branch was created before its prerequisites closed (ISSUE-0007 §M).
