# R-3 — Turn-based combat flow and visual feedback: research note

> Issue: [#12](https://github.com/TronkIshere/Luna-Dust/issues/12) `P1-GD-R3` · Studied 2026-11-22 · Area: [RESEARCH_AND_REFERENCE_PLAN.md §4 R-3](../planning/RESEARCH_AND_REFERENCE_PLAN.md#r-3-turn-based-combat-and-visual-feedback) · Template: [§3](../planning/RESEARCH_AND_REFERENCE_PLAN.md#3-research-record-template).
> **Status of this note:** research input only. Every recommendation is input to ADR-01 ([#30](https://github.com/TronkIshere/Luna-Dust/issues/30)), ADR-03 ([#32](https://github.com/TronkIshere/Luna-Dust/issues/32)) or the architecture baseline ([#37](https://github.com/TronkIshere/Luna-Dust/issues/37)). **Nothing here is a decision.** ADR-01, ADR-02, ADR-03 and ADR-07 stay OPEN.
> Builds on [R-1](R-1_GODOT_ARCHITECTURE.md) (REC-3 presentation bus carries domain events; REC-4 combat flow as an explicit transition table) and [R-2](R-2_RPG_SYSTEMS.md) (§3 truth vs. presented `Intent`, status tick phases). Those points are referenced here, not repeated.

## 0. Method and conventions

- Sources: only the four R-3 references marked **VERIFIED** in [§4](../planning/RESEARCH_AND_REFERENCE_PLAN.md#r-3-turn-based-combat-and-visual-feedback), at the commit listed there. Files were read read-only through `gh api repos/OWNER/REPO/contents/PATH?ref=SHA` on 2026-11-22. No forks, issues or PRs on external projects.
- Citation format: `owner/repo@commit:path`. Short prefixes used below: `GDQ` = `gdquest-demos/godot-open-rpg@d59f2f71bc04`, `CF` = `Cute-Fame-Studio/3D-TurnBasedCombat@4d384b83ce47`, `DEMO` = `godotengine/godot-demo-projects@b761b4cd5718`, `DOCS` = `godotengine/godot-docs@0f8142bf7252`. No newer commit was used.
- All four references are permissive (MIT; godot-docs is CC BY 3.0). None is study-only. Still, **no code is reproduced in this repository**: the note names engine APIs and describes structure only. Adapting any permissive code later needs team approval and attribution (§1).
- Nothing was run. Behaviour described as a "risk" is read from the source, not observed.

## 1. Answers to the R-3 questions

| # | R-3 question | Answer (short) | Evidence |
|---|---|---|---|
| Q1 | Turn order and action resolution | Three shapes seen. GDQ: two-phase rounds (every unit picks, then actions run sorted by `speed`); the next actor is recomputed from live units each step, so a dead unit is skipped for free. DEMO: a rotating queue (pop front, push back). CF: a fixed `players + enemies` array walked by a modulo index, with defeated units erased mid-round. All three resolve the action inline in the acting node. | `GDQ:src/combat/combat.gd` (`next_round`, `_get_next_actor`), `GDQ:src/combat/battlers/battler_roster.gd`; `DEMO:2d/role_playing_game/combat/turn_queue.gd`; `CF:battle-manager/battlemanager.gd` (`start_next_turn`, `end_turn`) |
| Q2 | Enemy intent telegraphing | No reference shows an intent. GDQ is the only one where the enemy choice exists **before** the player acts (AI fills `cached_action` at round start), which is the data a telegraph needs. CF and DEMO pick at turn time, so there is nothing to show in advance. The truth/presented split for Luna Dust is R-2 §3 and E-05. | `GDQ:src/combat/combat_ai_random.gd`, `GDQ:src/combat/combat.gd` (`next_round`); `CF:battle-manager/ai_manager.gd` (`choose_target`); `DEMO:2d/role_playing_game/combat/combatants/opponent.gd` |
| Q3 | Skill execution pipelines | GDQ: each `BattlerAction` subclass has one `execute()` coroutine that mixes tweens, timers and the hit. CF: `use_skill` branches on effect type and waits on timers; damage arrives from an animation callback. DEMO: one method per action (`attack`, `defend`, `flee`). None separates "decide" from "show". | `GDQ:src/combat/actions/battler_action_attack.gd`; `CF:battle-manager/scripts/battler_scripts/battler.gd` (`use_skill`, `attack_anim`); `DEMO:2d/role_playing_game/combat/combatants/combatant.gd` |
| Q4 | Damage and status resolution | GDQ: a `BattlerHit` value object (damage, hit chance) applied by `take_hit`, which emits `hit_received(value)` or `hit_missed` **after** resolving. CF: `damage_calculation` reads status hit chance, rolls, applies defence, a ×1.5 "Weakness" status, then an awaited counter-attack; statuses tick in `end_turn`. DEMO: `Health.take_damage` with armour. All roll with the global `randf()`/`randi()`. | `GDQ:src/combat/actions/battler_hit.gd`, `GDQ:src/combat/battlers/battler.gd`; `CF:battle-manager/battlemanager.gd` (`damage_calculation`), `CF:…/battler.gd` (`take_damage`); `DEMO:2d/role_playing_game/combat/combatants/health.gd` |
| Q5 | Animation sync with already-resolved outcomes (signals, `await`) | DEMO and GDQ's `take_hit` show the right half: the value is resolved, then a signal drives animation and labels. The wrong half is common: GDQ applies damage after awaited tweens; CF applies damage from an animation hit-point callback and guards against double calls with flags and a timeout. Godot gives the needed primitives: `await` on `Tween.finished`, `AnimationMixer.animation_finished`, `SceneTreeTimer.timeout`; "Call Method" tracks, deferred by default. See §3. | `DEMO:…/combatant.gd`; `GDQ:…/battler.gd`, `GDQ:src/combat/battlers/battler_anim.gd`; `CF:…/battlemanager.gd` (`_on_anim_damage`); `DOCS:classes/class_tween.rst`, `DOCS:classes/class_animationmixer.rst` (`callback_mode_method`) |
| Q6 | Combat state transitions | All implicit. GDQ chains `call_deferred` calls (`next_round` → `_select_next_player_action` → `_play_next_action` → `_on_combat_finished`). DEMO recurses `play_turn` on `await turn_finished`. CF uses flags (`is_animating`, `skip_turn`, `damage_processed_this_turn`). None has a transition table; R-1 REC-4 already proposes one, and these sources show why. | `GDQ:src/combat/combat.gd`; `DEMO:…/turn_queue.gd`; `CF:…/battlemanager.gd` |
| Q7 | Hit feedback, hit-stop, camera shake, floating numbers | Floating numbers: GDQ (`Label` + one `Tween` for rise and fade, freed in a `tween_callback`), CF (`RichTextLabel` with BBCode prefixes for crit/weakness/miss). **No reference implements hit-stop or camera shake**; the toolkit (§4) builds them from documented primitives. | `GDQ:src/combat/ui/effect_labels/ui_damage_label.gd`, `GDQ:…/ui_effect_label_builder.gd`; `CF:battle-manager/scripts/damage_number.gd`; `DOCS:classes/class_camera2d.rst`, `DOCS:classes/class_engine.rst` |
| Q8 | Particles and shaders; death and impact animations | Impact: GDQ plays `hurt` on `hit_received`; DEMO starts a `take_damage` AnimationTree state. Death: GDQ plays `die` on `health_depleted`; CF tweens scale/transparency to zero, then `queue_free`. Shaders: DEMO sprite shaders give silhouette (flash), outline (target) and disintegrate (death) as `canvas_item` uniforms. Particles: `GPUParticles2D` with `one_shot`, explosiveness, `finished`, fixed seed. | `GDQ:…/battler_anim.gd`; `DEMO:…/combatant.gd`, `DEMO:2d/sprite_shaders/shaders/silouette.gdshader`, `…/outline.gdshader`, `…/dissintegrate.gdshader`, `DEMO:2d/particles/particles.tscn`; `CF:…/battler.gd` (`_fade_and_remove`); `DOCS:classes/class_gpuparticles2d.rst`, `DOCS:tutorials/2d/particle_systems_2d.rst` |
| Q9 | Fast-forward and skip | Only CF has fast-forward: a `speed_multiplier` applied by hand per call site. It is applied twice to movement (duration ÷ speed **and** `Tween.set_speed_scale`) and not at all to the attack-length timer, so timing is inconsistent across modes. No reference has skip. Godot offers one global knob (`Engine.time_scale`, not audio) and per-object ones (`Tween.set_speed_scale`, `AnimationPlayer.speed_scale`, `create_timer(..., ignore_time_scale)`); `Tween.custom_step` with a large delta ends a tween at once. | `CF:…/battlemanager.gd` (`_input`, `end_turn`), `CF:…/battler.gd` (`advance_to_target`, `attack_anim`); `DEMO:2d/tween/main.gd` (`speed_changed`); `DOCS:classes/class_engine.rst`, `DOCS:classes/class_tween.rst`, `DOCS:classes/class_scenetree.rst`, `DOCS:classes/class_animationplayer.rst` |

## 2. Research records (RESEARCH_AND_REFERENCE_PLAN §3 template)

### 2.1 GDQuest Godot Open RPG

```
Reference: Godot Open RPG — https://github.com/gdquest-demos/godot-open-rpg
Verified on 2026-11-22: MIT / 2026-10-13 / Godot 4.7, GL Compatibility / d59f2f71bc04
```

**Modules and files studied (actual paths):** `src/combat/combat.gd`, `src/combat/combat_arena.gd`, `src/combat/combat_ai_random.gd`, `src/combat/battlers/battler.gd`, `src/combat/battlers/battler_roster.gd`, `src/combat/battlers/battler_anim.gd`, `src/combat/actions/battler_hit.gd`, `src/combat/actions/battler_action_attack.gd`, `src/combat/ui/effect_labels/ui_effect_label_builder.gd`, `src/combat/ui/effect_labels/ui_damage_label.gd`. (R-1 §2.3 and R-2 §2.1 covered the bus, UI and stats; not repeated.)

| Pattern | Learn | Do not copy (and why) |
|---|---|---|
| Two-phase round: all units choose, then act sorted by speed; next actor recomputed from `is_active` units each step | Death before a unit's turn needs no special case: it is simply not "ready to act" (E-03 case 2) | Sort is by `speed` only, with no tie-break; equal speeds give an unspecified order. Luna Dust needs a total order (speed, then a stable ID) for determinism (PROJECT_CONTEXT §4.2). |
| `take_hit` resolves, then emits `hit_received(value)` / `hit_missed`; `BattlerAnim` and `UIEffectLabelBuilder` only listen | Presenters consume a **resolved value** and never compute it: the presentation half of the pattern (§3) | The resolution itself runs after the attacker's awaited tweens and timers in `execute()`: the outcome waits on presentation. |
| Floating label: `Label`, one `Tween` (rise, then parallel fade with a delay), `tween_callback(queue_free)` | Self-freeing feedback nodes; colours by sign (damage vs heal) | The rise angle uses the **global** `randf_range`, the same RNG that rolls hits in `BattlerHit.is_successful`. Showing or hiding labels shifts later hit rolls (failure mode FM-6). |
| AI chooses at round start into `cached_action` | The enemy decision exists before the player acts: the hook a telegraph needs | The choice is a live `BattlerAction` object on a node, not a payload; there is no distorted/presented form (R-2 §3, E-05). |
| Combat end checked at the start of each `_play_next_action` (deferred one frame after the actor's turn) | Victory or defeat is checked between actions, so an action is never cut in half | The `die` animation is not awaited before the end-of-combat fade starts; there is no rule for "death animation still playing" (FM-3). |

**Applicability to Luna Dust:** medium. The listener-side presenters transfer; the action coroutine does not.
**Recommended decision(s):** REC-1, REC-3, REC-6 (§6).
**Open doubts → experiments:** presentation RNG isolation → **E-04** (a); death animation vs. combat end → **E-03** (a) case 4, **E-04** (b).

### 2.2 3D Turn-Based Combat template (Cute Fame Studio)

```
Reference: 3D Turn-Based Combat — https://github.com/Cute-Fame-Studio/3D-TurnBasedCombat
Verified on 2026-11-22: MIT / 2026-04-13 / Godot 4.6, Forward Plus / 4d384b83ce47
```

**Modules and files studied (actual paths):** `battle-manager/battlemanager.gd`, `battle-manager/ai_manager.gd`, `battle-manager/scripts/battler_scripts/battler.gd`, `battle-manager/scripts/damage_number.gd`, `battle-manager/battlehud/battle_text_display.gd`, `assets/globals/signal_bus.gd`, `assets/globals/battle-settings/GlobalBattleSettings.gd`. Read for logic patterns only (it is 3D).

| Pattern | Learn | Do not copy (and why) |
|---|---|---|
| Damage applied from an animation hit-point callback (`apply_animation_effects` → `anim_damage` → `_on_anim_damage`) | Hit timing belongs to the animation: the moment the label, flash and shake should fire | The **outcome** depends on the animation firing. A second `_on_anim_damage` with its own guard sits in `battler.gd` (no connection to it was found in the files read); double processing in the manager is prevented by flags (`damage_processed_this_turn`, clearing `queued_action`), and a turn-timeout watchdog (`_start_turn_timeout`, declared but not called from the code read) would force the turn on with no damage. FM-1, FM-2. |
| Callers wait for a timer of the animation's length (`_current_attack_duration + 0.12`) plus two frames "for the damage callback" | Reading the clip length from the AnimationPlayer gives a real duration | Waiting by guessed time is a race: a slower frame or a different speed changes the order of damage and turn end. That timer is not scaled by `speed_multiplier`, while movement is scaled twice. FM-5. |
| Fast-forward key (hold or toggle) setting `speed_multiplier` | Players expect a hold-to-speed-up key | Speed is passed by hand to each tween and timer; any call site that forgets it drifts. One presentation clock is safer (REC-4). |
| Defeated enemy erased from `turn_order` inside `take_damage`, again in `cleanup_defeated_enemies`, then `current_turn + 1` | Removal of dead units must be explicit | Erasing from an array while a modulo index points into it can skip the next unit or repeat one. FM-4, E-03 case 2. |
| `DamageNumber`: `RichTextLabel` with BBCode prefixes (crit, weakness, miss) | One label type covers damage, crit, miss and status text | `_process` calls `_fade_out()` while `started_fade` is false, and nothing sets it to true: a new Tween is created every frame. FM-7. |
| Signal-only `SignalBus` autoload (targeting and counter signals) | Same idea as R-1 §2.3 | Carries `Battler` nodes, not IDs (R-1 REC-3). |

**Applicability to Luna Dust:** low for architecture; high as a catalogue of failure modes.
**Recommended decision(s):** REC-2, REC-4, REC-5 (§6).
**Open doubts → experiments:** event-driven hit timing without outcome coupling → **E-04** (a), (b); turn order after mid-round removal → **E-03** (a) cases 2–4.

### 2.3 Godot demo projects (official)

```
Reference: Godot demo projects — https://github.com/godotengine/godot-demo-projects
Verified on 2026-11-22: MIT / 2026-10-08 / Godot 4.7 / b761b4cd5718
```

**Modules and files studied (actual paths):** `2d/role_playing_game/combat/turn_queue.gd`, `2d/role_playing_game/combat/combat.gd`, `2d/role_playing_game/combat/combatants/combatant.gd`, `2d/role_playing_game/combat/combatants/health.gd`, `2d/role_playing_game/combat/combatants/opponent.gd`, `2d/role_playing_game/combat/interface/ui.gd`, `2d/tween/main.gd`, `2d/sprite_shaders/shaders/silouette.gdshader`, `2d/sprite_shaders/shaders/outline.gdshader`, `2d/sprite_shaders/shaders/dissintegrate.gdshader`, `2d/particles/particles.tscn` (properties only); file list of `2d/screen_space_shaders/shaders/`.

| Pattern | Learn | Do not copy (and why) |
|---|---|---|
| `Combatant.attack` changes health first, then starts the `take_damage` AnimationTree state and ends the turn without awaiting it | The simplest "resolve, then show": the animation cannot change or delay the outcome | Fire-and-forget means nothing orders the animations; the next turn may start while the hit is still playing. Luna Dust wants ordered replay (§3). |
| UI health bars connected to `health_changed` | Presentation as a pure listener | The signal carries a raw float from a node, not an event with an ID. |
| `TurnQueue` rotating queue awaiting `turn_finished` | A minimal turn loop | `remove()` exists but is never called; death ends the whole fight (1 vs 1 only). `Health.take_damage` adds armour back to life, so armour larger than damage heals. |
| Tween demo: `set_speed_scale`, `pause`/`play`, `kill`, `tween_callback`, `tween_method`, `parallel()` | All tween controls a feedback layer needs, including a live speed slider | Demo UI wiring only. |
| Sprite shaders: silhouette (`uniform vec4 modulate`), outline (`outline_width`, `outline_color`), disintegrate (`amount`) | Hit flash, target outline and death dissolve are each one `canvas_item` shader driven by **one uniform** a Tween can animate | Disintegrate uses a fixed hash noise; fine visually but not tuned for 16×16 sprites (E-06). |
| `particles.tscn`: many `GPUParticles2D` with `preprocess`, one with `explosiveness = 1.0`, none `one_shot` | Particle setup per effect, saved as scenes | Ambient emitters only; impact bursts need `one_shot` (DOCS). |

**Applicability to Luna Dust:** high for primitives, low for flow.
**Recommended decision(s):** REC-3, REC-5 (§6).
**Open doubts → experiments:** ordered replay vs. fire-and-forget → **E-04** (b).

### 2.4 Godot documentation (engine reference)

```
Reference: Godot docs — https://github.com/godotengine/godot-docs
Verified on 2026-11-22: CC BY 3.0 / 2026-11-22 / Godot 4.x / 0f8142bf7252
```

**Modules and files studied (actual paths):** `tutorials/animation/introduction.rst`, `tutorials/animation/animation_tree.rst`, `tutorials/2d/particle_systems_2d.rst`, `tutorials/shaders/shader_reference/canvas_item_shader.rst`, `classes/class_tween.rst`, `classes/class_engine.rst`, `classes/class_scenetree.rst`, `classes/class_animationplayer.rst`, `classes/class_animationmixer.rst`, `classes/class_camera2d.rst`, `classes/class_gpuparticles2d.rst`, `classes/class_canvasitem.rst`.

| Pattern | Learn | Do not copy (and why) |
|---|---|---|
| `Engine.time_scale` | One global speed knob | It does not change audio speed and makes physics less precise above 1.0; it also slows UI. Prefer per-presenter speed (REC-4). |
| `SceneTree.create_timer(time, process_always, process_in_physics, ignore_time_scale)`; `Tween.set_ignore_time_scale` | Timers and tweens can opt out of the global scale (e.g., to end a hit-stop) | — |
| `Tween.set_speed_scale`, `kill`, `custom_step(delta)`, `finished` (never emitted for infinite loops) | `custom_step` with a delta longer than the tween ends it at once: a clean **skip** | Awaiting `finished` on a looping tween never returns: a hang (FM-8). |
| `AnimationPlayer.speed_scale` (0 = does not advance); `AnimationMixer.advance()`; `animation_finished` | Per-unit freeze (hit-stop) and manual stepping | — |
| `AnimationMixer.callback_mode_method`: deferred by default (calls batched after the frame, to avoid deleting nodes mid-animation), or immediate | Hit-point "Call Method" tracks are safe for **timing** cues | Using them to apply outcomes couples rules to frame timing (as CF does). |
| AnimationTree: state-machine `playback.travel`, `OneShot` request fire/abort | Hurt/attack one-shots over an idle state; abort for skip | — |
| `Camera2D.offset` (separate from position), smoothing, process callback | Shake by animating `offset` keeps the camera's real position for the follow logic | — |
| `GPUParticles2D`: `one_shot`, `emitting`, `finished`, `restart(keep_seed)`, `seed`/`use_fixed_seed`, `fixed_fps`, `speed_scale`; tutorial: explosiveness, preprocess | Impact bursts as one-shot, explosive emitters; a fixed seed gives repeatable visuals for E-04 captures | `finished` on one-shot emitters can lag (GPU); never gate the next event on it. |
| `canvas_item` shader: `COLOR` already multiplied by `modulate`/`self_modulate`; `TIME` is global engine time; `hint_screen_texture` for screen reads | A flash can be a plain `modulate` tween; shaders only when a silhouette or dissolve is needed | Effects keyed on `TIME` do not follow skip or speed; drive them with a uniform. |

**Applicability to Luna Dust:** high; these are the primitives of §4.
**Recommended decision(s):** REC-4, REC-5 (§6).
**Open doubts → experiments:** global vs. per-presenter speed at 4× and skip → **E-04** (a).

## 3. "Rules resolve, presentation replays": the pattern

**Definition.** The rules side (local session or Java, per ADR-01) resolves a command completely and returns an **ordered list of domain events** plus the new state (or its hash). The client's presentation layer replays that list in order. It awaits animations only to pace the replay. It never reads an RNG used by rules, never mutates rules state and never decides what happens next. The outcome is final before the first frame of animation.

**Cited implementations** (both partial; neither has an ordered event list):

| # | Implementation | What it shows | Where it stops short |
|---|---|---|---|
| 1 | `DEMO:2d/role_playing_game/combat/combatants/combatant.gd` (`attack`, `take_damage`) with `DEMO:…/health.gd` and `DEMO:…/interface/ui.gd` | Health is changed first; only then the `take_damage` animation state starts and the UI bar updates from `health_changed`. The animation cannot affect the result. | Animations are fire-and-forget, so replay order is not guaranteed. |
| 2 | `GDQ:src/combat/battlers/battler.gd` (`take_hit` → `hit_received`/`hit_missed`/`health_depleted`) with `GDQ:src/combat/battlers/battler_anim.gd` and `GDQ:src/combat/ui/effect_labels/ui_effect_label_builder.gd` | Presenters (hurt/die animation, damage label) listen to signals carrying the **resolved** value. | The hit is resolved inside the attacker's `execute()` coroutine, after awaited tweens; the label consumes the rules RNG. |
| counter-example | `CF:battle-manager/battlemanager.gd` (`_on_anim_damage`) | The opposite: the animation's hit point triggers resolution. | Needs duplicate guards and a watchdog; §5 FM-1/FM-2. |

**Shape for Luna Dust (proposal, input to ADR-03 and the baseline):**

1. A session (local or remote, PROJECT_CONTEXT) accepts a command and returns `events[]`, each with a monotonically increasing `seq`, a type and IDs only (no nodes), e.g., `ActionStarted`, `HitResolved {target_id, amount, crit}`, `StatusApplied`, `UnitDied`, `TurnEnded`, `CombatEnded`. Names and fields are examples for ADR-03, not a contract.
2. A client `EventPlayer` (one per combat scene) keeps a FIFO queue, takes one event, calls the presenter registered for its type, and `await`s the presenter's coroutine. Presenters are scene nodes (R-1 REC-2) that only animate.
3. A presenter may cue sub-effects at an animation hit point (Call Method track or `Tween` callback) — label, flash, shake, particles — but the values it shows come from the event.
4. Speed and skip act only on the `EventPlayer` and its presenters (§4 last rows). Skip finishes the current presenter (`Tween.custom_step`, `AnimationMixer.advance`, abort one-shots) and applies each remaining event's end-pose (HP bar value, corpse sprite) without animation.
5. Input is enabled when the **rules state** says it is the player's turn **and** the queue is drained. The rules never wait for the client.

This works under every ADR-01 option, because only the producer of `events[]` changes (A: Java; B: Godot rules core + Java validation; C: Java + preview mirror). It is the concrete form of R-1 REC-3.

## 4. Feedback toolkit (Godot primitives per effect)

All effects are presentation only: they read event fields and use a presentation-owned RNG (never the global one). Sources: `DOCS` class pages listed in §2.4 unless noted.

| Effect | Godot primitive(s) | How it is driven | Reference seen |
|---|---|---|---|
| Impact / hurt animation | `AnimationPlayer` clip, or AnimationTree `OneShot` / state-machine `travel` | Started by the presenter for `HitResolved` | `GDQ:…/battler_anim.gd` (`hurt`), `DEMO:…/combatant.gd` (`take_damage` state) |
| Hit point timing cue | "Call Method" track (`callback_mode_method` deferred) or `Tween.tween_callback` | Fires label/flash/shake at the frame of impact; **never** applies damage | `CF:…/battler.gd` (`apply_animation_effects`, as a counter-example) |
| Hit flash | `CanvasItem.modulate`/`self_modulate` tween; or `canvas_item` shader uniform (silhouette) | Tween to white and back, ~2 frames at 60 fps (to be tuned in E-04) | `DEMO:2d/sprite_shaders/shaders/silouette.gdshader` |
| Hit-stop | `AnimationPlayer.speed_scale = 0` on attacker and target for N ms, restored by `create_timer(..., ignore_time_scale = true)`; `Engine.time_scale` only if the whole scene must freeze | Duration from the event (e.g., larger on crit) | none; built from DOCS |
| Camera shake | `Camera2D.offset` animated by a `Tween` or per-frame noise with decay | Amplitude from event (crit, kill); random from a presentation RNG; off in accessibility settings | none; built from DOCS (R-1 §2.6 for camera framing) |
| Floating numbers | `Label` (or `RichTextLabel` for crit/miss text) + one `Tween` (position + `modulate:a`) + `tween_callback(queue_free)` | Value and type from the event | `GDQ:src/combat/ui/effect_labels/ui_damage_label.gd`, `CF:battle-manager/scripts/damage_number.gd` |
| Impact particles | `GPUParticles2D` `one_shot = true`, explosiveness 1.0, `restart()`; fixed seed for captures | Spawned at the target's anchor | `DEMO:2d/particles/particles.tscn`, `DOCS:tutorials/2d/particle_systems_2d.rst` |
| Target / selection outline | `canvas_item` outline shader (`outline_width`, `outline_color`) | UI state, not an event | `DEMO:2d/sprite_shaders/shaders/outline.gdshader` |
| Death animation | `die` clip, or dissolve shader uniform / `modulate:a` + scale tween, then hide (free only at combat end) | `UnitDied` event; the corpse stays until the queue is drained | `GDQ:…/battler_anim.gd` (`die`), `DEMO:2d/sprite_shaders/shaders/dissintegrate.gdshader`, `CF:…/battler.gd` (`_fade_and_remove`) |
| Status icons / text | `Label`/`TextureRect` in the shared Theme; fade tween | `StatusApplied`/`StatusExpired`; only presented fields (E-05) | `CF:battle-manager/battlehud/battle_text_display.gd` (fade in/hold/out tween) |
| Screen post-effect (low HP, stress) | `canvas_item` shader with `hint_screen_texture` on a full-screen `ColorRect` | State-driven, not per hit; cost measured in E-06 | `DEMO:2d/screen_space_shaders/shaders/` (R-1 §2.1 vignette) |
| Combat enter/exit | Fade overlay `cover`/`clear` (R-1 §2.3), UI `AnimationPlayer` fade | `CombatStarted`/`CombatEnded` | `GDQ:src/combat/combat.gd` (`setup`, `_on_combat_finished`) |
| Fast-forward | `Tween.set_speed_scale`, `AnimationPlayer.speed_scale`, `GPUParticles2D.speed_scale`, timers scaled from **one** presentation speed value | Player setting / hold key | `CF:…/battlemanager.gd` (as a counter-example), `DEMO:2d/tween/main.gd` |
| Skip | `Tween.custom_step(large delta)` or `kill` + set end values; `AnimationMixer.advance`; OneShot abort; drain queue | Player input | none; built from DOCS |

## 5. Failure modes (input to E-03 / E-04 test cases)

| ID | Failure mode | Seen in | Test case it feeds |
|---|---|---|---|
| FM-1 | **Dropped outcome:** resolution triggered by an animation callback never fires (missing clip, interrupted animation), so the turn ends with no damage, or a watchdog forces it on | `CF:battle-manager/battlemanager.gd` (`_on_anim_damage`, `_start_turn_timeout`, `force_turn_advance`) | E-04 (b): every event ID exactly once in effects on/off/4×/skip; E-04 (a) identical hash |
| FM-2 | **Duplicated outcome:** a re-fired hit point (or a second handler) would apply damage twice; prevented only by ad-hoc flags | `CF:…/battlemanager.gd` (`damage_processed_this_turn`), `CF:…/battler.gd` (`_on_anim_damage` clears `queued_action`) | E-04 (b) duplicate check on `seq` |
| FM-3 | **Death mid-animation:** a unit dies (or combat ends) while its hurt/attack animation or a counter-attack is still playing; nodes freed while awaited | `GDQ:src/combat/combat.gd` (end checked without awaiting `die`), `DEMO:…/combat.gd` (`_on_combatant_death` ends combat at once), `CF:…/battler.gd` (`take_damage` awaits counter, then `_fade_and_remove`) | E-03 (a) cases 3, 4, 5; E-04 (b) (`UnitDied` replayed once, after its `HitResolved`) |
| FM-4 | **Turn order corrupted by removal:** dead units erased from the order array while an index points into it; skip or repeat of the next unit | `CF:…/battlemanager.gd` (`cleanup_defeated_enemies`, `end_turn`), `CF:…/battler.gd` (`take_damage` erases from `turn_order`) | E-03 (a) cases 1, 2, 8 |
| FM-5 | **Speed changes outcome or order:** guessed timers and per-call speed factors; at 4× the damage callback and turn end can swap | `CF:…/battler.gd` (`attack_anim` unscaled timer; `advance_to_target` scaled twice) | E-04 (a) 4× mode, ≥ 100 seeded runs |
| FM-6 | **Presentation consumes the rules RNG:** a visual random call shifts later rolls, so effects on vs off give different results | `GDQ:…/ui_damage_label.gd` (`randf_range`) with `GDQ:…/battler_hit.gd` (`randf`); global RNG in every reference | E-04 (a) all-on vs all-off hash |
| FM-7 | **Leaking or orphaned feedback nodes:** a tween created every frame; labels/particles left when skipping or ending combat | `CF:battle-manager/scripts/damage_number.gd` (`started_fade` never set) | E-04 skip mode: node count before/after; E-06 (b) frame time |
| FM-8 | **Hang on await:** awaiting a signal that never comes (`Tween.finished` on a looping tween, a freed node's signal, one-shot particle `finished` lag) | `DOCS:classes/class_tween.rst` (`finished`), `DOCS:classes/class_gpuparticles2d.rst` (`finished` note); `CF:…/battler.gd` (`while is_advancing` polling) | E-04: replay completes within a time bound in all four modes |
| FM-9 | **Input or command in the wrong state:** a button acts during another unit's animation or turn | `DEMO:…/interface/ui.gd` (only checks `active`), `CF:…/battlemanager.gd` (`is_animating` flag) | E-03 (a) case 7 (invalid event rejected, state unchanged) |

## 6. Recommendations (input, not decisions)

| # | Recommendation (proposal) | Maps to | Evidence |
|---|---|---|---|
| REC-1 | Combat events are **ordered, ID-only, sequence-numbered** records produced by the session; presenters receive events, never nodes. | ADR-03 (event payloads, v0 via #32); baseline (#37) | §3; GDQ/CF buses carry nodes |
| REC-2 | **Outcomes are never applied from animation callbacks.** Hit-point tracks and tween callbacks may only cue feedback. | Baseline (#37); review rule | FM-1, FM-2 (CF) |
| REC-3 | One client `EventPlayer` per combat replays the queue in order and is the only place that awaits presenters; input opens when the rules state allows **and** the queue is drained. | Baseline (#37); ADR-01 (works for A, B, C unchanged) | §3 implementations 1–2; FM-3, FM-9 |
| REC-4 | **One presentation clock:** a single speed value applied to presenter tweens, AnimationPlayers, particles and timers; no `Engine.time_scale` for fast-forward; skip via `custom_step`/`advance` + end-pose per event. | Baseline (#37); E-04 (a) | FM-5 (CF), DOCS `Engine.time_scale` notes |
| REC-5 | **Presentation randomness from its own RNG instance**, never the global one or the rules RNG; feedback nodes self-free and are cleared on skip/combat end. | Baseline (#37); ADR-07 input (determinism) | FM-6 (GDQ), FM-7 (CF) |
| REC-6 | **Turn order is rules data:** a total order (initiative, then stable unit ID) recomputed from living units, not an array edited mid-round; enemy intents are chosen before the player's turn so the presented intent (R-2 §3) can be shown. | ADR-01 (where the flow lives), ADR-03 (intent payload) | Q1, Q2; FM-4 |

## 7. Open doubts → experiments

All criteria are those agreed in [RESEARCH_AND_REFERENCE_PLAN.md §5.1](../planning/RESEARCH_AND_REFERENCE_PLAN.md#51-godot-experiments-p1).

| Doubt | Experiment | Criterion |
|---|---|---|
| Does the round/turn flow survive deaths mid-round and mid-action, retreat and invalid input with an explicit table? (FM-3, FM-4, FM-9) | E-03 | (a) cases 1–8, (b) |
| Does the event queue replay every event exactly once with effects on, off, at 4× and skipped, with an identical hash? (FM-1, FM-2, FM-5, FM-6) | E-04 | (a), (b) |
| Does skip leave no orphan nodes and never hang on an await? (FM-7, FM-8) | E-04 | (a), (b) skip mode; add node-count and time-bound checks to its test |
| Do hit-stop, shake, flash and numbers built from §4 feel good enough? | E-04 | (c) — team rubric; needs human raters, not claimed here |
| Can an intent be shown before the player acts without the client seeing the true intent? (REC-6) | E-05 | (b), (c) |
| Hit-flash/dissolve shader and screen post-effect cost on the minimum PC | E-06 | (b) |

## 8. Limitations

- No reference is a tactics game with an authoritative server; both cited implementations of §3 are partial.
- No reference implements hit-stop, camera shake, intent display or skip; those toolkit rows rest on engine documentation only.
- CF is 3D; only its logic was read. Its `.tscn` animation tracks were not opened, so which clip calls `apply_animation_effects` is inferred from the method's doc comment.
- Nothing was run; timings, feel and performance are deferred to E-04 and E-06.
