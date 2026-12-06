# Art pipeline

> **Canto I production** follows [CANTO_I_PRODUCTION_SPEC.md](CANTO_I_PRODUCTION_SPEC.md) §4–§5 (D-43…D-47) and the art bible delivered by [#292](https://github.com/TronkIshere/Luna-Dust/issues/292) `P6-ART-00`. The P2 placeholder section further down stays valid only for the slice placeholders.

## Canto I presentation (D-43, D-44, D-46, decided 2026-11-26)

The full rules are in [CANTO_I_PRODUCTION_SPEC.md](CANTO_I_PRODUCTION_SPEC.md) §4. This is the production summary every asset follows.

| Item | Rule |
|------|------|
| World grid | 640×360, integer scaled ×2/×3/×4/×6, letterboxed otherwise |
| Tiles | 32×32, three-quarter top-down |
| Exploration sprites | 32×48 cell, feet on the bottom row, 4 directions. Idle 1–2 frames, walk 4 per direction, interact 2. |
| Combat sprites | 144–160 px tall, 64–96 px wide, pivot at the feet. Bosses take 2 ranks and stand up to 208 px. About 30–40 drawn frames per rig; in-betweens by code; paper-doll layers (body, armour, cloak, weapon, effects) that only translate, flip or swap. |
| Combat stage | Side view, 640×272 over an 88 px decision bar, ranks 72 px apart. 11 backdrops (far wall, mid props, floor strip, foreground frame), each in 4 light tones by overlay. |
| Detail tier | Logo, key art, title and loading illustrations and expression portraits may use 2× density (1 art pixel = ½ world pixel) on a native-resolution layer. **Risk:** 1080p is 1.5×. #292 `P6-ART-00` checks it; if pixels look uneven, the tier moves to 3× density. World sprites never mix densities. |
| Palette | Luna Dust palette (Lore XIII-A + XIII-I ramps, plus fog `#1A1F1E`). Max 16 colours per world sprite, 24 per scene, 32 per detail-tier piece. 1 px `#060707` outline. No `#000000` or `#FFFFFF`. No semi-transparent pixels. |
| Lighting | Godot 2D lights and occluders. Light tones are overlays, not redrawn art. The Awakened casts no shadow. |
| Text | 12 px pixel font with full Vietnamese; no text inside images except the logo |
| Distinctiveness | Never name another game in a prompt or spec. Turn: pale-teal dust halo + floating moon shard. Target: crescent-shard brackets (teal ally, `#880808` enemy). HP: segmented dust vial. Stress: cracked crescent beside the portrait. |

**Toolchain** (delivered by #292): the original pxl sources and their one-command build (`art/src/**/*.px.js`, `tools/art/build.py`) were retired and removed from the repository (git history keeps them); the current art is packed by the `tools/art/build_*` and `pack_*` tools. The asset validator (`scripts/ci/validate_art.py`) rejects off-palette colours, too many colours, a wrong cell size, feet off the baseline, outline gaps, semi-transparent pixels and bounding-box jumps between adjacent frames. The full rules, the palette, the UI rules and the style slice are in the [Art Bible](ART_BIBLE.md).

**Detail tier at 1080p (D-49):** 2× density is kept; at 1080p the detail layer is presented with sharp-bilinear scaling (×3 nearest, then ÷2 box filter). See [ART_BIBLE §9.4](ART_BIBLE.md#94-1080p-detail-tier-check-ac-4--d-49).

## P2 placeholder art pipeline

> Superseded for Canto I art by the section above and the [Art Bible](ART_BIBLE.md). Kept for the P2 slice sheets in `game/assets/art/placeholder/`.

Use one low-detail top-down sheet and one more detailed staged combat sheet per unit. These original placeholder sprites establish the format for the slice. Their palette and proportions are temporary.

| Role | Outline | Main cloth | Cloth shadow | Highlight | Face and effects |
|---|---|---|---|---|---|
| Scout | `#1C1926` | `#3D656B` | `#263D49` | `#6B8C7E` | `#DBA751` |
| Foe | `#1C1926` | `#5C3552` | `#3D2741` | `#944F5C` | `#DC6358` |

Common metal is `#CBBD99`. Keep transparent areas at alpha zero and draw opaque pixels without antialiasing. Keep the silhouette and effect readable against the dark scene.

## Add a unit

1. Draw frame cells on a transparent grid in Aseprite or another pixel editor. Use a 64 × 64 cell for exploration and 96 × 96 for combat. Use two columns and one row per animation. Keep the feet anchored within the cell when swapping combat poses so a stationary attacker stays in place.
2. Export a standard RGBA PNG under `game/assets/art/placeholder/`. Name the exploration sheet `<unit_id>_map.png` and the combat sheet `<unit_id>_combat.png`, using lowercase letters, digits and underscores. Godot imports it as a lossless Texture2D with mipmaps off. Use a nearest filter and whole-pixel coordinates at integer scale.
3. In Godot add an AnimatedSprite2D, set Sprite Frames to a new SpriteFrames, and use **Add frames from a sprite sheet**. Set the horizontal count to 2 and the vertical count to the number of rows. Select the left and right cells for each row and add them in that order. Save the SpriteFrames beside the PNG as `<unit_id>_map.tres` or `<unit_id>_combat.tres`. Keep it and the PNG in version control along with Godot's import sidecar.
4. Use these row names in order. Loop the idle and movement clips. Play reactions once. Use 6 FPS for idle, walk and reactions, and 9 FPS for run.

| Sheet | Row order |
|---|---|
| Map | `idle`, `walk_up`, `walk_right`, `walk_down`, `walk_left`, `run_up`, `run_right`, `run_down`, `run_left`, `attack`, `hit`, `death` |
| Combat | `idle`, `attack`, `hit`, `death`, `stress` |

Checks use the Scout and Foe sheets as examples. Play both views in Godot, inspect the edge pixels at integer zoom, and verify that an attack changes frames at a fixed origin. Stress is a presentation clip for future events. Thresholds and outcomes belong to Java. A missing sheet, missing clip or wrong-sized cell fails the headless sprite check with a unit/view diagnostic.

The [Godot capture](planning/phases/evidence/P2_SPRITE_SCALE.png) shows Scout map, Scout combat, Foe map and Foe combat from left to right. The top row is 1× and the bottom row is 2×.
