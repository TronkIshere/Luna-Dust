# P15 PLAY-02 evidence: the Canto I story campaign

Evidence for the second part of [#445](https://github.com/TronkIshere/Luna-Dust/issues/445). New Game now opens the Canto I story, ported from `canto_campaign.gd` and `prologue_triggers.gd` (see [CONVENTIONS.md §7](../../../../../web-game/CONVENTIONS.md#7-play-presentation)). The story covers:

- the authored zones Z0–Z5 and the prologue triggers T01–T15 with their scenes, dialogues and grants;
- the guild named on the Java service;
- the five contracts on the expedition surface of the first PR, with their room dialogues and aftermath, ending with the Tidewarden ending, epilogue and hook.

Run on 2026-12-05 on Windows 11 with Chrome 158 and Node 26, against the built client (`dist/`) and the local Java stack (`127.0.0.1:18095`) for sign-in and guild naming.

## Commands

```sh
python scripts/ci/validate_local.py --web-only   # typecheck, lint, format, 32 unit tests, rules build, export, build, golden replays: PASS
cd web-game
node tools/e2e-campaign.mjs --out results        # e2e-campaign.json, campaign-*.png: PASS (3 consecutive runs)
node tools/e2e-play.mjs --out results            # 9/9 PASS
node tools/e2e-local.mjs --out results           # 12/12 PASS
node tools/e2e.mjs --out results                 # online suite: all PASS
```

## Method

`tools/e2e-campaign.mjs` follows the Godot driver `canto_campaign_driver.gd` on `/?seed=11&layout=4&test`:

1. It presses New Game on the title screen.
2. It takes the same route: the sword, the puddle and the sea edge in Z0, then the trail east and north through Z1a–Z1c, Z2, Z3 and Z4, and south into Z5. In each zone it enters the trigger area and checks the landmark.
3. It advances every dialogue line and takes the first option at each choice.
4. At the fire in Z5 (T15), the story sends the player to sign in. The test creates an account, names the guild on the guild screen, and is returned to the story.
5. It plays the five contracts from the hunt gate. In each, it presses Embark on the prep panel and plays the recorded commands of the P15 baseline (`p15-baseline/campaign/campaign.jsonl`, seed 11) with the expedition buttons.

Walking between points uses the `window.lunaCampaign` test hook (teleport, interact, exit). It goes through the same step handler as the keyboard, so areas, exits and their flag gates apply.

`layout=4` is the layout the Godot campaign check uses (`validate_canto_campaign.py` runs it with `-Dlunadust.review.cantoLayout=4`). With the shipped default (13), the same commands leave the recorded route at the first room choice of `quest_ruins`. The worker also sets the timed Ossuary clock for each command and journals it, so a reload replays the run at the times it was first answered.

## Results

| Check | Result |
|---|---|
| Prologue | 15 triggers in order: t01_wake … t15_fire, in 5.6 s of test time |
| Flags after the prologue | FLAG_WOKE, FLAG_GEAR, FLAG_JOURNAL, FLAG_SEA_SEEN, FLAG_COURT_CHECKED, FLAG_MET_PAIR, FLAG_SHARD, FLAG_PASSAGE_CHECKED, FLAG_MERCHANT, FLAG_FIRE_LIT, FLAG_GUILD_NAMED |
| Guild | Named on the Java service through the sign-in and guild screens; the story resumed at the hearth with `prologue_named` |
| Ending | `dlg_ending`, `dlg_epilogue` and `dlg_hook` played after the Tidewarden contract |

| Contract | Party | Commands | Events shown | Equals baseline | Ending |
|---|---|---|---|---|---|
| canto1:quest_ruins | knight, rogue, barber-surgeon, dustreader | 12 | 36 | yes | full_extraction |
| canto1:quest_ruins_well | knight, rogue, barber-surgeon, dustreader | 52 | 268 | yes | full_extraction |
| canto1:moonwatch_beast | knight, barber-surgeon, dustreader | 33 | 139 | yes | full_extraction |
| canto1:tide_eye_matriarch | knight, barber-surgeon, dustreader | 32 | 126 | yes | full_extraction |
| canto1:tidewarden | knight, barber-surgeon, dustreader | 35 | 171 | yes | full_extraction |

The party for each contract is the ready roster, as on desktop. The rogue is lost in `quest_ruins_well` in the baseline as well, so contracts 3–5 go with three. The `rules-check` step of `validate_local.py` replays the same traces and matches their state hashes (`MATCH campaign/…`).

## Files

| File | Content |
|---|---|
| [`e2e-campaign.json`](e2e-campaign.json) | Trigger order, flags, each contract's result and the ending dialogues |
| [`unit-tests.txt`](unit-tests.txt) | Vitest: 32 tests, including the trigger order and the zone geometry (`src/play/story.test.ts`) |
| `campaign-z0-wake.png`, `campaign-z4-approach.png` | The cliff and the poor quarter on the tiled ground |
| `campaign-z5-cold.png`, `campaign-z5-hearth-lit.png` | The guild hall before and after T15 |
| `campaign-*-combat.png` | A contract fight on the expedition surface |
| `campaign-tidewarden-ending.png` | The ending dialogue over the quarter |

## Not covered by this PR

#445 stays open for the art pass and the following:

- Phaser scenes with character, enemy and boss art, including the grotto behind the Tidewarden ending;
- the polygon terrain of the cliff and quarter zones, and NPC art (NPCs are shown as markers);
- audio and transitions;
- the timed Ossuary station display.
