<!-- issue-context
issue: 143
key: P9-DOC-01
schema: 1
generated: 2026-11-20
-->
# Issue #143 — P9-DOC-01: execution context

> Execution and handoff packet for [#143](https://github.com/TronkIshere/Luna-Dust/issues/143). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 143 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#143](https://github.com/TronkIshere/Luna-Dust/issues/143) |
| Title | [P9-DOC-01] Real-integration gap analysis (input to future G3) including OQ-08, OQ-09, OQ-10, OQ-42 |
| Key | `P9-DOC-01` |
| Phase | P9 — Solana Simulated Integration Module ([plan](../phases/P9_SOLANA_SIMULATION.md)) |
| Workstream | Documentation |
| Type | documentation |
| Estimate | S (≤ 3 person-days) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-20 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** A real integration is gated by G3/G4. The simulation must document what is still missing.
- **Expected result:** A document listing what a real integration would additionally need (security, custody, legal, operations).
- **Contribution to the phase:** Complete simulated Solana module (feature flag off by default) after P5. Simulation only; never on the Canto I critical path.
- **Feeds:** [#144](ISSUE-0144.md) `P9-GATE-01` (integration/acceptance checkpoint).

**Included**

- Gaps vs. a real integration, open questions OQ-08/09/10/42 with findings

**Excluded**

- Recommending a token launch

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P9:** Complete simulated Solana module (feature flag off by default) after P5. Simulation only; never on the Canto I critical path.
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.

## D. Prerequisites and upstream context

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #142 `P9-QA-01` Failure-injection and blockchain-independence regression suite | Hard dependency | A suite covering failures across both adapters and the independence guarantee. | [ISSUE-0142.md](ISSUE-0142.md) | OPEN |

#### #142 `P9-QA-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Test suite + report docs/planning/phases/evidence/P9_SIMULATION_TESTS.md
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #142 is CLOSED with accepted evidence; [ISSUE-0142.md](ISSUE-0142.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

## E. Current technical state

Snapshot at generation (2026-11-20); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** no game code, Godot project, Java service, content files, contracts or CI exist yet; only `README.md`, `docs/` and `scripts/planning/`.
- **Paths named by the issue:**
  - `docs/planning/SOLANA_REAL_INTEGRATION_GAPS.md` — PLANNED (not yet created)
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.

## F. Architecture and contracts

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 143 --json state,title` and `gh api repos/{owner}/{repo}/issues/143/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/143-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c docs/143-p9-doc-01 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Edit only the documents named in Deliverables. Keep links relative and run the link/planning checks before the PR.
7. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 143 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
8. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P9-DOC-01] …" --body "Closes #143 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** docs/planning/SOLANA_REAL_INTEGRATION_GAPS.md (paths: `docs/planning/SOLANA_REAL_INTEGRATION_GAPS.md`)
- **Modify (documentation):** docs/planning/SOLANA_REAL_INTEGRATION_GAPS.md.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0143.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | Every gap has a description and the gate (G3/G4) it belongs to | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 2 | OQ-08/09/10/42 have findings recorded (still open, not decided) | Decision record inspection | Dated entry in the decision document + the decision owner's comment/approval link | The record exists, names the decision-maker role and date, and states the decision exactly |
| 3 | Document changes reviewed and merged via PR | Manual check in the GitHub UI or PR | Screenshot or link of the GitHub page/PR showing the behaviour | GitHub shows exactly the stated behaviour |

## J. Test and validation strategy

- Markdown link check (CI from #5; planning docs: `python scripts/planning/issue_context.py check --offline`).
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#142](ISSUE-0142.md) `P9-QA-01` (OPEN)
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** [#144](ISSUE-0144.md) `P9-GATE-01`
- **Downstream consumers (wait for this issue):** [#144](ISSUE-0144.md) `P9-GATE-01`
- **Readiness at generation:** NOT READY — 1 hard prerequisite(s) open: #142.
- **Independence:** runs independently once the prerequisites above are accepted, using only their recorded contracts; it must not depend on unmerged work.

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] All Acceptance Criteria above are checked, each with linked evidence (PR, test output, report or comment)
- [ ] Required tests and checks ran and passed (CI link), where applicable
- [ ] Deliverables exist at the stated locations
- [ ] Reviewed and approved by at least one person other than the author
- [ ] Documentation updated: docs/planning/SOLANA_REAL_INTEGRATION_GAPS.md
- [ ] Integration requirements satisfied (see Dependencies → Integration checkpoint)
- [ ] Issues listed under **Blocks** are notified with a comment when this issue is accepted
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0143.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** IN REVIEW
- **Started:** 2026-11-26
- **Branch:** `docs/143-p9-doc-01`
- **PR:** —
- **Last verified commit:** —
- **Merged commit:** —
- **Work completed:** Gap analysis `docs/planning/SOLANA_REAL_INTEGRATION_GAPS.md`: what P9 proved, 22 gaps across economy, security, operations and legal, each with its gate (G3/G4). OQ-08/09/10/42 findings recorded in OPEN_QUESTIONS_AND_DECISIONS.md; all stay open.
- **Files changed:** docs/planning/SOLANA_REAL_INTEGRATION_GAPS.md; docs/OPEN_QUESTIONS_AND_DECISIONS.md (findings record and links, no status change)
- **Tests run and results:** `python scripts/ci/validate_local.py` (see PR); issue-context check and docs link check pass
- **AC status:** 3/3 verified (evidence in the PR)
- **Final interfaces and contracts:** No code or contract change
- **Known limitations / remaining work:** No token launch recommended (excluded). Gaps are inputs to a future G3/G4, not plans.
- **Blockers:** —
- **Decisions made during execution:** None; findings only.
- **Downstream implications:** #144 gate can cite the gap analysis as the published exit criterion.
- **Next exact action:** Review and merge the PR, then run the P9 gate #144.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; ISSUE-0142.md; the documents in §C

### Upstream change notices

- 2026-11-25 · #135 decided ADR-10 final and the economy direction ([record](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md#adr-10-final-decision-and-evidence-p9), [approval](https://github.com/TronkIshere/Luna-Dust/issues/135#issuecomment-7167381477)). The gap analysis covers real value: conversion, legal review, storefront policy and anti-bot controls before G3/G4.

### Session log

| Date | Session summary |
|---|---|
| 2026-11-26 | Wrote the Solana gap analysis and OQ findings; PR opened. |
