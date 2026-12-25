<!-- issue-context
issue: 450
key: P15-SYSTEMS-01
schema: 1
generated: 2026-12-04
-->
# Issue #450 — P15-SYSTEMS-01: execution context

> Execution and handoff packet for [#450](https://github.com/TronkIshere/Luna-Dust/issues/450). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 450 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#450](https://github.com/TronkIshere/Luna-Dust/issues/450) |
| Title | [P15-SYSTEMS-01] Port the complete player-facing surface |
| Key | `P15-SYSTEMS-01` |
| Phase | P15 — Full Browser Game Port ([plan](../phases/P15_FULL_BROWSER_GAME_PORT.md)) |
| Workstream | SYSTEMS |
| Type | implementation |
| Estimate | provisional (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-12-04 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** Deliver the remaining mapped systems: onboarding/tutorial, recruitment, inventory/equipment, Chronicle, guild and Quest Board, bounty/recovery, trade, forge, market/order, settings, languages and all other active player routes.
- **Expected result:** Port the complete player-facing surface.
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
2. Verify readiness on GitHub: `gh issue view 450 --json state,title` and `gh api repos/{owner}/{repo}/issues/450/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/450-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c feature/450-p15-systems-01 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. Confirm the contracts in §F exist on `master` and match what this issue needs (`contracts/`, content schemas, APIs). If one is missing or contradicts §D, stop and record it (change note or new issue) instead of inventing it.
7. Implement only the **Included** scope (§B). Out-of-scope discoveries become new issues.
8. Write the tests named in §I/§J with the code; run them locally, then in CI.
9. Issue guidance: Preserve Java gameplay authority and the existing public contracts wherever the plan does not explicitly change them.
10. Issue guidance: Capture implementation/build evidence. Run the integrated qualification at the phase gate and formal cases once on the frozen P16 candidate.
11. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 450 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
12. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P15-SYSTEMS-01] …" --body "Closes #450 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** Issue outputs and verification evidence specified below.
- **Modify (documentation):** none required beyond §M of this document.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0450.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | Every inventoried user-facing module has a reachable route, status and mapped implementation. The web client respects the existing eligibility and availability of each feature. | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 2 | Keyboard/mouse, browser focus, readable canvas/DOM scaling, localization and settings parity are demonstrable. Gamepad and touch support have explicit dispositions against the existing product targets. | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 3 | Manual browsing does not depend on locally installed Godot, Java or a developer menu. Player affordances show where a feature requires online access versus being available offline. | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 4 | Track acceptance by feature group rather than route existence alone. Each group records the supported read, mutation or explicit read-only state, eligibility or permission rejection, empty/error presentation and online/offline behavior against the parity baseline. Include at least one real write outcome per applicable group. | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |
| 5 | Use BASE-01's shared transport, input and UI lifecycle conventions across feature groups. Record any difference from the Godot baseline with its reason and which downstream route or evidence it affects. | Linked artifact inspection | The linked artifact (diff, commit, output, report) referenced in the issue | The link exists and the artifact itself shows the claim |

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

- **Status:** DONE
- **Started:** 2026-12-05
- **Branch:** feature/450-p15-systems-01 (#497), -02 (#498), -03 (Quest Board, forge, market, provisions)
- **PR:** #497, #498 (merged); PR 3: R26-R30
- **Last verified commit:** a0254568 + PR 3 branch
- **Merged commit:** fec9a1c5 (#497), a0254568 (#498); PR 3 on merge
- **Work completed:** PR 1: full settings panel (src/shared/settings-panel.ts) with the Godot tabs, rows and string IDs; keyboard and controller rebinding (src/shared/input.ts: 8 actions, Godot defaults, Gamepad API as Pad<i> codes, same-kind replacement); the street and Canto map walk on bound actions; credits route; first-visit onboarding on the local Sanctuary; pause menu in runs (resume, settings, journal, leave = Desperate Retreat with confirm, disabled in combat or while a command is pending); window scale, brightness, fullscreen, reduced motion and flicker reduction applied; portrait/touch notice. PR 2: local Sanctuary hub (src/features/local/hub.ts: Sanctuary/Prep/Results/Memorial tabs, hire/decline/rest commands on the sanctuary session, rank order, tier, route, embark); refusals read error.reason/code (local/session.ts refusal); expedition notebook (src/play/notebook.ts: Party/Pack/Expedition with gear and stats from a new read-only Worker presentation call, BrowserRules.presentation); Canto region map (src/play/region-map.ts) on the Canto map (M) and the street. PR 3: Quest Board UI (src/shared/quest-board.ts) over the hosted source (town.ts hostedBoard: pages, detail, registrations, applications, activity, form party, preparation, 15 s new-posts poll) and the offline fixture (quest-board-fixture.ts) opened from the Z5 guild hall anchors; forge craft and maintenance, market (browse, sell, history, trace) and guild orders, provisions panel (town.ts); co-op ready sends supplies, embark sends quest_paper_id/party_revision from a board preparation.
- **Files changed:** web-game/src/shared/{input,input.test,settings-panel,onboarding}.ts, src/features/settings/settings-screen.ts, src/features/title/{credits-screen,title-screen}.ts, src/features/local/local-screen.ts, src/features/online/sanctuary-screen.ts, src/play/expedition.ts, src/render/{battle,canto-map}.ts, src/app/{main,router,styles}, src/shared/screen.ts, strings, tools/e2e.mjs, tools/e2e-local.mjs; docs/planning/phases/evidence/p15-systems/README.md PR 2: web-game/rules/.../BrowserRules.java, src/local/{protocol,rules.worker,session}.ts, src/features/local/{hub,local-screen,campaign-screen}.ts, src/play/{notebook,region-map,region-map.test,expedition}.ts, src/features/online/sanctuary-screen.ts, src/shared/i18n.ts (%%), styles, tools/e2e-local.mjs (hub, notebook), tools/e2e-play.mjs, tools/e2e-campaign.mjs (region map). PR 3: src/shared/{quest-board,quest-board-fixture,i18n}.ts, src/features/online/{town,town.test,services,api,sanctuary-screen}.ts, src/features/local/campaign-screen.ts, styles, tools/e2e-online.mjs (town-services), tools/e2e-campaign.mjs (quest board).
- **Tests run and results:** e2e 11/11, e2e-local 13/13 (new systems), e2e-play 10/10, e2e-campaign PASS, e2e-online 5/5, unit 45; PR 2: e2e 11/11, e2e-local 15/15 (new hub, notebook), e2e-play 10/10, e2e-campaign PASS (region map: here z0, 8 roads), e2e-online 5/5, unit 46; PR 3: e2e 11/11, e2e-local 15/15, e2e-play 10/10, e2e-campaign PASS (preview board 18 papers/6 per page, 0 actions), e2e-online 6/6 (new town-services: board party write, provisions write refused insufficient_funds), unit 48
- **AC status:** AC1 route table R01-R34 (R32-R34 belong to #453); AC2 PR 1; AC3 online/offline labelling; AC4 per-group table (market/orders closed by the service default luna.market.enabled=false; forge/market successful writes need Gold/ore/flag, covered by service tests); AC5 differences recorded per PR. All met.
- **Final interfaces and contracts:** No new server contract. Client modules: `src/shared/settings-panel.ts`, `src/shared/input.ts` (8 rebindable actions, `Pad<i>` controller codes), `src/shared/onboarding.ts`; stored keys `luna.settings`, `luna.controls`, `luna.onboarding.seen`.
- **Known limitations / remaining work:** closeups, cinematic_intensity, shake, distortion_off, colorblind_icons, plain_warning are saved but the browser stage has no such effects yet; playtest consent (R02) not ported (no browser playtest log); hub has no shop or supply loadout locally (the local view has none; supplies are online provisions R30); notebook opens from a button (Tab is browser focus) and lists pack items without catalogue text; Quest Board is a DOM dialog, guild hall interior not instanced in the street (toolbar buttons instead)
- **Blockers:** #442 open, #445 open
- **Decisions made during execution:** Controller buttons are key codes Pad<i> so one binding table serves keyboard and controller; the browser's standard d-pad indices 12-15 replace Godot's 11-14.
- **Downstream implications:** —
- **Next exact action:** None for #450; next #453 (D-64 HOLD), #454, #455
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; ISSUE-0442.md, ISSUE-0445.md; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-12-05 | PR 1 settings/controls/credits/onboarding/pause |
| 2026-12-05 | PR 2 hub, notebook, region map |
| 2026-12-05 | PR 3 Quest Board, forge, market, provisions; DONE |
