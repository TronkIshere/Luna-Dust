extends SceneTree

const ACTION := {
	"type": "action_resolved", "actor_id": "foe", "skill_id": "strike", "target_id": "scout",
	"result": "hit", "hp_delta": -4,
}
const HEALTH := {"type": "hp_changed", "unit_id": "foe", "hp": 0}
const DEATH := {"type": "unit_died", "unit_id": "foe"}
const NEXT_TURN := {"type": "turn_started", "actor_id": "scout"}

var failures := 0
var playback_started := false


func _initialize() -> void:
	_run.call_deferred()


func _run() -> void:
	var normal := await run_sequence("normal")
	var fast := await run_sequence("fast")
	var skipped := await run_sequence("skip")
	var interrupted := await run_sequence("interrupt")
	var expected := [ACTION, HEALTH, DEATH, NEXT_TURN]
	check(normal == expected, "Normal queue plays each event in order exactly once")
	check(fast == normal, "4x speed applies the same presentation events")
	check(skipped == normal, "Skip applies the same presentation events")
	check(interrupted == normal, "Death interrupts its active actor without reordering events")
	await test_feedback(true, true)
	await test_feedback(false, true)
	await test_feedback(true, false)
	await test_feedback(false, false)
	await test_approved_skill_clips()
	await test_backstab_restores_arena_pose()
	await test_cinematic_party_action()
	print("Godot presentation queue: ", "PASS" if failures == 0 else "FAIL")
	quit(0 if failures == 0 else 1)


func run_sequence(mode: String) -> Array[Dictionary]:
	var queue := PresentationQueue.new()
	root.add_child(queue)
	var applied: Array[Dictionary] = []
	queue.event_applied.connect(func(event: Dictionary) -> void: applied.append(event))
	var timed_presenter := func(_event: Dictionary) -> Tween:
		playback_started = true
		var timeline := queue.create_tween()
		timeline.tween_interval(0.6)
		return timeline
	check(queue.register("action_resolved", timed_presenter) == OK, "Registers a presenter")
	check(queue.register("action_resolved", timed_presenter) == ERR_ALREADY_EXISTS, "Duplicate presenters reject")
	check(queue.enqueue([ACTION, {"bad": 1}]) == ERR_INVALID_DATA, "Malformed batch rejects atomically")
	playback_started = false
	queue.set_fast_forward(mode == "fast")
	if mode == "interrupt":
		queue.enqueue([ACTION, HEALTH])
		await create_timer(0.03).timeout
		check(playback_started and applied.is_empty(), "Attacker's presentation is active before death arrives")
		queue.enqueue([DEATH, NEXT_TURN])
		check(applied == [ACTION], "Arriving death completes the interrupted event immediately")
	else:
		queue.enqueue([ACTION, HEALTH, DEATH, NEXT_TURN])
		if mode == "skip":
			queue.skip()
	await queue.drained
	queue.queue_free()
	return applied


func test_feedback(shake: bool, flicker: bool) -> void:
	var queue := PresentationQueue.new()
	var feedback := CombatFeedback.new()
	var camera := Camera2D.new()
	var foe := AnimatedSprite2D.new()
	var scout := AnimatedSprite2D.new()
	foe.sprite_frames = load("res://assets/art/placeholder/foe_combat.tres") as SpriteFrames
	scout.sprite_frames = load("res://assets/art/placeholder/scout_combat.tres") as SpriteFrames
	foe.position = Vector2(90, 40)
	scout.position = Vector2(30, 40)
	foe.set_meta(&"combat_side", "enemy")
	scout.set_meta(&"combat_side", "party")
	camera.offset = Vector2(1, 2)
	for node: Node in [queue, feedback, camera, foe, scout]:
		root.add_child(node)
	var units: Dictionary[String, AnimatedSprite2D] = {"foe": foe, "scout": scout}
	check(feedback.attach(queue, units, camera) == OK, "Combat feedback registers")
	feedback.set_shake_enabled(shake)
	feedback.set_flicker_enabled(flicker)
	feedback.set_closeups_enabled(false)
	var applied: Array[Dictionary] = []
	queue.event_applied.connect(func(event: Dictionary) -> void: applied.append(event))
	# Read the flash and the camera at the moment the hit lands: the flash lasts 60 ms, so a long frame can apply
	# and clear it between two polls (#318).
	var seen := {}
	feedback.impact_shown.connect(func(target: AnimatedSprite2D) -> void:
		seen["target"] = target
		seen["flash"] = target.self_modulate != Color.WHITE
		seen["shake"] = camera.offset != Vector2(1, 2) and not is_zero_approx(camera.rotation)
		seen["contact"] = foe.animation == &"attack" and foe.frame == 1 and absf(foe.position.x - scout.position.x) < 60.0)
	queue.enqueue([ACTION, HEALTH, DEATH, NEXT_TURN])
	var deadline := Time.get_ticks_msec() + 1000
	while seen.is_empty() and Time.get_ticks_msec() < deadline:
		await process_frame
	check(seen.get("target") == scout and feedback.get_child_count() > 0, "Impact played")
	check(seen.get("contact") == true, "The arena attacker reaches its contact pose near the defender on impact")
	check(seen.get("shake") == shake, "Shake and tilt obey their own setting")
	check(seen.get("flash") == flicker, "Impact flicker obeys its own setting")
	queue.set_fast_forward(true)
	if applied.size() < 4:
		await queue.drained
	check(applied == [ACTION, HEALTH, DEATH, NEXT_TURN],
		"Accessibility settings preserve the ordered authoritative events")
	check(scout.self_modulate == Color.WHITE, "Impact clears its temporary color")
	check(foe.animation == &"death" and not foe.is_playing(), "Death pose persists at the final frame")
	check(foe.position == Vector2(90, 40) and scout.position == Vector2(30, 40), "Damage feedback leaves both units in place")
	check(camera.offset == Vector2(1, 2) and is_zero_approx(camera.rotation), "Impact camera restores its baseline")
	for node: Node in [queue, feedback, camera, foe, scout]:
		node.queue_free()


func test_approved_skill_clips() -> void:
	var arena := RankedArena.new()
	var queue := PresentationQueue.new()
	var feedback := CombatFeedback.new()
	for node: Node in [arena, queue, feedback]:
		root.add_child(node)
	var fighters := [
		{"id": "knight_1", "side": "party", "rank": 1, "rank_size": 1, "hp": 10, "max_hp": 10},
		{"id": "canto1:awakened", "side": "party", "rank": 2, "rank_size": 1, "hp": 10, "max_hp": 10},
		{"id": "foe", "side": "enemy", "rank": 1, "rank_size": 1, "hp": 10, "max_hp": 10},
	]
	check(arena.present({"combatants": fighters, "intents": []}) == OK, "Approved heroes load through the ranked arena")
	var units := arena.sprites()
	if units.size() != 3:
		return
	check(feedback.attach(queue, units, null) == OK, "Approved skills play through the combat queue")
	feedback.set_shake_enabled(false)
	var cases := {
		"knight_strike": ["strike", true], "knight_interpose": ["interpose", false],
		"knight_bash": ["bash", true], "knight_rally": ["rally", false],
		"knight_brace": ["brace", false], "knight_oathblade": ["oathblade", true],
		"awakened_standing_cut": ["standing_cut", true], "awakened_forward_charge": ["forward_charge", true],
		"awakened_defensive_stance": ["defensive_stance", false], "awakened_command": ["command", false],
	}
	for skill: String in cases:
		var actor_id := "knight_1" if skill.begins_with("knight_") else "canto1:awakened"
		var actor := units[actor_id]
		var damages: bool = cases[skill][1]
		var closeup := skill == "knight_strike"
		feedback.set_closeups_enabled(closeup)
		var seen := {}
		var track := func() -> void: seen[actor.frame] = true
		actor.frame_changed.connect(track)
		var skill_id := skill if actor_id == "knight_1" else "canto1:" + skill
		queue.enqueue([{"type": "action_resolved", "actor_id": actor_id, "skill_id": skill_id,
			"target_id": "foe" if damages else actor_id, "result": "hit", "hp_delta": -4 if damages else 0}])
		await process_frame
		check(actor.animation == cases[skill][0] and actor.sprite_frames.get_frame_count(actor.animation) == 6,
			"Combat starts " + skill)
		if closeup:
			check(feedback._closeup_actor != null and feedback._closeup_actor.animation == &"strike",
				"Close-up plays the same Knight skill")
		await queue.drained
		check(seen.has(actor.sprite_frames.get_frame_count(cases[skill][0]) - 1) and actor.animation == &"idle",
			"Final keyframe plays before idle for " + skill)
		actor.frame_changed.disconnect(track)
	for node: Node in [arena, queue, feedback]:
		node.queue_free()


func test_backstab_restores_arena_pose() -> void:
	var arena := RankedArena.new()
	var queue := PresentationQueue.new()
	var feedback := CombatFeedback.new()
	for node: Node in [arena, queue, feedback]:
		root.add_child(node)
	var fighters := [
		{"id": "rogue_1", "side": "party", "rank": 1, "rank_size": 1, "hp": 10, "max_hp": 10},
		{"id": "foe", "side": "enemy", "rank": 1, "rank_size": 1, "hp": 10, "max_hp": 10},
	]
	arena.present({"combatants": fighters, "intents": []})
	var units := arena.sprites()
	feedback.attach(queue, units, null)
	feedback.set_closeups_enabled(false)
	var rogue := units["rogue_1"]
	var start := rogue.position
	var seen := [false]
	feedback.impact_shown.connect(func(target: AnimatedSprite2D) -> void:
		seen[0] = rogue.flip_h and rogue.global_position.x > target.global_position.x and rogue.frame == 3)
	var event := {"type": "action_resolved", "actor_id": "rogue_1", "target_id": "foe",
		"skill_id": "canto1:rogue_backstab", "result": "hit", "hp_delta": -4}
	queue.enqueue([event])
	await queue.drained
	check(seen[0], "Wide view Backstab turns behind the target on its authored contact frame")
	check(rogue.position == start and not rogue.flip_h, "Backstab restores the formation and facing after recovery")
	queue.enqueue([event])
	await create_timer(0.23).timeout
	queue.skip()
	await queue.drained
	check(rogue.position == start and not rogue.flip_h, "Skipping Backstab restores the formation and facing")
	for node: Node in [arena, queue, feedback]:
		node.queue_free()


func test_cinematic_party_action() -> void:
	var arena := RankedArena.new()
	var queue := PresentationQueue.new()
	var feedback := CombatFeedback.new()
	var camera := Camera2D.new()
	for node: Node in [arena, queue, camera, feedback]:
		root.add_child(node)
	camera.position = Vector2(320, 180)
	camera.offset = Vector2(3, -2)
	camera.make_current()
	arena.set_ruins_stage("ruins_hall")
	var fighters := [
		{"id": "priestess_1", "side": "party", "rank": 1, "rank_size": 1, "hp": 10, "max_hp": 15},
		{"id": "knight_1", "side": "party", "rank": 2, "rank_size": 1, "hp": 9, "max_hp": 15},
		{"id": "rogue_1", "side": "party", "rank": 3, "rank_size": 1, "hp": 8, "max_hp": 15},
		{"id": "foe", "side": "enemy", "rank": 1, "rank_size": 1, "hp": 10, "max_hp": 10},
	]
	check(arena.present({"combatants": fighters, "intents": []}) == OK, "Party action has a valid arena")
	var units := arena.sprites()
	feedback.attach(queue, units, camera)
	feedback.set_closeups_enabled(true)
	feedback.set_shake_enabled(false)
	var heal := {"type": "action_resolved", "actor_id": "priestess_1", "target_id": "knight_1",
		"skill_id": "priestess_vigil", "result": "hit", "hp_delta": 3}
	var second := heal.duplicate()
	second["target_id"] = "rogue_1"
	second["hp_delta"] = 2
	var health := {"type": "hp_changed", "unit_id": "knight_1", "hp": 12}
	var events := [heal, health, second, NEXT_TURN]
	var applied: Array[Dictionary] = []
	var cues: Array[int] = []
	var subject_counts: Array[int] = []
	var target_reactions: Array[AnimatedSprite2D] = []
	queue.event_applied.connect(func(event: Dictionary) -> void: applied.append(event))
	feedback.impact_shown.connect(func(unit: AnimatedSprite2D) -> void: target_reactions.append(unit))
	feedback.skill_cue_shown.connect(func(_skill: String, actor: AnimatedSprite2D) -> void:
		cues.append(actor.frame + 1)
		subject_counts.append(feedback._cinematic_sources.size()))
	var source_positions := {}
	for id: String in units:
		source_positions[id] = units[id].global_position
	queue.enqueue(events)
	await queue.drained
	check(cues == [4] and subject_counts == [3], "Party skill plays once at F04 with its two real targets")
	check(target_reactions.is_empty(), "Healing does not play a hit reaction")
	check(applied == events, "A shared cinematic keeps every resolution in server order and applies it once")
	check(camera.offset == Vector2(3, -2) and camera.zoom == Vector2.ONE, "Cinematic restores tactical camera")
	for id: String in units:
		check(units[id].global_position == source_positions[id] and units[id].self_modulate == Color.WHITE,
			"Cinematic restores tactical sprite " + id)
	queue.enqueue(events)
	await process_frame
	queue.skip()
	await queue.drained
	check(not feedback._director.layer.visible and camera.zoom == Vector2.ONE,
		"Skipping a cinematic restores camera and removes the foreground")
	var attack := {"type": "action_resolved", "skill_id": "attack", "actor_id": "foe",
		"target_id": "knight_1", "result": "miss", "hp_delta": 0}
	queue.enqueue([attack])
	await queue.drained
	check(target_reactions.is_empty(), "A cinematic miss does not emit a hit")
	attack["result"] = "critical"
	attack["hp_delta"] = -6
	queue.set_fast_forward(true)
	GameSettings.set_value("reduced_combat_motion", true, false)
	queue.enqueue([attack])
	await process_frame
	check(camera.zoom == Vector2.ONE and camera.offset == Vector2(3, -2),
		"Reduced motion holds the battlefield camera even in cinematic mode")
	await queue.drained
	check(target_reactions.size() == 1 and not feedback._director.layer.visible,
		"Fast cinematic presents a confirmed critical hit once and restores the arena")
	GameSettings.set_value("reduced_combat_motion", false, false)
	for node: Node in [arena, queue, camera, feedback]:
		node.queue_free()


func check(passed: bool, description: String) -> void:
	print("PASS " if passed else "FAIL ", description)
	if not passed:
		failures += 1
