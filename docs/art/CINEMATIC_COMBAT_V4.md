# Cinematic Combat V4

The V4 close-up path runs for the current combat roster, including the ranked and slice encounters. The combat queue drives timing, outcomes, rank changes and Stress. The presentation uses the confirmed target and keeps the HUD in screen space.

Canto I characters use the approved designs as their identity reference. An accepted V4 action keeps its existing F01, F02 and F06 and replaces F03–F05 with three authored silhouettes. Boss rows are keyed to their phase. Reaction rows carry separate light-hit, heavy-hit and pulled poses. Older encounters use their existing body art with the same presentation path.

- The runtime [registry](../../game/assets/art/phase65/combat_v4/registry.json) identifies the source sheet, hash, packed clip and cell for every integrated action and reaction. Its art review also records registration failures and moves still using earlier body art.
- The [V3 inventory](combat_v3_manifest.json) records every gameplay ability, phase, original frame timing and appearance prompt. Each pending V4 action can be matched to that entry.
- Source sheets are under [cinematic-v4](../../art/ref/phase65/cinematic-v4). The [packer](../../tools/art/pack_cinematic_v4.py) aligns them to the approved baseline, applies the reference palette and builds color and normal atlases.

## Godot verification

```sh
python tools/art/pack_cinematic_v4.py
godot --headless --editor --path game --import
godot --headless --fixed-fps 60 --path game --script res://tests/cinematic_v4_roster_test.gd
```

For rendered evidence, run the same test with the compatibility renderer and give it an existing output directory after `--`. It captures F01, F03, F04, F05 and F06 for each registered attack, with samples from the animation timeline for GIF previews. The [High Tide fixture](../../game/tests/fixtures/cinematic_v4_high_tide.json) replays the turn-six ranked battle response from seed 2, including the two rank changes, the confirmed +3 Stress and zero HP change. The other visual cases use controlled combat fixtures.
