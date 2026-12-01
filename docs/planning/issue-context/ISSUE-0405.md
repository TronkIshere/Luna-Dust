<!-- issue-context
issue: 405
key: P12-MIN-01
schema: 1
generated: 2026-11-30
-->
# Issue #405 — P12-MIN-01: execution context

> Execution and handoff packet for [#405](https://github.com/TronkIshere/Luna-Dust/issues/405). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 405 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#405](https://github.com/TronkIshere/Luna-Dust/issues/405) |
| Title | [P12-MIN-01] Record the approved 20-mineral catalogue |
| Key | `P12-MIN-01` |
| Phase | P12 — Items, Crafting and Weapons ([plan](../phases/P12_ITEMS_CRAFTING_AND_WEAPONS.md)) |
| Workstream | P12.1 Mineral catalogue and sourcing |
| Type | content |
| Estimate | — (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-30 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** The project owner approved the P12.1 material catalogue and requested starting P12. The catalogue uses the room IDs delivered by P11. Recording the approved design can proceed while PR #404 is reviewed.
- **Expected result:** Publish the reviewed mining and materials specification for Luna Dust.
- **Contribution to the phase:** P12.1 specifies the material input to the Sanctuary forge.

**Included**

- The 20 minerals, sourcing rooms across four dungeons, and their intended forge uses.
- The existing design for co-op allocation, capacity, and keeping materials on valid extraction.

**Excluded**

- Mining, storage, forge and marketplace gameplay implementation.
- Crafting quantities, final recipes, trade eligibility and balance.

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P12:** [Approved mineral catalogue and co-op rules](../phases/P12_ITEMS_CRAFTING_AND_WEAPONS.md).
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
2. Verify readiness on GitHub: `gh issue view 405 --json state,title` and `gh api repos/{owner}/{repo}/issues/405/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/405-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c feature/405-p12-min-01 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. **Team-authored content.** Claude must not create canonical story, characters, dialogue, music or final art. Claude may help with integration, validation tooling or checklists only when the content owner asks.
7. Track delivery against the confirmed budget/plan; run the content validation named in §J.
8. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 405 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
9. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P12-MIN-01] …" --body "Closes #405 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** Approved P12.1 catalogue and rule specification in the phase documentation.
- **Modify (documentation):** none required beyond §M of this document.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0405.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | Publish exactly 20 minerals, each with named dungeon sources and an intended use at the forge. | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 2 | Verify all source room IDs against the P11 candidate and record difficulty or boss requirements. | Linked artifact inspection | The linked artifact (diff, commit, output, report) referenced in the issue | The link exists and the artifact itself shows the claim |
| 3 | Document co-op odd shares, full bags, retries, disconnects and extraction outcomes. | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |

## J. Test and validation strategy

- Content validation (pack/ID/asset validation) in CI where it exists; sign-off by the named creative role.
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** none
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** —
- **Downstream consumers (wait for this issue):** [#406](https://github.com/TronkIshere/Luna-Dust/issues/406) `P12-MIN-02`
- **Readiness at generation:** all hard prerequisites closed — confirm acceptance, then Ready.
- **Independence:** can start now against the current contracts (no hard prerequisites).

## L. Definition of Done

Synchronised from the GitHub issue:


## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** IN REVIEW
- **Started:** 2026-11-30
- **Branch:** `codex/405-p12-min-01`
- **PR:** —
- **Last verified commit:** —
- **Merged commit:** —
- **Work completed:** Published the approved catalogue and co-op allocation rules for review.
- **Files changed:** [P12 Items, Crafting and Weapons](../phases/P12_ITEMS_CRAFTING_AND_WEAPONS.md) and this execution packet.
- **Tests run and results:** Checked 20 minerals, 46 mineral-to-room placements and 26 distinct rooms against the map JSON and Vietnamese room IDs in P11 candidate `6c8bb24`.
- **AC status:** The catalogue, anchor verification and co-op rules are in the P12 phase document. Review and merge are pending.
- **Final interfaces and contracts:** —
- **Known limitations / remaining work:** —
- **Blockers:** none
- **Decisions made during execution:** —
- **Downstream implications:** [#406](https://github.com/TronkIshere/Luna-Dust/issues/406) consumes the catalogue after this PR and the P11 dungeon integration have merged.
- **Next exact action:** Review the catalogue PR. Verify reachable placements and extraction when implementing #406.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; no prerequisite contexts; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| — | — |
