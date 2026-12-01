<!-- issue-context
issue: 406
key: P12-MIN-02
schema: 1
generated: 2026-11-30
-->
# Issue #406 — P12-MIN-02: execution context

> Execution and handoff packet for [#406](https://github.com/TronkIshere/Luna-Dust/issues/406). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 406 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#406](https://github.com/TronkIshere/Luna-Dust/issues/406) |
| Title | [P12-MIN-02] Implement mining, co-op allocation and extraction |
| Key | `P12-MIN-02` |
| Phase | P12 — Items, Crafting and Weapons ([plan](https://github.com/TronkIshere/Luna-Dust/blob/codex/405-p12-min-01/docs/planning/phases/P12_ITEMS_CRAFTING_AND_WEAPONS.md)) |
| Workstream | P12.1 Mineral catalogue and sourcing |
| Type | implementation |
| Estimate | — (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-30 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** P12.1 adds material gathering at stable room anchors in Ossuary Well, Moonwatch Temple, Riptide Caverns, and Tidewarden’s Grotto. The authoritative game service settles rewards for each account.
- **Expected result:** Let players gather and bring home minerals using the approved P12.1 design.
- **Contribution to the phase:** P12.1 lets players bring home the inputs for the Sanctuary forge.

**Included**

- Place nodes on reachable dry tiles in authored or generated rooms. Keep resource assignments stable across Hell shifts, re-entry, reconnects and patrol respawns.
- Persist allocations, uncollected shares and valid transfers to the Sanctuary stash.
- Expose mining through the normal dungeon interaction and show mineable and outstanding shares.

**Excluded**

- Forge recipes, trading and blockchain integration.

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P12:** [Approved material catalogue and co-op rules](https://github.com/TronkIshere/Luna-Dust/blob/codex/405-p12-min-01/docs/planning/phases/P12_ITEMS_CRAFTING_AND_WEAPONS.md).
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.

## D. Prerequisites and upstream context

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #402 `P11-INTEGRATION` Integrate the four P11 dungeons | Hard dependency | Deliver playable P11 expeditions and a resource placement handoff. | [ISSUE-0402.md](ISSUE-0402.md) | OPEN |
| #405 `P12-MIN-01` Record the approved 20-mineral catalogue | Hard dependency | Publish the reviewed mining and materials specification for Luna Dust. | [ISSUE-0405.md](https://github.com/TronkIshere/Luna-Dust/issues/405) | OPEN |

#### #402 `P11-INTEGRATION`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** (see issue)
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #402 is CLOSED with accepted evidence; [ISSUE-0402.md](ISSUE-0402.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #405 `P12-MIN-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Approved P12.1 catalogue and rule specification in the phase documentation.
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #405 is CLOSED with accepted evidence; [ISSUE-0405.md](https://github.com/TronkIshere/Luna-Dust/issues/405) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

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
2. Verify readiness on GitHub: `gh issue view 406 --json state,title` and `gh api repos/{owner}/{repo}/issues/406/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/406-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c feature/406-p12-min-02 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Confirm the contracts in §F exist on `master` and match what this issue needs (`contracts/`, content schemas, APIs). If one is missing or contradicts §D, stop and record it (change note or new issue) instead of inventing it.
7. Implement only the **Included** scope (§B). Out-of-scope discoveries become new issues.
8. Write the tests named in §I/§J with the code; run them locally, then in CI.
9. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 406 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
10. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P12-MIN-02] …" --body "Closes #406 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** Playable mining loop, accountable settlement and two-client test evidence.
- **Modify (documentation):** none required beyond §M of this document.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0406.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | Place the 20 minerals at approved room anchors and enforce the route, boss and difficulty gates. | Review / sign-off by the named role | Linked review or comment from that role | An explicit approval from the named role (not the implementer) |
| 2 | Verify solo gathering and two-player sharing including odd amounts, full bags, concurrent requests, host changes and reconnects. | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 3 | Verify that valid extraction credits each account once and that an unsuccessful extraction grants no minerals. | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 4 | Reconcile original deposit quantities with collected, remaining and expired shares across all tested outcomes. | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |

## J. Test and validation strategy

- Unit tests for every new rule, formula or branch named in the AC.
- Regression: existing suites stay green (a PR that turns a green suite red is reverted or fixed first).
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#402](ISSUE-0402.md) `P11-INTEGRATION` (OPEN), [#405](https://github.com/TronkIshere/Luna-Dust/issues/405) `P12-MIN-01` (OPEN)
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** —
- **Downstream consumers (wait for this issue):** none
- **Readiness at generation:** NOT READY — 2 hard prerequisite(s) open: #402, #405.
- **Independence:** runs independently once the prerequisites above are accepted, using only their recorded contracts; it must not depend on unmerged work.

## L. Definition of Done

Synchronised from the GitHub issue:


## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** IN REVIEW
- **Started:** 2026-11-30
- **Branch:** `codex/406-p12-min-02` based on `master` after [P11 #404](https://github.com/TronkIshere/Luna-Dust/pull/404) and [catalogue #407](https://github.com/TronkIshere/Luna-Dust/pull/407).
- **PR:** [#408](https://github.com/TronkIshere/Luna-Dust/pull/408)
- **Last verified commit:** `bbb6b99f`
- **Merged commit:** —
- **Work completed:** Implemented 20 minerals on 46 room anchors, reachable in-world markers, 10-unit bag stacks, co-op reservations and durable odd-share turns. Successful extraction carries minerals in the existing settlement receipt. The Sanctuary stash shows 99-unit stacks.
- **Files changed in the integration rerun:** Resolved the context index merge and added a PostgreSQL-backed co-op regression test that uses two normal game accounts.
- **Tests run and results:** The Java rules and golden replay run passed. The Spring service reported 131 tests with zero failures or errors and four opt-in skips. The separate `CoopApiTest#sharesAnOssuaryVeinAndBanksBothSharesExactlyOnce` passed. The Godot suite passed in a clean profile and exported Windows and Linux packages. Two packaged Windows clients started the same Ossuary expedition and independently observed the three shared rope pulses and the start of operation two.
- **AC status:** Verified 20 minerals and 46 anchors, route and difficulty gates, reserved and alternating shares, pack limits and reconnect replay. Solo mining secured its ore on camp extraction and lost it on desperate retreat. In the hosted co-op test, two simultaneous requests against one five-unit iron vein resulted in one accepted mutation and a 2/3 split. Retrying the accepted request and both exits preserved one settlement and the exact quantity in each Sanctuary stash.
- **Final interfaces and contracts:** Contract v2 adds the mine command, optional deposit and stash projections, and a mineral pack row with quantity. The service pins mining on new expeditions and replays accepted shares through the existing event journal.
- **Known limitations / remaining work:** Provisional deposit quantities are 3–5 for iron, copper and coal and 1–3 otherwise. Player pacing and yield balance are separate from the integration test.
- **Blockers:** None for testing on the new base. PR review and merge remain separate.
- **Decisions made during execution:** The hosted regression backdates only the station beats through the replay journal. Combat, gathering and camp extraction use the game service endpoints.
- **Downstream implications:** Forge and market PRs can use the updated mining candidate.
- **Next exact action:** Review the integrated implementation in PR #408.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; ISSUE-0402.md, ISSUE-0405.md; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-12-01 | Merged both prerequisites into master and verified the integrated solo and co-op mining paths. |
