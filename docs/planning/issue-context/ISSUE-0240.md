<!-- issue-context
issue: 240
key: P4-BUG
schema: 1
generated: 2026-11-25
-->
# Issue #240 — P4-BUG: execution context

> Execution and handoff packet for [#240](https://github.com/TronkIshere/Luna-Dust/issues/240). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 240 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#240](https://github.com/TronkIshere/Luna-Dust/issues/240) |
| Title | [P4-BUG] Round-opening enemy actions are never telegraphed |
| Key | `P4-BUG` |
| Phase | P4 — Prototype Integration and Fun Validation ([plan](../phases/P4_PROTOTYPE_VALIDATION.md)) |
| Workstream | — |
| Type | implementation |
| Estimate | — (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-25 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** 
- **Expected result:** 
- **Contribution to the phase:** Playtest with 30–60 people and decide G1. No new systems and no content production.

**Included**

- (see issue)

**Excluded**

- (see issue)

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P4:** Playtest with 30–60 people and decide G1. No new systems and no content production.
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.

## D. Prerequisites and upstream context

**Direct hard prerequisites:** none. The issue is subject only to its phase entry criteria.

## E. Current technical state

Snapshot at generation (2026-11-25); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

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
2. Verify readiness on GitHub: `gh issue view 240 --json state,title` and `gh api repos/{owner}/{repo}/issues/240/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/240-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c feature/240-p4-bug origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Confirm the contracts in §F exist on `master` and match what this issue needs (`contracts/`, content schemas, APIs). If one is missing or contradicts §D, stop and record it (change note or new issue) instead of inventing it.
7. Implement only the **Included** scope (§B). Out-of-scope discoveries become new issues.
8. Write the tests named in §I/§J with the code; run them locally, then in CI.
9. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 240 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
10. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P4-BUG] …" --body "Closes #240 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** —
- **Modify (documentation):** none required beyond §M of this document.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0240.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | The next round's opening enemy intents are visible at the last party decision of a round (test, option A by owner decision) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 2 | Those planned intents are the ones that execute (test) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 3 | Ranked-combat goldens, replays and simulator bands are re-recorded | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |

## J. Test and validation strategy

- Unit tests for every new rule, formula or branch named in the AC.
- Regression: existing suites stay green (a PR that turns a green suite red is reverted or fixed first).
- **Tests/measurements named by the AC:** The next round's opening enemy intents are visible at the last party decision of a round (test, option A by owner decision) · Those planned intents are the ones that execute (test) · Ranked-combat goldens, replays and simulator bands are re-recorded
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

- **Status:** DONE
- **Started:** 2026-11-25
- **Branch:** `fix/239-240-telegraph-stress` (shared with #239)
- **PR:** from `fix/239-240-telegraph-stress`, closes #239 and #240
- **Last verified commit:** 2d08d9e (build p4-74d). Later commits change evidence only.
- **Merged commit:** squash merge of that PR into master
- **Work completed:** `RankedBattle` plans the next round's order and enemy intents at the last party decision of a round, and `pendingIntents()` lists them after this round's intents. An enemy that acts last this round and first in the next shows both intents. This second gap was found on `p4-74-playtest-2`, where 101 of 103 machine deaths were traced, and the 2 untraced deaths came from it. `StressMind` accepts two intents for one enemy, and the arena shows them as "A, then B". The client death log labels a death under a stress-obscured intent `obscured`. [Evidence §7](../phases/evidence/P4_74_PLAYTEST_BUILD.md).
- **Files changed:** `RankedBattle.java`, `StressMind.java`, `ranked-combat-golden.tsv` (only `displacement` changed its event stream), `RankedBattleTest.java`, `StressMindTest.java`, `game/src/ranked_combat.gd`, `ranked_arena.gd`, `combat_hud.gd`, `contracts/wire/README.md`, GDD §5, `P3_PLAYTEST_LOG.md`.
- **Tests run and results:** `validate_local.py` merged with master: steps 1–4 and Godot PASS, Docker staging BLOCKED (the local Docker engine stopped responding; that step belongs to P5). `RankedBattleTest` covers next-round intent visibility and execution, including an enemy with two intents in order. Packaged loops on p4-74d PASS on Windows and Linux. A 2-hour soak on p4-74c PASS, and the owner waived another soak for p4-74d.
- **AC status:** No AC is listed on the issue. The bug is fixed and has a regression test.
- **Final interfaces and contracts:** No schema change. `pending_intents` may now include next-round intents for enemies with no pending intent this round.
- **Known limitations / remaining work:** —
- **Blockers:** None.
- **Decisions made during execution:** Owner, 2026-11-25: plan the next round early. Protocol §6.5 counts deaths under an obscured intent, and trap deaths after `interact`, as traced.
- **Downstream implications:** #75 plays `p4-74-playtest-3`. `g1_metrics` applies the §6.5 ruling.
- **Next exact action:** None.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; no prerequisite contexts; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| — | — |
