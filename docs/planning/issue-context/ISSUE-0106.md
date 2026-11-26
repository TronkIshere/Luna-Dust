<!-- issue-context
issue: 106
key: P6-LD-01
schema: 1
generated: 2026-11-26
-->
# Issue #106 — P6-LD-01: execution context

> Execution and handoff packet for [#106](https://github.com/TronkIshere/Luna-Dust/issues/106). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 106 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#106](https://github.com/TronkIshere/Luna-Dust/issues/106) |
| Title | [P6-LD-01] Prologue Z0–Z5 and Sanctuary layout — maps, triggers, guild hall, trade and bounty board placement |
| Key | `P6-LD-01` |
| Phase | P6 — Canto I Production ([plan](../phases/P6_CANTO_I_PRODUCTION.md)) |
| Workstream | Level design |
| Type | content |
| Estimate | M (≤ 1.5 person-weeks) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-26 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** Lore XVIII §2–§3 gives the prologue zones, sizes, exits, light and events T01–T15. The Sanctuary is the poor quarter and the guild hall (D-37).
- **Expected result:** Playable prologue maps and the shared Sanctuary town.
- **Contribution to the phase:** Produce the ≈1-hour Canto I on validated pack conventions plus the World Director foundation. The team owns all canonical content. Pre-production after G1 + D-34; pack-dependent work after #102.
- **Feeds:** [#113](ISSUE-0113.md) `P6-INT-01` (integration/acceptance checkpoint).

**Included**

- Z0–Z5 maps on 32 px tiles with T01–T15 triggers and flags
- Per-player instance for Z0–Z2
- Sanctuary: guild hall anchor, merchant, recruiter, recovery services, memorial, trade spot, bounty board and the readable hunt-area boundary

**Excluded**

- Region dungeons (P6-LD-02)
- Story text (P6-NAR-02)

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
| #103 `P6-NAR-01` Canto I planning page from the Canon Bible — prologue, Sanctuary, Ruins and Tidecaves arcs, four bosses, ending hook | Hard dependency | A complete Canto I planning page on the WORLD_AND_CANTOS §5.2 template within D-37. | [ISSUE-0103.md](ISSUE-0103.md) | OPEN |
| #104 `P6-DATA-01` Canto I content pack setup on the validated conventions (manifest, namespaces, activation) | Hard dependency | An empty but valid Canto I pack wired into validation and activation. | [ISSUE-0104.md](ISSUE-0104.md) | OPEN |

#### #103 `P6-NAR-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** docs/canon/CANTO_I_PLAN.md
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #103 is CLOSED with accepted evidence; [ISSUE-0103.md](ISSUE-0103.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

#### #104 `P6-DATA-01`

- **Why required:** Produces an output this issue builds on.
- **Outputs needed:** content/cantos/canto_01 skeleton
- **Decisions/contracts it establishes:** Final interfaces and contracts recorded in its context §M, plus its merged code.
- **Check before starting:** #104 is CLOSED with accepted evidence; [ISSUE-0104.md](ISSUE-0104.md) §M shows `DONE` with the merged commit; re-read its §M "Final interfaces and contracts" and "Downstream implications".

**Inherited upstream context** (transitive; read §M of these only for the decisions/interfaces named — do not re-read the whole tree):

- [#33](ISSUE-0033.md) `P1-ADR-04` — ADR-04: the recorded decision constrains this issue.
- [#96](ISSUE-0096.md) `P5-ADR-04B` — ADR-04: the recorded decision constrains this issue.

## E. Current technical state

Snapshot at generation (2026-11-26); **re-verify** with `git ls-files` and the prerequisite §M before relying on it.

- **Repository:** existing top-level code/config directories: `game/`, `server/`, `content/`, `contracts/`, `tools/`, `.github/`
- **Expected locations (PLANNED, illustrative until the architecture baseline #37):** `game/assets/cantos/canto_NN/`, `content/cantos/canto_NN/`.
- **Paths named by the issue:**
  - `docs/CANTO_I_PRODUCTION_SPEC.md` — EXISTS
- **Related tests:** none exist yet unless a prerequisite §M lists them.
- **Known defects / limitations:** none recorded. Add them in §M.

## F. Architecture and contracts

| Decision | Topic | Decision issue(s) | Status at generation | Relation to this issue |
|---|---|---|---|---|
| ADR-04 | Content data format (part 1, P1) and Canto pack conventions (part 2, E-16 before P6) | [#33](ISSUE-0033.md) `P1-ADR-04` | CLOSED on GitHub — read the recorded decision | Upstream: must be closed **before** this issue starts (transitive) |
| ADR-04 | Content data format (part 1, P1) and Canto pack conventions (part 2, E-16 before P6) | [#96](ISSUE-0096.md) `P5-ADR-04B` | CLOSED on GitHub — read the recorded decision | Upstream: must be closed **before** this issue starts (transitive) |

**Rule:** a status of OPEN means *no option is approved*. Never treat a proposal, recommendation or this table as a decision; read the decision record in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md) / [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

**Contracts and ownership:**

- Content schemas and IDs (ADR-04): format v0 from #33, pipeline v1 from #46, pack conventions from #96; the content schema owner reviews schema changes.

**Invariants that must not be broken:**

- Never mark an ADR or owner decision as decided without the recorded approval of its decision owner.
- No real money, mainnet, token launch or real NFT trading; the game never requires the blockchain.
- Canonical content is authored and approved by the team (C-12, D-32).
- Released content IDs are never deleted or reused; saves are never invalidated.

## G. Execution instructions

1. Read [PROJECT_CONTEXT.md](../execution/PROJECT_CONTEXT.md) and this document (do not read the whole project).
2. Verify readiness on GitHub: `gh issue view 106 --json state,title` and `gh api repos/{owner}/{repo}/issues/106/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/106-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c feature/106-p6-ld-01 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. **Team-authored content.** Claude must not create canonical story, characters, dialogue, music or final art. Claude may help with integration, validation tooling or checklists only when the content owner asks.
7. Track delivery against the confirmed budget/plan; run the content validation named in §J.
8. Issue guidance: Product rulings and the asset plan: `docs/CANTO_I_PRODUCTION_SPEC.md`.
9. Issue guidance: **Skills:** `/team-level` (level-designer, world-builder agents), `/design-review` of the walkthrough
10. Issue guidance: Skill rules for this phase: P6 plan §12.
11. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 106 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
12. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P6-LD-01] …" --body "Closes #106 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** Prologue and Sanctuary map content in the Canto I pack
- **Modify (documentation):** none required beyond §M of this document.
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0106.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | Every T01–T15 trigger fires once in order (test) | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 2 | The Sanctuary is safe and its hunt-area entry is readable (walkthrough) | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 3 | Design walkthrough posted on the issue; self-review recorded against the spec checklist; owner review batched at #116 (delegation, P6 plan §11) | Checklist run | Completed checklist attached (who, when, result per item) | Every checklist item passes or has an accepted, recorded exception |

## J. Test and validation strategy

- Content validation (pack/ID/asset validation) in CI where it exists; sign-off by the named creative role.
- Asset/content validation in CI where it exists; walkthrough or sign-off by the content owner.
- **Tests/measurements named by the AC:** Every T01–T15 trigger fires once in order (test)
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#103](ISSUE-0103.md) `P6-NAR-01` (OPEN), [#104](ISSUE-0104.md) `P6-DATA-01` (OPEN)
- **Soft dependencies:** none
- **Can run in parallel with:** —
- **Integration point:** [#113](ISSUE-0113.md) `P6-INT-01`
- **Downstream consumers (wait for this issue):** [#110](ISSUE-0110.md) `P6-GD-01`, [#113](ISSUE-0113.md) `P6-INT-01`
- **Readiness at generation:** NOT READY — 2 hard prerequisite(s) open: #103, #104.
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
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0106.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** 2026-11-26
- **Branch:** `feature/106-prologue-sanctuary-layout`
- **PR:** see the closing comment on #106 (squash merge of the PR that carries this §M)
- **Last verified commit:** branch head on b90ee10 (origin/master)
- **Merged commit:** the squash merge of that PR into master (SHA in the closing comment on #106)
- **Work completed:** Prologue and Sanctuary maps in the Canto I pack: 8 zone files (Z0 cliff outcrop, Z1a ruin court, Z1b fallen shrine, Z1c collapsed corridor, Z2 hill road, Z3 hill foot, Z4 poor quarter = Sanctuary street, Z5 guild hall) at the Lore XVIII §2 sizes, with tile rows, kit, instance (player Z0–Z2, shared Z3–Z5), safe flag, light band and note, spawn, flag-gated exits, #107 props by name and state (with flag-driven states for the fireplace and hatch), damage overlays, named anchors and trigger areas; a tile legend; `triggers.json` with T01–T15 (beat, event, after-chain, flags, actions, guidance steps), the 12 Lore §12 flags plus 2 proposed, the 3 prologue fights (no loss, embers respawn, no retreat, Julian downed turn 4) and 6 pickups. Godot: `CantoMap` builds a zone from that data on a TileSet made from the kit sheet JSON (default materials, no light in code), with Marker2D anchors and walk/area/exit queries; `PrologueTriggers` fires each trigger once in order; `scenes/sanctuary.tscn` is the Z4 street for #307. `PlaceholderArt.tile_size(kit)` is the one place the world tile size comes from (D-52). Design walkthrough and self-review: docs/level/PROLOGUE_AND_SANCTUARY_WALKTHROUGH.md; captures of every zone with anchors, areas and exits.
- **Files changed:** content/cantos/canto_01/maps/{legend,z0_cliff_outcrop,z1a_ruin_court,z1b_fallen_shrine,z1c_collapsed_corridor,z2_hill_road,z3_hill_foot,z4_poor_quarter,z5_guild_hall}.json, content/cantos/canto_01/triggers.json (new); game/src/exploration/{canto_map,prologue_triggers}.gd (+.uid, new); game/scenes/sanctuary.tscn (new); game/src/presentation/placeholder_art.gd (added tile_size, kit_cell, kit_tiles, prop_texture, overlay_texture; no signature changed); game/tests/{canto_maps_test,capture_canto_maps}.gd (+.uid, new); scripts/ci/validate_local.py (canto_maps_test in the Godot step); docs/level/PROLOGUE_AND_SANCTUARY_WALKTHROUGH.md (new); docs/planning/phases/evidence/P6_LD01_MAPS/P6_LD01_<zone>.png (8); this document.
- **Tests run and results:** `$GODOT --headless --path game --import`, then `$GODOT --headless --path game --script res://tests/<t>.gd` for canto_maps_test (PASS), placeholder_art_test (PASS), environment_test (PASS), exploration_room_test (PASS), foundation_test (PASS). Negative check: emptying T07's `after` makes canto_maps_test FAIL ("a later trigger does not fire early", "T01-T15 fire once each, in order"). `python scripts/ci/validate_packs.py`: 2 packs, 0 errors. `python scripts/ci/validate_strings.py`: 0 errors. `python scripts/ci/check_links.py`: 0 broken. Captures: `$GODOT --path game --script res://tests/capture_canto_maps.gd -- <dir>`. Full validate_local not run (brief: orchestrator).
- **AC status:** 2/3 verified, 1 pending the orchestrator: (1) T01–T15 fire once in order: canto_maps_test (early events fire nothing, each event twice in order fires T01..T15 once each, a replay fires nothing, every gated exit open at the end) — CI link pending the PR; (2) Sanctuary safe and hunt entry readable: walkthrough §4 and test (safe + shared, no fight placed or triggered, every service anchor, the gate is the only opening, lantern posts and the board at the gate, boundary area, closed until FLAG_GUILD_NAMED), Z4 capture; (3) walkthrough written to docs/level/PROLOGUE_AND_SANCTUARY_WALKTHROUGH.md with the §5 self-review (13/14 pass, playtime needs real players at #115) — the orchestrator posts it on the issue; owner review batched at #116.
- **Final interfaces and contracts:** Map file `content/cantos/canto_01/maps/<zone>.json`: `{id canto1:<zone>, zone, kit (cliff|ruins|tidecaves|sanctuary), size [w,h] tiles, instance player|shared, safe, light bright|dim|dark|pitch, note, spawn [x,y], rows [string], exits {name: {cell, to (map id or "expedition"), entry (exit name in the target), requires [flag]}}, props [{prop, cell (top-left), state?, walk?, on_flag? {FLAG: state}}], overlays [{overlay, variant, cell}], anchors {name: [x,y]}, areas {name: [x,y,w,h]}}`. `maps/legend.json` (`canto-map-legend-v1`): `tiles {char: frame suffix | floor | wall}`, `walkable [char]`. `triggers.json` (`canto-triggers-v1`): `flags {FLAG: meaning}`, `encounters [{id, zone, anchor, party, enemies [{enemy, rank}], rewards, no_loss, fall_respawn {zone, anchor}, retreat, scripted?}]`, `pickups [{zone, anchor, item|readable}]`, `triggers [{id canto1:tNN_<name>, beat, zone, on start|interact|enter|dialogue_end|battle_won, target, after [id], sets [flag], actions [{do scene|dialogue|battle|grant|guest_join|guest_leave|open, ...}], guidance [G#]}]`. Godot: `CantoMap` (`zone` export; `pack_file(path)`, `build(map, legend) -> Error`, `world_size()`, `cell_at`, `center`, `anchor_position(name)` (INF if missing), `walkable_cell`, `can_walk`, `areas_at`, `exit_at`, `exit_open(name, flags)`, `apply_flags(flags)`; children Tiles (TileMapLayer), Props, Anchors/<name> (Marker2D)). `PrologueTriggers.new(triggers_json)`: `handle({on, zone, target}) -> trigger or {}`, `flags`, `fired`. `PlaceholderArt.tile_size(kit)`, `kit_cell(kit, frame)`, `kit_tiles(kit)`, `prop_texture(prop, state)`, `overlay_texture(set, variant)`.
- **Known limitations / remaining work:** Nothing runs the maps in the game flow yet: #113 wires CantoMap, the trigger runner and the actions (scenes, dialogue, battles, grants, guests, guild naming) into the session, and saves fired triggers and flags (Lore §10: save at each zone and after each fight). The client reads the pack from the source tree or `content/` next to the executable (`shortcut:` in CantoMap.pack_file); the export does not copy canto1 yet (#114). Per-player instance and shared world are recorded per zone; enforcing them on the server is #113/#307. Props block their whole footprint; there is no y-sort between props and walkers yet. The cliff kit has no water tile, so the Z0 sea is the cliff edge row (the sea itself belongs to the backdrop or lighting). Playtime 12–15 min not measured (#115).
- **Blockers:** —
- **Decisions made during execution:** Recorded as D-57 (decided under delegation; owner review at #116): new flags FLAG_JOURNAL (T03) and FLAG_SEA_SEEN (T04), the Z0 exit needs FLAG_GEAR and FLAG_SEA_SEEN; T15 fires on using the fireplace (G17), the Lore "enter the hall" is the sign camera beat; triggers form a strict after-chain (the puddle is mandatory); the hunt gate opens on FLAG_GUILD_NAMED; Sanctuary placement: Pell's bounty board at the only hunt gate between two lantern posts, Corwin at the hall door, Odo's stall, Marta's inn, Sister Ines's chapel with the memorial stones, the well square as the trade spot; Z3 uses the cliff kit, Z5 the plank floor. Issue scope (instance to Z2) applied over Lore XVIII §1 (Z0–Z1).
- **Downstream implications:** #307: instance `scenes/sanctuary.tscn`, walk with `can_walk`, place keepers and spawn at `Anchors/<name>`; its server area (384x224 px) must become `CantoMap.world_size()` of Z4 (960x640 at 32 px) and its clamp should respect walls. #113: run PrologueTriggers on map events and execute the actions; show the Embark risk preview on `hunt_boundary`. #114: ship content/cantos/canto_01/maps and triggers.json with the client. #105/#288/#289/#109: check the cross-referenced IDs listed in the walkthrough §7. #326: changing kit density only changes the sheet JSON that tile_size reads. #328: light the maps from each map's light band, note and light props (ember pile, fireplace, lantern posts, hanging lamp). #291: reuse CantoMap and the legend for region chunks. #301: no new sound needs beyond those listed (cliff/prologue ambience, Sanctuary town, guild-hall fire).
- **Next exact action:** none (DONE)
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; ISSUE-0103.md, ISSUE-0104.md; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-11-26 | Started under the owner's 2026-11-26 delegation (P6 plan §11); #103 and #104 closed. |
| 2026-11-26 | Maps, triggers, CantoMap, trigger test, walkthrough and captures; IN REVIEW. |
| 2026-11-27 | Orchestrator: rebased on 6a87d64, D-57, walkthrough posted on the issue, full validate_local, PR, merge. |
