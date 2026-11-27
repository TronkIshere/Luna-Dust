extends SceneTree

const HUD := preload("res://scenes/ui/ranked_combat_hud.tscn")
const ALLY := "knight_1"
const FOE := "foe_canto1:tide_caller_1"

var _arena := RankedArena.new()
var _queue := PresentationQueue.new()
var _guard: CombatStatusFx
var _bleed: CombatStatusFx
var _caption := Label.new()
var _output := ""
var _failures := 0
var _frame := 0


func _initialize() -> void:
	_run.call_deferred()


func _run() -> void:
	var args := OS.get_cmdline_user_args()
	if not args.is_empty():
		_output = args[0]
		if not DirAccess.dir_exists_absolute(_output) or DisplayServer.get_name() == "headless":
			push_error("Captures require a renderer and an existing output directory.")
			quit(1)
			return
	root.content_scale_size = Vector2i(640, 360)
	root.size = Vector2i(640, 360)
	GameSettings.set_value("flicker_reduction", false, false)
	root.add_child(_arena)
	root.add_child(_queue)
	var hud := HUD.instantiate() as CombatHud
	root.add_child(hud)
	hud.hide()
	_queue.event_applied.connect(_arena.apply_event)
	_check(hud.attach(_queue, false, _arena.show_status_tick) == OK, "Ranked HUD routes Bleed into the presentation queue")
	_arena.set_ruins_stage("ruins_hall")
	_arena.set_lighting(90, 1.0)
	var view := {"type": "combat", "intents": [], "active_actor_id": ALLY, "combatants": [
		_fighter(ALLY, "party"), _fighter(FOE, "enemy"),
	]}
	_check(_arena.present(view) == OK, "Production arena loads Knight and Tide Caller")
	_guard = _effect_for(ALLY)
	_bleed = _effect_for(FOE)
	_make_caption()
	_check(not _guard.guard.visible and not _bleed.bleed.visible, "No status means no world cue")
	await _capture("Trước khi nhận trạng thái")
	await _send([_apply(ALLY, "guard", 2), _apply(FOE, "bleed", 3)])
	_check(_guard.guard.animation == &"apply" and _guard._guard_rim.enabled
		and _bleed.bleed.animation == &"apply", "Guard rises and Bleed shows the initial cut from applied events")
	await _capture("Vòng 1  ·  Guard 2 lượt  ·  Bleed 3 lượt")
	await create_timer(0.09).timeout
	await _capture("Vòng 1  ·  Vòng Guard trồi lên")
	await create_timer(0.60).timeout
	_check(_guard.guard.animation == &"hold" and _bleed.bleed.animation == &"hold"
		and not _guard._guard_rim.enabled, "Both cues hold after their entry animations and the rim light ends")
	await _capture("Vòng 1  ·  Guard và Bleed vẫn còn")
	await _draw_tick("Vòng 1  ·  Bleed rơi giọt lần đầu", 17, false)

	view["combatants"][0]["statuses"] = [_condition("guard", 1)]
	view["combatants"][1]["statuses"] = [_condition("bleed", 2)]
	view["combatants"][1]["hp"] = 17
	view["active_actor_id"] = FOE
	var untouched := view.duplicate(true)
	_check(_arena.present(view) == OK and view == untouched and _guard.guard.animation == &"hold"
		and _bleed.bleed.animation == &"hold", "Refreshing durations preserves both cues and leaves the view untouched")
	await _send([{"type": "round_started", "round": 2}, {"type": "turn_started", "actor_id": FOE}])
	await _draw_tick("Vòng 2  ·  Bleed rơi giọt  ·  Guard vẫn giữ", 14, false)
	_check(_guard.guard.visible and _bleed.bleed.visible, "An ordinary turn boundary clears neither status")
	var guard_before := _guard.guard.global_position
	await _send([{"type": "rank_changed", "unit_id": ALLY, "to_rank": 2}])
	_check(is_equal_approx(_guard.guard.global_position.x, guard_before.x - 68.0) and _guard.guard.visible,
		"Guard remains on the protected unit when its rank changes")
	await _send([{"type": "rank_changed", "unit_id": ALLY, "to_rank": 1}, _expire(ALLY, "guard")])
	_check(not _guard.guard.visible and _bleed.bleed.visible, "Guard expiry removes only Guard")
	await _capture("Guard hết hạn  ·  Bleed vẫn còn")
	await _draw_tick("Vòng 3  ·  Bleed rơi giọt lần cuối", 11, true)
	_check(not _bleed.bleed.visible, "Bleed expires after the final tick in the same response")
	await _capture("Bleed hết hạn  ·  Hai hiệu ứng đã tắt")

	GameSettings.set_value("flicker_reduction", true, false)
	view["combatants"][0]["statuses"] = [_condition("guard", 2), _condition("bleed", 2)]
	view["combatants"][1]["statuses"] = []
	_check(_arena.present(view) == OK and _guard.guard.visible and _guard.bleed.visible,
		"A refreshed view restores both statuses on the same actor")
	await _send([_apply(ALLY, "guard", 2), _apply(ALLY, "bleed", 2), _tick(ALLY)])
	_check(_guard.guard.animation == &"hold" and _guard.bleed.animation == &"hold"
		and not _guard._guard_rim.enabled, "Reduced flicker keeps steady status cues without pulses")
	await _send([{"type": "item_used", "actor_id": ALLY, "target_id": ALLY, "item_id": "bandage"},
		_expire(ALLY, "bleed")])
	_check(_guard.guard.visible and not _guard.bleed.visible, "Bandage removal clears Bleed immediately")
	GameSettings.set_value("flicker_reduction", false, false)
	await _send([_apply(ALLY, "bleed", 2)])
	_queue.enqueue([_tick(ALLY), _expire(ALLY, "bleed")])
	_queue.skip()
	await _queue.drained
	_check(_guard.guard.visible and not _guard.bleed.visible, "Skipping a queued tick still applies expiry")
	await _send([_apply(FOE, "bleed", 2), {"type": "unit_died", "unit_id": FOE}])
	_check(not _bleed.bleed.visible, "Death immediately clears the defeated unit's cues")
	await _send([{"type": "battle_ended", "outcome": "victory"}])
	_check(not _guard.guard.visible, "Ending combat clears surviving status cues")
	quit(1 if _failures else 0)


func _draw_tick(caption: String, hp_after: int, expires: bool) -> void:
	var done := [false]
	_queue.drained.connect(func() -> void: done[0] = true, CONNECT_ONE_SHOT)
	var events := [_tick(FOE), {"type": "hp_changed", "unit_id": FOE, "hp": hp_after}]
	if expires:
		events.append(_expire(FOE, "bleed"))
	_queue.enqueue(events)
	await process_frame
	_check(_bleed.bleed.animation == &"tick" and not done[0], "Bleed plays in the queue before HP and expiry")
	var last_frame := -1
	var deadline := Time.get_ticks_msec() + 3000
	while not done[0] and Time.get_ticks_msec() < deadline:
		if _bleed.bleed.frame != last_frame:
			last_frame = _bleed.bleed.frame
			await _capture(caption)
		await process_frame
	_check(done[0] and last_frame > 0, "Drips advance through multiple frames and the queue drains")


func _send(events: Array) -> void:
	_queue.enqueue(events)
	await _queue.drained


func _fighter(id: String, side: String) -> Dictionary:
	var fighter := {"id": id, "side": side, "rank": 1, "rank_size": 1, "hp": 20, "max_hp": 20,
		"dead": false, "last_breath": false, "statuses": []}
	if side == "enemy":
		fighter["type_id"] = "canto1:tide_caller"
	return fighter


func _effect_for(id: String) -> CombatStatusFx:
	return _arena.sprites()[id].get_parent().get_node("StatusFx") as CombatStatusFx


func _condition(id: String, turns: int) -> Dictionary:
	return {"status_id": id, "remaining": turns, "stacks": 1}


func _apply(unit: String, id: String, turns: int) -> Dictionary:
	return {"type": "status_applied", "unit_id": unit, "status": _condition(id, turns)}


func _tick(unit: String) -> Dictionary:
	return {"type": "status_tick", "unit_id": unit, "status_id": "bleed"}


func _expire(unit: String, id: String) -> Dictionary:
	return {"type": "status_expired", "unit_id": unit, "status_id": id}


func _make_caption() -> void:
	var layer := CanvasLayer.new()
	root.add_child(layer)
	layer.add_child(_caption)
	_caption.position = Vector2(0, 12)
	_caption.size.x = 640
	_caption.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	_caption.add_theme_font_size_override("font_size", 16)
	_caption.add_theme_color_override("font_color", Color("#DECEB1"))
	_caption.add_theme_color_override("font_outline_color", Color("#161618"))
	_caption.add_theme_constant_override("outline_size", 5)


func _capture(caption: String) -> void:
	if _output.is_empty():
		return
	_caption.text = caption
	await RenderingServer.frame_post_draw
	var path := _output.path_join("status-%03d.png" % _frame)
	_check(root.get_texture().get_image().save_png(path) == OK, "Rendered " + path.get_file())
	_frame += 1


func _check(ok: bool, description: String) -> void:
	print("PASS " if ok else "FAIL ", description)
	if not ok:
		_failures += 1
