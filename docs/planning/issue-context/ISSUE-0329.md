<!-- issue-context
issue: 329
key: P65-ART-03
schema: 1
generated: 2026-11-26
-->
# Issue #329 — P65-ART-03: execution context

> Execution and handoff packet for [#329](https://github.com/TronkIshere/Luna-Dust/issues/329). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 329 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#329](https://github.com/TronkIshere/Luna-Dust/issues/329) |
| Title | [P65-ART-03] 6.5.4 Redraw every character — one sheet each with distinct poses: the Awakened, recruits, story characters, NPCs, enemies and bosses |
| Key | `P65-ART-03` |
| Phase | P65 — Refactor Assets ([plan](../phases/P6_5_REFACTOR_ASSETS.md)) |
| Workstream | Art |
| Type | content |
| Estimate | L (≤ 3 person-weeks) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-26 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** > **Owner ruling D-53 (2026-11-26):** lighting is the game's job. Everything the game lights is drawn **neutral-lit** (form shading only; no baked scene light, cast shadow, rim, glow halo or tint). #328 adds them at runtime; normal maps and occluders are derived by tools, never generated. UI and icons keep the fixed upper-left light.

> **Owner ruling D-52 (2026-11-26):** art-pixel density may rise (draw at 2× or more, show at the D-43 world size on the detail layer; icons at 2×). Generate with the fewest runs: the batch plan and density table are `docs/planning/phases/P6_5_REFACTOR_ASSETS.md` §6a–§6b, and the team may change them when that lowers cost. Phase 6.5 is done by team members; a team member reviews each asset group and the owner's approval is not needed.

D-50. Phase 6 characters share one body template and differ only in colour. Every character is redrawn with Pixel Lab from the art bible v2 and the shared palette.
- **Expected result:** Every character has its own body language and sits in the lit scene.
- **Contribution to the phase:** Replace every Phase 6 placeholder asset (D-50) with Pixel Lab art (MCP) on one art bible v2, material palette and dynamic lighting. Opens after the P6 asset issues close; runs alongside P6; gate #332 before G2.
- **Feeds:** [#332](ISSUE-0332.md) `P65-GATE-01` (integration/acceptance checkpoint).

**Included**

- The Awakened (map, combat, wake), the 5 classes with recruit variants r1 and r2 (each a distinct person, not a recolour), Julian, Alice, the dust merchant, the old woman, the child, the 5 Sanctuary keepers
- Every Canto I enemy and boss (replaces the #295 shared placeholders), generated from `docs/art/specs/enemies.md`
- Per character one sheet with all poses: idle (with variants), move, attack, hit, collapse, recover, and every frame the game already reads (exploration 4 directions; combat idle_0, idle_1, ready, hit, dodge, guard, last_breath, death_0, death_1, victory)
- Distinct poses per character: stance, weight shift, shoulder tilt, arm motion, breathing rhythm, temperament
- Expression portraits from the art bible (replaces the #296 placeholders)
- Neutral-lit material and form shading per the bible and palette; no baked cast shadow, rim light or scene light (the game adds them, #328; D-53)

**Excluded**

- Skill icons and VFX (6.5.6)
- Changing a D-43 size

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P65:** Replace every Phase 6 placeholder asset (D-50) with Pixel Lab art (MCP) on one art bible v2, material palette and dynamic lighting. Opens after the P6 asset issues close; runs alongside P6; gate #332 before G2.
- The team authors story, characters, dialogue, music, final art and detailed worldbuilding (C-12). These issues track and integrate team work; Claude must not write canonical content.
- Canon tiers and Canon Bible ownership: D-32 (#101). Canto I envelope: D-34 (#100). Framework: [WORLD_AND_CANTOS §5](../../WORLD_AND_CANTOS.md).
- Provisional technical art spec D-36: 640×360, 16 px tiles, staged combat view (validated at G0); final art direction is the team's ([GAME_DESIGN_DOCUMENT §10](../../GAME_DESIGN_DOCUMENT.md)).
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.

## D. Prerequisites and upstream context

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #326 `P65-ART-01` 6.5.1 Art Bible v2 — one document for characters, three-quarter view, lighting and the asset inventory with generation groups | Hard dependency | One art bible that a generation run can follow without asking: who each character is and how they look, how the camera and light work, and which assets are generated together. | [ISSUE-0326.md](ISSUE-0326.md) | OPEN |
| #327 `P65-ART-02` 6.5.2 Material colour ramps — shared palette for stone, wood, cloth, skin, metal, water, crystal and emitted light | Hard dependency | One palette file the whole project uses, with a dark-to-light ramp per material plus shadow, highlight, rim-light and glow colours. | [ISSUE-0327.md](ISSUE-0327.md) | OPEN |
| #328 `P65-GD-01` 6.5.3 Dynamic lighting — light sources, glow, cast shadows and per-scene ambient for sprites and backgrounds | Hard dependency | Scenes lit by real light sources that fall the same way on characters, props and backgrounds. | [ISSUE-0328.md](ISSUE-0328.md) | OPEN |

#### #326 `P65-ART-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** `docs/ART_BIBLE.md` v2; `art/pixellab/README.md` (record format and batch list); `art/assets.json` with placeholder flags; validator placeholder report
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #326 is CLOSED with accepted evidence; [ISSUE-0326.md](ISSUE-0326.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #327 `P65-ART-02`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** `art/palette.json` v2, `art/pixellab/palette.png`, `game/assets/art/palette.tres`; Swatch capture `docs/planning/phases/evidence/P65_ART02_ramps.png`
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #327 is CLOSED with accepted evidence; [ISSUE-0327.md](ISSUE-0327.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #328 `P65-GD-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** `game/src/presentation/lighting/**`, light scenes, tests, captures
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #328 is CLOSED with accepted evidence; [ISSUE-0328.md](ISSUE-0328.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

**Inherited upstream context** (transitive; read §M of these only for the decisions/interfaces named — do not re-read the whole tree):

- [#297](ISSUE-0297.md) `P6-ART-06` — same workstream (ART): reuse its interfaces/findings; do not re-derive them.
- [#295](ISSUE-0295.md) `P6-ART-04` — same workstream (ART): reuse its interfaces/findings; do not re-derive them.
- [#294](ISSUE-0294.md) `P6-ART-03` — same workstream (ART): reuse its interfaces/findings; do not re-derive them.
- [#293](ISSUE-0293.md) `P6-ART-02` — same workstream (ART): reuse its interfaces/findings; do not re-derive them.
- [#292](ISSUE-0292.md) `P6-ART-00` — same workstream (ART): reuse its interfaces/findings; do not re-derive them.

## E. Current technical state

Snapshot at generation (2026-11-26); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** existing top-level code/config directories: `game/`, `server/`, `content/`, `contracts/`, `tools/`, `.github/`
- **Expected locations (PLANNED, illustrative until the architecture baseline #37):** `game/assets/cantos/canto_NN/`, `content/cantos/canto_NN/`.
- **Paths named by the issue:**
  - `docs/art/specs/enemies.md` — EXISTS
  - `docs/planning/phases/P6_5_REFACTOR_ASSETS.md` — EXISTS
  - `game/assets/art/characters` — EXISTS
  - `game/assets/art/portraits` — EXISTS
  - `tools/art/ingest.py` — EXISTS
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.

## F. Architecture and contracts

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.
- Canonical content is authored and approved by the team (C-12, D-32).

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 329 --json state,title` and `gh api repos/{owner}/{repo}/issues/329/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/329-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c feature/329-p65-art-03 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. **Team-authored content.** Claude must not create canonical story, characters, dialogue, music or final art. Claude may help with integration, validation tooling or checklists only when the content owner asks.
7. Track delivery against the confirmed budget/plan; run the content validation named in §J.
8. Issue guidance: Art bible v2 (from 6.5.1) and the shared palette (from 6.5.2) are binding for every asset. Tool: Pixel Lab through its MCP server, installed and run by a team member (D-53). Generated sheets go through `tools/art/ingest.py` before pxl fixes and validation (P6.5 plan §6c).
9. Issue guidance: One generation batch per character sheet; record prompt, seed and parameters in `art/pixellab/characters/<id>.json`.
10. Issue guidance: A team member reviews by group (heroes, story and town, each region's enemies and bosses); no owner approval needed (D-52).
11. Issue guidance: Phase rules: `docs/planning/phases/P6_5_REFACTOR_ASSETS.md` §11–§12.
12. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 329 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
13. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P65-ART-03] …" --body "Closes #329 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** Character sheets and portraits in `game/assets/art/characters/` and `game/assets/art/portraits/` with manifest entries without the placeholder flag (paths: `game/assets/art/characters`, `game/assets/art/portraits`)
- **Modify (documentation):** Art Bible v2 character section (checklist).
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0329.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | Every character in the art bible inventory has one sheet with the full pose set and no placeholder flag | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 2 | No two characters share a body template: a silhouette comparison across all sheets is attached and every recruit variant differs in build or stance, not only colour | Linked artifact inspection | The linked artifact (diff, commit, output, report) referenced in the issue | The link exists and the artifact itself shows the claim |
| 3 | Every frame the game reads still exists at its D-43 size (validator and the existing character tests pass) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 4 | Captures show each character in its scene under the 6.5.3 lighting | Visual capture | Screenshots/captures attached to the PR | Captures cover every case named in the criterion |
| 5 | A generation record exists for every sheet | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |

## J. Test and validation strategy

- Content validation (pack/ID/asset validation) in CI where it exists; sign-off by the named creative role.
- Asset/content validation in CI where it exists; walkthrough or sign-off by the content owner.
- **Tests/measurements named by the AC:** Every frame the game reads still exists at its D-43 size (validator and the existing character tests pass)
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#326](ISSUE-0326.md) `P65-ART-01` (OPEN), [#327](ISSUE-0327.md) `P65-ART-02` (OPEN), [#328](ISSUE-0328.md) `P65-GD-01` (OPEN)
- **Soft dependencies:** none
- **Can run in parallel with:** [#330](ISSUE-0330.md) `P65-ART-04`, [#331](ISSUE-0331.md) `P65-ART-05`
- **Integration point:** [#332](ISSUE-0332.md) `P65-GATE-01`
- **Downstream consumers (wait for this issue):** [#332](ISSUE-0332.md) `P65-GATE-01`
- **Readiness at generation:** NOT READY — 3 hard prerequisite(s) open: #326, #327, #328.
- **Independence:** runs independently once the prerequisites above are accepted, using only their recorded contracts; it must not depend on unmerged work.

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] All Acceptance Criteria above are checked, each with linked evidence (PR, test output, report or comment)
- [ ] Required tests and checks ran and passed (CI link), where applicable
- [ ] Deliverables exist at the stated locations
- [ ] Reviewed and approved by at least one person other than the author; asset groups reviewed group by group by a team member other than the generator, not sprite by sprite; no owner approval needed (D-52)
- [ ] Documentation updated: Art Bible v2 character section (checklist)
- [ ] Integration requirements satisfied (see Dependencies → Integration checkpoint)
- [ ] Issues listed under **Blocks** are notified with a comment when this issue is accepted
- [ ] Prompt, seed and parameters recorded for every generation batch (`art/pixellab/`)
- [ ] New audio needs found during this work are appended to `P6-AUD-00`
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0329.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** 2026-11-27
- **Branch:** `codex/329-character-art-review`, based on `e292d8b`. The prior movement slice used `codex/329-enemy-walk`.
- **PR:** [#364](https://github.com/TronkIshere/Luna-Dust/pull/364) for regular-enemy movement and [#381](https://github.com/TronkIshere/Luna-Dust/pull/381) for the portraits, recruit masters, authored NPC map sprites, prologue guest and recruit combat, base class sprites, and the T01 wake sequence.
- **Review build:** See the recorded tests and captures on PR #381.
- **Merged commit:** [db69bde](https://github.com/TronkIshere/Luna-Dust/commit/db69bded660a014dc9bc57aaeedd0a1472c3c2d6) for the full character handoff (#381). [69eff71](https://github.com/TronkIshere/Luna-Dust/commit/69eff71fa78dca283d863d327ed54fb9280c297b) for the completed movement slice (#364).
- **Work completed:** Recovered and repacked eight gothic-comic portrait strips (38 frames) for the Awakened, all five base classes, Julian and Alice. Added top-down movement to the ten regular Canto I encounters. Nine enemies have distinct four-frame loops in four cardinal directions, including crawling, shuffling, gliding and loping. Dust Root has a four-frame stationary shudder per its canon entry. Each sheet retains the approved idle master as a separate frame.
- **Files changed:** `game/assets/art/portraits/`, `art/pixellab/characters/portraits.json`, `game/assets/art/phase65/enemies/walk/`, enemy art mapping, art inventory, exploration playback, expedition tests, preview renderer and `tools/art/build_enemy_walk.py`.
- **Tests run and results:** The deterministic export check reproduced all ten atlases and SpriteFrames. Art validation checked 352 assets with zero errors. The 148 animation frames use each approved master palette, at most 16 colours per atlas. Godot 4.7.2 exercised all ten encounters, verified registered 32×48 loops and confirmed Dust Root still triggers combat when approached. `validate_local.py` passed the first ten check groups. The old art test expected static regular-enemy art, so the follow-up verified the new clips and retained the idle atlas interface. The Godot and online groups then passed on rerun, including both desktop exports and three online expeditions with matching server results. [96-frame Godot preview](../phases/evidence/P65_ART03_ENEMY_WALK.gif) shows four headings at 2× gameplay scale.
- **AC status:** Movement slice verified on master. The eight updated portraits keep the 96×96 cells and existing D-47 frame slots. The Godot character, combat HUD, ranked, stress and exploration inventory tests passed. [Godot portrait captures](../phases/evidence/P65_ART03_PORTRAITS.png) show every updated expression at 48 px. [Generation records and packing parameters](../../../art/pixellab/characters/portraits.json) trace each strip to the earlier ImageGen batches. The follow-up adds forty D-47 recruit portrait frames and three merchant expressions. All 19 Phase 6 portrait entries now have replacement art. [Godot shows the ten recruit masters and expression slots](../phases/evidence/P65_ART03_RECRUITS.png). [The B13 dialogue capture](../phases/evidence/P65_ART03_MERCHANT_DIALOGUE.png) shows the merchant after a choice. [Godot captures from Z1a, Z3 and Z4](../phases/evidence/P65_ART03_NPC_GAMEPLAY.gif) show the ten NPCs with their own idle gestures on the authored maps. The existing Sanctuary story anchors, paths and service locations are covered by the map suite. [Godot render of the five direction sets](../phases/evidence/P65_ART03_NPC_WALK.gif) shows four frames per heading at the established density. [The B14 capture](../phases/evidence/P65_ART03_CHILD_B14.gif) shows the child leaving after their dialogue line. The map suite rejects a blocked path and verifies the actual B14 walk and return to idle. [Godot captures of Julian and Alice](../phases/evidence/P65_ART03_GUEST_COMBAT.png) show the activation poses for all eight prologue abilities in Ruins Hall and the three melee hits in close-up. Both guests have 256×256 SpriteFrames with six registered frames per skill, a 16-colour body palette and idle, guard, hit, dodge and death poses. The Godot test reads the prologue kits and checks clip selection, the foot line, F04 reactions in the arena and close-up, recovery to idle and the fallen pose. The [recruit walk preview](../phases/evidence/P65_ART03_RECRUIT_WALK.gif) shows 80 heading loops and 320 frames across the ten recruits. Every 64×64 cell uses its existing body palette and meets the approved Knight foot line. Exploration tests check the direction inputs, four-frame loops, last-facing idle and matching portrait when a peer-qualified roster ID reloads. [Recruit combat renders](../phases/evidence/P65_ART03_RECRUIT_COMBAT.png) compare both variants of all five classes and link to the [full per-ability captures](../../../art/ref/characters/recruits/README.md). The ten variants have 62 six-frame 256×256 clips, each with its own wind-up, contact and follow-through. The combat test exercises all 62 in Ruins Hall through the ranked presentation queue and checks F04 reactions, frame order, foot placement, the matching walk and portrait variant, idle recovery and the fallen pose. [Godot screenshots](../phases/evidence/P65_ART03_BASE_GAMEPLAY.png) show the four remaining base classes in exploration and at F04 in Ruins Hall. All four use eight 64×64 movement headings and their 25 V4 skill clips at 256×256. The [T01 capture](../phases/evidence/P65_ART03_AWAKENING.gif) shows six 32×48 frames at the first Z0 spawn, with movement locked during the scene and bare ground under the Awakened. The [silhouette comparison](../phases/evidence/P65_ART03_CHARACTERS_SILHOUETTES.png) shows 43 authored characters, including regular enemies and bosses. The Godot foundation suite and both desktop exports passed, including exploration, the shared Sanctuary projection, T01 playback and 87 base and recruit action clips. Art validation checked 355 entries with zero errors. The [source record](../../../art/pixellab/characters/base_characters.json) pins V4 combat and hashes the new walk and wake source studies. The owner requested self-review and closure. The review is recorded on PR #381. The merged tree matches the validated review tree.
- **Final interfaces and contracts:** The enemy art manifest can supply `map_frames` as a SpriteFrames resource relative to the enemy folder. Movement reads `walk_S`, `walk_E`, `walk_N` and `walk_W`. A `shudder` clip marks the rooted response. Motion frames use binary alpha, the source sprite's own palette and the idle foot line at row 45. Render scale remains matched to the class extent.
- **Known limitations / remaining work:** The 45 original Phase 6 character assets are retired from the runtime inventory. Expedition leaders, shared Sanctuary avatars, NPCs and skill pose previews now resolve authored resources. The prototype slice retains its generic demo fallback for IDs outside the Canto roster. The four NPC walk sets other than the B14 child are ready for future movement cues at their existing story locations.
- **Blockers:** #326, #327 and #328 are closed. The checked media routes provide still images and no way to generate video from the recruit masters. ImageGen source poses were used for the short map walks. The recruit combat set uses ImageGen pose studies and registered six-frame clips.
- **Decisions made during execution:** Derived the directional poses and gait frames from the approved map rasters with authored pixel masks and transforms. The export is reproducible via `python tools/art/build_enemy_walk.py`. No generation batch, seed or new audio was required for the walk export. The Julian and Alice combat atlases repack the existing cinematic six-frame art and reaction poses. [Guest combat source record](../../../art/pixellab/characters/guest_combat.json).
- **Downstream implications:** The accepted #329 character work is available for #332. The combat assets and approved boss map atlases remain the inputs for later checks. PR #367 also changes `CharacterArt` and `CombatFeedback`. When combining the two branches, keep the V4 registry and its contact timing as the cinematic playback path for Julian and Alice. The standalone #329 resources remain available for review. Keep the persistent recruit and approved base map lookups when combining the branches. Use the V4 combat timing path for stock class skills once #367 is integrated. The removed Phase 6 character sheets are obsolete in both branches.
- **Next exact action:** Use the merged character resources and captures for the #332 integration check.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; ISSUE-0326.md, ISSUE-0327.md, ISSUE-0328.md; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-11-27 | Loaded the ten movement sets through the actual expedition presenter and captured all four directions in Godot. |
| 2026-11-28 | Verified that #364 merged. Rechecked runtime and fallback inventory. Reused prior ImageGen portrait sources and checked 38 frames in Godot. The English enemy naming and combat readout polish use the approved HUD on #367. The character-art acceptance criteria remain open. |
| 2026-11-28 | Drew ten recruit masters with separate silhouettes, packed forty in-game recruit portrait frames and three merchant frames, and wired persistent hire portraits and authored dialogue expressions. |
| 2026-11-28 | Added ten gameplay NPCs with a registered idle and individual gesture, at the existing world density. Captured the cast on Z1a, Z3 and Z4 and verified the new Sanctuary placements against the existing anchors. |
| 2026-11-28 | Added eighty directional walk frames for the five moving NPCs, with matched palettes and foot placement. Integrated the B14 child run, and tested blocked-path rejection, dialogue, camera return and idle recovery in Godot. |
| 2026-11-28 | Integrated Julian and Alice into prologue combat with four skills each. Verified all eight six-frame clips in Godot and set melee close-up travel from the weapon pose at F04. |
| 2026-11-28 | Added 320 directional walk frames across all ten hires. Wired the shared portrait and walk variant selection and tested it through the expedition view. |
| 2026-11-28 | Added all 62 six-key recruit abilities and five basic combat states per hire. Verified persistent identity, F04 playback and the separate ranged and melee staging in Godot. |
| 2026-11-28 | Replaced the four base-class fallbacks, connected the T01 wake animation and retired 45 Phase 6 character sheets. Captured the in-game art and the full silhouette comparison. |
| 2026-11-28 | Recorded the authorized self-review, verified the merged tree against the local Godot and art checks, and confirmed that PR #381 closed #329. |
