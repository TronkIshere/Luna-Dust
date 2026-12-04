# P15 PLAY-01 evidence: expedition and combat presentation

Evidence for the first part of [#445](https://github.com/TronkIshere/Luna-Dust/issues/445): the expedition surface in [`web-game/src/play/`](../../../../../web-game/src/play/) ([CONVENTIONS.md §7](../../../../../web-game/CONVENTIONS.md#7-play-presentation)). Run on 2026-12-05 on Windows 11 with Chrome 158 and Node 26, against the built client (`dist/`) and the TeaVM rules bundle of #444.

## Commands

```sh
python scripts/ci/validate_local.py --web-only   # typecheck, lint, format, 29 unit tests, rules build, export, build, golden replays: PASS
cd web-game
node tools/e2e-play.mjs --out results            # e2e-play.json, play-*.png: 9/9 PASS
node tools/e2e-local.mjs --out results           # the #444 suite on the new surface: 12/12 PASS
```

## Method

`tools/e2e-play.mjs` opens the client with `?seed=N` (the fixture's test seed), starts the fixture's run from the Sanctuary, then makes every recorded command with the buttons a player uses: the acting member, the pack slot, the skill or item, then the target. Every second reply is cut short with Skip; the others play out. For each case it checks that:

- the events the page showed, read from its journal in order, equal the fixture trace's `events` (the Godot baseline in `p15-baseline/expedition/<case>/trace.json`) and the events the same bundle returns in Node for the same commands;
- every command raised the revision by exactly 1, so presentation and skips never send a command;
- the ending and gold on the result screen, and the Sanctuary afterwards (settled count, Dust, each roster member with status, whether a new run can start), equal the Node reference.

The fixture traces carry state hashes, which `rules-check` (#444) reproduces with the same bundle. Equal commands and equal event streams tie these browser runs to them.

## Results

| Case | Seed | Commands | Events shown | Equals fixture | Ending | Gold | Deaths / burns | Survivors | Sanctuary after |
|---|---|---|---|---|---|---|---|---|---|
| seed-11 | 11 | 39 | 157 | yes | full_extraction | 116 | 0 / 0 | 4 | settled 1, 4 of 4 ready, new run available |
| seed-29 | 29 | 53 | 239 | yes | full_extraction | 116 | 0 / 0 | 4 | settled 1, 4 of 4 ready, new run available |
| seed-47 | 47 | 53 | 253 | yes | full_extraction | 116 | 0 / 0 | 4 | settled 1, 4 of 4 ready, new run available |
| seed-65 | 65 | 56 | 268 | yes | full_extraction | 116 | 0 / 0 | 4 | settled 1, 4 of 4 ready, new run available |
| seed-83 | 83 | 46 | 202 | yes | full_extraction | 116 | 0 / 0 | 4 | settled 1, 4 of 4 ready, new run available |
| desperate-retreat | 11 | 2 | 6 | yes | desperate_retreat | 0 | 0 / 0 | 4 | settled 1, 4 of 4 ready, new run available |
| defeat | 11 | 52 | 280 | n/a | party_wipe | 0 | 4 / 11 | 0 | settled 1, 0 of 0 ready, new run unavailable |

`defeat` follows the seed-11 fixture to the first fight, then only passes until the party is lost: 52 commands, as in the Node reference. It shows the state after failure. The result screen lists the memorials and burned gear, the Sanctuary shows the roster with each member's status, and whether a new run can start follows from it. After this wipe the roster is empty, so no new run can start, as in the Java reference. Hiring recruits belongs to the Sanctuary screens of #450.

| Check | Result |
|---|---|
| `reload-mid-turn` | A reload in the first fight, before command 7. The page came back at revision 7 in `combat` mode with the same 8 legal choices and sent nothing by itself. The rest of the seed-11 run still matched the fixture event for event. |
| `hidden-tab` | A reply took 886 ms to present in a visible tab and 91 ms in a hidden one. All 16 events were shown in both cases. |

## Files

| File | Content |
|---|---|
| [`e2e-play.json`](e2e-play.json) | The 9 scenarios with their checks, settlements and Sanctuary state |
| [`unit-tests.txt`](unit-tests.txt) | Vitest: 29 tests, including timeline order, fast-forward and skip, stress tiers, names, journal and result text |
| `play-seed-11-*.png` | Exploration, combat and the result of the seed-11 run |
| `play-defeat-result.png`, `play-desperate-retreat-result.png` | The result after a party wipe and after a Desperate Retreat |

## Not covered by this PR

#445 stays open for the Canto I story campaign (zones, triggers, dialogue, contracts and the Tidewarden ending), the Phaser scenes with character, enemy and boss art, audio and transitions, and the timed Ossuary station mechanics. This PR offers the stations as a plain action without the timing display.
