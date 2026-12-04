# P15 PLAY-04 evidence: audio and the loading screen

Evidence for the fourth part of [#445](https://github.com/TronkIshere/Luna-Dust/issues/445). Run on 2026-12-05 on Windows 11 with Chrome 158 and Node 26.

## What changes

- **Audio mixer.** [`web-game/src/render/audio.ts`](../../../../../web-game/src/render/audio.ts) ports `audio_mix.gd`:
  - four looping beds (Music, Ambience, Tide, Detail) that fade over 0.32 s when their file changes, plus the Last Breath heartbeat;
  - the scene beds (`SCENES`), exploration beds by region, light, safe room and tide, combat music (boss tracks, with the Root Mother variant after its phase tell), and the settlement music and stings;
  - one-shot cues per event (`EVENT_CUES`, hit results, statuses, items, light changes, boss cues, skill cues from `remaining-sfx-qa.json`) and the intent cues;
  - levels in Godot dB, scaled by the master, music, sfx and ambience settings.
- **First gesture.** Browsers start audio only after a user gesture, so the beds start on the first key press or click.
- **Where the beds come from:**
  - title → `title`;
  - local Sanctuary → `sanctuary`;
  - the story's Z0–Z4 → `prologue`, Z5 → `guild`;
  - the Tidewarden aftermath → `ending`, then `epilogue`;
  - the expedition surface → exploration, combat and result.
- **Loading screen.** [`web-game/src/render/loading.ts`](../../../../../web-game/src/render/loading.ts) ports `loading_screen.gd`. It shows the region illustration and a tip that changes every 6 s. Its bar moves only as real work finishes (the local game, the content, the map), never backwards and with no minimum time. It plays the completion cue when loading succeeds.

## Commands

```sh
python scripts/ci/validate_local.py --web-only   # typecheck, lint, format, 36 unit tests, rules build, export, build, golden replays: PASS
cd web-game
node tools/e2e-campaign.mjs --out results        # PASS, with the audio and loading checks below
node tools/e2e-play.mjs --out results            # 9/9 PASS
node tools/e2e-local.mjs --out results           # 12/12 PASS
node tools/e2e.mjs --out results                 # online suite: all PASS, no page errors
```

## Results (`e2e-campaign.json`, `audio` and `loading`)

Chrome runs with `--autoplay-policy=no-user-gesture-required` so the beds can be checked without a gesture. The page reports its beds on `<html data-audio-*>`.

| Point in the campaign | Music bed | Expected (audio_mix.gd) |
|---|---|---|
| Title | library/m01-title.mp3 | `SCENES.title` |
| Z0 cliff | library/m02-whispers-in-the-fog.ogg | `SCENES.prologue` |
| Z5 guild hall | library/m04-guild-hall.wav | `SCENES.guild` |
| quest_ruins_well, first fight (a patrol) | library/m07-combat.ogg | combat music |
| moonwatch_beast fight | library/m09-moonwatch.mp3 | `BOSS_TRACKS` |
| tide_eye_matriarch fight | library/m10-matriarch.mp3 | `BOSS_TRACKS` |
| tidewarden fight | library/m11-tidewarden.ogg | `BOSS_TRACKS` |
| Tidewarden ending dialogue | library/m19-niche.mp3 | `SCENES.ending` |

| Check | Result |
|---|---|
| One-shot cues played | 507 |
| Audio files fetched | 50, none failed |
| Loading screen on New Game | shown, with tip 1 |

## Download

The 123 audio files total 92 MB. They are shipped untranscoded because the toolchain has no encoder; there is a `shortcut:` note in `tools/export-assets.mjs`. Music and ambience stream through `<audio>`, so a session fetches only what it plays: 50 files in the whole campaign. `offline.json` leaves `generated/audio/` out and `sw.js` passes those requests straight to the network. Offline play therefore keeps working but is silent for audio not yet fetched. Transcoding to Opus is the remaining work before DEPLOY (#454).

## Not covered by this PR

#445 stays open for the rest of the presentation work:

- the art pass: lights, cinematics, status effects and boss environments, the grotto behind the ending, polygon terrain and NPC art, and the dust vial shader;
- the timed Ossuary station display;
- UI cues (hover, tab switch);
- transcoding the audio.
