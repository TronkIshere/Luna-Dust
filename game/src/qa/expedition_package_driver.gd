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
var _phase_frames := {}

const CANTO_STAGES := {
	"canto1:root_mother": ["boss_ossuary_well", "canto1:root_mother_uproot"],
	"canto1:moonwatch_beast": ["boss_moonwatch", "canto1:moonwatch_beast_break_chain"],
	"canto1:tide_eye_matriarch": ["boss_tide_matriarch", "canto1:tide_eye_matriarch_wake_eyes"],
	"canto1:tidewarden": ["boss_tidewarden_grotto", "canto1:tidewarden_shudder"],
}
const FOUNDERS := ["knight_1", "rogue_2", "barber_surgeon_3", "dustreader_4"]


func run(controller: Node, fixture_path: String) -> void:
	_controller = controller
	_room = controller.get_node("ExplorationRoom") as ExplorationRoom
	_hud = controller.get_node("UI/ExplorationHud") as ExplorationHud
	_combat = controller.get_node("UI/CombatHud") as CombatHud
	var test: Variant = JSON.parse_string(FileAccess.get_file_as_string(fixture_path))
	if not test is Dictionary:
		_fail("Invalid packaged expedition fixture")
		return
	_record = str(test.get("record", ""))
	if test.get("ossuary_entry", false):
		await _ossuary_entry(str(test.get("tier", "easy")), test.get("expect_procedural", false))
		return
	if CANTO_STAGES.has(test.get("boss")):
		await _canto_boss(test["boss"], int(test.get("layout_version", 3 if test.get("world_review", false) else 1)))
		return
	if test.get("travel_route") is String:
		await _check_direct_travel(test["travel_route"], str(test.get("check_pack_key", "")), test.get("check_walk_cycles", false))
		return
	if test.get("ending") not in ["full_extraction", "desperate_retreat"]:
		_fail("Invalid packaged expedition ending")
		return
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


func _check_direct_travel(route: String, pack_key := "", check_walk_cycles := false) -> void:
	var sanctuary := _controller.get_node("UI/SanctuaryScreen") as SanctuaryScreen
	if not sanctuary.select_route(route) or not _embark_ids(FOUNDERS) or not await _advanced(1):
		_fail("Could not enter the new Canto route")
		return
	var first := _view()
	var expedition: Dictionary = first["expedition"]
	if first["exits"].is_empty() or "move" not in expedition["actions"] or "interact" in expedition["actions"] \
			or expedition.has("ossuary_station") or expedition.has("ossuary_seals") or expedition.has("tidewarden_anchors"):
		_fail("The entrance still requires an operation")
		return
	await _capture("travel-open")
	await _press_key(KEY_TAB)
	var notebook := _hud._notebook
	var dossier: Dictionary = notebook.selected.get("dossier", {})
	if not _hud.details_open() or not notebook.is_visible_in_tree() or not dossier.has("experience") \
			or not dossier.has("stats") or not dossier.has("statuses") or _hud._equipment_item("weapon").is_empty():
		_fail("The company dossier lacks live stats, effects or equipped weapon")
		return
	var weapon := _hud._equipment_item("weapon")
	notebook._cards[1].pressed.emit()
	if _hud._inspected_member().get("id") != FOUNDERS[1] or _hud._equipment_item("weapon") == weapon:
		_fail("Selecting another member did not refresh their dossier")
		return
	var at := _room.player.position
	var lamp := _room._carried_lantern
	for index in [1, 2, 3, 0, 1]:
		notebook._cards[index].pressed.emit()
		if notebook._lead.disabled:
			_fail("Could not select a different party leader")
			return
		notebook._lead.pressed.emit()
		if (_hud.selected_member_id() != FOUNDERS[index]
			or _room.sprite.sprite_frames != CharacterArt.frames(FOUNDERS[index], false)
			or lamp.get_parent() != _room.sprite or not lamp.is_visible_in_tree()
			or not _room.player.position.is_equal_approx(at) or not notebook._lead.disabled):
			_fail("The selected leader did not take over the map lantern")
			return
		if check_walk_cycles and index > 0:
			await _press_key(KEY_TAB)
			if not await _check_leader_walk_cycle(FOUNDERS[index]):
				return
			await _press_key(KEY_TAB)
	print("DUNGEON LEADER PASS four party members can take over the lantern")
	await _capture("company-dossier")
	await _press_key(KEY_TAB)
	if _hud.has_overlay() or _room._available.is_empty():
		_fail("Expedition overlay did not return control to an open door. %s" % str(_room._available))
		return
	var direction: String = _room._available[0]
	var door := _room._door_position(direction)
	if not _room._can_walk(door):
		_fail("The open door is blocked by a collider: " + direction)
		return
	if pack_key.is_empty():
		_room.player.position = door
		_room._check_door()
	elif not await _walk_through_door(direction, door):
		return
	if not await _advanced(2) or _view()["room_id"] == first["room_id"]:
		_fail("Could not walk through the entrance without a station")
		return
	if _hud.selected_member_id() != FOUNDERS[1] or _room.sprite.sprite_frames != CharacterArt.frames(FOUNDERS[1], false):
		_fail("Changing rooms replaced the selected leader")
		return
	await _capture("travel-next-room")
	if not pack_key.is_empty() and not await _check_pack_oil(pack_key):
		return
	if "approach" in _view()["expedition"]["actions"]:
		if not await _send("approach") or _view().get("type") != "combat":
			_fail("Could not engage the dungeon encounter")
			return
		await _capture("combat")
		if not pack_key.is_empty() and not await _check_combat_bandage():
			return
	if not _failed:
		print("CANTO DIRECT TRAVEL PASS ", route)
		get_tree().quit()


func _check_leader_walk_cycle(id: String) -> bool:
	var at := _room.player.position
	var action := ""
	for direction: String in ["walk_right", "walk_left", "walk_down", "walk_up"]:
		var step: Vector2 = {"walk_right": Vector2.RIGHT, "walk_left": Vector2.LEFT,
			"walk_down": Vector2.DOWN, "walk_up": Vector2.UP}[direction]
		var clear := true
		for distance in range(4, 45, 4):
			var point := at + step * distance
			if not _room._can_walk(point) or _room._available.any(func(exit: String) -> bool:
				return _room._door_position(exit).distance_to(point) < 10.0):
				clear = false
				break
		if clear:
			action = direction
			break
	if action.is_empty():
		_fail("No clear test path for " + id)
		return false
	var observed := {}
	var until := Time.get_ticks_msec() + 850
	Input.action_press(action)
	while observed.size() < 4 and Time.get_ticks_msec() < until:
		await get_tree().process_frame
		var frame := _room.sprite.frame
		if _room.sprite.is_playing() and not observed.has(frame):
			observed[frame] = true
			await _capture("walk-%s-%d" % [id, frame])
	Input.action_release(action)
	var distance := at.distance_to(_room.player.position)
	_room.player.position = at
	if observed.size() != 4 or distance < 10.0 or _room.sprite.sprite_frames != CharacterArt.frames(id, false):
		_fail("The walk animation did not advance in the room for " + id)
		return false
	print("DUNGEON WALK CYCLE PASS ", id, " frames=", observed.size(), " distance=", snappedf(distance, 0.1))
	return true


func _walk_through_door(direction: String, door: Vector2) -> bool:
	var default_arrival := door + Vector2(ExplorationRoom.INWARD[direction]) * 16.0
	var arrival: Vector2 = _room._geometry.get("arrival", {}).get(direction, default_arrival)
	var toward := (door - arrival).normalized()
	var action: String = {Vector2.UP: "walk_up", Vector2.RIGHT: "walk_right",
		Vector2.DOWN: "walk_down", Vector2.LEFT: "walk_left"}[toward]
	_room.player.position = arrival
	if not _room._can_walk(_room.player.position):
		_fail("No walkable approach to " + direction)
		return false
	var previous := _room.player.position
	Input.action_press(action)
	var moving_frames := 0
	var stalled_frames := 0
	for frame in 72:
		await get_tree().process_frame
		if _room._pending or _revision() > 1:
			break
		var current := _room.player.position
		if not current.is_equal_approx(previous):
			moving_frames += 1
		elif moving_frames > 0:
			stalled_frames += 1
		previous = current
	Input.action_release(action)
	if moving_frames < 2 or stalled_frames > 0 or not (_room._pending or _revision() > 1):
		_fail("Walking to the door did not advance the room")
		return false
	print("DUNGEON WALK PASS ", direction, " moving samples=", moving_frames)
	return true


func _check_pack_oil(pack_key: String) -> bool:
	var light := int(_view()["light"])
	var stock := _pack_count("lantern_oil")
	var at := _room.player.position
	var wanted := _revision() + 1
	await _press_key(KEY_I)
	if not _hud.details_open() or _hud._notebook.tab != 1 or stock == 0:
		_fail("I failed to open a stocked dungeon pack")
		return false
	var pages := _hud._notebook_pages
	if not pages._cells[0].has_focus():
		_fail("The pack shortcut did not focus the first available item")
		return false
	if pack_key == "O":
		await _press_key(KEY_E)
		await _press_key(KEY_O)
	else:
		var slot: int = pages._entries.find_custom(func(row: Dictionary) -> bool: return row["id"] == "lantern_oil")
		if pack_key == "U":
			pages._cells[slot].grab_focus()
			await _press_key(KEY_ENTER)
			await _press_key(KEY_U)
		else:
			pages._cells[slot].pressed.emit()
			pages._buttons["use"].pressed.emit()
	if (not await _advanced(wanted) or int(_view()["light"]) != mini(100, light + 25)
		or _pack_count("lantern_oil") != stock - 1 or not _room.player.position.is_equal_approx(at)):
		_fail("Refuelling did not update light and stock, or moved the player")
		return false
	await _press_key(KEY_TAB)
	print("DUNGEON OIL PASS ", pack_key, " light=", light, "->", _view()["light"], " stock=", stock, "->", stock - 1)
	return true


func _pack_count(id: String) -> int:
	return _view()["expedition"]["pack"].filter(func(row: Dictionary) -> bool: return row["id"] == id).size()


func _check_combat_bandage() -> bool:
	var select := _combat.items
	await _press_key(KEY_I)
	if not select.get_popup().visible:
		_fail("I did not open the combat item selector")
		return false
	for index in range(1, select.item_count):
		var choice: Dictionary = _combat._item_choices[index - 1]
		if choice["item_id"] != "bandage" or choice["target_ids"].is_empty():
			continue
		select.get_popup().hide()
		select.select(index)
		select.item_selected.emit(index)
		_combat.aim_target(choice["target_ids"][0])
		var wanted := _revision() + 1
		await _press_key(KEY_E)
		if not await _advanced(wanted) or not _controller.last_events.any(func(event: Dictionary) -> bool:
			return event["type"] == "item_used" and event["item_id"] == "bandage"):
			_fail("E did not apply the combat bandage")
			return false
		print("DUNGEON BANDAGE PASS I opens Items, E applies Bandage")
		return true
	_fail("No combat bandage was available in the test party")
	return false


func _ossuary_entry(tier: String, expect_procedural: bool) -> void:
	var sanctuary := _controller.get_node("UI/SanctuaryScreen") as SanctuaryScreen
	if not sanctuary.select_route("canto1:root_mother"):
		_fail("Ossuary is missing from the local Sanctuary")
		return
	if not _embark_ids(FOUNDERS, false) or not sanctuary.select_tier(tier):
		_fail("The selected chart-test difficulty is unavailable")
		return
	sanctuary.embark.pressed.emit()
	if not await _advanced(1):
		return
	var view := _view()
	if view.get("room_id") != "a1" or not view.get("exits", []).is_empty() or not _room._station_marker.visible:
		_fail("Entry chamber has no rope station or was unlocked early")
		return
	if expect_procedural:
		var plan: Dictionary = view.get("expedition", {}).get("room_plan", {})
		if plan.is_empty() or plan["rows"] != _room._rows or not _room._can_walk(_room.player.position):
			_fail("The generated floor plan did not drive the packaged room")
			return
	Localization.set_language("vi", false)
	if not _room._leader_marker.visible or _hud.get_node("Expedition/Heading").visible:
		_fail("The travel view should show the leader marker with the details folded")
		return
	_room.player.position = _room._station_marker.position
	_room._update_station_proximity()
	await _capture("ossuary-walk")
	await _press_key(KEY_M)
	if not _hud.get_node("Expedition/Chart").visible:
		_fail("M should unfold the mission chart")
		return
	if tier == "easy":
		var paper := _hud.get_node("%ChartPaper")
		if not paper.get("_rooms").has("x2") or _hud.get_node("%ChartRecord").visible:
			_fail("Easy should supply the route through the exit without a draw button")
			return
		await _capture("ossuary-chart-provided")
	else:
		if not _hud._chart_rooms.is_empty():
			_fail("The sketch must start blank")
			return
		await _capture("ossuary-chart-blank")
		await _press_key(KEY_G)
		if not _hud._chart_rooms.has("a1"):
			_fail("G did not add the occupied room")
			return
		await _capture("ossuary-chart-marked")
	await _press_key(KEY_ESCAPE)
	await _press_key(KEY_TAB)
	if not _hud.details_open() or _hud.get_node("%Member").get_item_text(0) != "Knight":
		_fail("Tab should open the party panel with English class names")
		return
	await _capture("ossuary-company")
	await _press_key(KEY_E)
	if not _hud._notebook_pages.visible or _hud._notebook.tab != 1:
		_fail("The Pack tab should have its own page")
		return
	await _capture("ossuary-pack")
	await _press_key(KEY_E)
	if not _hud._notebook_pages.visible or _hud._notebook.tab != 2:
		_fail("Expedition actions should have their own page")
		return
	await get_tree().process_frame
	await get_tree().process_frame
	await _capture("ossuary-actions")
	await _press_key(KEY_TAB)
	await _press_key(KEY_E)
	if not await _advanced(2):
		return
	var station: Dictionary = _view()["expedition"]["ossuary_station"]
	if not station["started"] or _hud.request_action("interact") != ERR_UNAVAILABLE:
		_fail("The station did not show a locked countdown")
		return
	await _capture("ossuary-entry")
	if not _failed:
		print("OSSUARY PACKAGE PASS local Sanctuary, first room, station and countdown")
		get_tree().quit()


func _press_key(key: Key) -> void:
	var event := InputEventKey.new()
	event.keycode = key
	event.physical_keycode = key
	event.pressed = true
	Input.parse_input_event(event)
	await get_tree().process_frame
	var release := event.duplicate() as InputEventKey
	release.pressed = false
	Input.parse_input_event(release)
	await get_tree().process_frame


func _canto_boss(boss: String, layout_version: int) -> void:
	var sanctuary := _controller.get_node("UI/SanctuaryScreen") as SanctuaryScreen
	if not sanctuary.select_route(boss):
		_fail("The live Sanctuary does not offer " + boss)
		return
	if not _embark_ids(FOUNDERS) or not await _advanced(1):
		return
	var approach := ["room-1"]
	if layout_version == 4:
		approach = ["room-5", "room-10", "room-6", "room-11", "room-1"]
	elif layout_version == 3:
		approach = ["room-5", "room-6", "room-1"]
	if layout_version > 1:
		await _capture("approach")
	var steps := 0
	for room_id: String in approach:
		var direction := _direction_to(_view(), room_id)
		if _view().get("type") != "exploration" or direction.is_empty():
			_fail("Missing room %s on the live approach to %s" % [room_id, boss])
			return
		var at := _room._door_position(direction)
		if not _room._can_walk(at):
			_fail("Colliding %s door on the approach to %s" % [direction, boss])
			return
		var next := _revision() + 1
		_room.player.position = at
		_room._check_door()
		if not await _advanced(next):
			return
		steps += 1
		if room_id == "room-5" and layout_version == 4:
			var landmark := _room._tidal_pool.get_node_or_null("RegionalLandmark")
			if landmark == null or not _view()["expedition"]["actions"].has("interact"):
				_fail("The live seed did not show the approach clue")
				return
			await _capture("landmark")
			if not await _send("interact"):
				return
			steps += 1
	var stage: String = CANTO_STAGES[boss][0]
	var tell: String = CANTO_STAGES[boss][1]
	var data: Dictionary = _view().get("expedition", {})
	if data.get("room_template") != stage or data.get("foe_type_id") != boss or not _room._foe.visible:
		_fail("Wrong encounter on the actual top-down map: " + str(data))
		return
	if not is_equal_approx(CharacterArt.rendered_extent(_room._foe), CharacterArt.map_extent() * 1.25):
		_fail("The boss must be 1.25x on the map")
		return
	await _capture("map")
	# Exercise the live room's chase and encounter signal, through the normal HUD and Java endpoint.
	_room.chase_enabled = true
	_room.player.position = _room._foe.position - Vector2(24, 0)
	if not _room._can_walk(_room.player.position):
		_fail("No walkable approach beside " + boss)
		return
	_room._foe_alert = true
	_room._update_foe(0.05)
	if _room._foe.animation != &"walk_W":
		_fail("The live boss did not walk toward the Knight")
		return
	_room.player.position = _room._foe.position - Vector2(10, 0)
	_room._update_foe(0.016)
	if not await _advanced(steps + 2):
		return
	var arena := _controller.get_node("Arena") as RankedArena
	var backdrop := arena.get_node_or_null(stage)
	var units := arena.sprites()
	var actor_id := "foe_" + boss
	var actor := units.get(actor_id) as AnimatedSprite2D
	var knight := units.get("knight_1") as AnimatedSprite2D
	var environment: Node2D = arena._boss_environment
	if _view().get("type") != "combat" or not _combat.visible or backdrop == null or environment == null \
		or not RuinsArt.COMBAT_LAYERS.all(func(layer: String) -> bool: return backdrop.has_node(layer)) \
		or actor == null or knight == null or actor.sprite_frames != PlaceholderArt.enemy_frames(boss, true):
		_fail("The actual combat view did not load the approved boss and arena")
		return
	var boss_scale := actor.scale
	var reference_size := Vector2(CharacterArt.silhouette(actor.sprite_frames.get_frame_texture(CantoBossArt.idle(3), 0)).size)
	var extent := reference_size * boss_scale
	var bounds := CantoBossArt.ARENA_BOSS_BOUNDS * CharacterArt.COMBAT_SCALE
	if extent.x > bounds.x + 0.01 or extent.y > bounds.y + 0.01:
		_fail("The boss must fit the approved combat framing")
		return
	await _capture("combat")
	var queue := arena.get_node("Queue") as PresentationQueue
	var feedback := arena.get_node("Feedback") as CombatFeedback
	feedback.set_closeups_enabled(false)
	var phase := StringName(tell.trim_prefix("canto1:"))
	actor.animation_changed.connect(func() -> void:
		if actor.animation == phase:
			_phase_frames[actor.frame] = true
			queue.set_fast_forward(false))
	actor.frame_changed.connect(func() -> void:
		if actor.animation == phase:
			_phase_frames[actor.frame] = true
			if actor.frame == 8:
				_capture.call_deferred("phase"))
	for turn in range(90):
		if _view().get("type") != "combat":
			break
		if not await _canto_turn(actor_id):
			return
		if not _controller.get("last_events").any(func(event: Dictionary) -> bool:
			return event.get("type") == "action_resolved" and event.get("skill_id") == tell and event.get("actor_id") == actor_id):
			continue
		if _phase_frames.size() != 16 or actor.animation != CantoBossArt.idle(2) or not environment.phase_two or not actor.scale.is_equal_approx(boss_scale):
			_fail("Phase tell arrived, but its sixteen keys and phase-two idle did not play: " + str(_phase_frames))
			return
		await _capture("phase-stage")
		if layout_version == 4 and not await _canto_finish(actor_id):
			return
		print("CANTO BOSS PASS ", boss, " map=1.25x arena=", stage, " combat=shared-scale phase_frames=", _phase_frames.size())
		get_tree().quit()
		return
	_fail("The live " + boss + " fight ended or timed out before its phase tell")


func _canto_finish(boss_id: String) -> bool:
	for turn in range(90):
		if _view().get("type") != "combat":
			break
		if not await _canto_turn(boss_id):
			return false
	if _view().get("type") != "exploration" or _view()["room_id"] != "room-1" or _room._foe.visible:
		_fail("The fight must return to the cleared boss room")
		return false
	var plate: Node2D = _room._authored_maps.get(_room._painted_id)
	var cue := plate.get_node_or_null("BossRoomCue") as PointLight2D if plate != null else null
	if cue == null or not is_equal_approx(cue.energy, 0.13):
		_fail("The cleared room did not restore its aftermath lighting")
		return false
	await _capture("aftermath")
	for action: String in ["interact", "extract"]:
		var next_id := "room-2" if action == "interact" else "room-3"
		var direction := _direction_to(_view(), next_id)
		if direction.is_empty() or not _room._can_walk(_room._door_position(direction)):
			_fail("No walkable path to " + next_id)
			return false
		var wanted := _revision() + 1
		_room.player.position = _room._door_position(direction)
		_room._check_door()
		if not await _advanced(wanted) or not await _send(action):
			return false
	if _view().get("ending") != "full_extraction":
		_fail("The boss route did not secure the objective and full extraction")
		return false
	await _capture("extraction")
	return not _failed


func _canto_turn(boss_id: String) -> bool:
	# Prefer a legal action against the boss, then use the regular HUD fallback for other ranks.
	for button: Button in _combat.skills.get_children():
		if button.disabled or boss_id not in button.get_meta("target_ids", []):
			continue
		var wanted := _revision() + 1
		button.pressed.emit()
		if _combat.select_target(boss_id) != OK:
			_fail("The HUD refused a projected boss target")
			return false
		return await _advanced(wanted)
	return await _fight_turn()


## Places the given company members in rank order on the Sanctuary screen and presses Embark (unless press is false).
func _embark_ids(ids: Array, press := true) -> bool:
	var screen := _controller.get_node("UI/SanctuaryScreen") as SanctuaryScreen
	# Online, the town covers the Sanctuary notebook (#482): open it as a player would.
	if not screen.visible:
		_controller.call("_toggle_town_notebook")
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
	return _direction_to(view, "room-%d" % (int(room_id.trim_prefix("room-")) + 1))


func _direction_to(view: Dictionary, next_id: String) -> String:
	var room_id: String = view.get("room_id", "")
	if not view.has("expedition"):
		return ""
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
	var reader: PopupPanel = _controller.get("_traces").reader
	if reader.visible:
		reader.hide()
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
