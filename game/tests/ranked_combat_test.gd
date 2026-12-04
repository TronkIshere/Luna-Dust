extends SceneTree

const HUD := preload("res://scenes/ui/ranked_combat_hud.tscn")
const SCENE := preload("res://scenes/ranked_combat.tscn")
const EXPEDITION_STRESS_EVENTS := ["stress_break", "stress_collapse", "stress_tic"]
var _failures := 0


func _initialize() -> void:
	_run.call_deferred()


func _run() -> void:
	Localization.set_language("en", false)
	var scene := SCENE.instantiate()
	scene.free()
	var arena := RankedArena.new()
	var queue := PresentationQueue.new()
	var camera := Camera2D.new()
	var feedback := CombatFeedback.new()
	var hud := HUD.instantiate() as CombatHud
	for node: Node in [arena, queue, camera, feedback, hud]:
		root.add_child(node)
	var view := {
		"type": "combat", "frame": "normal", "round": 1, "active_actor_id": "knight_1", "light": 58,
		"turn_order": ["knight_1", "barber_surgeon_2", "dustreader_3", "foe_warden", "foe_witch", "foe_guard"],
		"combatants": [
			_fighter("knight_1", "party", 1, 2), _fighter("barber_surgeon_2", "party", 3, 1),
			_fighter("dustreader_3", "party", 4, 1), _fighter("foe_warden", "enemy", 1, 2),
			_fighter("foe_witch", "enemy", 3, 1), _fighter("foe_guard", "enemy", 4, 1),
		],
		"intents": [{"enemy_id": "foe_warden", "intent_type": "attack", "skill_id": "bash", "target_id": "knight_1"}],
		"actions": [{"skill_id": "knight_strike", "target_ids": ["foe_warden", "foe_witch"]}],
		"move_target_ids": ["barber_surgeon_2"],
		"items": [{"item_id": "bandage", "target_ids": ["knight_1"], "remaining": 2}],
		"retreat": {"available": true, "chance_percent": 63},
	}
	check(arena.present(view) == OK, "Each side can render three units filling four rank slots")
	check(root.content_scale_mode == Window.CONTENT_SCALE_MODE_CANVAS_ITEMS,
		"Visible combat draws the original atlas at the window's resolution")
	arena.hide()
	check(root.content_scale_mode == Window.CONTENT_SCALE_MODE_CANVAS_ITEMS,
		"Exploration also draws UI at the window's resolution")
	arena.show()
	check(root.content_scale_mode == Window.CONTENT_SCALE_MODE_CANVAS_ITEMS,
		"Returning to the arena restores native rendering")
	check(arena.sprites().size() == 6, "Each two-slot combatant is one sprite with one identity")
	var knight := arena.sprites()["knight_1"]
	var base_scale := knight.scale.x
	arena.set_ruins_stage("ruins_hall")
	var hall := arena.get_node("RuinsHallCombat") as Node2D
	var sky := hall.get_node("SkyWeather")
	var foot := arena.unit_position("knight_1").y + (knight.offset.y + 116.0) * knight.scale.y
	check(hall.visible and is_equal_approx(knight.scale.x, base_scale * 1.2)
		and foot > hall.position.y + 182.0 and foot < 220.0,
		"Ruins Hall displays the approved combat art at 1.2x with feet on the floor and above the HUD")
	check(sky._stars.size() >= 25 and sky.get_child_count() == 1 and hall.has_node("Fireflies"),
		"Ruins Hall combat loads stars, moving clouds and a separate firefly layer")
	var reduced: bool = GameSettings.value("flicker_reduction")
	GameSettings.set_value("flicker_reduction", true, false)
	check(not sky.is_processing(), "Reduced flicker freezes Ruins Hall weather effects")
	GameSettings.set_value("flicker_reduction", false, false)
	var elapsed: float = sky.elapsed
	await create_timer(0.05).timeout
	check(sky.elapsed > elapsed, "Ruins Hall weather advances during combat")
	GameSettings.set_value("flicker_reduction", reduced, false)
	arena.set_ruins_stage("")
	check(not hall.is_inside_tree() and is_equal_approx(knight.scale.x, base_scale), "Leaving the Hall restores standard arena art and scale")
	var knight_before := arena.unit_position("knight_1")
	var enemy_before := arena.unit_position("foe_warden")
	check(knight_before.x == (RankedArena.rank_x("party", 1) + RankedArena.rank_x("party", 2)) * 0.5
		and enemy_before.x == (RankedArena.rank_x("enemy", 1) + RankedArena.rank_x("enemy", 2)) * 0.5,
		"Two-slot party and enemy center between the correct mirrored ranks")
	check(arena.unit_position("dustreader_3").x == RankedArena.rank_x("party", 4)
		and arena.unit_position("foe_guard").x == RankedArena.rank_x("enemy", 4),
		"Last party and enemy slots remain distinct")
	var overlap := view.duplicate(true)
	overlap["combatants"][1]["rank"] = 2
	check(arena.present(overlap) == ERR_INVALID_DATA and arena.unit_position("knight_1") == knight_before,
		"An overlapping view cannot partially replace the existing formation")
	var outside := view.duplicate(true)
	outside["combatants"][2]["rank_size"] = 2
	check(arena.present(outside) == ERR_INVALID_DATA, "A two-slot actor cannot overflow rank four")
	check(feedback.attach(queue, arena.sprites(), camera) == OK and hud.attach(queue, false) == OK,
		"Ranked battle registers HUD and feedback")
	var file := ProjectSettings.globalize_path("res://../contracts/wire/schema.json")
	var schema: Variant = JSON.parse_string(FileAccess.get_file_as_string(file))
	check(schema is Dictionary, "v2 contract available for combat presenter coverage")
	if schema is Dictionary:
		for entry: Dictionary in schema["$defs"]["event"]["oneOf"]:
			var type: String = entry["properties"]["type"]["const"]
			if type in ["run_started", "run_ended", "room_entered"]:
				continue
			if type in EXPEDITION_STRESS_EVENTS:
				continue
			if type in ExplorationHud.EVENT_TYPES and type not in [
				"battle_started", "hp_changed", "last_breath", "last_breath_ended", "unit_died",
			]:
				continue
			check(queue.has_presenter(type), "Registered v2 combat presenter " + type)

	check(hud.present(view) == OK and not hud.move.disabled and not hud.items.disabled and not hud.retreat.disabled,
		"Legal v2 movement, items and retreat are shown")
	check(hud.retreat.tooltip_text.contains("63%"), "Retreat preview uses authoritative chance")
	check(hud.aim_name.text == RankedArena.short_name("foe_warden")
		and hud.get_node("%TargetHealth").text == tr("ui.arena.hp") % [22, 25]
		and hud.get_node("%TargetIntent").text == RankedArena.intent_details(view["intents"][0]),
		"The dossier shows the inspected opponent's health and intent from the combat view")
	var commands: Array[Dictionary] = []
	var previews: Array[Dictionary] = []
	var choices: Array = []
	hud.command_requested.connect(func(cmd: Dictionary) -> void: commands.append(cmd))
	hud.preview_requested.connect(func(q: Dictionary) -> void: previews.append(q))
	hud.targets_changed.connect(func(ids: Array) -> void: choices.append(ids))
	await process_frame
	hud.move.pressed.emit()
	check(hud.select_target("foe_witch") == ERR_INVALID_PARAMETER, "Move does not send a non-ally target")
	(hud.targets.get_child(0) as Button).pressed.emit()
	hud.items.item_selected.emit(1)
	(hud.targets.get_child(0) as Button).pressed.emit()
	(hud.skills.get_child(0) as Button).pressed.emit()
	check(previews == [{"type": "preview", "skill_id": "knight_strike", "target_id": "foe_warden"}],
		"Only a skill selection requests authoritative preview")
	check(choices.back() == ["foe_warden", "foe_witch"], "The arena receives exactly the selected skill's legal targets")
	hud._peek_enemy("foe_witch")
	check(hud.aim_name.text == RankedArena.short_name("foe_warden"),
		"Browsing turn order cannot relabel another target's pending skill preview")
	var previous_text_size: String = GameSettings.value("text_size")
	var skill_button := hud.skills.get_child(0) as Button
	var target_button := hud.targets.get_child(1) as Button
	GameSettings.set_value("text_size", "normal", false)
	var normal_skill_size := skill_button.get_theme_font_size("font_size")
	var normal_target_size := target_button.get_theme_font_size("font_size")
	var preview_count := previews.size()
	GameSettings.set_value("text_size", "large", false)
	check(skill_button.get_theme_font_size("font_size") > normal_skill_size
		and target_button.get_theme_font_size("font_size") > normal_target_size,
		"Large text increases existing ranked skill and target button fonts")
	check(hud.targets.get_child(1) == target_button and previews.size() == preview_count and commands.size() == 2,
		"Resizing ranked buttons preserves the chosen action without new authority requests")
	GameSettings.set_value("text_size", previous_text_size, false)
	(hud.targets.get_child(1) as Button).pressed.emit()
	check(commands == [
		{"type": "move_rank", "target_id": "barber_surgeon_2"},
		{"type": "use_item", "item_id": "bandage", "target_id": "knight_1"},
		{"type": "use_skill", "skill_id": "knight_strike", "target_id": "foe_witch"},
	], "Clicking through every control emits the exact appropriate envelope command")
	hud.set_input_locked(true)
	check(hud.move.disabled and hud.items.disabled and hud.retreat.disabled
		and hud.select_target("foe_warden") == ERR_BUSY, "Busy HUD blocks duplicate submissions")
	hud.set_input_locked(false)
	var sealed := view.duplicate(true)
	sealed["retreat"] = {"available": false}
	sealed["move_target_ids"] = []
	sealed["items"] = []
	hud.present(sealed)
	check(hud.retreat.disabled and hud.move.disabled and hud.items.disabled, "An unavailable action cannot be selected")

	queue.event_applied.connect(arena.apply_event)
	var applied: Array = []
	queue.event_applied.connect(func(event: Dictionary) -> void: applied.append(event["type"]))
	queue.set_fast_forward(true)
	queue.enqueue([
		{"type": "intent_changed", "enemy_id": "foe_warden", "skill_id": "bash", "target_id": "barber_surgeon_2"},
		{"type": "action_resolved", "actor_id": "foe_warden", "skill_id": "bash", "target_id": "barber_surgeon_2",
			"result": "hit", "hp_delta": -4},
	])
	await queue.drained
	check(applied == ["intent_changed", "action_resolved"], "A changed intent presents ahead of attack")
	check(arena.unit_position("knight_1") == knight_before and arena.unit_position("foe_warden") == enemy_before,
		"Playing attack feedback never moves combatant sprites")
	arena.apply_event({"type": "rank_changed", "unit_id": "knight_1", "from_rank": 1, "to_rank": 2})
	check(arena.unit_position("knight_1") == RankedArena.footprint_center("party", 2, 2),
		"An authoritative rank event moves the entire two-slot footprint")
	# The accessibility setting must stabilize the area light itself, including when the band changes.
	GameSettings.set_value("flicker_reduction", false, false)
	arena.set_lighting(90, 1.0)
	var area_light: PointLight2D = arena._area
	var bright_energy := area_light.energy
	arena._process(0.1)
	check(not is_equal_approx(area_light.energy, bright_energy), "Area light flickers by default")
	GameSettings.set_value("flicker_reduction", true, false)
	check(not arena.is_processing() and is_equal_approx(area_light.energy, bright_energy),
		"Reduced flicker restores steady area light immediately")
	arena.set_lighting(10, 1.0)
	check(is_equal_approx(area_light.energy, float(RankedArena.LIGHT_BANDS["pitch"][2])),
		"Reduced flicker keeps the base energy of the new light band")
	GameSettings.set_value("flicker_reduction", false, false)
	check(arena.is_processing(), "Turning reduced flicker off resumes lighting motion")
	GameSettings.set_value("flicker_reduction", reduced, false)
	arena.set_lighting(90, 1.0)
	var bright := arena.ambient_color()
	arena.set_lighting(10, 1.0)
	var pitch := arena.ambient_color()
	check(RankedArena.light_band(76) == "bright" and RankedArena.light_band(51) == "dim"
		and RankedArena.light_band(26) == "dark" and RankedArena.light_band(25) == "pitch", "Light bands follow the GDD thresholds")
	check(pitch.v < bright.v and pitch.b > pitch.r, "Pitch combat is darker than bright and keeps a cold blue cast")
	hud.targets_changed.connect(arena.set_targets)
	hud.target_focused.connect(arena.set_focused_target)
	var dense := view.duplicate(true)
	dense["actions"] = ["barber_bonesaw", "barber_field_surgery", "barber_tourniquet", "barber_leech_jar",
		"barber_bloodletting", "barber_laudanum", "barber_amputate"].map(
		func(id: String) -> Dictionary: return {"skill_id": "canto1:" + id, "target_ids": ["foe_warden", "foe_guard"]})
	dense["actions"][1]["target_ids"] = []
	hud.present(dense)
	arena.present(dense)
	(hud.skills.get_child(0) as Button).pressed.emit()
	await process_frame
	check(hud.skills.get_child_count() == 7 and hud.turn_order.get_child_count() == 6 and hud.get_rect().end.y <= 360.0,
		"Seven skills and the projected turn order fit while choosing a target")
	var readout: Control = arena._entries["foe_warden"]["readout"]
	check(readout.get_global_rect().end.y < hud.position.y and arena._focused_target == "foe_warden",
		"HP stays above the HUD and the focused target is marked on the field")
	var cancel := InputEventAction.new()
	cancel.action = "ui_cancel"
	cancel.pressed = true
	hud._shortcut_input(cancel)
	check(hud.targets.get_child_count() == 0 and arena._focused_target.is_empty(),
		"Cancel clears the targeting mode and its field marker")
	hud.items.select(1)
	hud.items.item_selected.emit(1)
	hud._shortcut_input(cancel)
	check(hud.items.selected == 0 and hud.targets.get_child_count() == 0,
		"Cancel keeps the same item available to choose again")
	var before_blocked := commands.size()
	(hud.skills.get_child(0) as Button).pressed.emit()
	var blocked := hud.skills.get_child(1) as Button
	blocked.grab_focus()
	check(hud.turn_detail.visible and hud.detail_text.text.contains("Field Surgery")
		and hud.detail_text.text.contains("No legal target") and hud.detail_text.text.contains("User ranks 2, 3, 4"),
		"A keyboard-focused unavailable skill explains the catalog ranks and current availability")
	blocked.pressed.emit()
	check(hud.targets.get_child_count() == 0 and hud.select_target("foe_warden") == ERR_INVALID_PARAMETER
		and commands.size() == before_blocked, "Trying an unavailable skill also disarms the previous skill")
	var retreats: Array[bool] = []
	hud.retreat_requested.connect(func() -> void: retreats.append(true))
	hud.retreat.pressed.emit()
	check(is_instance_valid(hud._retreat_dialog) and retreats.is_empty(), "Retreat opens a confirmation without submitting")
	hud._shortcut_input(cancel)
	check(retreats.is_empty() and not is_instance_valid(hud._retreat_dialog), "Cancel closes the retreat confirmation")
	hud.retreat.pressed.emit()
	hud._retreat_dialog.yes.pressed.emit()
	check(retreats.size() == 1, "Confirming retreat submits precisely once")
	queue.enqueue([
		{"type": "battle_started", "encounter_id": "watch_post"},
		{"type": "action_resolved", "actor_id": "knight_1", "target_id": "foe_warden",
			"skill_id": "knight_strike", "result": "critical", "hp_delta": -5},
		{"type": "action_resolved", "actor_id": "foe_warden", "target_id": "knight_1",
			"skill_id": "watch_cut", "result": "miss", "hp_delta": 0},
		{"type": "stress_changed", "member_id": "knight_1", "source": "enemy_stress", "delta": 3},
	])
	queue.skip()
	await queue.drained
	hud._toggle_journal(true)
	var log := hud.journal_text.get_parsed_text()
	check(log.contains("Knight") and not log.contains("Knight 1") and log.contains("Critical") and log.contains("5 damage") and log.contains("Miss")
		and log.contains("3 Stress"), "Journal includes applied results even when animations are skipped")
	arena.apply_event({"type": "hp_changed", "unit_id": "foe_warden", "hp": 7})
	Localization.set_language("vi", false)
	await process_frame
	check(readout.tooltip_text.contains("7 / 25 máu"),
		"Switching language preserves the HP already applied by the event queue")
	check(hud.journal_text.get_parsed_text().contains("5 sát thương"), "Journal history is translated on a live language change")
	var journal_vi := hud.journal_text.get_parsed_text()
	check(journal_vi.contains("Warden.\nChí mạng, 5 sát thương") and not "·" in journal_vi,
		"Vietnamese combat journal shows the English enemy name with the result on its own line")
	hud._inspect_turn("Tide-Eye Matriarch 2\n7 / 25 máu")
	check(hud.inspect_turn.text == "Tide-Eye Matriarch 2" and hud.inspect_health.text == "7 / 25 máu",
		"Turn portrait details place the English name and the localized HP on separate lines")
	Localization.set_language("en", false)
	await _check_readout_motion(arena, readout)
	arena.queue_free()
	await process_frame
	check(root.content_scale_mode == Window.CONTENT_SCALE_MODE_CANVAS_ITEMS,
		"Leaving combat keeps native rendering enabled")
	print("Godot ranked combat: ", "PASS" if _failures == 0 else "FAIL")
	CantoAudio.for_tree(self).request_quit(0 if _failures == 0 else 1)


func _check_readout_motion(arena: RankedArena, readout: Control) -> void:
	GameSettings.set_value("reduced_combat_motion", false, false)
	GameSettings.set_value("fast_combat", false, false)
	GameSettings.set_value("flicker_reduction", false, false)
	await create_timer(0.32).timeout
	var id := "foe_warden"
	arena.apply_event({"type": "hp_changed", "unit_id": id, "hp": 17})
	check(readout.tooltip_text.contains("17 / 25 HP")
		and is_equal_approx(readout._trail, 0.68) and readout._fill < readout._trail,
		"Confirmed healing updates HP text before the green fill catches up")
	arena.apply_event({"type": "hp_changed", "unit_id": id, "hp": 6})
	check(readout.tooltip_text.contains("6 / 25 HP")
		and is_equal_approx(readout._fill, 0.24) and readout._trail > readout._fill,
		"Confirmed damage updates HP immediately and preserves the departing segment")
	arena.apply_event({"type": "turn_started", "actor_id": id})
	arena.apply_event({"type": "status_applied", "unit_id": id,
		"status": {"status_id": "guard", "remaining": 2, "stacks": 1}})
	check(readout._active and readout._turn_emphasis > 0.0
		and "guard" in readout._status_ids and readout._status_emphasis > 0.0,
		"A confirmed turn and an applied status each produce their own short emphasis")
	GameSettings.set_value("reduced_combat_motion", true, false)
	check(is_equal_approx(readout._trail, readout._fill)
		and readout._turn_emphasis == 0.0 and readout._status_emphasis == 0.0,
		"Switching to reduced motion settles any feedback already in progress")
	arena.apply_event({"type": "hp_changed", "unit_id": id, "hp": 11})
	check(readout._active and "guard" in readout._status_ids and is_equal_approx(readout._fill, 0.44)
		and is_equal_approx(readout._trail, readout._fill), "Reduced motion preserves the static turn, status and exact HP")
	GameSettings.set_value("reduced_combat_motion", false, false)


func _fighter(id: String, side: String, rank: int, size: int) -> Dictionary:
	return {"id": id, "side": side, "rank": rank, "rank_size": size, "hp": 22, "max_hp": 25,
		"stress": 0, "last_breath": false, "dead": false, "statuses": []}


func check(valid: bool, description: String) -> void:
	print("PASS " if valid else "FAIL ", description)
	if not valid:
		_failures += 1
