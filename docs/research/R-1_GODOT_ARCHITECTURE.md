# R-1 — Godot architecture: research note

> Issue: [#10](https://github.com/TronkIshere/Luna-Dust/issues/10) `P1-GD-R1` · Studied 2026-11-22 · Area: [RESEARCH_AND_REFERENCE_PLAN.md §4 R-1](../planning/RESEARCH_AND_REFERENCE_PLAN.md#r-1-godot-architecture) · Template: [§3](../planning/RESEARCH_AND_REFERENCE_PLAN.md#3-research-record-template).
> **Status of this note:** research input only. Every "recommendation" below is input to an ADR or to the architecture baseline ([#37](https://github.com/TronkIshere/Luna-Dust/issues/37) `P1-INT-01`). **Nothing here is a decision.** ADR-01…ADR-04 stay OPEN until their decision issues close.

## 0. Method and conventions

- Sources: only the six R-1 references marked **VERIFIED** in [§4](../planning/RESEARCH_AND_REFERENCE_PLAN.md#r-1-godot-architecture), at the commit listed there. Files were read read-only through `gh api repos/OWNER/REPO/contents/PATH?ref=SHA` on 2026-11-22. No forks, issues or PRs on external projects.
- Citation format: `owner/repo@commit:path`. The commit is the 12-character SHA from §4; no newer commit was used.
- All six references are permissive (MIT; godot-docs is CC BY 3.0). None is study-only. Still, **no code is reproduced in this repository**: the note names engine APIs and describes structure only. Adapting any permissive code later needs team approval and attribution (§1).
- §4 paths are a starting set (§2). Some files beyond them were read in the same verified repositories and commits, e.g., `2d/screen_space_shaders/shaders/vignette.gdshader` (demo projects) and `src/combat/battlers/`, `src/combat/actions/`, `src/field/gamepieces/` (Open RPG). Each record lists every file read.

## 1. Answers to the R-1 questions

Each answer cites at least one verified file. Details, "learn" and "do not copy" notes are in the per-reference records (§2).

| # | R-1 question | Answer (short) | Evidence |
|---|---|---|---|
| Q1 | Project and scene organisation; node hierarchy | Organise by **feature folder**, not by file type (`src/field/`, `src/combat/`, `src/common/`), scene and script side by side. Root shape: a `Main` node with a swappable `World` child and a separate `GUI` child, so that level changes swap only the `World` children. Scenes are self-contained; dependencies are injected by the parent. | `gdquest-demos/godot-open-rpg@d59f2f71bc04:src/field/field.gd`, `…:src/combat/combat.gd`; `godotengine/godot-docs@0f8142bf7252:tutorials/best_practices/scene_organization.rst` ("Choosing a node tree structure") |
| Q2 | Autoloads: what belongs there, what must not | Autoloads fit broad-scoped systems that **own their own data** (dialogue, quests, music, screen transitions, scene routing) and pure signal buses. They must not hold other objects' data or become "manager" god-objects; prefer `static func`/`static var` or a shared Resource for helpers and shared data. Open RPG has 9 autoloads, including `Gameboard`, `GamepieceRegistry` and `Player` state, which is exactly the global-state risk the docs describe. | `godotengine/godot-docs@0f8142bf7252:tutorials/best_practices/autoloads_versus_regular_nodes.rst`; `gdquest-demos/godot-open-rpg@d59f2f71bc04:project.godot` (`[autoload]`); `godotengine/godot-demo-projects@b761b4cd5718:loading/autoload/global.gd` |
| Q3 | Signals vs. direct calls vs. event bus | "Call down, signal up": a parent calls methods on its children; children emit past-tense signals the parent connects to. A global **event bus** autoload (signals only, no state) connects distant scenes, e.g., field → combat start. Direct calls across siblings or up the tree are avoided. | `godotengine/godot-docs@0f8142bf7252:tutorials/best_practices/scene_organization.rst`; `gdquest-demos/godot-open-rpg@d59f2f71bc04:src/field/field_events.gd`, `…:src/combat/combat_events.gd` |
| Q4 | Inheritance vs. composition; component nodes; Resources as components | Both references favour **composition**: a "dumb" body node (`Gamepiece`) gets behaviour from child component nodes (controller, animation). Inheritance is used for **one shallow level** of extension (`GameboardLayer extends TileMapLayer`, `BattlerAction` subclasses). Data-only components are **Resources** with `@export` fields (`BattlerStats`, `BattlerAction`, statecharts `Guard`). | `gdquest-demos/godot-open-rpg@d59f2f71bc04:src/field/gamepieces/gamepiece.gd`, `…:src/field/gamepieces/controllers/gamepiece_controller.gd`, `…:src/combat/battlers/battler_stats.gd`, `…:src/combat/actions/battler_action.gd` |
| Q5 | State machines: node-based, code, plugin | Three verified styles: (a) **node-based FSM** with a state stack, each state a child node emitting `finished(next)` (demo); (b) **state charts** with compound/parallel/history states, Resource guards and save/restore of the active configuration (plugin, GDScript); (c) **HSM + behaviour trees** in C++/GDExtension with an explicit `add_transition(from, to, event, guard)` table and a blackboard (LimboAI). For a turn-based combat flow that must be serialisable and testable, an explicit transition table in plain code is closest to E-03's criteria; node FSMs suit per-unit presentation states. | `godotengine/godot-demo-projects@b761b4cd5718:2d/finite_state_machine/state_machine/state_machine.gd`; `derkork/godot-statecharts@76d226a3efac:addons/godot_state_charts/compound_state.gd`, `…/guard.gd`; `limbonaut/limboai@d25f87629b93:hsm/limbo_hsm.h` |
| Q6 | AnimationPlayer and AnimationTree | AnimationPlayer per visual component (battler animation, UI fades, light states); AnimationTree when a state-machine blend is needed, driven by a gameplay state through `parameters/playback` (statecharts `AnimationTreeState`). Open RPG lets an animation **signal when the hit lands** (`BattlerAnim.action_triggered`); the attack code applies damage after that await. | `gdquest-demos/godot-open-rpg@d59f2f71bc04:src/combat/battlers/battler_anim.gd`, `…:src/combat/actions/battler_action_attack.gd`; `derkork/godot-statecharts@76d226a3efac:addons/godot_state_charts/animation_tree_state.gd`; `godotengine/godot-demo-projects@b761b4cd5718:2d/lights_and_shadows/light_shadows.tscn` (4 AnimationPlayers) |
| Q7 | TileMapLayer, 2D lights and occluders, shaders, particles, camera | **TileMapLayer** per layer (Godot 4.3+ replaces the multi-layer TileMap), runtime per-cell data via `_tile_data_runtime_update`; gameplay grid derived from layers. **Lights:** `CanvasModulate` for darkness + `PointLight2D`/`DirectionalLight2D` + `LightOccluder2D`, shadow filter quality switchable at runtime. **Shaders:** `canvas_item` screen-space shaders on `hint_screen_texture` (vignette, pixelize). **Particles:** `GPUParticles2D` + `ParticleProcessMaterial`, demo on the Mobile renderer. **Camera:** a priority-based camera host with virtual cameras, tweened transitions, noise emitter for shake and `snap_to_pixel` for pixel art. | `godotengine/godot-demo-projects@b761b4cd5718:2d/dynamic_tilemap_layers/level/tile_map.gd`, `…:2d/lights_and_shadows/light_shadows.gd`, `…:2d/screen_space_shaders/shaders/vignette.gdshader`, `…:2d/particles/particles.tscn`; `gdquest-demos/godot-open-rpg@d59f2f71bc04:src/field/gameboard/gameboard_layer.gd`; `ramokz/phantom-camera@1a722d6f2df4:addons/phantom_camera/scripts/phantom_camera/phantom_camera_2d.gd`, `…/phantom_camera_noise_emitter_2d.gd`, `…/phantom_camera_host/phantom_camera_host.gd` |
| Q8 | Save/load; scene transitions; UI/gameplay separation | **Save/load:** the docs tag persistent nodes with a group and ask each for a dictionary; demos show JSON (needs `var_to_str` for Godot types), ConfigFile (any Variant); the docs also cover binary serialisation. **Transitions:** free the current scene only in a deferred call, or use `change_scene_to_file`; a fade overlay autoload on a top `CanvasLayer` covers the swap (`cover` → swap → `clear`, awaited via a `finished` signal). **UI separation:** UI is `Control` scenes that listen to bus signals and only collect the player's choice; UI never runs combat logic (Open RPG still hands the choice back by writing onto the `Battler`, see 2.3). | `godotengine/godot-docs@0f8142bf7252:tutorials/io/saving_games.rst`; `godotengine/godot-demo-projects@b761b4cd5718:loading/serialization/save_load_json.gd`, `…:loading/serialization/save_load_config_file.gd`, `…:loading/scene_changer/scene_a.gd`, `…:loading/autoload/global.gd`; `gdquest-demos/godot-open-rpg@d59f2f71bc04:src/common/screen_transitions/screen_transition.gd`, `…:src/combat/ui/ui_combat.gd` |

## 2. Research records (RESEARCH_AND_REFERENCE_PLAN §3 template)

### 2.1 Godot demo projects (official)

```
Reference: Godot demo projects — https://github.com/godotengine/godot-demo-projects
Verified on 2026-11-22: MIT / 2026-10-08 / Godot 4.7 / b761b4cd5718
```

**Modules and files studied (actual paths):** `loading/autoload/global.gd`, `loading/scene_changer/scene_a.gd`, `loading/serialization/save_load_json.gd`, `loading/serialization/save_load_config_file.gd`, `loading/runtime_save_load/runtime_save_load.gd`, `2d/finite_state_machine/state_machine/state_machine.gd`, `2d/finite_state_machine/state_machine/state.gd`, `2d/lights_and_shadows/light_shadows.gd` + `.tscn`, `2d/dynamic_tilemap_layers/level/tile_map.gd`, `2d/particles/particles.tscn` + `project.godot`, `2d/screen_space_shaders/shaders/vignette.gdshader`, `gui/control_gallery/control_gallery.tscn`.

**Patterns found, what we learn, what we must NOT copy:**

| Pattern | Learn | Do not copy (and why) |
|---|---|---|
| Deferred manual scene swap (`global.gd`): free the current scene in a `call_deferred`, load, add to root, set `current_scene` | Never free the scene from inside its own callback; this is the core of a `SceneRouter` | The demo's router is path-string based with no transition, no state hand-off and no error path. Luna Dust's router needs typed routes and a fade (see 2.3). |
| Node-based FSM with a state stack (`state_machine.gd`, `state.gd`) | Clear enter/exit/update/handle_input contract; `"previous"` pops a stack (useful for pause/stagger) | Transitions are free-form strings chosen by each state (no table, no guard), and the machine is driven by `_physics_process`. Fails E-03 (b) "every transition explicit". Fine for presentation, not for the combat flow. |
| JSON / ConfigFile saves of nodes in a group (`save_load_json.gd`, `save_load_config_file.gd`) | JSON loses Godot types (ints become floats, `Vector2` needs conversion); ConfigFile keeps Variants | Saves scrape live node state (`position`, `health`) and rebuild nodes from `preload`. Luna Dust state is owned by the rules layer/server; the client must not reconstruct outcomes from node state. No schema version either. |
| Runtime resource loading (`runtime_save_load.gd`) | How to load images/audio/scenes from user paths | Loading arbitrary user files is not needed for Canto I and widens the attack surface. |
| 2D lights + occluders (`light_shadows.tscn`: `CanvasModulate`, 3 `PointLight2D`, 1 `DirectionalLight2D`, 15 `LightOccluder2D`, light states animated by `AnimationPlayer`) | Exactly the E-06 building blocks: dark ambient, lantern radius, occluders, light states as animations | Shadow-filter cycling is a debug toy; E-06 must pick one quality per renderer and measure it. |
| `TileMapLayer` subclass with runtime tile data (`tile_map.gd`) | One node per layer; per-cell runtime overrides (collision removal) without editing the TileSet | `_process`-driven alpha fade on the whole layer; a Tween is simpler. |
| GPU particles (`particles.tscn`: 17 `GPUParticles2D`, Mobile renderer) | Particles as self-contained scenes with their own material | Renderer choice is copied from a demo, not measured: it is an E-06 finding (§5.0). |
| Screen-space `canvas_item` shader (`vignette.gdshader`) | Post-effects via `hint_screen_texture`; mipmap blur | Screen-texture reads cost a copy per frame; measure on the minimum PC before stacking fog + vignette. |
| Control gallery (`control_gallery.tscn`: 45 `theme_override_constants`, 2 `Theme`) | Inventory of built-in Controls | Per-node theme overrides scatter styling. Luna Dust uses **one shared Theme** (TECHNICAL_ARCHITECTURE §2). |

**Applicability to Luna Dust:** high for engine idioms (scene swap, lights, TileMapLayer, particles). Low for architecture: these are single-feature demos.
**Recommended decision(s):** REC-4, REC-5 below (architecture baseline).
**Open doubts → experiments:** renderer and shader cost → **E-06** (c)/(b); explicit transitions vs. node FSM → **E-03** (b).

### 2.2 Godot documentation, best practices

```
Reference: Godot documentation — https://github.com/godotengine/godot-docs (site https://docs.godotengine.org)
Verified on 2026-11-22: CC BY 3.0 / 2026-11-22 / Godot 4.x master docs / 0f8142bf7252
```

**Modules and files studied (actual paths):** `tutorials/best_practices/scene_organization.rst`, `tutorials/best_practices/autoloads_versus_regular_nodes.rst`, `tutorials/best_practices/data_preferences.rst`, `tutorials/io/saving_games.rst`.

| Pattern | Learn | Do not copy (and why) |
|---|---|---|
| Loose coupling; dependency injection by the parent (signal, Callable, node reference, NodePath) | Scenes keep what they need inside; signals "respond to" behaviour, method calls "start" it | Text is CC BY 3.0: paraphrase; quote only with attribution. |
| `Main` → `World` + `GUI` tree; swap `World` children on level change | Persistent GUI and router survive level swaps without being autoloads | The docs suggest the GUI may be a singleton; Luna Dust keeps game UI scene-local except the transition overlay. |
| Autoload only for systems that own their data (quest, dialogue); otherwise `static func`/`static var` or a shared Resource | A short, checkable rule for code review | "Manager" autoloads that mutate other scenes' data, which the docs warn against. |
| Array vs. Dictionary vs. Object cost (`data_preferences.rst`) | Typed arrays and dictionaries are cheap; Objects cost more | Micro-optimisation is not a P1 concern. |
| "Persist" group + per-node `save()` dictionary + JSON lines (`saving_games.rst`) | Versioned, line-per-object text is diffable | Node-scraping saves (same reason as 2.1). From Canto I the server holds state; the client caches only settings (TECHNICAL_ARCHITECTURE §2). |

**Applicability:** high; these are the official conventions our review checklist can cite.
**Recommended decision(s):** REC-1, REC-2 below.
**Open doubts → experiments:** none new; the autoload rule is checked during **E-01** code review (criterion c, readability rubric).

### 2.3 GDQuest Godot Open RPG

```
Reference: Godot Open RPG — https://github.com/gdquest-demos/godot-open-rpg
Verified on 2026-11-22: MIT / 2026-10-13 / Godot 4.7, GL Compatibility / d59f2f71bc04
```

**Modules and files studied (actual paths):** `project.godot`, `src/field/field.gd`, `src/field/field_events.gd`, `src/combat/combat_events.gd`, `src/combat/combat.gd`, `src/combat/ui/ui_combat.gd`, `src/combat/battlers/battler_anim.gd`, `src/combat/battlers/battler_stats.gd`, `src/combat/actions/battler_action.gd`, `src/combat/actions/battler_action_attack.gd`, `src/common/player.gd`, `src/common/screen_transitions/screen_transition.gd`, `src/field/gamepieces/gamepiece.gd`, `src/field/gamepieces/controllers/gamepiece_controller.gd`, `src/field/gamepieces/animation/gamepiece_animation.gd`, `src/field/gameboard/gameboard_layer.gd`.

| Pattern | Learn | Do not copy (and why) |
|---|---|---|
| Feature folders `src/field/`, `src/combat/`, `src/common/` | Maps cleanly to Luna Dust modes (Exploration, Combat, Sanctuary) | Its folder names (`field`, `gameboard`, `gamepieces`) follow its own JRPG vocabulary; use Luna Dust terms (GDD glossary). |
| Signal-only event buses as autoloads (`FieldEvents`, `CombatEvents`) | Distant scenes connect without references; signal names are past-tense or `_triggered` | Buses carry live objects (`Battler`, `Interaction`, `PackedScene`). Luna Dust's presentation bus should carry **domain events / IDs** from the rules layer, not node references. |
| 9 autoloads incl. `Player` (party, inventory), `Gameboard`, `GamepieceRegistry` | A complete list of what a small RPG *makes* global | Party and inventory as client globals: in Luna Dust these are authoritative server state (PROJECT_CONTEXT §4.1). |
| Composition: dumb `Gamepiece` + child `GamepieceController` (player/AI) + `GamepieceAnimation`; controllers swapped at runtime (`field.gd`) | "Who decides" (controller) is separate from "what moves" (body) and "how it looks" (animation) | The `PlayerController` is found through a scene-tree group and freed/re-instantiated on every gamepiece change; prefer an explicit parent-owned reference. |
| Resources as data components (`BattlerStats` with modifiers/multipliers, `BattlerAction` with `@export` targeting/cost) | Inspector-editable definitions; good input to E-02 | Stats are recalculated and **mutated on the client** with signals; actions roll damage with `randf()` and `take_hit` in client code (`battler_action_attack.gd`). This violates determinism and authority (PROJECT_CONTEXT §4.1–4.2). |
| Animation-timed outcome (`BattlerAnim.action_triggered`, awaited before applying damage) | Hit-stop timing comes from the animation | The **outcome** waits on the animation. Luna Dust presenters animate already-resolved events and never compute outcomes (TECHNICAL_ARCHITECTURE §2); see E-04 (a). |
| Combat as a `CanvasLayer` overlay set up by a bus signal; fade overlay autoload `Transition` (`cover`/`clear`/`finished`), moved to the last root child | A reusable fade that the router can await | Combat logic, UI fade-in and music are interleaved in one `setup()` coroutine. Split rules flow from presentation. |
| UI as `Control` scenes listening to `CombatEvents` (`ui_combat.gd`) | UI only collects the player's **intent**; it does not resolve actions | The UI writes the chosen `BattlerAction` straight onto the `Battler` (`cached_action`), and its doc comment still names a `CombatEvents.action_selected` signal that `combat_events.gd` no longer declares. Luna Dust intents should be commands with IDs sent to the session (ADR-03 input). |
| `project.godot`: `canvas_items` stretch, `aspect=expand`, nearest filter, GL Compatibility | Nearest filtering for pixel art | `expand` aspect with non-integer scale shimmers; GDD §10 asks 640×360 ×3 integer scale (E-06 (a)). |

**Applicability:** high for structure and naming; the README calls it a work in progress. Bundles Dialogic (`addons/dialogic/`, R-6 territory).
**Recommended decision(s):** REC-1, REC-3, REC-6 below.
**Open doubts → experiments:** components vs. inheritance at our scale → **E-01**; Resources vs. JSON for actions/stats → **E-02**; animation-timed vs. event-queued presentation → **E-04**; integer scaling → **E-06**.

### 2.4 Godot State Charts (plugin)

```
Reference: Godot State Charts — https://github.com/derkork/godot-statecharts
Verified on 2026-11-22: MIT / 2026-06-26 / addon 0.22.5 (demo project.godot 4.0, C#) / 76d226a3efac
```

**Modules and files studied (actual paths):** `addons/godot_state_charts/compound_state.gd`, `addons/godot_state_charts/guard.gd`, `addons/godot_state_charts/animation_tree_state.gd` (plus the signatures of `atomic_state.gd`, `parallel_state.gd`, `history_state.gd` listed in §4).

| Pattern | Learn | Do not copy (and why) |
|---|---|---|
| Hierarchical states as nodes: compound (one active child), parallel, history | Nested modes (Expedition → Exploration ⇄ Combat) without flag soup | Node-tree state is hard to run headless in Java; under ADR-01 A/C the combat flow cannot live here. |
| Guards as `Resource` subclasses (`is_satisfied`) | Reusable, inspector-assigned conditions | Guard evaluation inside the client would become rules logic. |
| `_state_save` / `_state_restore` of the active configuration | Exactly what E-03 (a) case 8 tests (serialise mid-round) | It saves only *which states are active*, not domain data; the combat state itself must be serialised by the rules layer. |
| `AnimationTreeState` drives `AnimationNodeStateMachinePlayback` on enter | Clean bridge from a state to AnimationTree | Coupling a gameplay state to an animation path (`parameters/playback`). |

**Applicability:** medium: good for client-side UI/presentation modes; the demo targets Godot 4.0.
**Recommended decision(s):** REC-4 below (keep a plugin optional).
**Open doubts → experiments:** whether a plugin beats a hand-written table for the combat flow → **E-03** (b)/(d).

### 2.5 LimboAI (plugin)

```
Reference: LimboAI — https://github.com/limbonaut/limboai
Verified on 2026-11-22: MIT / 2026-10-30 / GDExtension, compatibility_minimum 4.2 (demo 4.6) / d25f87629b93
```

**Modules and files studied (actual paths):** `hsm/limbo_hsm.h`, `hsm/limbo_state.h` (`bt/behavior_tree.h`, `bt/bt_player.h` by name only).

| Pattern | Learn | Do not copy (and why) |
|---|---|---|
| Explicit transition table: `add_transition(from, to, event, guard)`, `has_transition`, `dispatch(event, cargo)` | The (state, event) → state table E-03 (b) asks for; an event with no matching transition changes nothing | A C++/GDExtension dependency for a flow that may live in Java (ADR-01). |
| Blackboard (`BlackboardPlan`) scoped per state | Shared per-agent data without globals | Blackboard data is untyped Variant; hidden-truth fields would be easy to leak (E-05). |
| HSM + behaviour trees for AI | Mature structure for enemy AI if AI runs in Godot | Enemy AI placement follows ADR-01; adopting a BT plugin first would pre-decide it. |

**Applicability:** low until ADR-01; the table design is the transferable lesson.
**Recommended decision(s):** REC-4 below.
**Open doubts → experiments:** **E-03** (explicit table); AI placement is ADR-01 (rules-boundary experiments §5.2, outside E-01…E-06).

### 2.6 Phantom Camera (plugin)

```
Reference: Phantom Camera — https://github.com/ramokz/phantom-camera
Verified on 2026-11-22: MIT / 2026-11-17 / addon 0.12 (Godot 4) / 1a722d6f2df4
```

**Modules and files studied (actual paths):** `addons/phantom_camera/scripts/phantom_camera/phantom_camera_2d.gd`, `…/phantom_camera_noise_emitter_2d.gd`, `addons/phantom_camera/scripts/phantom_camera_host/phantom_camera_host.gd` (`phantom_camera_tween_director.gd` by name only).

| Pattern | Learn | Do not copy (and why) |
|---|---|---|
| One real `Camera2D` + host + virtual cameras chosen by priority, tweened between | Exploration vs. combat framing by switching priority, not by moving one camera by hand | 52 exported properties: more surface than a 640×360 grid game needs. |
| Noise emitter Resource for shake, by layer | Shake is a presentation event, triggered from the event queue | Shake must never use the rules RNG (determinism). |
| `snap_to_pixel` | Whole-pixel camera for pixel art, directly relevant to E-06 (a) "no shimmer" | Off by default; do not assume it alone removes shimmer without integer viewport scaling (to be measured). |

**Applicability:** medium-high for E-06 camera; a 0.x addon, so pin the version if adopted.
**Recommended decision(s):** REC-5 below.
**Open doubts → experiments:** shimmer with `snap_to_pixel` + integer scaling, and its cost → **E-06** (a)/(b).

## 3. Recommendations (input, not decisions)

| # | Recommendation (proposal) | Maps to | Evidence |
|---|---|---|---|
| REC-1 | **Autoload budget:** allow only `SceneRouter`, a screen-transition overlay, a session holder (local/remote), signal-only event bus(es) and audio. No autoload holds party, inventory, combat or economy state; those come from the session. | Architecture baseline (#37) | 2.2 autoload rule; 2.3 `Player`/`Gameboard` globals |
| REC-2 | **Folder and tree shape:** feature folders under `game/src/` (`exploration/`, `combat/`, `sanctuary/`, `common/`), scene + script together; `Main` → `World` (swapped by `SceneRouter`) + `GUI`; "call down, signal up" as a review rule. | Architecture baseline (#37) | 2.2 scene organisation; 2.3 folders |
| REC-3 | **Presentation event bus carries domain events, not nodes:** presenters consume resolved events from a queue (`AttackResolved`…) and await animations only for *timing*; never `randf()` or stat mutation in presentation scripts. | Architecture baseline (#37); input to ADR-03 via E-04 | 2.3 `action_triggered` + `randf()` findings |
| REC-4 | **Combat flow as an explicit transition table in plain code** (no plugin), serialisable; node-based FSM or State Charts only for per-unit presentation/UI modes. Keeps the flow portable to Java under any ADR-01 option. | Architecture baseline (#37); ADR-02 (language-neutral flow) | 2.1 FSM, 2.4 save/restore, 2.5 `add_transition` |
| REC-5 | **E-06 setup:** `TileMapLayer` per layer, `CanvasModulate` + `PointLight2D` + `LightOccluder2D`, light states as `AnimationPlayer` tracks, nearest filter, integer scaling with a pixel-snapped camera; renderer chosen by measurement. | Architecture baseline (#37); Gate G0 | 2.1 lights/tilemap/particles; 2.6 `snap_to_pixel` |
| REC-6 | **Data split for E-02:** test gameplay definitions (stats, actions) as data readable by Java, and presentation-only data (icons, animation names) as Resources keyed by the same stable ID; Open RPG's `BattlerAction` mixes both in one Resource. | ADR-04 part 1 (via E-02) | 2.3 `battler_action.gd`, `battler_stats.gd` |
| REC-7 | **Typed GDScript is sufficient for every pattern seen:** all six references are GDScript or C++ (the State Charts demo is C#, the addon GDScript); nothing studied needed C#. Weigh this in ADR-02 together with E-01/E-03/E-07. | ADR-02 | 2.1–2.6 languages |

## 4. Open doubts → experiments

| Doubt | Experiment | Criterion |
|---|---|---|
| Do component nodes stay maintainable for 1 character + 3 enemies, and where is one inheritance level justified? | [E-01](../planning/RESEARCH_AND_REFERENCE_PLAN.md#51-godot-experiments-p1) | (a), (b) |
| Resources vs. JSON for stats/actions, incl. Java reading them and ID-based references | E-02 | (a)–(e) |
| Hand-written transition table vs. State Charts for the combat flow; mid-round save/restore | E-03 | (a) case 8, (b), (d) |
| Presentation awaiting animation signals without changing outcomes; shake/hit-stop off the rules RNG | E-04 | (a), (b) |
| Client renders distorted intents without hidden truth when the bus carries data, not nodes | E-05 | (b), (c) |
| Renderer (Compatibility vs. Mobile/Forward+), screen-shader cost, integer scale + pixel snap shimmer | E-06 | (a), (b), (c) |
| Where enemy AI lives (behaviour trees in Godot or Java) | not E-01…E-06: ADR-01 (§5.2) | — |

## 5. Limitations

- Behaviour trees (`bt/`), `phantom_camera_tween_director.gd` and `history_state.gd` were read by name and header only.
- No reference is a turn-based tactics game with an authoritative server; authority and determinism lessons are mostly "do not copy".
- Nothing was run; claims come from reading source at the listed commits. Performance claims are deferred to E-06.
