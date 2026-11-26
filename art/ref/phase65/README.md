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

## Issue status

| Issue | Available for review | Still open |
| --- | --- | --- |
| #326 | Tracked source sheets with generation prompts and SHA-256, a manifest inventory and audit count for legacy placeholder flags. | Finish the card-by-card coverage audit and owner review. |
| #327 | Generated material ramps feed the regional tile kits, UI and sprites. Approved character sprites retain their original 16-color masters. | Complete a per-material and UI contrast audit. |
| #328 | Runtime room lights and occluders, sprite normal maps, selected creature emission and the existing Ruins far/near effects. | Broader deck, GPU budget and live state-invariance verification. |
| #329 | Render paths for 14 canon enemies and bosses, six additional party characters, portraits and NPC sample art. Creatures have four base source poses, bosses have six. Existing Knight and Awakened walk and skill animation mappings remain the approved references. | Dedicated walk cycles, per-skill keyframes and recruit gear variants for the remaining roster, plus NPC/portrait coverage. |
| #330 | Five Tidecaves layered arenas, ten painted exploration plates, three regional tile kits and geometry-preserving art for the authored Cliff, Hill Road, Hill Foot, Poor Quarter and Guild Hall layouts. | Wire and play through the complete Tidecaves/Canto I encounter routes once the server supplies them. Some painted layouts remain reference plates. Complete the procedural-room dressing and destructible-state catalog. |
| #331 | 43 skill icons, 26 canon item icons, title art, regional loading art, status and FX samples, control surfaces, and a slanted glass Luna Dust vial with gravity-aligned grains and progress fill. | Complete per-action VFX animation and UI polish across screens. |
| #332 | Asset validator, Godot fixture checks and a gameplay-sized capture command. | Owner review, live coverage and the zero-placeholder gate. |

The review uses the Codex image generator. No PixelLab or paid API calls were used. The battle and zone captures use fixtures and authored map data. The Tidecaves and Canto I encounters still need a live server playthrough.

## Frame sizes and anchors

| Group | Map | Combat |
| --- | --- | --- |
| Approved Knight and Awakened | 64?64, 8 directions, 4 frames each, (32, 58) pivot | 256?256, (128, 244) pivot, skill clips keyed by canon IDs |
| Review party and standard enemies | 32?48 still, feet registered near (16, 46) | 128?160, four source poses, feet registered near (64, 155) |
| Review bosses | 32?48 marker | 160?208, six source poses, feet registered near (80, 202) |

The review character atlases use a maximum of 16 project-palette colors per atlas. Regional environments use the 24-entry stone and teal ramp from the project palette. Layered arenas are 640?272, and compatible room plates are displayed at 288?176. The authored prologue and Sanctuary TileMaps keep their map-defined cell sizes and spawn/exit coordinates.
