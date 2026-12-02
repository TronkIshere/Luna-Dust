<!-- issue-context
issue: 257
key: P4-ITER-01
schema: 1
generated: 2026-11-25
-->
# Issue #257 — P4-ITER-01: execution context

> Execution and handoff packet for [#257](https://github.com/TronkIshere/Luna-Dust/issues/257). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 257 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#257](https://github.com/TronkIshere/Luna-Dust/issues/257) |
| Title | [P4-ITER-01] G1 iteration: darkness stress, barber surgeon check, developer sessions |
| Key | `P4-ITER-01` |
| Phase | P4 — Prototype Integration and Fun Validation ([plan](../phases/P4_PROTOTYPE_VALIDATION.md)) |
| Workstream | Quality assurance |
| Type | implementation |
| Estimate | S (≤ 1 week, time-boxed to 2026-12-02) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-25 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** The G1 decision ([#77](https://github.com/TronkIshere/Luna-Dust/issues/77), [owner decision](https://github.com/TronkIshere/Luna-Dust/issues/77#issuecomment-7158875052)) is **iterate**. The P4 report (`docs/planning/phases/evidence/P4_PLAYTEST_REPORT.md`) found that darkness causes 53 % of breaks, and that 51 % of deaths come while the character is Fraying. The barber surgeon dies most, at 20.8 %. The human metrics M1a, M1b, M2 and M5 are unmeasured.
- **Expected result:** Run the time-boxed P3/P4 repeat, then re-score G1.
- **Contribution to the phase:** Playtest with 30–60 people and decide G1. No new systems and no content production.

**Included**

- Content-data tuning of darkness stress, then refreshed simulator bands
- A barber surgeon survivability check, with tuning only if it is an outlier
- A rebuilt playtest pre-release
- 3 developer sessions with the #75 checklist
- G1 re-scored with `g1_metrics.py`, and an addendum to the P4 report

**Excluded**

- New systems or content
- The G1 re-decision, made by the owner at the gate (#78)

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P4:** Playtest with 30–60 people and decide G1. No new systems and no content production.
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.

## D. Prerequisites and upstream context

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #77 `P4-DEC-01` G1 decision — pass, iterate or pivot; confirm D-03…D-08 and OQ-37 | Hard dependency | The owner records the G1 outcome and the provisional design decisions it settles. | [ISSUE-0077.md](ISSUE-0077.md) | OPEN |

#### #77 `P4-DEC-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** G1 decision record. OPEN_QUESTIONS_AND_DECISIONS.md updated.
- **Decisions/contracts it establishes:** The owner's recorded decision and its consequences.
- **Check before starting:** #77 is CLOSED with accepted evidence; [ISSUE-0077.md](ISSUE-0077.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

## E. Current technical state

Snapshot at generation (2026-11-25); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** existing top-level code/config directories: `game/`, `server/`, `content/`, `contracts/`, `tools/`, `.github/`
- **Paths named by the issue:**
  - `content/core/*.json` — PLANNED (not yet created)
  - `docs/planning/phases/evidence/P4_PLAYTEST_REPORT.md` — EXISTS
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.

## F. Architecture and contracts

| Decision | Topic | Decision issue(s) | Status at generation | Relation to this issue |
|---|---|---|---|---|
| G1 | owner decision / gate | [#77](ISSUE-0077.md) `P4-DEC-01` | OPEN | Upstream: must be closed **before** this issue starts (direct) |
| G1 | owner decision / gate | [#78](ISSUE-0078.md) `P4-GATE-01` | OPEN | Downstream (decided later): do not anticipate it |

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 257 --json state,title` and `gh api repos/{owner}/{repo}/issues/257/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/257-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c feature/257-p4-iter-01 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Confirm the contracts in §F exist on `master` and match what this issue needs (`contracts/`, content schemas, APIs). If one is missing or contradicts §D, stop and record it (change note or new issue) instead of inventing it.
7. Implement only the **Included** scope (§B). Out-of-scope discoveries become new issues.
8. Write the tests named in §I/§J with the code; run them locally, then in CI.
9. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 257 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
10. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P4-ITER-01] …" --body "Closes #257 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** Tuned `content/core/*.json`; A new pre-release; `docs/planning/phases/evidence/P4_PLAYTEST_REPORT.md` §6 (iteration addendum) (paths: `content/core/*.json`, `docs/planning/phases/evidence/P4_PLAYTEST_REPORT.md`)
- **Modify (documentation):** none required beyond §M of this document.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0257.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | Darkness stress tuned, and its share of breaks re-measured (simulator or machine traces) | Manual verification on each machine | Verification checklist entry per machine/OS with tool versions and command output | Every listed machine passes every step, or the failure has a documented workaround |
| 2 | Barber surgeon death rate checked against the other classes, with any change recorded | Measurement against the stated threshold | Measurement output or report table with raw numbers and the method | Measured value meets the threshold exactly as worded |
| 3 | 3 developer sessions logged with sheets, and G1 metrics re-scored, including the human metrics | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 4 | Finished by 2026-12-02, or the time-box overrun is reported to the owner | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |

## J. Test and validation strategy

- Unit tests for every new rule, formula or branch named in the AC.
- Regression: existing suites stay green (a PR that turns a green suite red is reverted or fixed first).
- **Tests/measurements named by the AC:** Darkness stress tuned, and its share of breaks re-measured (simulator or machine traces)
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#77](ISSUE-0077.md) `P4-DEC-01` (OPEN)
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** —
- **Downstream consumers (wait for this issue):** [#78](ISSUE-0078.md) `P4-GATE-01`
- **Readiness at generation:** NOT READY — 1 hard prerequisite(s) open: #77.
- **Independence:** runs independently once the prerequisites above are accepted, using only their recorded contracts; it must not depend on unmerged work.

## L. Definition of Done

Synchronised from the GitHub issue:


## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** 2026-11-25
- **Branch:** `p4-play-build` (fixes from the owner's play sessions)
- **PR:** from `p4-play-build`, closes #257
- **Last verified commit:** Branch head; build p4-74j.
- **Merged commit:** squash merge of that PR into master
- **Work completed:** Owner decision of no tuning (report §6). The owner's play sessions on builds p4-74d to p4-74j produced fixes for door entry, the visible encounter foe, the Boot menu, a Settings panel, attack close-ups, the real-time foe chase with approach initiative, and band lighting in combat ([report §6.1](../phases/evidence/P4_PLAYTEST_REPORT.md)).
- **Files changed:** `Exploration.java`, `ExpeditionSessions.java`, `ExplorationTest.java`, `ExpeditionSessionsTest.java`, `contracts/wire/schema.json` and `README.md` (`approach.initiative`), `exploration_room.gd`, `exploration_hud.gd`, `ranked_combat.gd`, `combat_feedback.gd`, `ranked_arena.gd`, `stress_presentation.gd`, `boot.tscn`, `ranked_combat.tscn`, `project.godot` (`strike` input), Godot tests, `capture_closeup.gd`, `capture_lighting.gd`, GDD §3 encounters, `P4_PLAYTEST_REPORT.md` §6.1, and evidence `P4_257_ITERATION/`.
- **Tests run and results:** `validate_local.py --java-only` PASS and `--godot-only` PASS. The packaged core loop on p4-74j PASS. The chase race fix was checked with 3 of 3 runs on p4-74h. Docker staging is not run (P5, BLOCKED locally).
- **AC status:** AC 1 and 2: met by the per-policy check, and the owner decided no tuning. AC 3: not met. The owner played without logging and waived the logged sessions, so the human metrics are owed (gate #78). AC 4: closed inside the time-box, on 2026-11-25.
- **Final interfaces and contracts:** `approach.initiative` (`party` or `enemy`) in the v2 contract. `ExplorationRoom.encounter_requested(initiative)`. `ExplorationRoom.chase_enabled`. `RankedArena.set_lighting(light, brightness)` and `light_band(light)`. `CombatFeedback.set_closeups_enabled`.
- **Known limitations / remaining work:** Human G1 metrics are unmeasured. The client reports the initiative, so P5 online play must re-verify it on the server. Arena text dims in pitch light. Close-up sprites are unlit.
- **Blockers:** None.
- **Decisions made during execution:** Owner, 2026-11-25: no tuning; foes chase and striking first decides the opening; Settings panel; close-ups; one area light per band; close #257 without logged sessions.
- **Downstream implications:** Gate #78 records G1 = pass, human data owed. P5 online authority must validate the approach initiative.
- **Next exact action:** None. Gate #78.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; no prerequisite contexts; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| — | — |
