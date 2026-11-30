<!-- issue-context
issue: 397
key: P10-QB-04
schema: 1
generated: 2026-11-30
-->
# Issue #397 — P10-QB-04: execution context

> Execution and handoff packet for [#397](https://github.com/TronkIshere/Luna-Dust/issues/397). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 397 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#397](https://github.com/TronkIshere/Luna-Dust/issues/397) |
| Title | [P10-QB-04] 10.4 — Hand off Quest Board contracts to expeditions |
| Key | `P10-QB-04` |
| Phase | P10 — ? ([plan](../phases/)) |
| Workstream | — |
| Type | implementation |
| Estimate | — (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-30 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** Carry a hosted paper into the normal solo or co-op expedition flow.
- **Expected result:** A player can select a contract in the Hall, prepare an eligible roster and embark.
- **Contribution to the phase:** Verifies the P10 player journey with launched clients and an authoritative backend.

**Included**

- (see issue)

**Excluded**

- (see issue)

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P10:** Use the public or party board rules and the existing co-op expedition authority.
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.

## D. Prerequisites and upstream context

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #394 `P10-QB-01` 10.1 — Build the Guild Hall Quest Board | Hard dependency |  | [ISSUE-0394.md](ISSUE-0394.md) | CLOSED |
| #396 `P10-QB-03` 10.3 — Register for events and reserve party seats | Hard dependency |  | [ISSUE-0396.md](ISSUE-0396.md) | CLOSED |

#### #394 `P10-QB-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** (see issue)
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #394 is CLOSED with accepted evidence; [ISSUE-0394.md](ISSUE-0394.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #396 `P10-QB-03`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** (see issue)
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #396 is CLOSED with accepted evidence; [ISSUE-0396.md](ISSUE-0396.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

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
2. Verify readiness on GitHub: `gh issue view 397 --json state,title` and `gh api repos/{owner}/{repo}/issues/397/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/397-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c feature/397-p10-qb-04 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Confirm the contracts in §F exist on `master` and match what this issue needs (`contracts/`, content schemas, APIs). If one is missing or contradicts §D, stop and record it (change note or new issue) instead of inventing it.
7. Implement only the **Included** scope (§B). Out-of-scope discoveries become new issues.
8. Write the tests named in §I/§J with the code; run them locally, then in CI.
9. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 397 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
10. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P10-QB-04] …" --body "Closes #397 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** —
- **Modify (documentation):** none required beyond §M of this document.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0397.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | Two exported online clients enter the Guild Hall, open a valid paper, form a party via the recruitment flow, prepare eligible characters and start the same co-op expedition. | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 2 | A solo player can prepare and embark an eligible contract through the board. Existing offline or solo entry points still pass their expected smoke checks. | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 3 | Two independent parties using the same contract receive distinct expedition IDs, independent progress and settlements belonging to the proper party. | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 4 | Invalid roster, closed contract, changed party and non-leader embark produce clear outcomes. Replayed embark requests do not create an extra expedition. | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 5 | Integrated evidence covers permission checks, last-seat contention for an event and a team, and the board-to-expedition path. Record the tested build and results on this issue. | Measurement against the stated threshold | Measurement output or report table with raw numbers and the method | Measured value meets the threshold exactly as worded |

## J. Test and validation strategy

- Unit tests for every new rule, formula or branch named in the AC.
- Regression: existing suites stay green (a PR that turns a green suite red is reverted or fixed first).
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#394](ISSUE-0394.md) `P10-QB-01` (CLOSED), [#396](ISSUE-0396.md) `P10-QB-03` (CLOSED)
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** —
- **Downstream consumers (wait for this issue):** none
- **Readiness at generation:** all hard prerequisites closed — confirm acceptance, then Ready.
- **Independence:** runs independently once the prerequisites above are accepted, using only their recorded contracts; it must not depend on unmerged work.

## L. Definition of Done

Synchronised from the GitHub issue:


## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** 2026-11-30
- **Branch:** `codex/397-p10-qb-04`
- **PR:** [#401](https://github.com/TronkIshere/Luna-Dust/pull/401)
- **Last verified commit:** `fea31b94817e64e9bce611fb32a381e6d24e721e` (game and server; exported smoke includes the test's feed-load wait)
- **Merged commit:** [Merge record on PR #401](https://github.com/TronkIshere/Luna-Dust/pull/401)
- **Work completed:** The online Hall's expedition and recruitment papers open the existing preparation screen with the selected route fixed. Solo and co-op starts recheck the paper, and co-op rejects a changed crew.
- **Files changed:** Quest Board, Sanctuary preparation, existing solo/co-op controllers, tests and the packaged-client verification driver.
- **Tests run and results:** Maven verify passed 127 service cases with four environment-dependent skips. Godot foundation, local board and EN/VI checks plus Windows and Linux exports passed. The Windows export passed the two-client recruitment and solo board runs and the existing three-expedition online smoke. See the [integration evidence](https://github.com/TronkIshere/Luna-Dust/issues/397).
- **AC status:** 5/5 verified. See the checklist and evidence on [#397](https://github.com/TronkIshere/Luna-Dust/issues/397).
- **Final interfaces and contracts:** [Quest Board v1 expedition preparation](../../../contracts/quest-board/v1.md#expedition-preparation).
- **Known limitations / remaining work:** Restarting before embark requires reopening the paper. The integration uses the existing Ossuary Well route.
- **Blockers:** none
- **Decisions made during execution:** Use Canto I's Ossuary Well as the integration scenario. A player who restarts before embarking may reopen the paper and confirm the crew again. Existing co-op readiness and leader confirmation remain the entry point.
- **Downstream implications:** —
- **Next exact action:** Use the board's preparation handoff on master as the entry point for later dungeon work.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; ISSUE-0394.md, ISSUE-0396.md; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| — | — |
