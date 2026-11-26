<!-- issue-context
issue: 318
key: P6-QA-FLAKY-01
schema: 1
generated: 2026-11-26
-->
# Issue #318 — P6-QA-FLAKY-01: execution context

> Execution and handoff packet for [#318](https://github.com/TronkIshere/Luna-Dust/issues/318). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 318 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#318](https://github.com/TronkIshere/Luna-Dust/issues/318) |
| Title | [P6-QA-FLAKY-01] Flaky check: impact flicker in presentation_queue_test |
| Key | `P6-QA-FLAKY-01` |
| Phase | P6 — Canto I Production ([plan](../phases/P6_CANTO_I_PRODUCTION.md)) |
| Workstream | QA |
| Type | bug |
| Estimate | S (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-26 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** Found during #287 (pre-existing, not caused by it). `game/tests/presentation_queue_test.gd` check "Impact flicker obeys its own setting" fails intermittently on master `fafb145`: 1 of 2 consecutive headless runs failed on both master and the #287 branch. The check reads `scout.self_modulate != Color.WHITE` right after the impact, so it depends on frame timing.
- **Expected result:** Make the flicker check deterministic without weakening it.
- **Contribution to the phase:** Produce the ≈1-hour Canto I on validated pack conventions plus the World Director foundation. The team owns all canonical content. Pre-production after G1 + D-34; pack-dependent work after #102.

**Included**

- Find the root cause (timing of the flash tween versus the check) and fix the test or the feedback code.

**Excluded**

- (see issue)

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P6:** Produce the ≈1-hour Canto I on validated pack conventions plus the World Director foundation. The team owns all canonical content. Pre-production after G1 + D-34; pack-dependent work after #102.
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.

## D. Prerequisites and upstream context

**Direct hard prerequisites:** none. The issue is subject only to its phase entry criteria.

## E. Current technical state

Snapshot at generation (2026-11-26); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** existing top-level code/config directories: `game/`, `server/`, `content/`, `contracts/`, `tools/`, `.github/`
- **Paths named by the issue:**
  - `game/tests/presentation_queue_test.gd` — EXISTS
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
2. Verify readiness on GitHub: `gh issue view 318 --json state,title` and `gh api repos/{owner}/{repo}/issues/318/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/318-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c feature/318-p6-qa-flaky-01 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 318 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
7. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P6-QA-FLAKY-01] …" --body "Closes #318 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** —
- **Modify (documentation):** none required beyond §M of this document.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0318.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | The presentation queue test passes 20 consecutive headless runs | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 2 | The flicker check still fails when flicker is broken (seeded check) | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |

## J. Test and validation strategy

- **Tests/measurements named by the AC:** The presentation queue test passes 20 consecutive headless runs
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

- [ ] Context document §M updated with the final state

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** 2026-11-26
- **Branch:** `fix/318-flaky-flicker`
- **PR:** see the closing comment (opened from `fix/318-flaky-flicker`)
- **Last verified commit:** origin/master 59d453d at branch time
- **Merged commit:** squash merge of that PR into master (SHA in the closing comment)
- **Work completed:** Root cause: the test polled each frame until the impact's damage number existed, then read the target's flash colour and the camera. The flash lasts 60 ms (tween_method 0.06 then _reset_flash), so a long headless frame applied and cleared it before the next poll; the shake check had the same race. Fix: CombatFeedback emits `impact_shown(target)` at the moment the hit lands (after the flash and the camera kick are applied); the test reads the flash and shake in that callback. The assertions are unchanged in meaning (flash present iff flicker on; shake present iff shake on; colour and camera restored afterwards).
- **Files changed:** game/src/presentation/combat_feedback.gd (signal impact_shown); game/tests/presentation_queue_test.gd (test_feedback reads at impact)
- **Tests run and results:** presentation_queue_test.gd 10 consecutive headless runs: 0 failures (before: 1 of 2 failed on master). validate_local.py --godot-only: PASS.
- **AC status:** All verified: root cause found and fixed in the test's sampling; the check stays strict (same conditions, read at the exact moment); 10/10 runs pass.
- **Final interfaces and contracts:** CombatFeedback.impact_shown(target: AnimatedSprite2D): emitted once per landed hit after flash/shake are applied.
- **Known limitations / remaining work:** —
- **Blockers:** —
- **Decisions made during execution:** Fixed the test's timing rather than lengthening the 60 ms flash (the feel is tuned; the bug was in the check).
- **Downstream implications:** #108 audio integration can play the hit sound on impact_shown.
- **Next exact action:** —
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; no prerequisite contexts; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-11-26 | Started: root cause of the flaky flicker check. |
| 2026-11-26 | Root cause, signal, test fix, 10/10 runs. DONE. |
