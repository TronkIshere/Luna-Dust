# Prologue Z0–Z5 and Sanctuary: design walkthrough (#106)

Design walkthrough and self-review for [#106](https://github.com/TronkIshere/Luna-Dust/issues/106) `P6-LD-01`. The owner's creative review is batched at #116 (P6 plan §11). Sources: Lore Bible XVIII §2, §3, §8–§10 and §12 ([LORE_BIBLE_CANTO_I.md](../canon/LORE_BIBLE_CANTO_I.md)), beats B01–B16 ([CANTO_I_PLAN.md](../canon/CANTO_I_PLAN.md) §3), [CANTO_I_PRODUCTION_SPEC.md](../CANTO_I_PRODUCTION_SPEC.md) §1, D-37, D-52 and D-53. Where the Lore Bible and the issue differ, the issue wins: the prologue is per player up to Z2, not Z1.

## 1. What is built

| Part | Where |
|---|---|
| 8 zone maps (rows of tiles, kit, size, instance, safe flag, light band, spawn, exits with flag gates, props with state, damage overlays, named anchors, trigger areas) | `content/cantos/canto_01/maps/<zone>.json` |
| Tile legend (one character per tile, mapped to kit frame names) | `content/cantos/canto_01/maps/legend.json` |
| T01–T15, the flags, the three prologue fights and the pickups | `content/cantos/canto_01/triggers.json` |
| Zone builder: a TileSet from the kit sheet JSON, props and overlays, `Marker2D` anchors, walk, area and exit queries | `game/src/exploration/canto_map.gd` (`CantoMap`) |
| Trigger runner: fires each trigger once, in order | `game/src/exploration/prologue_triggers.gd` (`PrologueTriggers`) |
| Sanctuary scene (Z4 street with its anchors) | `game/scenes/sanctuary.tscn` |
| Tile size, kit TileSet, prop and overlay frames | `PlaceholderArt.tile_size / kit_cell / kit_tiles / prop_texture / overlay_texture` |
| Test and captures | `game/tests/canto_maps_test.gd`, `game/tests/capture_canto_maps.gd`, [captures](../planning/phases/evidence/P6_LD01_MAPS/) |

Every map position is a cell times `PlaceholderArt.tile_size(kit)`, which reads the kit sheet JSON (32 px today). If #326 changes the density, nothing else changes (D-52). Tiles and props keep the default material, so the #328 Light2D lights them. No light is drawn in code; each map only records its light band and the Lore light note (D-53).

## 2. Route

In the captures, yellow squares are anchors, blue boxes are trigger areas, and exits are green (open at the start) or red (gated by a flag).

| Zone | Size | Kit | Instance | What the player does | Exit gates |
|---|---|---|---|---|---|
| [Z0 cliff outcrop](../planning/phases/evidence/P6_LD01_MAPS/P6_LD01_z0_cliff_outcrop.png) | 20×14 | cliff | player | Wakes at `wake` (T01), picks up the sword at `sword` (T02), looks into the tide pool at `puddle` (T03), walks south to the cliff edge `sea_edge` (T04). | East to Z1a: `FLAG_GEAR` and `FLAG_SEA_SEEN` |
| [Z1a ruin court](../planning/phases/evidence/P6_LD01_MAPS/P6_LD01_z1a_ruin_court.png) | 24×18 | ruins | player | Enters the `court` (T05, dialogue A). The Tide-Eye comes out of the cracked wall (`wall_crack`), battle 1 at `battle_1` (T06). After the win (T07), Julian joins. The broken rosary lies at `broken_rosary`. A fall wakes the player at `embers`. | North to Z1b: `FLAG_B1_DONE` |
| [Z1b fallen shrine](../planning/phases/evidence/P6_LD01_MAPS/P6_LD01_z1b_fallen_shrine.png) | 16×14 | ruins | player | Enters the `shrine`; the Dust-Root on corpses (root bed) starts battle 2 (T08). After the win, the armour shard on the fallen altar, dialogue C and Alice joins (T09). A bandage is in the broken chest; the torn page is a readable. The trapdoor shows its open state once `FLAG_SHARD` is set. | East (the carved hatch) to Z1c: `FLAG_SHARD` |
| [Z1c collapsed corridor](../planning/phases/evidence/P6_LD01_MAPS/P6_LD01_z1c_collapsed_corridor.png) | 30×10 | ruins | player | Enters the `corridor`: battle 3, Repeater and Tide-Eye (T10). After the win, the temple badge from the soldier's corpse, dialogue D, the guests stay behind (T11). | East to Z2: `FLAG_B3_DONE` |
| [Z2 hill road](../planning/phases/evidence/P6_LD01_MAPS/P6_LD01_z2_hill_road.png) | 40×16 | cliff | player | Walks the `road` (T12): the overturned cart, the beasts and the tree (root bed and bones), the carved stone. Three Dust shards (`shard_1`–`shard_3`). No combat. | — |
| [Z3 hill foot](../planning/phases/evidence/P6_LD01_MAPS/P6_LD01_z3_hill_foot.png) | 20×14 | cliff | shared | Talks to the dust merchant at his stall between two lantern posts (T13): full vial and debt note on credit. The solo and shared worlds join here. | — |
| [Z4 poor quarter](../planning/phases/evidence/P6_LD01_MAPS/P6_LD01_z4_poor_quarter.png) | 30×20 | sanctuary | shared, safe | Walks the `street` (T14): the old woman and the child. This is the Sanctuary street (§3). | South gate to the hunt: `FLAG_GUILD_NAMED` |
| [Z5 guild hall](../planning/phases/evidence/P6_LD01_MAPS/P6_LD01_z5_guild_hall.png) | 12×8 | sanctuary | shared, safe | Lights the fireplace with the vial (T15): the fireplace switches to its teal-fire frame, then the guild-naming form opens. The confirmed name sets `FLAG_GUILD_NAMED` and ends the prologue. | — |

## 3. Triggers T01–T15

A trigger fires once, only after the trigger before it (`after`), when an event `{on, zone, target}` matches it. The runner never fires a trigger early or twice. The test sends T15's and T07's events first and nothing fires, then sends every event twice in story order and checks that the 15 triggers fire in order, once each.

| ID | Zone | On | Target | Sets | Opens (exit) | Guidance |
|---|---|---|---|---|---|---|
| `t01_wake` | Z0 | start | — | FLAG_WOKE | — | G1 |
| `t02_sword` | Z0 | interact | `sword` | FLAG_GEAR | — | G2, G3 |
| `t03_puddle` | Z0 | interact | `puddle` | FLAG_JOURNAL | — | G4 |
| `t04_sea_edge` | Z0 | enter | `sea_edge` | FLAG_SEA_SEEN | Z0 east | G5 |
| `t05_court` | Z1a | enter | `court` | — | — | G6 |
| `t06_crack` | Z1a | dialogue_end | dialogue A | FLAG_MET_PAIR | — | G7–G9 |
| `t07_first_win` | Z1a | battle_won | battle 1 | FLAG_B1_DONE | Z1a north | G10 |
| `t08_shrine` | Z1b | enter | `shrine` | — | — | G11, G12 |
| `t09_shard` | Z1b | battle_won | battle 2 | FLAG_B2_DONE, FLAG_SHARD | Z1b hatch | — |
| `t10_corridor` | Z1c | enter | `corridor` | — | — | G13, G14 |
| `t11_parting` | Z1c | battle_won | battle 3 | FLAG_B3_DONE | Z1c east | — |
| `t12_road` | Z2 | enter | `road` | — | — | G15 |
| `t13_merchant` | Z3 | interact | `dust_merchant` | FLAG_MERCHANT | — | G16 |
| `t14_quarter` | Z4 | enter | `street` | — | — | — |
| `t15_fire` | Z5 | interact | `fireplace` | FLAG_FIRE_LIT | — | G17, G18 |

Each trigger also lists its actions: scene, dialogue, battle, item grants, guest join or leave, and which UI to open. The caller runs them. Item grants and the guild name are server outcomes. The three fights have no loss: a fall wakes the party at the Z1a embers with their gear (Lore XVIII §10), and there is no retreat in the tutorial (§5).

## 4. The Sanctuary

The Sanctuary is the Z4 street plus the Z5 guild hall (D-37). Both are `"safe": true` and shared. No encounter is placed in them, and no trigger in them starts a fight. The test checks both.

| Service | Anchor | Placement (Z4 unless noted) |
|---|---|---|
| Guild hall anchor | Z5 `guild_anchor`, `fireplace` | In front of the hall fireplace; you wake here once it is lit (Lore XVIII §9). |
| Guild hall entrance | `guild_hall_door`, `guild_sign` | The east end of the street, under the guild sign (blank, then named). |
| Recruiter (Corwin) | `corwin` | At the recruiting table beside the hall door: he is the door-warden. |
| Merchant (Odo, chandler) | `odo` | In front of his stall in the north-east row, with barrels and crates. |
| Recovery A (Marta, Low Lantern inn) | `marta` | At the inn door, north-west, under the hanging lamp and the inn sign. |
| Recovery B (Sister Ines, Patched Chapel) | `sister_ines` | At the chapel door, north centre. |
| Memorial | `memorial` | The three memorial stones beside the chapel door. |
| Trade spot | `trade_spot`, `square` | The well square in the middle of the street, with the trade counter. |
| Bounty board (Pell) | `bounty_board`, `pell` | The notice board at the hunt gate. Contracts and recovery contracts are posted where players leave. |
| Hunt-area entry | `hunt_gate`, area `hunt_boundary`, exit `south` | See below. |

**The hunt-area entry is readable.** The town wall closes the whole south side except one opening (the test checks that the gate is the only opening in that row). Two lantern posts frame the gate, two tiles on each side. Pell's board stands at the gate, so the last thing a player sees before leaving is the contract they are leaving for. The `hunt_boundary` area covers the two rows just inside the gate. #113 can show the risk preview and the Embark confirmation when a player enters it (GDD §9: Embark is irreversible). The gate stays closed until the guild is named, so a new player cannot leave before finishing the prologue. Other players' avatars (#307) walk the same street. The street is open, so the gate can be seen from the guild-hall door and from the well square.

## 5. Self-review against the spec

| # | Check | Result | Evidence |
|---|---|---|---|
| 1 | Zone sizes are those of Lore XVIII §2 | ✅ | test: 8 zones, each at its Lore size |
| 2 | Exits as in Lore XVIII §2 (Z0→Z1a east; Z1a→Z1b north; Z1b→Z1c east through the hatch; Z1c→Z2; Z2→Z3; Z3→Z4; Z4→Z5 at the end of the street), each linking back | ✅ | test: every exit links back |
| 3 | Fight positions: battle 1 in Z1a, 2 in Z1b, 3 in Z1c, with the Lore XVIII §6 line-ups | ✅ | `triggers.json` encounters; test: placed in unsafe zones, roster IDs |
| 4 | T01–T15 fire once, in order (AC 1) | ✅ | `canto_maps_test.gd` |
| 5 | Lore XVIII §12 flags set by the right triggers; gates open on them; the hatch needs the shard; the fire needs the vial (T15 comes after T13) | ✅ | test output lists each flag and the exit it opens |
| 6 | Per-player instance for Z0–Z2, shared from Z3 (issue scope, D-37) | ✅ | test: instance per zone |
| 7 | Every anchor, area and exit can be reached from the zone's spawn | ✅ | test: 4-way flood fill over walkable cells, with props blocking |
| 8 | Sanctuary has every service in the issue scope and is safe (AC 2) | ✅ | §4; test |
| 9 | The hunt entry is readable: one gate, lantern posts, the board at the gate, a boundary area, closed until the guild is named (AC 2) | ✅ | §4; [Z4 capture](../planning/phases/evidence/P6_LD01_MAPS/P6_LD01_z4_poor_quarter.png); test |
| 10 | Props from the #107 kit by name and state; sign and fireplace change state on flags | ✅ | test: the fireplace frame changes on FLAG_FIRE_LIT |
| 11 | Tile size from the sheet JSON only, default materials, no light in code (D-52, D-53) | ✅ | `PlaceholderArt.tile_size`; test |
| 12 | Lore XVIII §2 light per zone recorded for the lighting work | ✅ | each map's `light` band and `note` |
| 13 | No story text written (P6-NAR-02) | ✅ | only dialogue and scene IDs are referenced |
| 14 | New player finishes Z0–Z5 in 12–15 minutes | Not verified | needs real players (#115) |

## 6. Proposals made here (owner review at #116)

- `FLAG_JOURNAL` (T03) and `FLAG_SEA_SEEN` (T04) are new flags. The Z0 exit needs both `FLAG_GEAR` (Lore §12) and `FLAG_SEA_SEEN`, because Lore T04 is what opens the path to Z1.
- T15 fires when the player uses the fireplace (G17), not when they enter the hall. The Lore T15 "enter the hall" is the camera beat on the blank sign, which #113 plays on entry.
- The triggers form a strict chain, so the puddle (T03) must be seen before the sea edge counts. Every Lore guidance step stays mandatory.
- Z3 uses the cliff kit: the hill foot is still outside the town. Z5 uses the kit's plank floor.
- The hunt gate stays closed until `FLAG_GUILD_NAMED`.
- Sanctuary keeper placement as in §4. Pell's board at the gate makes the board the hunt entry.

## 7. Cross-references to check

- #105: `canto1:awakened`, `canto1:julian`, `canto1:alice` (encounter parties and guest join or leave).
- #288: `canto1:tide_eye`, `canto1:dust_root`, `canto1:repeater`. The battle 3 Tide-Eye has the 25 % Bleed bite (Lore XVIII §6). Julian is downed on turn 4 of battle 2 (scripted).
- #289: `canto1:rusted_sword`, `holed_plate`, `empty_vial`, `hard_bread`, `murky_water`, `clean_bandage`, `remembering_armour_shard`, `temple_badge`, `full_dust_vial`, `debt_note`, `dust_shard`, `dust_root_seed`, `broken_rosary`.
- #109: scene and dialogue IDs `canto1:prologue_wake`, `prologue_puddle`, `prologue_sea`, `prologue_dialogue_a`…`_d`, `prologue_road`, `prologue_merchant`, `prologue_whisper`, `prologue_quarter`, `prologue_fire`, and the readable `canto1:torn_page`.
