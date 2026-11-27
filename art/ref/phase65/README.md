# Phase 6.5 review

This branch continues from `600f53e` and includes the Canto I class and boss changes from `3e1ebbc`. The approved Knight and Awakened sheets, Ruins Hall v3, and five approved Ruins pairs remain the reference for palette, scale, silhouette, layered depth and lighting.

## Open the review

1. Open `game/project.godot` in Godot 4.7.2.
2. Run `python scripts/ci/validate_local.py --godot-only` for the Godot suite and Windows/Linux exports. Run `python scripts/ci/validate_local.py --java-only` for the Java rules, Canto I boss and replay tests.
3. Run `python scripts/ci/validate_art.py --require-no-placeholders` and `python tools/art/phase65_inventory.py --check` for the technical art gate.
4. To regenerate the runtime art, run `python tools/art/phase65_batch.py` and `python tools/art/ui_theme.py` with Pillow, NumPy and SciPy, then reimport in Godot. [ImageGen sources and prompts](source/generation.json) record the production inputs. The [recruit profiles](recruit-variants.json) record the local palette and stance changes.
5. Render through the game with `godot --path game --script res://tests/capture_phase65_art.gd -- <absolute-output-dir> [<wire-fixtures.json>]`. The optional wire fixtures render the exploration rooms with the production presenter.

## Galleries

[Encounter scale in Godot](review/encounter-scale.png) compares the same Knight against Tide-Eye at class scale and Tidewarden at 1.25× on the map and 2× on the combat stage. Measurements use the longer dimension of the resting silhouette.

[Godot map captures for all four bosses](review/boss-map-walk.png) show the updated art beside Knight. Root-Mother, Moonwatch Beast, Tide-Eye Matriarch and Tidewarden each have four frames per cardinal direction at 5 fps, with a shared ground anchor on a 32×48 canvas and a 1.25× silhouette scale. [All ten normal enemies](review/enemy-map-detail.png) have new map idles at class scale. The [portable Godot SpriteFrames project](review/Luna-Dust-boss-map-SpriteFrames.zip) includes an animated review capture and four 512×512 source canvases. The [earlier boss scale captures](review/four-bosses-with-knight.png) include the combat reference at 2×. The [map ink pass comparison](review/boss-map-before-after.png) shows the previous and revised rendering under the same room lighting. The revision uses the Knight's contiguous dark shapes, selective highlights and nearest-neighbor display. The [Matriarch highlight comparison](review/tide-eye-matriarch-rim.png) shows the extra steel edges and teal eyes preserved at 32×48, with the same map lighting and 1.25× boss scale.

Each combat enemy now uses the same limited material palette as its approved map sprite. The [boss comparison](review/boss-map-combat-colors.png) and [regular foe comparison](review/enemy-map-combat-colors.png) show the colors under both Godot lighting setups.

- [Eleven combat arenas](review/arenas.png), [exploration by region](review/exploration-regions.png), [painted map plates](review/map-plates.png) and [environment prop states](review/prop-states.png).
- [Hero walks](review/hero-walk.png), [hero skill poses](review/hero-keyframes.png), [recruit variants](review/recruits.png) and [NPC walk and wake-up poses](review/npc-walk-and-wake.png).
- [Standard enemies](review/enemy-poses.png), [boss poses](review/boss-poses.png), [story and class expressions](review/portrait-expressions.png) and [recruit expressions](review/recruit-expressions.png).
- [Title and wordmark](review/title.png), [UI states](review/ui-kit.png), [status glyphs in combat](review/combat-statuses.png), [skill VFX](review/skill-vfx.png), [four combat light bands](review/lighting.png) and [Luna Dust loading vial](review/loading-vial.png).

## Issue status

| Issue | Available for review | Open verification |
| --- | --- | --- |
| #326 | Art Bible, [manifest with one batch per entry](inventory.json), [generation records](source/generation.json), and archived reference captures. | The Codex image route was available. PixelLab MCP limits were unavailable for live measurement. Confirm the final character cards against the captures. |
| #327 | Eight material ramps use the existing palette swatches, with shadow, highlight, rim and glow roles validated by the script. Standard UI pairs measure 12.29:1, 5.58:1, 8.85:1, 3.82:1 and 4.82:1 in validator order. | Visual review of semantic glyphs and state colours in context. |
| #328 | Runtime ambient bands, sprite normals, selected creature and VFX emission, ground shadows, room and prop occluders. The Awakened stays shadowless. | The local stress measurement is one graphics configuration. Additional hardware and online routes remain available for review. |
| #329 | Ten 9-pose enemy atlases, four 20-pose boss atlases, 33 added hero skill clips, 10 recruit variants, four-direction walks for six heroes and three NPCs, and 96 expressions. Knight and Awakened keep their approved eight-direction walks and ten original skill clips. | Review all takes. Some skill clips pair a unique action keyframe with reused anticipation or recovery. Bosses have four-direction map walks. Regular enemy map sprites have a resting pose. The Awakened wake-up resource precedes a complete playable prologue. |
| #330 | Four tile kits, eleven combat arenas, ten painted map plates, all 46 prop footprints and five damage overlays. Collision, exit routing, existing region geometry and Ruins tile seams were checked. | The rendered room evidence covers each region. A full online route through the Canto I set pieces remains unverified. |
| #331 | 43 skill icons and clip IDs, 26 canon item icons, 24 VFX strips, 15 control strips, accessible status glyphs, layered title art and the Luna Dust vial. | Review effects that persist across turns. The action-triggered strips and isolated status glyphs are implemented. |
| #332 | The strict validator reports 611 assets, zero raster or palette errors and zero placeholders. [Retirement log](retired.json) records 241 replaced runtime bitmaps. [Historical evidence](baseline-evidence.json) preserves the original 16 images with their hashes and Phase 6.5 captures. | Independent review of every art group is required by D-52. Issue #332 is awaiting acceptance. |

## Validation

Godot 4.7.2 passed the offline suite and Windows/Linux exports. Java passed its rules and golden replay suite, including the ten standard enemies, four bosses and their wire IDs. The packaged Windows build launched its bundled Java and completed the seed-11 Expedition through extraction with two fights and nine moves, then reproduced the authoritative state hash on replay. Repeating seed 11 with reduced flicker produced the same authoritative hash as the default run. The Canto I checks and local Expedition are separate from a complete online story playthrough.

The rendered eight-fighter Tide Pool stress fixture drew 120 measured frames at 640×360 with VSync disabled on Intel OpenGL compatibility. Frame time was 0.83 ms median and 2.11 ms p95. This was a local measurement on this renderer.

The [cross-runtime boss captures](review/boss-wire-transitions.png) show the third frame of each four-frame transition. The test feeds Godot the four opening replies from Java's Canto I ranked authority and a real phase-transition event from each boss simulation. Godot validates the v2 replies, selects each boss arena and plays its four-frame transition. To repeat the check, run `python scripts/ci/validate_local.py --java-only`, then `godot --headless --path game --script res://tests/canto_boss_art_wire_test.gd -- <absolute-path-to-build/canto-boss-art-wire.json> <absolute-path-to-contracts/v2/schema.json>`. The exported normal runtime still loads the P3 pack. Starting the four Canto I boss scenarios through that runtime returned `invalid_command`. Canto I pack activation and the end-to-end prologue remain in [#114](https://github.com/TronkIshere/Luna-Dust/issues/114).

All generation for this branch used the Codex image generator. Knight and Awakened retain their approved 16-colour palette and 64×64 map and 256×256 combat cells. Added heroes use 32×48 map and 128×160 combat cells. Standard enemy combat frames are 128×160. Boss combat frames are 160×208. Layered arenas remain 640×272, and room layouts retain their authored geometry.
