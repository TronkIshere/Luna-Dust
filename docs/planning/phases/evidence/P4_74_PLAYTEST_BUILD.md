# P4 playtest build (P4-QA-01)

Issue [#74](https://github.com/TronkIshere/Luna-Dust/issues/74). Built on master after [#235](https://github.com/TronkIshere/Luna-Dust/issues/235), which added difficulty tiers, experience and level-based willingness, and the [#231](https://github.com/TronkIshere/Luna-Dust/issues/231) death-cause fix. Packages: Windows `build/packages/p4-74-windows` and Linux `build/packages/p4-74-linux` (packaged in WSL2 Ubuntu 24.04), `rules.jar` SHA-256 `3d44e35055dcda0f…`.

**Who played.** Every check below is a machine run, under the [owner direction](https://github.com/TronkIshere/Luna-Dust/issues/73#issuecomment-7140713783) for P4. No person played this build for this report.

## 1. Tuning from simulator results

The [P3 validation](P3_LOOP_VALIDATION.md#3-simulator-bands-gdd-11) found 1-round fights, 0 % deaths and no first death within 10 expeditions. The cause was two weak encounters, each with a single enemy. The tuning changes content data only (`content/p3/expedition.json`):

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
