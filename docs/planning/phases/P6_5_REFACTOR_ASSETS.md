# P6.5 — Refactor Assets (Detailed Phase Plan)

> Source: owner ruling **D-50** of 2026-11-26 ([OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md)) · Issues: [PHASE_ISSUE_INDEX.md](../execution/PHASE_ISSUE_INDEX.md#p65--refactor-assets) · Milestone `P6.5 — Refactor Assets` · Label `phase:P6.5`
> Runs alongside [P6](P6_CANTO_I_PRODUCTION.md). It opens only after every Phase 6 asset issue is closed.

## 1. Overview

| Item | Content |
|------|---------|
| Purpose | Replace every Phase 6 placeholder asset with detailed art that shares one art bible, one material palette and one dynamic lighting system |
| Why it exists | The owner judged the Phase 6 art to be placeholder quality (D-50). Backgrounds are nearly flat with few layers. Characters are flat colour masses without material shading, cast shadow or rim light, so they float off the background. Every pose comes from one body template with stiff joints. |
| Target direction | Close three-quarter top-down exploration (spec §4) and the side-view layered combat stage (D-46), with real depth: foreground, midground and background. Props have volume; their floor shadows come from runtime occluders (D-53). Each material (stone, wood, cloth, metal, water, crystal) is shaded its own way. Combat characters are detailed large sprites with layered costumes, outlined like the scene around them and lit by the same runtime light (D-53: assets are drawn neutral-lit; the game adds light and shadow). **Spirit only:** atmosphere and depth. No asset, character or look of another game is copied or named (D-44). |
| Tool | Pixel Lab through its MCP server, installed and run by a team member (D-53). The pxl toolchain and `tools/art/ingest.py` stay for slicing, palette snapping, edits, sheets and validation (§6c). |
| Entry criteria | [#294](https://github.com/TronkIshere/Luna-Dust/issues/294) `P6-ART-03`, [#295](https://github.com/TronkIshere/Luna-Dust/issues/295) `P6-ART-04` and [#297](https://github.com/TronkIshere/Luna-Dust/issues/297) `P6-ART-06` closed (the other Phase 6 asset issues already are), and the Pixel Lab MCP server installed by the team member who runs the generation |
| Exit criteria | [#332](https://github.com/TronkIshere/Luna-Dust/issues/332) `P65-GATE-01` accepted: no placeholder asset left, characters and backgrounds share one light, palette and view, and every character has its own poses |
| Feeds | [#126](https://github.com/TronkIshere/Luna-Dust/issues/126) `P7-GATE-G2`: no placeholder art ships |

## 2. Scope

- **In scope:** every asset in `art/assets.json` that Phase 6 produced. That covers characters, enemies, bosses, portraits, environments, backdrops, title and loading art, the UI kit, FX, skill art and item icons. Also in scope: the art bible v2, the material palette and dynamic lighting.
- **Out of scope:** new content beyond the D-37 envelope. Changes to rules, layouts or sizes.
- **Constraints:** the D-43 sizes and grids (32×32 tiles, 32×48 map sprites, 144–160 px combat sprites, 640×272 stage, 12 px UI) and the D-46 views stay: they are the *world* sizes an asset occupies. Changing any of them needs an owner ruling. **Art-pixel density may rise (D-52):** an asset may be drawn at 2× or more and shown scaled to its world size on the detail layer (§6b). Light is presentation only: the rules state hash never changes.

## 3. Issues (in order)

| # | Issue | Key | Delivers |
|---|-------|-----|----------|
| 6.5.1 | [#326](https://github.com/TronkIshere/Luna-Dust/issues/326) | `P65-ART-01` | Art bible v2: character cards, three-quarter view rules, lighting rules, the asset inventory in generation groups, the placeholder flag in the manifest. **Blocks every other 6.5 issue.** |
| 6.5.2 | [#327](https://github.com/TronkIshere/Luna-Dust/issues/327) | `P65-ART-02` | Material colour ramps with shadow, highlight, rim and glow colours, as the shared palette |
| 6.5.3 | [#328](https://github.com/TronkIshere/Luna-Dust/issues/328) | `P65-GD-01` | Dynamic lighting: sources, glow, cast shadows and ambient per scene |
| 6.5.4 | [#329](https://github.com/TronkIshere/Luna-Dust/issues/329) | `P65-ART-03` | Every character redrawn, one sheet each with distinct poses, including enemies, bosses and portraits |
| 6.5.5 | [#330](https://github.com/TronkIshere/Luna-Dust/issues/330) | `P65-ART-04` | Backgrounds and environments in layered three-quarter depth with parallax where it suits |
| 6.5.6 | [#331](https://github.com/TronkIshere/Luna-Dust/issues/331) | `P65-ART-05` | Vial, emblem, title, FX, UI kit, skill art, item icons and any remaining placeholder |
| 6.5.7 | [#332](https://github.com/TronkIshere/Luna-Dust/issues/332) | `P65-GATE-01` | Integration and acceptance: the phase gate |

## 4. Dependencies

Native GitHub "blocked by" links are the source of truth.

| Issue | Blocked by | Feeds |
|-------|-----------|-------|
| 6.5.1 #326 | #294, #295, #297 (Phase 6 asset issues) | all 6.5 issues |
| 6.5.2 #327 | 6.5.1 | 6.5.3–6.5.7 |
| 6.5.3 #328 | 6.5.1, 6.5.2 | 6.5.4, 6.5.5, 6.5.7 |
| 6.5.4 #329, 6.5.5 #330 | 6.5.1, 6.5.2, 6.5.3 | 6.5.7 |
| 6.5.6 #331 | 6.5.1, 6.5.2 | 6.5.7 |
| 6.5.7 #332 | 6.5.1–6.5.6 | #126 `P7-GATE-G2` |

**Parallel work:** 6.5.3 and 6.5.6 can run at the same time. After 6.5.3, 6.5.4, 6.5.5 and 6.5.6 can all run in parallel.

## 5. Placeholder tracking

- Every Phase 6 manifest entry carries `"placeholder": true`. The open Phase 6 asset issues add it to their new entries, and #326 adds it to the entries that already exist.
- `scripts/ci/validate_art.py` reports the placeholder count (#326). A 6.5 issue removes the flag only for assets it has replaced.
- The gate #332 needs a count of 0.

## 5a. Specs from Phase 6

The open Phase 6 asset issues ship only shared placeholders, one per function. Their main output is a detailed spec that Phase 6.5 generates from:
- #294 writes `docs/art/specs/skills.md`, which feeds #331.
- #295 writes `docs/art/specs/enemies.md`, which feeds #329.
- #297 writes `docs/art/specs/items.md`, which feeds #331.

#326 folds these specs into the inventory and the generation batches.

## 6. Cost rules (whole phase)

1. **Generate by group, never sprite by sprite.**
   - All poses of one character go in one sheet.
   - The three vial layers are generated in one run.
   - One scene's props are generated in one run.
   - The FX set (dust, glow, shards) is generated in one run.
   - UI pieces that share a style are generated in one run.
2. **Record every group.** Each group's prompt, seed and parameters go in `art/pixellab/<group>.json`, so the group can be remade or edited without starting over.
3. **Review by group.** A team member other than the one who generated it reviews each group once, never single sprites. The owner's approval is not needed (D-52).
4. **Fewest generations.** Follow the batch plan in §6a. Variants that differ only by palette or a small swap (recruit variants, the boss phase tint, the Tidewarden heart states, VFX colour variants) are made with pxl from the generated sheet, never generated. A reference sheet from an earlier batch (§6a "Reference") is passed to the next related batch instead of re-rolling for consistency.
5. **This plan may be changed by the team** when a better batching is found (D-52): record the change in this section and in the issue §M.

### 6a. Batch plan (one generation each; split only when a Pixel Lab canvas limit recorded by #326 forces it)

| Batch | Issue | Contents | Reference | Generations |
|---|---|---|---|---|
| `sheet_<hero>` | #329 | One per hero: the Awakened, Knight, Rogue, Barber-Surgeon, Dustreader, Priestess, Julian, Alice. Combat key frames (including every skill key frame of `docs/art/specs/skills.md`) and the 4-direction map set on one sheet | the ART_BIBLE v2 card | 8 |
| recruit variants | #329 | `_r1`, `_r2` of each class | the class sheet: palette, hair and one accessory swapped with pxl (the #293 rule) | 0 |
| `portraits_<hero>` | #329 | All expressions of one character in one sheet (detail tier, 2×) | `sheet_<hero>` | 9 (8 heroes + merchant) |
| `lineup_town` | #329 | Merchant, old woman, child and the 5 keepers as one lineup, sliced | `sheet_awakened` for scale | 1 |
| `sheet_<enemy>` | #329 | One per enemy and boss: combat poses and the map sprite (`docs/art/specs/enemies.md`) | the "Reference" field of each enemy | 14 |
| `kit_<region>` | #330 | Tiles, damage overlays and props of one region | — | 4 |
| `backdrop_<region>` | #330 | All backdrop layers of one region's combat stages | `kit_<region>` | 4 |
| `icons_skills` | #331 | All 43 skill icons on one sheet (cells in the skills spec) | — | 1 |
| `icons_items` | #331 | All 26 item icons on one sheet (cells in the items spec) | `icons_skills` | 1 |
| `fx_library` | #331 | The VFX library of the skills spec plus the FX set (dust, dust_1, glow, shards) | — | 1 |
| `ui_kit` | #331 | UI kit, status and rarity icons | `icons_skills` | 1 |
| `vial`, `title` | #331 | The three vial layers; emblem, logo and title text | — | 2 |

About 46 generations for the whole phase, before re-rolls. Re-roll a batch only for a failed check (§7) or a failed group review, never for single sprites.

### 6b. Density (D-52)

| Asset | Authored at | Shown as |
|---|---|---|
| Skill and item icons | 2× (64×64 art px for a 32×32 icon) | 32×32 world px in grids and bars; the 2× source fills the 3× inspect view (96×96 world px) |
| Status and rarity icons | 2× (24×24 / 16×16) | 12×12 / 8×8 world px |
| Portraits, logo, title, loading | 2× (unchanged, detail tier) | as before |
| Combat sprites and bosses | 1× by default; 2× allowed for a sheet when 1× loses the card's signature detail (record why in the batch record) | 144–208 world px tall |
| Map sprites, tiles, props, VFX | 1× (grid seams and motion read better than detail) | world size |
| Backdrop far layers | 1×, or 2× on the detail layer when it helps depth | 640×272 |

Density and light are independent: every density is drawn neutral-lit (D-53).

A 2× asset declares its density in `art/assets.json` (`"density": 2`, with `cell` in art pixels) so the validator and the presenter scale it; #326 adds the field. The detail layer and its 1080p sharp-bilinear scaling (D-49) present every 2× asset, so one screen may mix densities, like a layer laid over the background.

### 6c. From generation to the game (D-53)

1. **Prompt** from the spec fields and the art bible v2 card, with "neutral flat ambient lighting, no cast shadow, no rim light, no glow, transparent background" for everything the game lights. Record prompt, seed and parameters in `art/pixellab/<batch>.json`.
2. **Ingest:** `python tools/art/ingest.py <sheet>.png --cell W H --out art/build/pixellab/<batch> --names <ids>` cuts the sheet by the spec's sheet cells, snaps every pixel to `art/palette.json` and alpha to 0/255, and prints how many pixels moved. Many moved pixels on one cell means a re-prompt, not hand repair.
3. **Fix in pxl** only what the validator rejects (outline gaps, feet off the baseline, frame jumps). No repainting of light.
4. **Register and validate:** add the entry to `art/assets.json` (with `"density"` for 2× art, without `"placeholder"`), run `python old_files/tools/art/build.py`.
5. **Derived maps, never generated:** normal maps (pxl `normals`/`bump`) and light occluders (from the sprite's alpha) are built by tools for #328; emission comes from palette keys.
6. **Group review** by a team member under the runtime lighting captures (§7).

## 7. Testing

- The asset validator runs in CI: palette v2, cell sizes, baseline, outline and frame jumps, plus the placeholder count.
- The existing character, environment, front-end and UI tests keep passing.
- Lighting has its own tests:
  - presentation invariance (the rules state hash is unchanged);
  - each light band gives a distinct tone;
  - flicker reduction works;
  - the frame-time budget is met.
- Each group gets captures under the dynamic lighting.

## 8. Risks

| Risk | Warning signs | Mitigation | Fallback |
|------|---------------|-----------|----------|
| Pixel Lab cannot produce a D-43 size or frame layout | The 6.5.1 limits record shows a gap | Generate at the supported size and cut or assemble the frames by integer steps | Owner ruling on the size |
| Generated colours drift off the palette | Validator palette failures | Pass the palette image to generation; quantise to palette v2 | Hand fix with pxl |
| Characters still look alike | Silhouette comparison shows the same body | Character cards define build and stance before generation | Regenerate that group |
| Credit spend grows | Many re-runs of one group | The §6a batch plan, recorded seeds, review by group | Pause and ask the owner |
| Lighting cost on low-end machines | Stress test over budget | Light count limits per scene | Baked light masks |

## 9. Deliverables

- Art bible v2.
- Palette v2.
- Lighting system.
- New character, environment, UI and FX art with generation records.
- The closure record with captures and a placeholder report of 0.

## 10. Phase closure

[#332](https://github.com/TronkIshere/Luna-Dust/issues/332) `P65-GATE-01` accepted, with a team member's approval of every asset group (D-52: no owner approval needed).

### 10.1 Closure record — 2026-11-28

The integrated Canto I build includes environments from [#386](https://github.com/TronkIshere/Luna-Dust/pull/386), characters from [#381](https://github.com/TronkIshere/Luna-Dust/pull/381), and UI, icons and effects from [#367](https://github.com/TronkIshere/Luna-Dust/pull/367). The approval and merge authorization for the final environment groups were recorded from the Codex session. [Approval record](https://github.com/TronkIshere/Luna-Dust/pull/386#issuecomment-7240664828)

| Check | Evidence |
| --- | --- |
| Phase 6 placeholder removal | The validator reports 487 assets, 0 errors and 0 placeholder flags. Of 241 baseline placeholders, 82 paths contain new art and 159 paths were retired from the game. The export tree contains none of the 241 baseline image blobs. The combat HUD loads the approved status icons in both standard and colorblind modes. [Inventory diff](evidence/P65_PHASE6_INVENTORY_DIFF.csv) |
| Shared lighting, palette and view | [Palette](evidence/P65_ART02_ramps.png), [lighting](evidence/P65_GD01_LIGHT_COMPARE.png), [Z0–Z5](evidence/CANTO_I_WORLD_V4/zone-views.png), [final Z5](evidence/P65_GUILD_HALL_OAK.png), [seeded rooms](evidence/P65_ART04_SEEDED_ROOMS.png), [11 arenas](evidence/P65_ART04_ARENAS.png), and [title and loading](evidence/P65_ART04_FRONTEND.png). |
| Distinct characters | [Silhouette sheet](evidence/P65_ART03_CHARACTERS_SILHOUETTES.png), [recruit walk](evidence/P65_ART03_RECRUIT_WALK.gif), [enemy walk](evidence/P65_ART03_ENEMY_WALK.gif), and [boss phase changes](evidence/P65_ART05_SIXKEY_PHASES.gif). |
| UI and VFX | [Combat UI](evidence/P65_ART05_UI.png), [loading and VFX](evidence/P65_ART05_LOADING_AND_VFX.gif), and [Guard and Bleed](evidence/P65_ART05_GUARD_BLEED.gif). |
| Runtime | [Godot 4.7.2 and export checks](https://github.com/TronkIshere/Luna-Dust/actions/runs/46152343561) passed on the environment integration. The integrated staging run matched the exported client and database across three expeditions. The closing PR records validation for the final HUD cleanup. |

The closing PR and [#332](https://github.com/TronkIshere/Luna-Dust/issues/332) record the final acceptance and validation. [#126](https://github.com/TronkIshere/Luna-Dust/issues/126) tracks its own remaining G2 criteria.

## 11. Owner ruling D-50 (2026-11-26)

1. **Phase 6 art is placeholder.** Phase 6 asset issues only have to run and let gameplay and flow be tested.
   - No refinement, no polish and no revision loops.
   - No skills, to save tokens.
   - Each Phase 6 asset issue carries the banner "PLACEHOLDER, sẽ bị thay ở Phase 6.5".
   - Their creative review at #116 is replaced by a functional check.
   - The open asset issues (#294, #295, #297) use one shared placeholder per function and write the detailed specs of §5a.
2. **Phase 6.5 replaces the art** with Pixel Lab through MCP. The phase follows the issue order in §3 and the cost rules in §6.
3. **D-45 is amended for art only.** The producer is Pixel Lab, directed by Claude from the art bible v2. Claude still drafts the text.

## 12. Tools and skills

| Tool | Use |
|------|-----|
| Pixel Lab MCP | All new art (6.5.4–6.5.6) |
| pxl (`old_files/tools/art/pxl`) | Edits, slicing, sheets, palette quantising and validation |
| `pxl-pixel-art` skill | Hand fixes on generated art |
| `/asset-audit` | Before each 6.5 merge |
| context7 MCP | Godot 2D lighting API (6.5.3) |
| `ponytail:ponytail-review` | Code review (6.5.3 and validator changes) |

These P6 rules still apply:
- §12 rule 1: write to the paths the issue names.
- §12 rule 2: the never-unattended skills.
- §12 rule 6: validation.
