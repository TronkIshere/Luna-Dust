extends Node
## Opt-in integration driver for the exported Godot and bundled Java process.

const DIRECTIONS := {
	Vector2i(0, -1): "north", Vector2i(1, 0): "east",
	Vector2i(0, 1): "south", Vector2i(-1, 0): "west",
}

var _controller: Node
var _room: ExplorationRoom
var _hud: ExplorationHud
var _combat: CombatHud
var _failed := false
var _record := ""
var _recorded_combat := false

const FOUNDERS := ["knight_1", "rogue_2", "barber_surgeon_3", "dustreader_4"]


func run(controller: Node, fixture_path: String) -> void:
	_controller = controller
	_room = controller.get_node("ExplorationRoom") as ExplorationRoom
	_hud = controller.get_node("UI/ExplorationHud") as ExplorationHud
	_combat = controller.get_node("UI/CombatHud") as CombatHud
	var test: Variant = JSON.parse_string(FileAccess.get_file_as_string(fixture_path))
	if not test is Dictionary or test.get("ending") not in ["full_extraction", "desperate_retreat"]:
		_fail("Invalid packaged expedition fixture")
		return
	_record = str(test.get("record", ""))
	if not _embark_ids(FOUNDERS):
		return
	if not await _advanced(1):
		return
	var explored := 0
	for step in range(180):
		var view := _view()
		match view.get("type"):
			"complete":
				if view.get("ending") != test["ending"]:
					_fail("Unexpected ending: " + str(view))
					return
				if view["ending"] == "full_extraction" and (view["reward"] != "full"
						or not view["pack"].any(func(item: Dictionary) -> bool: return item["kind"] == "found_loot")):
					_fail("Full extraction did not retain the recovered loot and full reward")
					return
				await _capture("result")
				if _failed:
					return
				print("P3 EXPEDITION PASS ", view["ending"], " rooms=", explored, " revision=", _revision())
				get_tree().quit()
				return
			"combat":
				if not _combat.visible:
					_fail("Combat view did not open the ranked combat HUD")
					return
				if not _recorded_combat:
					if test.get("plain_warning", false):
						var stress := controller.get_node("UI/StressPresentation") as StressPresentation
						GameSettings.set_value("plain_warning", true, false)
						print("P3 EXPEDITION PLAIN WARNING")
					await _capture("combat")
					_recorded_combat = true
				if not await _fight_turn():
					return
			"exploration":
				if not _room.visible or not _hud.visible:
					_fail("Exploration view did not open room and HUD")
					return
				explored += 1
				if not await _explore(view, test):
					return
			_:
				_fail("Unknown authoritative view")
				return
	_fail("Expedition did not end in 180 commands")


## Places the given company members in rank order on the Sanctuary screen and presses Embark (unless press is false).
func _embark_ids(ids: Array, press := true) -> bool:
	var screen := _controller.get_node("UI/SanctuaryScreen") as SanctuaryScreen
	if not screen.visible:
		_fail("The Sanctuary is not open for Embark")
		return false
	# The lowest tier that no member refuses, so leveled veterans are never sent on a tier they turn down (#235).
	var roster: Array = _controller.get("_hub_view").get("roster", [])
	for tier: String in ["easy", "medium", "hard", "hell"]:
		var willing := true
		for row: Dictionary in roster:
			if row["id"] in ids and row["willingness"][tier] == "refuses":
				willing = false
		if willing:
			if not screen.select_tier(tier):
				_fail("The Sanctuary does not offer " + tier)
				return false
			break
	for index in range(SanctuaryScreen.PARTY_RANKS):
		var menu := screen.rank_menus()[index]
		var wanted: String = ids[index] if index < ids.size() else ""
		var found := false
		for item in range(menu.item_count):
			if menu.get_item_metadata(item) == wanted:
				menu.select(item)
				found = true
				break
		if not found:
			_fail("The Sanctuary cannot place " + wanted)
			return false
	if press:
		screen.embark.pressed.emit()
	return true


func _explore(view: Dictionary, test: Dictionary) -> bool:
	var data: Dictionary = view["expedition"]
	var actions: Array = data["actions"]
	print("P3 EXPEDITION ROOM ", view["room_id"], " ", data["feature"], " pack=", data["pack"].size())
	if test["ending"] == "desperate_retreat":
		return await _send("desperate_retreat")
	if "approach" in actions:
		return await _send("approach")
	if "extract" in actions:
		return await _send("extract")
	if data["feature"] == "curio":
		if not await _recover_pack_limit(data):
			return false
		await _capture("exploration")
		return not _failed
	if "camp" in actions:
		return await _send("camp")
	if "interact" in actions:
		return await _send("interact")
	var direction := _main_route_direction(view)
	if direction.is_empty():
		_fail("No projected route from " + str(view["room_id"]))
		return false
	var wanted := _revision() + 1
	_room.move_requested.emit({"type": "move", "exit_id": direction})
	return await _advanced(wanted)


func _recover_pack_limit(data: Dictionary) -> bool:
	if data["pack"].size() != 16:
		_fail("Fixture must reach the curio carrying sixteen items")
		return false
	var options := _hud.get_node("%Option") as OptionButton
	options.select(0)
	var revision := _revision()
	if _hud.request_action("interact") != OK or not await _idle():
		_fail("Full-pack command did not receive an answer")
		return false
	var status := _controller.get("_status") as Label
	if not status.text.to_lower().replace(" ", "_").contains("pack_full") or _revision() != revision:
		_fail("Authority did not keep the state after a full-pack rejection: " + status.text)
		return false
	print("P3 EXPEDITION PACK_FULL revision=", revision)
	var slots := _hud.get_node("%PackSlots") as GridContainer
	(slots.get_child(15) as Button).pressed.emit()
	if not await _send("discard"):
		return false
	if _view()["expedition"]["pack"].size() != 15:
		_fail("Discard did not free exactly one slot")
		return false
	for index in range(options.item_count):
		if options.get_item_metadata(index) == "key":
			options.select(index)
			break
	if not await _send("interact"):
		return false
	var pack: Array = _view()["expedition"]["pack"]
	var secured := pack.any(func(item: Dictionary) -> bool: return item["kind"] == "found_loot")
	if not secured or pack.size() > 16:
		_fail("Treasure retry did not recover loot within pack capacity")
		return false
	return true


func _fight_turn() -> bool:
	var wanted := _revision() + 1
	if bool(_controller.call("_select_attack")):
		(_combat.targets.get_child(0) as Button).pressed.emit()
	else:
		(_controller.get("_pass") as Button).pressed.emit()
	return await _advanced(wanted)


func _main_route_direction(view: Dictionary) -> String:
	var room_id: String = view["room_id"]
	var next_id := "room-%d" % (int(room_id.trim_prefix("room-")) + 1)
	var current := Vector2i.ZERO
	var next := Vector2i.ZERO
	var found := false
	for cell: Dictionary in view["expedition"]["map"]:
		var position := Vector2i(int(cell["x"]), int(cell["y"]))
		if cell["room_id"] == room_id:
			current = position
		if cell["room_id"] == next_id:
			next = position
			found = true
	var direction: String = DIRECTIONS.get(next - current, "") if found else ""
	return direction if direction in view["exits"] else ""


func _send(action: String) -> bool:
	var wanted := _revision() + 1
	if _hud.request_action(action) != OK:
		_fail("Could not emit " + action)
		return false
	return await _advanced(wanted)


func _advanced(wanted: int) -> bool:
	if not await _idle() or _revision() != wanted:
		var status := _controller.get("_status") as Label
		_fail("Command did not advance to revision %d. %s" % [wanted, status.text])
		return false
	return true


func _idle() -> bool:
	var deadline := Time.get_ticks_msec() + 12000
	while _controller.get("_busy"):
		if Time.get_ticks_msec() >= deadline:
			return false
		await get_tree().process_frame
	return not _failed


func _view() -> Dictionary:
	return _controller.get("_view")


func _revision() -> int:
	return int(_controller.get("_revision"))


func _capture(name: String) -> void:
	if _record.is_empty() or DisplayServer.get_name() == "headless":
		return
	await RenderingServer.frame_post_draw
	if get_viewport().get_texture().get_image().save_png(_record.path_join(name + ".png")) != OK:
		_fail("Could not record " + name)


func _fail(message: String) -> void:
	if _failed:
		return
	_failed = true
	print("P3 EXPEDITION FAIL ", message)
	get_tree().quit(1)
