---
name: Experiment
about: A time-boxed experiment or technical spike that produces a measured report
title: "[<KEY>] <summary>"
labels: [type:experiment]
---

<!-- Structure mirrors the existing backlog issues. Workflow: docs/planning/execution/GITHUB_WORKFLOW.md. Add exactly one phase:P* label and the phase milestone. Experiment prototype code lives only on its research/ branch, which is kept until the phase gate (GITHUB_WORKFLOW.md §6.4). -->

**Key:** `<KEY>` · **Phase:** <P#> — <phase name> · **Workstream:** <workstream> · **Type:** experiment · **Estimate:** <S/M/L> — provisional until team capacity (OQ-32) is confirmed
**Phase plan:** `docs/planning/phases/<PHASE_PLAN>.md` · **Dependency graph:** `docs/planning/execution/ISSUE_DEPENDENCY_GRAPH.md`

## Execution context
- **Context document:** `docs/planning/issue-context/ISSUE-<NNNN>.md` — create it with `python scripts/planning/issue_context.py generate <N>` after opening this issue. It is the execution and handoff packet: prerequisite outputs, contracts, files, AC verification, tests and the maintained handoff state (§M).
- **Start a session with:** `docs/planning/execution/CLAUDE_SESSION_STARTUP.md`.
- **Keep it current:** update §M when work starts, at milestones and before closing (`docs/planning/execution/ISSUE_CONTEXT_WORKFLOW.md`).

## Context
<The question the experiment answers and why it matters; the hypothesis.>

## Objective
<What will be measured, against which criteria fixed in advance, and the time box.>

## Scope
**Included**
- 

**Excluded**
- 

**Boundary:** do not expand beyond this scope or the phase scope. Raise a new issue for discovered work.

## Prerequisites
- <#N `KEY` — what it must deliver first, or "None">

## Implementation guidance
- Do not implement details that depend on unresolved ADRs. Check `docs/planning/ARCHITECTURE_DECISIONS_TO_RESOLVE.md` for current decision status.
- Reference code follows the licence policy in CONTRIBUTING.md §6 (copyleft = study only).

## Deliverables
- 

## Acceptance Criteria
- [ ] 

## Definition of Done
- [ ] All Acceptance Criteria above are checked, each with linked evidence (PR, test output, report or comment)
- [ ] Required tests and checks ran and passed (CI link), where applicable
- [ ] Deliverables exist at the stated locations
- [ ] Reviewed under GITHUB_WORKFLOW §5.1: an approving review by a qualified independent reviewer, or, only when none is available, a linked solo-review exception comment by the owner
- [ ] Documentation updated: <documents>
- [ ] Integration requirements satisfied (see Dependencies → Integration checkpoint)
- [ ] Issues listed under **Blocks** are notified with a comment when this issue is accepted
- [ ] Experiment report complete with measured results
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-<NNNN>.md`

## Dependencies
- **Blocked by:** —
- **Blocks:** —
- **Can run in parallel with:** —
- **Integration checkpoint:** —
- Native GitHub "blocked by" relationships mirror the hard, decision, integration and gate dependencies above. Soft dependencies are recorded only in this body.

## Branch and PR
- Branch: experiment work uses `research/<issue-number>-<issue-key-lowercase>`. Create it **only when work starts** and every hard prerequisite is accepted.
- PR: target `master` (or the integration branch named in the integration issue). Include `Closes #<this issue>`, fill the PR template, CI green, review under GITHUB_WORKFLOW §5.1, and the owner's explicit merge authorization. Never merge incomplete work to unblock another issue.
- Workflow: `docs/planning/execution/GITHUB_WORKFLOW.md`.
