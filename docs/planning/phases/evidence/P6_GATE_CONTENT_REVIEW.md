# P6 content inventory and creative review

Hunny-17 (AI-assisted technical audit), 2026-11-28 ICT. The inventory follows the approved D-37 envelope in the [Canto I production spec](../../../CANTO_I_PRODUCTION_SPEC.md). Owner review and creative sign-off are pending under [P6 §11](../P6_CANTO_I_PRODUCTION.md#11-owner-delegation-for-the-unattended-run-2026-11-26).

## Content inventory

| Check | Technical finding | Evidence |
|---|---|---|
| Five classes and their skills | PASS. Knight (6), Rogue (6), Barber Surgeon (7), Dustreader (6), Priestess (6). | [Class data](../../../../content/cantos/canto_01/classes.json), [class simulation](P6_105_CLASS_SIMULATION.md) |
| 8–10 enemies | PASS. Ten regular enemies: Repeater, Dust-Root, Lamp-Keeper, Crystal Sentinel, Ossuary Hound, Tide-Eye, Maddened Merfolk, Shellback, Tide-Caller and Dust-Drowned Miner. | [Enemy and boss data](../../../../content/cantos/canto_01/enemies.json) |
| Four bosses | PASS. Root-Mother, Moonwatch Beast, Tide-Eye Matriarch and Tidewarden. | [Boss simulations](P6_288_BOSS_SIMULATION.md), [integrated run](P6_INT01_INTEGRATION.md#solo) |
| 20–25 first-stage items | PASS. 24 first-stage items plus the rusted sword and holed plate used in the prologue, for 26 total, as recorded in D-56. | [Item data](../../../../content/cantos/canto_01/items.json), [#289 handoff](../../issue-context/ISSUE-0289.md#m-execution-and-handoff-state) |
| Named NPCs | PASS. The roster and integrated dialogue include Julian, Alice, Corwin, Marta, Ines, Odo and Pell. The speaker table has 18 entries. | [Speaker data](../../../../content/cantos/canto_01/narrative/speakers.json), [narrative inventory](../../../canon/CANTO_I_NARRATIVE_CHECKLIST.md#1-scope-inventory) |
| EN and VI dialogue | PASS. 35 authored dialogue groups (17 prologue, 12 regional and 6 Sanctuary). The narrative checker found zero errors across 369 IDs and 634 strings, and the EN/VI parity check passed. | [EN table](../../../../game/i18n/canto1.en.json), [VI table](../../../../game/i18n/canto1.vi.json), [#115 validation](../../issue-context/ISSUE-0115.md#m-execution-and-handoff-state), [runtime B01–B31 review](P6_INT01_INTEGRATION.md#integrated-narrative-checklist) |

## Batched Owner review

| Group | Material to review | Decision |
|---|---|---|
| Music and ambience | The [audio inventory](../../../AUDIO_LIST.md) and [licence credits](../../../../game/assets/audio/canto1/library/ATTRIBUTION.md) cover music and ambience for safe scenes, both regions, light and tide states, combat, bosses and ending. The [mix report](P6_AUD01_MIX.md) and [44-second capture](P6_AUD01_MIX.wav) document the exported runtime. | Pending |
| Sound effects and delivery cuts | The [technical delivery review](../../../../game/assets/audio/canto1/DELIVERY_QA.md) covers the 82 procedural rows and the preserved source recordings. Review the UI, exploration, combat, skill, enemy and special cues along with the three spoken cuts and substitutions in the [delivery disposition](../../../AUDIO_LIST.md#delivery-disposition-for-p6). | Pending |
| Canon, dialogue and story | The [canonical plan](../../../canon/CANTO_I_PLAN.md), [story checklist](../../../canon/CANTO_I_NARRATIVE_CHECKLIST.md) and [solo recording](P6_INT01_SOLO.mp4) cover the revised prologue, Sanctuary, both regions and the ending. The delegated Owner accepted B01–B31 for #113 AC3. The current integrated checklist supersedes the earlier battle references in the draft narrative checklist. [#113 delegated acceptance](https://github.com/TronkIshere/Luna-Dust/pull/376#issuecomment-7232438939). | Pending |
| Ancillary EN/VI text | Review the journal, keeper lines, errands, events, curios, readables, tips, boss tells and recruit barks listed in the [narrative inventory](../../../canon/CANTO_I_NARRATIVE_CHECKLIST.md#1-scope-inventory), plus [item lore and readable text](../../issue-context/ISSUE-0289.md#m-execution-and-handoff-state). | Pending |

P6 placeholder art received the functional checks required by D-50, with [slice](P6_ART00_slice.png), [rooms](P6_ART01_room_ruins_a.png), [characters](P6_ART02_characters_main.png), [portraits](P6_ART05_portraits_main.png), [title and UI](P6_ART07_ui_kit_states.png) and [VI glyphs](P6_LOC01_glyphs.png) on record. Creative review of those assets is outside this gate.

## Phase exit evidence

| Exit criterion | Result | Evidence |
|---|---|---|
| Start-to-finish playthrough | Eight fresh-account machine runs reached the ending, with five durable extractions each. Median 807.207 s (13:27.207) on the authored route at the planned 180 wpm. The ≈1-hour target remains for Owner disposition under P6 §11. Human first-time playtesting is owed at [#306](https://github.com/TronkIshere/Luna-Dust/issues/306) before G2. | [Playthrough report](P6_PLAYTHROUGH.md), [raw timings and telemetry](P6_PLAYTHROUGH_MACHINE.json) |
| IP-4b pack activation and migration | PASS. A production Canto v1 save survived a cold staging upgrade to the compatible v2 manifest. Missing or stale client declarations were refused and matching clients embarked. Both accounts retained the live expedition and settled. | [IP-4b results](P6_INT02_PACK.md), [#114 handoff](../../issue-context/ISSUE-0114.md#m-execution-and-handoff-state) |
| World Director activation without a client update | PASS. The same exported clients displayed a live change to Ruins risk, embarked and completed an expedition under the pinned modifier. The eight machines also exercised it through isolated staging and ran the #112 SQL queries. | [IP-4b results](P6_INT02_PACK.md), [QA-01 query results](P6_PLAYTHROUGH.md#p6-qa-01-query-results) |
| Creative leads sign off content complete | Pending. Record the actual reviewer's role, decision and comment covering the groups above. | [#116](https://github.com/TronkIshere/Luna-Dust/issues/116) |
| Milestone closure | Checked 2026-11-28 ICT. #116 is the gate issue. The remaining technical issue, #115, was accepted before the gate review. | [P6 milestone](https://github.com/TronkIshere/Luna-Dust/milestone/7) |
