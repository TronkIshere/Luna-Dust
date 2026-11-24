# P3-INT-02 expedition integration evidence

The exported Windows game launched the bundled Java runtime with developer Godot and Java removed from `PATH`. The packaged Godot driver used the live room, interaction and ranked combat controls. The five seeded runs visited different generated routes, won both encounters, completed the objective and extracted. Each full run reached a curio with 16 occupied slots, received the retryable `pack_full` response, discarded one item and took the curio loot. The sixth run used Desperate Retreat.

| Seed | Ending | Fights won | Room moves | Accepted commands | Events | State hash prefix |
|---|---|---:|---:|---:|---:|---|
| 11 | Full extraction | 2 | 9 | 27 | 79 | `405942d2` |
| 29 | Full extraction | 2 | 9 | 26 | 78 | `6f3e2867` |
| 47 | Full extraction | 2 | 7 | 23 | 58 | `84dbde76` |
| 65 | Full extraction | 2 | 8 | 24 | 72 | `c42fb14a` |
| 83 | Full extraction | 2 | 8 | 24 | 72 | `719e61c7` |
| 11 | Desperate Retreat | 0 | 0 | 2 | 6 | `a65d0447` |

The [six recordings](P3_63_EXPEDITION_REPLAYS.json) preserve ordered commands, ordered events and full ending hashes. The bundled Java verifier reproduced every recording and rejected a negative control with reordered events. These are machine playthroughs from the packaged game.

Reproduce on the Windows development machine with `python scripts/ci/validate_local.py`, `python scripts/ci/package_local.py --output build/packages/p3-63-windows` and `python scripts/ci/validate_expedition.py build/packages/p3-63-windows --output build/p3-63-packaged --render`. Linux export also passes local validation. Runtime evidence in this report is from Windows.
