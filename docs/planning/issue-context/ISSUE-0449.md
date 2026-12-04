<!-- issue-context
issue: 449
key: P15-ONLINE-01
schema: 1
generated: 2026-12-04
-->
# Issue #449 — P15-ONLINE-01: execution context

> Execution and handoff packet for [#449](https://github.com/TronkIshere/Luna-Dust/issues/449). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 449 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#449](https://github.com/TronkIshere/Luna-Dust/issues/449) |
| Title | [P15-ONLINE-01] Port online Sanctuary and co-op |
| Key | `P15-ONLINE-01` |
| Phase | P15 — Full Browser Game Port ([plan](../phases/P15_FULL_BROWSER_GAME_PORT.md)) |
| Workstream | ONLINE |
| Type | implementation |
| Estimate | provisional (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-12-04 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** Port account/session, co-op lobby/presence, join/rejoin, shared Sanctuary and synchronized expeditions using existing service paths.
- **Expected result:** Port online Sanctuary and co-op.
- **Contribution to the phase:** Port the inventoried Godot player features to the browser while retaining the Java rules boundary and completing one integrated parity qualification.

**Included**

- Implement the linked specification and attach the evidence listed in its acceptance criteria.

**Excluded**

- Mainnet, real-value transactions, unapproved wider devnet activation and unrelated work.
- New per-issue formal suites. Consolidated case authoring and execution are scoped to P16-QA-01.

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P15:** Port the inventoried Godot player features to the browser while retaining the Java rules boundary and completing one integrated parity qualification.
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.

## D. Prerequisites and upstream context

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #442 `P15-BASE-01` Build the browser shell and pipeline | hard | Build the browser shell and pipeline. | [ISSUE-0442.md](ISSUE-0442.md) | OPEN |
| #445 `P15-PLAY-01` Port Canto and combat presentation | hard | Port Canto and combat presentation. | [ISSUE-0445.md](ISSUE-0445.md) | OPEN |

#### #442 `P15-BASE-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Issue outputs and verification evidence specified below.
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #442 is CLOSED with accepted evidence; [ISSUE-0442.md](ISSUE-0442.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #445 `P15-PLAY-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Issue outputs and verification evidence specified below.
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #445 is CLOSED with accepted evidence; [ISSUE-0445.md](ISSUE-0445.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

## E. Current technical state

Snapshot at generation (2026-12-04); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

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
2. Verify readiness on GitHub: `gh issue view 449 --json state,title` and `gh api repos/{owner}/{repo}/issues/449/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/449-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c feature/449-p15-online-01 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Confirm the contracts in §F exist on `master` and match what this issue needs (`contracts/`, content schemas, APIs). If one is missing or contradicts §D, stop and record it (change note or new issue) instead of inventing it.
7. Implement only the **Included** scope (§B). Out-of-scope discoveries become new issues.
8. Write the tests named in §I/§J with the code; run them locally, then in CI.
9. Issue guidance: Preserve Java gameplay authority and the existing public contracts wherever the plan does not explicitly change them.
10. Issue guidance: Capture implementation/build evidence. Run the integrated qualification at the phase gate and formal cases once on the frozen P16 candidate.
11. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 449 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
12. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P15-ONLINE-01] …" --body "Closes #449 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** Issue outputs and verification evidence specified below.
- **Modify (documentation):** none required beyond §M of this document.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0449.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | Account, reconnect and co-op invitations/acceptance work on two independent clients under the same backend. Returning to synchronized state does not duplicate commands or rewards. | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 2 | Shared outcomes, trade and recovery follow the server's existing permissions and transaction rules, with parity rows for timeout, abandonment and rejoin behavior. | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 3 | The player can complete, fail or retreat from a co-op adventure and see consistent party/roster/inventory results on both clients. | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 4 | Cover a write committed by Java whose response never reaches the browser, plus concurrent commands from two tabs or clients. Document when to retain the command or idempotency key, reject stale actions and fetch a fresh authoritative snapshot. | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 5 | After rejoin, both clients converge on the same run, legal actions, exit result, roster and inventory. Define which pending UI state clears at resync and which receipt or sequence identifies a command that already applied. | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |

## J. Test and validation strategy

- Unit tests for every new rule, formula or branch named in the AC.
- Regression: existing suites stay green (a PR that turns a green suite red is reverted or fixed first).
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#442](ISSUE-0442.md) `P15-BASE-01` (OPEN), [#445](ISSUE-0445.md) `P15-PLAY-01` (OPEN)
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** —
- **Downstream consumers (wait for this issue):** [#454](ISSUE-0454.md) `P15-DEPLOY-01`
- **Readiness at generation:** NOT READY — 2 hard prerequisite(s) open: #442, #445.
- **Independence:** runs independently once the prerequisites above are accepted, using only their recorded contracts; it must not depend on unmerged work.

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] Each AC has linked evidence and any unresolved scope is recorded.
- [ ] Required checks at the appropriate review or phase gate are recorded.
- [ ] Document the resulting contracts, limitations and handoff in §M.

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** IN PROGRESS
- **Started:** 2026-12-05
- **Branch:** feature/449-p15-online-01 (merged #494); feature/449-p15-online-02 (merged #495); feature/449-p15-online-03 (services)
- **PR:** #494, #495 (merged); third PR: trade, recovery, bounties, co-op assistance (this branch)
- **Last verified commit:** 0fefe43d
- **Merged commit:** 5372ec85 (#494), 0fefe43d (#495)
- **Work completed:** PR 1: route `sanctuary` (src/features/online/sanctuary-screen.ts, api.ts) ports shared_sanctuary.gd (enter/leave, walking with 200 ms seq moves and reconciliation, presence, invitations, party) and the co-op half of ranked_combat.gd (roster choice from the online company, ready, leader embark, co-op run through playExpedition with explore/decide routing, 600 ms polling, turn timer, resume on entry). `ExpeditionPlay.offer` shows a polled newer revision. A lost co-op reply is never resent: the run is re-read. PR 2: three e2e-online scenarios (co-op fight with rejoin mid-fight and a server timeout; two tabs of one account sending at once; a lost reply after Java committed). CONVENTIONS §5 'Online state: lost replies, concurrent commands and resync' documents the rules (AC4/AC5). A resync offered by polling clears the pack slot selection too. PR 3: src/features/online/services.ts ports sanctuary_trade.gd (invite/browse, accept, own-offer form, save, both confirm one revision, receipt, stale re-read), sanctuary_recovery.gd (contracts, start, map walk, claim, window clock, expired) and sanctuary_bounties.gd (area join/leave with two Wayfarers, claim, hunt turns, poll); the co-op run gains assistance request/withdraw/agree and the extraction warning confirmation; the guild hall button opens the guild profile.
- **Files changed:** PR 1: web-game/src/features/online/{api,api.test,sanctuary-screen}.ts, src/play/expedition.ts (offer), src/app/router.ts, src/shared/screen.ts, src/features/guild/guild-screen.ts, src/shared/strings/web.{en,vi}.json, src/app/styles.css, tools/e2e-online.mjs, package.json; evidence p15-online/. PR 2: web-game/tools/e2e-online.mjs, CONVENTIONS.md §5, src/play/expedition.ts; evidence p15-online/ (README, e2e-online.json). PR 3: src/features/online/{services,api,sanctuary-screen}.ts, src/app/styles.css, tools/e2e-online.mjs; evidence p15-online/ (README parity table, e2e-online.json).
- **Tests run and results:** PR 1: e2e-online PASS (two Chrome contexts: presence, invite/accept, ready, embark, rejoin after reload with identical room/revision/commands, retreat on both with 2 commands and 2 keys, party cleared); unit 42 tests; e2e all PASS; e2e-play seed-11 and ossuary-station PASS; e2e-local PASS; PR 2: e2e-online 4/4 PASS (coop-rejoin-retreat, coop-fight-rejoin-timeout: rejoin same revision and actions with 0 commands, timeout 8→9 with 0 commands, 26 decisions 26 keys; two-tabs-one-account: 2 sends, revision +1, tabs agree; coop-lost-reply: 2 POSTs same key and bytes, revision +1), unit 42, e2e-play seed-11 and hidden-tab PASS; PR 3: e2e-online 5/5 PASS (new trade-stale-rejoin-abandon: rejoin same revision, stale confirm refused and re-read, committed once, abandonment invalidated presence_lost, recovery empty, hunt area toggled), e2e all PASS, unit 42
- **AC status:** AC1–AC5 evidenced (p15-online README: scenarios and the AC2 parity table; AC4 document CONVENTIONS §5). Recovery and bounty contract states rely on the Java service tests named in the parity table.
- **Final interfaces and contracts:** Route `sanctuary`; `street`/`coop`/`company` calls in src/features/online/api.ts; `ExpeditionPlay.offer(reply)` from playExpedition; test hooks body `data-account`, `data-party`, `data-coop-ready`, `#coop-turn[data-owner]`.
- **Known limitations / remaining work:** Street art is a plain plane (sanctuary.tscn map not ported); the guild hall opens the guild profile, the hall scene with the Quest Board is SYSTEMS #450 (R26); recovery and bounty contracts are not produced in the browser e2e (Java tests cover them).
- **Blockers:** none (#442 and #445 closed)
- **Decisions made during execution:** The street polls at the Godot tick (200 ms) with one request in flight; the co-op run polls at 600 ms as _poll_coop does. Recovery and bounty contract states are evidenced by the existing Java service tests rather than a browser run that must wipe a party or abandon a partner.
- **Downstream implications:** —
- **Next exact action:** Merge PR 3, set DONE and close #449; then #450 SYSTEMS
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; ISSUE-0442.md, ISSUE-0445.md; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-12-05 | PR 1: street, party and co-op run; two-client e2e PASS |
| 2026-12-05 | PR 2: co-op fights, two tabs, lost reply, AC4 document |
| 2026-12-05 | PR 3: trade, recovery, bounties, co-op assistance; e2e-online 5/5 |
