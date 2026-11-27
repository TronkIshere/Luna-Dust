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
	var pack_path := ProjectSettings.globalize_path("res://").path_join("../content/cantos/canto_01/classes.json").simplify_path()
	var pack: Dictionary = JSON.parse_string(FileAccess.get_file_as_string(pack_path))
	for member: Dictionary in pack["classes"] + pack["prologue"]["kits"]:
		actor = str(member["id"]).trim_prefix("canto1:") + "_1"
		view["combatants"] = [_fighter(actor, "party", "guard"), _fighter(foe, "enemy", "bleed")]
		view["active_actor_id"] = actor
		view["turn_order"] = [actor, foe]
		view["intents"][0]["target_id"] = actor
		var attacks: Array = member["skills"].filter(func(skill: Dictionary) -> bool: return skill["target"] == "opponent")
		view["actions"] = attacks.slice(0, 4).map(
			func(skill: Dictionary) -> Dictionary: return {"skill_id": skill["id"], "target_ids": [foe]})
		arena.present(view)
		hud.present(view)
		feedback.attach(queue, arena.sprites(), camera)
		for skill: Dictionary in attacks:
			await _capture_attack(queue, feedback, actor, foe, skill["id"])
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


func _capture_attack(queue: PresentationQueue, feedback: CombatFeedback, actor: String, foe: String, id: String) -> void:
	var skill := id.trim_prefix("canto1:")
	var profile := UiArt.attack(id)
	var clip := CharacterArt.skill_clip(feedback._units[actor], id)
	var motion: String = profile.get("motion", "")
	var backstab := motion == "backstab"
	var stationary := motion in ["hold", "throw"]
	var impact := {}
	var note_cue := func(event_id: String, presenter: AnimatedSprite2D) -> void:
		if event_id == id and presenter == feedback._closeup_actor:
			impact["contact"] = presenter.animation == clip and presenter.frame == 3
	var note_impact := func(target: AnimatedSprite2D) -> void:
		var attacker := feedback._closeup_actor
		impact["x"] = attacker.position.x
		impact["target_x"] = target.position.x
		impact["turned"] = attacker.flip_h
		if backstab or skill == "knight_strike":
			var effects := get_nodes_in_group(&"combat_skill_fx")
			impact["fx"] = not effects.is_empty() and is_equal_approx(effects.back().scale.x, 2.30)
	feedback.impact_shown.connect(note_impact, CONNECT_ONE_SHOT)
	feedback.skill_cue_shown.connect(note_cue)
	queue.enqueue([{"type": "action_resolved", "actor_id": actor, "target_id": foe,
		"skill_id": id, "result": "hit", "hp_delta": -4}])
	await process_frame
	var origin := feedback._closeup_actor.position.x
	var frames := feedback._closeup_actor.sprite_frames
	_check(not profile.is_empty() and frames.has_animation(clip) and frames.get_frame_count(clip) == 6
		and frames.get_frame_texture(clip, profile.get("contact", 0)).get_size() == Vector2(256, 256), skill + " uses a dedicated 256×256 attack clip")
	for frame in range(42 if backstab else 27):
		await RenderingServer.frame_post_draw
		var contact_picture := not impact.is_empty() and not impact.has("captured")
		if backstab or contact_picture:
			var picture := root.get_texture().get_image()
			if backstab and picture.save_png(output.path_join("rogue_backstab-%02d.png" % frame)) != OK:
				_check(false, "Could not save Backstab frame")
			if contact_picture:
				_check(picture.save_png(output.path_join(skill + "_impact.png")) == OK, "Rendered " + skill)
		if contact_picture:
			impact["captured"] = true
	var reached := float(impact.get("x", INF))
	_check(impact.get("contact", false) and impact.get("fx", true) and impact.get("captured", false), skill + " syncs its impact")
	if backstab:
		_check(reached > float(impact.get("target_x", INF)) and impact.get("turned", false), "Backstab reaches the rear, turns and strikes")
	elif stationary:
		_check(is_equal_approx(reached, origin), skill + " attacks from its own position")
	await create_timer(0.50).timeout
	if feedback._closeup.visible:
		await queue.drained
	if feedback.impact_shown.is_connected(note_impact):
		feedback.impact_shown.disconnect(note_impact)
	feedback.skill_cue_shown.disconnect(note_cue)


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
