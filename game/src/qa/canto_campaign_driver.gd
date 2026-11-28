extends Node
## Drives the review campaign through its real map gates and local authority.

const TRAIL := ["east", "north", "east", "east", "east", "east", "east", "west"]
var campaign: Node2D
var failed := false
var captured := ""
var seen := {}
var started_at := 0
var guild := "World Review"
var timed := false


func run(scene: Node2D, captures: String) -> void:
	campaign = scene
	captured = captures
	started_at = Time.get_ticks_msec()
	timed = "--qa-prologue-timed" in LaunchOptions.args()
	var requested := LaunchOptions.option("--qa-guild-name=")
	if not requested.is_empty():
		guild = requested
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
	if campaign.opening.fired.size() != 15 or campaign.guild_name != guild:
		_fail("The opening did not complete T01–T15 before the first expedition")
		return
	print("MACHINE PROLOGUE PASS 15 triggers, persisted guild, %d ms" % (Time.get_ticks_msec() - started_at))
	get_tree().quit()


func _go_to_anchor(name: String) -> void:
	var at: Vector2 = campaign.map.anchor_position(name)
	if at == Vector2.INF:
		_fail("Missing anchor " + name)
		return
	if not await _navigate(at):
		return
	campaign._physics_process(0.0)
	await _after_story()


func _interact(name: String) -> void:
	if not await _navigate(campaign.map.anchor_position(name), 32.0):
		return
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
				if not await _navigate(at):
					return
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
	if not await _navigate(campaign.map.center(Vector2i(door[0], door[1]))):
		return
	Input.action_press("walk_right")
	campaign._physics_process(0.0)
	Input.action_release("walk_right")
	await _after_story()


func _navigate(target: Vector2, within := 0.0) -> bool:
	if target == Vector2.INF:
		_fail("Cannot navigate to a missing story anchor")
		return false
	if not timed:
		campaign.avatar.position = target
		return true
	var map: CantoMap = campaign.map
	const STRIDE := 8
	var extent := Vector2i(map.world_size()) / STRIDE
	var from := Vector2i((campaign.avatar.position / STRIDE).round())
	var goal := Vector2i((target / STRIDE).round())
	var grid := AStar2D.new()
	var candidates: Array[int] = []
	var goal_exit := map.exit_at(target)
	for y in range(1, extent.y):
		for x in range(1, extent.x):
			var cell := Vector2i(x, y)
			var at := Vector2(cell * STRIDE)
			var exit := map.exit_at(at)
			var id := y * extent.x + x
			if cell != from and not _walk_spot(map, at, exit, goal_exit):
				continue
			grid.add_point(id, at)
			if (within > 0.0 and at.distance_to(target) <= within) or (within == 0.0 and cell == goal):
				candidates.append(id)
			for neighbor: int in [id - 1 if x > 1 else -1, id - extent.x]:
				if not grid.has_point(neighbor):
					continue
				var middle := at.lerp(grid.get_point_position(neighbor), 0.5)
				if _walk_spot(map, middle, map.exit_at(middle), goal_exit):
					grid.connect_points(id, neighbor)
	var route := PackedVector2Array()
	var from_id := from.y * extent.x + from.x
	if grid.has_point(from_id):
		for candidate: int in candidates:
			var path := grid.get_point_path(from_id, candidate)
			if not path.is_empty() and (route.is_empty() or path.size() < route.size()):
				route = path
	if route.is_empty():
		_fail("No collision-safe route to %s in %s" % [target, map.data["id"]])
		return false
	for destination: Vector2 in route:
		while campaign.avatar.position.distance_to(destination) > 0.25:
			var shift: Vector2 = destination - campaign.avatar.position
			var step := shift.limit_length(5.0)
			var before: Vector2 = campaign.avatar.position
			campaign._try_step(step)
			if before == campaign.avatar.position:
				_fail("Walking hit a collision in %s at %s towards %s" % [map.data["id"], before, destination])
				return false
			campaign._follow_avatar()
			await get_tree().create_timer(step.length() / 100.0).timeout
	return true


func _walk_spot(map: CantoMap, at: Vector2, exit: String, goal_exit: String) -> bool:
	return (exit == goal_exit and map.can_walk(at)) if not exit.is_empty() else map.can_stand(at)


func _after_story() -> void:
	var started := Time.get_ticks_msec()
	while not failed and campaign.story_busy:
		if Time.get_ticks_msec() - started > 90000:
			_fail("Story timeout in " + campaign.map.data["id"])
			return
		await get_tree().process_frame
		if campaign.message_panel.visible:
			if timed:
				var words := 0
				var text: String = campaign.message_text.text
				if campaign.choice_buttons.visible:
					for button: Button in campaign.choice_buttons.get_children():
						text += " " + tr(button.text)
				words = text.split(" ", false).size()
				await get_tree().create_timer(maxf(0.45, words / 3.0)).timeout
			if campaign.choice_buttons.visible:
				campaign.choice_buttons.get_child(0).pressed.emit()
			elif campaign.story_button.visible:
				campaign.story_button.pressed.emit()
		if is_instance_valid(campaign.guild_form) and not seen.has("sent-guild"):
			var form = campaign.guild_form
			if not form._save.disabled:
				seen["sent-guild"] = true
				form._name.text = guild
				await _capture("guild-naming")
				await form._save_profile()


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
