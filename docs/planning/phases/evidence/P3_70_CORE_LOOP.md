# P3-INT-03 complete loop evidence (IP-2)

Issue [#70](https://github.com/TronkIshere/Luna-Dust/issues/70). Machine playthrough of the packaged Windows game: an opt-in Godot driver used the real Sanctuary, exploration and combat controls, and the bundled Java authority settled every expedition. These are machine runs, not sessions played by people.

`python scripts/ci/validate_core_loop.py build/packages/<package> --output build/<dir> [--render]` launches the exported game with developer Godot and Java removed from `PATH`. In one process it plays three consecutive expeditions from the same company, returns to the Sanctuary after each one and checks that the hub reflects the receipt. It then validates the local playtest log against the G1 schema and replays all three traces with the bundled verifier.

## Three consecutive expeditions

Seed 11 and a new local company of four founders.

| # | Party (rank order) | Driver policy | Ending | Deaths | Breaks | Accepted commands | Sanctuary afterwards |
|---|---|---|---|---|---|---|---|
| 1 | knight_1, rogue_2, barber_surgeon_3, dustreader_4 | Fight every encounter, take the extraction | Full extraction | — | 0 | 26 | Week 2, 24 Dust. Survivors return with stress 12/8/8/5. The driver hires a free Wayfarer (`knight_5`). |
| 2 | knight_5 alone | Hold every combat turn until the character falls | Party wipe | knight_5 | 0 | 16 | Week 3, 24 Dust. knight_5 leaves the roster and enters the memorial. Six burn records. Members at home recover 10 stress. The driver rests knight_1 (−10 Dust, benched for Week 3). |
| 3 | rogue_2, barber_surgeon_3, dustreader_4 | Linger in the dark entrance rooms until a break, then press on | Full extraction | — | 2 | 63 | Week 4, 38 Dust. rogue_2 returns Wrathful (97 stress) and barber_surgeon_3 Haunted (94). knight_1 is ready again. |

Totals: 1 permanent death, 2 Temperament breaks, 2 extractions and 1 wipe. After each return the driver checked the Week, the Dust balance, that the dead left the roster and that every survivor remained, the memorial count, and the company list and summary on screen. The [machine-readable recording](P3_70_CORE_LOOP.json) holds the per-expedition hub state, the three ordered command and event traces and their state hashes.

| Sanctuary after #1 | After #2 | After #3 |
|---|---|---|
| ![Week 2 Sanctuary](P3_70_CORE_LOOP/sanctuary-1.png) | ![Week 3 Sanctuary](P3_70_CORE_LOOP/sanctuary-2.png) | ![Week 4 Sanctuary](P3_70_CORE_LOOP/sanctuary-3.png) |

| Wipe result | Extraction result |
|---|---|
| ![Party lost](P3_70_CORE_LOOP/expedition-2-result.png) | ![Full extraction](P3_70_CORE_LOOP/expedition-3-result.png) |

## Loop log (G1 format)

The run wrote 14 rows to the local [playtest log](P3_70_CORE_LOOP/playtest-log.jsonl) in the [#68 format](P3_PLAYTEST_LOG.md): three `expedition_started` and `expedition_outcome` pairs, two extraction prompts and decisions with hesitation time, the Last Breath and the death with cause, telegraph and choice. The validator matched every row against the [schema](P3_PLAYTEST_LOG_SCHEMA.json), and logged outcomes and deaths against the settlement receipts. Opening the Expedition from Boot with the playtest box ticked starts the same log. `--p3-playtest-log=<dir>` starts it for scripted runs.

## Determinism and contracts

| Check | Result |
|---|---|
| Replay of the three loop traces with the packaged `rules.jar` | 3/3 state hashes reproduced (`a7ce4dc2…`, `8a66d9ae…`, `e9710278…`) |
| Headless and rendered loop runs | Identical state hashes. Rendering does not change outcomes. |
| `CoreLoopTest` (Java, in `validate_local.py`) | Three roster expeditions through the authority with deaths, breaks, extraction, hire, recovery, restart from the saved file and replay |
| Shared Java/Godot contract fixtures | New Sanctuary roster, recruit, rest and `party_ids` cases accepted, malformed cases rejected by both consumers |
| Headless simulator, 2 × 5,000 seeds on the integrated package | Both trace digests equal the [#69 baseline](P3_69_SIMULATION.json) (`a3f3032e…`, `3435acab…`) |
| Packaged regressions | 6 expeditions, 10 ranked fights and the P2 slice with playtest log parity. The P2 slice hashes are unchanged from #66. |

The 6 seeded expedition hashes differ from #66 because the driver now embarks the four founders from the Sanctuary. Their recruit seeds are fixed for the company rather than derived from the run seed. Fight counts, routes and endings are unchanged. The [v2 change note](../../../../contracts/wire/README.md#sanctuary-company-and-the-complete-loop-70) lists the additive contract.

## Limitations

- An expedition in progress is not saved. If the game closes mid-run, the party is available again on the next launch and the run is not settled.
- Supplies are the fixed prototype loadout and the shop offers nothing yet. Prep shows the party ranks only.
- Sanctuary service idempotency receipts are held in memory. A retry after a restart receives `stale_revision` and the client reloads the hub.
- Prototype numbers (rest 10 Dust for −50 stress, −10 stress per Week at home, two free Wayfarers per Week) are starting values for P4 tuning.
