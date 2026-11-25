# P4 playtest report (P4-QA-04)

Issue [#76](https://github.com/TronkIshere/Luna-Dust/issues/76). This report scores the G1 criteria and lists the required changes. It does **not** make the G1 decision, which belongs to [#77](https://github.com/TronkIshere/Luna-Dust/issues/77).

**Data.** The data comes from 8 machine sessions in two rounds ([P4_75_PLAYTEST_SESSIONS.md](P4_75_PLAYTEST_SESSIONS.md)). This report uses round 2, which ran on build p4-74c (`p4-74-playtest-2`) after the #239 and #240 fixes and the retune. That round has 4 sessions and 177 expeditions. No person played, under the owner direction for P4 and the owner's ruling of 2026-11-25 that closed #75 on machine data. Machine results are a baseline and never count as G1 human evidence (protocol §5.1). No interviews took place, so there are no interview notes to synthesise.

## 1. Test plan

| Step | Method | Pass rule |
|---|---|---|
| G1 metrics | `scripts/ci/g1_metrics.py --session machine <log> ... --markdown` on the 4 round-2 session logs | Protocol §6 thresholds. Machines measure only M3, M4 timing and M5m. The other metrics stay pending |
| D-03…D-08 and OQ-37 | Aggregate the authoritative traces of all 177 round-2 expeditions: stress, breaks, collapses, deaths, endings and class use | Observation only. Statuses are decided by #77 |
| Change list | Rank the findings by their effect on G1, then estimate each one | Estimates are provisional (OQ-32) |

## 2. G1 metrics

| G1 criterion | Metric | Threshold | Machine round 2 | Status |
|---|---|---|---|---|
| Most want to keep playing | M1a: Q1 yes | > 50 % | Not measured | **Pending (people)** |
| | M1b: plays 5 min into the free choice | > 50 % | Not measured | **Pending (people)** |
| Most can name a lost character | M2: Q2 recall | > 50 % | Not measured | **Pending (people)** |
| Another expedition after a loss | M3 | ≥ 70 % | 4 of 4 sessions, 100 % (Wilson 95 %: 51–100 %) | Pass (machine baseline) |
| Hesitates at extraction | M4 | > 50 % | 0 of 4 sessions | Fails as expected: machine agents decide instantly. This is a timing baseline, not evidence |
| No untraced unfair death | M5: untraced complaints | = 0 | No complaints, because no people played | **Pending (people)** |
| | M5m: trace coverage | — | 101 of 103 deaths (98.1 %). Round 1 had 101 of 117 (86.3 %) | Both remaining gaps were fixed in p4-74d (`p4-74-playtest-3`) |

**Summary.** Only M3 passes, and only as a machine baseline. The four human metrics (M1a, M1b, M2, M5) cannot be scored without people. Since G1 passes only when every metric passes, G1 is **not demonstrated** by this data. #77 decides what follows.

## 3. Observations on D-03…D-08 and OQ-37

Round-2 traces cover 177 expeditions and 606 character-expeditions. Of the deaths, 103 were party members.

| Item | Rule | Observation |
|---|---|---|
| D-03 | Stress 75–99 is "Fraying" | Fraying is common: 110 of 177 expeditions (62 %) had a Fraying member, as did 253 of 572 character-expeditions with stress (44 %). 53 of 103 deaths (51 %) came while the character was Fraying, so the Unreliable Interface is often active at the deadliest moments. Because of this, `obscured` is a common death label (#240) |
| D-04 | Temperament-based breaks | 94 breaks: 82 afflictions (haunted 28, devoted 26, wrathful 16, paranoid 12) and 12 clarities. Every temperament appears. Darkness causes 50 of the 94 (53 %), then a dying ally (15), retreat (8) and an ally's Last Breath (8) |
| D-05 | Collapse: a second 100 drops to Last Breath | 71 collapses. 36 of 103 deaths (35 %) followed a collapse in the same expedition. 14 of 49 deathblows (29 %) were survived, so Last Breath stays dangerous but not certain death, as designed |
| D-06 | "Fall and Recover" item loss | Not exercised. Machine policies never returned to recover fallen gear. The rule is covered by `ExpeditionConsequencesTest` and the core-loop test, but has no play evidence |
| D-07 | Loadouts fixed at Embark | Holds by construction: the build has no in-run equipment change. Whether players feel locked in needs people |
| D-08 | Unsecured loot forfeited, not burned | 79 of 177 expeditions (45 %) forfeited their pack: 43 wipes and 36 desperate retreats. No full extraction lost loot. Whether forfeiting feels fair needs people (M5) |
| OQ-37 | Canto I: 3 or 4 classes | All 4 classes were used: barber surgeon 226 embarks, knight 166, rogue 113, dustreader 101. Death rates differ: barber surgeon 20.8 %, rogue 16.8 %, knight 14.5 %, dustreader 12.9 %. The barber surgeon is the most picked and the most killed. Machine policies pick by availability, so this is a balance signal, not player preference. Art capacity is out of this data's reach |

## 4. Ranked change list

Ranked by effect on the G1 decision. Estimates are provisional (OQ-32).

| Rank | Change | Why | Estimate | Owner input |
|---:|---|---|---|---|
| 1 | Run people on `p4-74-playtest-3`: at least the 3 developer sessions ([checklist](P4_75_SESSIONS/DEVELOPER_SESSION.md)), plus the [#237](https://github.com/TronkIshere/Luna-Dust/issues/237) onboarding checks | M1a, M1b, M2 and M5 cannot be scored otherwise, and G1 needs them | S (3 sessions × 1 h, plus `g1_metrics.py`) | #77 decides whether to require it before the gate |
| 2 | ~~Re-tune stress from darkness~~ (withdrawn, §6) | Darkness drives 53 % of breaks, and Fraying covers half of all deaths. That risks the "unfair" perception M5 measures | S (content data, then simulator bands) | Yes: the stress targets are design numbers |
| 3 | ~~Check barber surgeon survivability~~ (done: not an outlier, §6) | Its death rate of 20.8 % is about 1.6 × the dustreader's. It feeds OQ-37 (3 or 4 classes) | S | Yes |
| 4 | Simulator: a levelled-party mode for Hard and Hell | Hard and Hell risk for level-4+ parties is not measured ([P4_74 §7.1](P4_74_PLAYTEST_BUILD.md#71-retuning-random-formations-and-hp-by-tier)) | M | No |
| 5 | Machine policy that recovers fallen gear | D-06 has no play evidence | S | No |
| 6 | Fight length | The median is 4–5 rounds, against the GDD §11 band of 3–4. This follows from the owner's random 1–4 enemy fights | S | Yes: the band or the formations |
| 7 | Agent hesitation model for M4 | Machine M4 is always 0. A timing model would give a baseline before people play | S | No |

## 5. Evidence

- Session data and hotfixes: [P4_75_PLAYTEST_SESSIONS.md](P4_75_PLAYTEST_SESSIONS.md).
- Builds, bands and soak: [P4_74_PLAYTEST_BUILD.md](P4_74_PLAYTEST_BUILD.md).
- Calculator: `scripts/ci/g1_metrics.py`, tested by `scripts/ci/test_g1_metrics.py`.
- The aggregates in §3 come from the authoritative traces that each machine session writes (`trace-<n>.json`). Raw logs stay out of the repository (protocol §4.3).

## 6. Iteration addendum (#257)

**Correction, 2026-11-25.** Two §3 findings were artifacts of the machine agents. A per-policy breakdown of the same 177 round-2 traces shows this.

**Darkness (D-03, D-04).** All darkness stress comes from the `linger` agent, which stays in the dark on purpose.

| Agent policy | Expeditions | Darkness stress per expedition | Breaks: darkness / other |
|---|---:|---:|---|
| `linger` | 36 | 234.8 | 50 / 30 |
| `fight` | 71 | 0 | 0 / 3 |
| `retreat` | 36 | 0 | 0 / 11 |
| `hold` | 34 | 0 | 0 / 0 |

Darkness is 48.6 % of all stress gained, and every point of it comes from the choice to keep exploring at low light. This is the GDD rule that darkness is a choice with upside, working as designed. It is not excess stress.

**Barber surgeon (OQ-37).** The `hold` agent stands until it dies, and it embarked the barber surgeon 18 times against 5–6 for each other class.

| Class | All policies | Without `hold` |
|---|---:|---:|
| Barber surgeon | 47 / 226 (20.8 %) | 29 / 208 (13.9 %) |
| Rogue | 19 / 113 (16.8 %) | 14 / 108 (13.0 %) |
| Knight | 24 / 166 (14.5 %) | 18 / 160 (11.3 %) |
| Dustreader | 13 / 101 (12.9 %) | 8 / 96 (8.3 %) |

Without `hold`, the barber surgeon is in line with the rogue and is not an outlier.

**Owner decision** ([#257](https://github.com/TronkIshere/Luna-Dust/issues/257#issuecomment-7158983973), 2026-11-25): **no tuning.** The GDD numbers stay: darkness +2 in Dark and +4 in Pitch, and the class stats. Change-list ranks 2 and 3 are withdrawn.

The iteration is now:
1. 3 developer sessions on `p4-74-playtest-3`, using the [checklist](P4_75_SESSIONS/DEVELOPER_SESSION.md).
2. Re-score G1 with `g1_metrics.py --session developer <log> <sheet> ...`.
3. Add the human metrics to this section.

### 6.1 Owner play sessions, 2026-11-25

The owner played builds p4-74d to p4-74j in Expedition mode, 17:03–17:50. The local playtest log was not enabled, so **no session log or tester sheet exists**, and the human G1 metrics (M1a, M1b, M2, M5) are still unmeasured. The owner gave play feedback in the working session instead. Each item was fixed and tested, and the owner confirmed the result in play.

| Feedback | Change |
|---|---|
| "Engage foe" showed no enemy, and the party appeared mid-room after a door | Boot opened the legacy P2 slice ("Open title"). Boot now lists **Play: Expedition and Sanctuary** first and labels the legacy modes. In Expedition, a room with an unresolved encounter shows its foe, and the party enters beside the door it came through |
| Brightness and shake controls belong in a Settings screen | A **Settings** button opens one panel with Brightness, Shake, Flicker, Plain warning and Attack close-ups. The panel is saved in `user://settings.cfg` |
| Attacks need a cinematic close-up | Attacker and target appear large at once over a blurred arena. A party attacker slides right and an enemy attacker slides left. The target reacts and flashes. The frame shakes and tilts about 3.5°. The command bar stays crisp below. ![Party attack](P4_257_ITERATION/closeup-party-attack.png) |
| Foes should wait in the room, chase the party, and decide the first turn by who strikes first | The foe sees the party inside the party's light and chases. Striking it first (Space or F) opens with advantage, and being caught opens surprised. This adds the contract field `approach.initiative` and the GDD §3 encounter rule. Automated drivers keep the roll |
| Turn-based combat needs lighting, one mood per area | One area light per GDD light band: warm torchlight in a cold dungeon when bright or dim, ghost blue when dark or pitch, with a flicker. The centre divider is gone. ![Dim](P4_257_ITERATION/light-dim.png) ![Pitch](P4_257_ITERATION/light-pitch.png) |

**Validation:**
- Java rules and replays, `ExplorationTest` (initiative), `ExpeditionSessionsTest` (contract) and the Godot suite all pass. The Godot suite includes tests for the door entry, the foe being shown and hidden, a catch giving the first turn, lighting bands and Settings ownership.
- The packaged core loop passes on p4-74j. On p4-74g it once failed 1 run in 3, because the chase raced the automated driver. The chase is now off for automated drivers, and p4-74h passed 3 of 3.

**Outcome.** The owner closed #257 on 2026-11-25 without logged sessions. The human metrics move to the follow-up that the gate (#78) records as owed before G2.
