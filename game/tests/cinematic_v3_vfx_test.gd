extends SceneTree
## Headless verifies runtime cues. Pass an existing directory to capture the same cases with the renderer.

const CASES := [
	["knight-strike", "knight_1", "canto1:repeater", "knight_strike", "physical_slash", "ruins_hall", false],
	["repeater-cut", "enemy", "canto1:repeater", "canto1:repeater_cut", "physical_slash", "ruins_hall", false],
	["matriarch-pull", "enemy", "canto1:tide_eye_matriarch", "canto1:tide_eye_matriarch_high_tide", "sea_sweep", "boss_tide_matriarch", true],
	["tidewarden-crush", "enemy", "canto1:tidewarden", "canto1:tidewarden_crush", "heavy_impact", "boss_tidewarden_grotto", false],
	["knight-miss", "knight_1", "canto1:repeater", "knight_strike", "", "ruins_hall", false],
]
var output := ""
var failures := 0
var measurements := {}
var baseline := false
var sequence := false


func _initialize() -> void:
	_run.call_deferred()


func _run() -> void:
	var args := OS.get_cmdline_user_args()
	if not args.is_empty():
		output = args[0]
		if DisplayServer.get_name() == "headless" or not DirAccess.dir_exists_absolute(output):
			push_error("V3 captures need an existing directory and a renderer.")
			quit(1)
			return
		root.size = Vector2i(640, 360)
		root.content_scale_size = Vector2i(640, 360)
	baseline = args.has("--baseline")
	sequence = args.has("--sequence")
	if baseline:
		var registry := preload("res://src/presentation/combat_cinematic_vfx.gd")
		registry._checked = true
		registry._recipes.clear()
		UiArt._v4_loaded = true
		UiArt._v4 = {}
	for scenario: Array in CASES:
		await _case(scenario)
	if not output.is_empty():
		var report := FileAccess.open(output.path_join("render-metrics.json"), FileAccess.WRITE)
		report.store_string(JSON.stringify(measurements, "\t"))
	print("Cinematic V3: ", CASES.size(), " scenarios, ", failures, " failures")
	quit(1 if failures else 0)


func _case(scenario: Array) -> void:
	var name: String = scenario[0]
	var actor_id: String = scenario[1]
	var type_id: String = scenario[2]
	var effect: String = scenario[4]
	if not effect.is_empty() and not baseline:
		var key := str(scenario[3]).trim_prefix("canto1:")
		effect = UiArt.cinematic_profile(key, {"cinematic_vfx": effect})["cinematic_vfx"]
	var pulls: bool = scenario[6]
	var target_id := "enemy" if actor_id == "knight_1" else ("knight_2" if pulls else "knight_1")
	var arena := RankedArena.new()
	var camera := Camera2D.new()
	var queue := PresentationQueue.new()
	var feedback := CombatFeedback.new()
	var hud_layer := CanvasLayer.new()
	hud_layer.layer = 2
	for node: Node in [arena, camera, queue, feedback, hud_layer]:
		root.add_child(node)
	var hud := preload("res://scenes/ui/ranked_combat_hud.tscn").instantiate() as CombatHud
	hud_layer.add_child(hud)
	camera.position = Vector2(320, 180)
	camera.make_current()
	arena.set_ruins_stage(scenario[5])
	arena.set_lighting(79, 1.0)
	var view := {
		"type": "combat", "frame": "normal", "round": 1, "active_actor_id": actor_id, "light": 79,
		"turn_order": ["knight_1", "enemy", "knight_2"], "intents": [],
		"combatants": [
			_unit("knight_1", "knight", "party", 1, 1),
			_unit("knight_2", "knight", "party", 4, 1),
			_unit("enemy", type_id, "enemy", 1, 2 if PlaceholderArt.is_boss(type_id) else 1),
		],
		"actions": [{"skill_id": "knight_strike", "target_ids": ["enemy"]}], "move_target_ids": [],
		"items": [], "retreat": {"available": true, "chance_percent": 63},
	}
	if not _check(arena.present(view) == OK and hud.present(view) == OK, name + " prepares an arena"):
		return
	var units := arena.sprites()
	feedback.attach(queue, units, camera)
	feedback.set_closeups_enabled(true)
	feedback.set_shake_enabled(false)
	feedback.set_flicker_enabled(true)
	var timeline_done := [false]
	var shown_hits := [0]
	var reached_cue := [false]
	feedback.skill_cue_shown.connect(func(_skill: String, _unit: AnimatedSprite2D) -> void:
		reached_cue[0] = true)
	queue.drained.connect(func() -> void: timeline_done[0] = true, CONNECT_ONE_SHOT)
	feedback.impact_shown.connect(func(_unit: AnimatedSprite2D) -> void: shown_hits[0] += 1)
	var events := [{"type": "action_resolved", "actor_id": actor_id, "target_id": target_id,
		"skill_id": scenario[3], "result": "miss" if effect.is_empty() else "hit",
		"hp_delta": 0 if effect.is_empty() or pulls else -5}]
	if pulls:
		events.append({"type": "rank_changed", "unit_id": target_id, "from_rank": 4, "to_rank": 2})
	var applied: Array[Dictionary] = []
	queue.event_applied.connect(func(event: Dictionary) -> void: applied.append(event))
	var formation := units[target_id].position
	var seen := {}
	if not output.is_empty():
		await RenderingServer.frame_post_draw
		measurements[name] = {"tactical": _metrics()}
		root.get_texture().get_image().save_png(output.path_join(name + "-tactical.png"))
	queue.enqueue(events)
	for tick in range(180):
		if timeline_done[0]:
			break
		await process_frame
		if baseline and reached_cue[0] and not seen.has(3):
			seen[3] = true
			await RenderingServer.frame_post_draw
			root.get_texture().get_image().save_png(output.path_join(name + "-f04.png"))
			measurements[name]["impact"] = _metrics()
		for vfx in get_nodes_in_group(&"combat_skill_fx"):
			if not vfx.has_meta(&"cinematic_v3_effect"):
				continue
			var atlas := vfx as Sprite2D
			_check(atlas.get_meta(&"cinematic_v3_effect") == effect, name + " uses its effect family")
			if not seen.has(atlas.frame):
				seen[atlas.frame] = true
				if atlas.frame == 3:
					_check(feedback._closeup_actor.frame == 3, name + " peaks with body F04")
					_check(atlas.transform.y.y > 0.0, name + " preserves the top of the atlas when mirrored")
					if pulls:
						_check(atlas.transform.x.x > 0.0, name + " is mirrored toward the caster for a resolved pull")
					if not output.is_empty():
						await RenderingServer.frame_post_draw
						root.get_texture().get_image().save_png(output.path_join(name + "-f04.png"))
						measurements[name]["impact"] = _metrics()
		if sequence and tick % 2 == 0:
			await RenderingServer.frame_post_draw
			root.get_texture().get_image().save_png(output.path_join("%s-%03d.png" % [name, tick / 2]))

	if not baseline:
		_check(seen.is_empty() if effect.is_empty() else seen.size() == 6, name + " plays its authored VFX frames")
	_check(shown_hits[0] == (0 if effect.is_empty() or pulls else 1), name + " presents only confirmed physical contacts")
	_check(applied == events and units[target_id].position == formation and camera.zoom == Vector2.ONE,
		name + " leaves the wire order and tactical formation intact")
	for node: Node in [hud_layer, feedback, queue, camera, arena]:
		node.queue_free()
	await process_frame


func _metrics() -> Dictionary:
	return {
		"draw_calls": Performance.get_monitor(Performance.RENDER_TOTAL_DRAW_CALLS_IN_FRAME),
		"texture_bytes": Performance.get_monitor(Performance.RENDER_TEXTURE_MEM_USED),
		"rendered_objects": Performance.get_monitor(Performance.RENDER_TOTAL_OBJECTS_IN_FRAME),
	}


func _unit(id: String, type: String, side: String, rank: int, size: int) -> Dictionary:
	return {"id": id, "type_id": type, "side": side, "rank": rank, "rank_size": size,
		"hp": 24, "max_hp": 24, "dead": false, "last_breath": false, "stress": 0, "statuses": []}


func _check(value: bool, message: String) -> bool:
	if not value:
		failures += 1
		push_error(message)
	return value
