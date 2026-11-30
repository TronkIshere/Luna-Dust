# P11 Dungeon Redesign and Expedition Pacing

[P11 milestone](https://github.com/TronkIshere/Luna-Dust/milestone/13) · [Implementation issue #402](https://github.com/TronkIshere/Luna-Dust/issues/402) · [Human playtest gate #403](https://github.com/TronkIshere/Luna-Dust/issues/403)

Ossuary Well is the reference for human pacing. The same difficulty and map-generation rules apply to the four major boss expeditions. Story surveys and other routes retain their own progression rules.

## Routes and known operation budgets

| Expedition | Mandatory route and objective | Camps and extraction | Operations |
|---|---|---|---:|
| Ossuary Well | Entry operations → hub → both wing seals → lower locks → Root-Mother → evidence. The wings can be cleared in either order. | Camps provide early exits. The complete exit leads through the flooded foyer and the counterweight stair. | 62 min |
| Moonwatch Temple | Forecourt → observatory → chain level → oculus → Moonwatch Beast → carving rubbing. | The Low Roof and Winch Nook camps provide early exits. The main exit uses the observatory stair. | 66 min |
| Riptide Caverns | Entrance → high ledge or lower channel → pressure lock → Tide-Eye Matriarch → shell specimen. Both routes carry the same operation budget. | One camp before the split and one before the arena. The return channel and shore lift complete extraction. | 65 min |
| Tidewarden’s Grotto | Descent → three moorings in any order → inner barrier → Tidewarden → rift shard. | Dry Stair and Soundless Recess provide early exits. The flooded return and rescue winch complete extraction. | 66 min |

Required work time is enforced by the expedition rules and checked with a simulated clock. Travel, combat, retries and optional exploration add time. Room geometry, station sites and socket positions are recorded in the [game map data](../../../game/assets/maps). Route graphs and gated transitions are recorded in the [expedition runtime](../../../server/runtime/src/main/java/lunadust/runtime).

## Difficulty and resumption

- Easy uses the authored provided chart. Medium and Hard share a persistent cycle of 4,096 distinct floor layouts per dungeon, keyed to a solo account or co-op pair. The layout stays fixed for that expedition and the party records its chart manually.
- Hell changes passage availability every two minutes. It keeps the occupied room’s floor in place and applies the current generation epoch when the party enters a new room. A party in an annex keeps its return to the entrance it used. The backend pins and replays the layout choice and shared state.
- Regular enemies stay down in Easy and Medium. In Hard and Hell, a cleared patrol can return after four minutes. Early extraction secures eligible loot according to the existing extraction rules.

## Resource placement handoff

| Expedition | Shallow annex | Intermediate reserve | Post-boss reserve |
|---|---|---|---|
| Ossuary Well | Hollow Statue Room (P1) | Flooded Oil Store and Winchworkers’ Niche (P2–P3) | Evidence Vault (B2) and Rising-Water Passage (X1) |
| Moonwatch Temple | Watchman's Oil Store (P1) | Engraving Store and Roofless Balcony (P2–P3) | Upturned Carving Hall (V1) and Slanting Shadow Passage (R1) |
| Riptide Caverns | Keeper's Oil Store (P1) | Abandoned Provision Cache and Shell Collector's Alcove (P2–P3) | Broken Shell Bed (V1) and Return Channel (R1) |
| Tidewarden’s Grotto | Lantern Supply Cache (P1) | Watch Crew's Provisions, Abandoned Rigging Shelf and Mooring Keeper's Chest (P2–P4) | The Rift Custody (V1) and Flooded Service Walk (R1) |

Resource placement uses room IDs as anchors across variants. The prerequisite for a node in a generated room is a reachable dry tile with a valid return route. The material catalogue and gathering rules belong to P12.

## Human acceptance

[Issue #403](https://github.com/TronkIshere/Luna-Dust/issues/403) tracks full human solo and co-op runs and their recorded active time against the 60–75 minute target. Use a common candidate build, report required work, combat and travel separately where possible, and record out-of-game interruptions independently. Session timing runs from entry to full extraction with evidence. Automated timing and an early exit are separate evidence.

Use the same Windows candidate throughout. For co-op, connect both clients to the same [local staging service](../../DEVELOPMENT_ENVIRONMENT.md#47-backend-service-and-local-staging) and enter the expedition as a two-player party. Use the normal campaign clock. Record build ID, difficulty, party size, elapsed time and interruptions with each result.

The technical checks cover generated geometry, collision, gate reachability, shared co-op state, replay and the Windows build. The human pacing gate remains open.
