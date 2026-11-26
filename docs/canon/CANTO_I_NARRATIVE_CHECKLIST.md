# Canto I Narrative Checklist

> - **Issue:** #109 `P6-NAR-02`. Checks the Canto I narrative data against the [planning page](CANTO_I_PLAN.md) (beats B01–B31) and the [production spec](../CANTO_I_PRODUCTION_SPEC.md).
> - **Status:** Run by Claude on 2026-11-26 under the owner's delegation (D-48, P6 plan §11). The text is a draft until the owner approves it in the batch review at #116 (D-32, D-45).
> - **Data:** `content/cantos/canto_01/narrative/` (format `luna-narrative-v1`). EN and VI strings: `game/i18n/canto1.en.json` and `canto1.vi.json` (`luna-strings-v1`, IDs `canto1:<area>.<name>`), shared with the item text of #289.
> - **IDs used by the triggers (#106):** `prologue_wake`, `prologue_puddle`, `prologue_sea`, `prologue_dialogue_a`…`_d`, `prologue_road`, `prologue_merchant`, `prologue_whisper`, `prologue_quarter`, `prologue_fire` and the readable `torn_page`. Flags use the `FLAG_*` names of `triggers.json`.
> - **Machine check:** `python scripts/ci/validate_narrative.py` (run by `validate_local.py`). It fails when a referenced ID or flag does not resolve (narrative files, and the dialogue, scene and readable references of other pack files), a string is missing in EN or VI, a table string is unused, or a planning-page beat has no narrative record.

## 1. Scope inventory

| Scope item (issue #109) | Files | Count | Planning estimate (§1 scope) |
|---|---|---|---|
| Prologue dialogue A–D, the merchant, the villagers | `dialogue_prologue.json` | 17 scenes, 89 lines and choices | about 45 prologue + 15 merchant lines |
| The journal (Lore XVII scenes 1–6 and Canto I entries) | `journal.json` | 12 entries | — |
| Sanctuary NPC lines (keepers, Julian, Alice, merchant) | `keepers.json`, `dialogue_sanctuary.json` | 64 keeper lines in 6 keepers; 6 scenes, 41 lines | 60 keeper, 25 Julian and Alice lines |
| Set pieces, ending and Canto II hook | `dialogue_regions.json` | 12 scenes, 51 lines | 40 set-piece + 20 ending lines |
| Boss lines | `boss_lines.json` | 4 bosses, 18 lines | 16 boss tells |
| Recruit barks by Temperament and stress tier | `barks.json` | 4 Temperaments × 5 tiers (calm, uneasy, distressed, fraying, breaking), 120 lines | about 120 |
| Region events | `events.json` | 4 events (name, board, town line) | 4 event types (§1 Live hooks) |
| Curios | `curios.json` | 10 (5 per region), each name, look, good and bad outcome | — |
| Readables | `readables.json` | 13 | about 12 |
| Loading-screen lore tips | `tips.json` | 16 | — |
| Quest steps and flags | `quests.json`, `flags.json` | 6 quests, 24 steps; 14 Canto flags (the prologue flags are `triggers.json`'s, #106) | — |
| Speakers | `speakers.json` | 18 | — |
| **Item lore** | — | excluded: #289 `P6-RL-03` | 26 item lore texts |

Total: 543 strings, each in EN and VI.

## 2. Beat checklist

Every beat of the planning page §3 has its text. "Records" are the IDs (without `canto1:`) that carry the beat.

| # | Text the beat needs | Records | Result |
|---|---|---|---|
| B01 | Waking on the cliff, cheerful then afraid (XVII 1–2) | `prologue_wake`, `journal_scene_1`, `journal_scene_2`, `quest_prologue` | ✅ |
| B02 | Taking the sword and plate | `prologue_gear` | ✅ |
| B03 | No shadow, teal points in the eyes; the journal opens | `prologue_puddle`, `journal_scene_2`, `tip_03` | ✅ |
| B04 | The Dust line on the sea, Aeloria, the empty vial, the cloak memory | `prologue_sea`, `journal_scene_3`, `tip_01`, `tip_02` | ✅ |
| B05 | Dialogue A: Julian, Alice, "another one", the waning-night light | `prologue_dialogue_a`, `journal_scene_4`, `tip_16` | ✅ |
| B06 | Julian's contract covers only Alice; battle 1 | `prologue_dialogue_a` (last lines) | ✅ |
| B07 | Dialogue B: food, the guild hall "for someone like you", Julian joins | `prologue_dialogue_b` | ✅ |
| B08 | Julian downed on turn 4, not dead | `prologue_julian_downed`, `tip_06` | ✅ |
| B09 | Dialogue C: the armour shard, touch or leave; torn page; Alice joins | `prologue_dialogue_c`, `torn_page` | ✅ |
| B10 | The Repeater shows its next strike | `prologue_corridor`, `tip_05` | ✅ |
| B11 | Temple badge "You know this mark"; Dialogue D; journal oath entry | `prologue_dialogue_d`, `journal_oath` | ✅ |
| B12 | Cart, beasts and tree, the prayer and price-list stone | `prologue_road`, `read_hill_stone`, `journal_scene_5` | ✅ |
| B13 | The merchant's credit and the whisper "Do you still remember me?" | `prologue_merchant`, `prologue_whisper`, `journal_scene_5`, `tip_04` | ✅ |
| B14 | The poor quarter: the child runs, the old woman grips her beads | `prologue_quarter`, `journal_scene_6` | ✅ |
| B15 | Blank sign, teal fire, guild naming, the closing line | `prologue_hall`, `prologue_fire`, `prologue_named`, `tip_15` | ✅ |
| B16 | First morning: the keepers arrive, first contract | `dlg_first_morning`, `dlg_keeper_*`, `read_contract_board`, `quest_debt` | ✅ |
| B17 | Ruins exp. 1: old script, first Lamp-Keeper sighting, first camp; barks begin | `dlg_ruins_entry`, `dlg_first_camp`, `read_ruins_inscription`, `barks_*`, `curio_*` (ruins), `quest_ruins` | ✅ |
| B18 | Settlement: the debt paid or not, memorial, recovery contract | `dlg_merchant_settle`, `read_memorial_wall`, keeper sets `fallen`, `memorial`, `recovery`, `debt_*`, `quest_recovery` | ✅ |
| B19 | Lamp-Keepers dim the light; the lord whose cloak never darkened | `dlg_lamp_keepers`, `read_lamp_plaque`, `tip_07`, `tip_08` | ✅ |
| B20 | Root-Mother | `dlg_ossuary_well`, `boss_root_mother`, `journal_root_mother` | ✅ |
| B21 | The Moonwatch temple; Dustreaders feel the shards listen | `dlg_moonwatch_temple`, `read_moon_dial`, `curio_faded_mural`, `tip_09` | ✅ |
| B22 | Moonwatch Beast; the carving looking up; the shard dims | `boss_moonwatch_beast`, `dlg_moonwatch_after`, `read_moonwatch_carving`, `journal_moonwatch` | ✅ |
| B23 | Sanctuary turn: Julian at the inn, Alice "from below", prices up, "fish-folk are killing divers" | `dlg_julian_inn`, `dlg_alice_chapel`, `dlg_town_talk`, keeper sets `after_ruins`, `price_up`, `read_chapel_notice` | ✅ |
| B24 | Tidecaves exp. 1: patterned claw marks and tide carvings | `dlg_tidecaves_entry`, `read_tide_carving`, `event_spring_tide`, `curio_*` (tidecaves) | ✅ |
| B25 | Maddened Merfolk sick with Blight; miners muttering shift calls | `dlg_tidecaves_deep`, `read_shift_tally`, `tip_12` | ✅ |
| B26 | Tide-Eye Matriarch at high tide | `dlg_tide_pool`, `boss_tide_eye_matriarch`, `journal_matriarch` | ✅ |
| B27 | The Dust carried upward; the party is under Z0 | `dlg_grotto_approach`, `FLAG_GROTTO_REACHED` | ✅ |
| B28 | Tidewarden: fear-coloured heart, merfolk flee, stilling | `boss_tidewarden` (incl. `calm`, `stilled`), `journal_tidewarden`, `FLAG_TIDEWARDEN_STILLED` | ✅ |
| B29 | The niche shaped like a body, the order's mark, "the Dust came to them", the whisper again | `dlg_ending`, `read_niche_mark`, `journal_niche`, `FLAG_NICHE_FOUND` | ✅ |
| B30 | Epilogue: the marks read "stay out", Ines does not ask, sign, fire, memorial | `dlg_epilogue`, keeper sets `epilogue`, `FLAG_CANTO_COMPLETE` | ✅ |
| B31 | "They were …", Julian on the Church taking carvings, fade on the shards | `dlg_hook`, `read_defaced_carving`, `read_chapel_notice` | ✅ |

## 3. Self-review against the spec checklist

| # | Check | Result | Note |
|---|---|---|---|
| 1 | D-42: every string in EN and VI, EN the default; "Luna Dust" never translated | ✅ | `validate_narrative.py` (parity, title rule shared with `validate_strings.py`). |
| 2 | Canon kept: Dialogues A–D and the merchant (XVIII §4, §8) | ✅ | VI is the owner's text; EN is a translation. Choices change words, never events (Q54). |
| 3 | Canon kept: the journal (XVII scenes 1–6) | ✅ | VI is read from the Lore Bible, with three typo fixes (§4). |
| 4 | E-1: the knight is Julian, the priestess Alice; not recruitable | ✅ | They introduce themselves in Dialogue B (an addition, §4). |
| 5 | E-2, D-38: the Awakened fights only in the prologue and leads on the map afterwards | ✅ | After B15 the Awakened only observes; party lines use `spk_party` or `spk_dustreader`. |
| 6 | E-3: Sanctuary and story NPCs never die | ✅ | Julian is "down, not dead" (B08). Recruits die (memorial, recovery lines). |
| 7 | E-4, D-39: recovery within one hour, then the gear burns | ✅ | Pell's `recovery` set and `quest_recovery`. |
| 8 | E-5, D-40: dust infection is Blight | ✅ | "Blight" / "Nhiễm Bụi", as in `ui.status.blight`. |
| 9 | E-9: no other game named | ✅ | Searched EN and VI. |
| 10 | E-12, D-47: dialogue expressions only *steady, strained, afraid, dying, surprised, doubtful*, for the Awakened, Julian, Alice and the merchant | ✅ | Enum checked by the validator. |
| 11 | Q30: the merfolk are never savage | ✅ | Sick, not angry (B25); their marks are warnings (B24, B30); the town's belief is shown as wrong. |
| 12 | Q58: keepers do not remember the player | ✅ | Each keeper has a "have we met?" line. |
| 13 | Q14: the dead do not return; Dust-Drowned Miners are alive | ✅ | `tip_12`. |
| 14 | Mystery ledger: M-01 and M-02 partly answered, M-06 partly answered; M-07…M-10 only seeded | ✅ | The ending says the Dust came to them; nothing says what the Dust *is*, who the voice is, or names the lord. |
| 15 | Envelope D-37: only the prologue, the Sanctuary, the Ruins and the Tidecaves | ✅ | — |
| 16 | Item lore left to #289 | ✅ | No `item.*` strings; ITM_010 (torn page) is a readable (D-48). |
| 17 | Text boxes fit Vietnamese at +35 % (spec §4.4) | Not checked here | Box sizes belong to the dialogue UI (#300, #113). 11 of 543 VI strings are more than 1.35 × their EN length. |

## 4. Additions and changes for the owner's review at #116

- **Dialogue B:** the Awakened asks their names; Alice: "Alice. And he is Julian."; Julian: "I can say my own name." (canon gives no names, E-1 does).
- **Dialogue C:** a line for choice 1 ("The shard is warm under my fingers…"); canon only scripts choice 2.
- **Dialogue D:** the Awakened's line on the badge, "You're not coming?" and Julian's "My contract ends at these walls."
- **Merchant (Z3):** a second credit choice, and three merchant lines ("Your page was open…", "One vial now, one vial owed…", "Something wrong, knight?").
- **Battle 2:** two Julian lines when downed and after.
- **XVII typo fixes in VI:** "bàng hội" → "bang hội", "nuội tiếc" → "nuối tiếc", "nhín thở" → "nín thở".
- **Everything else** (keepers, Sanctuary scenes, set pieces, ending, hook, barks, bosses, readables, tips, events, curios, journal entries after scene 6) is drafted from the planning page under D-48.
- **The defaced carving** reads "They were…" / "Họ đã…", left open for Canto II (M-07).
