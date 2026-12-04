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
- **Branch:** feature/445-p15-play-01 (merged #489); feature/445-p15-play-02 (story, merged #490); feature/445-p15-play-03 (battle stage, merged #491); feature/445-p15-play-04 (audio, merged #492); feature/445-p15-play-05 (Ossuary stations, UI cue)
- **PR:** #489, #490, #491, #492 (merged); fifth PR: Ossuary station display and title confirm cue (this branch)
- **Last verified commit:** 1e5e6219
- **Merged commit:** cbfb4c34 (#489), b47e8af5 (#490), 5e83b786 (#491), 1e5e6219 (#492)
- **Work completed:** PR 1 (#489): expedition surface in `web-game/src/play/` (exploration, combat, result) driven by rules views. `Timeline` presents events in order, with skip, hidden-tab and next-reply fast-forward. Cues for light, stress tiers, intents, journal and result. Content names come from the core and canto1 tables (`display`). `?seed=N` test seed; `tools/e2e-play.mjs`. PR 2: New Game opens the `campaign` route, a port of canto_campaign.gd. It has zones Z0–Z5 painted from the terrain modules, props and the guild hall plate (`src/render/canto-map.ts`); prologue triggers T01–T15 and zone geometry (`src/play/story.ts`); dialogue with choices; the guild named on the service via sign-in and guild, with a return path; and the five contracts on the expedition surface, with room dialogues, aftermath and the Tidewarden ending, epilogue and hook. The worker journals an Ossuary clock per command. `?layout=N` and `?test` test options. `tools/e2e-campaign.mjs`. PR 3: the battle stage `src/render/battle.ts` (ranked_arena.gd) above the combat HUD. It draws class and enemy combat sheets (`fighter.*` from the .tres sheets, `foe.*` from enemy_art.json via a new exporter kind `enemyArt`) with the Godot placeholder fallback, bosses at 2x within the stage, and attack/hit/death/rank/last-breath/turn cues per event. Art loads per fight. PR 4: `src/render/audio.ts` ports audio_mix.gd (beds with fades, heartbeat, scene/exploration/combat/boss/result music, event, hit, status, item, skill and intent cues, settings volumes, first-gesture start). `src/render/loading.ts` ports loading_screen.gd (region art, 6 s tips, real progress). Audio is exported untranscoded to generated/audio, streamed, and never pinned offline. PR 5: `src/play/station.ts` ports the exploration_hud.gd station prompt and button (timed steps and live windows, the countdown from view `remaining_ms`/`window_ms`, the button held until open, missed-window retry, station_target labels); a station without input sends `ossuary_operation` as Godot does; `t()` fills `%02d`; the title menu plays u02-confirm (runtime_boot.gd).
- **Files changed:** PR 1: web-game/src/play/*, src/features/local/local-screen.ts, src/local/*, src/shared/i18n.ts, strings, styles.css, eslint.config.js, package.json, CONVENTIONS.md §7, tools/e2e-play.mjs, tools/e2e-local.mjs; evidence p15-play/. PR 2: src/features/local/campaign-screen.ts, src/play/story.ts(+test), src/render/canto-map.ts, src/render/assets.ts, src/app/router.ts, src/shared/screen.ts, src/features/{title,guild}/*, src/local/{protocol,rules.worker,save-store,session}.ts, rules BrowserRules.java (setClock, setCantoLayout), tools/{assets.json,export-assets.mjs,e2e-campaign.mjs}, strings, styles.css, package.json, CONVENTIONS.md §7; evidence p15-campaign/. PR 3: src/render/{battle,fighter-art}.ts(+test), src/play/expedition.ts, tools/{assets.json,export-assets.mjs,e2e-campaign.mjs}, styles.css; evidence p15-battle/. PR 4: src/render/{audio,loading}.ts(+test), title/local/campaign screens, src/play/expedition.ts, tools/assets.json, vite.config.ts, public/sw.js, strings, styles.css; evidence p15-audio/. PR 5: src/play/station.ts(+test), src/play/expedition.ts, src/shared/i18n.ts, src/features/title/title-screen.ts, tools/{station-check.mjs,e2e-play.mjs,assets.json}, package.json, CONVENTIONS.md §7; evidence p15-station/.
- **Tests run and results:** `validate_local.py --web-only` PASS (32 unit tests; rules-check MATCH for the campaign traces); `e2e-campaign.mjs` PASS on 3 consecutive runs (15 triggers in order, guild named on the Java stack, 5 contracts equal the campaign.jsonl event streams with full_extraction, ending/epilogue/hook played); `e2e-play.mjs` 9/9; `e2e-local.mjs` 12/12; `e2e.mjs` all PASS; PR 3: validate PASS (34 unit tests), e2e-campaign PASS with stage clips counted per fought contract (99/46/43/59), e2e-play 9/9, e2e-local 12/12; PR 4: validate PASS (36 unit tests), e2e-campaign PASS with music beds checked at title/Z0/Z5/each boss/ending, 507 cues, 50 files fetched, loading screen shown; e2e-play 9/9, e2e-local 12/12, e2e all PASS; PR 5: station-check 20/20 probes agree with the rules (layouts 5 and 7, incl. a missed window), e2e-play 10/10 (new ossuary-station), e2e-local 12/12, e2e all PASS, e2e-campaign PASS, 40 unit tests
- **AC status:** AC1–AC5 evidenced: AC1 (p15-campaign, p15-battle, p15-audio, p15-station): Canto I story, boss routes and campaign entered, explored and finished; character/enemy/boss art, audio beds and cues, loading transitions and the timed stations come from the mapped content. AC2–AC5 (p15-play, p15-campaign).
- **Final interfaces and contracts:** `playExpedition(host, reply, animate)` in src/play/expedition.ts; `Timeline.play/skip`; journal `data-event`/`data-seq`, buttons `data-command` (CONVENTIONS §7). Route `campaign`; `sessionStorage` keys `luna.campaign.detour` (story state across sign-in) and `luna.campaign.guild` (name handed back by the guild screen when `next === 'campaign'`). Worker open op `layout?`, send op `at?`; RunJournal `times?` (Ossuary clock per journal entry). `BrowserRules.setClock(ms)` and `setCantoLayout(n)`. `stationCue(station, room, elapsed)` and `stationTarget` in src/play/station.ts; station button `[data-station]`, prompt `#station`. `audio()` (place/event/play) and `showLoading(parent, region, steps)` in src/render.
- **Known limitations / remaining work:** Visual polish not required by the AC, left for the GATE #455 parity review: stage lights, cinematics, status-effect overlays and boss environments; Tidewarden grotto art behind the ending; polygon terrain and NPC art; dust vial shader on the loading bar. The combat HUD's hover/cancel/error cues are ranked-only in Godot and go with ONLINE #449. Audio is untranscoded (DEPLOY #454). Story flags live in the page only, as on desktop.
- **Blockers:** none
- **Decisions made during execution:** The story uses audio_mix.gd SCENES beds that Godot defines but its campaign never places (prologue for Z0–Z4, guild for Z5, ending/epilogue for the aftermath); otherwise the title music would play through the story. Audio is shipped untranscoded (no encoder in the toolchain), streamed and excluded from the offline pin list; offline play is silent for audio not yet fetched.
- **Downstream implications:** #454 DEPLOY: dist is ~127 MB including 92 MB of audio; transcode to Opus before hosting. #450 SYSTEMS: the settings screen's volume sliders drive audio() through onSettingChange.
- **Next exact action:** Merge PR 5, set DONE and close #445; then #449 ONLINE
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; ISSUE-0442.md; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-12-05 | First PLAY PR: expedition and combat surface with fixture-parity e2e |
| 2026-12-05 | Second PLAY PR: Canto I story campaign with full-campaign e2e against the baseline |
| 2026-12-05 | Third PLAY PR: battle stage with class/enemy/boss sheets |
| 2026-12-05 | Fourth PLAY PR: audio mixer and loading screen |
| 2026-12-05 | Fifth PLAY PR: Ossuary station display and title confirm cue; AC1 complete |
