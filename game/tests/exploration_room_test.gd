extends SceneTree

const ROOM := preload("res://scenes/exploration_room.tscn")
const VIEW_GATE := {"type": "exploration", "room_id": "gate", "exits": ["east"]}
const VIEW_HALL := {"type": "exploration", "room_id": "hall", "exits": ["west", "east"]}
const VIEW_CRYPT := {"type": "exploration", "room_id": "crypt", "exits": ["west"]}

var failures := 0


func _initialize() -> void:
	_run.call_deferred()


func _run() -> void:
	var room := ROOM.instantiate() as ExplorationRoom
	root.add_child(room)
	check(room.present(VIEW_GATE) == OK and room.tiles.get_used_cells().size() == 198, "Gate loads from room data")
	check(room.present({"type": "exploration", "room_id": "missing", "exits": []}) == ERR_DOES_NOT_EXIST,
		"Unknown room is an explicit error")
	check(room.present({"type": "exploration", "room_id": "gate", "exits": ["unknown"]}) == ERR_INVALID_DATA,
		"An exit without presentation data is an explicit error")
	var dim := room.ambient.color
	room.set_display_brightness(1.3)
	check(room.ambient.color.r > dim.r, "Brightness is a display adjustment")
	room.set_display_brightness(1.0)

	var commands: Array[Dictionary] = []
	room.move_requested.connect(func(command: Dictionary) -> void: commands.append(command))
	await run_direction("walk_right")
	check(commands == [{"type": "move", "exit_id": "east"}], "Holding the key at the doorway emits only one move")
	room.reject_move()
	await run_direction("walk_right", 0.1)
	check(commands.size() == 1, "A rejected doorway is latched until the player leaves")
	check(room.present(VIEW_HALL) == OK, "Authoritative response loads Hall")
	check(room.is_ruins_hall() and room.get_node("RuinsHallMap").visible and not room.tiles.visible,
		"Hall with east and west exits draws the approved layered map")
	check(not room._can_walk(Vector2(89, 81)) and not room._can_walk(Vector2(197, 123))
		and not room._can_walk(Vector2(135, 24)) and not room._can_walk(Vector2(233, 163))
		and room._can_walk(Vector2(135, 88)), "Hall collision follows pillar bases, rear wall and foreground masonry")
	await run_direction("walk_right")
	check(commands.size() == 2 and commands[1].get("exit_id") == "east", "Hall emits one move to the crypt")

	check(room.present(VIEW_CRYPT) == OK, "Authoritative response loads Crypt")
	check(not room.is_ruins_hall() and room.tiles.visible, "Other rooms keep their own layout and visuals")
	check(room.ambient.color.r < dim.r, "The crypt is darker than the ordinary room")
	await run_direction("walk_left")
	check(commands.size() == 3 and commands[2].get("exit_id") == "west", "Crypt emits one move back")
	check(room.present(VIEW_HALL) == OK, "Hall loads again on return")
	await run_direction("walk_left")
	check(commands.size() == 4 and commands[3].get("exit_id") == "west", "Hall emits one move back to Gate")
	check(room.present(VIEW_GATE) == OK, "Gate loads again on return")
	await run_direction("walk_up", 0.8)
	check(room.player.position.y >= 19, "The player cannot cross a wall")
	check(room.camera.position == room.player.position.round(), "The camera samples whole-pixel positions")
	var camera_before := room.camera.position
	room.player.position = camera_before + Vector2(0.20, 0.30)
	await physics_frame
	await process_frame
	check(room.camera.position == camera_before, "Sub-pixel movement does not scroll the view")
	check(has_key("walk_left", KEY_LEFT) and has_key("walk_up", KEY_W)
			and has_key("walk_run", KEY_SHIFT), "Arrow keys, WASD and Shift are mapped")

	await check_approved_walks(room)
	check(ProjectSettings.get_setting("display/window/stretch/mode") == "viewport"
			and ProjectSettings.get_setting("display/window/stretch/scale_mode") == "integer",
		"Project uses integer viewport scaling")
	for flag in OS.get_cmdline_user_args():
		if flag.begins_with("--capture="):
			await capture(room, flag.trim_prefix("--capture="))
	check_tidecave_layouts(room)
	print("Godot exploration rooms: ", "PASS" if failures == 0 else "FAIL")
	quit(0 if failures == 0 else 1)


func check_approved_walks(room: ExplorationRoom) -> void:
	var inputs := {
		"walk_E": ["walk_right"], "walk_SE": ["walk_right", "walk_down"],
		"walk_S": ["walk_down"], "walk_SW": ["walk_left", "walk_down"],
		"walk_W": ["walk_left"], "walk_NW": ["walk_left", "walk_up"],
		"walk_N": ["walk_up"], "walk_NE": ["walk_right", "walk_up"],
	}
	var walkers: Array[String] = ["knight_1", "canto1:awakened"]
	for role: String in CharacterArt.BASE_CLASSES:
		walkers.append(role + "_1")
	for role: String in CharacterArt.RECRUIT_CLASSES:
		walkers.append(role + "_5")
		walkers.append(role + "_6")
	for unit_id: String in walkers:
		room.set_map_character(unit_id)
		var valid := true
		if room.sprite.sprite_frames == null or not room.sprite.sprite_frames.has_animation(&"walk_S"):
			check(false, "Missing directional SpriteFrames for " + unit_id)
			continue
		for clip: String in inputs:
			for input: String in inputs[clip]:
				Input.action_press(input)
			await physics_frame
			await process_frame
			valid = valid and room.sprite.animation == clip and room.sprite.is_playing()
			valid = valid and room.sprite.sprite_frames.get_frame_count(clip) == 4
			for i in room.sprite.sprite_frames.get_frame_count(clip):
				var tex := room.sprite.sprite_frames.get_frame_texture(clip, i)
				valid = valid and tex != null and tex.get_size() == Vector2(64, 64)
				if tex != null and (unit_id.ends_with("_5") or unit_id.ends_with("_6")):
					valid = valid and CharacterArt.silhouette(tex).end.y == 59
			for input: String in inputs[clip]:
				Input.action_release(input)
		await physics_frame
		await process_frame
		check(valid and room.sprite.animation == &"walk_NE" and not room.sprite.is_playing(),
			"%s uses all eight walks and keeps its last facing at idle" % unit_id)
	room.set_map_character("")


func check_tidecave_layouts(room: ExplorationRoom) -> void:
	var exits := ["north", "east", "south", "west"]
	for template: String in ExplorationRoom.TIDECAVE_TEMPLATES:
		var layout := room._projected_layout(template, exits)
		room._show_room_art(template, exits)
		room._rows = layout["rows"]
		room._doors = layout["doors"]
		room._repaint()
		var reached := {}
		var start: Array = layout["spawn"]
		var pending: Array[Vector2i] = [Vector2i(start[0], start[1])]
		while not pending.is_empty():
			var cell: Vector2i = pending.pop_back()
			var at := Vector2(cell * ExplorationRoom.TILE) + Vector2.ONE * ExplorationRoom.TILE / 2.0
			if reached.has(cell) or not room._can_walk(at):
				continue
			reached[cell] = true
			for step: Vector2i in ExplorationRoom.INWARD.values():
				pending.append(cell + step)
		for exit: String in exits:
			var cell: Array = layout["doors"][exit]
			check(reached.has(Vector2i(cell[0], cell[1])), "%s reaches its %s socket" % [template, exit])
		check(room.tiles.get_used_cells().size() == 198 and room.tiles.tile_set == room._tide_tiles,
			"%s paints all cells using the existing Tidecaves tile kit" % template)


func run_direction(action: String, duration: float = 1.35) -> void:
	Input.action_press("walk_run")
	Input.action_press(action)
	await create_timer(duration).timeout
	Input.action_release(action)
	Input.action_release("walk_run")


func has_key(action: StringName, key: Key) -> bool:
	for input_event: InputEvent in InputMap.action_get_events(action):
		if input_event is InputEventKey and input_event.physical_keycode == key:
			return true
	return false


func capture(room: ExplorationRoom, path: String) -> void:
	if DisplayServer.get_name() == "headless":
		check(false, "Room capture needs a rendering display")
		return
	room.present(VIEW_CRYPT)
	room.present(VIEW_GATE)
	room.set_physics_process(false)
	room.sprite.pause()
	await RenderingServer.frame_post_draw
	var canvas := root.get_texture().get_image()
	var center := Vector2i(canvas.get_size() / 2)
	var sample := canvas.get_region(Rect2i(center - Vector2i(152, 88), Vector2i(304, 176)))
	var strip := Image.create_empty(2736, 704, false, Image.FORMAT_RGB8)
	strip.fill(Color("#14121B"))
	var x := 0
	for zoom in [2, 3, 4]:
		var scaled := sample.duplicate() as Image
		scaled.convert(Image.FORMAT_RGB8)
		scaled.resize(sample.get_width() * zoom, sample.get_height() * zoom, Image.INTERPOLATE_NEAREST)
		strip.blit_rect(scaled, Rect2i(Vector2i.ZERO, scaled.get_size()), Vector2i(x, strip.get_height() - scaled.get_height()))
		x += scaled.get_width()
	check(strip.save_png(path) == OK, "Saved raster capture with 2×, 3× and 4× samples")


func check(passed: bool, description: String) -> void:
	print("PASS " if passed else "FAIL ", description)
	if not passed:
		failures += 1
