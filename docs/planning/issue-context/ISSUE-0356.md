<!-- issue-context
issue: 356
key: P6-TOOLS-01
schema: 1
generated: 2026-11-27
-->
# Issue #356 — P6-TOOLS-01: execution context

> Execution and handoff packet for [#356](https://github.com/TronkIshere/Luna-Dust/issues/356). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 356 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#356](https://github.com/TronkIshere/Luna-Dust/issues/356) |
| Title | [P6-TOOLS-01] Scope issue-context checks to the selected dependency graph |
| Key | `P6-TOOLS-01` |
| Phase | P6 — Canto I Production ([plan](../phases/P6_CANTO_I_PRODUCTION.md)) |
| Workstream | Repository tooling |
| Type | bug |
| Estimate | — (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-27 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** `issue_context.py check --issue 343` applies presence and cycle checks to unrelated issues. The reported missing contexts are #197, #209, #231, and #340. These remain repository-wide context debt and this issue makes no claims about their historical acceptance.
- **Expected result:** Scope the single-issue check to the selected document and its reachable native prerequisite graph. Keep the full audit and all merge requirements in force.
- **Contribution to the phase:** Produce the ≈1-hour Canto I on validated pack conventions plus the World Director foundation. The team owns all canonical content. Pre-production after G1 + D-34; pack-dependent work after #102.

**Included**

- Single-issue context validation, dependency traversal and regression coverage.
- Record the observed context debt for a later cleanup.

**Excluded**

- Closing or backfilling the four historical issues.
- Changes to acceptance, review, validation, or merge policy.

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P6:** Produce the ≈1-hour Canto I on validated pack conventions plus the World Director foundation. The team owns all canonical content. Pre-production after G1 + D-34; pack-dependent work after #102.
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.

## D. Prerequisites and upstream context

**Direct hard prerequisites:** none. The issue is subject only to its phase entry criteria.

## E. Current technical state

Snapshot at generation (2026-11-27); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** existing top-level code/config directories: `game/`, `server/`, `content/`, `contracts/`, `tools/`, `.github/`
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.

## F. Architecture and contracts

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.
- Canonical content is authored and approved by the team (C-12, D-32).
- Released content IDs are never deleted or reused; saves are never invalidated.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 356 --json state,title` and `gh api repos/{owner}/{repo}/issues/356/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/356-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c feature/356-p6-tools-01 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 356 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
7. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P6-TOOLS-01] …" --body "Closes #356 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** —
- **Modify (documentation):** none required beyond §M of this document.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0356.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | The selected context, GitHub lookup, acceptance criteria, direct dependencies and reachable dependency graph are validated. | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 2 | Missing selected contexts, missing dependencies on the selected graph, reachable cycles and failed GitHub lookups return a nonzero exit. | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 3 | A repository-wide check still detects missing and orphaned contexts, invalid references and cycles anywhere in the repository. | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |

## J. Test and validation strategy

- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** none
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** —
- **Downstream consumers (wait for this issue):** none
- **Readiness at generation:** all hard prerequisites closed — confirm acceptance, then Ready.
- **Independence:** can start now against the current contracts (no hard prerequisites).

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] Regression and repository validation evidence are recorded against the tested SHA.
- [ ] Required review and authorized squash merge are recorded.
- [ ] The merged commit is verified and §M is finalized.

## M. Execution and handoff state

- **Status:** DONE
- **Started:** 2026-11-27
- **Branch:** `fix/356-issue-context-check-scope`
- **PR:** [#357](https://github.com/TronkIshere/Luna-Dust/pull/357)
- **Last verified commit:** `2159c65e6203fa27918ac328bff06fc113c73a09` (master after squash merge).
- **Merged commit:** `2159c65e6203fa27918ac328bff06fc113c73a09`
- **Work completed:** Applied the checkpoint patch and retained native traversal from a selected issue so upstream missing dependencies and reachable cycles remain errors. Full checks still visit all contexts and graph components.
- **Files changed:** Context checker, regression tests, this context and its index row.
- **Tests run and results:** Eight focused tests passed. Reachable cycles and missing transitive prerequisites failed as expected with the earlier checkpoint patch. The live check for #356 reported zero errors on the reviewed head. The mandatory local suite passed 12/12 on the PR head and again on merged master, including Windows and Linux export and three online staging expeditions. Master took 268.4 s. [Review and evidence](https://github.com/TronkIshere/Luna-Dust/pull/357#issuecomment-7217659942)
- **AC status:** Focused regression covers targeted scope, missing context, invalid dependencies, reachable and unrelated cycles, GitHub lookup failures and full audit behavior.
- **Final interfaces and contracts:** `check --issue N` validates the selected issue and traverses its native dependency graph. `check` keeps the full repository audit. Both commands retain nonzero exits on errors.
- **Known limitations:** Context files for #197, #209, #231 and #340 are absent at the verified starting master. Full online audit should continue reporting them until the repository records their contexts and any real evidence. This issue records the debt and does not infer those issues accepted.
- **Decisions made during execution:** Nguyễn Hữu Trọng's 2026-11-27 18:33–18:45 ICT directive, relayed in the campaign session, authorized the delegated review and squash merge for #357. [Authorization, AI-assisted review and checklist](https://github.com/TronkIshere/Luna-Dust/pull/357#issuecomment-7217659942)
- **Downstream implications:** After this maintenance PR is merged and verified on master, reconcile #352 and run `check --issue 343` against GitHub and the mandatory full validation at the resulting head.
- **Next exact action:** Reconcile #352 against the verified master and apply the scoped #343 check and full validation to its exact head.

### Session log

| Date | Session summary |
|---|---|
| 2026-11-27 | Reproduced the earlier patch's missed reachable cycle and missing prerequisite, retained targeted graph traversal, and ran the eight regressions. |
