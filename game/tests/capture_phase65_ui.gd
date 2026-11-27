extends SceneTree
## Capture the live combat and pack presenters and a gallery of the imported kit.
## Use --fixed-fps 30 to record the melee sequences at their in-game speed.

const ARENA_HUD := preload("res://scenes/ui/ranked_combat_hud.tscn")
const PACK_HUD := preload("res://scenes/ui/exploration_hud.tscn")
const SHT := ["canto1:knight_strike", "canto1:knight_interpose",
	"canto1:knight_bash", "canto1:knight_oathblade"]
var output: String
var failures := 0


func _initialize() -> void:
	_run.call_deferred()


func _run() -> void:
	var args := OS.get_cmdline_user_args()
	if args.size() != 1 or not DirAccess.dir_exists_absolute(args[0]) or DisplayServer.get_name() == "headless":
		push_error("Pass an existing directory to the capture runner with rendering enabled.")
		quit(1)
		return
	output = args[0]
	root.content_scale_size = Vector2i(640, 360)
	root.size = Vector2i(640, 360)
	GameSettings.set_value("flicker_reduction", false, false)
	GameSettings.set_value("shake", false, false)
	var arena := RankedArena.new()
	root.add_child(arena)
	arena.set_ruins_stage("ruins_hall")
	arena.set_lighting(80, 1.0)
	var actor := "knight_1"
	var foe := "foe_canto1:tide_caller_1"
	var view := {"type": "combat", "round": 2, "active_actor_id": actor, "light": 80,
		"turn_order": [actor, foe], "intents": [{"enemy_id": foe, "intent_type": "attack", "target_id": actor}],
		"combatants": [
			_fighter(actor, "party", "guard"), _fighter(foe, "enemy", "bleed")
		], "actions": SHT.map(func(id: String) -> Dictionary: return {"skill_id": id, "target_ids": [foe]}),
		"items": [{"item_id": "bandage", "remaining": 2, "target_ids": [actor]}], "move_target_ids": [],
		"retreat": {"available": true, "chance_percent": 50}}
	_check(arena.present(view) == OK, "Ranked arena loaded the combat preview")
	var canvas := CanvasLayer.new()
	var hud := ARENA_HUD.instantiate() as CombatHud
	root.add_child(canvas)
	canvas.add_child(hud)
	for language: String in ["en", "vi"]:
		Localization.set_language(language, false)
		GameSettings.set_value("colorblind_icons", language == "vi", false)
		_check(hud.present(view) == OK, "Combat UI in " + language)
		await _frames()
		(hud.skills.get_child(0) as Button).grab_focus()
		await _frames()
		_check(hud.skills.size.x <= hud.size.x and hud.position.x + hud.size.x <= 510,
			"Four combat skills fit beside the action column in " + language)
		_check(hud.get_viewport().gui_get_focus_owner() == hud.skills.get_child(0),
			"The combat focus frame is keyboard reachable in " + language)
		await _shot("combat_" + language)
	var queue := PresentationQueue.new()
	var feedback := CombatFeedback.new()
	var camera := Camera2D.new()
	camera.enabled = false
	for node: Node in [queue, feedback, camera]:
		root.add_child(node)
	_check(feedback.attach(queue, arena.sprites(), camera) == OK, "Combat feedback attached")
	feedback.set_closeups_enabled(false)
	queue.enqueue([{"type": "action_resolved", "actor_id": actor, "target_id": foe,
		"skill_id": "canto1:knight_strike", "result": "hit", "hp_delta": -4}])
	await create_timer(0.38).timeout
	_check(get_nodes_in_group(&"combat_skill_fx").size() == 2, "Strike plays its two mapped effects")
	await _shot("strike_vfx")
	await create_timer(0.6).timeout
	_check(get_nodes_in_group(&"combat_skill_fx").is_empty(), "Transient skill effects clean up")
	queue.enqueue([{"type": "action_resolved", "actor_id": actor, "target_id": actor,
		"skill_id": "canto1:alice_prayer", "result": "miss", "hp_delta": 0}])
	await _frames()
	_check(get_nodes_in_group(&"combat_skill_fx").size() == 1, "A failed prayer plays its separate cue")
	await _shot("prayer_failure_vfx")
	await create_timer(0.45).timeout
	feedback.set_closeups_enabled(true)
	await _capture_attack(queue, feedback, actor, foe, "knight_strike", &"strike", 2)
	var rogue := _fighter("rogue_1", "party", "guard")
	view["combatants"] = [rogue, _fighter(foe, "enemy", "bleed")]
	view["active_actor_id"] = "rogue_1"
	view["turn_order"] = ["rogue_1", foe]
	view["intents"][0]["target_id"] = "rogue_1"
	view["actions"] = ["rogue_shiv", "rogue_backstab", "rogue_throw", "rogue_mark"].map(
		func(id: String) -> Dictionary: return {"skill_id": "canto1:" + id, "target_ids": [foe]})
	arena.present(view)
	hud.present(view)
	feedback.attach(queue, arena.sprites(), camera)
	await _capture_attack(queue, feedback, "rogue_1", foe, "rogue_backstab", &"cast", 2)
	for node: Node in [arena, canvas, queue, feedback, camera]:
		node.queue_free()
	await _frames()
	await _pack()
	await _gallery("skills", "skill_icons")
	await _gallery("items", "item_icons")
	await _gallery("vfx", "skill_effects")
	await _gallery("poses", "caster_keyframes")
	await _vial()
	quit(1 if failures else 0)


func _capture_attack(queue: PresentationQueue, feedback: CombatFeedback, actor: String, foe: String,
		skill: String, clip: StringName, effect_count: int) -> void:
	var impact := {}
	feedback.impact_shown.connect(func(target: AnimatedSprite2D) -> void:
		var attacker := feedback._closeup_actor
		var effects := get_nodes_in_group(&"combat_skill_fx")
		impact["pose"] = attacker.animation == clip and attacker.frame == 1
		impact["gap"] = absf(attacker.position.x - target.position.x)
		impact["effects"] = effects.size() == effect_count and is_equal_approx(effects[0].scale.x, 2.30),
		CONNECT_ONE_SHOT)
	queue.enqueue([{"type": "action_resolved", "actor_id": actor, "target_id": foe,
		"skill_id": "canto1:" + skill, "result": "hit", "hp_delta": -4}])
	await process_frame
	var attacker := feedback._closeup_actor
	var initial_gap := absf(attacker.position.x - feedback._closeup_target.position.x)
	_check(attacker.frame == 0 and get_nodes_in_group(&"combat_skill_fx").is_empty(), skill + " starts with a clean wind-up")
	if clip == &"cast":
		_check(attacker.sprite_frames == UiArt.caster_poses(skill), skill + " uses its dedicated keyframes")
	for frame in range(35):
		await RenderingServer.frame_post_draw
		var picture := root.get_texture().get_image()
		if picture.save_png(output.path_join("%s-%02d.png" % [skill, frame])) != OK:
			_check(false, "Could not save frame for " + skill)
		if frame == 0:
			picture.save_png(output.path_join(skill + "_windup.png"))
		if not impact.is_empty() and not impact.has("captured"):
			impact["captured"] = true
			picture.save_png(output.path_join("backstab_vfx.png" if clip == &"cast" else skill + "_impact.png"))
	_check(impact.get("pose", false) and impact.get("effects", false) and float(impact.get("gap", INF)) < initial_gap * 0.55,
		skill + " reaches the target and starts both enlarged effects on its contact keyframe")
	await create_timer(0.3).timeout


func _fighter(id: String, side: String, status: String) -> Dictionary:
	return {"id": id, "side": side, "rank": 1, "rank_size": 1, "hp": 18, "max_hp": 24,
		"stress": 0, "dead": false, "last_breath": false, "statuses": [{"status_id": status, "remaining": 2, "stacks": 1}]}


func _pack() -> void:
	var room := preload("res://scenes/exploration_room.tscn").instantiate() as ExplorationRoom
	var hud := PACK_HUD.instantiate() as ExplorationHud
	var canvas := CanvasLayer.new()
	root.add_child(room)
	root.add_child(canvas)
	canvas.add_child(hud)
	room.set_physics_process(false)
	var ids: Array = UiArt.table("items").keys().slice(0, 16)
	var view := {"type": "exploration", "room_id": "room_1", "light": 90, "exits": ["west", "east"],
		"expedition": {"room_template": "hall", "feature": "none", "light_band": "bright", "actions": ["move"],
			"hunger": {"rooms_until_meal": 3, "rations_required": 1},
			"party": [{"id": "knight_1", "max_hp": 24, "hp": 18, "stress": 0}],
			"pack": ids.map(func(id: String) -> Dictionary: return {"id": "canto1:" + id, "kind": "found_loot"}),
			"map": [{"room_id": "room_1", "visited": true, "x": 0, "y": 0}]}}
	_check(room.present(view) == OK, "Ruins Hall exploration presenter loaded")
	for language: String in ["en", "vi"]:
		Localization.set_language(language, false)
		_check(hud.present(view) == OK, "Inventory UI in " + language)
		await _frames()
		var slot := hud.get_node("%PackSlots").get_child(2) as Button
		if hud._selected_slot != 2:
			slot.pressed.emit()
		slot.grab_focus()
		await _frames()
		var chosen := hud.get_node("%Selected") as Label
		_check(slot.icon != null and (chosen.get_node("Rarity") as TextureRect).texture != null
			and slot.get_global_rect().end.x <= 640 and slot.get_global_rect().end.y <= 360,
			"Inventory item and rarity glyph fit in " + language)
		await _shot("inventory_" + language)
	room.queue_free()
	canvas.queue_free()
	await _frames()


func _gallery(section: String, filename: String) -> void:
	var plate := ColorRect.new()
	plate.color = Color("#1A1F1E")
	plate.size = Vector2(640, 360)
	root.add_child(plate)
	var keys := UiArt.table(section).keys()
	if section == "poses":
		keys = ["knight_strike", "awakened_forward_charge", "rogue_backstab", "barber_bonesaw",
			"dust_silver_seams", "priestess_prayer", "julian_shield_bash", "alice_healing"]
	var columns := 8 if section == "skills" else 7
	if section == "poses":
		columns = 4
	var row_height := 130 if section == "poses" else 58
	var effects: Array[Sprite2D] = []
	for i in range(keys.size()):
		var texture := PlaceholderArt.skill_pose(keys[i]) if section == "poses" else UiArt.texture(section, keys[i])
		var art := Sprite2D.new()
		art.texture = texture
		art.texture_filter = CanvasItem.TEXTURE_FILTER_NEAREST
		if section == "vfx":
			art.hframes = texture.get_width() / 32
			art.frame = art.hframes / 2
			effects.append(art)
		else:
			art.scale = Vector2(0.55, 0.55)
		var x := fposmod(i, columns) * (640.0 / columns)
		art.position = Vector2(x + 640.0 / columns * 0.5, row_height * 0.38 + floori(i / float(columns)) * row_height)
		plate.add_child(art)
		var label := Label.new()
		label.text = str(keys[i]).replace("_", " ")
		label.add_theme_font_size_override("font_size", 8)
		label.text_overrun_behavior = TextServer.OVERRUN_TRIM_ELLIPSIS
		label.size.x = 640.0 / columns
		label.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
		label.position = Vector2(x, art.position.y + (44 if section == "poses" else 18))
		plate.add_child(label)
	await _frames()
	await _shot(filename)
	if section == "vfx":
		for sample in range(8):
			for effect: Sprite2D in effects:
				effect.frame = floori(sample * effect.hframes / 8.0)
			await _shot("effects-%02d" % sample)
	plate.queue_free()
	await _frames()


func _vial() -> void:
	var loading := LoadingScreen.new()
	loading.region = "tidecaves"
	root.add_child(loading)
	await _frames()
	for i in range(25):
		var amount := minf(i / 24.0, 0.995)
		# Report only when progress changes, while the captured grains keep falling.
		if i % 3 == 0 or i == 24:
			loading.report(amount)
		await create_timer(0.075).timeout
		await _shot("vial-%02d" % i)
	loading.report(1.0)


func _frames() -> void:
	await process_frame
	await process_frame


func _shot(filename: String) -> void:
	await RenderingServer.frame_post_draw
	_check(root.get_texture().get_image().save_png(output.path_join(filename + ".png")) == OK, "Rendered " + filename)


func _check(condition: bool, description: String) -> void:
	print("PASS " if condition else "FAIL ", description)
	if not condition:
		failures += 1
