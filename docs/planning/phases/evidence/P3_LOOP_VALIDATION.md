# P3 complete-loop validation (P3-QA-03)

Issue [#71](https://github.com/TronkIshere/Luna-Dust/issues/71). Integrated build: master after [#70](P3_70_CORE_LOOP.md) plus the #71 session driver and campaign simulator, packaged for Windows (`rules.jar` SHA-256 `07cb5859da7eeec0…`).

**Owner direction (2026-11-24):** use the internal test machine, follow the documented scenarios, and record the actual run durations, scenario coverage, defects and simulator bands from the integrated build. Machine-run evidence is identified as such. **No session in this report was played by a person.** Human play sessions remain pending for P4 ([#74](https://github.com/TronkIshere/Luna-Dust/issues/74)).

## 1. Test plan

| # | Scenario (source) | How it runs | Pass condition |
|---|---|---|---|
| S1 | Complete loop: Sanctuary → prep → Embark → explore → fight → stress → extraction or retreat or wipe → settlement → Sanctuary (GDD §1, P3 plan §1) | `validate_core_loop.py --session-minutes 31 --tester <0..2> --pace-ms 1500` in the packaged game | ≥ 30 minutes of consecutive expeditions per session, no failed command, stall or script error |
| S2 | Hub reflects every consequence (GDD §2, §9) | After each expedition the driver checks Week, Dust, removal of the dead, kept survivors, memorial count and company list on screen | Every check holds for every expedition |
| S3 | Each ending and the stress system (GDD §8, §9) | Policies rotate per tester: fight and extract, linger in the dark until a break, Desperate Retreat after the first fight, a lone Wayfarer who holds until they fall | Every ending, breaks and deaths occur in each session |
| S4 | Recruit and recovery services (GDD §2, §8.5) | Hire free Wayfarers to field four. Rest one member with stress ≥ 60 when Dust allows. | Accepted by the authority and shown in the hub |
| S5 | Logs for G1 (#68) | `--p3-playtest-log` | Every row matches the schema. Starts, outcomes and deaths match the receipts. |
| S6 | Determinism | Replay every expedition trace with the packaged verifier | All state hashes reproduced |
| S7 | Simulator bands (GDD §11) | `tools/sim/run.py`, single expeditions and persistent-company campaigns | Within tolerance, or deviations recorded with planned tuning |
| S8 | Defects | Session logs, failures and GitHub triage | No open blocker |

Pacing: real presentation speed, plus a 1.5 s decision delay before every command and hub action. Authority seeds are drawn fresh per expedition; every trace still replays. The three sessions ran concurrently on one machine (Windows 11).

## 2. Executed results — machine sessions

| Session | Duration | Expeditions | Full extraction | Desperate Retreat | Party wipe | Deaths | Breaks | Final Week / Dust | Replays | Blocking defects |
|---|---:|---:|---:|---:|---:|---:|---:|---|---:|---|
| Machine session 0 | 31.25 min | 37 | 23 | 7 | 7 | 16 | 23 | 38 / 262 | 37/37 | none |
| Machine session 1 | 31.13 min | 38 | 23 | 8 | 7 | 15 | 19 | 39 / 222 | 38/38 | none |
| Machine session 2 | 32.58 min | 40 | 24 | 8 | 8 | 16 | 24 | 41 / 256 | 40/40 | none |

Every expedition passed the S2 hub checks, and services were accepted (S4). Deaths came from the lone-Wayfarer policy (22) and from expeditions that lingered in the dark (22), plus 3 in ordinary fights. Session summaries with per-expedition rows and replay hashes, and the full G1 logs, are in [P3_71_SESSIONS](P3_71_SESSIONS/tester-0-summary.json) ([1](P3_71_SESSIONS/tester-1-summary.json), [2](P3_71_SESSIONS/tester-2-summary.json); logs [0](P3_71_SESSIONS/tester-0-playtest-log.jsonl), [1](P3_71_SESSIONS/tester-1-playtest-log.jsonl), [2](P3_71_SESSIONS/tester-2-playtest-log.jsonl)).

The logs hold 181, 179 and 187 rows. Each has the expedition starts and outcomes, 23–24 extraction prompts and decisions, 7–8 retreats, 32–36 Last Breaths and every death.

## 3. Simulator bands (GDD §11)

Two runs on the integrated package, both with the novice and competent agents:

- **Single expeditions,** 2 × 5,000 paired seeds. Trace digests equal the [#69 baseline](P3_69_SIMULATION.md), so the #69 counts hold unchanged for the integrated build.
- **Campaigns,** new in #71: 500 persistent companies × 10 consecutive expeditions per agent. Stress and breaks carry over, free Wayfarers refill the party and no recovery is bought. [Raw report](P3_71_CAMPAIGN.json).

| Band | Target | Single (novice / competent) | Campaign (novice / competent) | Status |
|---|---|---|---|---|
| Extraction | ≥ 75 % | 100 % / 100 % | 100 % / 100 % | Within |
| Party wipe | ≤ 3 % | 0 % / 0 % | 0 % / 0 % | Within |
| Deaths per character-expedition | ≈ 3 % | 0 % / 0 % | 0 % / 0 % (0 of 20,000 each) | **Deviation:** 3 points low |
| Median standard-fight rounds | 3–4 | 1 / 1 | 1 / 1 | **Deviation:** too short |
| First permanent death | Usually expedition 3–8 | Not measurable | None within 10 expeditions for all 500 companies | **Deviation:** never reached |
| Breaks (information) | — | — | 350 / 0 over 5,000 expeditions | Novice breaks without dying |

**Planned tuning (P4).** The deviations share one cause: the prototype route has two weak encounters (one Watchman deals about 4 damage per round). P4 tuning, before the G1 playtests ([#74](https://github.com/TronkIshere/Luna-Dust/issues/74)), raises encounter pressure through content data, as #69 recommended. Candidates: tougher or additional encounters on the main route, enemy damage and HP, and stress-dealing skills. The tuning repeats both simulator modes to move toward 3–4 rounds, ≈ 3 % deaths and a first death in expedition 3–8, while extraction stays ≥ 75 % and wipes ≤ 3 %. No game numbers changed in P3.

## 4. Defects

| ID | Found in | Severity | Status |
|---|---|---|---|
| [#231](https://github.com/TronkIshere/Luna-Dust/issues/231) | S5: a death outside combat (darkness or hunger collapse) is logged with `cause: unreported`, because the projected `unit_died` has no source | Minor, logging only. Play, settlement and replay are correct. | Open, P4 |

No blocking defect was found. GitHub has no other open issue labelled `bug`. Half the deaths log `telegraph: unreported`, as designed: no enemy intent targeted that character on screen, either because it was dark or fractured, or because the death was outside combat.

## 5. Commands

```text
python scripts/ci/validate_local.py
python scripts/ci/package_local.py --output build/packages/p3-71-windows
python scripts/ci/validate_core_loop.py build/packages/p3-71-windows --output build/p3-71-session-<t> --session-minutes 31 --tester <t> --pace-ms 1500
python scripts/ci/validate_core_loop.py build/packages/p3-71-windows --output build/p3-71-regress
python tools/sim/run.py build/packages/p3-71-windows --runs-per-agent 5000 --first-seed 1 --output build/p3-71-simulation.json
python tools/sim/run.py build/packages/p3-71-windows --companies 500 --expeditions-per-company 10 --first-seed 1 --output build/p3-71-campaign.json
```
