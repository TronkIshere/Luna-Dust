extends Node
## Drives the review campaign through its real map gates and local authority.

const TRAIL := ["east", "north", "east", "east", "east", "east", "east", "west"]
const PARTY := ["knight_1", "rogue_2", "barber_surgeon_3", "dustreader_4"]
const NEXT_ROOM := {"room-0": "room-5", "room-5": "room-10", "room-10": "room-6", "room-6": "room-11",
	"room-11": "room-1", "room-1": "room-2", "room-2": "room-3"}

var campaign: Node2D
var failed := false
var captured := ""
var seen := {}


func run(scene: Node2D, captures: String) -> void:
	campaign = scene
	captured = captures
	await _after_story()
	await _capture("golden-a-z0-wake")
	await _interact("sword")
	await _interact("puddle")
	await _go_to_anchor("sea_edge")
	for index in range(TRAIL.size()):
		await _exit(TRAIL[index])
		if campaign.map.data["zone"] == "Z4" and not seen.has("golden-b"):
			seen["golden-b"] = true
			await _capture("golden-b-z4-approach")
		match campaign.map.data["zone"]:
			"Z1a", "Z1b", "Z1c", "Z2", "Z4":
				var area: String = campaign.map.data["areas"].keys()[0]
				await _enter_trigger_area(area)
				var landmark: String = {"Z1a": "embers", "Z1b": "armour_shard", "Z1c": "passage_gate"}.get(campaign.map.data["zone"], "")
				if not landmark.is_empty():
					await _interact(landmark)
					if is_instance_valid(campaign.active_play):
						_fail("A surface zone started combat")
						return
				if campaign.map.data["zone"] == "Z2":
					for target in ["shard_1", "shard_2", "shard_3"]:
						await _interact(target)
			"Z3":
				await _interact("dust_merchant")
			"Z5":
				await _capture("golden-c-z5-cold")
				await _interact("fireplace")
				await _capture("golden-c-z5-hearth-lit")
		if failed:
			return
	if campaign.opening.fired.size() != 15 or campaign.guild_name != "World Review":
		_fail("The opening did not complete T01–T15 before the first expedition")
		return
	for index in range(4):
		await _exit("south")
		if failed or campaign.contract_index != index + 1:
			_fail("Contract %d failed to settle in order" % (index + 1))
			return
	print("CANTO CAMPAIGN PASS 15 triggers, safe overworld, 4 extracted boss contracts, Sanctuary epilogue")
	get_tree().quit()


func _go_to_anchor(name: String) -> void:
	var at: Vector2 = campaign.map.anchor_position(name)
	if at == Vector2.INF:
		_fail("Missing anchor " + name)
		return
	campaign.avatar.position = at
	campaign._physics_process(0.0)
	await _after_story()


func _interact(name: String) -> void:
	campaign.avatar.position = campaign.map.anchor_position(name)
	var input := InputEventKey.new()
	input.physical_keycode = KEY_E
	input.pressed = true
	campaign._unhandled_key_input(input)
	await _after_story()


func _enter_trigger_area(name: String) -> void:
	var rect: Array = campaign.map.data["areas"][name]
	for y in range(rect[1], rect[1] + rect[3]):
		for x in range(rect[0], rect[0] + rect[2]):
			var at: Vector2 = campaign.map.center(Vector2i(x, y))
			if campaign.map.can_walk(at):
				campaign.avatar.position = at
				campaign._physics_process(0.0)
				await _after_story()
				return
	_fail("No walkable point in " + name)


func _exit(direction: String) -> void:
	var row: Dictionary = campaign.map.data["exits"].get(direction, {})
	if row.is_empty() or not campaign.map.exit_open(direction, campaign.opening.flags):
		_fail("Locked " + direction + " from " + campaign.map.data["id"])
		return
	var door: Array = row["cell"]
	campaign.avatar.position = campaign.map.center(Vector2i(door[0], door[1]))
	Input.action_press("walk_right")
	campaign._physics_process(0.0)
	Input.action_release("walk_right")
	await _after_story()


func _after_story() -> void:
	var started := Time.get_ticks_msec()
	var ticks := 0
	while not failed and campaign.story_busy:
		if Time.get_ticks_msec() - started > 90000 or ticks > 1200:
			_fail("Story timeout in " + campaign.map.data["id"])
			return
		ticks += 1
		await get_tree().process_frame
		if campaign.message_panel.visible:
			if not captured.is_empty() and campaign.has_node("boss_tidewarden_grotto") and not seen.has("aftermath"):
				seen["aftermath"] = true
				await _capture("tidewarden-aftermath")
			if campaign.name_input.visible:
				campaign.name_input.text = "World Review"
				await _capture("guild-naming")
			campaign.story_button.pressed.emit()
		if is_instance_valid(campaign.active_play):
			await _drive_play(campaign.active_play)


func _drive_play(play: Node2D) -> void:
	if play.get("_session") == null or play.get("_busy"):
		return
	play.get_node("Arena/Queue").set_fast_forward(true)
	var view: Dictionary = play.get("_view")
	var contract: String = play.get("campaign_contract")
	match view.get("type", ""):
		"":
			if not contract.is_empty() and play.get("_sanctuary").visible and not play.get("_hub_view").is_empty():
				_embark(play, contract)
		"complete":
			if not contract.is_empty() and view.get("ending") != "full_extraction":
				_fail(contract + " ended " + str(view.get("ending")))
				return
			print("CANTO CAMPAIGN SETTLED ", contract)
			play.get_node("UI/Result/Again").pressed.emit()
		"combat":
			var key: String = contract if not contract.is_empty() else play.get("campaign_scenario")
			if not seen.has(key):
				seen[key] = true
				await _capture(key.trim_prefix("canto1:") + "-combat")
			if not _heal_if_needed(play.get("_hud"), view):
				if play._select_attack():
					(play.get("_hud").targets.get_child(0) as Button).pressed.emit()
				else:
					(play.get("_pass") as Button).pressed.emit()
			await _accepted(play)
		"exploration":
			await _explore(play, view)


func _heal_if_needed(hud: CombatHud, view: Dictionary) -> bool:
	var injured := ""
	var lowest := 0.45
	for unit: Dictionary in view["combatants"]:
		if unit["side"] == "enemy" or unit["dead"]:
			continue
		var fraction := float(unit["hp"]) / float(unit["max_hp"])
		if fraction < lowest:
			lowest = fraction
			injured = unit["id"]
	if injured.is_empty():
		return false
	for button: Button in hud.skills.get_children():
		var skill: String = button.get_meta("skill_id", "")
		if not button.disabled and skill in ["barber_field_surgery", "dust_weave_wounds"] \
				and injured in button.get_meta("target_ids", []):
			button.pressed.emit()
			return hud.select_target(injured) == OK
	return false


func _embark(play: Node2D, contract: String) -> void:
	var hub: SanctuaryScreen = play.get("_sanctuary")
	for index in PARTY.size():
		var menu := hub.rank_menus()[index]
		for item in range(menu.item_count):
			if menu.get_item_metadata(item) == PARTY[index]:
				menu.select(item)
				break
	print("CANTO CAMPAIGN EMBARK ", contract)
	hub.embark.pressed.emit()


func _explore(play: Node2D, view: Dictionary) -> void:
	var data: Dictionary = view["expedition"]
	var name: String = data["room_template"]
	if name.begins_with("canto1:") and data.has("room_seed"):
		var capture_key: String = str(play.get("campaign_contract")).trim_prefix("canto1:") + "-" + name.trim_prefix("canto1:")
		if not seen.has(capture_key):
			seen[capture_key] = true
			await _capture(capture_key)
			var room: ExplorationRoom = play.get("_room")
			if name in ["canto1:ossuary_vault", "canto1:moonwatch_dial", "canto1:tide_gauge", "canto1:tidewarden_seep"] \
					and not room._seeded_spec["props"].is_empty() and not captured.is_empty():
				var p: Vector2i = room._seeded_spec["props"][0]["cell"]
				var arrival: Vector2 = room.player.position
				for step: Vector2i in CantoDungeonRoom.STEPS:
					var side := Vector2(p + step) * room.TILE + Vector2.ONE * (room.TILE / 2.0)
					if room._can_walk(side):
						room.player.position = side
						room._update_camera()
						await _capture(capture_key + "-chi-tiet")
						break
				room.player.position = arrival
				room._update_camera()
	var actions: Array = data["actions"]
	var hud: ExplorationHud = play.get("_explore")
	if "use_oil" in actions and int(view["light"]) < 48:
		if hud.request_action("use_oil") != OK:
			_fail("Could not add oil before exploring " + view["room_id"])
			return
		await _accepted(play)
		return
	if "camp" in actions:
		var most_stressed: Dictionary = data["party"][0]
		for member: Dictionary in data["party"]:
			if int(member["stress"]) > int(most_stressed["stress"]):
				most_stressed = member
		var members := hud._members
		for option in members.item_count:
			if members.get_item_metadata(option) == most_stressed["id"]:
				members.select(option)
				break
		if int(most_stressed["stress"]) >= 45:
			for option in hud._options.item_count:
				if hud._options.get_item_metadata(option) == "comfort":
					hud._options.select(option)
					break
		if hud.request_action("camp") != OK:
			_fail("Could not use the camp on the main route")
			return
		await _accepted(play)
		return
	for action in ["approach", "extract", "interact"]:
		if action in actions:
			if hud.request_action(action) != OK:
				_fail("Could not apply " + action + " in " + view["room_id"])
				return
			await _accepted(play)
			return
	var from := Vector2i.ZERO
	var to := Vector2i.ZERO
	var next: String = NEXT_ROOM.get(view["room_id"], "")
	for row: Dictionary in data["map"]:
		var cell := Vector2i(int(row["x"]), int(row["y"]))
		if row["room_id"] == view["room_id"]:
			from = cell
		elif row["room_id"] == next:
			to = cell
	var direction: String = {Vector2i.UP: "north", Vector2i.DOWN: "south",
		Vector2i.LEFT: "west", Vector2i.RIGHT: "east"}.get(to - from, "")
	if direction not in view["exits"]:
		_fail("No valid map socket for " + next)
		return
	var room: ExplorationRoom = play.get("_room")
	room.player.position = room._door_position(direction)
	room._check_door()
	await _accepted(play)


func _accepted(play: Node2D) -> void:
	var expected: int = int(play.get("_revision")) + 1
	var cutoff := Time.get_ticks_msec() + 10000
	while play.get("_busy") and Time.get_ticks_msec() < cutoff:
		await get_tree().process_frame
	if int(play.get("_revision")) != expected:
		_fail("Authority command rejected: " + str(play.get("_status").text))


func _capture(name: String) -> void:
	if captured.is_empty() or DisplayServer.get_name() == "headless":
		return
	await RenderingServer.frame_post_draw
	get_viewport().get_texture().get_image().save_png(captured.path_join(name + ".png"))


func _fail(reason: String) -> void:
	if not failed:
		print("CANTO CAMPAIGN FAIL ", reason)
		failed = true
		get_tree().quit(1)
