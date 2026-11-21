---
name: Decision
about: An architecture decision (ADR) or owner-only decision to record
title: "[<KEY>] <summary>"
labels: [type:decision]
---

<!-- Structure mirrors the existing backlog issues. Workflow: docs/planning/execution/GITHUB_WORKFLOW.md. Add exactly one phase:P* label and the phase milestone. For an ADR use the type:architecture label instead of type:decision. Close only when the decision owner records the decision. -->

**Key:** `<KEY>` · **Phase:** <P#> — <phase name> · **Workstream:** <workstream> · **Type:** <decision | architecture> · **Estimate:** <S/M/L> — provisional until team capacity (OQ-32) is confirmed
**Phase plan:** `docs/planning/phases/<PHASE_PLAN>.md` · **Dependency graph:** `docs/planning/execution/ISSUE_DEPENDENCY_GRAPH.md`

## Execution context
- **Context document:** `docs/planning/issue-context/ISSUE-<NNNN>.md` — create it with `python scripts/planning/issue_context.py generate <N>` after opening this issue. It is the execution and handoff packet: prerequisite outputs, contracts, files, AC verification, tests and the maintained handoff state (§M).
- **Start a session with:** `docs/planning/execution/CLAUDE_SESSION_STARTUP.md`.
- **Keep it current:** update §M when work starts, at milestones and before closing (`docs/planning/execution/ISSUE_CONTEXT_WORKFLOW.md`).

## Context
<The open question, its ID (ADR-xx / OQ-xx / D-xx) and what it blocks.>

## Objective
<The decision to record, its options and the evidence each needs.>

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
- Claude may draft the decision record but never records an approval. The issue closes only when the decision owner records the decision in ARCHITECTURE_DECISIONS_TO_RESOLVE.md or OPEN_QUESTIONS_AND_DECISIONS.md.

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
- [ ] Decision recorded by the decision owner (link)
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-<NNNN>.md`

## Dependencies
- **Blocked by:** —
- **Blocks:** —
- **Can run in parallel with:** —
- **Integration checkpoint:** —
- Native GitHub "blocked by" relationships mirror the hard, decision, integration and gate dependencies above. Soft dependencies are recorded only in this body.

## Branch and PR
- Branch: decision and ADR work uses `docs/<issue-number>-<issue-key-lowercase>`. Create it **only when work starts** and every hard prerequisite is accepted.
- PR: target `master` (or the integration branch named in the integration issue). Include `Closes #<this issue>`, fill the PR template, CI green, review under GITHUB_WORKFLOW §5.1, and the owner's explicit merge authorization. Never merge incomplete work to unblock another issue.
- Workflow: `docs/planning/execution/GITHUB_WORKFLOW.md`.
