# Canto I enemy and boss art spec (Phase 6.5 input)

> Written by #295 `P6-ART-04` under D-50, batched for Phase 6.5 under D-52. Phase 6 ships one **shared placeholder enemy** and one **shared placeholder boss**; this spec is what #329 `P65-ART-03` generates from. #326 folds it into the asset inventory.

## How to read this spec

- **IDs.** One section per enemy or boss, headed by its content ID. The roster is **spec-first** (D-51): the 10 enemy types and 4 bosses of `docs/canon/CANTO_I_PLAN.md` §2 and §6, named `canto1:<snake_case>` by the pack convention. #288 `P6-RL-02` reconciles these IDs with the pack; `scripts/ci/check_art_specs.py` keeps this file and `game/assets/art/enemies/enemy_art.json` in step.
- **Sizes (spec §5.3, D-43).** Enemies 144–160 px tall on 80×160 cells, bosses 2 ranks up to 208 px on 160×208 cells; map sprites 32×48. Feet on the bottom row; enemies **face left**; **drawn neutral-lit (D-53)**: form shading per material only, no baked scene light, cast shadow or rim; the game lights them (#328) and derives normal maps and occluders by tool. Emissive parts (eyes, crystals, flames, the heart) are drawn in their palette colours and become light sources at runtime. Hit flash `#880808`, crits `#881818`.
- **Skill clips.** Every body clip has exactly six keys on a 3×2 grid, including support, summoning and phase tells. The fourth key owns the release, contact or transformation peak. Bosses have their own six frame holds in milliseconds. Their position stays planted across changing target ranks. Projectiles, pulls, waves, roots and reactions are separate layers. The [enemy art index](../../../game/assets/art/enemies/enemy_art.json) stores the timings, phase variants and effect placement. The [art build](../../../tools/art/build_enemy_combat.py) registers the poses with binary alpha and derives matching normal maps.
- **Colours** are palette hexes (`art/palette.json`, Lore XIII-A). Outline 1 px `#060707`.
- **Generation group** (P6.5 plan §6a, "all poses of one character in one sheet"): `sheet_<id>` holds the combat poses and the map sprite of one enemy (#329): 14 generations.
- **Density (D-52).** 1× by default (the sprites are already 144–208 px). A sheet may go 2× when the 1× result loses its signature (likely candidates: the Tidewarden's heart states, the Matriarch's eye dome); record why in the batch record.
- **Reference** names the earlier sheet passed to Pixel Lab as a style or anatomy reference, so related enemies match without re-rolls. Generate in this order so every reference exists first: `dust_root`, `lamp_keeper`, `crystal_sentinel`, `ossuary_hound`, `repeater`, `root_mother`, `moonwatch_beast`, `tide_eye`, `maddened_merfolk`, `shellback`, `dust_drowned_miner`, `tide_caller`, `tide_eye_matriarch`, `tidewarden`.
- **Recolours, not generations:** the boss phase-2 tint, the Dust-Root crystals turning `#9A6FB5` and the Tidewarden heart states are pxl palette swaps of one drawing.

## Shared placeholders (Phase 6)

| Function | Asset | Used by |
|---|---|---|
| Enemy, combat | `game/assets/art/enemies/enemy_combat.png` (80×160 × 5: idle_0, idle_1, attack, hit, death) | 10 enemy types |
| Enemy, map | `game/assets/art/enemies/enemy_map.png` (32×48 × 4: idle_0, idle_1, step, lunge) | 10 enemy types |
| Boss, combat | `game/assets/art/enemies/boss_combat.png` (160×208 × 5), phase 2 tinted `#9A6FB5` at HP ≤ 50 % | 4 bosses |

## Ancient Ruins

### `canto1:repeater`

| Field | Value |
|---|---|
| Name (EN / VI) | Repeater / Kẻ Lặp Lại |
| Kind | enemy |
| Region | Ancient Ruins |
| Archetype | Aggressive |
| Ranks and size | 1 rank, 152 px tall combat; 32×48 map |
| Silhouette | upright soldier, flickering edges, raised blade |
| Identity colours | `#385858` ghost body; `#C6C6BA` flicker outline; `#580808` the old wound |
| Signature | The icon of its next strike floats above its head; it repeats the same cut |
| Materials | Ghostly soldier: worn mail and a notched blade rendered in `#385858`/`#284848` with `#C6C6BA` edge light; the wound a dark `#580808` slash across the ribs. Soldiers who died in the Ruins (Q88, XVIII Z1c). |
| Poses | 1. idle (2-frame outline flicker)<br>2. move (stutter step)<br>3. attack: the same overhead cut every time, with a 1-frame echo trail<br>4. hit (body desaturates, outline breaks)<br>5. collapse (kneels, flicker speeds up)<br>6. death (replays its last moment once, then fades from the feet up) |
| Motion | Always the same strike, telegraphed by the floating icon. Echo trail = a 1-frame copy offset 4 px behind, checker-dithered (no alpha). |
| Phases | Single phase |
| Map sprite | Upright ghost soldier, blade raised, faint `#385858`; idle flicker, walk with a stutter. |
| Placeholder | `enemy_combat.png`; map `enemy_map.png` |
| Reference | `sheet_knight` (#329): soldier armour scale and proportions |
| Generation group | `sheet_repeater` (#329), generation 5 of 14 |
| Sources | CANTO_I_PLAN §2 (roster), §6.1; Lore Q88, Q85, XVIII §6 |

### `canto1:dust_root`

| Field | Value |
|---|---|
| Name (EN / VI) | Dust-Root / Rễ Bụi |
| Kind | enemy |
| Region | Ancient Ruins |
| Archetype | Defensive (applies Blight, D-40) |
| Ranks and size | 1 rank, 144 px; 32×48 map |
| Silhouette | corpse knot with a root crown |
| Identity colours | `#584838` roots; `#AEAEA2` the corpses' bone; `#8FC7C4` small crystals (`#9A6FB5` when it Blights) |
| Signature | Rooted to the floor: never moves |
| Materials | Bark and roots `#584838`/`#685848` grown through bone `#AEAEA2`/`#96968A`; crystal buds `#8FC7C4` on the crown turning `#9A6FB5` when it Blights. |
| Poses | 1. idle (roots breathe in and out)<br>2. move: none (rooted); a shudder replaces it<br>3. attack: a root lashes and wraps (damage + Blight intent)<br>4. hit (crystals flare, bark splinters)<br>5. collapse (crown droops)<br>6. death (collapses into the corpses, crystals go dark) |
| Motion | Never translates. Blight intent: crystals switch to `#9A6FB5` one frame before the lash. |
| Phases | Single phase; the Root-Mother's saplings use this same sprite |
| Map sprite | A low root mound with a bony crown, stationary; crystals pulse slowly. |
| Placeholder | `enemy_combat.png`; map `enemy_map.png` |
| Reference | none: first of the root body plan |
| Generation group | `sheet_dust_root` (#329), generation 1 of 14 |
| Sources | CANTO_I_PLAN §2 (roster), §6.1; Lore Q88, XVIII §6; D-40 |

### `canto1:lamp_keeper`

| Field | Value |
|---|---|
| Name (EN / VI) | Lamp-Keeper / Người Giữ Đèn |
| Kind | enemy |
| Region | Ancient Ruins |
| Archetype | Support (buffs allies, drains party light) |
| Ranks and size | 1 rank, 160 px; 32×48 map |
| Silhouette | gaunt robe, lantern-cage head |
| Identity colours | `#363636` iron cage; `#C6C6BA` pale flame; `#4E4E42` robe |
| Signature | Its head is a lantern; when it acts, the stage lighting dims a step |
| Materials | Iron cage `#363636`/`#424242`, pale flame `#C6C6BA`/`#D2D2C6` core, threadbare robe `#4E4E42`/`#363636`. A variant of the sleepless watchers (Q88, Q19). |
| Poses | 1. idle (flame gutters)<br>2. move (glides, robe drags)<br>3. attack: head swings low, the flame reaches out<br>4. support: flame brightens on allies (buff intent)<br>5. hit (flame shrinks)<br>6. collapse (cage tilts)<br>7. death (the flame goes out and the robe falls empty) |
| Motion | Its light-drain action dims the stage one band; the flame is an emissive key for #328 dynamic lighting. |
| Phases | Single phase |
| Map sprite | Tall robe with a glowing cage head; the only enemy that lights its map tile. |
| Placeholder | `enemy_combat.png`; map `enemy_map.png` |
| Reference | none: first robed watcher |
| Generation group | `sheet_lamp_keeper` (#329), generation 2 of 14 |
| Sources | CANTO_I_PLAN §2 (roster), §6.1; Lore Q88, Q19; M-04 |

### `canto1:crystal_sentinel`

| Field | Value |
|---|---|
| Name (EN / VI) | Crystal Sentinel / Lính Gác Tinh Thể |
| Kind | enemy |
| Region | Ancient Ruins |
| Archetype | Defensive (Guards allies) |
| Ranks and size | 1 rank, 160 px; 32×48 map |
| Silhouette | broad automaton, crystal chest, tower arms |
| Identity colours | `#424242` iron; `#8C7A4A` the imperial crest plate (one area); `#8FC7C4` crystal core |
| Signature | A chest crystal that pulses when it Guards an ally |
| Materials | Riveted iron `#363636`/`#424242`/`#727266`, crest plate `#8C7A4A`, crystal core `#8FC7C4`/`#C6E6E2`. An Empire excavation guard left running (Q85). |
| Poses | 1. idle (slow ticking, core pulse)<br>2. move (heavy step)<br>3. attack: a two-arm hammer<br>4. guard: steps sideways, arms crossed (Guard intent)<br>5. hit (sparks and crystal chips)<br>6. collapse (one arm hangs)<br>7. death (the core cracks and it kneels) |
| Motion | Mechanical: no squash, only hinge rotations. Sparks `#B8862B` on hit. |
| Phases | Single phase |
| Map sprite | Broad square automaton with a glowing chest; slow walk. |
| Placeholder | `enemy_combat.png`; map `enemy_map.png` |
| Reference | none: first automaton |
| Generation group | `sheet_crystal_sentinel` (#329), generation 3 of 14 |
| Sources | CANTO_I_PLAN §2 (roster), §6.1; Lore Q85, Q28 |

### `canto1:ossuary_hound`

| Field | Value |
|---|---|
| Name (EN / VI) | Ossuary Hound / Chó Hầm Xương |
| Kind | enemy |
| Region | Ancient Ruins |
| Archetype | Ambusher (strikes the back ranks, Bleeds) |
| Ranks and size | 1 rank, 144 px (reared); 32×48 map |
| Silhouette | low hound, bone crust, long jaw |
| Identity colours | `#5A5A4E` hide; `#AEAEA2` crusted bone; `#8FC7C4` eyes |
| Signature | Bone plates fused to its back; it leaps over the front rank |
| Materials | Mangy hide `#5A5A4E`/`#4E4E42`, bone plates `#AEAEA2`/`#C6C6BA` edge, eyes `#8FC7C4` (dust-changed, Q85). |
| Poses | 1. idle (sniffing, head low)<br>2. move (lope)<br>3. attack: a leap over ranks, a bite to the back line (Bleed intent)<br>4. hit (yelp, recoil)<br>5. collapse (legs splay)<br>6. death (curls up among bones) |
| Motion | Reared stance so the frame reaches 144 px. The leap arcs over the front rank. |
| Phases | Single phase |
| Map sprite | Low hound with a bony back, nose down; fast trot when chasing. |
| Placeholder | `enemy_combat.png`; map `enemy_map.png` |
| Reference | none: first beast |
| Generation group | `sheet_ossuary_hound` (#329), generation 4 of 14 |
| Sources | CANTO_I_PLAN §2 (roster), §6.1; Lore Q85 |

### `canto1:root_mother`

| Field | Value |
|---|---|
| Name (EN / VI) | Root-Mother / Mẹ Rễ |
| Kind | boss |
| Region | Ancient Ruins (boss 1, ossuary well) |
| Archetype | Boss controller |
| Ranks and size | 2 ranks, 200 px; 32×48 map marker |
| Silhouette | huge trunk of fused corpses, root skirt, crystal crown |
| Identity colours | `#584838` bark and roots; `#AEAEA2` the fused bodies; `#9A6FB5` the exposed heart (phase 2) |
| Signature | Faces and arms in the trunk; a root bed spread on the floor in front of her (arena object) |
| Materials | Bark `#584838`/`#685848`, fused bodies `#AEAEA2`/`#96968A`, crystal crown `#8FC7C4`, heart `#9A6FB5`. |
| Poses | 1. idle (the trunk heaves, faces shift)<br>2. move: none (rooted)<br>3. attack: root lash (Entangle), corpse-arm grab (Corpse Pull, phase 2)<br>4. heal: Feed (faces inhale)<br>5. hit (sap spray, faces flinch)<br>6. phase change: every face opens its mouth, the root bed glows `#9A6FB5` (intent "Uproot")<br>7. phase 2 idle (half torn free, heart exposed)<br>8. death (the trunk splits and the faces close) |
| Motion | The trunk stays rooted through each six-key clip. The root bed is a separate arena-object sprite (lantern oil denies it). Feed draws an individual stream from each member carrying Blight. |
| Phases | Phase 1: Entangle, Feed, sapling every third round. Phase 2 (≤ 50 % HP): Corpse Pull rank 3–4 → 1, Feed continues, no saplings |
| Map sprite | Boss marker only (the well is a fixed encounter). |
| Placeholder | `boss_combat.png`, phase 2 tint `#9A6FB5`; map: boss marker |
| Reference | `sheet_dust_root`: same bark, bone and crystal materials, scaled to 2 ranks |
| Generation group | `sheet_root_mother` (#329), generation 6 of 14 |
| Sources | CANTO_I_PLAN §2 (roster), §6.1 (Root-Mother card); Lore Q88 |

### `canto1:moonwatch_beast`

| Field | Value |
|---|---|
| Name (EN / VI) | Moonwatch Beast / Thú Quan Nguyệt |
| Kind | boss |
| Region | Ancient Ruins (boss 2, Moonwatch temple) |
| Archetype | Boss controller |
| Ranks and size | 2 ranks, 208 px; 32×48 map marker |
| Silhouette | long-limbed blind beast, chained neck, upturned head |
| Identity colours | `#363636` hide; `#D2D2C6` blind white eyes (focal); `#6F7FB8` the chain's glow |
| Signature | Always faces upward toward the oculus; a chain from its neck to the moon-dial |
| Materials | Hide `#363636`/`#424242`, eyes `#D2D2C6`, chain iron `#727266` glowing `#6F7FB8`. |
| Poses | 1. idle (head sways, sniffing at light)<br>2. move (crawl within chain reach)<br>3. attack: Maul; Moon Howl with head back (stress)<br>4. hit (shudder, chain rattles)<br>5. phase change: the chain glows and cracks link by link (intent "Break Chain")<br>6. phase 2: Pounce (pulls the target to rank 1)<br>7. death (lies down facing the oculus) |
| Motion | Hunts by light: brighter stage = sharper movement. Oculus shutter is an arena object. |
| Phases | Phase 1 (chained): reaches ranks 1–2, Maul, Moon Howl. Phase 2 (≤ 50 % HP): chain broken, all ranks, Pounce |
| Map sprite | Boss marker only (fixed encounter). |
| Placeholder | `boss_combat.png`, phase 2 tint `#9A6FB5`; map: boss marker |
| Reference | `sheet_ossuary_hound`: beast anatomy and hide rendering |
| Generation group | `sheet_moonwatch_beast` (#329), generation 7 of 14 |
| Sources | CANTO_I_PLAN §2 (roster), §6.1 (Moonwatch card); Lore Q88, Q24 |

## Tidecaves

### `canto1:tide_eye`

| Field | Value |
|---|---|
| Name (EN / VI) | Tide-Eye / Quái Mắt Triều |
| Kind | enemy |
| Region | Tidecaves (also the prologue) |
| Archetype | Aggressive (bites the weakest) |
| Ranks and size | 1 rank, 144 px (reared); 32×48 map |
| Silhouette | reared crawler, eye cluster, hooked mouth |
| Identity colours | `#182828` wet body; `#8FC7C4` eyes; `#385858` highlights |
| Signature | Many glowing eyes; always bites the weakest |
| Materials | Wet carapace `#182828`/`#284848` with `#385858` highlights, eyes `#8FC7C4`, hooked mouth `#AEAEA2`. |
| Poses | 1. idle (eyes blink out of sync)<br>2. move (scuttle)<br>3. attack: lunge and bite (lowest-HP target intent)<br>4. hit (eyes snap shut)<br>5. collapse (legs fold)<br>6. death (slumps flat, eyes go dark one by one) |
| Motion | Reared so the frame reaches 144 px; the bite is a fast 2-frame lunge. |
| Phases | Single phase |
| Map sprite | Low crawler with a cluster of glowing eyes; crawls out of wall cracks (prologue B06). |
| Placeholder | `enemy_combat.png`; map `enemy_map.png` |
| Reference | none: first crawler |
| Generation group | `sheet_tide_eye` (#329), generation 8 of 14 |
| Sources | CANTO_I_PLAN §2 (roster), §6.2; Lore Q88, XVIII §6 |

### `canto1:maddened_merfolk`

| Field | Value |
|---|---|
| Name (EN / VI) | Maddened Merfolk / Ngư Nhân Hóa Cuồng |
| Kind | enemy |
| Region | Tidecaves |
| Archetype | Ambusher |
| Ranks and size | 1 rank, 156 px; 32×48 map |
| Silhouette | lean figure, finned forearms, crystal-grown head |
| Identity colours | `#182828` skin; `#3FA9A0` the broken tide charm (merfolk faction colour, one area); `#9A6FB5` Blight crystals on one side of the head |
| Signature | A cracked tide charm at the neck and Blight crystals: sick, not savage (Q30) |
| Materials | Scaled skin `#182828`/`#284848`, fins `#385858`, charm `#3FA9A0`, crystals `#9A6FB5`. |
| Poses | 1. idle (twitching, one hand at the charm)<br>2. move (low crouch-run)<br>3. attack: a claw from low (ambush lunge)<br>4. hit (clutches its head)<br>5. collapse (drops to all fours)<br>6. death: NOT killed on screen; at 0 HP it crawls back into the water (D-48)<br>7. flee (Tidewarden phase 2: turns and runs off stage) |
| Motion | Never shown as a cheap kill (D-48). Twitch is a 1 px head offset every few frames. |
| Phases | Single phase; flees in the Tidewarden's phase 2 (M-06) |
| Map sprite | Lean crouched figure with a teal charm glint; lurks near water tiles. |
| Placeholder | `enemy_combat.png`; map `enemy_map.png` |
| Reference | none: first merfolk |
| Generation group | `sheet_maddened_merfolk` (#329), generation 9 of 14 |
| Sources | CANTO_I_PLAN §2 (roster), §6.2; Lore Q30, Q28, Q25; D-48 |

### `canto1:shellback`

| Field | Value |
|---|---|
| Name (EN / VI) | Shellback / Quái Lưng Ốc |
| Kind | enemy |
| Region | Tidecaves |
| Archetype | Defensive (Guards by withdrawing) |
| Ranks and size | 1 rank, 148 px; 32×48 map |
| Silhouette | spiral shell, low claws, eye stalks |
| Identity colours | `#4E4E42` shell; `#AEAEA2` shell ridges; `#8FC7C4` Dust seams in the shell |
| Signature | Retreats into its shell to Guard |
| Materials | Shell `#4E4E42`/`#5A5A4E` with ridges `#AEAEA2`, Dust seams `#8FC7C4`, claws `#727266`. |
| Poses | 1. idle (claws clack)<br>2. move (drags forward)<br>3. attack: a claw crush<br>4. guard: withdraws, the shell glows<br>5. hit (shell chips)<br>6. collapse (eye stalks droop)<br>7. death (the shell rolls over, empty) |
| Motion | Withdraw is a 2-frame squash into the shell; seams brighten while guarding. |
| Phases | Single phase |
| Map sprite | A big spiral shell on low claws; slow. |
| Placeholder | `enemy_combat.png`; map `enemy_map.png` |
| Reference | none: first shell creature |
| Generation group | `sheet_shellback` (#329), generation 10 of 14 |
| Sources | CANTO_I_PLAN §2 (roster), §6.2; Lore Q12, Q13 |

### `canto1:tide_caller`

| Field | Value |
|---|---|
| Name (EN / VI) | Tide-Caller / Kẻ Gọi Triều |
| Kind | enemy |
| Region | Tidecaves |
| Archetype | Manipulator (displacement) |
| Ranks and size | 1 rank, 152 px; 32×48 map |
| Silhouette | upright mollusc, conch throat, trailing fringe |
| Identity colours | `#284848` flesh; `#C6C6BA` conch; `#8FC7C4` water rings |
| Signature | Blows through the conch; rings of water shuffle ranks |
| Materials | Soft flesh `#284848`/`#385858`, conch `#C6C6BA`/`#AEAEA2`, fringe `#182828`. |
| Poses | 1. idle (fringe sways)<br>2. move (slides)<br>3. attack: conch blast with ring VFX (shuffle intent)<br>4. hit (conch cracks)<br>5. collapse (sags)<br>6. death (deflates into the fringe) |
| Motion | Ring VFX: concentric `#8FC7C4` rings, 3 frames, travelling along the ranks. |
| Phases | Single phase |
| Map sprite | Upright mollusc with a pale conch; sways in place. |
| Placeholder | `enemy_combat.png`; map `enemy_map.png` |
| Reference | `sheet_shellback`: shell and wet-flesh materials |
| Generation group | `sheet_tide_caller` (#329), generation 12 of 14 |
| Sources | CANTO_I_PLAN §2 (roster), §6.2; Lore Q14, Q87 |

### `canto1:dust_drowned_miner`

| Field | Value |
|---|---|
| Name (EN / VI) | Dust-Drowned Miner / Thợ Mỏ Chìm Bụi |
| Kind | enemy |
| Region | Tidecaves |
| Archetype | Stress attacker |
| Ranks and size | 1 rank, 152 px; 32×48 map |
| Silhouette | stooped digger, helmet lamp, pick |
| Identity colours | `#4E4E42` work clothes (Miners' Brotherhood colour); `#34352F` helmet; `#8FC7C4` Dust leaking from the mouth and lamp |
| Signature | Mouth always open, Dust drifting out; mutters in a voice that is not his |
| Materials | Work cloth `#4E4E42`/`#5A5A4E`, helmet `#34352F`, pick iron `#727266`, Dust motes `#8FC7C4`. |
| Poses | 1. idle (rocking, lips moving)<br>2. move (shuffling)<br>3. attack: pick strike (damage intent)<br>4. attack: Murmur (stress intent, VFX `#6F7FB8`)<br>5. hit (coughs Dust)<br>6. collapse (slumps)<br>7. death (sits down against the wall, lamp out) |
| Motion | Alive, not undead (Q14): no rot, no glowing eyes. Dust motes drift up from the mouth every frame. |
| Phases | Single phase |
| Map sprite | Stooped miner with a lit helmet lamp; the lamp lights its map tile. |
| Placeholder | `enemy_combat.png`; map `enemy_map.png` |
| Reference | `sheet_awakened` (#329): human scale and cloth rendering |
| Generation group | `sheet_dust_drowned_miner` (#329), generation 11 of 14 |
| Sources | CANTO_I_PLAN §2 (roster), §6.2; Lore Q14, Q16, Q64 |

### `canto1:tide_eye_matriarch`

| Field | Value |
|---|---|
| Name (EN / VI) | Tide-Eye Matriarch / Mẹ Mắt Triều |
| Kind | boss |
| Region | Tidecaves (boss 1) |
| Archetype | Boss controller |
| Ranks and size | 2 ranks, 196 px; 32×48 map marker |
| Silhouette | huge reared crawler, eye-covered dome, pool skirt |
| Identity colours | `#182828` body; `#8FC7C4` eyes; `#385858` wet highlights |
| Signature | A dome of eyes; a tide gauge carved on the pool wall behind her (0–3) |
| Materials | Carapace `#182828`/`#284848`, highlights `#385858`, eyes `#8FC7C4`, pool water `#232624`. |
| Poses | 1. idle (eyes ripple)<br>2. move: none (in the pool)<br>3. attack: Bite (lowest HP); Brood Call (summon)<br>4. submerge (sinks, only eyes showing; untargetable)<br>5. hit (eyes clench)<br>6. phase change: every eye blinks in sequence (intent "Wake All Eyes")<br>7. phase 2: Gaze (Stun the highest-stress hero)<br>8. death (sinks; eyes glow under the water and go out) |
| Motion | Each skill has six keys. The wake animation peaks at F04 and settles into the awakened body at F06. The tide gauge and sluice stone are arena objects. |
| Phases | Phase 1: gauge +1/round, submerge at 3. Phase 2 (≤ 50 % HP): gauge +2/round, Gaze |
| Map sprite | Boss marker only (fixed encounter). |
| Placeholder | `boss_combat.png`, phase 2 tint `#9A6FB5`; map: boss marker |
| Reference | `sheet_tide_eye`: same body plan and eyes, scaled to 2 ranks |
| Generation group | `sheet_tide_eye_matriarch` (#329), generation 13 of 14 |
| Sources | CANTO_I_PLAN §2 (roster), §6.2 (Matriarch card); Lore Q88, Q14 |

### `canto1:tidewarden`

| Field | Value |
|---|---|
| Name (EN / VI) | Tidewarden / Kẻ Giữ Triều |
| Kind | boss |
| Region | Tidecaves (boss 2, Canto I climax) |
| Archetype | Boss controller |
| Ranks and size | 2 ranks, 208 px; 32×48 map marker |
| Silhouette | shell-and-iron mound, crystal heart, dragging debris arms |
| Identity colours | `#232624` shell and rusted mining iron; `#AEAEA2` barnacle ridges; `#8FC7C4` the heart (Calm); Uneasy `#C9B26A`, Distressed `#B5483A`, Fraying `#6F7FB8` |
| Signature | A Dust-shard heart that changes colour with the party's highest stress tier |
| Materials | Shell and rusted iron `#232624`/`#363636`, barnacles `#AEAEA2`, heart `#8FC7C4` (four state colours), debris `#584838`. |
| Poses | 1. idle (debris arms drag, the heart pulses with the party's state)<br>2. move: none<br>3. attack: Undertow sweep; Crush; Murmur on all<br>4. guard (Calm state: closes over the heart)<br>5. hit (shell plates crack)<br>6. phase change: "Shudder", plates fall, the heart is exposed<br>7. phase 2 idle (heart exposed)<br>8. stilled / death (the heart fades to teal and stops pulsing) |
| Motion | Each skill has six keys, with the sweep and crush carried by the debris arms. Keep the heart's pulse and crimson accents on the effect layer. The body uses the correct shell or exposed-heart phase. |
| Phases | Phase 1 (shelled): behaviour follows the heart state. Phase 2 (≤ 50 % HP): heart exposed, state changes each round, merfolk flee. Stilling ends the fight |
| Map sprite | Boss marker only (fixed encounter). |
| Placeholder | `boss_combat.png`, phase 2 tint `#9A6FB5`; map: boss marker |
| Reference | `sheet_shellback` and `sheet_dust_drowned_miner`: shell plus mining iron |
| Generation group | `sheet_tidewarden` (#329), generation 14 of 14 |
| Sources | CANTO_I_PLAN §2 (roster), §6.2 (Tidewarden card); Lore Q14, Q15, Q30, Q90; M-01, M-06 |
