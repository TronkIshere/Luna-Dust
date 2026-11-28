# Client and rules wire contract v2

Status: in development for Phase 3. The project owner approved the versioning approach for Godot and Java in [#55](https://github.com/TronkIshere/Luna-Dust/issues/55#issuecomment-7123243570). [v1](../v1/README.md) stays frozen. The Phase 2 playable build continues to use v1 until the Phase 3 integration is wired.

## Ranked combat, #55

- Commands include `move_rank(target_id)` for an adjacent ally swap, `use_item(item_id, target_id)` and `retreat()`. The Java authority determines the active actor, checks targets and ranks, and verifies item stock and retreat availability.
- A combat projection contains each living combatant's `rank` and `rank_size`, currently legal `move_target_ids`, and available items with remaining stock and legal targets. After `unit_died`, the authority retains the fallen unit for consequences and omits it from the ranked projection. `retreat.available` controls the button. `retreat.chance_percent` may be present only when retreat is available and the chance is visible to the player.
- `battle_started` can report the opening as `normal`, `advantage` or `surprised`. `rank_changed`, `last_breath_ended`, `retreat_resolved` and `item_used` describe results that the client can present. `battle_ended` also accepts `retreat`. Movement to the previous room and consequences are handled by the exploration and expedition integration.
- Temperament, RNG state, enemy scoring, outcomes of future rolls and other private rule inputs stay with Java. A command can have a valid shape and still be rejected by the authority as illegal for the current state.

[The schema](schema.json) is the structural specification. The Java and Godot tests consume the same fixtures for all three versions. Run `python scripts/ci/validate_local.py` to verify both consumers. Production v2 producer/consumer integration is tracked in [#59](https://github.com/TronkIshere/Luna-Dust/issues/59).

## Real-time approach initiative, #257

The `approach` command may carry `initiative`: `party` when the player struck the foe first in the room, or `enemy` when the foe caught the party. `party` opens the battle with advantage, and `enemy` opens it surprised. Without `initiative`, the detection roll decides as before. `avoid` never takes `initiative`.

## Next-round intents, #240

At the last party decision of a round, the authority plans the next round's order and intents. From then on, the combat view's `intents` also lists the next round's plan for each living enemy, after this round's intents. So an enemy that opens the next round is telegraphed before it acts. An enemy still to act this round therefore appears twice, with its current intent first, because it may act last this round and first in the next before the party decides again. Revisions use `intent_changed`, as below. The schema is unchanged.

## Changed enemy intents, #56

The combat view still lists committed intents. If an enemy must re-pick a legal target or a skill in the same action family, the authority emits `intent_changed(enemy_id, skill_id, target_id)` before resolving the action. The v2 client can present the revised intent ahead of animation. The event exposes the selected action and target. Utility scores, rejected candidates, RNG and cruelty reservations stay with Java.

## Playable ranked combat, #59

The package serves v2 on the local ranked endpoint alongside the frozen v1 endpoint. In the combat prototype, `start_run` uses the selected encounter ID and an ordered `party_roles` array. Java generates the actual recruits and validates the formation against four ranks. `knight_heavy` is a two-rank Knight fixture; the other role variants occupy one rank. The client submits only class choices and commands. Java constructs the stats, gear, skills and enemy formations.

The ranked combat sandbox can complete with `victory`, `defeat` or `retreat`. Future expedition integration connects retreat to room travel and settlement instead of ending the prototype encounter.

## Exploration presentation, #62

The v2 exploration view optionally carries an `expedition` object with the light band, visible room template and feature, allowed actions, public party vitals, up to sixteen pack slots, next meal, and known map cells. The map contains only visited or discovered cells. Hidden exits, unrevealed room contents and check outcomes stay with the authority.

The contract adds typed exploration events for light, stress, meals, deathblow, pack changes, discovered exits, interactions, encounter outcomes, camping, authored events, objectives and expedition endings. Exploration uses the existing `room_entered`, `battle_started`, `hp_changed`, `last_breath`, `last_breath_ended` and `unit_died` shapes. The shared fixture suite verifies these projections in Java and Godot. #63 connects the Java authority and adds the exploration commands.

## Playable expedition, #63

The packaged game uses the private Java expedition endpoint for a generated dungeon. It accepts `start_run` with scenario `expedition` and the chosen `party_roles`. Exploration commands add `interact(member_id[, supply_id])`, `approach(member_id)`, `avoid(member_id)`, `camp(member_id, skill)`, `discard(slot)`, `use_oil`, `extract` and `desperate_retreat`. Pack indices are zero-based. A full pack returns `invalid_command` with public reason `pack_full` and can be retried after freeing space. Other public reasons are enumerated in the schema. Rejected commands do not advance the session revision.

The expedition completion view adds `ending`, `reward` and the retained `pack`. The public view includes only living party members and known dungeon cells. The room transition back from ranked combat continues the same expedition. The frozen v1 route and v2 ranked sandbox retain their existing shapes and behavior.

## Stress and unreliable intent, #64

The expedition sends `stress_changed`, `stress_break`, `stress_tic` and `stress_collapse`. A break carries the triggering source and one public result, either an affliction or a clarity. Collapse uses the existing HP and Last Breath events. The player-visible view carries stress, while Temperament, seeded rolls and effect selection stay with Java.

The combat view and skill preview use the same frame. A fractured view can replace one enemy's intent type and omit its true skill and target. Attacks on Last Breath allies still show their real target, including when Guard redirects a hit. A reveal skill or Lucid clarity restores reliable intent. #65 uses these cues for the fractured frame, plain accessibility label and break presentation.

## Local consequences and settlement, #66

After the party wins the fight where an ally died, the exploration view can list that ally's `fallen_gear` in the room. `recover_gear(member_id, item_id)` takes one pack slot, applies a base cost of five stress and emits `gear_recovered`. The authority rejects attempts by dead members, gear the survivor cannot recover and a full pack.

The completed Expedition carries a `settlement` receipt with awarded Luna Dust, survivors and equipped gear, returned supplies, recovered gear, loot, deaths and Chronicle tombstones. `get_sanctuary` on the expedition endpoint reads the local Week, Dust balance and durable receipts in settlement order. Member and item identifiers in receipts are scoped to their expedition. Prototype rewards are 24 Dust for full extraction, 8 for partial extraction and 0 for retreat or wipe. Every accepted settlement advances one Week from Week 1. A duplicate receipt does not advance either counter.

## Sanctuary company and the complete loop, #70

Additive change for IP-2. Ranked combat and existing expedition messages are unchanged.

`get_sanctuary` also returns the persistent company. Each `roster` row has the member `id`, prototype `role`, carried `stress` (0–100), `mind` (`steady` or the current Affliction or Clarity) and `status` (`ready`, `resting` or `away` on an expedition that has not ended). Recruit seeds stay private. `recruits` lists the free Wayfarers offered this Week (at most two, GDD §2) and `rest_cost` is the Dust price of recovery. The response `revision` is the company revision. It advances with every accepted service and every roster settlement.

`start_run` accepts `party_ids` (one to four roster IDs in rank order) instead of `party_roles`. Exactly one of the two is required. Roster members keep their identity, recruit statistics and mind between expeditions. The dead leave the roster when the receipt is stored, survivors keep their final stress and break, and members who stayed home recover 10 stress for the Week. A new company starts with four founders (`knight_1`, `rogue_2`, `barber_surgeon_3`, `dustreader_4`). `party_roles` remains for scripted checks and the simulator, and does not change the company.

Two Sanctuary commands use the company revision as `expected_revision`, with any `session_id`. `recruit(recruit_id)` hires an offered Wayfarer at no cost. `rest(member_id)` costs `rest_cost` Dust, removes 50 stress, treats the break and benches the member until the next Week. New rejection reasons are `invalid_party`, `recruit_unavailable`, `insufficient_dust` and `no_ready_party` (the last ready member cannot be benched, because Weeks pass only through expeditions). `member_unavailable` also covers dead, resting and away members at Embark.

Supplies are the fixed prototype loadout. There is no shop purchase yet.

## Exploration death source, #231

Additive change. `unit_died` may carry `source`, the authoritative cause of a death outside combat (`hunger` or `trap`). Combat deaths keep the unchanged shape. The local G1 log records it as `death.cause` instead of `unreported`.

## Difficulty tiers, experience and willingness, #235

Additive change, under the [owner direction](https://github.com/TronkIshere/Luna-Dust/issues/235#issuecomment-7141272380) of 2026-11-25.

- **Embark.** `start_run` accepts an optional `tier`: `easy`, `medium`, `hard` or `hell`. An omitted tier is Easy. Each tier sets the enemy level, a damage bonus and an HP bonus, and adds enemy types to each encounter's pool (content `expedition.json` `tiers`, tuned in #74 and #239). Each fight draws 1 to 4 enemies from its pool, within four ranks, by the tier's `counts` weights. Elite fights (`elite_encounters`: the final fight and the sealed treasure guard) use `elite_counts` and lean to 3–4. A repeated type gets its own combat ID, such as `foe_watchman_2`. The draw is seeded from the run, so replays are unchanged in shape.
- **Willingness.** Each roster member answers each tier with `willing`, `afraid` or `refuses`. The bands come from content. With the prototype data:
  - Levels 1–3 go on Easy, and go on Medium afraid.
  - Levels 4–6 go on Easy to Hard, and go on Hell afraid.
  - Levels 7–9 refuse Easy.
  - Level 10 goes only on Hard and Hell.
- **Refusals.** A refusal rejects Embark with `member_afraid` (level too low) or `member_proud` (level too high).
- **Fear lines.** An afraid member still embarks. `run_started` is followed by `fear_spoken(member_id, line_id)`. The line ID is a placeholder bark key, chosen deterministically from the run seed.
- **Experience.** Survivors gain the tier's experience at settlement: Easy +1, Medium +2, Hard +3, Hell +3. It does not depend on kills or stress. Reaching level L + 1 costs 2 × L, and the cap is level 10, which takes 90 in total.
- **Sanctuary projection.**
  - Each `roster` row adds `level`, `xp`, `xp_next` (0 at the cap) and `willingness`, keyed by tier.
  - The view adds `tiers` (each `id` with its `xp`) and `roster_limit`.
  - `recruits` offers up to four level 1 Wayfarers per Week, each of a random prototype class.
- **Recruit commands.** `dismiss(recruit_id)` sends an offered recruit away. `recruit` is refused with `roster_full` at the roster limit (8).
- **Compatibility.** Saved companies from before #235 open at level 1 with 0 experience.

## World Director risk preview, #111

Additive change. The `sanctuary` view may carry `modifier`: the ADR-12 `world-modifier-v1` snapshot (`format`, `id`, `revision`, `light_decay_per_move` from 1 to 100) that the next Embark pins. Online, it is the World Director modifier activated for the region, or the pack's `content/v1/modifier.json` when none is active. The client shows it in the risk preview. A running expedition keeps the modifier it pinned at Embark. Older producers omit the field and older consumers are unaffected.

## Canto I Priestess role, #105

Additive change. `start_run.party_roles` and the roster and recruit `role` enums accept `priestess`, the fifth Canto I class (D-41). Only a server running the Canto I classes (`content/cantos/canto_01/classes.json`, today the simulator with `-Dlunadust.classes`) builds a Priestess; the prototype service still offers and seats only the four prototype roles, so no current client receives the value. Its skills use the namespaced IDs `canto1:<skill>` (the `id` pattern already allows them) and may apply two new status IDs, `empower` and `ward`. Pack activation for the client is #114.

## Enemy type IDs and Canto I enemy mechanics, #288

Additive change. Commands and existing fields are unchanged.

- **`type_id` on enemy combatants.** An enemy `combatant` may carry `type_id`, the enemy's content type (for example `canto1:tide_eye` for the combat ID `foe_canto1:tide_eye_2`, or `watchman` for `foe_watchman_2`). Party combatants never carry it. The client looks the enemy's art up by `type_id` and falls back to `id` when it is absent.
- **`foe_type_id` on the exploration view.** While the room has an unresolved encounter, `expedition.foe_type_id` names the lead enemy type of that encounter's pool, so the room can show its foe's map art. The fight's formation is still drawn on approach.
- **Fleeing.** `unit_died` may carry `source: "fled"`: the enemy left the fight without being killed (the Tidewarden's Maddened Merfolk in its second phase, M-06, D-48). It counts as defeated.
- **Summoned enemies.** A boss may call an enemy into a free rank (combat IDs such as `foe_canto1:dust_root_s1`). It appears in the next view's `combatants` and acts only after its intent has been shown. There is no new event.
- **Boss phases.** A boss shows its phase change as an ordinary intent one turn ahead (its tell skill, such as `canto1:root_mother_uproot`); its later intents use the next phase's skills.

## Online expedition provisions

Solo `start_run` commands with `party_ids` may select `supplies` as a list of unique item IDs and quantities. The authority checks ownership and the 16-slot pack before accepting the command. An empty list embarks without provisions. Unused supplies return on extraction or retreat and are lost on a wipe. New hosted roster expeditions treat an omitted selection as empty. Historical commands without a selection retain their original starter pack.

New online receipts carry `gold_awarded` alongside `dust_awarded`. The Sanctuary view can carry `rest_currency: "gold"`. The authenticated provision catalog at `GET /sanctuary/provisions/v1` supplies the current gold balance and purchased stock. Older and offline views retain the existing fields. Hosted Canto routes require owned roster IDs.
