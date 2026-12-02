# Canto I classes: simulator check against GDD §11 (#105)

Issue [#105](https://github.com/TronkIshere/Luna-Dust/issues/105) (P6-RL-01), AC 4. The expedition simulator (`tools/sim/run.py`, [test plan](../../../../tools/sim/README.md)) ran the authoritative Java rules with the Canto I classes of `content/cantos/canto_01/classes.json` on the prototype route and enemies (`content/core`, Easy tier, fresh level-1 parties). Two parties cover all five classes: the prototype line-up (Knight, Rogue, Barber-Surgeon, Dustreader) and the same line-up with the Priestess in the healer's seat. Each batch is 5,000 expeditions per agent on paired seeds 1–5,000. Raw reports: [Barber-Surgeon party](P6_105_SIM_BARBER_PARTY.json), [Priestess party](P6_105_SIM_PRIESTESS_PARTY.json) (each with the `rules.jar` SHA-256 and trace digests).

## Result

**No class is outside the GDD §11 bands.** Every party meets extraction, wipe and median-round targets, and every class's death rate per character-expedition stays within the 0.5–3.3 % span of the accepted prototype baseline (all at or below the ≈3 % reference plus 0.3 points).

| Measure (GDD §11 band) | Barber-Surgeon party, novice | competent | Priestess party, novice | competent |
|---|---:|---:|---:|---:|
| Extraction (≥ 75 %) | 99.58% | 99.62% | 99.62% | 99.54% |
| Party wipe (≤ 3 %) | 0.42% | 0.38% | 0.38% | 0.46% |
| Death per character-expedition (≈ 3 %) | 2.50% | 1.40% | 2.52% | 1.76% |
| Median rounds per fight (3–4) | 4 | 4 | 4.0 | 4 |
| Deaths, Knight | 3.30% | 1.82% | 3.22% | 2.74% |
| Deaths, Rogue | 0.48% | 0.46% | 0.52% | 0.56% |
| Deaths, Barber-Surgeon | 3.10% | 1.74% | — | — |
| Deaths, Dustreader | 3.14% | 1.56% | 3.04% | 1.90% |
| Deaths, Priestess | — | — | 3.28% | 1.84% |

Reading the bands: GDD §11 gives party bands, and "roughly 3 %" for deaths. A class counts as inside the band when its own deaths per character-expedition are no further from 3 % than the accepted prototype classes are (0.5–3.3 % here; the Rogue is the low outlier in every run, the prototype baseline included). The first-death band (expedition 3–8) needs campaign mode, which seats only the four prototype roles (`LocalSettlement` hires them), so it is not measured per class here.

The Barber-Surgeon party reproduces the prototype (`content/core/characters.json`) baseline exactly on the same seeds: the four carried classes keep their numbers, only their IDs are namespaced. The Priestess was tuned to this result: with the first draft (a 75 % rod strike with the censer) the Priestess party ran median 5 rounds and 5.9 % deaths for the novice, because the scripted agents only attack. Holy Rod Strike now uses ranks 1–4 against 1–3 at 100 % with a 40 % Stun, and the Priestess starts with the classless `core:measured_edge` until #289's `canto1:priestess_holy_rod` replaces it.

## How to reproduce

A simulator package holds `rules.jar`, a JVM and the content and contracts. From the repository root (JDK 25 on PATH):

```text
javac --add-modules jdk.httpserver -d build/sim-105-classes <every .java under server/rules/src/main and server/runtime/src/main>
jar --create --file build/sim-105/rules.jar --main-class lunadust.runtime.RuntimeServer -C build/sim-105-classes .
jlink --add-modules jdk.httpserver --strip-debug --no-man-pages --no-header-files --output build/sim-105/runtime
cp -r content contracts build/sim-105/
python tools/sim/run.py build/sim-105 --runs-per-agent 5000 --first-seed 1 --classes content/cantos/canto_01/classes.json --party knight,rogue,barber_surgeon,dustreader --output build/sim105/canto1_barber_surgeon_party.json
python tools/sim/run.py build/sim-105 --runs-per-agent 5000 --first-seed 1 --classes content/cantos/canto_01/classes.json --party knight,rogue,priestess,dustreader --output build/sim105/canto1_priestess_party.json
```

A packaged game (`scripts/ci/package_local.py`) works the same way. `--classes` and `--party` are new in #105; without them the simulator runs the prototype classes and party as before, with identical trace digests.

## Limits

- The route and enemies are the prototype's; the Canto I enemies (#288) and items (#289) are not in this run. Re-run when they land (#113).
- The scripted agents attack and bandage but never cast heals, cleanses or buffs, so support skills are measured only through their effect on the party's damage. The prologue kits are not simulated; their tests are in `CantoClassesTest`.
