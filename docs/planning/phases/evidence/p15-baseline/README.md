# P15 parity baseline: Godot reference captures and replays

Reference output of the Godot client at commit `c43fa439` for the [P15 source inventory](../../P15_SOURCE_INVENTORY.md) (#434). The browser port is compared against these files.

## Build

| Item | Value |
|---|---|
| Commit | `c43fa439` |
| Engine | Godot 4.7.2 stable `ed1daf0bf`, export templates 4.7.2 |
| Validation | `python scripts/ci/validate_local.py --godot-only`: every Godot test passed, Windows and Linux exports produced |
| Package | `python scripts/ci/package_local.py --output build/packages/p15-baseline/windows`: spawn, readiness and health PASS; median Java spawn and readiness 748 ms |
| Runtime content hash | `55f1bd4ab4bb30ffee0065291f03a62025ed298ac4c6d7b77c22df608923c5e0` |
| `rules.jar` SHA-256 | `8afa6ca3bc1abbe6a1cf62d8afd0cec59dffcbe812c62eee2d2d88f342acbce8` |
| `luna-dust.pck` SHA-256 | `27ec0eed4f5fb30e435169a8e0ff38c5683f11dbaaa313b242c89a129ec31b73` |

All runs used a scratch `APPDATA` folder, so the machine's own `user://settings.cfg` did not change the results (see the onboarding finding in the inventory §10). Set `PYTHONIOENCODING=utf-8` on Windows; the validator otherwise stops while printing a test's Unicode output.

## Front end (root of this folder)

`godot --path game --script res://tests/capture_screens.gd -- <this folder>` (renderer required) → `capture_screens: PASS`.

`title_en.png`, `title_vi.png`, `consent_en.png`, `settings_display_en.png`, `settings_display_vi.png`, `settings_controls_vi.png`, `settings_accessibility_vi.png`, `pause_leave_vi.png`, `loading_tidecaves_en.png`, `credits_vi.png`. Run from the editor, Continue and New Game are disabled because no bundled runtime sits beside the editor binary; in the package they are enabled.

## Canto I campaign ([`campaign/`](campaign/))

`cd scripts/ci && python validate_canto_campaign.py ../../build/packages/p15-baseline/windows --output ../../build/p15-baseline/campaign --render --guild-server http://127.0.0.1:8080` (local staging for guild naming).

Result: `CANTO CAMPAIGN PASS 15 triggers, safe overworld, Ruins survey settled, 4 extracted boss contracts, Sanctuary epilogue`, ending dialogues in order. `campaign.jsonl` holds the five settled contract traces (Ruins, Ruins Well, Moonwatch Beast, Tide-Eye Matriarch, Tidewarden), all `full_extraction` on layout version 4. Twelve of the 50 captures are kept here: the golden Z0/Z4/Z5 views, guild naming, a Ruins room, the four boss fights, the Tide gauge close-up and the Tidewarden aftermath.

## Seeded expeditions ([`expedition/`](expedition/))

`cd scripts/ci && python validate_expedition.py ../../build/packages/p15-baseline/windows --output ../../build/p15-baseline/expedition --render`.

| Case | Ending | Fights | State hash (replay match) |
|---|---|---|---|
| seed-11 | full_extraction | 2 | `7aa7c100eb45da02ccdc53e5939ddbacbf731274aea8fee6fa2d826e29d0665d` |
| seed-29 | full_extraction | 2 | `606534a45b5fc67078afee725501cdba756f343f35258f2f6209cdacc7373634` |
| seed-47 | full_extraction | 2 | `c78f840b487c91216fc8dca32f0fe97b74bf3a11d80f245a5d2876f630d293eb` |
| seed-65 | full_extraction | 2 | `d3bad1dd4ad6ea7d6fb3c40308c24d6cc3b6799e37838462b1af800098f489da` |
| seed-83 | full_extraction | 2 | `b43b7831fc2cf9e335e5103885090a2580eeec4f1126ffc9788577cc6119ef3f` |
| desperate-retreat | desperate_retreat | 0 | `e9edb9c3feab57552378726c4d55f970486443bbfdcb767b05189cacd4f83b3a` |

Each folder has `trace.json` (commands, events, state hash) and `replay.log` from `rules.jar --expedition-replay`. Seed 11 also has `exploration.png`, `combat.png` and `result.png`. The script's final check failed with "Expected different generated main routes": all five seeds take the same eight moves at this commit. Every case passed and replayed; see the inventory §10.
