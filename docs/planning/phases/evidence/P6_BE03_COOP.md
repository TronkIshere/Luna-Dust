# Two-client co-op verification (#309)

[Recording](P6_BE03_COOP.mp4) shows two exported Windows clients using the normal Sanctuary party controls against separate local staging. The host is on the left. The fixture pins generated layout seed 417 with staging test endpoints. The captured frame sequences run side by side at five frames per second. SHA-256 `185a7dc9f2f52ef41fe5f99088ec85be209d22902a1c05b151dd81b24844cf96`, 27.8 seconds, 139 frames.

| Step | Host | Guest |
|---|---|---|
| Embark | Two selected Wayfarers join expedition 1. | Two selected Wayfarers join the same expedition. |
| First joint fight | Encounter 1, four allied slots. | Same encounter and deadline, independent command ownership. |
| Split | Encounter 2, two characters in Sealed Watch. | Encounter 3, two characters in Bone Watch. Guest retreats to the fork. |
| Regroup | Joins encounter 4 in Bone Watch. | Joins the later four-character encounter. |
| Extract | Full extraction, 12 LD and the one Watch Relic collected from the shared Curio. | Full extraction, 12 LD. Own inventory contains no Watch Relic. |

PostgreSQL matched both client settlements and inventories. The run produced two company effects, two released rosters, 24 LD across both accounts, and zero ledger discrepancies. The staged solo wipe test records the two lost Wayfarers only for the owner and leaves the other company available in the same co-op expedition.

`HostedCoopExpeditionTest` checks frozen actors, command ownership, expiry at the exact deadline, fresh 30-second decisions, duplicate expiry and cold replay of the same deadline and both views. `CoopApiTest` exercises the real REST routes and PostgreSQL, including duplicate requests, capacity at ready, refusing late reinforcement, settlement, v2 Sanctuary history, and one- and three-survivor follow-up encounters. It also verifies both accounts attempting the same Curio and delivery to the eligible companion when the acting account's pack is full. `TradeApiTest` verifies the existing contract against the common journal and locks.

```sh
python scripts/ci/validate_coop_pair.py build/godot/windows --output build/coop-evidence --record
```
