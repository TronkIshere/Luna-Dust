<!-- issue-context
issue: 445
key: P15-PLAY-01
schema: 1
generated: 2026-12-04
-->
# Issue #445 — P15-PLAY-01: execution context

> Execution and handoff packet for [#445](https://github.com/TronkIshere/Luna-Dust/issues/445). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 445 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#445](https://github.com/TronkIshere/Luna-Dust/issues/445) |
| Title | [P15-PLAY-01] Port Canto and combat presentation |
| Key | `P15-PLAY-01` |
| Phase | P15 — Full Browser Game Port ([plan](../phases/P15_FULL_BROWSER_GAME_PORT.md)) |
| Workstream | PLAY |
| Type | implementation |
| Estimate | provisional (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-12-04 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** Port playable exploration and turn-based combat behavior from the Godot reference, including light, intent, stress, loss, retreat and Chronicle outcomes.
- **Expected result:** Port Canto and combat presentation.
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

#### #442 `P15-BASE-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** Issue outputs and verification evidence specified below.
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #442 is CLOSED with accepted evidence; [ISSUE-0442.md](ISSUE-0442.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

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
2. Verify readiness on GitHub: `gh issue view 445 --json state,title` and `gh api repos/{owner}/{repo}/issues/445/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/445-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c feature/445-p15-play-01 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Confirm the contracts in §F exist on `master` and match what this issue needs (`contracts/`, content schemas, APIs). If one is missing or contradicts §D, stop and record it (change note or new issue) instead of inventing it.
7. Implement only the **Included** scope (§B). Out-of-scope discoveries become new issues.
8. Write the tests named in §I/§J with the code; run them locally, then in CI.
9. Issue guidance: Preserve Java gameplay authority and the existing public contracts wherever the plan does not explicitly change them.
10. Issue guidance: Capture implementation/build evidence. Run the integrated qualification at the phase gate and formal cases once on the frozen P16 candidate.
11. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 445 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
12. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P15-PLAY-01] …" --body "Closes #445 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** Issue outputs and verification evidence specified below.
- **Modify (documentation):** none required beyond §M of this document.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0445.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | Entire current Canto I content can be entered, explored and finished with supported outcomes. Story, boss routes, UI cues, audio and transitions come from the mapped content. | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 2 | Client sends typed commands and animates authoritative transitions; browser frames, prediction and reconnect never determine or change combat outcome, rewards or permanent loss. | Demonstrated behaviour (test or recorded run) | Test output or a recorded run of the stated behaviour | The behaviour occurs exactly as worded, including the negative cases named |
| 3 | Reference output shows matching party setup, encounter/retreat and settlement using the existing replay/fixture IDs. Include readable light/stress/intent cues and state after failure. | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 4 | Apply authoritative snapshots and events in sequence even when animation, background tabs, reconnect or reload interrupt presentation. On a new snapshot, cancel or fast-forward obsolete presentation without reissuing gameplay commands. A mid-turn reload restores current legal actions. | Demonstrated behaviour (test or recorded run) | Test output or a recorded run of the stated behaviour | The behaviour occurs exactly as worded, including the negative cases named |
| 5 | Attach parity evidence for retreat or defeat through the server settlement result, roster, inventory and next available action. Keep visual transitions separate from command submission and durable consequences. | Measurement against the stated threshold | Measurement output or report table with raw numbers and the method | Measured value meets the threshold exactly as worded |

## J. Test and validation strategy

- Unit tests for every new rule, formula or branch named in the AC.
- Regression: existing suites stay green (a PR that turns a green suite red is reverted or fixed first).
- **Tests/measurements named by the AC:** Reference output shows matching party setup, encounter/retreat and settlement using the existing replay/fixture IDs. Include readable light/stress/intent cues and state after failure.
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#442](ISSUE-0442.md) `P15-BASE-01` (OPEN)
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** —
- **Downstream consumers (wait for this issue):** [#449](ISSUE-0449.md) `P15-ONLINE-01`, [#450](ISSUE-0450.md) `P15-SYSTEMS-01`, [#454](ISSUE-0454.md) `P15-DEPLOY-01`
- **Readiness at generation:** NOT READY — 1 hard prerequisite(s) open: #442.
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
- **Branch:** feature/445-p15-play-01 (first PR: expedition and combat surface)
- **PR:** first PR: expedition surface (this branch); more PRs follow
- **Last verified commit:** —
- **Merged commit:** —
- **Work completed:** Expedition surface in `web-game/src/play/` (exploration, combat, result) driven by rules views; `Timeline` presents events in order with skip, hidden-tab and next-reply fast-forward; cues for light, stress tiers, intents, journal and result (ported from combat_journal.gd, exploration_hud.gd, stress_presentation.gd, ranked_combat.gd); content names from the core and canto1 tables (`display`); `?seed=N` test seed for local play; `tools/e2e-play.mjs`.
- **Files changed:** web-game/src/play/*, src/features/local/local-screen.ts, src/local/{session,protocol,rules.worker}.ts, src/shared/i18n.ts, strings, styles.css, eslint.config.js, package.json, CONVENTIONS.md §7, tools/e2e-play.mjs, tools/e2e-local.mjs; evidence docs/planning/phases/evidence/p15-play/
- **Tests run and results:** `validate_local.py --web-only` PASS (29 unit tests); `e2e-play.mjs` 9/9 (5 seeds + desperate retreat match the fixture event streams, reload mid-turn, defeat, hidden tab); `e2e-local.mjs` 12/12
- **AC status:** AC2, AC3, AC4, AC5 evidenced for expedition runs (p15-play/README.md); AC1 open: Canto I story campaign, art scenes, audio and transitions
- **Final interfaces and contracts:** `playExpedition(host, reply, animate)` in src/play/expedition.ts (host: body, signal, send, say, done); `Timeline.play/skip`; journal entries carry `data-event` and `data-seq`; command buttons carry `data-command` (CONVENTIONS §7)
- **Known limitations / remaining work:** Story campaign (R07, R09, R10), Phaser scenes with character/enemy/boss art, audio and transitions, timed Ossuary stations (plain action only so far)
- **Blockers:** none
- **Decisions made during execution:** —
- **Downstream implications:** —
- **Next exact action:** Merge the first PR, then port the Canto I campaign (canto_campaign.gd) onto the same surface
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; ISSUE-0442.md; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-12-05 | First PLAY PR: expedition and combat surface with fixture-parity e2e |
