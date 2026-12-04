<!-- issue-context
issue: 434
key: P15-AUDIT-01
schema: 1
generated: 2026-12-04
-->
# Issue #434 — P15-AUDIT-01: execution context

> Execution and handoff packet for [#434](https://github.com/TronkIshere/Luna-Dust/issues/434). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 434 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#434](https://github.com/TronkIshere/Luna-Dust/issues/434) |
| Title | [P15-AUDIT-01] Read and map the Godot source |
| Key | `P15-AUDIT-01` |
| Phase | P15 — Full Browser Game Port ([plan](../phases/P15_FULL_BROWSER_GAME_PORT.md)) |
| Workstream | AUDIT |
| Type | research |
| Estimate | provisional (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-12-04 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** Read `game/project.godot`, export presets, launch scenes, autoloads, active `.tscn/.tres`, GDScript, shaders, localization, audio and assets before implementation. Trace native runtime, Java entry points, contracts and reachable screens; separate developer fixtures from player-facing behavior.
- **Expected result:** Read and map the Godot source.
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

**Direct hard prerequisites:** none. The issue is subject only to its phase entry criteria.

## E. Current technical state

Snapshot at generation (2026-12-04); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** existing top-level code/config directories: `game/`, `server/`, `content/`, `contracts/`, `tools/`, `.github/`
- **Paths named by the issue:**
  - `game/ending` — PLANNED (not yet created)
  - `game/project.godot` — EXISTS
  - `game/src/session` — EXISTS
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.

## F. Architecture and contracts

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 434 --json state,title` and `gh api repos/{owner}/{repo}/issues/434/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/434-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c research/434-p15-audit-01 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Use only references marked VERIFIED by #9 `P1-REF-01` (or verify them yourself in that issue's format). Read-only: no forks, PRs or issues on external projects; copyleft code is study-only.
7. Cite file paths and the commit SHA studied; separate "learn" from "do not copy".
8. Write the note at the deliverable path following RESEARCH_AND_REFERENCE_PLAN §3.
9. Issue guidance: Preserve Java gameplay authority and the existing public contracts wherever the plan does not explicitly change them.
10. Issue guidance: Capture implementation/build evidence. Run the integrated qualification at the phase gate and formal cases once on the frozen P16 candidate.
11. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 434 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
12. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P15-AUDIT-01] …" --body "Closes #434 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** Issue outputs and verification evidence specified below.
- **Modify (documentation):** none required beyond §M of this document.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0434.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; production paths (`game/`, `server/`, `content/`, `contracts/`): prototypes stay on the research branch; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | Inventory each reachable route from `boot.tscn` to game/ending, and assign each a source path, Java/contract dependencies, assets, web destination and an owning issue. Include settings/inputs, portrait/UI scaling, mobile interaction scope, online/offline and accessibility. | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 2 | The inventory explicitly maps `game/src/session/{local_runtime,local_session,remote_session,wire_contract}.gd`, expedition/campaign, Sanctuary/Quest Board/trade/forge, and remaining user-facing modules to KEEP DATA, PORT, REUSE JAVA or DEV-ONLY, with evidence. | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 3 | Every Godot engine-dependent behavior that affects visuals or browser deployment is noted: process launch, filesystem, input, shader, audio, reconnect and asset import rules. Record representative screenshots/replays for parity comparison. | Visual capture | Screenshots/captures attached to the PR | Captures cover every case named in the criterion |
| 4 | Freeze the parity baseline by commit, Java API/wire schema and Canto pack version. Inventory each route against that baseline with the visible outcome, persisted effects and evidence needed to confirm parity. Include both normal and recovery paths, such as retreat through roster, inventory and the next embark. | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 5 | Refresh the source inventory against the completed P14 baseline. Mark each wallet feature as player-facing, program-only or restricted by the release decision. Identify which Java endpoints and client surfaces need implementation before the corresponding browser route can be accepted. | Decision record inspection | Dated entry in the decision document + the decision owner's comment/approval link | The record exists, names the decision-maker role and date, and states the decision exactly |

## J. Test and validation strategy

- No automated tests. Verification = every claim cites a verified source file and commit.
- **Tests/measurements named by the AC:** Every Godot engine-dependent behavior that affects visuals or browser deployment is noted: process launch, filesystem, input, shader, audio, reconnect and asset import rules. Record representative screenshots/replays for parity comparison.
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** none
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** —
- **Downstream consumers (wait for this issue):** [#437](ISSUE-0437.md) `P15-ADR-01`
- **Readiness at generation:** all hard prerequisites closed — confirm acceptance, then Ready.
- **Independence:** can start now against the current contracts (no hard prerequisites).

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] Each AC has linked evidence and any unresolved scope is recorded.
- [ ] Required checks at the appropriate review or phase gate are recorded.
- [ ] Document the resulting contracts, limitations and handoff in §M.

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** 2026-12-04
- **Branch:** `research/434-p15-audit-01`
- **PR:** see the issue (squash merge of that PR into master)
- **Last verified commit:** `c43fa439`
- **Merged commit:** squash merge of that PR into master
- **Work completed:** Read the Godot project (project.godot, export presets, 14 scenes, 129 scripts, 9 shaders, i18n, audio buses, assets) and the Java entry points it calls. Wrote the single P15 parity inventory: baseline freeze, 34 player routes with sources, Java/contract dependencies, assets, web destination and owner, outcomes and persisted effects incl. recovery paths, module dispositions, settings/input/scaling/mobile/accessibility, engine-dependent behavior, wallet features against P14 and D-64. Built the reference package from the baseline and recorded captures and seeded replays.
- **Files changed:** `docs/planning/phases/P15_SOURCE_INVENTORY.md` (new); `docs/planning/phases/evidence/p15-baseline/**` (captures, campaign traces, expedition traces and replays, README); this §M.
- **Tests run and results:** `validate_local.py --godot-only` PASS (scratch APPDATA, PYTHONIOENCODING=utf-8); `package_local.py` PASS; `capture_screens.gd` PASS; `validate_canto_campaign.py --render` PASS; `validate_expedition.py --render`: 6/6 cases PASS and replay, final distinct-route check FAIL (finding). `check_links.py` and `issue_context.py check --issue 434 --offline` pass.
- **AC status:** 5/5 verified: AC1 [§3, §6](../phases/P15_SOURCE_INVENTORY.md#3-route-inventory); AC2 [§5](../phases/P15_SOURCE_INVENTORY.md#5-module-dispositions); AC3 [§7, §8](../phases/P15_SOURCE_INVENTORY.md#7-engine-dependent-behavior-that-affects-the-port) + [captures](../phases/evidence/p15-baseline/README.md); AC4 [§1, §4](../phases/P15_SOURCE_INVENTORY.md#4-visible-outcome-persisted-effects-and-parity-evidence); AC5 [§9](../phases/P15_SOURCE_INVENTORY.md#9-wallet-features-against-the-p14-baseline) against the recorded D-64 decision.
- **Final interfaces and contracts:** Parity baseline `c43fa439`: wire schema SHA-256 `3943462c…dbc4cc`, packs core v1 / canto1 v1, runtime content hash `55f1bd4a…c5e0`. Route IDs R01–R34 are the keys downstream issues report against.
- **Known limitations / remaining work:** Online town captures (R20–R25) are older P6 references; P15-ONLINE-01 retakes them. Master is still changing `game/`; GATE must diff from `c43fa439`.
- **Blockers:** none
- **Decisions made during execution:** None. Wallet classification follows D-64 as recorded.
- **Downstream implications:** #437 decides the local-rules reuse path (§5, §10: plain JDK, `com.sun.net.httpserver` only in RuntimeServer), lighting/normal maps and audio budget (§7). #444 must handle the online guild-naming step inside New Game and carry the durable local save `settlements-v1.json` (receipts and company) into the browser; only the run in progress is memory-only. #453 owns the Java endpoints listed in §9 for sale, on-chain orders and character records.
- **Next exact action:** None; #437 can start.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; no prerequisite contexts; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-12-04 | Inventory and parity baseline written; reference package, captures and replays recorded at c43fa439. |
| 2026-12-04 | Correction (#437 spike): the local runtime does keep a durable save, `settlements-v1.json`; inventory §4, §7, §10 updated. |
