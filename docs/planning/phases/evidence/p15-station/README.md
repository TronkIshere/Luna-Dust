# P15 #445: timed Ossuary stations and the title confirm cue

## What is shown
`src/play/station.ts` ports the station prompt and button of `exploration_hud.gd` (`_update_station`, `_update_live_station`). The rules give how long until a station opens (`remaining_ms`) and how long a live window stays open (`window_ms`). The page counts these down from the moment it draws the view, every 250 ms. The interact button is held until the station opens.
- Timed steps (review layout 5): `Start`, then `<step>   mm:ss`, then `Finish station`.
- Live stations (review layouts 7–12): a wait prompt for each mechanism, then `Reach the mark and act (n/total, s)`. When the window closes the prompt says the window was missed and the button becomes `Try again`. Button labels follow `station_target` (relay, resonator or station).
- A station without its own input sends `supply_id: "ossuary_operation"`, as Godot does.
- `t()` now fills the Godot `%02d` format, so the timer reads `01:05`.
- The title menu plays `ui/u02-confirm.wav`, as `runtime_boot.gd _choose` does. The combat HUD's hover, cancel and error cues play in ranked mode only in Godot, so they belong to ONLINE #449.

## Evidence
- `station-check.json` (`node tools/station-check.mjs`): the TeaVM rules bundle runs on layouts 5 and 7 under a controlled clock. At each probe, the cue's enabled or disabled verdict is compared with whether the rules accept the command, including a missed window. 20 of 20 probes agree. A refused command keeps the revision unchanged.
- `e2e-play-station.json`: in the browser on `?seed=11&layout=5`, Start is enabled; after it, a `mm:ss` countdown runs and `Finish station` is disabled; the countdown advances.
- `unit-tests.txt`: 40 tests pass.
- Regression: e2e-play passes 10/10, e2e-local 12/12, e2e all pass, and e2e-campaign passes.

## Scope
The shipped direct route has no stations, because they only exist on the review layouts 5–12. That is why the checks use `?layout`.
