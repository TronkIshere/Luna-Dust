# P12.4.10 load, balance and rollout checks

Record for [#521](https://github.com/TronkIshere/Luna-Dust/issues/521), measured on 2026-12-27. All players here are simulated. Nothing on this page is a playtest.

**Still open:** the two trips played by a team member. Tests with new players are in [#531](https://github.com/TronkIshere/Luna-Dust/issues/531). Outbreaks stay off in release until then.

## Load

One laptop runs the service, PostgreSQL 18.7 and the players: 16 logical CPUs, 15.8 GB RAM, Windows 11, Docker with 9.7 GB, service heap 512 MB. The delay is the round trip. Every level except 0 ms also loses 2% of packets each way. [How the test works](../../../tools/load/README.md).

Targets at 150 ms: 95% of commands within 500 ms, 95% of region updates within 2 s.

| Scenario | Players | Time | Network | Commands < 500 ms | Region < 2 s | Partner seen < 2 s | Errors | Sign-ins after a drop |
| --- | ---: | ---: | --- | ---: | ---: | ---: | ---: | ---: |
| `pairs` | 100 | 15 min | 0 ms | 100% | 99.09% | 100% | 0 | 190 |
| `pairs` | 100 | 15 min | 50 ms | 99.82% | 99.39% | 99.99% | 0 | 192 |
| `pairs` | 100 | 15 min | **150 ms** | **96.16%** | **99.53%** | 99.97% | 0 | 205 |
| `pairs` | 100 | 15 min | 300 ms | 95.18% | 97.91% | 99.61% | 0 | 203 |
| `mixed` | 100 | 15 min | 0 ms | 99.99% | 99.71% | 100% | 0 | 188 |
| `mixed` | 100 | 15 min | 50 ms | 99.87% | 99.47% | 99.98% | 0 | 192 |
| `mixed` | 100 | 15 min | **150 ms** | **96.18%** | **99.05%** | 99.98% | 0 | 197 |
| `mixed` | 100 | 15 min | 300 ms | 94.61% | 97.66% | 99.57% | 0 | 206 |
| `raid`, parties of 7 and 8 | 100 | 2 min | 0 ms | 100% | 100% | 100% | 0 | 17 |
| `raid`, parties of 7 and 8 | 100 | 2 min | **150 ms** | **96.88%** | **99.29%** | 99.90% | 0 | 24 |

- The four `pairs` rows are one unbroken 60-minute run with 655 settlements. The four `mixed` rows are another, with 721.
- An earlier `mixed` run was stopped after 13 minutes, with 0 errors, because the machine ran out of memory. It is not counted.
- No raid expedition finished within its run.
- After each finished run the ledger, settlements, gold and event logs had no fault. The service restarted, and every open co-op run looked the same as before: 97 views after `pairs`, 58 after `mixed`, 100 after `raid`.
- During the two long runs the service averaged at most 43% of one CPU. The slow commands are those whose packet was lost and sent again.

**Drill.** With all four regions in outbreak, the Ossuary Well alone was switched off, at faster than normal play speed. Before the switch 277 of 277 Well commands ran under outbreak rules, after it 0 of 301. The other three regions kept theirs (657 of 657). All 12 account trips begun in the Well before the switch ended normally. The service was not restarted.

## Faults found and fixed

- **The service stopped answering during an outbreak.** The region status asked for a second database connection while it held one. About ten such requests at once used up the pool, and calls failed after 30 seconds. It came with #519 and needs outbreak effects, which are off by default.
- **A party of two could not start the boss fight** once one player was down to a single hero. The same held for three players with one hero each.
- **The boss ignored the difficulty tier**, so the higher tiers were the safer ones. See below.

## Balance

The owner's new casualty targets are 10, 20, 45 and 65% for Easy, Medium, Hard and Hell (set by @mingbugsman under the owner's delegation). They replace 15, 40, 65 and 80%.

From layout 14 on, boss HP is 100, 110, 120 and 130% by tier. Fights placed in a room have one to three foes, depending on dungeon and tier. A patrol met on the way stays one foe. The Well and Riptide bosses hit softer on Easy. Runs recorded earlier keep their foes: 384 layout 13 runs gave byte-identical results before and after the change. The values are in `DungeonTier`, not in content data, because each change needs a new layout version.

Share of solo expeditions with at least one death, as direct route / explore first. 250 runs per cell, crew levels 3, 5, 8 and 10.

| Dungeon | Easy, 10% | Medium, 20% | Hard, 45% | Hell, 65% |
| --- | ---: | ---: | ---: | ---: |
| Ossuary Well | 8 / 16 | 17 / 24 | 34 / 50 | 54 / 70 |
| Moonwatch Temple | 0 / 0 | 22 / 22 | 44 / 44 | 68 / 68 |
| Riptide Caverns | 9 / 14 | 21 / 25 | 42 / 44 | 64 / 64 |
| Tidewarden's Grotto | 0 / 1 | 6 / 23 | 27 / 55 | 47 / 71 |
| Same, during an outbreak: lowest to highest | 0 to 12 | 10 to 38 | 34 to 61 | 52 to 79 |

Co-op, 60 runs per cell, direct route, no outbreak:

| Dungeon | Players | Easy | Medium | Hard | Hell |
| --- | ---: | ---: | ---: | ---: | ---: |
| Ossuary Well | 2 | 2 | 2 | 20 | 42 |
| Ossuary Well | 4 | 2 | 5 | 30 | 53 |
| Moonwatch Temple | 2 | 0 | 8 | 37 | 60 |
| Moonwatch Temple | 4 | 0 | 22 | 48 | 72 |
| Riptide Caverns | 2 | 0 | 3 | 28 | 45 |
| Riptide Caverns | 4 | 15 | 17 | 33 | 67 |
| Tidewarden's Grotto | 2 | 0 | 2 | 15 | 32 |
| Tidewarden's Grotto | 4 | 3 | 2 | 15 | 40 |

The 32 combinations of dungeon, tier and solo or co-op all ran to an end. To repeat: `OssuaryDungeonTest <root> outbreak 250` and `CoopOssuaryTest <root> outbreak 60`.

Limits:

- The simulator attacks and uses bandages. It never heals with a skill and never leaves early, so a good player should lose fewer heroes.
- On Hell, 10 to 57% of solo expeditions lost the whole party, most of them when exploring the Grotto.
- Easy stays near 0% in Moonwatch and the Grotto. Their bosses spend most turns preparing, and reaching 10% took about 80% more HP.
- An outbreak puts many cells over the target, by up to 18 points. It must be tuned again before outbreaks are switched on.

## Validation

All 13 steps of `validate_local.py` passed on commit `5f87751d`, run in two parts because of the memory limit. Hosted CI was not used.

On 2027-01-02 the nine default scenarios of `web-game/tools/e2e-online.mjs` passed against a local service with the same server code: two browsers, reconnects, a lost reply, two fights at once, trade, town services and friends.
