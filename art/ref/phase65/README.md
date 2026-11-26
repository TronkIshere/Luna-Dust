# Phase 6.5 review

This branch continues the approved art at `600f53e`. The approved Knight and Awakened walk and combat sheets, the Ruins Hall v3 scenes and the five approved Ruins pairs are the comparison baseline.

## Open the review

1. Open `game/project.godot` in Godot 4.7.2.
2. Run `godot --headless --path game --script res://tests/phase65_art_test.gd` from the repository root to verify asset routing, frame sizes, region art and tile seams.
3. Run `godot --path game --script res://tests/capture_phase65_art.gd -- <absolute-output-dir>` with a graphical display to render the arena, map and loading samples. The capture uses explicit battle fixtures and authored zone data.
4. Review the generated art against [the source sheets and their prompts](source/generation.json). To rebuild the runtime files, run `python tools/art/phase65_batch.py` and `python tools/art/ui_theme.py` with Pillow, NumPy and SciPy installed, then reimport in Godot.

## Galleries

- [Combat arenas](review/arenas.png) and [five authored exploration zones](review/maps.png), captured in Godot. [Painted map plates](review/map-plates.png) show the matching-door room art and overland concepts.
- [Combat and map silhouettes](review/characters.png) and [portraits](review/portraits.png).
- [Loading vial at 0%, 25%, 50% and 100%](review/loading-vial.png), captured in Godot.
- [Manifest inventory](inventory.json) lists the review assets, approved baseline and flagged legacy entries.

## Follow-up review

- [Hero walks](review/hero-walk.png) and [hero skill poses](review/hero-keyframes.png). The six added heroes have four cardinal directions with two contact poses per direction. The approved pair has eight directions.
- [Standard enemy poses](review/enemy-poses.png) and [boss poses](review/boss-poses.png). Each standard enemy has nine poses. Each boss has twenty, including four phase-change poses. Maddened Merfolk dives at defeat.
- [Four light bands](review/lighting.png), [prop states](review/prop-states.png), [title](review/title.png) and [UI states](review/ui-kit.png) were captured in Godot.
- [Skill VFX](review/skill-vfx.png) contains the forms used by all 43 skill IDs. The game plays these as animated strips with presentation light and reduces movement and flashes under the accessibility setting.
- [Removed Phase 6 assets](retired.json) links each retired bitmap to the resource that replaced it. Run `python tools/art/phase65_inventory.py --check` to compare the tracked inventory with the manifest.

## Issue status

| Issue | Available for review | Still open |
| --- | --- | --- |
| #326 | Tracked source sheets with generation prompts and SHA-256, a manifest inventory and audit count for legacy placeholder flags. | Finish the card-by-card coverage audit and record PixelLab MCP limits. The current sources were generated through ImageGen. |
| #327 | Palette v2 provides eight machine-readable material ramps using the existing colour swatches. The art validator measures five standard UI colour pairs. | Review status silhouettes and contrast across the complete set of EN/VI gameplay screens. |
| #328 | Four measured combat ambient bands, ground shadows including the Awakened exception, sprite normals, prop occluders, and emission for selected units, skills and the guild fireplace. | Measure a low-end GPU stress run and compare authoritative state hashes against the relevant live server flows. |
| #329 | Ten 9-pose enemy atlases, four 20-pose boss atlases, 33 added hero skill clips, four-direction walk for the six added heroes, and 48 expression portraits. The approved pair still has its complete walk and skill sets. | Complete the ten recruit variants, remaining NPC expression coverage, and card-specific take review. Some skill clips use one unique action pose framed by the idle pose. |
| #330 | Five Tidecaves layered arenas, ten painted exploration plates, three regional tile kits and geometry-preserving art for the authored Cliff, Hill Road, Hill Foot, Poor Quarter and Guild Hall layouts. | Wire and play through the complete Tidecaves/Canto I encounter routes once the server supplies them. Some painted layouts remain reference plates. Review procedural room dressing and destruction art. All 46 original environment props and five overlays now have mapped replacements. |
| #331 | 43 skill icons, 26 canon item icons, 24 VFX strips, ten control strips, regional loading/title art and a slanted Luna Dust vial with progress fill. | Review status-duration FX, the remainder of the UI kit, and all front-end screens in EN/VI. |
| #332 | Asset validator, Godot fixture checks and a gameplay-sized capture command. | 125 legacy bitmaps have been removed. The inventory still contains 132 flagged entries. Live playthrough and independent asset-group review remain open. |

The review uses the Codex image generator. No PixelLab or paid API calls were used. The battle and zone captures use fixtures and authored map data. The Tidecaves and Canto I encounters still need a live server playthrough.

## Frame sizes and anchors

| Group | Map | Combat |
| --- | --- | --- |
| Approved Knight and Awakened | 64?64, 8 directions, 4 frames each, (32, 58) pivot | 256?256, (128, 244) pivot, skill clips keyed by canon IDs |
| Review party and standard enemies | 32?48, four directions for heroes and still frames for enemies, feet near (16, 46) | 128?160, action clips for heroes and nine frames for standard enemies, feet near (64, 155) |
| Review bosses | 32?48 marker | 160?208, twenty source poses, feet registered near (80, 202) |

The review character atlases use a maximum of 16 project-palette colors per atlas. Regional environments use the 24-entry stone and teal ramp from the project palette. Layered arenas are 640?272, and compatible room plates are displayed at 288?176. The authored prologue and Sanctuary TileMaps keep their map-defined cell sizes and spawn/exit coordinates.

## Validation

Godot 4.7.2 passed the offline suite and Windows/Linux exports. The Godot capture includes all 11 arenas and four arena light bands. The art validator checked 626 assets with zero raster or palette errors. The five standard palette contrast pairs measure 12.29:1, 5.58:1, 8.85:1, 3.82:1 and 4.82:1 in validator order. To check the asset-count gate, run `python scripts/ci/validate_art.py --require-no-placeholders`. The 132 flagged entries include 16 historical evidence images. The gate remains open.
