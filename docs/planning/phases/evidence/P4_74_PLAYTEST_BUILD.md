# P4 playtest build (P4-QA-01)

Issue [#74](https://github.com/TronkIshere/Luna-Dust/issues/74). Built on master after [#235](https://github.com/TronkIshere/Luna-Dust/issues/235), which added difficulty tiers, experience and level-based willingness, and the [#231](https://github.com/TronkIshere/Luna-Dust/issues/231) death-cause fix. Packages: Windows `build/packages/p4-74-windows` and Linux `build/packages/p4-74-linux` (packaged in WSL2 Ubuntu 24.04), `rules.jar` SHA-256 `3d44e35055dcda0f…`.

> **Superseded build.** Sections 1–4 describe the first build, `p4-74-playtest`. The #75 machine sessions found two defects in it. [§7](#7-second-build-p4-74-playtest-2-and--3-239-240) describes the fixed and retuned builds. The developer sessions play `p4-74-playtest-3`.

**Who played.** Every check below is a machine run, under the [owner direction](https://github.com/TronkIshere/Luna-Dust/issues/73#issuecomment-7140713783) for P4. No person played this build for this report.

## 1. Tuning from simulator results

The [P3 validation](P3_LOOP_VALIDATION.md#3-simulator-bands-gdd-11) found 1-round fights, 0 % deaths and no first death within 10 expeditions. The cause was two weak encounters, each with a single enemy. The tuning changes content data only (`content/core/expedition.json`):

| Change | Before | After |
|---|---|---|
| Base `watch_post` | Watchman | Watchman, Drummer |
| Base `bone_watch` | Shade | Warden, Shade |
| Easy | (no tiers) | Enemy level 1, damage +3 |
| Medium | — | Level 1, damage +5, adds a Shade to `watch_post` and a Watchman to `bone_watch` |
| Hard | — | Level 5, damage +6, same additions |
| Hell | — | Level 8, damage +7, same additions |

Authored enemy statistics in `ranked_encounters.json` are unchanged, so the 23 ranked-combat goldens still hold. The tier damage bonus is applied at Embark. Each formation stays within 4 ranks with no repeated type.

**Simulator policies** (`tools/sim/README.md`):
- The novice agent plays the lowest tier that no party member refuses, and never buys recovery.
- The competent agent plays one tier above that, for faster experience. It rests its most stressed member (stress ≥ 60) once a Week when Dust allows.

Raw results: [simulator-bands.json](P4_74_BUILD/simulator-bands.json).

| Run | Agent | Tier played | Extraction | Wipe | Deaths per character-expedition | Median rounds | First death in expedition 3–8 |
|---|---|---|---:|---:|---:|---:|---|
| 2,000 single | novice / competent | Easy | 100 / 100 % | 0 / 0 % | 0 / 0 % | 3 / 3 | — |
| 2,000 single | novice / competent | Medium | 100 / 100 % | 0 / 0 % | 0.62 / 0.01 % | 4 / 4 | — |
| 2,000 single | novice / competent | Hard | 100 / 100 % | 0 / 0 % | 4.08 / 0.84 % | 5 / 6 | — |
| 2,000 single | novice / competent | Hell | 99.95 / 100 % | 0.05 / 0 % | 10.05 / 4.46 % | 6 / 6 | — |
| 500 companies × 10 | novice | Easy (all) | 98.5 % | 1.5 % | 7.68 % | 3 | 86.8 % (4 companies without a death) |
| 500 companies × 10 | competent | Medium (all) | 99.88 % | 0.12 % | 1.16 % | 4 | 16.2 % (336 companies without a death) |

Against GDD §11:

| Band | Target | Result | Status |
|---|---|---|---|
| Extraction | ≥ 75 % | ≥ 98.5 % on every tier and policy | Within |
| Party wipe | ≤ 3 % | ≤ 1.5 % | Within |
| Median rounds, standard fight | 3–4 | Easy 3, Medium 4. Hard 5–6 and Hell 6 are above the band by design. | Within for the tiers new players take |
| Deaths per character-expedition | ≈ 3 % | Campaign: novice 7.68 %, competent 1.16 %, mean 4.4 % | **Deviation:** the spread is wide |
| First permanent death | Usually expedition 3–8 | Novice 86.8 %. Competent 16.2 %, and 67 % of its companies have no death in 10 expeditions. | **Deviation** for the competent agent |

**Reading the results.**
- **Novice deaths come from stress, not combat.** A fresh party never dies on Easy in a single expedition. The novice's campaign deaths come from stress carried between expeditions with no recovery bought (Collapse, then Last Breath).
- **Death risk is now a player choice.** The competent agent rests stressed members and plays Medium, and stays far below the band. Harder tiers raise deaths steeply: Hard 0.8–4 %, Hell 4–10 %.
- **What this needs.** G1 sessions should observe whether developers find the tiers' risk readable. Thresholds are revisited with human data in [#76](https://github.com/TronkIshere/Luna-Dust/issues/76), and no further number changes are made mid-test (P4 plan §2).

## 2. UX and onboarding

- **First-run onboarding.** `OnboardingPanel` shows six skippable pages on the first Sanctuary visit of a new company. It covers the Sanctuary, difficulty and experience, preparation, light and hunger, fights and intents, and extraction versus retreat. It is remembered in `user://onboarding.cfg`. It lives inside the Sanctuary screen, so it never covers exploration or combat. A corrupt file shows it again rather than failing. Test: `onboarding_panel_test.gd`.

  ![Onboarding on the Sanctuary](P4_74_BUILD/onboarding.png)

- **Sanctuary rows.** Rows wrap instead of running off the panel. They show level, experience, stress, status and the tiers each member goes on.

  ![Sanctuary with tiers](P4_74_BUILD/sanctuary-tiers.png)

- **Exploration log.** Deaths outside combat now name their cause (#231).

## 3. Stability

| Check | Platform | Result |
|---|---|---|
| `validate_local.py` (Java rules and replays, contract fixtures in Java and Godot, Godot tests and exports) | Windows | 5/5 |
| Packaged core loop: 3 consecutive expeditions, Sanctuary checks, replays, G1 log | Windows (rendered) and Linux (WSL, headless) | PASS / PASS |
| 2-hour machine soak, `validate_core_loop.py --session-minutes 120 --pace-ms 1500` | Windows | PASS (§3.1) |

### 3.1 Two-hour soak

`validate_core_loop.py` played one company without a restart for 121 minutes, at a 1.5 s decision pace. It passed.

| Measure | Result |
|---|---|
| Expeditions | 112 consecutive, Weeks 1–113 |
| Endings | 65 full extraction, 22 Desperate Retreat, 25 party wipe |
| Deaths / breaks | 59 / 65; the company kept recruiting and refilled the party |
| Replays | 112 of 112 traces replayed to the same digest |
| G1 log | 608 rows, one session, schema-valid |
| Crashes, script errors | 0 (`game.log` has no error, exception or leak line) |
| Pace drift | Mean 63.5 s per expedition in the first quarter and 66.9 s in the last (+5 %). Longest expedition 132 s. No slowdown trend. |
| Trace coverage (M5m, `g1_metrics.py` from #75) | 50 of 59 deaths (84.7 %) trace to a telegraph, a hunger death or a declined extraction |

Machine decisions take 1.5 s, so M4 (hesitation) cannot pass for a machine. M3 passes. The human metrics stay pending (protocol §5.1). The raw output stays in `build/p4-74-soak` and is not committed.

**Crash and defect triage.**
- **Fixed before the soak:** a full-screen onboarding overlay stayed on top during exploration and blocked the automated session.
- **Known crashes:** none.
- **Open bugs:** none labelled `bug` on GitHub.

## 4. Distribution

The build is published as a GitHub pre-release on the private repository. Only repository collaborators can download it. See §4.1.

### 4.1 Release

[`p4-74-playtest`](https://github.com/TronkIshere/Luna-Dust/releases/tag/p4-74-playtest) is a pre-release, tagged at the build commit 5a380cc.

| Asset | Size | SHA-256 |
|---|---:|---|
| `luna-dust-p4-74-windows.zip` | 55.2 MiB | `d25bad9d7699928b…` |
| `luna-dust-p4-74-linux.tar.gz` (a tarball keeps the executable bit) | 48.8 MiB | `3cac1a0b45f46856…` |

Each package bundles its own Java runtime. The full hashes are in the release notes. The Linux `rules.jar` was built in WSL and hashes `1c62c89d29d76672…`. It differs from the Windows jar only because of archive timestamps, since both are built from the same commit.

## 5. Human checks

AC 1 (3 people new to the game complete a first expedition without help) is not measured. The owner's direction for P4 is that the developer and machine sessions play. AC 1 is tracked as pending in [#237](https://github.com/TronkIshere/Luna-Dust/issues/237).

## 6. Commands

```text
python scripts/ci/validate_local.py
python scripts/ci/package_local.py --output build/packages/p4-74-windows
wsl -d Ubuntu-24.04 -- python3 scripts/ci/package_local.py --output build/packages/p4-74-linux
python scripts/ci/validate_core_loop.py build/packages/p4-74-windows --output build/p4-74-render --render
python3 scripts/ci/validate_core_loop.py build/packages/p4-74-linux --output build/p4-74-linux-loop   # in WSL
python scripts/ci/validate_core_loop.py build/packages/p4-74-windows --output build/p4-74-soak --session-minutes 120 --tester 0 --pace-ms 1500
python tools/sim/run.py build/packages/p4-74-windows --runs-per-agent 2000 --tier <easy|medium|hard|hell> --output build/p4-74-sim/single-<tier>.json
python tools/sim/run.py build/packages/p4-74-windows --companies 500 --expeditions-per-company 10 --output build/p4-74-sim/campaign.json
```

## 7. Second build: p4-74-playtest-2 and -3 (#239, #240)

The #75 machine sessions on `p4-74-playtest` traced only 99 of 117 deaths (M5m), and their traces exposed two defects. The protocol requires fixing an untraceable machine death before people play (§5.1). The owner decided on each defect on 2026-11-25.

| Issue | Defect | Fix |
|---|---|---|
| [#239](https://github.com/TronkIshere/Luna-Dust/issues/239) | Every enemy that entered Last Breath gave each party member +5 stress (`ally_last_breath`). This bug drove most deaths in §1. | Only a party member's Last Breath stresses the party. Test: `RankedBattleTest`. |
| [#240](https://github.com/TronkIshere/Luna-Dust/issues/240) | An enemy that opened a round acted before its intent was ever shown. | At the last party decision of a round, the next round's order and intents are planned and shown (owner option A). Test: `RankedBattleTest`. The 23 goldens were re-recorded. Only `displacement` changed its event stream. |
| [#240](https://github.com/TronkIshere/Luna-Dust/issues/240), second gap | Found by the machine sessions on `p4-74-playtest-2`, where 101 of 103 deaths were traced. The 2 untraced deaths came from an enemy that acted last in one round and first in the next. The view listed only its current intent, so the second action was never shown. | An enemy still to act this round also lists its next-round intent, after the current one. `StressMind` accepts two intents for one enemy. The arena shows them as "A, then B". Test: `RankedBattleTest` and `StressMindTest`. The goldens are unchanged. |

The owner also ruled, in protocol §6.5, that two kinds of death are traced:
- A death under an intent that stress hid. The log records `telegraph: obscured`.
- A trap death after the player chose to interact.

### 7.1 Retuning: random formations and HP by tier

With #239 fixed, the §1 tuning killed almost no one: 0 % for the novice on Easy and 0.01 % for the competent agent on Medium. The owner's direction:
- Easy must still kill about 2–5 % of players who mismanage resources or take crits, bleeds and damage over time.
- Each fight has a random 1–4 enemies. Treasure guards and the final fight usually have 3–4. The aim is random tension, not exact balance.
- Enemy HP rises with the tier, as well as damage.

What changed:
- **Formations.** Each tier has `counts` weights for fights of 1–4 enemies, and `elite_counts` for the `elite_encounters` (the final fight, `bone_watch`, and the sealed treasure guard, `sealed_watch`). Enemies are drawn from the encounter's pool within 4 ranks. A repeated type gets its own ID, such as `foe_watchman_2`. Easy adds no new types. Medium and above add types to the pool.
- **Tier values:**

  | Tier | Enemy level | Damage | HP | Normal fight, 1/2/3/4 enemies | Elite fight |
  |---|---:|---:|---:|---|---|
  | Easy | 1 | +8 | +4 | 10/30/40/20 | 0/10/50/40 |
  | Medium | 1 | +9 | +6 | 5/35/40/20 | 0/5/45/50 |
  | Hard | 5 | +9 | +6 | 5/45/35/15 | 0/0/40/60 |
  | Hell | 8 | +10 | +8 | 0/35/45/20 | 0/0/30/70 |

  ![A random Easy formation with a repeated Watchman](P4_74_BUILD/combat-random-formation.png)

  `TierTest` checks that HP and damage rise with each tier, that formations are deterministic and fit 1–4 enemies in 4 ranks, that repeats get distinct IDs, and that elite fights are larger.

Results are in [simulator-bands-2.json](P4_74_BUILD/simulator-bands-2.json), `rules.jar` `4ec76ba7df3c5dff…`:

| Run | Agent | Tier played | Extraction | Wipe | Deaths per character-expedition | Median rounds | First death in expedition 3–8 |
|---|---|---|---:|---:|---:|---:|---|
| 2,000 single | novice / competent | Easy | 99.45 / 99.5 % | 0.55 / 0.5 % | 2.88 / 1.4 % | 4 / 4 | — |
| 2,000 single | novice / competent | Medium | 96.8 / 98.45 % | 3.2 / 1.55 % | 10.22 / 6.0 % | 5 / 5 | — |
| 2,000 single, level-1 party | novice / competent | Hard | 92.9 / 93.95 % | 7.1 / 6.05 % | 17.88 / 13.78 % | 6 / 6 | — |
| 2,000 single, level-1 party | novice / competent | Hell | 75.3 / 78.95 % | 24.7 / 21.05 % | 38.69 / 33.16 % | 7 / 7 | — |
| 500 companies × 10 | novice | Easy | 99.66 % | 0.34 % | **2.02 %** | 4 | 24.0 % (275 companies without a death) |
| 500 companies × 10 | competent | Medium | 98.74 % | 1.26 % | 5.57 % | 5 | 38.0 % (145 companies without a death) |
| 300 companies × 30 | novice | Easy | 99.84 % | 0.16 % | 1.71 % | 4 | 21.7 % |
| 300 companies × 30 | competent | Medium 7,878, Hard 1,122 | 98.83 % | 1.17 % | 5.46 % | 5 | 38.0 % (10 companies without a death) |

Against GDD §11 and the owner's target:
- **Easy.** The novice's campaign deaths are 2.0 %, within the 2–5 % target. Extraction and wipe are within the band.
- **Medium.** It is deadlier than Easy, as intended. The competent agent's 5.6 % is above the GDD figure of about 3 %, which the owner accepts as random tension.
- **Hard and Hell.** Single runs use level-1 parties, which refuse these tiers in play. So Hard (14–18 %) and Hell (33–39 %, wipe 21–25 %) overstate the risk for level-4+ parties. The simulator has no levelled-party mode, so that risk is not measured. #76 revisits it with the developer sessions.
- **Fight length.** Median rounds are 4–5 on Easy and Medium, above the 3–4 band. This follows from the larger random fights.

### 7.2 Stability and release

Packages are `build/packages/p4-74d-windows` and `p4-74d-linux`, built from 2d08d9e. That build includes the second #240 gap above. It also fixes a P3 layout defect from b70f15a, in which the combat turn cue overlapped the stress header (`ranked_combat_hud.tscn`, checked against a rendered capture).

| Check | Build | Platform | Result |
|---|---|---|---|
| `validate_local.py`, merged with master | 2d08d9e | Windows | Steps 1–4 and Godot PASS. Backend service tests PASS. Docker staging is **BLOCKED** because the local Docker engine stopped responding. That step belongs to P5 and is unrelated to this change |
| Packaged core loop (rendered) and 6 packaged expeditions with replays | p4-74d | Windows | PASS |
| Packaged core loop | p4-74d | Linux (WSL) | PASS |
| Combat capture with three enemies and a repeated type | p4-74c | Windows | PASS |
| 2-hour machine soak (`--pace-ms 1500`) | p4-74c | Windows | PASS: 120.9 min, 73 expeditions (40 extractions, 15 retreats, 18 wipes), 73 replays match, 46 deaths, 42 breaks, no errors in `game.log` |
| Three 45-minute machine sessions (testers 0–2) | p4-74c | Windows | PASS: 34, 35 and 35 expeditions, all replays match, no errors |

The owner waived another soak for p4-74d (2026-11-25). The soak on p4-74c ran after the #239 fix and the retune. p4-74d changes only which intents are shown, plus the stress projection when one enemy has two intents.

Releases:
- [`p4-74-playtest-2`](https://github.com/TronkIshere/Luna-Dust/releases/tag/p4-74-playtest-2), tagged at b70f15a (p4-74c). It is superseded and was never played by a person.
- [`p4-74-playtest-3`](https://github.com/TronkIshere/Luna-Dust/releases/tag/p4-74-playtest-3), tagged at 2d08d9e (p4-74d). This is the build for the developer sessions. SHA-256 values are in its release notes.
