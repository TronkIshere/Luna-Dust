# Phase 3 headless expedition baseline

The Windows game package ran 10,000 terminal expeditions, 5,000 per agent on paired seeds 1–5,000. Each deployed the same four classes in the default prototype dungeon. The simulator used the packaged `rules.jar`, JVM and content with the default light modifier of four points per room. The [test plan](../../../../tools/sim/README.md) records the command policies and acceptance checks. The [raw report](P3_69_SIMULATION.json) includes the package JAR SHA-256 and full batch trace digests.

| Measure | GDD §11 target | Novice agent | Competent agent | Assessment |
|---|---:|---:|---:|---|
| Extraction | ≥75% for new players | 5,000/5,000 (100%) | 5,000/5,000 (100%) | Above minimum |
| Party wipe | ≤3% | 0/5,000 (0%) | 0/5,000 (0%) | Within limit |
| Permanent death per character-expedition | ≈3% | 0/20,000 (0%) | 0/20,000 (0%) | 3 percentage points below reference |
| Standard-fight median | 3–4 rounds | 1 round | 1 round | Below target |
| Expedition index at first permanent death | Usually 3–8 | Unmeasured | Unmeasured | Requires a continuing roster in #70/#71 |

All extractions were full. Of 10,000 fights per agent, the novice finished 5,683 in one round, 4,261 in two and 56 in three. The competent agent finished 5,957, 3,996 and 47 respectively. The result describes the starting route's two prototype encounters and scripted policies.

Two separate JVM launches reproduced the same report on a paired 32-seed batch. The policies produced distinct trace digests. The packaged verifier replayed seed 1, including its ordered commands and events, with final state hash `dd1e31b98df06f0fb685e416872feee048103141f6d0377f9bae74601b1ecd02`.

For #71, retain this baseline, add a route with more demanding encounter content and run the same paired seeds alongside consecutive expeditions from #70. Track whether longer standard fights and a meaningful permanent-death rate still meet the first-region extraction and wipe limits. The GDD target bands and game content stay as recorded.
