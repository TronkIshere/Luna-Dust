extends SceneTree

var failures := 0


func _initialize() -> void:
	_run.call_deferred()


func _run() -> void:
	var fixture: Dictionary = JSON.parse_string(FileAccess.get_file_as_string("res://tests/fixtures/combat_hud_v0.json"))
	var hud := preload("res://scenes/ui/combat_hud.tscn").instantiate() as CombatHud
	var room := preload("res://scenes/ui/exploration_hud.tscn").instantiate() as ExplorationHud
	var stack := ScreenStack.new()
	root.add_child(stack)
	check(stack.push(room) == OK, "Exploration screen is shown")
	check(room.present({"type": "exploration", "room_id": "crypt"}) == OK, "Room ID comes from the exploration view")
	check(stack.push(hud) == OK and not room.visible, "Combat covers the exploration screen")
	check(hud.present({"type": "complete"}) == ERR_INVALID_DATA, "HUD explicitly rejects a noncombat view")
	check(hud.present(fixture["view"]) == OK, "HUD accepts the combat fixture")
	check(hud.initiative.text.contains("scout") and hud.initiative.text.contains("foe"), "Initiative uses the server turn order")
	check((hud.intents.get_child(0) as Label).text.contains("Attack → scout"), "Intent uses the projected enemy target")
	var queries: Array[Dictionary] = []
	var commands: Array[Dictionary] = []
	hud.preview_requested.connect(func(query: Dictionary) -> void: queries.append(query))
	hud.command_requested.connect(func(command: Dictionary) -> void: commands.append(command))
	await process_frame

	var strike := hud.skills.get_child(0) as Button
	var guard := hud.skills.get_child(1) as Button
	strike.grab_focus()
	await process_frame
	var next := InputEventKey.new()
	next.keycode = KEY_TAB
	next.pressed = true
	root.push_input(next)
	await process_frame
	check(root.gui_get_focus_owner() == guard, "Tab moves between skill buttons")
	strike.pressed.emit()
	check(commands.is_empty() and queries == [{"type": "preview", "skill_id": "strike", "target_id": "foe"}],
		"Selecting a skill requests a preview and sends no command")
	check(hud.show_preview(fixture["preview"]) == OK and hud.preview.text == "Hit 73%",
		"Hit preview is the exact server value")
	check(hud.show_preview({"skill_id": "guard", "target_id": "foe", "hit_percent": 0}) == ERR_SKIP
		and hud.preview.text == "Hit 73%", "An unrelated preview does not overwrite the selected skill")
	check(hud.select_target("scout") == ERR_INVALID_PARAMETER and commands.is_empty(), "Invalid target emits no command")
	(hud.targets.get_child(0) as Button).pressed.emit()
	check(commands == [{"type": "use_skill", "skill_id": "strike", "target_id": "foe"}],
		"Target click sends the selected skill and target exactly once")
	check(stack.pop() == OK and room.visible, "Returning to exploration restores its screen")
	print("Godot combat HUD: ", "PASS" if failures == 0 else "FAIL")
	quit(0 if failures == 0 else 1)


func check(passed: bool, description: String) -> void:
	print("PASS " if passed else "FAIL ", description)
	if not passed:
		failures += 1
