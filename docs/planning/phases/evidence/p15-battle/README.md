# P15 PLAY-03 evidence: the battle stage

Evidence for the third part of [#445](https://github.com/TronkIshere/Luna-Dust/issues/445): the battle stage above the combat HUD, in [`web-game/src/render/battle.ts`](../../../../../web-game/src/render/battle.ts). It is ported from `ranked_arena.gd` and draws the four rank slots of each side:

- **Party:** each member uses its class combat sheet: knight, Awakened, rogue, barber-surgeon, dustreader, priestess, and the r1/r2 hire variants.
- **Enemies:** each enemy uses its combat sheet from `enemy_art.json`, which includes the four Canto bosses. Bosses draw at twice the class size, kept within the stage.
- **Fallback:** content without art uses the Godot placeholder figure. For the party it takes the class colour.

The stage plays each event as the timeline shows it:

| Event | What the stage shows |
|---|---|
| `action_resolved` | The skill's clip, else attack, then a lunge |
| `hp_changed` | The hit clip, the damage or healing number, and the health bar |
| `unit_died` | The death clip |
| `rank_changed` | The fighter moves to its new slot |
| `last_breath` | A red tint |
| `turn_started` | The acting-fighter marker moves |
| light band | Darkens the stage |

The stage only draws. Targets and commands stay on the DOM surface, and the next view always replaces what was drawn.

Run on 2026-12-05 on Windows 11 with Chrome 158 and Node 26.

## Commands

```sh
python scripts/ci/validate_local.py --web-only   # typecheck, lint, format, 34 unit tests, rules build, export, build, golden replays: PASS
cd web-game
node tools/e2e-campaign.mjs --out results        # the whole story campaign with the stage: PASS
node tools/e2e-play.mjs --out results            # 9/9 PASS
node tools/e2e-local.mjs --out results           # 12/12 PASS
```

## Results

The stage counts the clips it plays on `#arena` (`data-clips`). `e2e-campaign.mjs` fails if a contract with a fight played none.

| Contract | Fight | Stage clips played | Events equal baseline | Ending |
|---|---|---|---|---|
| canto1:quest_ruins | no (survey) | 0 | yes | full_extraction |
| canto1:quest_ruins_well | yes | 99 | yes | full_extraction |
| canto1:moonwatch_beast | yes | 46 | yes | full_extraction |
| canto1:tide_eye_matriarch | yes | 43 | yes | full_extraction |
| canto1:tidewarden | yes | 59 | yes | full_extraction |

The event streams still equal the baseline: the stage never sends a command or changes a view.

## Download

| Asset group | Size |
|---|---|
| Party sheets (`fighter.*`, 18 sheets) | 18 MB |
| Enemy sheets (`foe.*`, 15 sheets) | 1.2 MB |
| One fight (knight, barber-surgeon, dustreader, Tidewarden, Maddened Merfolk) | 3.6 MB |

A fight loads only the sheets of the fighters in it, when it starts. Until they arrive, plain figures stand in and the HUD stays usable. This keeps art out of the 3 MB first-play budget of E-18. The offline cache of #444 still pins every file of a build in the background, so it now holds these sheets too.

## Files

| File | Content |
|---|---|
| [`e2e-campaign.json`](e2e-campaign.json) | The campaign run, with `fought` and `stage_clips` per contract |
| [`unit-tests.txt`](unit-tests.txt) | Vitest: 34 tests, including which sheet draws a fighter (`src/render/fighter-art.test.ts`) |
| `play-seed-11-combat.png` | A core fight: class sheets for the party, placeholder figures for the enemies without art |
| `campaign-*-combat.png` | The first turn of each boss contract |

## Not covered by this PR

#445 stays open for the rest of the art and presentation work:

- normal-mapped lights, cinematics, status effects, and boss environments with phase poses;
- scaling by measured silhouettes;
- converting the sheets to a smaller format;
- audio and transitions;
- the grotto behind the ending;
- the polygon terrain and NPC art;
- the timed Ossuary station display.
