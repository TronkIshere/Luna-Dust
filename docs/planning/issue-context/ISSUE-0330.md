<!-- issue-context
issue: 330
key: P65-ART-04
schema: 1
generated: 2026-11-26
-->
# Issue #330 — P65-ART-04: execution context

> Execution and handoff packet for [#330](https://github.com/TronkIshere/Luna-Dust/issues/330). **GitHub is the source of truth** for status, discussion, assignment and dependencies; this document holds the technical execution handoff. Sections A–L are generated from the issue (`python scripts/planning/issue_context.py generate 330 --refresh` keeps §M). §M is maintained by whoever works on the issue. Start with [CLAUDE_SESSION_STARTUP.md](../execution/CLAUDE_SESSION_STARTUP.md).

## A. Identity

| Field | Value |
|---|---|
| Issue | [#330](https://github.com/TronkIshere/Luna-Dust/issues/330) |
| Title | [P65-ART-04] 6.5.5 Redraw backgrounds and environments — ruins, sanctuary, tidecaves, cliff, aeloria, sky and sea in layered three-quarter depth |
| Key | `P65-ART-04` |
| Phase | P65 — Refactor Assets ([plan](../phases/P6_5_REFACTOR_ASSETS.md)) |
| Workstream | Art |
| Type | content |
| Estimate | L (≤ 3 person-weeks) (provisional until OQ-32) |
| GitHub state at generation | OPEN |
| Context document | schema 1 · generated 2026-11-26 (sections A–L) |

## B. Purpose and expected outcome

- **Why it exists:** > **Owner ruling D-53 (2026-11-26):** lighting is the game's job. Everything the game lights is drawn **neutral-lit** (form shading only; no baked scene light, cast shadow, rim, glow halo or tint). #328 adds them at runtime; normal maps and occluders are derived by tools, never generated. UI and icons keep the fixed upper-left light.

> **Owner ruling D-52 (2026-11-26):** art-pixel density may rise (draw at 2× or more, show at the D-43 world size on the detail layer; icons at 2×). Generate with the fewest runs: the batch plan and density table are `docs/planning/phases/P6_5_REFACTOR_ASSETS.md` §6a–§6b, and the team may change them when that lowers cost. Phase 6.5 is done by team members; a team member reviews each asset group and the owner's approval is not needed.

D-50. Phase 6 backgrounds are nearly flat with few layers. Every environment is redrawn with Pixel Lab from the art bible v2.
- **Expected result:** Environments with real depth and material, lit by the dynamic lighting.
- **Contribution to the phase:** Replace every Phase 6 placeholder asset (D-50) with Pixel Lab art (MCP) on one art bible v2, material palette and dynamic lighting. Opens after the P6 asset issues close; runs alongside P6; gate #332 before G2.
- **Feeds:** [#332](ISSUE-0332.md) `P65-GATE-01` (integration/acceptance checkpoint).

**Included**

- Ruins, Sanctuary, Tidecaves, cliff tile kits and room dressing in close three-quarter top-down with foreground, midground and background
- The 11 combat stages, title layers (sky, sea, cliff, aeloria, shards) and the loading illustrations as layered scenes with parallax where it suits
- Props with volume (their floor shadow comes from #328 occluders, never drawn; D-53), damage states kept; each material shaded its own way (stone, wood, cloth, metal, water, crystal)
- Light positions for 6.5.3; occluders derived from the sprites by tool (D-53)

**Excluded**

- UI and FX (6.5.6)
- Room layouts (#106, #291 own them)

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
  - `docs/planning/phases/P6_5_REFACTOR_ASSETS.md` — EXISTS
  - `game/assets/art/**` — PLANNED (not yet created)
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
2. Verify readiness on GitHub: `gh issue view 330 --json state,title` and `gh api repos/{owner}/{repo}/issues/330/dependencies/blocked_by --jq '.[] | "\(.number) \(.state)"'` — every listed issue must be `closed` and accepted.
3. Read §M of each prerequisite context document in §D (and only the inherited items listed there).
4. Check the local state: `git fetch origin`, `git status` (clean tree), and look for an existing branch: `git branch -a --list "*/330-*"` (continue it if it exists; see §M).
5. Create the branch only when Ready: `git switch -c feature/330-p65-art-04 origin/master`. Record status `IN PROGRESS`, date and branch in §M.
6. **Team-authored content.** Claude must not create canonical story, characters, dialogue, music or final art. Claude may help with integration, validation tooling or checklists only when the content owner asks.
7. Track delivery against the confirmed budget/plan; run the content validation named in §J.
8. Issue guidance: Art bible v2 (from 6.5.1) and the shared palette (from 6.5.2) are binding for every asset. Tool: Pixel Lab through its MCP server, installed and run by a team member (D-53). Generated sheets go through `tools/art/ingest.py` before pxl fixes and validation (P6.5 plan §6c).
9. Issue guidance: One batch per kit, per stage set and per prop set; records in `art/pixellab/environment/`.
10. Issue guidance: Keep the tile order and file names #106 and #291 read, or update their loaders in the same PR.
11. Issue guidance: Phase rules: `docs/planning/phases/P6_5_REFACTOR_ASSETS.md` §11–§12.
12. Run the checks in §J and `python scripts/planning/issue_context.py check --issue 330 --offline`. Build/test commands for code are defined by #5 and the phase foundations; record the exact commands you used in §M (do not invent them).
13. Update §M (work completed, files, tests, AC status, final interfaces, downstream implications), then open the PR: `gh pr create --base master --title "[P65-ART-04] …" --body "Closes #330 …"` with AC evidence; request ≥ 1 review. Do not merge your own unreviewed PR.

## H. Files and expected changes

Expectations, not permission: follow the actual repository structure if it has evolved, and record deviations in §M.

- **Inspect:** this document; the prerequisite context documents in §D; the documents in §C.
- **Create / deliver:** Environment, backdrop, title and loading art replaced in `game/assets/art/**` without placeholder flags (paths: `game/assets/art/**`)
- **Modify (documentation):** Art Bible v2 environment section (checklist).
- **Always update:** §M of this document (`docs/planning/issue-context/ISSUE-0330.md`).
- **Must not modify:** `docs/archive/**` (non-authoritative history); other issues' context documents, except appending an "Upstream change notice" to a downstream §M (ISSUE_CONTEXT_WORKFLOW.md); decision status in ARCHITECTURE_DECISIONS_TO_RESOLVE.md / OPEN_QUESTIONS_AND_DECISIONS.md; shared contract areas (`contracts/`, `content/schemas/`, migrations, `BlockchainPort`, world-state/event schemas) without a change note approved by their owner.

## I. Acceptance criteria and verification

Synchronised verbatim from the GitHub issue (the issue wins if they differ; `check` reports drift). An AC is satisfied only with linked evidence; "works locally" is not evidence.

| # | Acceptance criterion (verbatim) | Verification method | Expected evidence | Pass condition |
|---|---|---|---|---|
| 1 | Every environment asset in the art bible inventory is replaced and has no placeholder flag | Reviewer verification | Evidence link in the issue (PR, run, document or comment) | The reviewer confirms the criterion holds exactly as worded |
| 2 | Each kit and stage has at least three depth layers and props cast floor shadows under the 6.5.3 lighting (captures) | Visual capture | Screenshots/captures attached to the PR | Captures cover every case named in the criterion |
| 3 | Generated rooms and the 11 stages render under the 6.5.3 lighting (captures per kit and stage) | Visual capture | Screenshots/captures attached to the PR | Captures cover every case named in the criterion |
| 4 | Existing environment, room and title tests pass | Automated test(s) in CI | CI run link + names of the tests covering this criterion | Tests exist for every case named, run in CI, and pass |
| 5 | A generation record exists for every batch | Document inspection by the reviewer | Link to the merged document section (path + heading) | The merged document contains exactly what the criterion states |

## J. Test and validation strategy

- Content validation (pack/ID/asset validation) in CI where it exists; sign-off by the named creative role.
- Asset/content validation in CI where it exists; walkthrough or sign-off by the content owner.
- **Tests/measurements named by the AC:** Existing environment, room and title tests pass
- **Commands:** not yet defined in the repository. CI is created by #5 `P0-ENV-03`; build/test commands arrive with #40 (Godot), #45 (rules), #82 (backend). Record the exact commands and outputs in §M.
- **Expected artifacts:** CI run links, reports/recordings named in §I, attached to the issue or PR.

## K. Dependencies and parallel work

- **Hard blockers:** [#326](ISSUE-0326.md) `P65-ART-01` (OPEN), [#327](ISSUE-0327.md) `P65-ART-02` (OPEN), [#328](ISSUE-0328.md) `P65-GD-01` (OPEN)
- **Soft dependencies:** none
- **Can run in parallel with:** [#329](ISSUE-0329.md) `P65-ART-03`, [#331](ISSUE-0331.md) `P65-ART-05`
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
- [ ] Documentation updated: Art Bible v2 environment section (checklist)
- [ ] Integration requirements satisfied (see Dependencies → Integration checkpoint)
- [ ] Issues listed under **Blocks** are notified with a comment when this issue is accepted
- [ ] Prompt, seed and parameters recorded for every generation batch (`art/pixellab/`)
- [ ] New audio needs found during this work are appended to `P6-AUD-00`
- [ ] Context document §M updated with the final state (PR, merged commit, tests, final interfaces, downstream implications): `docs/planning/issue-context/ISSUE-0330.md`

## M. Execution and handoff state

> Maintained by whoever works on the issue (ISSUE_CONTEXT_WORKFLOW.md). Never mark an AC verified without evidence. Status values: `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IN REVIEW`, `DONE`.

- **Status:** DONE
- **Started:** 2026-11-28
- **Branch:** `codex/330-environment-review`
- **PR:** [#386](https://github.com/TronkIshere/Luna-Dust/pull/386).
- **Last verified commit:** [f368dfd](https://github.com/TronkIshere/Luna-Dust/commit/f368dfd7a80782b783221ea32f9b26415d3486c1).
- **Merged commit:** [9d098df](https://github.com/TronkIshere/Luna-Dust/commit/9d098df3e24e53c24083afdfcf977685c1329038).
- **Work completed:** Integrated the three common Tidecaves combat stages, the five new title backdrop layers and the three loading plates. Replaced all four 20-cell top-down kits, 46 three-state prop sheets and five seven-cell floor-decal sheets. Added periodic seeded-room materials, per-stage and per-prop floor casters, and archived the five unused early slice arena images.
- **Files changed:** Environment atlases and runtime terrain, lighting and stage resources, environment and capture tests, the manifest, [the Art Bible environment section](../../ART_BIBLE.md#13-environment-107-spec-54), and [environment provenance](../../../art/pixellab/environment/).
- **Tests run and results:** [Four lit kit samples](../phases/evidence/P65_ART04_SEEDED_ROOMS.png) · [46 prop sets](../phases/evidence/P65_ART04_PROPS.png) · [11 lit stages](../phases/evidence/P65_ART04_ARENAS.png) · [Title and loading](../phases/evidence/P65_ART04_FRONTEND.png). Godot 4.7.2 verifies the 36 walking-tile pairs on both axes per kit, distinct prop states, casters, procedural room navigation, exits, camp transitions and release export for Windows and Linux.
- **Canto I integration:** The environment kit runs on the V4 maps. Tidal pools take their materials from the matching region. The [approved Z5 Guild Hall](../phases/evidence/P65_GUILD_HALL_OAK.png) uses a continuous oak floor on the straight Z4–Z5 route. A Godot walkthrough verified the entrances in both directions, three roaming NPCs and the four-frame hearth animation. The integrated manifest passed with 487 assets and zero replacement flags. Staging verified three expeditions against the exported client and database.
- **AC status:** The environment inventory, layer and shadow captures, per-kit and stage renders, regression checks and source records are available in the review. The requester approved the environment groups and authorized the merge in the Codex session. [Approval record](https://github.com/TronkIshere/Luna-Dust/pull/386#issuecomment-7240664828)
- **Final interfaces and contracts:** The approved region maps, walk grids, item collision footprints, actor/boss scales and stage IDs are preserved. Seeded Ruins and Tidecaves use the new material wraps. Title/loading keep their production paths and dimensions.
- **Known limitations / remaining work:** Cliff and Sanctuary seeded renders are kit samples. Live procedural expeditions use Ruins and Tidecaves. Legacy fog/light masks and the loading vial belong to #331's FX inventory.
- **Blockers:** Prerequisites #326–328 are closed. GitHub confirms that #386 merged and #330 closed.
- **Decisions made during execution:** ImageGen follows the workflow used in #329. The host does not expose a seed. Archived pixel sources, exact prompts, packing parameters and source/output hashes pin the batches.
- **Downstream implications:** #332 can use the updated environment inventory and evidence once #330 is accepted.
- **Next exact action:** Use the merged art, Godot captures and test results for #332.
- **Recommended next-session reading list:** PROJECT_CONTEXT.md; this document; ISSUE-0326.md, ISSUE-0327.md, ISSUE-0328.md; the documents in §C

### Upstream change notices

—

### Session log

| Date | Session summary |
|---|---|
| 2026-11-28 | Integrated the three Tidecaves combat stages, replaced title and loading scenes, and rendered all 11 arenas under gameplay light. |
| 2026-11-28 | Replaced all four top-down kits, 46 props and 35 decals. Verified seeded rooms, floor casting, and the legacy arena retirement. |
