# #288 boss win rates: Canto I bosses with common gear

AC 2 of #288 `P6-RL-02`: "Each boss is beatable with common gear in simulation". Raw output: [P6_288_BOSS_SIMULATION.json](P6_288_BOSS_SIMULATION.json).

## Method

- **Command** (from the repo root, after compiling `server/rules/src` and `server/runtime/src` into `build/rules-classes` as `scripts/ci/validate_local.py` does):
  `java -cp build/rules-classes lunadust.runtime.CantoBossSimulator . 2000 1`
  Arguments: repo root, fights per boss, first seed (seeds 1–2000), optional party stress (default 30).
- **Fights.** The four boss fights of `content/cantos/canto_01/enemies.json` (`boss_encounters`), at their authored light, not sealed, run by the authoritative `RankedBattle` with the Canto I enemy rules (`EnemyCombat`) and the live stress mind (`ExpeditionMind`). The Tidewarden fight brings its two Maddened Merfolk.
- **Common gear.** The Canto I classes arrive with #105, so the party is the existing p3 company: Knight, Rogue, Barber-Surgeon, Dustreader at level 1 with their starter loadouts (the first four class skills, starter weapon and armour, no trinkets) and the ranked demo's 2 bandages. No rare item.
- **Party stress** starts at 30 (Uneasy): the party arrives worn from the expedition, which also wakes the Tidewarden's heart mirror past Calm.
- **Agents.** *Competent* ("a good player", GDD §6.6): heals or bandages the most wounded hero at half HP or less, otherwise takes the attack with the best previewed hit chance, the weakest foe first. *Novice*: the first legal attack.
- **Enemy stats used:** see `enemies.json` (bosses: Root-Mother 160 HP, Moonwatch Beast 170, Tide-Eye Matriarch 150, Tidewarden 160 with protection 30 until its heart is exposed).

## Results (2000 fights per boss and agent)

| Boss | Agent | Wins | Outcomes | Median rounds | Hero deaths | Phase 2 reached |
|---|---|---|---|---|---|---|
| `canto1:root_mother` | competent | 2000/2000 (100 %) | victory 2000 | 10 | 68 | 2000 |
| `canto1:root_mother` | novice | 2000/2000 (100 %) | victory 2000 | 8 | 462 | 1997 |
| `canto1:moonwatch_beast` | competent | 2000/2000 (100 %) | victory 2000 | 8 | 1 | 2000 |
| `canto1:moonwatch_beast` | novice | 2000/2000 (100 %) | victory 2000 | 6 | 130 | 1999 |
| `canto1:tide_eye_matriarch` | competent | 2000/2000 (100 %) | victory 2000 | 9 | 5 | 1997 |
| `canto1:tide_eye_matriarch` | novice | 2000/2000 (100 %) | victory 2000 | 8 | 266 | 1980 |
| `canto1:tidewarden` | competent | 2000/2000 (100 %) | victory 2000 | 12 | 6 | 2000 |
| `canto1:tidewarden` | novice | 1999/2000 (99 %) | defeat 1, victory 1999 | 7 | 472 | 1998 |

## Reading

- **Beatable with common gear:** yes, for every boss (competent 100 %). CI keeps a floor: `CantoEnemiesTest` requires at least 75/100 competent wins per boss.
- **Both phases are fought:** almost every fight reaches phase 2 through its telegraphed tell.
- **Threat:** the novice loses heroes (0.07–0.24 deaths per fight); the competent player rarely does. By deaths the Root-Mother (Blight with *Feed* and saplings) and the Tidewarden are the hardest. The Moonwatch Beast is the easiest at its authored Dim light: in Bright light it gains +10 accuracy and +5 crit.
- **Limits:** a single fight from full HP, outside an expedition (no attrition before the boss), with the p3 classes. The bosses are probably on the easy side for a final balance. Re-tune them with the Canto I classes (#105), items (#289) and the integrated expedition (#113) against GDD §11. This report checks only that each boss is beatable.
