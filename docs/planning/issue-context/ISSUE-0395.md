<!-- issue-context
issue: 395
key: P10-QB-02
schema: 1
generated: 2026-11-30
-->
# Issue #395 — P10-QB-02: execution context

> Execution and handoff packet for [#395](https://github.com/TronkIshere/Luna-Dust/issues/395). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 395 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#395](https://github.com/TronkIshere/Luna-Dust/issues/395) |
| Title | [P10-QB-02] 10.2 — Publish and moderate Quest Board posts |
| Key | `P10-QB-02` |
| Phase | [P10 — Quest Board, Events and Party Finder](https://github.com/TronkIshere/Luna-Dust/milestone/12) |
| Workstream | Publishing, moderation and board feed |
| Type | implementation |
| Estimate | — (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-30 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** Replace the Quest Board fixture with a feed governed by the server.
- **Expected result:** Players read live papers in their audience and authorized publishers can manage their lifecycle.
- **Contribution to the phase:** Supplies the live board and subjects used by registration and recruitment in #396.

**Included**

- (see issue)

**Excluded**

- (see issue)

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P10:** The owner selected public Sanctuary and party-only posts. Use current party membership from the server.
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

- Public papers use an authenticated Sanctuary audience. Party papers use current membership in the owning party on every list and detail request. Guild-name profiles are not an authorization source.
- Sanctuary staff publish public events, notices, expedition contracts and bounties. Forming party leaders publish their public recruitment paper and their own party events and notices. Staff pin and moderate public papers. Party leaders pin and manage papers scoped to their own party.
- The shared [read contract v1](https://github.com/TronkIshere/Luna-Dust/issues/395#issuecomment-7260084983) governs list, detail, locales, order and cursors. Snapshots last up to ten minutes on the serving instance. Additions are picked up on refresh. A changed, expired or revoked row invalidates its previous cursor.
- Publish via POST /sanctuary/quest-board/v1/posts. Supply kind, audience, content and expires_at. Optionally supply published_at and urgent. Content has en and optionally vi maps with title, summary and body. A party paper or recruitment includes party_id. An expedition, bounty or recruitment specifies the existing route or contract as subject_id.
- Event posts include starts_at, venue and an optional positive capacity. They use the paper ID as their event identity. Change time, venue or capacity by cancelling and republishing. The expiry must be at or before the event starts.
- Manage with POST /sanctuary/quest-board/v1/posts/{id}/{action}. Edit accepts replacement content. Pin accepts pinned and a reason. Close, cancel and withdraw each accept a reason. Every write uses Idempotency-Key and records an audit entry in the same transaction.
- Closed or cancelled papers leave the feed. An eligible direct read returns their status during the validity window. Withdrawn, expired, unpublished and unauthorized papers are unavailable. Full recruitment can remain visible while its owning party forms.
- Route and bounty references are validated against the existing authorities. Bounty terms and open recruitment slots are read from their authoritative source. The API does not grant rewards, register anybody or allocate a party seat.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 395 --json state,title` and `gh api repos/{owner}/{repo}/issues/395/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/395-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c codex/395-p10-qb-02 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Confirm the contracts in §F exist on `master` and match what this issue needs (`contracts/`, content schemas, APIs). If one is missing or contradicts §D, stop and record it (change note or new issue) instead of inventing it.
7. Implement only the **Included** scope (§B). Out-of-scope discoveries become new issues.
8. Write the tests named in §I/§J with the code; run them locally, then in CI.
9. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 395 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
10. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P10-QB-02] …" --body "Closes #395 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** —
- **Modify (documentation):** none required beyond §M of this document.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0395.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | A permission test covers each post type. Eligible actors can publish and manage posts within their scope, and unauthorized actors cannot create, modify, pin or withdraw them. | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 2 | A restricted post is absent from ineligible accounts' feed and cannot be read through a direct request. Eligible accounts can read it. | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 3 | Listing and detail responses enforce publication and expiration times, and a withdrawn public post cannot be acted on through a stale paper. | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 4 | Pagination and filtering produce a stable ordered view across multiple pages. Refreshing obtains the current eligible view. | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 5 | Recruitment posts have a valid owning party and at most one open listing per party. Contract and bounty papers use the authorized source for their terms. | Decision record inspection | Dated entry in the decision document + the decision owner's comment/approval link | The record exists, names the decision-maker role and date, and states the decision exactly |
| 6 | Lifecycle and authorization tests cover publish, edit, pin, expire and withdraw. Attach evidence for the read contract used by the Godot board. | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |

## J. Test and validation strategy

- Unit tests for every new rule, formula or branch named in the AC.
- Regression: existing suites stay green (a PR that turns a green suite red is reverted or fixed first).
- **Tests/measurements named by the AC:** A permission test covers each post type. Eligible actors can publish and manage posts within their scope, and unauthorized actors cannot create, modify, pin or withdraw them. · Lifecycle and authorization tests cover publish, edit, pin, expire and withdraw. Attach evidence for the read contract used by the Godot board.
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** none
- **Soft dependencies:** none
- **Can run in parallel with:** [#394](https://github.com/TronkIshere/Luna-Dust/issues/394) using [Quest Board read contract v1](https://github.com/TronkIshere/Luna-Dust/issues/395#issuecomment-7260084983).
- **Integration point:** —
- **Downstream consumers (wait for this issue):** [#396](https://github.com/TronkIshere/Luna-Dust/issues/396) `P10-QB-03`
- **Readiness at generation:** all hard prerequisites closed — confirm acceptance, then Ready.
- **Independence:** can start now against the current contracts (no hard prerequisites).

## L. Definition of Done

Synchronised from the GitHub issue:


## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** 2026-11-30
- **Branch:** `codex/395-p10-qb-02`
- **PR:** [#399](https://github.com/TronkIshere/Luna-Dust/pull/399)
- **Last verified commit:** `744faa040771de4fcf3f534d4062ed77c8df4375` (backend)
- **Merged commit:** `edb823282a61eb9d051ec0e7df36796f6cab9a3d`
- **Work completed:** Hosted publishing, moderation, visibility and stable read snapshots implemented. Bounty papers resolve the precise unpaid bounty by ID, even when newer bounties fill the separate Sanctuary list.
- **Files changed:** Quest Board controller, server-side board authority and post migration. Tests exercise the public and party audiences and reuse a real bounty opened by co-op.
- **Tests run and results:** Maven verify ran 123 service tests with zero failures and four environment-dependent skips. The live Godot Hall used this contract against local staging in [#400](https://github.com/TronkIshere/Luna-Dust/pull/400).
- **AC status:** Publishing, audience, lifecycle, pagination and subject evidence recorded on [PR #399](https://github.com/TronkIshere/Luna-Dust/pull/399).
- **Final interfaces and contracts:** [Quest Board read contract v1](https://github.com/TronkIshere/Luna-Dust/issues/395#issuecomment-7260084983).
- **Known limitations / remaining work:** Snapshot cache lifetime is per server instance. The live Hall provider is in #396. The exported board-to-expedition acceptance run is in #397.
- **Blockers:** none
- **Decisions made during execution:** On 2026-11-30 the owner selected public Sanctuary and party-only audience scopes. Party-only visibility requires current membership in the owning party. The per-account guild name and emblem do not grant access. See [the decision on #395](https://github.com/TronkIshere/Luna-Dust/issues/395).
- **Downstream implications:** #396 must recheck the live post and its event or party subject before allocating a seat.
- **Next exact action:** Use the v1 feed and published terms from the online Hall.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; no prerequisite contexts; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| — | — |
