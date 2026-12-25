extends SceneTree
## Exercises the Guild Hall entry and the read-only board from normal Godot input.

class FailFeed extends RefCounted:
	var available := false

	func page(_kind: String, _locale: String, _cursor: String) -> Dictionary:
		return {"revision": "empty", "page": 1, "total": 0, "posts": []} if available else {}

var failures := 0


func _initialize() -> void:
	_run.call_deferred()


func _run() -> void:
	root.size = Vector2i(640, 360)
	Localization.set_language("en", false)
	var world = (load("res://scenes/canto_campaign.tscn") as PackedScene).instantiate()
	world.guild_hall_only = true
	root.add_child(world)
	await _frames()
	var arrival: Vector2 = world.map.arrival_position("south")
	var target: Vector2 = world.map.anchor_position("quest_board")
	var texture: Texture2D = world.avatar.sprite_frames.get_frame_texture(world.avatar.animation, 0)
	check((Vector2(CharacterArt.silhouette(texture).size) * world.avatar.scale).is_equal_approx(Vector2(28, 47)),
		"Awakened occupies 28 × 47 world pixels in the Hall")
	check(world.avatar.position == arrival and not world._at_quest_board(), "south entrance starts outside range")
	_key(KEY_E)
	await _frames()
	check(not world._quest_board_visible(), "cannot interact from the entrance")
	var route := _walkable_route(world.map, arrival, target)
	check(not route.is_empty(), "north wall anchor is reachable from the south entrance")
	for point: Vector2i in route:
		world._try_step((Vector2(point) - world.avatar.position) / 2.0)
		world._try_step(Vector2(point) - world.avatar.position)
	world._follow_avatar()
	await physics_frame
	await _frames()
	check(world.avatar.position == target and world._board_prompt.visible, "the real walk shows the proximity prompt")
	_key(KEY_E)
	await _frames()
	var board: QuestBoard = world.quest_board
	check(is_instance_valid(board) and board.visible, "E opens the board")
	if not is_instance_valid(board):
		quit(1)
		return
	check(board._cards.size() == 6 and board._view["total"] == 18 and board._prev.disabled, "all papers start on slide one")
	Input.action_press("walk_down")
	await physics_frame
	await _frames()
	Input.action_release("walk_down")
	check(world.avatar.position == target, "open board stops avatar movement")
	_key(KEY_RIGHT)
	await _frames()
	check(board._view["page"] == 2 and board._cards.has("tide"), "keyboard slides to page two")
	_click(board._next)
	await _frames()
	check(board._view["page"] == 3 and board._next.disabled, "pointer reaches the last page")
	_key(KEY_RIGHT)
	await _frames()
	check(board._view["page"] == 3, "right at the last page is a no-op")
	_key(KEY_LEFT)
	await _frames()
	check(board._view["page"] == 2, "keyboard goes back one page")
	_click(board._next)
	await _frames()
	var event_card: Button = board._cards["stories"]
	_click(event_card)
	await _frames()
	check(board._detail_open and _detail_text(board).contains("Venue"), "pointer opens event details")
	board.source.revision = "preview-2"
	board.check_update()
	check(board._refresh.visible and board._view["page"] == 3 and board._detail_open, "new papers leave the reader on the current paper")
	_key(KEY_ESCAPE)
	await _frames()
	check(board._view["page"] == 3 and event_card.has_focus(), "return restores page and paper focus")
	_click(board._refresh)
	await _frames()
	check(board._view["page"] == 1 and board._view["revision"] == "preview-2", "explicit refresh starts a new snapshot")
	var fields := ["Minimum ready characters", "Open seats", "Venue", "Deadline", "Publisher"]
	var keys := ["well", "well_party", "lanterns", "oath", "yard"]
	for index in fields.size():
		board._set_filter(index + 1)
		await _frames()
		check(board._cards.has(keys[index]) and board._prev.disabled and board._next.disabled, "filter shows only its kind")
		if not board._cards.has(keys[index]):
			quit(1)
			return
		board._cards[keys[index]].pressed.emit()
		await _frames()
		check(_detail_text(board).contains(fields[index]), "reads %s paper fields" % keys[index])
		if index == 0:
			var detail := _detail_text(board)
			check(detail.contains("Minimum players") and detail.contains("Minimum ready characters")
				and detail.contains("Insufficient data"),
				"expedition distinguishes players and characters and avoids fabricated survival odds")
		_key(KEY_ESCAPE)
		await _frames()
	_key(KEY_ESCAPE)
	await _frames()
	check(not board.visible, "Escape closes the board from its list")
	Input.action_press("walk_down")
	await physics_frame
	await _frames()
	Input.action_release("walk_down")
	check(world.avatar.position != target, "movement resumes after close")
	world.avatar.position = target
	await _frames()
	var screen_board: Vector2 = world.get_global_transform_with_canvas() * (target + Vector2(0, -49))
	_click_at(screen_board)
	await _frames()
	check(board.visible, "clicking the mounted paper board opens it from range")
	for id: String in ["quest_board_west", "quest_board_center", "quest_board_east", "quest_board_far_east"]:
		board.close_board()
		world.avatar.position = world.map.anchor_position(id)
		_key(KEY_E)
		await _frames()
		check(board.visible, "%s opens the same board" % id)
	Localization.set_language("vi", false)
	board.open_board()
	await _frames()
	check(board._cards["well"].text.contains("Giếng Hài Cốt"), "the fixture follows the active language")
	Localization.set_language("en", false)
	var feed := FailFeed.new()
	board.source = feed
	board.open_board()
	check(board._status.visible and board._status.text == "ui.quest_board.loading"
		and board._filter.disabled and board._prev.disabled and board._next.disabled,
		"loading feedback appears and navigation waits for the page")
	await _frames()
	check(board._status.text == "ui.quest_board.unavailable" and board._refresh.visible, "read failure offers a retry")
	feed.available = true
	_click(board._refresh)
	await _frames()
	check(board._status.text == "ui.quest_board.empty", "authorized empty board has its own message")
	world.queue_free()
	await _frames()
	var town := SharedSanctuary.new()
	root.add_child(town)
	town.opened = true
	town._show_guild_hall()
	await _frames()
	check(is_instance_valid(town._guild_hall) and town._overlay_visible(), "online Town opens the authored Hall")
	var online_hall = town._guild_hall.get_child(0).get_child(0).get_child(0)
	check(online_hall.map.data["zone"] == "Z5", "online Hall uses the same map")
	online_hall.avatar.position = online_hall.map.anchor_position("quest_board")
	online_hall._follow_avatar()
	await physics_frame
	await _frames()
	_click(online_hall._board_prompt)
	await _frames()
	check(online_hall._quest_board_visible(), "the Hall viewport forwards pointer input from online Town")
	_key(KEY_ESCAPE)
	await _frames()
	check(not online_hall._quest_board_visible() and town._overlay_visible(), "escape closes only the online board")
	_key(KEY_ESCAPE)
	await _frames()
	check(not town._overlay_visible() and town.opened, "leaving the Hall restores Town")
	town.queue_free()
	await _frames()
	print("Godot quest board: ", "PASS" if failures == 0 else "FAIL")
	for kind in ["hunt", "rescue"]:
		var sheet := preload("res://src/ui/contract_paper.gd").new()
		root.add_child(sheet)
		sheet.size = Vector2(550, 200)
		sheet.present({"subject_id": "canto1:root_mother", "title": "The well", "status": "open",
			"body": "The bell fell silent.", "writ": {"type": kind, "publisher": "Guild",
			"location": "Ossuary Well", "deadline": "2030-01-01T00:00:00Z", "reward": 30,
			"difficulty": "Easy", "hazard": "Darkness", "required": "Extract", "optional": "Explore"}})
		await _frames()
		check(sheet.get_child_count() > 0 and sheet.size.x <= 550, "contract fits the reader")
		sheet.queue_free()
	await _frames()
	quit(0 if failures == 0 else 1)


func _walkable_route(map: CantoMap, from: Vector2, target: Vector2) -> Array[Vector2i]:
	var start := Vector2i(from)
	var destination := Vector2i(target)
	var pending: Array[Vector2i] = [start]
	var arrived := {start: start}
	var head := 0
	while head < pending.size() and not arrived.has(destination):
		var current: Vector2i = pending[head]
		head += 1
		for direction: Vector2i in [Vector2i.UP, Vector2i.DOWN, Vector2i.LEFT, Vector2i.RIGHT]:
			var next := current + direction * 16
			if not arrived.has(next) and map.can_stand(Vector2(next)) and map.can_stand(Vector2(current + direction * 8)):
				arrived[next] = current
				pending.append(next)
	var route: Array[Vector2i] = []
	if arrived.has(destination):
		var step := destination
		while step != start:
			route.push_front(step)
			step = arrived[step]
	return route


func _detail_text(board: QuestBoard) -> String:
	var lines: Array[String] = []
	for label: Label in board._facts.get_children():
		lines.append(label.text)
	return "\n".join(lines)


func _frames() -> void:
	await process_frame
	await process_frame
	await process_frame


func _key(code: Key) -> void:
	for pressed: bool in [true, false]:
		var event := InputEventKey.new()
		event.physical_keycode = code
		event.keycode = code
		event.pressed = pressed
		root.push_input(event)


func _click(control: Control) -> void:
	_click_at(control.get_global_rect().get_center())


func _click_at(at: Vector2) -> void:
	var motion := InputEventMouseMotion.new()
	motion.position = at
	motion.global_position = at
	root.push_input(motion, true)
	for pressed: bool in [true, false]:
		var event := InputEventMouseButton.new()
		event.button_index = MOUSE_BUTTON_LEFT
		event.pressed = pressed
		event.position = at
		event.global_position = at
		root.push_input(event, true)


func check(condition: bool, message: String) -> void:
	if not condition:
		failures += 1
		print("FAIL quest board: ", message)
