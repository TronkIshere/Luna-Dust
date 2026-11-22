# R-2 — RPG systems in Godot (classes, skills, items, equipment, statuses, enemies)

> Research note for [#11](https://github.com/TronkIshere/Luna-Dust/issues/11) `P1-GD-R2`. Format: [RESEARCH_AND_REFERENCE_PLAN.md §3](../planning/RESEARCH_AND_REFERENCE_PLAN.md#3-research-record-template). References: the VERIFIED R-2 rows of [§4](../planning/RESEARCH_AND_REFERENCE_PLAN.md#r-2-rpg-systems-in-godot-and-rules-heavy-references-elsewhere) (#9, 2026-11-22).
> Method: source read read-only on 2026-11-22 with `gh api repos/OWNER/REPO/contents/PATH?ref=SHA` at the §4 commit. No code is copied here. Study-only (GPL) sources are described in words only. Citations use `owner/repo@sha:path`.
> **Nothing here decides an ADR.** "Evidence for ADR-xx" lines are inputs to the decision issues. ADR-01, ADR-02, ADR-03, ADR-04 and ADR-07 stay OPEN.

## 1. Summary

Source prefixes used in this table: `GDQ` = `gdquest-demos/godot-open-rpg@d59f2f71bc04`, `TRPG` = `ramaureirac/godot-tactical-rpg@cfe785e5b6f8`, `HM` = `HopeMetal/2DTacticalRPGDemo@c58849b67a89`, `SEL` = `SelinaDev/Godot-Roguelike-Tutorial@25cf7f708f93`, `GL` = `peter-kish/gloot@6b09b87ac07a`, `SPD` = `00-Evan/shattered-pixel-dungeon@57a4e06a4caf:core/src/main/java/com/shatteredpixel/shatteredpixeldungeon`, `XM` = `magefree/mage@7fecba4e6f6c:Mage/src/main/java/mage`, `FG` = `Card-Forge/forge@cbcd17a87c00:forge-game/src/main/java/forge/game`.

| Topic | Godot evidence (cited) | Secondary, Java (cited) | Main lesson |
|---|---|---|---|
| Classes / attributes | `GDQ:src/combat/battlers/battler_stats.gd`; `TRPG:data/models/world/stats/stats_res.gd`, `TRPG:data/modules/stats/stats.gd`, `TRPG:data/modules/stats/expertise/expertise.gd`; `HM:combat/resources/CombatantDefinition.gd` | — | A definition (Resource) is copied into a runtime instance. Derived stats are recomputed from base + modifiers. |
| Progression | `SEL:part_13/src/Entities/Actors/Components/level_component.gd`, `SEL:…/ComponentDefinitions/level_component_definition.gd` | — | XP curve as definition data (`base + level × factor`); the level-up choice is a separate step. |
| Equipment / inventory | `SEL:…/Components/equipment_component.gd`, `SEL:…/Components/fighter_component.gd`; `GL:addons/gloot/core/inventory_item.gd`, `GL:…/item_slot.gd`, `GL:…/stack_manager.gd`, `GL:…/prototree/prototype.gd`; `GDQ:src/common/inventory.gd` | — | Slot → item map; bonuses are summed on read. An item instance = prototype ID + overridden properties. |
| Skills as data | `GDQ:src/combat/actions/battler_action.gd`; `HM:combat/resources/SkillDefinition.gd`, `HM:databases/skill_database.gd`; `TRPG:…/expertise/expertise.gd` (`starting_skills`) | — | Targeting and costs are data; effects are subclass code in every Godot reference. |
| Effect pipelines | `GDQ:src/combat/actions/battler_action_attack.gd`, `GDQ:…/battler_hit.gd`, `GDQ:src/combat/battlers/battler.gd`; `TRPG:data/models/world/combat/participant/pawn/service/combat.gd`; `HM:combat/Combat.gd` | `XM:abilities/effects/ContinuousEffects.java`, `XM:constants/Layer.java`; `FG:GameAction.java`, `FG:phase/PhaseHandler.java` | Godot references resolve inline and interleave animation. XMage recomputes state in a fixed layer order. |
| Statuses | `SEL:…/Components/confused_enemy_ai_component.gd`; `GDQ:src/combat/actions/battler_action_modify_stats.gd` | `SPD:actors/buffs/Buff.java`, `SPD:actors/buffs/FlavourBuff.java`, `SPD:actors/buffs/Poison.java`, `SPD:actors/Actor.java`; `XM:constants/Duration.java` | No Godot reference has a real status system. The Java references show explicit stacking policies, duration units and tick priority. |
| Enemies | `GDQ:src/combat/battlers/battler.gd`, `GDQ:src/combat/combat_ai_random.gd`; `TRPG:data/models/world/combat/participant/opponent_service/oppnt_serv.gd`; `HM:combat/Combat.gd` (`ai_process`) | `SPD:actors/mobs/Mob.java` | Enemies share the hero data model and add an AI part. AI is hard-coded heuristics, never data-driven weights. |

Cross-cutting findings:

- **No reference is deterministic.** Every Godot reference that rolls dice (GDQuest, HopeMetal, SelinaDev `pick_random`) uses the global `randf()`/`randi()` with no seeded RNG instance. Luna Dust needs a seeded RNG owned by the rules (PROJECT_CONTEXT §4.2, ADR-07).
- **Rules are coupled to presentation.** GDQuest awaits tweens and timers inside `execute()`. ramaureirac applies damage inside a frame-`delta` loop. HopeMetal emits UI text from `do_damage`. Luna Dust's presenters must animate events and never compute outcomes (TECHNICAL_ARCHITECTURE §2), so none of these resolution loops transfer as they are.
- **The data/instance split is the pattern that transfers.** A Resource definition is duplicated or imported into a runtime object (GDQuest, ramaureirac, SelinaDev, GLoot). That fits stable content IDs (constraint 4) once references use IDs instead of file paths.

## 2. Reference records (§3 template)

### 2.1 GDQuest Godot Open RPG — analysed in depth

- **Reference:** GDQuest Godot Open RPG — https://github.com/gdquest-demos/godot-open-rpg
- **Verified on** 2026-11-22: MIT / 2026-10-13 / Godot 4.7, GDScript / `d59f2f71bc04`
- **Modules and files studied:** `src/combat/battlers/battler.gd`, `battler_stats.gd`, `src/combat/actions/battler_action.gd`, `battler_action_attack.gd`, `battler_action_modify_stats.gd`, `battler_hit.gd`, `src/combat/elements.gd`, `src/combat/combat_ai_random.gd`, `src/common/inventory.gd`
- **Patterns found:**
  - *Attributes:* `BattlerStats` is a Resource with `base_*` exports and derived fields. Named modifier and multiplier dictionaries are keyed by a generated integer ID. `_recalculate_and_update` gives base × (1 + Σ multipliers, floored at 0) + Σ modifiers, rounded and clamped ≥ 0. The returned ID lets equipment remove its own modifier.
  - *Skills:* `BattlerAction` is an abstract Resource. Its data is name, icon, `TargetScope {SELF, SINGLE, ALL}`, friend/enemy flags, element, energy cost and readiness. Behaviour lives in subclasses' `execute()` (attack, heal, projectile, modify-stats).
  - *Pipeline:* `battler_action_attack.gd` computes damage (base + attack, ±10 % `randf` jitter) and builds a `BattlerHit` (damage, hit chance). `Battler.take_hit` rolls hit with `randf` and subtracts HP. Tween/timer awaits run between steps.
  - *Elements:* a static advantage table (`elements.gd`).
  - *Instances:* `Battler._ready` duplicates its stats and every action Resource, so the shared definition is never mutated.
  - *Enemies:* same `Battler` scene with `ai_scene` set. `CombatAI.select_action` picks a random action and target, up to 60 attempts. Turn order sorts by speed.
  - *Inventory:* an enum-keyed count dictionary saved as `user://inventory.tres`.
  - *Statuses:* none. `StatsBattlerAction` adds a permanent modifier with no duration or removal.
- **What we learn:** definition Resource → duplicated instance; derived-stat recomputation from removable, ID-tagged modifiers (good for equipment and status buffs); targeting described as data.
- **What we must NOT copy (and why):** effects as subclass code (each new skill needs a script; content is not data); animation awaits inside rules; unseeded global RNG; float stats (GDD §6.2 requires integer math); enum item types (not namespaced stable IDs); saving a Resource `.tres` from `user://` (loading a `.tres` can run embedded scripts, so it is unsafe for anything the client did not author).
- **Applicability to Luna Dust:** high for the stats/modifier shape and the definition/instance split. Low for the resolution loop and inventory.
- **Evidence for decision(s):** ADR-01 (rules must be separable from scene nodes and awaits under options B/C); ADR-04 (Resource definitions plus duplication work, but references are file paths); ADR-07 (no seeded RNG).
- **Open doubts → experiment:** E-02 (can a Resource skill carry an effect *list* instead of a subclass?); E-03 (combat flow without awaits in rules).
- **Licence:** MIT. Adapting code needs team approval and attribution (§1). Nothing copied here.

### 2.2 SelinaDev Godot 4 roguelike tutorial — analysed in depth

- **Reference:** SelinaDev Godot-Roguelike-Tutorial — https://github.com/SelinaDev/Godot-Roguelike-Tutorial
- **Verified on** 2026-11-22: MIT / 2024-10-07 (historical, finished) / Godot 4.2, GDScript / `25cf7f708f93`
- **Modules and files studied:** `part_13/src/Entities/entity_definition.gd`, `Actors/Components/fighter_component.gd`, `equipment_component.gd`, `level_component.gd`, `confused_enemy_ai_component.gd`, `Actors/Components/ComponentDefinitions/level_component_definition.gd`
- **Patterns found:**
  - *Composition:* `EntityDefinition` (Resource) holds optional component *definitions* (fighter, item, level, AI type, inventory capacity, equipment flag). Each runtime component is built from its definition in `_init(definition)`.
  - *Attributes:* `FighterComponent` keeps base power and defense. `power`/`defense` are getters that add the equipment bonus on every read, so no cached value can go stale.
  - *Equipment:* `EquipmentComponent.slots` maps slot type → item entity. Equipping replaces the current item in that slot. Bonuses are summed over the slots. Saves store the equipped *inventory indices*.
  - *Progression:* `LevelComponent` keeps XP to next = `level_up_base + level × level_up_factor`. Crossing it emits `level_up_required`; the player then picks HP, power or defense.
  - *Status:* confusion is an AI component that replaces the entity's AI, counts `turns_remaining` down on each of the owner's turns, then restores the previous AI and frees itself. It saves as `{type, turns_remaining}`.
  - *Enemies:* the same entity model plus an AI type (hostile/confused).
- **What we learn:** definition-component composition; derived stats computed on read; a status as a temporary behaviour override with owner-turn duration; small explicit save dictionaries instead of serialised nodes.
- **What we must NOT copy (and why):** status as AI replacement only works for one status at a time (two control effects would overwrite `previous_ai`). Inventory indices as references break when the order changes, so use instance IDs. `MessageLog` calls inside rules. Godot 4.2 APIs need checking against the pinned 4.x.
- **Applicability to Luna Dust:** high for composition, progression and save shape. The status mechanism needs generalising (§3).
- **Evidence for decision(s):** ADR-04 (component definitions map cleanly to either Resources or plain data); ADR-03 (state is small dictionaries, which suits a state/event contract).
- **Open doubts → experiment:** E-02 (component-definition authoring speed in each format).
- **Licence:** MIT. Same conditions as 2.1.

### 2.3 Godot Tactical RPG (ramaureirac) — analysed in depth

- **Reference:** godot-tactical-rpg — https://github.com/ramaureirac/godot-tactical-rpg (branch `development`)
- **Verified on** 2026-11-22: MIT / 2026-02-21 / Godot 4.3 (Mobile renderer), GDScript / `cfe785e5b6f8`
- **Modules and files studied:** `data/models/world/stats/stats_res.gd`, `data/modules/stats/stats.gd`, `data/modules/stats/expertise/expertise.gd`, `data/models/world/combat/participant/pawn/pawn_res.gd`, `participant/pawn/service/combat.gd`, `participant/service/turn.gd`, `participant/opponent_service/oppnt_serv.gd`, `data/modules/tactics/level/participants/tactics_participant.gd`
- **Patterns found:**
  - *Classes:* `StatsResource` (Resource) holds name, expertise (class) string, AI `strategy` enum (Tank/Flank/Physical/Distance/Support), level, movement, jump, max HP, attack range and power. `Expertise` (Node) imports it into a runtime `Stats` node and lists `starting_skills: Array[String]`.
  - *Architecture:* `*_res.gd` holds state, `service/*.gd` (RefCounted) holds logic, nodes are thin. The turn is a stage enum machine (`turn.gd`: select pawn → show actions → move → select target → attack).
  - *Pipeline:* `TacticsPawnCombatService.attack_target_pawn` subtracts `attack_power` from the target inside a frame loop gated by `wait_delay += delta`.
  - *Enemies:* `TacticsOpponentService` picks the first pawn that can act, chases the nearest enemy and attacks the weakest target in range (`get_weakest_attackable_pawn`). These are fixed heuristics; the `strategy` enum is not read by them.
  - *Statuses / equipment:* none.
- **What we learn:** separating resource (state) from service (logic) on RefCounted objects. This is the shape a node-free rules core needs. A per-turn stage machine. String skill IDs on the class.
- **What we must NOT copy (and why):** outcome applied in a `delta`-gated frame loop (frame-rate dependent timing, ties rules to `_process`); class and AI identity as loose strings and enums; no hit/crit/defence model.
- **Applicability to Luna Dust:** medium. Grid tactics and AI flow transfer; the 3D presentation does not.
- **Evidence for decision(s):** ADR-01 (a service/RefCounted split is feasible in GDScript); ADR-02 (pure GDScript service layer).
- **Open doubts → experiment:** E-03 (stage machine vs event queue for the combat flow).
- **Licence:** MIT. Same conditions as 2.1.

### 2.4 2D Tactical RPG Demo (HopeMetal) — focused read

- **Reference:** 2DTacticalRPGDemo — https://github.com/HopeMetal/2DTacticalRPGDemo
- **Verified on** 2026-11-22: MIT / 2025-06-23 (inactive, small demo) / Godot 4.4, GL Compatibility / `c58849b67a89`
- **Modules and files studied:** `combat/resources/CombatantDefinition.gd`, `combat/resources/SkillDefinition.gd`, `databases/skill_database.gd`, `databases/combatant_database.gd`, `combat/Combat.gd`, `ui/status_icon.gd`
- **Patterns found:**
  - *Skills:* `SkillDefinition` is a pure-data Resource: range min/max, damage min/max, hit probability min/max, icon.
  - *Registry:* `SkillDatabase` is an autoload with an exported `Dictionary` (string ID → definition). `CombatantDefinition.skills` lists string IDs, and the combatant's class (`Melee/Ranged/Magic`) adds the default skill list.
  - *Pipeline:* `Combat.attack` looks up the skill by ID, checks range, interpolates hit chance by distance, rolls `randi() % 100` and applies `randi_range` damage. Turn queue sorts by initiative.
  - *Enemies:* nearest-target melee AI. A weighted-pick helper exists (`ai_pick_target`).
  - *Statuses:* `status_icon.gd` is a UI panel for HP only; there are no statuses.
- **What we learn:** the closest Godot match to "skills as data referenced by stable ID through a registry".
- **What we must NOT copy (and why):** combatants are untyped Dictionaries (no validation); several skills (`ranged`, `basic_magic`) bypass the data with hard-coded branches; global RNG.
- **Applicability to Luna Dust:** the ID-registry idea only.
- **Evidence for decision(s):** ADR-04 (an ID → definition registry is format-independent).
- **Open doubts → experiment:** E-02 criterion (e), ID referencing that survives a file rename.
- **Licence:** MIT. Same conditions as 2.1.

### 2.5 GLoot (inventory plugin) — focused read

- **Reference:** GLoot — https://github.com/peter-kish/gloot
- **Verified on** 2026-11-22: MIT / 2026-07-14 / addon 3.0.2 on Godot 4.7, GDScript / `6b09b87ac07a`
- **Modules and files studied:** `addons/gloot/core/inventory_item.gd`, `item_slot.gd`, `stack_manager.gd`, `prototree/prototype.gd`
- **Patterns found:**
  - *Prototypes:* item types are prototypes in a **JSON** protoset, organised as a prototype tree (`ProtoTree`) with inherited properties.
  - *Instances:* an `InventoryItem` (RefCounted) is `prototype_id` plus a dictionary of *overridden* properties. `serialize()` writes the protoset, the prototype ID and only the overrides.
  - *Stacking:* `stack_size`/`max_stack_size` are ordinary properties. `stacks_compatible` requires the same prototype and identical overrides, ignoring the stack keys. There is split/merge/auto-merge.
  - *Equipment:* `ItemSlot` holds one item and emits `item_equipped`/`cleared`. `can_hold_item` is the acceptance hook.
- **What we learn:** prototype-plus-delta instances. A unique, burnable item (C-3) is an instance with its own ID and overrides; a stackable consumable merges. Saves stay small and survive prototype changes.
- **What we must NOT copy (and why):** the plugin's untyped `Variant` properties and UI layer. Adopting the addon itself is out of scope (and needs §1 approval). Luna Dust's authoritative inventory is backend-owned (constraint 1), so any client inventory is a view.
- **Applicability to Luna Dust:** high for the item and equipment data shape. The rules side owns the instances.
- **Evidence for decision(s):** ADR-04 (GLoot is a working Godot example of JSON definitions); ADR-06 (delta serialisation of instances).
- **Open doubts → experiment:** E-02 (d), whether Java reads the same definitions.
- **Licence:** MIT. Same conditions as 2.1.

### 2.6 Shattered Pixel Dungeon (Java) — secondary, study-only

- **Reference:** Shattered Pixel Dungeon — https://github.com/00-Evan/shattered-pixel-dungeon
- **Verified on** 2026-11-22: **GPL-3.0, study-only** / 2026-10-06 / Java 11 / `57a4e06a4caf`
- **Modules and files studied** (prefix `core/src/main/java/com/shatteredpixel/shatteredpixeldungeon/`): `actors/buffs/Buff.java`, `FlavourBuff.java`, `Poison.java`, `actors/Actor.java`, `actors/mobs/Mob.java`
- **Patterns found (described, not reproduced):**
  - *Stacking policies* are named entry points on the status base: always add a new instance; reuse the existing instance; reuse it and take the longer duration; add to a counter.
  - The damage-over-time status has two separate operations: one keeps the larger remaining duration, the other adds to it.
  - Each status declares a positive/negative/neutral type, resistance and immunity sets, and save/restore hooks.
  - *Tick order:* statuses are actors in the same time scheduler as heroes and monsters. They have the lowest priority, so at equal time they act after mobs. Priority bands are declared as named constants.
  - *Enemies:* monsters hold a current AI state (sleeping, wandering, hunting, investigating, fleeing, passive) and switch between them.
- **What we learn:** stacking is a *policy per status*, not one global rule. Tick order must be an explicit, documented priority. Resistances and immunities belong on the status data.
- **What we must NOT copy (and why):** any code, structure or text (GPL-3.0). Its continuous-time scheduler is also not our round model.
- **Applicability to Luna Dust:** the policy vocabulary in §3.
- **Evidence for decision(s):** ADR-07 (tick order is part of the deterministic contract).
- **Open doubts → experiment:** E-05 (which status fields are client-visible).
- **Licence:** GPL-3.0, study-only. Ideas only, no reuse.

### 2.7 XMage (Java) — secondary

- **Reference:** XMage — https://github.com/magefree/mage
- **Verified on** 2026-11-22: MIT / 2026-11-22 / Java 8 target / `7fecba4e6f6c`
- **Modules and files studied:** `Mage/src/main/java/mage/abilities/effects/ContinuousEffects.java`, `Mage/src/main/java/mage/constants/Duration.java`, `Mage/src/main/java/mage/constants/Layer.java`
- **Patterns found:**
  - `ContinuousEffects.apply` recomputes derived state each time by applying active effects **layer by layer** (copy, control, text, type, colour, abilities, power/toughness with set-then-modify sublayers). Inside a layer it sorts by an order/timestamp.
  - Effects are grouped by kind (layered, replacement, prevention, restriction, cost modification).
  - Expiry is a `Duration` enum tied to turn-structure events (end of turn, until your next turn, while on battlefield, one use). Sweeps such as `removeEndOfTurnEffects` and `removeInactiveEffects` clean up.
- **What we learn:** a fixed application order plus a timestamp tie-break makes stacked modifiers deterministic. Durations are best expressed as *turn-structure events*, not raw counters only.
- **What we must NOT copy (and why):** the scale (dozens of effect kinds for a card game); Java 8 idioms.
- **Applicability to Luna Dust:** the ordering and duration vocabulary for the stat recomputation in §3.
- **Evidence for decision(s):** ADR-07; ADR-01 option B (a shared spec must fix the layer order).
- **Open doubts → experiment:** E-07 conformance (same order in Godot and Java).
- **Licence:** MIT. Same conditions as 2.1.

### 2.8 Forge (Java) — secondary, study-only

- **Reference:** Forge — https://github.com/Card-Forge/forge
- **Verified on** 2026-11-22: **GPL-3.0, study-only** / 2026-11-22 / Java 17 / `cbcd17a87c00`
- **Modules and files studied:** `forge-game/src/main/java/forge/game/GameAction.java`, `phase/PhaseHandler.java`
- **Patterns found (described):** phase begin and end handlers run phase-specific bookkeeping (upkeep, cleanup). After actions, a single "check state effects" pass re-evaluates static abilities and state-based results such as deaths.
- **What we learn:** keep one explicit post-action check step. It fits the GDD §6.2 order (… → effects → stress and death checks).
- **What we must NOT copy (and why):** any code (GPL-3.0).
- **Applicability to Luna Dust:** the phase hook names in §3 (owner turn start/end, round end).
- **Evidence for decision(s):** ADR-07.
- **Open doubts → experiment:** E-03.
- **Licence:** GPL-3.0, study-only. Ideas only, no reuse.

## 3. Data model sketch for skills and statuses — **PROPOSAL**

> **PROPOSAL** for [E-02](../planning/RESEARCH_AND_REFERENCE_PLAN.md#51-godot-experiments-p1) and [E-05](../planning/RESEARCH_AND_REFERENCE_PLAN.md#51-godot-experiments-p1). It is **not** a decision. The notation is format-neutral: it does not choose Resources or JSON (ADR-04, #33), where rules run (ADR-01), or the contract (ADR-03). Numbers come from the provisional GDD §6–§7. IDs follow constraint 4 (namespaced, stable, never reused).

**Definitions (authored content).** Every reference is an ID, never a file path.

| Entity | Fields |
|---|---|
| `ClassDef` | `id` (e.g. `core:class.knight`), `base_attributes` {STR, VIT, DEX, INT, WIS, LCK}, `class_hp`, `skill_ids[]` (6–7), `temperament_weights`, `tags` |
| `SkillDef` | `id`, `class_id`, `max_rank`, per-rank overrides, `cost`, `targeting` {side: enemy/ally/self, scope: single/all/area, range/position rule}, `accuracy`, `crit`, `damage` {kind: physical/magic/heal/none, roll min–max, `skill_pct`, scaling attribute}, `effects[]` (ordered), `tags` |
| `EffectEntry` | `op` (`damage`, `heal`, `apply_status`, `remove_status`, `modify_stat`, `stress`, `move`), `params`, `chance` (resisted per GDD "effect lands"), `condition` (e.g. target has tag `mark`), `on` (`hit`/`crit`/`always`) |
| `StatusDef` | `id` (e.g. `core:status.bleed`), `kind` tags (`dot`, `control`, `debuff`, `buff`, `mark`), `stack_policy` (`refresh` = keep longer duration · `extend` = add duration · `intensity` = add stacks to one instance, cap `max_stacks` · `independent` = separate instances, cap `max_stacks`), `duration` {`unit`: owner_turns / rounds, `value`, or `until` an event}, `tick` {`phase`: owner_turn_start / owner_turn_end / round_end, `effects[]`}, `modifiers[]` {stat, `add`, `pct`}, `resist` (attribute or resist stat), `flags` {`dispellable`, `ends_on_heal`, `persists_last_breath`}, `visibility` (fields the client may see; E-05) |
| `EnemyDef` | the same combatant fields as a class (attributes, HP, `skill_ids[]`) + `ai` {`archetype` (GDD §6.6), `weights` per action type and target value} + `phases[]` for bosses |

**Runtime instances (rules-owned state).** They contain no node or Resource references.

| Entity | Fields |
|---|---|
| `StatusInstance` | `instance_id`, `status_id`, `source_id`, `target_id`, `applied_seq` (monotonic, the tie-break), `remaining`, `stacks` |
| `Combatant` | `combatant_id`, `def_id`, base attributes, `hp`, `level`, `equipment` {slot → item instance ID}, `statuses[]`, `skill_ranks` |
| `Intent` (enemy) | `combatant_id`, `skill_id`, `target_ref`. A distorted intent is a separate *presented* payload built by the rules side. The client renders it on the normal path (E-05 (b), (c)). |

**Pipeline order (proposal, to be fixed in the shared spec).**

1. Validate the command (cost, targeting).
2. Resolve per target in the GDD §6.2 order: hit roll → crit roll → damage → PROT → `effects[]` in list order → stress and death checks. All rolls come from the one seeded rules RNG, in this order.
3. Recompute derived stats from scratch in a fixed order (XMage idea): base → equipment `add` → status `add` → Σ `pct` (integer) → clamp. Do not adjust them incrementally.
4. At each turn-structure phase, tick statuses ordered by (`phase`, `applied_seq`). Decrement `remaining` at the declared phase; expire at 0; then run one post-tick check (death, Last Breath, Forge idea).
5. Emit domain events for every change. Presenters animate them and never compute outcomes.

**Illustrative values** (GDD §6.3 set; not balance):

| Status | kind | stack_policy | duration | tick | modifiers / effect |
|---|---|---|---|---|---|
| Bleed | dot | intensity, max 3 | 3 owner_turns | owner_turn_start: damage = stacks × n | resist VIT |
| Stun | control | refresh | 1 owner_turn | owner_turn_start: skip turn, then expire | resist VIT |
| Mark | mark | refresh | 2 rounds | — | enables `condition: target has mark` |

**Where this goes next:** E-02 builds 1 class, 2 skills and 3 statuses from these fields in both formats. E-05 uses `StatusDef.visibility` and the truth/presented `Intent` split.

## 4. Implications for Luna Dust

- **Evidence for ADR-01:** every Godot reference interleaves rules with nodes, awaits or frame loops. Options B and C need a node-free rules core (2.3 shows a GDScript service layer is feasible). Option A only needs the client to render events.
- **Evidence for ADR-04:** both shapes exist in Godot 4. Resources: GDQuest, SelinaDev, HopeMetal. JSON prototypes: GLoot. Neither reference uses namespaced IDs. E-02 (e) must test that.
- **Evidence for ADR-07:** no reference uses a seeded RNG or a defined tick order. Both must be in the rules spec.
- **Gaps no reference fills:** stress, Last Breath and deathblow, burning of items, data-driven AI weights. These are Luna-Dust-specific and are designed from the GDD, not borrowed.
