<!-- issue-context
issue: 409
key: P12-FORGE-01
schema: 1
generated: 2026-11-30
-->
# Issue #409 — P12-FORGE-01: execution context

> Execution and handoff packet for [#409](https://github.com/TronkIshere/Luna-Dust/issues/409). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 409 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#409](https://github.com/TronkIshere/Luna-Dust/issues/409) |
| Title | [P12-FORGE-01] Design Sanctuary forge recipes and item variants |
| Key | `P12-FORGE-01` |
| Phase | P12 — Items, Crafting and Weapons ([plan](../phases/P12_2_SANCTUARY_FORGE.md)) |
| Workstream | P12.2 Forge and item variants |
| Type | content |
| Estimate | — (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-30 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** The project owner requested a concrete design for the Sanctuary forge using the approved P12.1 catalogue of 20 minerals.
- **Expected result:** Specify a 32-recipe first implementation for the milestone and a further 16 recipes for review. Record the ingredient quantities, outputs, Gold fees, unlocks and equipment trade-offs.
- **Contribution to the phase:** Specifies the forge before runtime implementation.

**Included**

- Recipe trees drawing from the 20 P12.1 minerals, including their route and difficulty gates.
- Flow at the Forge, unlocks, materials storage and testable balance targets.
- A first-batch design for the active Canto I classes, including Priestess.

**Excluded**

- Implementing runtime crafting or changing current rewards.
- Approving trade eligibility, salvage returns, wallet features or final combat attributes.

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P12:** [Forge design and catalogue](../phases/P12_2_SANCTUARY_FORGE.md).
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.

## D. Prerequisites and upstream context

**Direct hard prerequisites:** none. The issue is subject only to its phase entry criteria.

## E. Current technical state

Snapshot at generation (2026-11-30); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** existing top-level code/config directories: `game/`, `server/`, `content/`, `contracts/`, `tools/`, `.github/`
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.

## F. Architecture and contracts

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 409 --json state,title` and `gh api repos/{owner}/{repo}/issues/409/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/409-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c feature/409-p12-forge-01 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. **Team-authored content.** Claude must not create canonical story, characters, dialogue, music or final art. Claude may help with integration, validation tooling or checklists only when the content owner asks.
7. Track delivery against the confirmed budget/plan; run the content validation named in §J.
8. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 409 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
9. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P12-FORGE-01] …" --body "Closes #409 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** P12.2 Sanctuary forge design and recipe catalogue.
- **Modify (documentation):** none required beyond §M of this document.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0409.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | Publish 48 concrete recipes, identify the 32 milestone recipes, and show use of all 20 minerals in that first batch. | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 2 | Give each recipe an ingredient list with quantities, output and yield, unlock, Gold fee and gameplay purpose. | Linked artifact inspection | The linked artifact (diff, commit, output, report) referenced in the issue | The link exists and the artifact itself shows the claim |
| 3 | Verify the core recipe tree has no dependency on the 16 expansion recipes and no cycles or orphan intermediates. | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 4 | Demonstrate the cost of one basic and one Rare item at current expedition yields and record issues for design review. | Deliberate failure demonstration | CI or local run link showing the failure, then the passing run after revert | The failure occurs for the stated reason and disappears after the revert |

## J. Test and validation strategy

- Content validation (pack/ID/asset validation) in CI where it exists; sign-off by the named creative role.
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


## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** IN REVIEW
- **Started:** 2026-11-30
- **Branch:** `codex/409-p12-forge-01` on catalogue PR #407
- **PR:** —
- **Last verified commit:** —
- **Merged commit:** —
- **Work completed:** Designed 48 recipes, covering the 32 core recipes and the 16 expansion recipes. Documented Gold fees, unlocks, outcomes, trade-offs, forging flow and playtest questions.
- **Files changed:** —
- **Tests run and results:** Verified recipe counts, all 20 minerals in the core, ingredient references, unlock inheritance, no cycles and no unused intermediates. Recomputed the two cost examples from raw ingredients.
- **AC status:** The design and static checks are ready for owner review. Gameplay balance measurements are pending implementation.
- **Final interfaces and contracts:** —
- **Known limitations / remaining work:** Prices and effects are provisional until the design is approved and playtested. The draft contains documentation only.
- **Blockers:** none
- **Decisions made during execution:** —
- **Downstream implications:** —
- **Next exact action:** Review the open design questions and decide the first implementation batch.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; no prerequisite contexts; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| — | — |
