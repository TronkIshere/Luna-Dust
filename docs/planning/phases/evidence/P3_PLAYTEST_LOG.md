# Local playtest event log

Issue [#68](https://github.com/TronkIshere/Luna-Dust/issues/68).

The playtest checkbox on Boot is off by default. Opting in writes one local JSON Lines file under Godot's `user://playtest` folder. The game leaves sharing to the player. The log contains a random session identifier, stable game IDs, event kind and elapsed time. It accepts neither names typed by the player nor free-form text.

| G1 observation | Local event fields |
|---|---|
| Starts another expedition after a loss | `session`, `at_ms`, `expedition_started.run`, `expedition_outcome.outcome` |
| Recalls a character lost or nearly lost | `death.character`, `last_breath.character`, `response.recalled_character` |
| Hesitates at extraction | `extraction_prompted.decision`, `extraction_decided.elapsed_ms`, `extraction_decided.choice` |
| Unfair-death reports and traceability | `response.unfair_death`, `death.cause`, `death.telegraph`, `death.choice`, `retreat.kind` |
| Wants to continue | `response.wants_to_continue` |

The packaged slice records the session, expedition, Last Breath, death and outcome events. Phase 3 extraction and retreat and the P4 interview can use the same API when those features are available. A missing displayed cause or telegraph is recorded as `unreported`. The field format is in the [JSON Schema](P3_PLAYTEST_LOG_SCHEMA.json). The P4 protocol will assign thresholds and obtain the owner's separate approval of consent and data handling.

Local validation exercises write errors, invalid fields, simulated extraction and UI response values. Packaged validation with `python scripts/ci/validate_slice.py build/packages/<native-package> --check-playtest-log` compares the opt-in and default-off authority replays.
