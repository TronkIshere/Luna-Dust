# P12.4.5 What the tide leaves behind

[#516](https://github.com/TronkIshere/Luna-Dust/issues/516) follows the Canto I plan, beats B23–B26. The five conversations before Riptide Caverns are now optional. Follow either channel to the pool, defeat the Matriarch, finish the objective and extract.

## What players can piece together

At the fish market, a fourth nail has been driven above three missing divers' tags. A villager blames the merfolk. At the Low Lantern, Julian draws three strokes twice in spilled beer. At the chapel, cold candle wax glows where it touches stone.

At the cave entrance, the same strokes cut into the rock hold a scrap of line. Both passages meet at g1. There a diver's knot holds together a merfolk charm with three grooves on each half. At the pool, the marks below the surface open their eyes. Leave the author of the marks and the direction of the warning unresolved.

Source text and room assignments live in game/assets/maps/canto_traces.json. Original conversations and boss introductions use the Canto I language tables. Town encounters are accessed from the town screen. No new interiors are required.

## Presentation rules

- Low, moderate and high risk describe the authored approach to the boss. A live encounter or boss gate is required for the certain label. A cleared gate must not show it. The bypass hint follows the server's avoid action.
- Changed passages, new danger in the same room and entry into the lowest light band trigger written and audible warnings. Reading sends no command. Existing formation votes start shared combat.
- The browser records seen scenes on the device per online account, with a separate local campaign history. Replay through the exploration journal or town field notes. Desktop keeps notes for the running game and offers replay in the room bar. Notes cannot award currency or advance the story.

## Regression checks

- Run the web campaign driver for all five settlements and compare their gameplay events with the existing baseline.
- Run the online driver with well-canto and cave-traces against an isolated local service using co-op seed 1. Both players use muted audio. One can skip and replay Root-Mother while another still reads. Reading at a1 must allow a companion to reach g1.
- Run the Godot tests canto_traces_test.gd and exploration_room_test.gd. Check both clues, a passage shift without an audio player, all four sightings, independent skip and replay.
