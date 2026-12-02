# Luna Dust Art Bible v2 (Canto I)

The working production spec for Phase 6.5 [#326](https://github.com/TronkIshere/Luna-Dust/issues/326). Use the [Canto I production spec](CANTO_I_PRODUCTION_SPEC.md), [Canto I canon](canon/CANTO_I_PLAN.md), [Lore Bible](canon/LORE_BIBLE_CANTO_I.md) and the approved references linked below. Sections 9–13 document the Phase 6 comparison baseline. The Phase 6.5 rules in sections 1–8 supersede its art treatments and shared poses.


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


### 1.1 Material ramps and runtime colours (#327)

Use [palette v2](../art/palette.json) for all eight ramps. Each material has 3–6 ordered form shades plus shadow, highlight, rim and glow. All roles select from the existing 64 named colours. The timber ramp also covers leather. Use the form shades and local shadow or highlight for diffuse art. The runtime applies rim, glow and the regional ambient tint under D-53.

| Region | Ambient tint |
|---|---|
| Ancient Ruins | `#182828` |
| Tidecaves | `#284848` |
| Sanctuary | `#4E4E42` |
| Cliff | `#1A1F1E` |

The [labelled swatches](planning/phases/evidence/P65_ART02_ramps.png) show the shades and light roles side by side. [PixelLab's PNG](../art/pixellab/palette.png) contains all 64 colours in source order. [Godot's resource](../game/assets/art/palette.tres) exposes `swatches`, `outline`, `material_ramps` and `scene_tints` as metadata. A ramp's `shades` are a `PackedColorArray` and its light roles are `Color` values. Region tints provide colour keys for #328 to apply at the scene's own brightness.

Run `python tools/art/export_palette.py` after changing the source palette. Add `--evidence` to refresh the labelled image with Pillow. Local validation checks the palette, the existing per-kind colour limits, both exports and the selected §8 UI pairs at 4.5:1 for text and 3:1 for focus, status and rarity graphics.

## 2. Grid, scale and density tiers

| Item | Rule (spec §4.1, D-43) |
|---|---|
| World grid | 640×360, integer-scaled ×2 (720p), ×3 (1080p), ×4 (1440p), ×6 (4K), letterboxed otherwise |
| Tiles | 32×32, close three-quarter top-down |
| Exploration sprites | 32×48 cell, feet on the bottom row, 4 directions; idle 1–2, walk 4 per direction, interact 2 |
| Combat sprites | 144–160 px tall, 64–96 px wide, pivot at the feet; bosses 2 ranks, up to 208 px |
| Combat stage | Side view, 640×272 above the 88 px decision bar; ranks 72 px apart |
| **World tier** | 1 art pixel = 1 world pixel by default. Higher-resolution art uses the same world grid, foot anchors and collider footprints. |
| **Detail tier** | 2× density (1 art pixel = ½ world pixel) for the logo, key art, title and loading illustrations and expression portraits, on a native-resolution layer. One piece never mixes tiers. **Phase 6.5 (D-52):** icons are authored at 2×, and any other asset may be when 1× loses detail; it is shown at its world size on the detail layer. The density table is [P6.5 plan §6b](planning/phases/P6_5_REFACTOR_ASSETS.md#6b-density-d-52). |
| **Manifest density** | An optional positive integer in an asset row. The raster cell is in art pixels. Divide its width and height by density to get the logical cell for its density tier. Legacy rows without a density use 1. Title and loading art use the declared source density in `DetailLayer.world_scale`. Creature silhouette scale and bespoke SpriteFrames placement follow their actor cards. |
| **1080p presentation** (D-49) | At 1080p a 2× art pixel is 1.5 screen pixels. Nearest scaling makes it 1 or 2 px wide (measured, §9.4). The detail layer therefore scales up ×3 with nearest and down ÷2 with a box filter (sharp-bilinear). 720p, 1440p and 4K stay pure nearest. |

## 3. Silhouette, proportion and light

### 3.1 Gothic comic pixel art

Use the [approved Knight and Awakened comparisons](../art/ref/characters/README.md) for proportion, weight, pixel clustering and equipment continuity.

- Aim for 5–6 heads in standing combat designs, with pose-dependent foreshortening. Work from the approved silhouettes when matching the two lead characters. Shorten the neck and use hands, boots and weapons about 1.3–1.6× real proportions where that improves recognition. Weight sits over a planted foot or knee.
- Block figures into angular masses with hard shadows and 3–4 values per material. Place sparse diagonal pixel hatching in shadow as clustered marks within those values. Give metal one or two crisp edge glints. Keep the established colour limits and binary alpha.
- Keep outlines near-black, usually one world pixel and locally two on the weight-bearing edge or overlap. Use interior lines to split important planes. Let cloth folds, scuffs and stitching serve the silhouette at the actual camera size.
- Use muted charcoal, slate, cold olive and wool or worn leather neutrals. Reserve brighter chroma for the character accent from its card and for intentional light sources. Match map and combat equipment, handedness, colours and species.
- The Knight has a fully closed visor in shadow. For other humans, use hair, cloth or the brow plane to obscure eyes when the design permits. Show tension in shoulders, grip and stance. Creature eyes may serve as a small focal light when the reference supports it.

### 3.2 Camera and ground plane

| View | Framing and placement | Reference |
|---|---|---|
| Exploration | Close three-quarter top-down and orthographic. Keep the horizon out of the walkable view. Show the tops of walls and front faces in a common direction. Sort feet and prop footprints on the same floor plane. Front walls and objects occlude the figure by depth. | [Approved Ruins composition and collider rules](../old_files/art/ref/environment/ruins-review/README.md) |
| Combat | Turn-based side view with the fighter turned three-quarter toward the opponent. Keep one level floor line through the foot anchors and put any vanishing point in the far plane. Near-floor seams and foreshortening reinforce depth. Keep foreground props outside the rank silhouettes. | [Approved Ruins stage](../old_files/art/ref/environment/ruins-review/assets/moonwatch-temple/combat/composite.png) |
| Scale | Ordinary foes read at class silhouette scale. The boss's dominant silhouette extent is 1.25× the class on the map and 2× in combat. These are display ratios at the same foot anchor. Ruins Hall's approved class presentation uses 1.2×. | [Character scale chart](../art/ref/characters/scale-comparison.png) · [Boss scale in the presenter](../game/src/presentation/character_art.gd) |

### 3.3 Lighting by scene

Draw each diffuse asset in neutral form lighting, with separate material shapes, form shadows and emissive pixels. Per D-53, Godot supplies the source direction, cast shadows, rim highlights, glow and scene tint. Derive normals and occluders from the source. The Awakened has no cast shadow. UI and icons use a fixed upper-left graphic light. Judge exposure under the same scene conditions used for both fighters.

| Scene family | Runtime source, shadow and depth | Reference |
|---|---|---|
| Cliff and coastal prologue | A cold source above the open sea-facing sky separates the ridge. Recessed stone falls into shadow and the water stays behind the traversable ledge. | [Cliff baseline](planning/phases/evidence/P6_ART01_room_cliff_a.png) |
| Ancient Ruins and its stages | Cold rim from openings above, warm local lamp where present. Pillars interrupt the light on the floor. Hall clouds and stars are behind the ruined roof. Keep their motion outside enclosed rooms. | [Ruins map layers](../old_files/art/ref/environment/ruins-review/assets/collapsed-corridor/map/composite.png) · [Ossuary combat](../old_files/art/ref/environment/ruins-review/assets/ossuary-well/combat/composite.png) |
| Tidecaves and its stages | Teal crystal and Dust sources near the water and seams, plus an isolated warm lamp if placed. Rock shelves occlude the light and keep cast shadows on the floor. Keep pale armour edges and approved creature eyes readable across the ambient bands. | [Tidecaves baseline](planning/phases/evidence/P6_ART01_room_tidecaves_a.png) · [Tide-Eye stage geometry](../game/assets/art/environment/stages/boss_tide_matriarch/combat/far_wall.png) |
| Sanctuary and guild hall | Diffuse sky outdoors, warm hearth or lamps indoors. Tables, posts and counters cast from their feet. Avoid high contrast at player interaction labels or exits. | [Sanctuary baseline](planning/phases/evidence/P6_ART01_room_sanctuary_a.png) |
| Title and loading | Title layers separate sky, Aeloria, cliffs and sea. Vial art uses the UI key light. The Luna Dust loading vial lies horizontally. Give the falling grains a clear vertical motion inside the glass and let the settled fill rise with loading progress. Show the fill immediately when progress finishes. Reduced motion keeps the fill readable with static grains. | [Title baseline](planning/phases/evidence/P6_ART07_title_screen.png) · [Loading baseline](planning/phases/evidence/P6_ART07_loading_ruins.png) |

Propagation sketches for the three main lights. Use the same light for the character and whatever is behind it.

~~~mermaid
flowchart LR
    Sky[Cold opening] --> Edge[Upper edges]
    Sky --> Wall[Wall occluder]
    Wall --> Floor[Floor shadow]
    Lamp[Warm lamp] --> Near[Short pool on actor and floor]
    Crystal[Teal crystal] --> Stone[Nearby stone and creature edges]
~~~

## 4. Character cards

Use the [Canto I cards and roster](canon/CANTO_I_PLAN.md#5-character-cards) for lore, costume details, materials, gear and action identity. The Phase 6.5 visual notes here apply to face, shape and stance. Required expression poses for named characters and recruits are steady, pain, exhausted, determined, afraid and dying. Use head angle, grip and body weight for covered faces. For safe townsfolk, extra expressions may be authored as reference poses and stay outside the gameplay state machine. Monsters use that role's tells, hit, stagger, dying and collapse, with both phase silhouettes for bosses. Do not add new biographies or change species.

The Phase 6.5 expression update covers the Awakened, Julian, Alice, the five base classes, their ten recruits, and the dust merchant. The [core portraits](planning/phases/evidence/P65_ART03_PORTRAITS.png), [recruits](planning/phases/evidence/P65_ART03_RECRUITS.png) and [merchant dialogue](planning/phases/evidence/P65_ART03_MERCHANT_DIALOGUE.png) show the expressions in Godot. The [core generation records](../art/pixellab/characters/portraits.json) and [recruit and merchant records](../art/pixellab/characters/recruits.json) list the source batches and 96×96 packing parameters.

| Character card | Canto I role and Phase 6.5 shape or pose |
|---|---|
| [The Awakened](canon/CANTO_I_PLAN.md#51-the-awakened-người-tỉnh-dậy) | Observer and guild master. Slouched sword-hugging posture, broken right pauldron catching a small highlight over mail and padded cloth. Eyes in the hair shadow. Sword right, empty vial left. |
| [Knight](canon/CANTO_I_PLAN.md#52-knight-class) | A recruit who holds the line. Planted boots, compact iron plates, dark cloth under the closed helm, tall left shield and low right-hand sword. The visor stays dark in every pose. |
| [Rogue](canon/CANTO_I_PLAN.md#53-rogue-class) | A flanking recruit. Tapered low hood, forward knee and split twin-knife silhouette. Separate patched leather, scarf and the right thigh lockpick roll. Hide the eyes under the hood edge as the body lunges. |
| [Barber-Surgeon](canon/CANTO_I_PLAN.md#54-barber-surgeon-class) | The party's battlefield surgeon. Bent shoulders and long stained apron over rolled sleeves, a saw held low to the right and an open left hand. Keep the bandolier clear of the silhouette of the saw. |
| [Dustreader](canon/CANTO_I_PLAN.md#55-dustreader-class) | A recruit who reads Dust. Narrow pilgrim robe and wrapped hands, left lens raised well clear of the face, right palm drawn inward. Keep the strongest teal on the active lens. |
| [Priestess](canon/CANTO_I_PLAN.md#56-priestess-class) | The robed support recruit. Use the approved Priestess proportions as the comparison for the other classes. Veil shade, bone-linen planes, dark stole, left beads and vertical right rod. Keep the stance distinct from Alice. |
| [Julian](canon/CANTO_I_PLAN.md#57-julian-story-npc-guest) | Alice's hired mercenary. Uneven soot-stained plate with heavy left pauldron and round shield carried low. Broken right blade is held close. Keep his lowered gaze and absence of faction colours. |
| [Alice](canon/CANTO_I_PLAN.md#58-alice-story-npc-guest) | A priestess and story guest. Travel-worn linen and stole, hair tied back, ruined hems, left fist clenched over beads, right rod lowered. Her planted rear foot and uncovered head distinguish her from the class. |
| [Dust merchant](canon/CANTO_I_PLAN.md#59-the-dust-merchant-story-npc) | Coastal supplier. Stooped long coat of leather, wool scarf and hat, left lantern pole, right ledger tucked against the arm. Keep the brightest accents on the vials. |

**Recruits.** Inherit bio/role, costume layers, materials, equipment, identity accent and expressions from the parent class. Rig, shoulder/hip placement and pose are specified per variant and checked as a black silhouette. These are visual briefs for review, with no additional lore.

| Class | Recruit 1 | Recruit 2 |
|---|---|---|
| Knight | Narrow torso with shield arm tucked in and weight forward behind the tall shield | Stouter stance, wider boots and lower shield arm angled outward |
| Rogue | Thin shoulders over a deep lead knee, rear knife close to the elbow | Compact torso over wide-set feet, open wrist line and deeper shoulder hunch |
| Barber-Surgeon | Slim apron column leaning forward, saw held level beside a bent elbow | Broad apron plane, wider legs and dropped saw hand under a raised shoulder |
| Dustreader | Long narrow robe and high lens supported close to the cheek | Shorter, slanted robe silhouette with the lens held outward on the left |
| Priestess | Tall narrow veil and robe with the rod close to the right shoulder | Wider stance with a low left bead hand and rod slightly forward |

**Town cards.** Roles are from the [Canto I roster and beats](canon/CANTO_I_PLAN.md#2-roster-decisions). Use the [Phase 6 lineup](planning/phases/evidence/P6_ART02_characters_npcs.png) for identity. Below are visual briefs for review, with everyday costume details proposed for art.

| Character | Role | Build, layers and gesture |
|---|---|---|
| Old woman | Poor Quarter resident, beads in hand at B14 | Bent shoulders, wool shawl over a linen dress, heavy hem. Clasped beads give the silhouette a raised elbow and keep the gaze under cloth. |
| Child | Poor Quarter resident who runs at B14 | Small quick profile, wool tunic over linen and simple boots. One foot already leaving the ground in the turn pose. |
| Corwin | Guild Hall door-warden and recruiter | Planted broad stance, wool over shirt and a leather waist belt. Hands forward at counter height, brow shaded. |
| Marta | Low Lantern innkeeper | Wide stance, linen under wool with a cloth apron. One elbow out when resting against the counter. |
| Sister Ines | Patched Chapel keeper | Long upright layered linen and wool habit with subdued stole. Folded hands low and eyes in veil shade. |
| Odo | Chandler and supplier | Compact stooped frame, linen with leather work apron. Hold the candle or supply bundle close to the chest. |
| Pell | Board clerk and contract keeper | Narrow column from cap to wool coat with high shoulders. Use the ledger held at the side and the head-down pose. |

The [map NPC set](planning/phases/evidence/P65_ART03_NPC_GAMEPLAY.gif) brings Julian and Alice to Z1a, the Dust Merchant to Z3, and the five keepers, old woman and child to Sanctuary Z4. Each map sprite has a 64×96 art cell at 2× density, a 16-colour cap, a registered foot line and a separate derived normal texture. The first pose holds for three seconds and the individual gesture for half a second. The child is shorter at the same density. [Source art and parameters](../art/pixellab/characters/npcs.json).

Julian, Alice, the Dust Merchant, the old woman and the child also have [four map walk poses per heading](planning/phases/evidence/P65_ART03_NPC_WALK.gif). The walk sheets use the character's idle palette and the same foot anchor, with the left and right views drawn separately. The child uses the east-facing walk during [the B14 street scene](planning/phases/evidence/P65_ART03_CHILD_B14.gif) and returns to idle after reaching the destination. [Walk source records](../art/pixellab/characters/npcs-walk.json).

**Enemies and bosses.** Use the 14 individual cards in the [enemy spec](art/specs/enemies.md) joined by `type_id` to the [Canto I bestiary](canon/CANTO_I_PLAN.md#6-enemy-and-boss-visual-cards). They supply per-actor lore, species, materials, map silhouettes, pose lists and phase tells. Approved map and combat colours travel together. Keep the eyes or rim light visible on the darkest backgrounds only as the card calls for. Standard foes and bosses use separate fit rules from section 3.2. Keep each enemy in its own batch.

## 5. Sprites and animation

| Asset | Rule |
|---|---|
| Exploration | 32×48 cells in one sheet: rows down, left, right, up; idle then walk 1–4 per row. Left may be the mirror of right only for symmetric kits (a one-sided shield or sword must be redrawn). |
| Combat poses | Give each class and recruit a distinct planted idle, pose keyframes and silhouette. Use the [skill art spec](art/specs/skills.md) for action keys and `CharacterArt` for ID routing. Register poses to the same foot anchor. |
| Combat frame plan | Every player, enemy and boss skill uses six sequential body keys in a transparent 3×2 sheet. Read left to right, then top to bottom. The keys are ready, anticipation, full wind-up, impact or peak activation, follow-through, and recovery or final transformation. F04 owns the presentation cue. Idle, guard reactions, hit and death retain their shared poses and timing by reaction. |
| Enemies | Individual skills follow the [enemy cards](art/specs/enemies.md). Use variable holds so heavy attacks, casts and transformations have the right weight. Give shared boss skills separate phase-two body art. The final key of a transformation connects to the approved phase-two idle. Separate the body and its normals from projectiles, ground effects, target reactions and combat UI. |

Use the approved character and phase sheets to anchor the scale, ground pivot, lighting direction and face. Gothic comic poses use strong angular silhouettes, dark ink masses and large readable lines of action. Keep body colours subdued and let the peak cue and magic take the saturated accent. A master may use 768×768 per cell on a transparent 2304×1536 sheet. Register that sheet to the existing runtime cell size and retain nearest filtering.
| Approved lead SpriteFrames | Knight and Awakened use 64×64 map cells with four walk frames per direction across eight directions, and 256×256 combat cells. Foot anchors are (32,58) on map and (128,244) in combat. Keep six Knight and four Awakened skill clips from the approved [reference pack](../art/ref/characters/README.md). |
| Frame steadiness | Feet stay on the bottom row of the cell; the opaque box moves at most 2–3 px between adjacent frames (validator, §7) |
| Hit feedback | One frame of `#880808` palette flash; crits `#881818` (XIII-A §4) |

## 6. Environment

See the [Canto I world reconstruction cards](planning/phases/CANTO_I_WORLD_RECONSTRUCTION_V4.md) for the regional silhouettes, traversal scale, cliff profiles, modular architecture and render acceptance checks. Use an anchored floor-contact point and a separate footprint for each solid structure. A raised terrain face uses a single contour for its shading, occlusion and solid edge. Give floor and paths a shared world-space texture origin. The combat stage has its own side-view art.

- **Tile kits** (32×32): per material 4 floor variants, 2 damaged floors, 1 transition edge; wall face ×3, wall top, inner corner, outer corner, **rounded corner**, door frame, pillar (Lore XIII-J §7). Some rooms run a diagonal passage to break the grid.
- **Damage overlays:** crack, moss, burn, blood, crystal; 6–8 transparent 32×32 pieces each.
- **Props:** small (1×1), medium (2×2), large (3×3+). Export each prop separately with a ground anchor and footprint. Build gates and arches from mounted bases, a wall transition and a distinct foreground lintel. Keep the doorway aperture walkable across both ends. Review overlap and collider footprints against an actor at the gameplay camera scale.
- **Light masks:** three soft circles (candle, lamp, hearth) and one window shaft; **fog:** two slow half-transparent layers (Godot effects, not painted pixels).
- **Rooms:** story rooms are fixed maps; ordinary rooms come from chunks. Each room sheet lists size, doors, landmark, medium and small slots, overlay slots, light slots, story traces, light tone and **3 layout variants**.
- **Combat backdrops** (D-46): side view, 640×272, four layers: far wall, mid props, floor strip, foreground frame. Built from the region kit's materials. The foreground frame never covers a rank slot. 11 drawings, each in 4 light tones by overlay.

## 7. Toolchain

The [batch inventory and source route](../art/pixellab/README.md) assigns the current manifest to phase work and records the Phase 6 visual gaps. Record tool settings and generation provenance there alongside source files or in the linked source record.

| Step | What |
|---|---|
| Source | `art/src/**/*.px.js`, written in [pxl](https://github.com/crsolver/claude-pxl) (MIT). pxl is vendored in `old_files/tools/art/pxl/` (v0.1.0, Node ≥ 22.18, Node built-ins only), so a fresh checkout builds without installing anything. |
| Build | **`python old_files/tools/art/build.py`**: renders every source into `art/build/` (ignored), copies each output that [art/assets.json](../art/assets.json) lists to its committed path under `game/assets/art/`, then runs the validator. Exit 1 on any failure. |
| Preview | `node old_files/tools/art/pxl/bin/pxl.js build <file>` writes upscaled previews to `out/_preview/` next to the source (ignored); `… serve <file>` shows a live view. Read the preview back before every commit. |
| Validator | [scripts/ci/validate_art.py](../scripts/ci/validate_art.py), in `validate_local.py` (step 3b) and in the CI unit tests. It rejects, per asset in `art/assets.json`: a colour outside the palette (or `#000000` / `#FFFFFF`), too many colours for the kind, a semi-transparent pixel, a size that is not a whole grid of the declared cell, feet off the baseline, an outline gap, and a bounding-box jump between adjacent frames above `max_bbox_jump`. Seeded bad assets of each kind are rejected in [test_validate_art.py](../scripts/ci/test_validate_art.py). |
| Godot import | PNGs import as lossless `Texture2D` with mipmaps off (the importer defaults); the project filters `nearest` (`default_texture_filter=0`) and scales by integers (`stretch/scale_mode="integer"`). Keep Godot's `.import` sidecar with each PNG. Sheets come with TexturePacker-hash JSON; anims add per-frame durations and tags. |
| Add an asset | Write or extend a `.px.js` source → add an `art/assets.json` entry (path, source, kind, cell, frames, baseline, outline, `max_bbox_jump`, sequences) → `python old_files/tools/art/build.py` → read the preview → commit the source, the manifest entry and the built PNG and JSON together. |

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

Guard's world cue is a bronze half-ring on the protected unit. It rises in two frames, gives off a brief warm rim and settles into a faint hold. Bleed shows a red cut with falling drops on each damage tick. A small wound persists between ticks. Both cues follow the server's status lifetime. Reduced flicker uses their steady frames.

| Phase 6.5 group | Runtime check |
|---|---|
| Front end and UI kit | The title uses its own emblem, wordmark and falling Dust. The broken crescent and fragments from the title sky form the D in LUNA DUST. A shared Godot theme uses the five authored control states. Normal and accessible status glyphs retain distinct shapes at 12 px. Item rarity uses an 8 px glyph. |
| Loading | Three registered layers draw the inside of the tilted vial, its fill and its outer rim. Grains fall vertically as real progress increases. The settled surface stays horizontal. Reduced flicker holds the visible fill. |
| Icons and caster poses | 43 skill icons and 26 Canto I item icons resolve by content ID. Their 64×64 sources fit the existing button and pack slots. Authored caster key frames play in close-ups where the actor lacks a full combat animation. |
| Skill effects | 24 strips use 32×32 cells. Skill events select the strips. The skill cards specify runtime lights. Status events own the sustained Guard and Bleed effects. |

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

**Phase 6 baseline appendix.** Sections 9–13 preserve the earlier captures, file contracts and comparisons for the refactor.

Built from [old_files/art/src/samples/](../old_files/art/src/samples) with `python old_files/tools/art/build.py`. Captures are in `docs/planning/phases/evidence/` and on #292.

### 9.1 What was built

| Piece | Source | Output |
|---|---|---|
| One character in both views: the Knight | `knight.px.js` | `knight_map.png` (removed with the retired Phase 6 references; 32×48, 4 directions × idle + walk 4 = 20 frames); `knight_combat_idle.png` (80×160, 2 breathing frames) from six paper-doll layers in `knight_doll/` |
| One Ruins room in 3 layouts | `ruins.px.js` | Tile kit `ruins_tiles.png` (16 tiles: 4 floors, rubble, bones, wall top, 3 wall faces, inscribed wall, door, rounded corner, pillar top and base, Luna Dust cluster) and the landmark `ruins_fallen_column.png`; layouts A (hall), B (L-shape with a rounded corner), C (pillared gallery) as `P6_ART00_room_{a,b,c}.png` |
| One combat backdrop | `ruins_backdrop.px.js` | [Original slice study](../old_files/art/ref/environment/stages/legacy_slice/backdrop_ruins_hall.png) and [approved live Ruins Hall](../game/scenes/ruins_hall_combat.tscn) |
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

Capture: [P6_ART00_detail_tier.png](planning/phases/evidence/P6_ART00_detail_tier.png). Left to right: 720p (art pixel = 1 px), 1080p nearest (1.5 px), 1080p sharp-bilinear, 1440p (2 px); below each, a ×4 zoom of the eyes and nose as they land on screen. Command: `python old_files/tools/art/detail_check.py`.

| Scale | Screen width of one art pixel | Look |
|---|---|---|
| 720p | 1 | even |
| 1080p nearest | 1 or 2 (alternating) | **uneven**: dither turns into stripes, single-pixel marks double |
| 1080p sharp-bilinear | 1.5 (soft seam every other column) | even, slightly soft |
| 1440p | 2 | even |

**Decision (D-49, Claude under delegation 2026-11-26, owner review at #116): keep 2× density; present the detail layer at 1080p with sharp-bilinear scaling.** Moving to 3× would fix 1080p but break 720p (0.67, art pixels dropped) and 1440p (1.33, uneven), and cost 2.25× the pixels of every detail piece. The alternative stays open: if the owner prefers crisp pixels at 1080p over 720p and 1440p, the tier moves to 3× before #296 and #298 draw.

## 10. Front end (#298, spec §5.5 and §7)

Sources: `old_files/art/src/frontend/` (`logo.px.js`, `title.px.js`, `loading.px.js`, `ui_kit.px.js`). Built and checked by `python old_files/tools/art/build.py`, which also writes the UI kit theme.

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

The Phase 6.5 runtime roster is covered by the [character silhouette comparison](planning/phases/evidence/P65_ART03_CHARACTERS_SILHOUETTES.png). The base classes and recruits use directional 64×64 map frames and 256×256 combat frames. The Awakened's 32×48 wake sheet plays at T01 before the first dialogue. Each story NPC has its registered map resource. [Base-class captures](planning/phases/evidence/P65_ART03_BASE_GAMEPLAY.png) · [Source records](../art/pixellab/characters/base_characters.json).

The layout and checklist below record the Phase 6 delivery. The original exported sheets are preserved in Git history. `capture_characters.gd` now reads the authored Phase 6.5 resources.

Source: `old_files/art/src/characters/characters.px.js`. One spec per character (colours, headgear, kit, build) drives both views, so the exploration sprite and the combat rig share the identity card (CANTO_I_PLAN §5; Lore XIII-H §4). Built and checked by `python old_files/tools/art/build.py`. Game path: `game/assets/art/characters/`.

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

Source: `portrait()` and `face()` in `old_files/art/src/characters/characters.px.js`. They use the same character specs as §11, so each portrait matches its sprites. Detail tier, 2× density: 96×96 art px fill the 48×48 world-px slot at the left of the decision bar. Game path: `game/assets/art/portraits/<id>.png`, one strip per character with frame JSON.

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

The Phase 6.5 [environment batch records](../art/pixellab/environment/) preserve the prompts, source masters and packing parameters. Phase 6 source scripts remain in `old_files/art/src/environment/`.

Exploration art lives under `game/assets/art/environment/`. The active combat stage paths are listed in §13.2. Runtime-lit environment assets use neutral form shading under D-53.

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

The four kit atlases retain their 32×32 cell order. The six walking tiles share matching borders along both axes. Seeded Ruins and Tidecaves use 96×96 periodic materials from `environment/generated/`, with distinct floor, path and wall surfaces, wall caps and independent dressing. The authoritative seed and walk grid still place each passage and doorway.

**Damage overlays** (`overlays/<set>.png`): 5 sets of 7 transparent tiles: cracks, rubble, roots (Dust-Root), tide, soot.

**Props** (`props/<name>.png`): 46 props, each in 3 states (intact, damaged, broken). They cover the Lore XVIII §11 prologue list and the Lore XIII-I §3 furniture, plus the ruins, tidecaves and Sanctuary set pieces. All fallback props retain their grid footprint and contact anchor between states. Blocking props have floor occluders derived from their opaque footprints. The authored guild sign and flagged teal-fire hearth continue to use the guild's scene-specific art and animation.

**Light masks** (`light/`): lantern, torch, window shaft and dust glow. These are stepped bands for `PointLight2D`, with no smooth alpha.

**Fog** (`fog/`): two tileable 320×180 layers, low and high.

### 13.2 Combat backdrops (D-46)

There are 11 stages of 640×272:
- prologue ruin;
- three Ruins stages: hall, collapsed corridor, shrine;
- three Tidecaves stages: tunnel, tide pool, grotto;
- four boss arenas: the Root-Mother's ossuary well, the Moonwatch temple, the Matriarch's tide pool, the Tidewarden's grotto.

Each stage has four layers: `far_wall`, `mid_props` and `floor_strip` behind the units, and `foreground_frame` in front.

Gameplay and the tone preview share the stage art through `RuinsArt.make_combat_stage()`. Approved Ruins stages load from `game/assets/art/environment/`. Tidecaves stages load from `game/assets/art/environment/stages/`. All eleven stages use runtime floor occluders derived from the opaque prop contacts. The three common Tidecaves arenas keep their props on a separate transparent layer. `RankedArena.set_lighting()` applies dynamic light. See [Canto I arena renders](planning/phases/evidence/P65_ART04_ARENAS.png).

### 13.3 Spec §5.4 checklist (AC 1)

| Item | Delivered | Evidence |
|---|---|---|
| 4 tile kits of about 20 tiles (floors, walls, wall tops, inner, outer and rounded corners, door frames, pillars) | 4 × 20 | `environment_test.gd` |
| 5 damage overlay sets of 6–8 tiles | 5 × 7 | `environment_test.gd` |
| 40–60 props with 2–4 damage variants | 46 × 3 | [Godot prop sheet](planning/phases/evidence/P65_ART04_PROPS.png) |
| 4 light masks and 2 fog layers | FX inventory (#331) | `environment_test.gd` |
| 11 combat backdrops with runtime light | 11 × 4 layers | [Godot arena gallery](planning/phases/evidence/P65_ART04_ARENAS.png) |

**Generated rooms (AC 3):** [four lit Godot kit samples](planning/phases/evidence/P65_ART04_SEEDED_ROOMS.png). The expedition tests cover 288 seeded layout samples, connectivity and doorway arrivals.
