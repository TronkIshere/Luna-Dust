# P6 QA-02 machine playthrough measurement

## Test plan

Run eight independent first-playthrough machine sessions on the verified Windows Canto I export, using fresh profiles and new accounts on one disposable staging database. Use the authored movement speed, a 180 words/min reading model and the deterministic seed 11 for repeatability. Time the entire solo New Game to ending process in seconds. Deliberate fast-forward in automated combat and direct route knowledge are measurement limitations. These runs model an automated first pass and cannot estimate human exploration or learning time.

Pass the completion threshold if at least six of eight reach the complete ending sequence on their first attempt. Keep every observed first-attempt time and outcome. Compute the median of completed playthroughs and explain the difference from the one-hour planning target.

Each machine account then takes the already-supported hosted expedition QA route with the live World Director configuration. That gives the identical cohort real server-derived events for existing P6-QA-01 metrics. Report the online smoke separately from the solo chapter timings because the offline authority does not publish online telemetry. Check eight distinct account IDs and counts from the existing named queries. No offline event is inserted into the database.

Retain per-session client logs and the cohort JSON. Link the production IP-4b evidence for the actual Canto Ruins risk preview. Human playtesting remains at #306 before G2.

## Results · 2026-11-28 ICT

- **8/8 machine sessions** reached the complete ending on their first attempt and had five durable local full-extraction receipts. The acceptance threshold is 6/8.
- Median duration among the completed sessions was **13 min 27.207 s** (807.207 s). The scripted player knows the route and selects actions directly. Combat presentation is fast-forwarded, which explains part of the gap to the one-hour estimate. Real player pacing and completion remain unmeasured until [#306](https://github.com/TronkIshere/Luna-Dust/issues/306).
- The World Director set the Ruins decay to 5 on isolated staging. All eight machine accounts saw the modifier in the authenticated preview, spent 5 light on the next hosted move and produced a real outcome. [Two-client Canto UI evidence](P6_INT02_PACK.md).

| Machine session | Solo elapsed seconds | First solo result | Online light decay | Online telemetry probe outcome |
|---|---:|---|---:|---|
| M01 | 806.817 | Ending | 5 | desperate_retreat |
| M02 | 807.184 | Ending | 5 | desperate_retreat |
| M03 | 807.258 | Ending | 5 | desperate_retreat |
| M04 | 807.190 | Ending | 5 | desperate_retreat |
| M05 | 807.379 | Ending | 5 | desperate_retreat |
| M06 | 807.320 | Ending | 5 | desperate_retreat |
| M07 | 806.821 | Ending | 5 | desperate_retreat |
| M08 | 807.225 | Ending | 5 | desperate_retreat |

## Harness correction

The first batch reached real guild naming and saved the first Ruins settlement, then all eight reached the test driver's 90-second total story watchdog at about 489 seconds. Those aborted runs are retained in the raw cohort evidence. The QA driver now resets its inactivity watchdog when dialogue, guild naming or an authority revision progresses. The corrected batch used eight new profiles and unchanged gameplay. A separate accelerated diagnostic verified the driver correction and is excluded from all timings.

## P6-QA-01 query results

The same eight accounts produced eight online starts and outcomes through the existing hosted authority. The online leg deliberately ends with a retreat after proving the live modifier. Its extraction and economy metrics describe that test, while the table above describes the chapter's offline playthrough and ending. The P6-QA-01 queries and event names are unchanged.

| Metric | Result |
|---|---|
| `active_players` | `8` |
| `expeditions` | `8` |
| `extraction_rate` | `0.0000` |
| `wipe_rate` | `0.0000` |
| `character_death_rate` | `0.0000` |
| `expedition_length_seconds` | `0.024` |
| `class_usage` | `barber_surgeon=0.2500,dustreader=0.2500,knight=0.2500,rogue=0.2500` |
| `break_frequency` | `0.0000` |
| `return_after_death_rate` | `empty` |
| `dust_emitted` | `0` |
| `dust_burned` | `0` |
| `net_supply_change` | `0` |
| `median_balance` | `empty` |
| `sink_mix` | `empty` |

[Raw cohort results and database queries](P6_PLAYTHROUGH_MACHINE.json) · [Chapter integration recording](P6_INT01_INTEGRATION.md) · [IP-4b staging evidence](P6_INT02_PACK.md).

Reproduce with `python scripts/ci/validate_canto_playthrough.py <verified packaged Windows export> --output <new build directory>`. This uses the Godot Windows export and its matching bundled Java runtime under Java 25, with isolated PostgreSQL 18.7 staging.
