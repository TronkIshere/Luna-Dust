<!-- issue-context
issue: 403
key: P11-GATE
schema: 1
generated: 2026-11-30
-->
# Issue #403 — P11-GATE: execution context

> Execution and handoff packet for [#403](https://github.com/TronkIshere/Luna-Dust/issues/403). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 403 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#403](https://github.com/TronkIshere/Luna-Dust/issues/403) |
| Title | [P11-GATE] Record human solo and co-op dungeon playtests |
| Key | `P11-GATE` |
| Phase | P11 — Dungeon Redesign and Expedition Pacing ([plan](../phases/P11_DUNGEON_REDESIGN.md)) |
| Workstream | Dungeon Redesign and Expedition Pacing |
| Type | experiment |
| Estimate | — (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-30 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** Measure human playthroughs for the P11 milestone. Ossuary Well is the reference expedition. Run a complete solo session and a complete session with two human co-op players on the same reviewed candidate build. Keep the milestone open until the measurements and the remaining delivery checks are accepted.
- **Expected result:** Measure the P11 pacing criterion with complete human solo and co-op runs.
- **Contribution to the phase:**

**Included**

- (see issue)

**Excluded**

- (see issue)

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P11:** [Dungeon redesign and human pacing criteria](../phases/P11_DUNGEON_REDESIGN.md).
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.

## D. Prerequisites and upstream context

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #402 `P11-INTEGRATION` Integrate the four P11 dungeons | Hard dependency | Deliver playable P11 expeditions and a resource placement handoff. | [ISSUE-0402.md](ISSUE-0402.md) | OPEN |

#### #402 `P11-INTEGRATION`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** (see issue)
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #402 is CLOSED with accepted evidence; [ISSUE-0402.md](ISSUE-0402.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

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
2. Verify readiness on GitHub: `gh issue view 403 --json state,title` and `gh api repos/{owner}/{repo}/issues/403/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/403-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c research/403-p11-gate origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Confirm the agreed criteria for this experiment (P1: #8 `P1-PLN-01`; otherwise the AC here). Do not start implementation before they are agreed.
7. Build the disposable prototype on the `research/...` branch. Record time spent.
8. Measure against the criteria and write the six-field report (question, scope, criteria, measured result, limitations, decision impact) via a docs PR. Prototype code is not merged into production paths.
9. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 403 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
10. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P11-GATE] …" --body "Closes #403 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** —
- **Modify (documentation):** none required beyond §M of this document.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0403.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; production paths (`game/`, `server/`, `content/`, `contracts/`): prototypes stay on the research branch; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | One full human solo playthrough of the reference route with a timing record. | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 2 | One full human co-op playthrough of the same reference route with a timing record. | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 3 | Compare both recorded active times with the 60–75 minute pacing target, including the 60-minute minimum on the intended direct route. If play exceeds the target, record the time by segment and resolve the pacing finding before sign-off. | Review / sign-off by the named role | Linked review or comment from that role | An explicit approval from the named role (not the implementer) |
| 4 | Confirm raid completion and extraction, early-exit behavior, and co-op resume with evidence. Early exits and automated sessions do not substitute for the two full human runs. | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 5 | Link the accepted engineering PR and record final disposition in [P11](https://github.com/TronkIshere/Luna-Dust/milestone/13). | Demonstrated behaviour (test or recorded run) | Test output or a recorded run of the stated behaviour | The behaviour occurs exactly as worded, including the negative cases named |

## J. Test and validation strategy

- The test cases defined by the agreed criteria, plus the measurements; results recorded in the report.
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#402](ISSUE-0402.md) `P11-INTEGRATION` (OPEN)
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** —
- **Downstream consumers (wait for this issue):** none
- **Readiness at generation:** NOT READY — 1 hard prerequisite(s) open: #402.
- **Independence:** runs independently once the prerequisites above are accepted, using only their recorded contracts; it must not depend on unmerged work.

## L. Definition of Done

Synchronised from the GitHub issue:


## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** BLOCKED
- **Started:** —
- **Branch:** — (planned: `feature/403-p11-gate`)
- **PR:** [#404](https://github.com/TronkIshere/Luna-Dust/pull/404) (engineering candidate)
- **Last verified commit:** —
- **Merged commit:** —
- **Work completed:** Recorded human timing and run evidence requirements in #403.
- **Files changed:** —
- **Tests run and results:** —
- **AC status:** 0/5 verified (human results pending).
- **Final interfaces and contracts:** —
- **Known limitations / remaining work:** —
- **Blockers:** Accepted engineering candidate from #402, followed by complete human runs.
- **Decisions made during execution:** The project owner kept the existing 60–75 minute human pacing gate and requested milestone closure after the playtests.
- **Downstream implications:** —
- **Next exact action:** Record human solo and two-player co-op completion times on the same reviewed candidate.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; no prerequisite contexts; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| — | — |
