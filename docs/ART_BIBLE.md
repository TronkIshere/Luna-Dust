# Luna Dust Art Bible (Canto I)

> - **Issue:** #292 `P6-ART-00`. Every Canto I asset follows this page. Mass production (#107, #293–#298) starts from it.
> - **Status:** written by Claude under the owner's delegation (2026-11-26, D-45). Owner creative review batched at #116.
> - **Sources, in order:** [CANTO_I_PRODUCTION_SPEC.md](CANTO_I_PRODUCTION_SPEC.md) §4–§5 (D-43, D-44, D-46, D-47) → the Lore Bible annexes XIII-A, XIII-I and XIII-J ([LORE_BIBLE_CANTO_I.md](canon/LORE_BIBLE_CANTO_I.md)) → [ART_PIPELINE.md](ART_PIPELINE.md). Character and enemy cards live in [CANTO_I_PLAN.md](canon/CANTO_I_PLAN.md) §5–§6.
> - **Distinctiveness (D-44):** this page, every card and every prompt describe qualities only and never name another game.

## 1. Palette

The **Luna Dust palette** is Lore XIII-A plus the XIII-I environment ramps, plus the fog colour the spec adds. The machine-readable copy is [art/palette.json](../art/palette.json); the validator reads it, so it is the single source.

| Group | Colours |
|---|---|
| Ground and shadow (≈ 70 % of a frame) (XIII-A §1) | `#060707` Hố Đen · `#121212` Bóng Tối · `#1E1E1E` Đá Than · `#232624` Đá Than Xanh · `#363636` Đá Xám · `#424242` Đá Sáng · `#34352F` Khung Giao Diện |
| Warm neutrals: cloth, armour, leather (≈ 20 %) (XIII-A §2) | `#4E4E42` Ô Liều Tối · `#5A5A4E` Ô Liều Giữa · `#727266` Ô Liều Sáng · `#7E7E72` Ô Liều Xám · `#584838` Da Thuộc · `#685848` Da Thuộc Sáng · `#96968A` Tro Xương Tối · `#AEAEA2` Tro Xương · `#C6C6BA` Tro Xương Sáng · `#D2D2C6` Trắng Ngà |
| Dungeon light (combat backdrops) (XIII-A §3) | `#182828` Sương Xanh Tối · `#284848` Sương Xanh · `#385858` Ánh Xanh Lục Lạnh |
| Blood and damage (XIII-A §4) | `#380808` Máu Khô · `#580808` Máu Sẫm · `#780808` Máu · `#880808` Máu Tươi · `#881818` Máu Sáng |
| Luna Dust accents (magic, crystals, selection only) (XIII-A §5) | `#8FC7C4` Bình tĩnh · `#C9B26A` Lo âu · `#B5483A` Giận dữ · `#6F7FB8` Sợ hãi · `#9A6FB5` Nhiễm sâu · `#B8862B` Chọn mục tiêu |
| Faction colours (badges, banners, one garment area) (XIII-A §6) | `#8C7A4A` Faction Hoàng gia · `#8FA3A8` Faction Aeloria · `#8A5A2B` Faction Hội Mạo hiểm giả · `#B5651D` Faction Địa Tộc · `#3E4A32` Faction Cổ Duệ · `#B9B07A` Faction Cổ Duệ · `#3FA9A0` Faction Ngư nhân |
| Environment ramps, dark → light (XIII-I §2) | Đá tường, sàn đá: `#121212` → `#363636` → `#5A5A4E` → `#AEAEA2`<br>Gỗ cũ (bàn, ghế, tủ): `#1E1712` → `#2E2219` → `#4A3626` → `#6B5238`<br>Vải, thảm, rèm: `#2A0808` → `#580808` → `#880808` → `#A3463A` → `#580808` → `#880808`<br>Kim loại gỉ, song sắt: `#1A1512` → `#3A2A20` → `#6B3A22` → `#8C5A38`<br>Rêu, ẩm mốc: `#1C2420` → `#2E3A30` → `#4F5A3A` → `#6E7A50`<br>Vàng đồng, đồ trang trí hoàng gia: `#3A2E18` → `#6B5A30` → `#8C7A4A` → `#B8862B` → `#8C7A4A` → `#B8862B`<br>Nến, đuốc: `#6B3A22` → `#A5612A` → `#D9A441` → `#F0D58A`<br>Luna Dust trong môi trường: `#2E4A48` → `#5E8F8C` → `#8FC7C4` → `#C6E6E2` → `#8FC7C4`<br>Xương, bụi trắng, giấy cũ: `#3E3A32` → `#6E6A5C` → `#AEAEA2` → `#C9C4B0` → `#AEAEA2` |
| Added by the spec (spec §4.4) | `#1A1F1E` Fog (logo, menus) |

64 distinct colours. Names are the Lore Bible's (Vietnamese). The environment ramps reuse some colours from the rows above.

**Rules**

| Rule | Value |
|---|---|
| Share of a frame | ≈ 70 % ground and shadow, 20 % warm neutrals, 10 % accent (blood, Luna Dust, selection gold) (XIII-A §7) |
| Saturation | Low everywhere except blood and Luna Dust |
| Brightest colour | `#D2D2C6` only at a focal point: a glowing eye, a blade edge, a selection rim |
| Factions | A faction colour covers a badge, a banner or one garment area, never a whole figure |
| Exploration sprites | Groups XIII-A §1–§2 plus one hair or accessory colour per character |
| Colours per asset | World sprite or tile ≤ 16 · scene or backdrop ≤ 24 · detail-tier piece ≤ 32, all from the palette |
| Outline | 1 px `#060707` around every world sprite (characters, enemies, props that stand on the floor). Tiles, scenes and backdrops have none. |
| Forbidden | `#000000`, `#FFFFFF`, any semi-transparent pixel, any colour outside the palette |

## 2. Grid, scale and density tiers

| Item | Rule (spec §4.1, D-43) |
|---|---|
| World grid | 640×360, integer-scaled ×2 (720p), ×3 (1080p), ×4 (1440p), ×6 (4K), letterboxed otherwise |
| Tiles | 32×32, close three-quarter top-down |
| Exploration sprites | 32×48 cell, feet on the bottom row, 4 directions; idle 1–2, walk 4 per direction, interact 2 |
| Combat sprites | 144–160 px tall, 64–96 px wide, pivot at the feet; bosses 2 ranks, up to 208 px |
| Combat stage | Side view, 640×272 above the 88 px decision bar; ranks 72 px apart |
| **World tier** | 1 art pixel = 1 world pixel. Every exploration and combat sprite, tile, prop and backdrop. |
| **Detail tier** | 2× density (1 art pixel = ½ world pixel) for the logo, key art, title and loading illustrations and expression portraits, on a native-resolution layer. One piece never mixes tiers. **Phase 6.5 (D-52):** icons are authored at 2×, and any other asset may be when 1× loses detail; it is shown at its world size on the detail layer. The density table is [P6.5 plan §6b](planning/phases/P6_5_REFACTOR_ASSETS.md#6b-density-d-52). |
| **1080p presentation** (D-49) | At 1080p a 2× art pixel is 1.5 screen pixels. Nearest scaling makes it 1 or 2 px wide (measured, §9.4). The detail layer therefore scales up ×3 with nearest and down ÷2 with a box filter (sharp-bilinear). 720p, 1440p and 4K stay pure nearest. |

## 3. Silhouette, proportion and light

- **Silhouette first.** Each character and enemy has a three-word silhouette that still reads when the figure is filled black. Classes never share one:

| Who | Silhouette |
|---|---|
| Knight | square shield, longsword, plumeless helm |
| Rogue | hooded, crouched, twin knives |
| Barber-Surgeon | long apron, hunched, bone saw |
| Dustreader | tall robe, raised lens, thin arm |
| Priestess | veiled, straight-backed, rod upright |
| The Awakened | broken pauldron, sword-hugging, shadowless |
| Julian | soot-stained plate, broken sword, heavy shield |
| Alice | stained white robe, clenched bead fist |

  Enemy and boss silhouettes are in [CANTO_I_PLAN.md](canon/CANTO_I_PLAN.md) §6.
- **Head heights:** combat 6–7 heads, exploration 3 heads (Lore XIII-J §3).
- **Fixed presentation light for UI and icons:** upper-left highlights and down-right shading. The four world light bands come from Godot. The Awakened never casts a shadow.
- **Phase 6.5 (D-53): lighting is the game's job.** Everything the game lights (characters, enemies, props, tiles, backdrops, VFX) is drawn **neutral-lit**: form and material shading from soft ambient only, no light from a scene source, no baked cast shadow, rim light, glow halo or scene tint. The dynamic lighting (#328) adds light, glow, cast shadows, rim and ambient at runtime; normal maps and occluders are derived from the sprites by tools, never drawn or generated; emissive parts (eyes, crystals, flames, Luna Dust) are drawn in their palette colours and become light sources from palette keys. The upper-left rule above stays only for UI and icons, which no runtime light reaches. The Awakened's missing shadow is a runtime rule (no occluder).
- **Wear:** cloth is torn and stained, plate is dented, nothing is new (Lore XIII-J §1). Marks need a cause you could name: a seam, a drip under a ledge, a crack from a corner. No filler speckle.

### 3.1 Gothic comic direction for Phase 6.5

Offset weight toward the planted foot and exaggerate angular forms where they strengthen the silhouette. Use near-black ink, dense pixel clusters and sparse chisel marks. Use hard transitions between material values. The approved [character references](../art/ref/characters/README.md) and [Ruins environments](../art/ref/environment/ruins-review/README.md) establish the scale and amount of detail.

- Knight wears a closed, plumeless helm. The faceplate conceals the eyes and jaw. The Awakened's hair shadows the eyes during routine gameplay. Retain the damaged armour, right-handed sword and vial at the left hip. Preserve each card's species, equipment and pose.
- The approved pair uses 64×64 authored map cells with eight directions, a (32, 58) foot anchor, and 256×256 combat cells with a (128, 244) anchor. The studies use their shared [16-colour swatch](../art/ref/characters/d54-characters-16.hex). Other sprites use the project palette and the limits of their own art tier.
- Keep foreground, midground and background distinct through overlap and contrast. Ruins Hall uses 1.2× character display scale relative to the original combat preview. Reserve moving particles for plausible sources and openings.
- On the map and in combat, use the same displayed silhouette extent for ordinary enemies, classes and NPCs. Bosses use 1.25× that extent on the map and 2× in combat. Measure the longer dimension of the resting pose so broad or low creatures retain their proportions. Scale around the ground contact. Rank occupancy and map collision keep their gameplay dimensions.

### 3.2 Phase 6.5 material ramps

These groups use colours already in [art/palette.json](../art/palette.json). Shape rises through ordered hard values. A material may use a subset. Reserve the final value for the smallest high plane when required.

| Surface | Dark to light |
|---|---|
| Ash limestone | `#232624`, `#363636`, `#4E4E42`, `#727266`, `#96968A` |
| Timber and leather | `#1E1712`, `#3A2A20`, `#584838`, `#685848` |
| Worn cloth | `#121212`, `#182828`, `#34352F`, `#5A5A4E` |
| Skin under neutral ambient | `#3A2A20`, `#584838`, `#8C5A38`, `#96968A` |
| Steel | `#1E1E1E`, `#424242`, `#727266`, `#AEAEA2` |
| Tidewater | `#182828`, `#284848`, `#385858`, `#5E8F8C` |
| Luna Dust and crystal | `#2E4A48`, `#5E8F8C`, `#8FC7C4`, `#C6E6E2` |

Emitted light comes from the runtime source. Use `#D9A441` for amber lamp light, `#8FC7C4` for pale teal dust and `#9A6FB5` for the violet reveal identified on an enemy card. The per-asset colour caps and binary alpha still apply to raster art.

## 4. Character card format

Nothing is drawn before its card is complete (Lore XIII-J §3). The cards are in [CANTO_I_PLAN.md](canon/CANTO_I_PLAN.md) §5.

| Field | How to fill it |
|---|---|
| Silhouette | Three words, readable as a black fill |
| Head heights | Combat 6–7; map 3 |
| Identity colours | Three palette hexes, each with where it is used |
| Materials and tones | One material per part, up to four tones from one ramp |
| Layers (in → out) | Under-layer to outer layer |
| Accessories (≤ 2) | Each with its side (left or right) |
| Weapon and pose | Which hand, how it is held, where the blade points at idle |
| Face | Two features, no more |
| Dust / Blight marks | Position and colour per tier; Blight is a status overlay, not a sprite tier (D-40) |
| Forbidden changes | A short list the artist may never change |

## 5. Sprites and animation

| Asset | Rule |
|---|---|
| Exploration | 32×48 cells in one sheet: rows down, left, right, up; idle then walk 1–4 per row. Left may be the mirror of right only for symmetric kits (a one-sided shield or sword must be redrawn). |
| Combat rig | Paper-doll layers (legs and body, torso, near arm, head, shield or off-hand, weapon, effects) that only translate, flip or swap. Never rotate a character layer. About 30–40 drawn frames per rig; in-betweens by code (Lore XIII-J §2). |
| Combat frame plan | Idle 2 (two breathing points, 1 px), turn idle 2, melee or spell skill 3, support or defence 2 per kind, hit light 1 and heavy 2, dodge and block 1, each status 1 (overlay), dying 1, death 3 |
| Enemies | 8–12 frames each; bosses 20–24 with two telegraphed phases (spec §5.3) |
| Frame steadiness | Feet stay on the bottom row of the cell; the opaque box moves at most 2–3 px between adjacent frames (validator, §7) |
| Hit feedback | One frame of `#880808` palette flash; crits `#881818` (XIII-A §4) |

## 6. Environment

- **Tile kits** (32×32): per material 4 floor variants, 2 damaged floors, 1 transition edge; wall face ×3, wall top, inner corner, outer corner, **rounded corner**, door frame, pillar (Lore XIII-J §7). Some rooms run a diagonal passage to break the grid.
- **Damage overlays:** crack, moss, burn, blood, crystal; 6–8 transparent 32×32 pieces each.
- **Props:** small (1×1), medium (2×2), large (3×3+). **Each room has exactly one large landmark.**
- **Light masks:** three soft circles (candle, lamp, hearth) and one window shaft; **fog:** two slow half-transparent layers (Godot effects, not painted pixels).
- **Rooms:** story rooms are fixed maps; ordinary rooms come from chunks. Each room sheet lists size, doors, landmark, medium and small slots, overlay slots, light slots, story traces, light tone and **3 layout variants**.
- **Combat backdrops** (D-46): side view, 640×272, four layers: far wall, mid props, floor strip, foreground frame. Built from the region kit's materials. The foreground frame never covers a rank slot. 11 drawings, each in 4 light tones by overlay.

## 7. Toolchain

| Step | What |
|---|---|
| Source | `art/src/**/*.px.js`, written in [pxl](https://github.com/crsolver/claude-pxl) (MIT). pxl is vendored in `tools/art/pxl/` (v0.1.0, Node ≥ 22.18, Node built-ins only), so a fresh checkout builds without installing anything. |
| Build | **`python tools/art/build.py`**: renders every source into `art/build/` (ignored), copies each output that [art/assets.json](../art/assets.json) lists to its committed path under `game/assets/art/`, then runs the validator. Exit 1 on any failure. |
| Preview | `node tools/art/pxl/bin/pxl.js build <file>` writes upscaled previews to `out/_preview/` next to the source (ignored); `… serve <file>` shows a live view. Read the preview back before every commit. |
| Validator | [scripts/ci/validate_art.py](../scripts/ci/validate_art.py), in `validate_local.py` (step 3b) and in the CI unit tests. It rejects, per asset in `art/assets.json`: a colour outside the palette (or `#000000` / `#FFFFFF`), too many colours for the kind, a semi-transparent pixel, a size that is not a whole grid of the declared cell, feet off the baseline, an outline gap, and a bounding-box jump between adjacent frames above `max_bbox_jump`. Seeded bad assets of each kind are rejected in [test_validate_art.py](../scripts/ci/test_validate_art.py). |
| Godot import | PNGs import as lossless `Texture2D` with mipmaps off (the importer defaults); the project filters `nearest` (`default_texture_filter=0`) and scales by integers (`stretch/scale_mode="integer"`). Keep Godot's `.import` sidecar with each PNG. Sheets come with TexturePacker-hash JSON; anims add per-frame durations and tags. |
| Add an asset | Write or extend a `.px.js` source → add an `art/assets.json` entry (path, source, kind, cell, frames, baseline, outline, `max_bbox_jump`, sequences) → `python tools/art/build.py` → read the preview → commit the source, the manifest entry and the built PNG and JSON together. |

## 8. UI and UX (spec §4.4 and §4.5)

### 8.1 Principles

1. **Every option lives in Settings, and only there.** No screen, HUD or panel shows a switch, checkbox or toggle for a preference. Settings opens from the title menu and the pause menu. The in-HUD switches move to Settings and are deleted from the HUD: `Shake` and `Flicker` in `combat_hud.tscn`, the `Effects` toggles in `ranked_combat_hud.tscn`, `Plain` in `stress_presentation.tscn`. The boot `PlaytestOptIn` becomes a one-time consent dialog plus a Settings › Privacy entry.
2. **Function first, then mood.** Panels look like carved stone and dark iron (`#34352F` frames) with small dust motifs. Decoration never covers information.
3. **Information hierarchy.** Always shown: HP, stress, turn order, enemy intents, light, pack fill. On demand (hover or focus tooltip, ≤ 1 step away): hit/crit numbers, status details, skill rank rules, item stats and lore. Never hidden: lethal certainty (GDD §8.4). The same fact is never shown twice on one screen.
4. **Readable at 640×360.** Body text at least the 12 px line; `#D2D2C6` on `#121212` or on a panel, never over busy art; numbers right-aligned; one accent colour per element.
5. **Input parity.** Every action works by keyboard, mouse and controller; every focusable element has a visible focus frame; Esc or B always goes back; confirm and cancel always sit in the same place; all bindings are remappable.
6. **Feedback timing.** Hover reacts on the next frame; a press shows feedback within 100 ms; panels open in 120–180 ms in stepped pixel motion (no blur, no fades below the pixel grid); only combat resolution may block input; dialogue is skippable line by line.
7. **One component per job.** Panels, buttons, tabs, sliders, selectors, tooltips, dialogs, list rows and the focus frame come from the UI kit (#298). No one-off widgets.
8. **Bilingual layout.** Every text box fits Vietnamese at +35 % over English; no text inside images except the logo; strings never truncate: they wrap, or the overflow test fails.
9. **Colour is never the only signal.** Status icons differ by shape; rarity and stress also show a glyph or a crack count; a colour-blind mode swaps hues, but the shapes already carry the meaning.
10. **Pause menu:** Resume, Settings, Journal, Quit to Sanctuary or title. Quitting during an expedition shows the GDD §9 consequence first.

### 8.2 Colour tokens

| Token | Hex | Token | Hex |
|---|---|---|---|
| panel | `#121212` | text | `#D2D2C6` |
| frame | `#34352F` | text-dim | `#96968A` |
| frame-hover | `#727266` | disabled | `#5A5A4E` |
| pressed | `#1E1E1E` | focus / selection | `#B8862B` |
| danger | `#880808` | dust / info | `#8FC7C4` |
| fog (logo, menus) | `#1A1F1E` | | |

### 8.3 Rarity, stress and status

| Rarity | Colour | Glyph |
|---|---|---|
| Common | `#AEAEA2` | ● |
| Uncommon | `#B9B07A` | ◆ |
| Rare | `#6F7FB8` | ★ |
| Story | `#D9A441` | ✦ |

| Stress tier (GDD §8.2) | Crescent colour | Cracks |
|---|---|---|
| Calm | `#5E8F8C` | 0 |
| Uneasy | `#C9B26A` | 1 |
| Distressed | `#B5651D` | 2 |
| Fraying | `#B5483A` | 3 |
| Breaking | `#9A6FB5` | 4 (shattered) |

Status icons are 12×12 and differ by shape: Bleed a drop, Blight a crystal, Stun a spiral, Mark a crosshair, Weaken a broken blade, Blind a closed eye, Guard a shield, Taunt an open mouth. Buffs have a raised top edge and debuffs a notched bottom edge.

### 8.4 Signifiers (D-44)

| Signifier | Look |
|---|---|
| Turn marker | A pale-teal `#8FC7C4` dust halo and a small floating moon shard above the acting unit; no ring under the feet |
| Target marker | Crescent-shard brackets around the target: teal for allies, `#880808` for enemies; no chevrons |
| HP | A segmented "dust vial" bar under each unit |
| Stress | A cracked crescent gauge beside the portrait (§8.3) |
| Initiative ribbon | Across the stage top: turn order with each committed enemy intent |
| Decision bar | Expression portrait on the left (D-47), name, class and stress crescent, then 4 skills + Move + Pass + Item, hit/crit preview on the right; no map in the combat bar |
| Expression portraits | Detail tier. *steady* (Calm), *strained* (Uneasy–Distressed), *afraid* (Fraying or afflicted), *dying* (Last Breath); dialogue adds *surprised* and *doubtful* for the Awakened, Julian, Alice and the merchant |

### 8.5 Screen layouts

Each GD issue posts a wireframe on its issue before building, and builds to it.

| Screen | Layout |
|---|---|
| Title | Logo upper centre over the parallax key art; menu a vertical list, lower left; version and online status bottom right; nothing else |
| Settings | Category tabs in a vertical column on the left (Display, Audio, Language, Gameplay, Accessibility, Controls, Privacy); options on the right as label \| control rows; a one-line description of the focused option at the bottom; Apply and Back bottom right; changes preview live; leaving with unsaved changes asks once |
| Loading | Full-screen illustration; lore tip box bottom centre; the dust vial bottom right (real progress only) |
| Combat | Initiative ribbon on top; stage 640×272; 88 px decision bar: portrait \| name, class, stress \| 4 skills, Move, Pass, Item \| preview |
| Exploration HUD | Party portraits, HP and stress top left; light and pack top centre; minimap top right; hint lines bottom centre, only when tutorial hints are on |
| Inventory | 4 equipment slots on the left over a character figure; pack grid in the centre; inspect panel on the right: icon at 3×, name with rarity glyph, stats, lore |

## 9. Style slice (Lore XIII-J §9)

Built from [art/src/slice/](../art/src/slice) with `python tools/art/build.py`. Captures are in `docs/planning/phases/evidence/` and on #292.

### 9.1 What was built

| Piece | Source | Output |
|---|---|---|
| One character in both views: the Knight | `knight.px.js` | `game/assets/art/slice/knight_map.png` (32×48, 4 directions × idle + walk 4 = 20 frames); `knight_combat_idle.png` (80×160, 2 breathing frames) from six paper-doll layers in `knight_doll/` |
| One Ruins room in 3 layouts | `ruins.px.js` | Tile kit `ruins_tiles.png` (16 tiles: 4 floors, rubble, bones, wall top, 3 wall faces, inscribed wall, door, rounded corner, pillar top and base, Luna Dust cluster) and the landmark `ruins_fallen_column.png`; layouts A (hall), B (L-shape with a rounded corner), C (pillared gallery) as `P6_ART00_room_{a,b,c}.png` |
| One combat backdrop | `ruins_backdrop.px.js` | `backdrop_ruins_hall.png` and its four layers in `backdrop_ruins_hall/` |
| One detail-tier piece | `knight_portrait.px.js` | `portrait_knight_steady.png` (96×96 art px, 2× density, 48×48 world px) |

### 9.2 Measures (Lore XIII-J §9)

| Measure | Result |
|---|---|
| Frames passing the validator on the first build | **52 / 54 (96 %)**. The two misses were the combat idle frames: the boots ended one row above the baseline (pxl polygon corners). Fixed in source. |
| Visual rework before the first build | Combat rig redrawn once (box shapes → shaped helm, arm and plate); portrait shading reworked once; backdrop arch rims and the room landmark's background fixed once each. |
| Hand-fix time per frame | Not applicable as minutes: the art is code. Rework is counted as source edits above. |
| Same character recognised across both views | **Not measured.** It needs a person who has not seen the cards; owed to the owner review at #116. Machine check only: both views share the three identity colours and the silhouette words (shield left, sword right, plumeless helm). |

The pass rate is above the ½ threshold, so production keeps pxl for every asset group. If a group later falls below ½, it drops frames and leans on paper-doll layers first (owner direction 2026-11-26).

### 9.3 Self-review against the spec

| # | Check | Result |
|---|---|---|
| 1 | Every colour from the Luna Dust palette; limits 16 / 24 / 32 | ✅ validator: 19 assets, 0 errors |
| 2 | Exploration cell 32×48, feet on the bottom row, 4 directions, walk 4 | ✅ validator (cell, baseline, bbox ≤ 3 px) |
| 3 | Combat sprite 144–160 px tall, 64–96 px wide, feet at the pivot | ✅ 160×80 cell, baseline checked |
| 4 | Paper-doll layers that only translate | ✅ the breathing frame moves the upper layers 1 px |
| 5 | 1 px `#060707` outline, no gaps | ✅ validator |
| 6 | Light from the upper left; light tones left to overlays | ✅ by eye on the previews |
| 7 | Room has one landmark and 3 layouts; rounded corner | ✅ the fallen column in each layout; rounded corner in B |
| 8 | Backdrop has four layers and a clear 72 px rank band | ✅ layers exported; the foreground frame stays in the outer 30 px |
| 9 | No text in images, no other game named | ✅ |
| 10 | Card match (CANTO_I_PLAN §5.2): square shield in the left hand with the Guild cord, longsword in the right hand tip low, plumeless helm, oath ribbon at the left wrist, broken-nose bend | ✅ after one fix: the first left-facing walk was a mirror of the right-facing one, which put the shield in the right hand; it is now drawn on its own (shield near, sword far) |
| 11 | Art quality | ⚠ Readable and on-spec, but plain: flat planes and few material marks. Owner review at #116 decides whether ART-02/ART-04 raise detail (more tones per material, hand-placed wear) before mass production. |

### 9.4 1080p detail-tier check (AC 4) → D-49

Capture: [P6_ART00_detail_tier.png](planning/phases/evidence/P6_ART00_detail_tier.png). Left to right: 720p (art pixel = 1 px), 1080p nearest (1.5 px), 1080p sharp-bilinear, 1440p (2 px); below each, a ×4 zoom of the eyes and nose as they land on screen. Command: `python tools/art/detail_check.py`.

| Scale | Screen width of one art pixel | Look |
|---|---|---|
| 720p | 1 | even |
| 1080p nearest | 1 or 2 (alternating) | **uneven**: dither turns into stripes, single-pixel marks double |
| 1080p sharp-bilinear | 1.5 (soft seam every other column) | even, slightly soft |
| 1440p | 2 | even |

**Decision (D-49, Claude under delegation 2026-11-26, owner review at #116): keep 2× density; present the detail layer at 1080p with sharp-bilinear scaling.** Moving to 3× would fix 1080p but break 720p (0.67, art pixels dropped) and 1440p (1.33, uneven), and cost 2.25× the pixels of every detail piece. The alternative stays open: if the owner prefers crisp pixels at 1080p over 720p and 1440p, the tier moves to 3× before #296 and #298 draw.

## 10. Front end (#298, spec §5.5 and §7)

Sources: `art/src/frontend/` (`logo.px.js`, `title.px.js`, `loading.px.js`, `ui_kit.px.js`). Built and checked by `python tools/art/build.py`, which also writes the UI kit theme.

### 10.1 Assets

| Asset | Tier | Size (art px) | Game path (`game/assets/art/frontend/`) |
|---|---|---|---|
| Logo, the owner's brief (§7) | detail 2× | 400×272 (= 200×136 world) | `logo.png`, layers `logo/{glow,emblem,title,dust}.png` |
| Logo icon (emblem only) | detail | 64×64 | `logo_icon.png` |
| Title key art: ash sky, drifting moon shards, Aeloria, cliff with the Awakened | detail 2× | 1280×720 each layer | `title/{sky,shards,aeloria,cliff}.png` |
| Sea, 4 frames at 4 fps | detail 2× | 1280×280 per frame | `title/sea.png` (+ `sea.json`) |
| Falling dust particle frames (bright, dim, 2×2 cluster, streak) | detail 2× | 4×4 per frame | `title/dust.png` |
| Loading illustrations: Ruins, Tidecaves, Sanctuary | detail 2× | 1280×576 (= 640×288 world, above a 72 px tip-and-vial strip) | `loading/{ruins,tidecaves,sanctuary}.png` |
| Dust-vial progress bar (TextureProgressBar under, progress, over) | world | 160×16 | `loading/vial_{under,fill,over}.png` |
| UI kit strips, 5 states each | world | see 10.3 | `ui/*.png` |
| Status icons (colour and colour-blind hues), rarity glyphs | world | 12×12 ×8, 8×8 ×4 | `ui/status_icons.png`, `ui/status_icons_cb.png`, `ui/rarity.png` |

The logo and its layers carry the brief's palette as an `allowed` list in `art/assets.json`, so the validator rejects any other colour, even one from the Luna Dust palette (code `allowed`).

### 10.2 The title backdrop

`game/scenes/ui/title_backdrop.tscn` (`TitleBackdrop`, `game/src/presentation/title_backdrop.gd`) puts the layers together in art pixels (1280×720):
- the shards drift on a `Parallax2D` (3 art px/s, wrapping every 1280 px);
- the sea plays its 4 frames;
- a `CPUParticles2D` drops dust over the whole sky, each particle keeping one random frame of the dust sheet (no colour ramp, so every pixel stays in the palette);
- the logo's glow, emblem, title and dust layers sit at (40, 24).

It holds no menu. The title screen (#299) adds the menu and shows the backdrop on the native-resolution detail layer (D-43), with sharp-bilinear scaling at 1080p (D-49).

### 10.3 UI kit

Every strip holds 5 frames in the order normal, hover, pressed, focus, disabled. Each state uses the §8.2 tokens:

| State | Frame | Fill | Other |
|---|---|---|---|
| normal | `#34352F` | `#121212` | `#232624` bevel, dim dust rivets `#5E8F8C` |
| hover | `#727266` | `#121212` | bright dust rivets `#8FC7C4` |
| pressed | `#34352F` | `#1E1E1E` | face sunk 1 px, no bevel |
| focus | `#B8862B` | `#121212` | gold frame |
| disabled | `#5A5A4E` | `#121212` | no bevel, no dust |

| Component | Frame (px) | 9-slice margins (l t r b) | Theme items (`game/assets/ui/ui_kit_theme.tres`) |
|---|---|---|---|
| panel | 24×24 | 6 6 6 6 | `Panel`, `PanelContainer`, `TabContainer` panel, `ItemList` panel |
| button | 32×16 | 5 5 5 5 | `Button` and `OptionButton` normal, hover, pressed, disabled. Focus is the button's focus frame with the centre not drawn |
| tab | 32×14 (open bottom) | 5 5 5 2 | `TabBar` and `TabContainer`: unselected, hovered, selected (gold), disabled |
| tooltip | 16×16 | 4 4 4 4 | `TooltipPanel` |
| dialog (title band) | 32×32 | 6 14 6 6 | `PopupPanel`, `AcceptDialog` |
| list row | 32×14 | 4 4 4 4 | `ItemList` hovered, selected |
| focus frame (crescent-shard brackets) | 16×16 | 5 5 5 5 | every `focus` overlay (centre not drawn) |
| slider track, slider fill | 16×6 | 3 2 3 2 | `HSlider` slider, grabber_area, grabber_area_highlight |
| slider grabber | 8×12 | icon | `HSlider` grabber, highlight, disabled |
| selector arrows (left, right) | 8×12 | icon | `OptionButton` arrow. The left and right selector (#299) uses both |
| toggle off and on (a dust crescent fills the box) | 12×12 | icon | `CheckBox` checked and unchecked, normal and disabled |
| cursor (a pointed shard; disabled carries a red bar) | 12×12 | icon | set in code by #299 (`Input.set_custom_mouse_cursor`) |

The theme keeps the 12 px body font and the HeadingLabel and TitleLabel variations from `slice_theme.tres`. It is not the project theme yet. #299 switches screens to it.

**Status icons** are told apart by shape (§8.3):

| Status | Shape | Polarity |
|---|---|---|
| Bleed | drop | debuff |
| Blight | crystal | debuff |
| Stun | spiral | debuff |
| Mark | crosshair | debuff |
| Weaken | broken blade | debuff |
| Blind | closed eye | debuff |
| Guard | shield | buff |
| Taunt | open mouth | buff |

Buffs carry a raised top edge and debuffs a notched bottom edge. The `_cb` sheet swaps the hues for the colour-blind option; the shapes are unchanged. The rarity glyphs ●, ◆, ★ and ✦ are drawn icons, because the body font has no ✦ (#287).

### 10.4 Spec §5.5 checklist (AC 1)

| Item (spec §5.5) | Delivered | Evidence |
|---|---|---|
| Logo per the brief, chiselled-stone "Luna Dust", reads at 64×64 | yes | `logo.png`, `logo_icon.png`; [P6_ART07_logo_64.png](planning/phases/evidence/P6_ART07_logo_64.png) |
| Key art in parallax layers: moon shards in an ash sky, Aeloria far and cold, dark sea with a teal dust line, the Awakened on the cliff with no shadow | yes | [P6_ART07_title_key_art.png](planning/phases/evidence/P6_ART07_title_key_art.png) |
| Animation: dust falls slowly, the shards drift, the sea moves in 4 frames | yes | `TitleBackdrop`; [P6_ART07_title_screen.png](planning/phases/evidence/P6_ART07_title_screen.png); `ui_kit_test.gd` |
| Title menu (Continue, New Game, Online, Settings, Credits, Quit) | screen logic, #299 | — |
| 3 loading illustrations (Ruins, Tidecaves, Sanctuary) | yes | P6_ART07_loading_{ruins,tidecaves,sanctuary}.png |
| Rotating lore tip in EN or VI | screen logic and canon text, #299 and #109; the strip is reserved | — |
| Dust-vial progress bar | yes (art; real progress wiring is #299) | the vial in the loading captures |
| Settings screen | screen logic, #299 | — |
| UI kit: 9-slice panels, buttons, sliders, toggles, tabs, tooltips, cursor, plus the selectors, dialogs, list rows and focus frame from §8.1 | yes, 5 states each | [P6_ART07_ui_kit_states.png](planning/phases/evidence/P6_ART07_ui_kit_states.png) |
| 12×12 status icons told apart by shape as well as colour | yes, with colour-blind hues | same capture |
| The font | #287 | — |

Captures: `godot --path game --script res://tests/capture_frontend.gd -- <dir>` (needs the renderer).

## 11. Characters (#293, spec §5.1)

Source: `art/src/characters/characters.px.js`. One spec per character (colours, headgear, kit, build) drives both views, so the exploration sprite and the combat rig share the identity card (CANTO_I_PLAN §5; Lore XIII-H §4). Built and checked by `python tools/art/build.py`. Game path: `game/assets/art/characters/`.

### 11.1 Layout

| Sheet | Cell | Frames | Order |
|---|---|---|---|
| `<id>_map.png` (full set) | 32×48 | 28 | rows down, left, right, up. Columns: idle, walk ×4, interact ×2 |
| `<id>_map.png` (merchant, old woman, child) | 32×48 | 20 | rows down, left, right, up. Columns: idle, walk ×4 |
| `<keeper>_map.png` | 32×48 | 1 | idle facing down, at the post |
| `awakened_wake.png` | 32×48 | 6 | lying, stirring, sitting up, kneeling, rising, standing |
| `<id>_rig.png` | 80×160 (feet on the bottom row) | 10 | idle 0, idle 1, ready, hit, dodge, guard, last breath, death 0, death 1, victory |

**Combat rigs.** Each rig is drawn from a joint skeleton for each key frame (Lore XIII-J §2): limbs, torso, garments, head and kit are separate draw layers that move or swap between poses. Per-character builds come from the cards: the Rogue crouches, the Barber hunches, the Dustreader stands tall, the Priestess stands straight, and Alice stands half a step back.

**Left views.** The left view is drawn as its own view: the hands swap, so one-sided kit (the Knight's shield, the Dustreader's lens) stays in the correct hand.

**Recruits** (`<class>_r1`, `<class>_r2`) vary skin tone, cloth tone within the card's ramps, hair and one accessory (arm band, belt pouch or charm). The silhouette never changes.

### 11.2 Spec §5.1 checklist (AC 1)

| Who | Exploration | Combat | Delivered |
|---|---|---|---|
| Awakened | full set + wake-up | prologue rig | yes |
| Knight, Rogue, Barber-Surgeon, Dustreader, Priestess | full set per class, with 2 recruit variants each | 1 rig per class (variants included) | yes |
| Julian, Alice | full set | guest rig | yes |
| Dust merchant, old woman, child | idle + walk | — | yes |
| Corwin, Marta, Sister Ines, Odo, Pell (keepers) | idle only | — | yes |
| Expression portraits | — | — | #296 (P6-ART-05), excluded here |
| Skill key frames | — | — | #294 (P6-ART-03), excluded here |

Captures (AC 3): [P6_ART02_characters_main.png](planning/phases/evidence/P6_ART02_characters_main.png), [P6_ART02_characters_recruits.png](planning/phases/evidence/P6_ART02_characters_recruits.png), [P6_ART02_characters_npcs.png](planning/phases/evidence/P6_ART02_characters_npcs.png). Command: `godot --path game --script res://tests/capture_characters.gd -- <dir>`.

## 12. Expression portraits (#296, D-47)

Source: `portrait()` and `face()` in `art/src/characters/characters.px.js`. They use the same character specs as §11, so each portrait matches its sprites. Detail tier, 2× density: 96×96 art px fill the 48×48 world-px slot at the left of the decision bar. Game path: `game/assets/art/portraits/<id>.png`, one strip per character with frame JSON.

| Who | Frames (in order) |
|---|---|
| Awakened, Julian, Alice | steady, strained, afraid, dying, surprised, doubtful |
| Knight, Rogue, Barber-Surgeon, Dustreader, Priestess, and their `_r1` and `_r2` recruits | steady, strained, afraid, dying |
| Dust merchant | steady, surprised, doubtful |

**Driving states** (D-47): steady (Calm), strained (Uneasy–Distressed), afraid (Fraying or afflicted), dying (Last Breath). Dialogue also uses surprised and doubtful.

**Expression cues:**
- **steady:** level brows, set mouth.
- **strained:** furrowed brows, narrowed eyes, grimace, a bead of sweat.
- **afraid:** brows raised at the centre, wide eyes, open mouth.
- **dying:** heavy lids, a trickle of blood.
- **surprised:** high brows, round mouth.
- **doubtful:** one brow raised, a crooked mouth, eyes to the side.

**Card details kept:**
- The Awakened's teal eyes never close, and steady shows his lopsided grin.
- The Rogue shows only eyes and brows above the scarf.
- The Dustreader squints behind the glowing lens.
- Julian's eyes stay down except when surprised.
- The merchant grins, with eyes on the purse.

Checklist (AC 1): all 19 strips are delivered and imported, with 81 expressions in total.

Captures (AC 3): [P6_ART05_portraits_main.png](planning/phases/evidence/P6_ART05_portraits_main.png), [P6_ART05_portraits_recruits.png](planning/phases/evidence/P6_ART05_portraits_recruits.png).

## 13. Environment (#107, spec §5.4)

Sources:
- `art/src/environment/kits.px.js`: tile kits, overlays, props, light masks, fog and generated rooms.
- `art/src/environment/backdrops.px.js`: combat backdrops.

Game paths are `game/assets/art/environment/` and `game/assets/art/backdrops/`. Everything is drawn at neutral light, with light from the upper left.

### 13.1 Tile kits

There are four kits: `cliff` (coast cliff), `ruins`, `tidecaves`, and `sanctuary` (street and guild-hall interior). Each is 20 tiles of 32×32 in `tiles/<kit>_tiles.png`:
- floor ×4, floor detail ×2;
- wall top, wall face ×3, wall decor, door;
- outer corner left and right, inner corner left and right, rounded corner;
- pillar top and base, wall-foot edge.

| Kit | Floor | Wall | Wall decor |
|---|---|---|---|
| cliff | packed dirt with rock slabs and grass | rough rock | a crack with a dust glint |
| ruins | flagstones in courses | stone courses | pre-event inscription (Q12) |
| tidecaves | wet rock with teal-lit puddles | cave rock with barnacles | merfolk claw marks |
| sanctuary | cobbles, plank floor | timber and plaster | the contract board |

**Damage overlays** (`overlays/<set>.png`): 5 sets of 7 transparent tiles: cracks, rubble, roots (Dust-Root), tide, soot.

**Props** (`props/<name>.png`): 46 props, each in 3 states (intact, damaged, broken). They cover the Lore XVIII §11 prologue list and the Lore XIII-I §3 furniture, plus the ruins, tidecaves and Sanctuary set pieces. The guild-hall sign states are blank, named and broken. The fireplace (3×2) states are ash, teal fire, and teal fire with cracks.

**Light masks** (`light/`): lantern, torch, window shaft and dust glow. These are stepped bands for `PointLight2D`, with no smooth alpha.

**Fog** (`fog/`): two tileable 320×180 layers, low and high.

### 13.2 Combat backdrops (D-46)

There are 11 stages of 640×272:
- prologue ruin;
- three Ruins stages: hall, collapsed corridor, shrine;
- three Tidecaves stages: tunnel, tide pool, grotto;
- four boss arenas: the Root-Mother's ossuary well, the Moonwatch temple, the Matriarch's tide pool, the Tidewarden's grotto.

Each stage has four layers: `far_wall`, `mid_props` and `floor_strip` behind the units, and `foreground_frame` in front.

`BackdropStage` (`game/src/presentation/backdrop_stage.gd`) composes the layers. It applies the four light tones as an overlay using the arena's bands (bright, dim, dark, pitch); `set_light(value)` picks the band from the authoritative light.

### 13.3 Spec §5.4 checklist (AC 1)

| Item | Delivered | Evidence |
|---|---|---|
| 4 tile kits of about 20 tiles (floors, walls, wall tops, inner, outer and rounded corners, door frames, pillars) | 4 × 20 | `environment_test.gd` |
| 5 damage overlay sets of 6–8 tiles | 5 × 7 | `environment_test.gd` |
| 40–60 props with 2–4 damage variants, including the guild sign and the fireplace states | 46 × 3 | [P6_ART01_props.png](planning/phases/evidence/P6_ART01_props.png) |
| 4 light masks and 2 fog layers | yes | `environment_test.gd` |
| 11 combat backdrops in 4 light tones by overlay | yes | [P6_ART01_backdrop_tones.png](planning/phases/evidence/P6_ART01_backdrop_tones.png) |

**Generated rooms (AC 3):** three seeded rooms per kit, from a layout generator of chambers joined by corridors, with wall faces, doors, pillar pairs and the kit's props: `P6_ART01_room_<kit>_<a|b|c>.png`.
