> **ARCHIVED — superseded on 2026-11-20 by the compact documentation set (see /README.md). Non-authoritative draft material, kept only as optional reference. Nothing here is canon or an approved requirement.**

# Luna Dust — Art and Audio Direction

> Labels and glossary: [README.md](README.md). C-4 (pixel art, top-down) is CONFIRMED. Everything else here is **PROPOSED**. Technical implementation notes refer to Godot 4.x 2D features. Verify them against the pinned engine version (Tech §2.1).

---

## 1. Art direction statement

**"Ink, bone, and two lights."** The Waning Lands are drawn in deep ink-blue darkness, bone-pale stone, and exactly two kinds of light: **warm amber fire** (human, safe, finite) and **cold silver-cyan Dust** (lunar, powerful, wrong). The player should be able to read safety and danger from colour temperature alone.

We avoid Fear & Hunger's grainy, muddy palette and Darkest Dungeon's heavy ink linework. Our identity rests on:

- **Silhouette-first pixel art**: readable shapes, minimal interior noise.
- **Colour discipline**: the silver-cyan hue family is reserved *exclusively* for Dust and lunar phenomena.
- **Silver seams**: a single visual motif for corruption. Glowing cracks on objects, creatures, and eventually on Moonmarked characters.
- **The broken moon**: always visible outdoors, cracked, with the wound's size reflecting world state (Moon Ledger, later phase).

---

## 2. Resolution, tiles, and sprites

| Element | Spec (provisional) | Rationale |
|---------|-------------------|-----------|
| Internal resolution | **640×360** | Integer scaling to 1280×720 (×2), 1920×1080 (×3), 2560×1440 (×4), 3840×2160 (×6) |
| Scaling | Integer scaling with letterbox. Pixel-perfect camera (snap to pixel). | No shimmering |
| Tile size | **16×16** | 40×22.5 tiles on screen: intimate rooms, a small-team-friendly art cost |
| Perspective | ¾ top-down (walls show their front face, 2 tiles tall) | Readable verticality, classic RPG legibility |
| Exploration character sprites | **16×24** | Small enough for dread (you are small in the dark) |
| Combat sprites (party, standard enemies) | **32×48** | Detail for animation and status reading |
| Large enemies | 64×64 (2 ranks) | |
| Bosses | Up to 128×128 (may span all 4 ranks) | |
| Portraits (UI, dialogue) | 48×48 (party HUD), 96×96 (dialogue, character sheet) | Characters' faces are the primary attachment surface |
| Icons | 16×16 (status), 24×24 (items) | |

### 2.1 Combat presentation

Combat happens **in the room where it starts**. The camera pushes in, and the party and enemies step into a staged lineup (party left, enemies right) drawn at combat-sprite scale over a darkened, blurred version of the room. This keeps combat in the same world and perspective as exploration while giving room for animation and UI. Cost note: two sprite scales double character art. **Fallback (if art budget fails):** use 16×24 sprites at ×2 scale with bespoke attack frames only.

---

## 3. Palette

- **Master palette "Waning-32"** (provisional, 32 colours): 8 ink/night blues-blacks, 6 bone/stone neutrals, 5 warm amber/ochre (fire), 4 silver-cyan (Dust; reserved), 4 blood (red-black, low saturation), 3 region accents (moss grey-green, cathedral glass blue, abyss violet-grey), 2 pure highlights.
- **Rules:**
  1. Silver-cyan is used only for Dust, lunar creatures, Dustlight, Moonmark, and the moon.
  2. Warm amber is used only for fire, lanterns, candles, and Lanternhold windows.
  3. Blood is desaturated. Gore is suggested through shape and placement more than saturation.
  4. Each region uses a 16-colour sub-palette of the master.
- Palette files are locked in the art pipeline (Aseprite palette + Godot palette-swap shader for status tints).

---

## 4. Lighting, darkness, and atmosphere

| Feature | Technique (Godot 2D) | Gameplay link |
|---------|---------------------|---------------|
| Darkness | `CanvasModulate` near-black base. All visibility comes from lights. | Light state (GDD §5.3) |
| Lantern | `PointLight2D` on the party with radius and energy driven by the light state. Noise-driven flicker (subtle in Bright, erratic in Pitch). | Detection radius, ambush |
| Shadows | `LightOccluder2D` on walls and large props | Line-of-sight drama, hiding enemies |
| Dustlight | Light colour shift to silver-cyan, plus a **seam reveal shader** that unhides a "seams" layer (hidden doors, Ambushers) | GDD §5.3 |
| Fog | Scrolling noise shader overlay, denser by region and Moon Phase | Mood, partial occlusion |
| Pitch | Vignette, film grain, peripheral "shadow hands" sprites at the screen edges | Stress +4 per room |
| Blood and decals | Persistent per-room decal layer (capped, pooled) | Rooms remember fights |
| Weather | Particle rain/snow (outdoors). Silver haze on the Full Moon. | Moon Phase |
| Silver seams | Emissive pixels plus a slow pulse shader | Corruption readability |

---

## 5. Psychological visual effects

Effects follow the **selected character's** stress state and Afflictions (Char §7):

| State | Visual | Audio |
|-------|--------|-------|
| Uneasy | Slight desaturation | Ambient becomes subtly louder |
| Distressed | Desaturation + faint edge vignette | Occasional whisper sting |
| Fraying | **Fractured-frame UI border**, chromatic aberration at the edges, occasional UI jitter | Low drone, detuned ambience |
| Haunted / Paranoid | Phantom sprites at the periphery and in empty ranks. False intents (Unreliable Interface). | Panned whispers using allies' names |
| Last Breath | Red rim on the portrait, heartbeat pulse vignette | Heartbeat, muffled world (low-pass) |
| Clarity | A brief clean frame: colours restore and sound clears | A single clear bell tone |

**Accessibility (GDD §16):** every effect has a toggle. Distortion can be replaced with an explicit "UNRELIABLE" label and icon. Flicker and shake have intensity sliders.

---

## 6. Animation

| Asset | Frames (provisional) |
|-------|---------------------|
| Exploration walk (4 directions) | 6 per direction |
| Exploration idle | 4 (breathing). Stress-tier variants for Fraying (shaking). |
| Combat idle | 4. Last Breath variant. |
| Combat attack | 4–6 per skill *category* (melee, ranged, cast, support), shared across skills of that category, with per-skill VFX |
| Combat hit / dodge / death | 2 / 2 / 6 |
| Enemy sets | Idle 4, attack 4–6 ×2, hit 2, death 6 |

Principles: few frames, strong key poses, **holds** for weight, and subtle secondary motion (cloth, flame). Horror comes from wrongness in timing: enemies that idle too still, or move in jerks.

---

## 7. UI and HUD

**Style:** diegetic-leaning. Lanternhold UI is **ledger and parchment** (the Captain's books). Expedition UI is **iron and brass** (the lantern's frame). Both use a crisp pixel font with a licence verified for commercial use (OQ-30).

| Screen | Key elements |
|--------|-------------|
| **Exploration HUD** | Party portraits with HP (red) and stress (pale bone) bars and status icons. Lantern meter (flame icon, 4 states). Pack slots (16). Hand-drawn minimap with fog of war (marked "unreliable" after Shifting Paths). Hunger indicator. |
| **Combat** | Initiative ribbon (top). Enemy intent icons + target lines. Party skill bar (4 skills + Move / Item / Pass / Retreat). Hover preview: hit %, crit %, damage range, effect chance, deathblow resist of the target if relevant. |
| **Dungeon map** | Room graph view: visited, known, and rumoured rooms. Extraction Points marked. Sealed rooms flagged. |
| **Character sheet** | Portrait, class, level, attributes + derived stats with formula tooltips, traits (hidden traits as "?"), Scars, Moonmark (if > 0), skills, equipment, **Chronicle tab**, **Bonds tab** |
| **Stress / affliction indicators** | Stress bar with tier notches (25/50/75/100). Affliction/Clarity banner on the portrait. Fractured frame when unreliable. |
| **Inventory** | Grid with slot silhouettes. Sealed items show a small seal glyph. Locked items show a chain. Fallen items show a grave marker. |
| **Dialogue** | 96×96 portrait + text box. Typewriter speed setting. Choice list with faction tags where relevant. |
| **Ossuary** | Wall of plaques: portrait, epitaph, cause of death, expeditions. Mementos on shelves. |
| **The Scale** | Asset cards with Chronicle, Renown patina, stats, and price history (no hype styling) |

**Never on gameplay screens:** token prices, price charts, wallet balances in fiat, or "buy now" prompts. **Never near death screens:** any store or market entry point (GDD §16).

---

## 8. Audio direction

| Layer | Direction |
|-------|-----------|
| **Ambience (primary)** | Region beds: dripping stone and distant chant (Catacombs), creaking wood and wrong birdsong (Forest), vast reverb and dripping silver (Cathedral), a low tonal hum and heartbeat-like pulses (Abyss) |
| **Music** | Sparse and adaptive. Exploration is mostly ambience with occasional motifs. Combat layers in percussion and strings by threat level. Bosses get themes. **Silence in Pitch**: music drops out entirely. |
| **Diegetic mechanics** | The Cathedral Bell is a mechanic (audible countdown cue). The lantern hisses as oil runs low. Candle-Keepers' snuffing has a signature sound. |
| **Stress audio** | Distortion by stress tier on the selected character (low-pass, detune, whispers). Last Breath heartbeat. |
| **Information audio** | Each intent type has a distinct cue (accessibility + tension). Crits and deathblow checks have unmistakable sounds. |
| **Voice** | No full VO. Short vocal barks (breaths, grunts, a few words) per class and Temperament. Text barks carry the content. |
| **Moon Phase** | A subtle global ambience layer (Full Moon: a faint choral shimmer; New Moon: deeper silence) |

---

## 9. Production and pipeline

- **Tools:** Aseprite (sprites, tiles; palette-locked), Godot `TileMapLayer`/`TileSet` with terrain autotiling, a shader library in the repository.
- **Naming:** `assets/sprites/<category>/<name>_<anim>_<dir>.png`, for example `assets/sprites/party/knight_walk_s.png`.
- **MVP art budget (Phase 1–2), estimate:**

| Asset | Count |
|-------|-------|
| Classes (exploration + combat sprites, portraits ×3 variants) | 4 (Phase 1), 6 (Phase 2) |
| Enemies (combat sets) | 8 (Phase 1), ~24 (Phase 2) |
| Bosses | 1 (Phase 1), 2 (Phase 2) |
| Region tilesets | 1 (Phase 1), 2 (Phase 2) + Lanternhold |
| Room chunks | ~25 (Phase 1), ~90 (Phase 2) |
| Set pieces | 3 (Phase 1), ~16 (Phase 2) |
| Item icons | ~60 (Phase 2) |
| UI kit | 1 complete kit |

- **Art risk:** two sprite scales and portraits are the largest cost. Validate the combat look with one class and one enemy in Phase 0 before committing.
