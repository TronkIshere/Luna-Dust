# Canto I Production Spec

> Status: **owner rulings of 2026-11-26** (Lore Bible review), recorded as D-37…D-47 in [OPEN_QUESTIONS_AND_DECISIONS.md](OPEN_QUESTIONS_AND_DECISIONS.md#2-proposals-awaiting-approval). Their sign-off issues are [#100](https://github.com/TronkIshere/Luna-Dust/issues/100) `P6-DEC-01` (envelope), `P6-DEC-38` (gameplay and production rulings) and `P6-DEC-43` (presentation). The issue numbers are listed in [the P6 plan](planning/phases/P6_CANTO_I_PRODUCTION.md).
> Canon source: the owner's Lore Bible (`Lore_Bible_Canto1.docx`, 2026-11-25), imported to `docs/canon/` by [#101](https://github.com/TronkIshere/Luna-Dust/issues/101) `P6-DEC-32`. Section references such as "XIII-G" and "XVIII" point into that file. Where this spec and the Lore Bible differ, this spec wins and the Canon Bible is corrected.
> Names marked *(working)* are Claude's proposals. NAR-01 confirms them with the owner.

## 1. Envelope (D-37, revises D-34)

| Item | Canto I |
|------|---------|
| Prologue | Z0 cliff → Z1a–c ruins → Z2 hill road → Z3 dust merchant → Z4 poor quarter → Z5 guild hall (Lore XVIII), instanced per player up to Z2. The delegated Owner accepted the measured pacing of the revised safe route in [#110](https://github.com/TronkIshere/Luna-Dust/issues/110). |
| Hub | Sanctuary = the poor quarter (Z4) and the guild hall (Z5), shared online town (GDD §12.1) |
| Regions | **Ancient Ruins** (Di tích cổ đại) and **Tidecaves** (Hang ven biển, Hang Ngư Nhân). No other region. |
| Enemies | 4–5 types per region (8–10 total). The prologue's Repeater and Dust-Root belong to the Ruins, and the Tide-Eye to the Tidecaves. |
| Bosses | 2 per region (4 total). Each takes 2 ranks. |
| Classes | 5: Knight, Rogue, Barber-Surgeon, Dustreader, Priestess (D-41) |
| Story NPCs | Julian (mercenary knight), Alice (priestess), the dust merchant, the old woman, the child, Sanctuary service keepers |
| Items | 20–25 in the first stage, each with lore text (§6) |
| Playtime | C-10 targets approximately 90 minutes for a normal human first playthrough. #115 records P6 machine evidence. #306 measures human pacing before G2, with deviations referred to the Owner. [Owner revision](https://github.com/TronkIshere/Luna-Dust/issues/116#issuecomment-7233653777). |

## 2. Gameplay rulings (D-38…D-41)

**D-38 Protagonist and NPCs.**
- The **Awakened** (Người Tỉnh Dậy) is the player's single map avatar, guild master and observer. The approved T01–T15 prologue uses safe surface exploration and ends at guild naming. The Awakened leads the party on the map without taking a combat rank. Playable combat begins in Expedition. Nguyễn Hữu Trọng approved the change to the earlier tutorial-battle route on 2026-11-27 at 18:33–18:45 ICT. [Decision and revised acceptance](https://github.com/TronkIshere/Luna-Dust/issues/110).
- Town and guild NPCs cannot be attacked and do not die. They can vanish, leave or change only through canon events (Lore q57, q64).
- **Recruited adventurers keep permanent death** (C-1 unchanged).

**D-39 Fallen gear (revises D-06).**
- **Co-op:** a dead adventurer's equipped gear lies on its corpse in that room. The partner may loot it outside combat, and the gear moves into the looter's pack.
- **Solo, or gear nobody looted:** after the expedition ends, the corpse stays in that dungeon for **60 real-time minutes** (server clock). A recovery contract for the same map (same seed) appears at the Sanctuary. Returning in time and reaching the corpse recovers the gear. Otherwise it is **burned** (C-3).
- The server owns the timer and every transfer. Recovery does not advance a Week for anything except the expedition itself. The window applies to every ending, including a wipe.

**D-40 Dust infection = Blight.** In Canto I, dust infection is the existing **Blight** status (GDD §6.3). Dust-Root applies it, and the Priestess's *Cleanse Dust* removes it. Multi-level infection sprites and long-term corruption stay Moonmark [B].

**D-41 Classes.**
- Knight, Rogue, Barber-Surgeon, Dustreader (GDD §7.4) plus **Priestess**.
- Each class has 6–7 skills with rank restrictions on where it is used and what it targets. A character equips 4 per expedition.
- Julian and Alice are story NPCs with fixed guest kits (Lore XIII-F). They are not recruitable. Recruited Knights and Priestesses are other people of those classes.
- The prologue kits of the Awakened, Julian and Alice come from Lore XIII-F and XVIII §6.

**D-42 Languages.** English (default) and Vietnamese, switchable in Settings. All player-facing text comes from string tables. The game title **"Luna Dust" is never translated**.

## 3. Production rulings (D-45, D-47)

**D-45 Production ownership (revises C-12).**
- Claude produces the final art and animation with dedicated tools: the [pxl](https://github.com/crsolver/claude-pxl) pixel DSL, scripted post-processing and the asset validator (§5.6). Claude self-tests, post-processes and records evidence.
- The owner keeps creative sign-off per asset group.
- Narrative: the owner's Lore Bible is canon. Claude drafts the remaining dialogue, readables and item lore from it, and the owner approves what becomes canon (D-32).
- Music and sound: Claude makes the SFX with procedural tools. Music and ambience come from CC0 or CC-BY libraries with a licence record (owner ruling 2026-11-26; list in `P6-AUD-00`).

**D-47 Expression portraits.**
- A separate asset class, distinct from the exploration and combat sprites.
- Shown at the **left end of the decision bar** while that character's action is being chosen.
- Four expressions are driven by state: *steady* (Calm), *strained* (Uneasy–Distressed), *afraid* (Fraying or afflicted), *dying* (Last Breath).
- Dialogue reuses the same portraits, adding *surprised* and *doubtful* for the Awakened, Julian, Alice and the merchant.

## 4. Presentation (D-43, D-44, D-46; decided in `P6-DEC-43`)

### 4.1 Grid and scale (D-43)

| Item | Spec |
|------|------|
| World grid | **640×360**, integer scaled ×2 (720p), ×3 (1080p), ×4 (1440p), ×6 (4K), letterboxed otherwise. Unchanged from the prototype, because it is the only base size that scales by whole numbers to all four common displays. |
| Tiles | 32×32, three-quarter top-down |
| Exploration sprites | 32×48 cell, feet on the bottom row, 4 directions. Idle 1–2 frames, walk 4 frames per direction, interact 2 frames (Lore XIII-J §2). |
| Combat stage | Side view, 640×272 above an 88 px decision bar. Ranks are 72 px apart. |
| Combat sprites | **144–160 px tall** (≈ 55 % of the stage, Lore XIII-D), 64–96 px wide, pivot at the feet. Bosses take 2 ranks and stand up to 208 px tall. |
| Text | Pixel font on the world grid: **12 px body line**, 16 px headings, 24 px titles. It must contain the full Vietnamese set (all precomposed letters with stacked marks, for example ệ ở ữ ặ) and Latin-1. Text size is an accessibility option, not a resolution change. If the Vietnamese coverage or fit test fails at 640×360, the fallback is to raise the UI layer only. The title stays "Luna Dust". |
| Detail tier | The logo, key art, title and loading illustrations and expression portraits may be authored at **2× density** (1 art pixel = ½ world pixel) for finer detail, and are shown on a native-resolution presentation layer. They are integer at 720p, 1440p and 4K. 1080p (1.5×) must pass the ART-00 visual check; if pixels look uneven, the detail tier moves to 3× density. Exploration and combat sprites never mix densities. |
| Palette | Lore XIII-A + XIII-I ramps, called the **Luna Dust palette**. Max 16 colours per world sprite, 24 per scene, 32 per detail-tier piece, all from the same ramps. Outline 1 px `#060707`. No pure `#000000` or `#FFFFFF`. |
| Lighting | Godot 2D lights and occluders. The four light tones of a room are lighting overlays, not redrawn art. The Awakened casts no shadow (Lore XVII scene 2). |

### 4.2 Visual distinctiveness (D-44)

Luna Dust shares a genre with other dark turn-based dungeon games. Mechanics are fair to share, but the look and UI are ours:

- Art prompts and specs **never name another game**. Describe the quality instead: "close three-quarter top-down", "side-view layered stage", "muted olive-grey palette". The Lore Bible's references are inspiration only, and "measured" palette provenance is replaced by the Luna Dust palette.
- **Turn marker:** a pale-teal (`#8FC7C4`) dust halo and a small floating moon-shard above the acting unit. No ring under the feet.
- **Target marker:** crescent-shard brackets around the target, teal for allies and blood (`#880808`) for enemies. No chevrons.
- **Health and stress:** a segmented "dust vial" HP bar under each unit. Stress is a cracked crescent gauge beside the portrait, cracking further at each tier: the signature stress readout.
- **Initiative ribbon** across the stage top shows the turn order with each committed enemy intent (GDD §6.1).
- **Decision bar:** expression portrait on the left (D-47), name, class and stress crescent, then 4 skills + Move + Pass + Item, and hit/crit preview on the right. No map in the combat bar. The exploration minimap sits top-right.
- Original class, enemy, item and place names only. No look-alike fonts.

### 4.3 Combat staging (D-46)

- Combat cuts to a **side-view layered stage** (far wall, mid props, dark floor strip, foreground frame), built from the room's own tile and prop kit (Lore XIII-I §7).
- Backdrops: 1 prologue ruin, 3 Ruins (hall, collapsed corridor, shrine), 3 Tidecaves (tunnel, tide pool, grotto) and 4 boss arenas = **11 drawings**, each in 4 light tones by overlay.
- The existing attack close-ups stay, with their on/off option in Settings › Gameplay.

### 4.4 UI/UX principles (owner request 2026-11-26)

1. **Every option lives in Settings, and only there.**
   - No screen, HUD or panel shows a switch, checkbox or toggle for a preference.
   - Settings opens from the title menu and the pause menu.
   - Today's in-HUD switches move into Settings and are deleted from the HUD:
     - `Shake` and `Flicker` in `combat_hud.tscn`;
     - the `Effects` toggles in `ranked_combat_hud.tscn`;
     - `Plain` in `stress_presentation.tscn`.
   - The boot `PlaytestOptIn` becomes a one-time consent dialog plus a Settings › Privacy entry.
2. **Function first, then mood.** Panels look like carved stone and dark iron (`#34352F` frames) with small dust motifs. Decoration never covers information.
3. **Information hierarchy:**
   - **Always shown:** HP, stress, turn order, enemy intents, light, pack fill.
   - **On demand** (hover or focus tooltip, ≤ 1 step away): hit/crit numbers, status details, skill rank rules, item stats and lore.
   - **Never hidden:** lethal certainty (GDD §8.4).
   - The same fact is never shown twice on one screen.
4. **Readable at 640×360:**
   - Body text is at least the 12 px line.
   - Text is `#D2D2C6` on `#121212`, or on a panel, never over busy art.
   - Numbers are right-aligned.
   - One accent colour per element.
5. **Input parity:**
   - Every action works by keyboard, mouse and controller.
   - Every focusable element has a visible focus frame.
   - Esc or B always goes back, and confirm and cancel always sit in the same place.
   - All bindings are remappable.
6. **Feedback timing:**
   - Hover reacts on the next frame.
   - A press shows feedback within 100 ms.
   - Panels open in 120–180 ms in stepped pixel motion: no blur, no fades below the pixel grid.
   - Only combat resolution may block input.
   - Dialogue is skippable line by line.
7. **One component per job.** Panels, buttons, tabs, sliders, selectors, tooltips, dialogs, list rows and the focus frame come from the UI kit. No one-off widgets.
8. **Bilingual layout:**
   - Every text box fits Vietnamese at +35 % length over English.
   - No text inside images except the logo.
   - Strings never truncate. They wrap, or the overflow test fails.
9. **Colour is never the only signal.**
   - Status icons differ by shape.
   - Rarity and stress also show a glyph or a crack count.
   - A colour-blind mode swaps the hues, but the shapes already carry the meaning.
10. **Pause menu:** Resume, Settings, Journal, Quit to Sanctuary or title. Quitting during an expedition shows the GDD §9 consequence first.

**UI colour tokens** (all from the Luna Dust palette):

| Token | Hex | Token | Hex |
|-------|-----|-------|-----|
| panel | `#121212` | text | `#D2D2C6` |
| frame | `#34352F` | text-dim | `#96968A` |
| frame-hover | `#727266` | disabled | `#5A5A4E` |
| pressed | `#1E1E1E` | focus / selection | `#B8862B` |
| danger | `#880808` | dust / info | `#8FC7C4` |
| fog (logo, menus) | `#1A1F1E` (added to the palette) | | |

**Rarity:**

| Rarity | Colour | Glyph |
|--------|--------|-------|
| Common | `#AEAEA2` | ● |
| Uncommon | `#B9B07A` | ◆ |
| Rare | `#6F7FB8` | ★ |
| Story | `#D9A441` | ✦ |

**Stress crescent (GDD §8.2):**

| Tier | Colour | Cracks |
|------|--------|--------|
| Calm | `#5E8F8C` | 0 |
| Uneasy | `#C9B26A` | 1 |
| Distressed | `#B5651D` | 2 |
| Fraying | `#B5483A` | 3 |
| Breaking | `#9A6FB5` | 4 (shattered) |

**Status icons (12×12):**

| Status | Shape |
|--------|-------|
| Bleed | drop |
| Blight | crystal |
| Stun | spiral |
| Mark | crosshair |
| Weaken | broken blade |
| Blind | closed eye |
| Guard | shield |
| Taunt | open mouth |

Buffs have a raised top edge and debuffs a notched bottom edge.

### 4.5 Screen layouts

Each GD issue posts a wireframe on its issue before building and builds to it.

- **Title:**
  - The logo sits in the upper centre over the parallax key art.
  - The menu is a vertical list, lower left.
  - The version and online status sit bottom right.
  - Nothing else is on screen.
- **Settings:**
  - Category tabs run in a vertical column on the left: Display, Audio, Language, Gameplay, Accessibility, Controls, Privacy.
  - The options are on the right as label | control rows.
  - A one-line description of the focused option sits at the bottom.
  - Apply and Back sit bottom right.
  - Changes preview live. Leaving with unsaved changes asks once.
- **Loading:**
  - A full-screen illustration with a lore tip box at the bottom centre.
  - The dust vial at the bottom right.
- **Combat:**
  - The initiative ribbon is on top.
  - The stage is 640×272.
  - The 88 px decision bar sits below it: portrait | name, class, stress | 4 skills, Move, Pass, Item | preview.
- **Exploration HUD:**
  - Party portraits, HP and stress top left.
  - Light and pack top centre.
  - The minimap top right.
  - Hint lines bottom centre, and only when tutorial hints are on.
- **Inventory:**
  - The 4 equipment slots on the left over a character figure.
  - The pack grid in the centre.
  - The inspect panel on the right: icon at 3×, name with rarity glyph, stats, lore.

## 5. Asset plan (budget for #100; production issues in brackets)

### 5.1 Characters [ART-02], portraits [ART-05]

| Who | Exploration 32×48 | Combat 144–160 px | Expression portraits |
|-----|-------------------|-------------------|----------------------|
| Awakened | full set, plus wake-up (Lore XIII-H) | prologue rig | 4 + dialogue 2 |
| Knight, Rogue, Barber-Surgeon, Dustreader, Priestess | full set per class. Recruits vary by palette, hair and accessory swaps. | 1 rig per class | 4 per class, swap variants |
| Julian, Alice | full set | guest rig | 4 + dialogue 2 |
| Dust merchant, old woman, child, 5 Sanctuary keepers | idle + walk (keepers idle only) | — | merchant: 3 dialogue |

Combat rigs use the key-frame plan of Lore XIII-J §2 (about 30–40 drawn frames per rig, the in-betweens done by code). They are built as paper-doll layers (body, armour, cloak, weapon, effects) that only translate, flip or swap.

### 5.2 Skills [ART-03]

- 47 skills: 5 classes × 7, plus 4 each for the Awakened, Julian and Alice.
- Each skill gets a 32×32 icon, its key frames on the caster's rig (melee or spell: 3, support or defence: 2) and a VFX strip from a shared library of about 20 (slash, thrust, sparks, dust burst, heal glow, shield, blight cloud, bleed drip, stun, displacement dust trail; Lore XIII-E).

### 5.3 Enemies and bosses [ART-04], rules [RL-02]

| Region | Enemy types *(working)* | Bosses (2 ranks) *(working)* |
|--------|------------------------|------------------------------|
| Ancient Ruins | Repeater (Kẻ Lặp Lại), Dust-Root (Rễ Bụi), Lamp-Keeper (Người Giữ Đèn), Crystal Sentinel (người máy tinh thể), Ossuary Hound | Root-Mother (corpse-fused Dust-Root), Moonwatch Beast (Thú Quan Nguyệt) |
| Tidecaves | Tide-Eye (Quái Mắt Triều), Merfolk Ambusher, Shellback, Tide-Caller (displacement), Drowned Miner (stress attacker) | Tide-Eye Matriarch (high tide), Tidewarden (a Dust-mutated thing, not a merfolk chief, because the merfolk are misunderstood, Lore q30) |

Enemies have 8–12 frames each (Lore XIII-C). Bosses have 2 telegraphed phases and about 20–24 frames (GDD §6.6).

### 5.4 Environment [ART-01 = #107]

- 4 tile kits (coast cliff, ruins, tidecaves, Sanctuary street and guild-hall interior). Each kit has about 20 tiles: floors, walls, wall tops, inner, outer and rounded corners, door frames and pillars (Lore XIII-J §7).
- 5 damage overlay sets of 6–8 tiles.
- 40–60 props with 2–4 damage variants each. The prologue prop list is Lore XVIII §11, plus the guild-hall sign (blank or named) and the fireplace (ash or teal fire).
- 4 light masks and 2 fog layers.
- The 11 combat backdrops (§4.3).

### 5.5 Front end [ART-07, GD-02]

- **Logo:** the owner's brief (§7), with the title text "Luna Dust" in chiselled stone. It must read at 64×64.
- **Key art and title screen (detail tier):**
  - Parallax layers: drifting moon shards in an ash sky; Aeloria far and cold; the dark sea with a thin teal dust line; and the Awakened's silhouette on the cliff outcrop, casting no shadow.
  - Animation: dust particles fall slowly, the shards drift, and the sea moves in 4 frames.
  - Menu: Continue, New Game, Online (Sanctuary), Settings, Credits, Quit.
- **Loading screens:**
  - 3 illustrations (Ruins, Tidecaves, Sanctuary).
  - A rotating lore tip in EN or VI, drawn from the canon.
  - A progress bar drawn as a vial filling with dust. It shows real progress (pack download, region load), never a fake delay.
- **Settings:**
  - Display: window mode, scale, brightness.
  - Audio: master, music, SFX, ambience.
  - Language: EN/VI.
  - Gameplay: tutorial hints, combat close-ups, screen shake.
  - Accessibility: distortion off, flicker reduction, colour-blind status icons, text size, plain warnings.
  - Controls: remap.
  - Privacy: playtest consent.
  - The existing #257 settings fold in.
- **UI kit:** 9-slice panels in `#34352F` on `#121212`, buttons, sliders, toggles, tabs, tooltips and a cursor. 12×12 status icons distinguished by shape as well as colour. The font (§4.1).

### 5.6 Validator and toolchain [ART-00]

The pipeline is pxl source files (`art/src/**/*.px.js`) → PNG and sheet JSON → Godot import. The CI validator rejects:
- a colour outside the palette, or too many colours;
- a wrong cell size or feet off the baseline;
- outline gaps;
- semi-transparent pixels;
- a jump in the bounding box between adjacent frames (Lore XIII-J §6).

ART-00 also delivers the style slice before mass production (Lore XIII-J §9): one character in both views, one room in 3 layouts, one backdrop and a 1080p detail-tier check.

## 6. Items, first stage [RL-03 rules and lore, ART-06 icons, GD-03 inspect UI]

| Group | Items *(working; IDs become `canto1:` content IDs)* |
|-------|------|
| Weapons (5) | Knight longsword, Rogue paired knives, Barber-Surgeon bone saw, Dustreader dust lens, Priestess holy rod |
| Armour (3) | Temple plate (heavy), patched leathers (light), pilgrim robe (cloth) |
| Trinkets (4) | Broken rosary (ITM_008), Tide-Eye tooth charm, Lamp-Keeper's wick, shell-scale ward |
| Consumables (5) | Clean bandage (ITM_006), hard bread (ITM_004), murky water (ITM_005), lantern oil, bitter herbs |
| Story (5) | Empty vial (ITM_003), Remembering armour shard (ITM_007), temple badge (ITM_009), full dust vial (ITM_014), debt note (ITM_015) |
| Material (2) | Dust shard (ITM_013), Dust-Root seed (ITM_012) |

- Every item carries **lore text** (EN and VI string IDs) shown in an inspect panel. This is a code change: a content-schema `lore` field, pack validation and a client panel.
- The armour shard's text changes with nearby Luna Dust (Lore XVIII §7): one variant line keyed by a world flag.
- The prologue's rusted sword and holed plate (ITM_001, ITM_002) are the Awakened's prologue gear.

## 7. Owner's logo brief (verbatim)

> Pixel art game logo for a dark fantasy RPG, centered composition on a near-black background (#121212).
>
> SUBJECT: a shattered full moon rendered as a thick circular ring, broken into 4 to 5 irregular fragments that drift slightly apart, each offset by a few pixels, as if frozen mid-explosion. The largest fragment floats off to the upper right. Thin cracks run across the fragments. Between the fragments, the negative space forms a hidden vertical eye: a narrow almond slit with a single tiny pale pupil (#C6E6E2). At first glance it reads as a broken moon, only on closer look as an eye watching the viewer.
>
> LIGHT: one single light source, a cold blue-green glow leaking out from the crack at the center of the moon. The glow lights the edges of the fragments, then spills downward onto the title text. No other light source. Everything outside the glow falls into deep shadow.
>
> PARTICLES: fine moon dust (single bright pixels and 2x2 pixel clusters) drifting from the fragments, falling down toward the lettering, and dissolving into short glowing streaks where it touches the letters. A few particles hang in the air at different depths, some dim, some bright.
>
> TITLE: the game title in ancient, chiseled, angular lettering below the emblem, carved-stone feel, uneven stroke widths, a few strokes chipped or missing and replaced by floating dust. The letters are dark gray stone (#363636 and #5A5A4E) with a thin cold glow rim (#8FC7C4) only on the edges facing the moon. Wide letter spacing, solemn and quiet, not decorative.
>
> ATMOSPHERE: eerie, melancholic, hypnotic. Faint low fog in the bottom corners made of sparse checkerboard dither in #1A1F1E. Nothing cheerful, no sparkles, no lens flare.
>
> COLOR PALETTE (use only these): #060707 outline and deepest shadow · #121212 background · #2E4A48 dark teal, moon shadow side · #5E8F8C mid teal · #8FC7C4 main Luna Dust glow · #C6E6E2 brightest highlight, pupil, sharpest crack · #363636 and #5A5A4E stone lettering · #580808 one small dried-blood crack only, used once, very small
>
> RENDERING: true pixel art, hard-edged pixels, 1px dark outline (#060707) around every shape, flat color fills, 3 to 4 tones per material, glow built from checkerboard dithering and stepped color bands (#2E4A48, #5E8F8C, #8FC7C4, #C6E6E2), no anti-aliasing, no gradients, no blur, no soft shadows, no bloom filter. Clean readable silhouette that still works at 64x64.

## 8. Audio

All Canto I audio needs live in one list issue, `P6-AUD-00`. Every production issue appends the sounds it discovers there. #108 `P6-AUD-01` integrates them on the audio-state framework (GDD §10).
