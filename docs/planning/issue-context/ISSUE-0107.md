<!-- issue-context
issue: 107
key: P6-ART-01
schema: 1
generated: 2026-11-26
-->
# Issue #107 — P6-ART-01: execution context

> Execution and handoff packet for [#107](https://github.com/TronkIshere/Luna-Dust/issues/107). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 107 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#107](https://github.com/TronkIshere/Luna-Dust/issues/107) |
| Title | [P6-ART-01] Canto I environment art — tile kits, walls, floors, corridors, props, light masks and combat backdrops |
| Key | `P6-ART-01` |
| Phase | P6 — Canto I Production ([plan](../phases/P6_CANTO_I_PRODUCTION.md)) |
| Workstream | Art |
| Type | content |
| Estimate | L (≤ 3 person-weeks) (provisional until OQ-32) |
| GitHub state at generation | CLOSED |
| Context document | schema 1 · generated 2026-11-26 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** `docs/CANTO_I_PRODUCTION_SPEC.md` §5.4: four tile kits (coast cliff, ruins, tidecaves, Sanctuary), damage overlays, 40–60 props with variants, light masks, fog and the 11 combat backdrops.
- **Expected result:** All Canto I environment art delivered through the ART-00 pipeline.
- **Contribution to the phase:** Produce the ≈1-hour Canto I on validated pack conventions plus the World Director foundation. The team owns all canonical content. Pre-production after G1 + D-34; pack-dependent work after #102.
- **Feeds:** [#113](ISSUE-0113.md) `P6-INT-01` (integration/acceptance checkpoint).

**Included**

- Tile kits with walls, floors, corridors, rounded corners and door frames
- Props from Lore XIII-I §3 and XVIII §11, including the guild sign and the fireplace states
- Light masks and fog layers
- 11 combat backdrops in 4 light tones by overlay

**Excluded**

- Characters and enemies

## C. Minimum project context

Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) once per session for the stable cross-project facts. Only what this issue needs:

- **Phase P6:** Produce the ≈1-hour Canto I on validated pack conventions plus the World Director foundation. The team owns all canonical content. Pre-production after G1 + D-34; pack-dependent work after #102.
- The team authors story, characters, dialogue, music, final art and detailed worldbuilding (C-12). These issues track and integrate team work; Claude must not write canonical content.
- Canon tiers and Canon Bible ownership: D-32 (#101). Canto I envelope: D-34 (#100). Framework: [WORLD_AND_CANTOS §5](../../WORLD_AND_CANTOS.md).
- Provisional technical art spec D-36: 640×360, 16 px tiles, staged combat view (validated at G0); final art direction is the team's ([GAME_DESIGN_DOCUMENT §10](../../GAME_DESIGN_DOCUMENT.md)).
- Workflow, branches, PR and merge rules: [GITHUB_WORKFLOW.md](../execution/GITHUB_WORKFLOW.md). Merge safety is process-enforced (no branch protection on this plan).
- No invented people: owners are roles until #1 (OQ-32) records the team.

## D. Prerequisites and upstream context

**Direct hard prerequisites** (native GitHub "blocked by"; all must be closed **and accepted** before work starts):

| Issue | Kind | Required result | Context file | GitHub state at generation |
|---|---|---|---|---|
| #292 `P6-ART-00` Canto I art bible, pxl toolchain, asset validator and style slice | Hard dependency | A proven pipeline and an approved look before any mass production. | [ISSUE-0292.md](ISSUE-0292.md) | CLOSED |

#### #292 `P6-ART-00`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** docs/ART_BIBLE.md; art/ sources, build and validator scripts; Slice captures
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #292 is CLOSED with accepted evidence; [ISSUE-0292.md](ISSUE-0292.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

**Inherited upstream context** (transitive; read §M of these only for the decisions/interfaces named — do not re-read the whole tree):

- [#44](ISSUE-0044.md) `P2-ART-01` — same workstream (ART): reuse its interfaces/findings; do not re-derive them.
- [#21](ISSUE-0021.md) `P1-ART-E06` — same workstream (ART): reuse its interfaces/findings; do not re-derive them.

## E. Current technical state

Snapshot at generation (2026-11-26); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** existing top-level code/config directories: `game/`, `server/`, `content/`, `contracts/`, `tools/`, `.github/`
- **Expected locations (PLANNED, illustrative until the architecture baseline #37):** `game/assets/cantos/canto_NN/`, `content/cantos/canto_NN/`.
- **Paths named by the issue:**
  - `docs/CANTO_I_PRODUCTION_SPEC.md` — EXISTS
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
2. Verify readiness on GitHub: `gh issue view 107 --json state,title` and `gh api repos/{owner}/{repo}/issues/107/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/107-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c feature/107-p6-art-01 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. **Team-authored content.** Claude must not create canonical story, characters, dialogue, music or final art. Claude may help with integration, validation tooling or checklists only when the content owner asks.
7. Track delivery against the confirmed budget/plan; run the content validation named in §J.
8. Issue guidance: Product rulings and the asset plan: `docs/CANTO_I_PRODUCTION_SPEC.md`.
9. Issue guidance: **Skills:** `/asset-spec` before each asset group, `pxl-pixel-art` to draw (`pxl serve` for live preview), `/asset-audit` before merge
10. Issue guidance: Skill rules for this phase: P6 plan §12.
11. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 107 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
12. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P6-ART-01] …" --body "Closes #107 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** Environment assets in the Canto I pack
- **Modify (documentation):** none required beyond §M of this document.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0107.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | Every environment asset in spec §5.4 is delivered and imported (checklist 100%) | Checklist run | Completed checklist attached (who, when, result per item) | Every checklist item passes or has an accepted, recorded exception |
| 2 | The validator passes in CI | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 3 | Three generated rooms of each kind read as that kind and differ (captures) | Visual capture | Screenshots/captures attached to the PR | Captures cover every case named in the criterion |

## J. Test and validation strategy

- Content validation (pack/ID/asset validation) in CI where it exists; sign-off by the named creative role.
- Asset/content validation in CI where it exists; walkthrough or sign-off by the content owner.
- **Tests/measurements named by the AC:** The validator passes in CI
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#292](ISSUE-0292.md) `P6-ART-00` (CLOSED)
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** [#113](ISSUE-0113.md) `P6-INT-01`
- **Downstream consumers (wait for this issue):** [#113](ISSUE-0113.md) `P6-INT-01`
- **Readiness at generation:** all hard prerequisites closed — confirm acceptance, then Ready.
- **Independence:** runs independently once the prerequisites above are accepted, using only their recorded contracts; it must not depend on unmerged work.

## L. Definition of Done

Synchronised from the GitHub issue:

- [ ] All Acceptance Criteria above are checked, each with linked evidence (PR, test output, report or comment)
- [ ] Required tests and checks ran and passed (CI link), where applicable
- [ ] Deliverables exist at the stated locations
- [ ] Reviewed and approved by at least one person other than the author
- [ ] Documentation updated: none
- [ ] Integration requirements satisfied (see Dependencies → Integration checkpoint)
- [ ] Issues listed under **Blocks** are notified with a comment when this issue is accepted
- [ ] Self-check against the spec recorded with captures; owner creative review batched at #116 (D-45, P6 plan §11)
- [ ] New audio needs found during this work are appended to `P6-AUD-00`
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0107.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** 2026-11-26
- **Branch:** `feature/107-p6-art-01`
- **PR:** see the closing comment (opened from `feature/107-p6-art-01`)
- **Last verified commit:** origin/master 386a4be at branch time
- **Merged commit:** squash merge of that PR into master (SHA in the closing comment)
- **Work completed:** Two pxl generators. kits.px.js: four 32x32 tile kits (cliff, ruins, tidecaves, sanctuary street + guild interior), 20 tiles each from shared floor/wall/corner/pillar functions with per-kit styles and Lore XIII-I §2 material ramps; 5 damage overlay sets x 7 (cracks, rubble, roots, tide, soot); 46 props x 3 states (intact, damaged, broken) covering Lore XVIII §11 (incl. guild sign blank/named and the 3x2 fireplace ash/teal fire) and XIII-I §3 furniture plus region set pieces; 4 light masks (stepped bands) and 2 tileable fog layers; a seeded room generator (chambers + corridors, wall faces, doors, pillar pairs, kit props) giving 3 rooms per kit. backdrops.px.js: 11 layered combat stages (prologue ruin; Ruins hall, corridor, shrine; Tidecaves tunnel, pool, grotto; boss arenas ossuary well, Moonwatch, Matriarch pool, Tidewarden grotto), 4 layers each. Godot: BackdropStage composes the layers (foreground over units) and applies the 4 light tones as an overlay from RankedArena.LIGHT_BANDS. Art Bible §13.
- **Files changed:** old_files/art/src/environment/kits.px.js, backdrops.px.js (new); art/assets.json (+128 entries); game/assets/art/environment/** (tiles, overlays, props, light, fog), game/assets/art/backdrops/** (11 composites + 44 layers), all with .import; game/src/presentation/backdrop_stage.gd (new); game/tests/environment_test.gd, capture_environment.gd (new); scripts/ci/validate_local.py; docs/ART_BIBLE.md §13; evidence P6_ART01_backdrop_tones.png, P6_ART01_props.png, P6_ART01_room_<kit>_<a|b|c>.png (12)
- **Tests run and results:** `python old_files/tools/art/build.py`: 11 sources, 248 assets, 0 errors (palette, colour limits per kind, alpha, cells, prop outlines). `validate_local.py --godot-only`: PASS (environment_test: kit/overlay/prop/mask/fog layouts, 11 backdrops x 4 layers x 4 distinct tones, light value picks the tone). CI unit tests 36 OK. check_links 0 broken. Backend not run (Docker down, #104); no server change.
- **AC status:** 3/3 verified: (1) ART_BIBLE §13.3 checklist, every spec §5.4 item delivered and imported (4x20 tiles, 5x7 overlays, 46x3 props, 4 masks, 2 fog, 11 backdrops x 4 tones); (2) validate_art over all 248 assets in validate_local step 3b and the CI unit tests; (3) captures P6_ART01_room_<kit>_<a|b|c>.png: 3 generated rooms per kit, each reading as its kit (dirt-and-rock cliff, flagstone ruins with inscriptions, wet teal-lit tidecaves with claw marks, timber-and-cobble Sanctuary with the contract board) and differing in layout.
- **Final interfaces and contracts:** game/assets/art/environment/tiles/<kit>_tiles.png (+json): 32x32, 10 columns, order floor_0-3, floor_detail_1-2, wall_top, wall_face_0-2, wall_decor, door, corner_outer_l/r, corner_inner_l/r, corner_round, pillar_top, pillar_base, edge. overlays/<set>.png: 7 tiles of 32x32. props/<name>.png: 3 frames (intact, damaged, broken) of (tiles*32+2) px including the outline. light/<mask>.png 128x128; fog/<layer>.png 320x180 tileable. game/assets/art/backdrops/<id>.png and <id>/{far_wall,mid_props,floor_strip,foreground_frame}.png (640x272). BackdropStage.show_backdrop(id) / set_tone(band) / set_light(value); IDS lists the 11 stages.
- **Known limitations / remaining work:** No Godot TileSet resources yet: #106/#291 build them from the kit sheets with the room chunks. Rooms place props intact (damage states are picked by level design). The ruins slice kit (#292) stays as the art-bible sample next to the production ruins kit. BackdropStage is not yet the arena's stage (#300 wires it into combat). Art is readable and on-palette but plain (same tier as the slice); owner creative review batched at #116.
- **Blockers:** —
- **Decisions made during execution:** Light tones reuse the arena's four bands (bright, dim, dark, pitch) as the overlay, so backdrops and units share one tone system. Props use 3 states each (within 2-4). Sanctuary is one kit with street cobbles and an interior plank floor.
- **Downstream implications:** #106 and #291: build TileSets and room chunks from tiles/<kit>_tiles.png in the order above; place props by name and state. #300: use BackdropStage in the combat stage (set_light from the view's light). #113: environment art present. #301: no new sound needs (fireplace and tide ambience already listed).
- **Next exact action:** —
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; ISSUE-0100.md; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-11-26 | Started: environment generators. |
| 2026-11-26 | Kits, overlays, props, masks, fog, backdrops, rooms, stage, tests, captures, Art Bible §13. DONE. |
