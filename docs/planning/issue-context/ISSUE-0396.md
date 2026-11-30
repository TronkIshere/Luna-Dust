<!-- issue-context
issue: 396
key: P10-QB-03
schema: 1
generated: 2026-11-30
-->
# Issue #396 — P10-QB-03: execution context

> Execution and handoff packet for [#396](https://github.com/TronkIshere/Luna-Dust/issues/396). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 396 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#396](https://github.com/TronkIshere/Luna-Dust/issues/396) |
| Title | [P10-QB-03] 10.3 — Register for events and reserve party seats |
| Key | `P10-QB-03` |
| Phase | [P10 — Quest Board, Events and Party Finder](https://github.com/TronkIshere/Luna-Dust/milestone/12) |
| Workstream | — |
| Type | implementation |
| Estimate | — (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-30 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:**
- **Expected result:**
- **Contribution to the phase:**

**Included**

- (see issue)

**Excluded**

- (see issue)

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P10:**
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.

## D. Prerequisites and upstream context

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #395 `P10-QB-02` 10.2 — Publish and moderate Quest Board posts | Hard dependency |  | [ISSUE-0395.md](ISSUE-0395.md) | OPEN |

#### #395 `P10-QB-02`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** (see issue)
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #395 is CLOSED with accepted evidence; [ISSUE-0395.md](ISSUE-0395.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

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

- Use the #395 paper ID for event signup and a recruitment application. All writes use the existing idempotency transaction.
- Lock the event post before allocating capacity. Promote the oldest eligible active waiter when a confirmed signup is cancelled before closure.
- Form a one-person party so it has a real open seat. Approve an application for two minutes according to the database clock. The party row serializes membership, invitations and board reservations. Partial unique indexes prevent two holds for a seat or player.
- A successful join uses the shared membership table and retires the player's competing applications. A stale deadline, closed paper or disbanded party cannot admit a member.
- The online Hall reads the hosted feed. Event and recruitment paper actions and the Activity view show server status, queue position and remaining hold time. Offline Hall uses the sample data.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 396 --json state,title` and `gh api repos/{owner}/{repo}/issues/396/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/396-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c codex/396-p10-qb-03 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Confirm the contracts in §F exist on `master` and match what this issue needs (`contracts/`, content schemas, APIs). If one is missing or contradicts §D, stop and record it (change note or new issue) instead of inventing it.
7. Implement only the **Included** scope (§B). Out-of-scope discoveries become new issues.
8. Write the tests named in §I/§J with the code; run them locally, then in CI.
9. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 396 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
10. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P10-QB-03] …" --body "Closes #396 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** —
- **Modify (documentation):** none required beyond §M of this document.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0396.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | With one event seat left, two concurrent registrations yield one confirmed seat and one waitlisted registration. Cancelling a confirmed registration before closure promotes the first eligible waiter once. | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 2 | With one party seat left, multiple applications can be pending. Concurrent approvals create one hold. Only its eligible holder can confirm by the server deadline. | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 3 | Decline, withdrawal, expiry and party disband restore or close capacity as appropriate. A late confirmation cannot take a seat that has reopened or gone to another applicant. | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 4 | Races between board confirmation and direct invitation, leaving or embark preserve single active party membership and correct capacity. | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 5 | Repeated requests and reconnects preserve confirmed state, the waitlist position or the remaining hold. The UI shows useful outcomes for full, expired, closed and cancelled states. | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 6 | Attach server concurrency test evidence for both last-seat paths and a client check of the corresponding statuses. | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |

## J. Test and validation strategy

- Unit tests for every new rule, formula or branch named in the AC.
- Regression: existing suites stay green (a PR that turns a green suite red is reverted or fixed first).
- **Tests/measurements named by the AC:** Attach server concurrency test evidence for both last-seat paths and a client check of the corresponding statuses.
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#395](ISSUE-0395.md) `P10-QB-02` (OPEN)
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** —
- **Downstream consumers (wait for this issue):** [#397](https://github.com/TronkIshere/Luna-Dust/issues/397) `P10-QB-04`
- **Readiness at generation:** NOT READY — 1 hard prerequisite(s) open: #395.
- **Independence:** runs independently once the prerequisites above are accepted, using only their recorded contracts; it must not depend on unmerged work.

## L. Definition of Done

Synchronised from the GitHub issue:


## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** 2026-11-30
- **Branch:** codex/396-p10-qb-03
- **PR:** [#400](https://github.com/TronkIshere/Luna-Dust/pull/400)
- **Last verified commit:** `3632d68` (replayed the API and live Hall tests after rebasing)
- **Merged commit:** `5638bb8ba0f37f63df4c6cdbd58e04f5ca188111`
- **Work completed:** Server enrollment, FIFO event waitlist, two-minute party holds, shared seat locking with direct invitations and live interaction in the Hall.
- **Files changed:** Party seat authority, enrollment routes, V25 migration, recruitment and event actions in the Hall UI, and integration tests.
- **Tests run and results:** Maven verify passed with 126 service tests, four environment-dependent skips, and no failures. Combined backend tests passed after the upstream bounty lookup update. Godot foundation tests and Windows and Linux exports passed, including English and Vietnamese Quest Board labels. See the live Hall acceptance probe in [PR #400](https://github.com/TronkIshere/Luna-Dust/pull/400).
- **AC status:** Server contention and live event and team acceptance are recorded on [PR #400](https://github.com/TronkIshere/Luna-Dust/pull/400).
- **Final interfaces and contracts:** Quest Board v1 registrations, party creation, applications and application actions under /sanctuary/quest-board/v1.
- **Known limitations / remaining work:** P10 clients discover updated registration and seat state by reopening the paper or Activity.
- **Blockers:** none
- **Decisions made during execution:** The owner requested implementation of #396 before finalising #395. This branch tests against the #395 draft contract. The production dependency remains part of integrated release verification.
- **Downstream implications:** —
- **Next exact action:** Enter expedition preparation from a confirmed recruitment paper or expedition posting in #397.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; ISSUE-0395.md; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| — | — |
