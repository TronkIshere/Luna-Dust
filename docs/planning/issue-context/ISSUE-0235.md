<!-- issue-context
issue: 235
key: P4-GD-01
schema: 1
generated: 2026-11-25
-->
# Issue #235 — P4-GD-01: execution context

> Execution and handoff packet for [#235](https://github.com/TronkIshere/Luna-Dust/issues/235). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 235 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#235](https://github.com/TronkIshere/Luna-Dust/issues/235) |
| Title | [P4-GD-01] Expedition difficulty tiers, experience by tier, level-based willingness and daily recruits |
| Key | `P4-GD-01` |
| Phase | P4 — Prototype Integration and Fun Validation ([plan](../phases/P4_PROTOTYPE_VALIDATION.md)) |
| Workstream | Gameplay design and rules |
| Type | implementation |
| Estimate | — (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-25 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** Players must not be able to farm easy expeditions without limit. That would inflate Dust and break the later trade economy (ECONOMY_AND_ITEMS). Difficulty should follow the company's growth, and characters should react to it.
- **Expected result:** 
- **Contribution to the phase:** Playtest with 30–60 people and decide G1. No new systems and no content production.

**Included**

- (see issue)

**Excluded**

- (see issue)

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P4:** Playtest with 30–60 people and decide G1. No new systems and no content production.
- Godot 4.x (latest stable at project start, pinned; edition per ADR-02), desktop first ([TECHNICAL_ARCHITECTURE §2](../../TECHNICAL_ARCHITECTURE.md)).
- `SceneRouter` autoload; a session abstraction with a local session (prototype/tests/simulator) and a remote session (Java backend); presentation code is identical for both.
- Event-driven presentation: presenters animate domain events from a queue and never compute outcomes. UI uses Control scenes and one shared Theme.
- Client language GDScript and/or C# is ADR-02; do not assume it before #31 is closed.
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.

**Authoritative documents referenced by this issue** (read only the named sections):

- [docs/ECONOMY_AND_ITEMS.md](../../ECONOMY_AND_ITEMS.md)
- [docs/GAME_DESIGN_DOCUMENT.md](../../GAME_DESIGN_DOCUMENT.md) — §7.3

## D. Prerequisites and upstream context

**Direct hard prerequisites:** none. The issue is subject only to its phase entry criteria.

## E. Current technical state

Snapshot at generation (2026-11-25); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** existing top-level code/config directories: `game/`, `server/`, `content/`, `contracts/`, `tools/`, `.github/`
- **Expected locations (PLANNED, illustrative until the architecture baseline #37):** `game/` (Godot project: `assets/`, `scenes/`, `src/`).
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.

## F. Architecture and contracts

| Decision | Topic | Decision issue(s) | Status at generation | Relation to this issue |
|---|---|---|---|---|
| ADR-01 | Rules execution boundary (A: Java-authoritative + thin client; B: Godot logic + Java validation with shared spec and conformance vectors; C: A + non-authoritative preview mirror) | [#30](ISSUE-0030.md) `P1-ADR-01` | CLOSED on GitHub — read the recorded decision | Not upstream: do not assume its outcome; keep the work neutral to it |
| ADR-02 | Godot client language(s): GDScript / C# | [#31](ISSUE-0031.md) `P1-ADR-02` | CLOSED on GitHub — read the recorded decision | Not upstream: do not assume its outcome; keep the work neutral to it |
| ADR-03 | Client/server contract: commands, events, state, previews (v0 in P1, then change notes) | [#32](ISSUE-0032.md) `P1-ADR-03` | CLOSED on GitHub — read the recorded decision | Not upstream: do not assume its outcome; keep the work neutral to it |

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Contracts and ownership:**

- Client/server contract (ADR-03): v0 from #32 `P1-ADR-03`, v1 from #48 `P2-RL-03`; changes only via a change note approved by client and rules owners (GITHUB_WORKFLOW §7).

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.
- Outcomes are reproducible: same seed + commands → identical state hash; visuals never change outcomes.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 235 --json state,title` and `gh api repos/{owner}/{repo}/issues/235/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/235-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c feature/235-p4-gd-01 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Confirm the contracts in §F exist on `master` and match what this issue needs (`contracts/`, content schemas, APIs). If one is missing or contradicts §D, stop and record it (change note or new issue) instead of inventing it.
7. Implement only the **Included** scope (§B). Out-of-scope discoveries become new issues.
8. Write the tests named in §I/§J with the code; run them locally, then in CI.
9. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 235 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
10. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P4-GD-01] …" --body "Closes #235 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; `docs/ECONOMY_AND_ITEMS.md`, `docs/GAME_DESIGN_DOCUMENT.md`.
- **Create / deliver:** —
- **Modify (documentation):** none required beyond §M of this document.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0235.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | The authority accepts `start_run` only with a tier and a party whose members are all willing. Unwilling members are rejected with a documented reason, and tests list each case. | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 2 | A Medium expedition with a level 1–3 member emits a fear line event, and the expedition proceeds. | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 3 | Surviving members gain experience by tier and level up with GDD §7.3 gains, up to level 10. Settlement persists it. | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 4 | Each Week offers 4 random recruits. Hire and dismiss work, the roster limit is enforced, and errors are documented. | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 5 | Tier scaling and the enemy types added per tier come from content data. The simulator reports bands per tier. | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 6 | The wire v2 change note is approved, and contract fixtures pass in Java and Godot. | Review / sign-off by the named role | Linked review or comment from that role | An explicit approval from the named role (not the implementer) |
| 7 | The Sanctuary shows the tier choice, levels, experience, willingness and the fear line. The packaged loop validator passes. | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |

## J. Test and validation strategy

- Unit tests for every new rule, formula or branch named in the AC.
- Regression: existing suites stay green (a PR that turns a green suite red is reverted or fixed first).
- Presentation tests: event order, skip/speed/interruption; state hash unchanged with effects/accessibility toggles.
- **Tests/measurements named by the AC:** The authority accepts `start_run` only with a tier and a party whose members are all willing. Unwilling members are rejected with a documented reason, and tests list each case.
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
- **Branch:** `feature/235-p4-gd-01`
- **PR:** [#236](https://github.com/TronkIshere/Luna-Dust/pull/236)
- **Last verified commit:** —
- **Merged commit:** 1f0c4d7
- **Work completed:** Difficulty tiers in content and authority (enemy level, damage bonus, added enemy types); experience by tier with levels 1–10; willingness by level (refusal as `member_afraid` or `member_proud`, `fear_spoken` lines); 4 random Wayfarers per Week with `dismiss` and an 8-member roster limit; Sanctuary tier choice and level, experience and willingness display; tier-aware QA drivers and simulator (`--tier`, campaign picks the lowest tier no member refuses). The branch also carries the #231 death-source fix and the resting competent campaign agent from the paused #74 work.
- **Files changed:** `contracts/wire/schema.json` and README, `content/core/expedition.json` `tiers`, `CharacterRules` (cap 10), `ExpeditionContent`, `RankedSessions`, `LocalSettlement`, `ExpeditionSessions`, `ExpeditionSimulator`, `tools/sim/run.py` and README, `scripts/ci/contract_fixtures.py`, `validate_local.py`, new `TierTest`, `CharacterRulesTest`, `CoreLoopTest`, `ExpeditionSessionsTest`, Godot `ranked_combat.gd`, `sanctuary_screen.gd`, `exploration_hud.gd`, QA driver, `sanctuary_screen_test.gd`, GDD §3 and §7.3.
- **Tests run and results:** `validate_local.py` 5/5 (TierTest, contract fixtures in Java and Godot, golden replays, Godot tests and exports). Packaged Windows: `validate_core_loop.py` PASS (3 expeditions, 3 replays) and with `--render`; `validate_expedition.py` PASS (6 replays); `validate_slice.py --check-playtest-log` PASS. Simulator per tier (300 paired runs): Easy and an omitted tier reproduce the #69 digests exactly.
- **AC status:** 7/7 with evidence in the PR: refusals and reasons (TierTest), fear line (TierTest), experience and levels (TierTest, CharacterRulesTest), weekly recruits and roster limit (TierTest), content-driven scaling and simulator per tier, v2 change note and fixtures, Sanctuary UI and packaged loop.
- **Final interfaces and contracts:** v2: `start_run.tier`, `dismiss(recruit_id)`, `fear_spoken(member_id, line_id)`, reasons `member_afraid`, `member_proud` and `roster_full`, `companyMember.level`, `xp`, `xp_next` and `willingness`, Sanctuary `tiers` and `roster_limit`, up to 4 `recruits`, and optional `unit_died.source` (#231). Save rows gain `level` and `xp`, and older rows open at level 1. Content `expedition.json` `tiers`.
- **Known limitations / remaining work:** The tier numbers are provisional. #74 tunes them with the simulator per tier. More regions, roster-limit and recruit-level upgrades, and the final bark text are out of scope (see the issue).
- **Blockers:** none
- **Decisions made during execution:** An omitted tier is Easy, the unscaled base content, so earlier traces and digests stay valid. Odd levels raise the highest attribute below 20, so a level is reproducible. Attribute gains extend to level 9.
- **Downstream implications:** #74 tunes the per-tier encounters and bands. #73 metrics are unchanged. The G1 log is unchanged.
- **Next exact action:** None. Merged and closed.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; no prerequisite contexts; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| — | — |
