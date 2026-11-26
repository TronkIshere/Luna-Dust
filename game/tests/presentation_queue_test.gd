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
	foe.sprite_frames = load("res://assets/slice/foe_combat.tres") as SpriteFrames
	scout.sprite_frames = load("res://assets/slice/scout_combat.tres") as SpriteFrames
	foe.position = Vector2(90, 40)
	scout.position = Vector2(30, 40)
	camera.offset = Vector2(1, 2)
	for node: Node in [queue, feedback, camera, foe, scout]:
		root.add_child(node)
	var units: Dictionary[String, AnimatedSprite2D] = {"foe": foe, "scout": scout}
	check(feedback.attach(queue, units, camera) == OK, "Combat feedback registers")
	feedback.set_shake_enabled(shake)
	feedback.set_flicker_enabled(flicker)
	var applied: Array[Dictionary] = []
	queue.event_applied.connect(func(event: Dictionary) -> void: applied.append(event))
	# Read the flash and the camera at the moment the hit lands: the flash lasts 60 ms, so a long frame can apply
	# and clear it between two polls (#318).
	var seen := {}
	feedback.impact_shown.connect(func(target: AnimatedSprite2D) -> void:
		seen["target"] = target
		seen["flash"] = target.self_modulate != Color.WHITE
		seen["shake"] = camera.offset != Vector2(1, 2) and not is_zero_approx(camera.rotation))
	queue.enqueue([ACTION, HEALTH, DEATH, NEXT_TURN])
	var deadline := Time.get_ticks_msec() + 1000
	while seen.is_empty() and Time.get_ticks_msec() < deadline:
		await process_frame
	check(seen.get("target") == scout and feedback.get_child_count() > 0, "Impact played")
	check(seen.get("shake") == shake, "Shake and tilt obey their own setting")
	check(seen.get("flash") == flicker, "Impact flicker obeys its own setting")
	queue.set_fast_forward(true)
	await queue.drained
	check(applied == [ACTION, HEALTH, DEATH, NEXT_TURN],
		"Accessibility settings preserve the ordered authoritative events")
	check(scout.self_modulate == Color.WHITE, "Impact clears its temporary color")
	check(foe.animation == &"death" and not foe.is_playing(), "Death pose persists at the final frame")
	check(foe.position == Vector2(90, 40) and scout.position == Vector2(30, 40), "Damage feedback leaves both units in place")
	check(camera.offset == Vector2(1, 2) and is_zero_approx(camera.rotation), "Impact camera restores its baseline")
	for node: Node in [queue, feedback, camera, foe, scout]:
		node.queue_free()


func check(passed: bool, description: String) -> void:
	print("PASS " if passed else "FAIL ", description)
	if not passed:
		failures += 1
