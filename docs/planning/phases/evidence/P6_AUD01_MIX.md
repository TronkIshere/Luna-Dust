# Canto I audio integration evidence

On 2026-11-27, the campaign ran the Godot 4.7.2 audio scenario against an exported Windows PCK. All 58 assertions passed. The [master-bus capture](P6_AUD01_MIX.wav) is 44.118 seconds, stereo 44.1 kHz PCM16, with peak 6698/32767 and SHA-256 `db13b33079b6b8ffbc4d620b979a792fdb709f72382b3520145b750167335350`.

| #108 check | Exported test scene result |
|---|---|
| Region and exploration | Ruins Bright and Dark selected separate arrangements. Pitch dropped music and selected the quiet bed. Tidecaves used its base water bed, added the high-tide pad and surge when supplied with the high state, and cleared the pad at low tide. |
| Safe location and scene changes | Title, prologue, Sanctuary, guild hall, memorial, bounty, credits, ending and epilogue each loaded their track. Safe-room audio selected the campfire. Returning to title cleared the prior expedition's darkness. |
| Combat and bosses | Standard combat selected its own bed. All four bosses selected their track and played the phase cue. Root-Mother switched to the licensed alternate, and the other three retained their beds with the phase cue and gain change. |
| Stress and Last Breath | Stress lowered music gain. Last Breath activated its heartbeat on the SFX bus in combat and exploration. Recovery cleared it. Affliction and clarity played their two distinct stings. |
| Public intents | Tested `attack`, `debuff`, and `other` as three sequential, distinct cues. Each changed category played once across repeated views or changes to skill and target details. Changed and withdrawn intents replaced or removed their queued cue. The pack contains all 11 source intent WAVs. |
| Accepted events and result | Checked status apply/tick, light and item cues, distinct wipe, escape and victory, permanent death, fleeing Merfolk and settlement. |
| Settings and assets | Muting each of Master, Music, SFX and Ambience via GameSettings muted the corresponding bus. The pack contained all 151 mapped world/skill/enemy/special assets, both original FLAC files and the full credit record. All 249 original source audio blobs match #353 byte for byte. |

The scenario drives representative public states and accepted events through the production audio node in the exported pack. Each scene has its own hold. The wipe and clean victory clips finish before the next result. The final victory-with-loss case includes the intentional compound mix of victory and the permanent-death cue. The current client uses it for title, loading, Sanctuary, memorial, expedition, combat and results. #113 will verify the full Canto I scene sequence, including story and Tidecaves progression from #110 and #291. Human listening and creative approval are batched at [#116](https://github.com/TronkIshere/Luna-Dust/issues/116).

From the repository root, export a Windows pack and run the scenario against it. Set `GODOT` to the existing Godot console executable before these commands.

```powershell
$folder = (Resolve-Path build).Path.Replace('\','/')
$scenario = (Resolve-Path game/tests/audio_mix_test.gd).Path.Replace('\','/')
$pack = "$folder/canto-i-audio.pck"
& $env:GODOT --headless --path game --export-pack Windows $pack
& $env:GODOT --headless --main-pack $pack --script $scenario -- "--audio-capture=$folder/canto-i-audio.wav"
```
