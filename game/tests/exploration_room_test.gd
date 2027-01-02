extends SceneTree

const ROOM := preload("res://scenes/exploration_room.tscn")
const HUD := preload("res://scenes/ui/exploration_hud.tscn")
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
	check(root.content_scale_mode == Window.CONTENT_SCALE_MODE_CANVAS_ITEMS,
		"Exploration HUD text renders at the display resolution")
	for flag in OS.get_cmdline_user_args():
		if flag.begins_with("--capture="):
			await capture(room, flag.trim_prefix("--capture="))
	check_tidecave_layouts(room)
	check_dungeon_courses()
	check_ossuary(room)
	print("Godot exploration rooms: ", "PASS" if failures == 0 else "FAIL")
	quit(0 if failures == 0 else 1)


func check_dungeon_courses() -> void:
	var courses := preload("res://src/presentation/dungeon_courses.gd")
	var rows := ["#############", "###......####", "#...........#", "#...........#",
		"#...........#", "#...........#", "#.##...~~...#", "#...........#", "#############"]
	var before := rows.duplicate()
	var temple = courses.new(rows, {"north": [3,1]}, true)
	check(temple.gate.has_area() and temple.gate.get_center().x == 56 and temple.gate.end.y == 16,
		"An off-centre north entrance reserves exactly one arch on its trigger")
	var crypt = courses.new(rows, {"west": [1,4]}, false)
	check(not crypt.gate.has_area() and not crypt.inlay.has_area() and crypt.sample(Vector2i(0,4)) == courses.OUTSIDE,
		"Side exits do not add a north gate or a lunar dial to an ossuary")
	check(temple.inlay.has_area() and not temple.inlay.intersects(Rect2i(112,96,32,16))
		and temple.shoals == [Rect2i(112,96,32,16)] and rows == before,
		"Moonwatch inlay fits the dry floor and adjacent flooded cells share a bank")
	check(crypt.plinths == [Vector2(48,112)] and crypt.sample(Vector2i(2,6)) == courses.FLOOR,
		"Each isolated two-cell island carries one relic with continuous paving underneath")
	var ring = courses.new(["#########", "#.......#", "#.#####.#", "#.#####.#",
		"#.#####.#", "#.#####.#", "#.......#", "#########"], {}, false)
	var filled := true
	for y in range(2, 6):
		for x in range(2, 7):
			filled = filled and ring.sample(Vector2i(x,y)) == courses.ROCK
	check(filled and ring.sample(Vector2i(4,6)) == courses.FLOOR and ring.sample(Vector2i(4,1)) == courses.BACK,
		"An enclosed mass has no voids and only the rear perimeter carries a tall face")
	var stairs = courses.new(["#######", "#.....#", "#.....#", "#.....#", "#######"],
		{"west": [2,2], "east": [5,2], "south": [3,3]}, false)
	check(stairs.landings == {"west": Vector2i(1,2), "east": Vector2i(5,2), "south": Vector2i(3,3)}
		and stairs.sample(Vector2i(0,2)) == courses.OUTSIDE and stairs.sample(Vector2i(6,2)) == courses.OUTSIDE
		and stairs.sample(Vector2i(3,4)) == courses.OUTSIDE and stairs.sample(Vector2i(2,4)) == courses.ROCK,
		"Projecting landings open one gap in the rim without removing the adjoining masonry")
	var margin := Vector2i(courses.PAD, courses.PAD)
	check(stairs.section.get_pixelv(margin + Vector2i(3,0)).r8 == courses.BACK_HEIGHT
		and stairs.section.get_pixelv(margin + Vector2i(2,5)).b8 == 1
		and stairs.section.get_pixelv(margin + Vector2i(2,7)).b8 == courses.DROP_ROWS
		and stairs.section.get_pixelv(margin + Vector2i(3,5)).b8 == 0,
		"Raised rear wall and sunken front courses stop at the south stair opening")
	check(stairs.sample(Vector2i(-1,1)) == courses.ROCK and stairs.sample(Vector2i(-1,3)) == courses.ROCK
		and stairs.sample(Vector2i(-1,2)) == courses.OUTSIDE and stairs.sample(Vector2i(7,2)) == courses.OUTSIDE,
		"Lateral stairs have two stone cheeks and an unobstructed flight")
	var scene := ExplorationRoom.MASONRY.new()
	root.add_child(scene)
	scene.build("canto1:riptide.h1", rows, {"west": [1,4]})
	var model := {"rows": rows, "doors": {"west": [1,4]}, "spawn": [2,4], "stations": [[5,5]]}
	var ore := [Vector2(136,56)]
	scene.fill_shallows(model, ore)
	var depths: Image = scene._pools.mask
	check(scene._pools.centres.size() >= 2 and depths.get_pixel(7,6) == Color.GREEN
		and depths.get_pixel(8,3) == Color.BLUE and depths.get_pixel(1,4) == Color.BLUE
		and depths.get_pixel(2,4) == Color.BLUE and depths.get_pixel(5,5) == Color.BLUE and rows == before,
		"Riptide adds wadeable pools while protecting deep water, landings, spawn, stations and ore")
	scene.build("canto1:riptide.h1", rows, {"west": [1,4]})
	scene.fill_shallows(model, ore)
	check(depths.get_data() == scene._pools.mask.get_data(),
		"Returning to the same Riptide layout preserves each shoreline")
	scene.sort_islands(78)
	var island: Sprite2D = scene._islands[0]
	var behind := island.z_index == 2
	scene.sort_islands(120)
	check(behind and island.z_index == 0 and scene._rows == before,
		"Walking behind a relic changes only its drawing order")
	scene._on_setting("flicker_reduction", true)
	var still := scene.material == null and bool(scene._pools.material.get_shader_parameter("still"))
	scene._on_setting("flicker_reduction", false)
	check(still and scene.material != null and not scene._pools.material.get_shader_parameter("still"),
		"Flicker reduction freezes the water while preserving the pool layer")
	scene.build("canto1:moonwatch.a1", rows, {"north": [3,1]})
	check(scene.material == null and scene._pools == null and scene._islands.size() == 1 and scene._sockets.size() == 1,
		"Changing region clears the previous tide effect, sockets and props")
	scene.queue_free()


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
		var grip_positions := {}
		if room.sprite.sprite_frames == null or not room.sprite.sprite_frames.has_animation(&"walk_S"):
			check(false, "Missing directional SpriteFrames for " + unit_id)
			continue
		for clip: String in inputs:
			room.player.position = Vector2(104, 72)
			for input: String in inputs[clip]:
				Input.action_press(input)
			await process_frame
			await process_frame
			valid = valid and room.sprite.animation == clip and room.sprite.is_playing()
			valid = valid and room.sprite.sprite_frames.get_frame_count(clip) == 4
			grip_positions[room._carried_lantern.position] = true
			valid = valid and room._carried_lantern.is_visible_in_tree() and room.lantern.position.is_equal_approx(
				room.sprite.transform * (room._carried_lantern.transform * Vector2(0, 17)))
			for i in room.sprite.sprite_frames.get_frame_count(clip):
				var tex := room.sprite.sprite_frames.get_frame_texture(clip, i)
				valid = valid and tex != null and tex.get_size() == Vector2(64, 64)
				if tex != null and (unit_id.ends_with("_5") or unit_id.ends_with("_6")):
					valid = valid and CharacterArt.silhouette(tex).end.y == 59
			for input: String in inputs[clip]:
				Input.action_release(input)
		await process_frame
		await process_frame
		check(valid and room.sprite.animation == &"walk_NE" and not room.sprite.is_playing(),
			"%s uses all eight walks and keeps its last facing at idle" % unit_id)
		check(grip_positions.size() >= 4 and room._carried_lantern.is_visible_in_tree(),
			"%s carries a directional lantern while walking and standing" % unit_id)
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


func check_ossuary(room: ExplorationRoom) -> void:
	var layouts: Dictionary = JSON.parse_string(FileAccess.get_file_as_string(ExplorationRoom.OSSUARY_LAYOUT_PATH))
	check(layouts.size() == 26 and layouts.has("canto1:ossuary.gallery"),
		"Ossuary loads the original rooms, flooded foyer, and Sunken Gallery")
	var temple: Dictionary = JSON.parse_string(FileAccess.get_file_as_string(ExplorationRoom.MOONWATCH_LAYOUT_PATH))
	check(temple.size() == 24 and temple.has("canto1:moonwatch.r2"), "Moonwatch loads 23 authored rooms and its optional gallery")
	layouts.merge(temple)
	var riptide: Dictionary = JSON.parse_string(FileAccess.get_file_as_string(ExplorationRoom.RIPTIDE_LAYOUT_PATH))
	check(riptide.size() == 24 and riptide.has("canto1:riptide.b1"), "Riptide loads both tides, the Matriarch pool and its optional gallery")
	layouts.merge(riptide)
	var grotto: Dictionary = JSON.parse_string(FileAccess.get_file_as_string(ExplorationRoom.WARDEN_LAYOUT_PATH))
	check(grotto.size() == 25 and grotto.has("canto1:warden_grotto.h_return"), "Tidewarden loads the moorings, escape passage and optional gallery")
	layouts.merge(grotto)
	for template: String in layouts:
		var plan: Dictionary = layouts[template]
		var result := room._projected_layout(template, plan["doors"].keys())
		room._show_room_art(template, plan["doors"].keys())
		room._rows = result["rows"]
		room._dress_ossuary(result, "treasure")
		check(room._ossuary_props.get_child_count() == plan["props"].size(), "%s loads all its props" % template)
		var todo: Array[Vector2i] = [Vector2i(int(result["spawn"][0]), int(result["spawn"][1]))]
		var visited := {}
		while not todo.is_empty():
			var cell: Vector2i = todo.pop_back()
			if visited.has(cell) or cell.y < 0 or cell.y >= result["rows"].size():
				continue
			var row: String = result["rows"][cell.y]
			var at := room._tile_center([cell.x, cell.y])
			if cell.x < 0 or cell.x >= row.length() or not room._can_walk(at):
				continue
			visited[cell] = true
			for step: Vector2i in ExplorationRoom.INWARD.values():
				if room._can_walk(at + Vector2(step) * 8.0):
					todo.append(cell + step)
		var sites: Array = result["doors"].values() + plan["stations"] + plan.get("relays", []) + plan.get("resonators", [])
		if plan.has("foe"):
			sites.append(plan["foe"])
		check(sites.all(func(site: Array) -> bool: return visited.has(Vector2i(int(site[0]), int(site[1])))),
			"%s has a safe path to its stations and doors" % template)

	var hud := HUD.instantiate() as ExplorationHud
	root.add_child(hud)
	room.station_proximity_changed.connect(hud.set_station_proximity)
	var requested: Array[Dictionary] = []
	hud.action_requested.connect(func(command: Dictionary) -> void: requested.append(command))
	var view := {"type": "exploration", "room_id": "a1", "exits": [], "light": 90, "expedition": {
		"room_template": "canto1:ossuary.a1", "light_band": "bright", "feature": "none", "actions": ["interact"],
		"pack": [], "party": [{"id": "knight_1", "hp": 25, "max_hp": 30, "stress": 0}],
		"hunger": {"rooms_until_meal": 6, "rations_required": 1},
		"map": [{"room_id": "a1", "x": 0, "y": 0, "visited": true}, {"room_id": "a2", "x": 0, "y": 1, "visited": false}],
		"ossuary_station": {"step": 1, "started": false, "remaining_ms": 60000}}}
	var moorings := view.duplicate(true)
	moorings["room_id"] = "h0"
	moorings["exits"] = ["north", "east"]
	moorings["expedition"]["room_template"] = "canto1:warden_grotto.h0"
	moorings["expedition"]["map"] = [{"room_id": "h0", "x": 3, "y": 0, "visited": true}]
	moorings["expedition"]["actions"] = ["move"]
	moorings["expedition"].erase("ossuary_station")
	moorings["expedition"]["tidewarden_anchors"] = 1
	check(room.present(moorings) == OK and hud.present(moorings) == OK \
		and hud.get_node("%Prompt").text == tr("ui.explore.tidewarden_anchors") % 1,
		"Tidewarden hub shows the shared mooring count")
	moorings["expedition"]["tidewarden_anchors"] = 4
	check(room.present(moorings) == ERR_INVALID_DATA, "Tidewarden never displays more than three moorings")
	var procedural := view.duplicate(true)
	procedural["exits"] = ["east"]
	procedural["expedition"]["room_plan"] = {
		"rows": ["#############", "#############", "###.....#####", "#.....#.....#", "#...........#",
			"####.....####", "#############", "#############", "#############"],
		"doors": {"east": [11, 4]}, "spawn": [2, 4], "foe": [10, 4],
		"stations": [[3, 4], [5, 4], [9, 4]], "relays": [[4, 4], [7, 4], [8, 4]],
		"resonators": [[5, 4], [7, 4], [9, 4]], "current": [[7, 5]],
	}
	check(room.present(procedural) == OK and hud.present(procedural) == OK,
		"The client displays the authoritative procedural floor")
	check(not room._can_walk(room._tile_center([6, 3])) and room._can_walk(room._tile_center([6, 4])),
		"Procedural walls and open lanes affect gameplay collision")
	var plan: Dictionary = procedural["expedition"]["room_plan"]
	procedural["expedition"].erase("ossuary_station")
	procedural["expedition"]["actions"] = ["move"]
	for key: String in ["stations", "relays", "resonators", "current"]:
		plan[key] = []
	check(room.present(procedural) == OK and room._masonry.visible and not room.tiles.visible,
		"Direct travel draws the server floor without requiring a station puzzle")
	plan["rows"] = plan["rows"].duplicate()
	plan["rows"][3] = "#..##.#.....#"
	check(room.present(procedural) == OK and not room._can_walk(room._tile_center([3, 3]))
		and room._masonry._rows == plan["rows"], "A changed passage redraws at the new collision boundary")
	plan["resonators"] = [[3, 4], [5, 4], [9, 4]]
	check(room.present(procedural) == ERR_INVALID_DATA, "Mixed travel and puzzle groups are rejected")
	plan["resonators"] = []
	procedural["expedition"]["room_plan"]["doors"]["east"] = [12, 4]
	check(room.present(procedural) == ERR_INVALID_DATA, "An exit on a procedural wall is rejected")
	room.mineral_in_reach_changed.connect(hud.set_mineral_in_reach)
	var vein := {"id": "canto1:ossuary.p1:canto1:mineral_iron_ore", "mineral": "canto1:mineral_iron_ore", "quantity": 3}
	var deposit_view := view.duplicate(true)
	deposit_view["room_id"] = "p1"
	deposit_view["exits"] = ["west"]
	deposit_view["expedition"]["map"] = [{"room_id": "p1", "x": 0, "y": 0, "visited": true}]
	deposit_view["expedition"]["actions"] = ["move"]
	deposit_view["expedition"]["room_template"] = "canto1:ossuary.p1"
	deposit_view["expedition"].erase("ossuary_station")
	deposit_view["expedition"]["mineral_deposits"] = [vein]
	check(room.present(deposit_view) == OK and hud.present(deposit_view) == OK, "The authored side room displays a deposit")
	check(room._mineral_sites.has(vein["id"]), "The deposit gets a dry walkable position")
	var vein_sprite := room._mineral_markers.get_child(0) as Sprite2D if room._mineral_markers.get_child_count() > 0 else null
	check(vein_sprite != null and vein_sprite.texture == UiArt.item_icon(vein["mineral"])
		and vein_sprite.texture.get_size() == Vector2(32, 24)
		and vein_sprite.texture.get_size() * vein_sprite.scale == Vector2(20, 15),
		"The ore keeps its pack texture and draws at 20 by 15 world pixels")
	if room._mineral_sites.has(vein["id"]):
		room.player.position = room._mineral_sites[vein["id"]]
		room._update_mineral_proximity()
		check(room._can_walk(room.player.position) and hud._mine_in_reach == vein, "The deposit becomes interactable in reach")
		check(hud.handle_walk_input(press(KEY_E)) and not requested.is_empty() and requested[-1] == {"type": "mine", "deposit_id": vein["id"]},
			"E sends only the selected deposit ID")
	requested.clear()
	deposit_view["expedition"]["mineral_deposits"] = []
	deposit_view["expedition"]["pack"] = [{"id": vein["mineral"], "kind": "mineral", "quantity": 3}]
	check(room.present(deposit_view) == OK and hud.present(deposit_view) == OK and hud._mine_in_reach.is_empty(),
		"A claimed deposit disappears and the pack shows its stack")

	check(room.present(view) == OK and hud.present(view) == OK, "Ossuary view projects to both map and HUD")
	check(room.camera.zoom == Vector2(1.5, 1.5) and room.camera.position == room.fog.size.round() * 0.5,
		"A small dungeon room stays centered at close zoom")
	var view_size := room.camera.get_viewport_rect().size
	room.camera.follow(view_size * 2.0, view_size * 2.0)
	check(room.camera.position.is_equal_approx(view_size * (2.0 - 1.0 / 3.0)),
		"The close camera stops at the far edge of a room wider than the view")
	room._update_camera()
	check(room._leader_marker.visible and room._leader_marker.position.y < -35,
		"An inverted triangle follows the leader above the sprite")
	check(not hud.get_node("Expedition/Heading").visible and not hud.get_node("Expedition/PackAndInspect").visible
		and not hud.get_node("%Minimap").visible, "Travel HUD hides party, equipment, pack and automatic map")
	check(hud.handle_walk_input(press(KEY_TAB)) and hud.details_open()
		and hud._notebook.visible and hud._notebook.tab == 0 and not hud.get_node("%Minimap").visible,
		"Tab opens the company page without revealing an automatic map")
	hud.handle_walk_input(press(KEY_E))
	check(hud._notebook_pages.visible and hud._notebook.tab == 1 and not hud.get_node("Expedition/PackAndInspect").visible,
		"Pack details do not overlap the company page")
	var stocked := view.duplicate(true)
	stocked["expedition"]["pack"] = [{"id": "ration", "kind": "supply"}, {"id": "bandage", "kind": "supply"},
		{"id": "lantern_oil", "kind": "supply"}]
	stocked["expedition"]["actions"] = ["interact", "use_oil", "discard", "desperate_retreat"]
	check(hud.present(stocked) == OK, "Notebook accepts the live stock projection")
	var pages := hud._notebook_pages
	pages._set_filter("medicine")
	pages._select_cell(0)
	check(hud._selected_slot == 1 and pages._model["item"]["can_use"] == false,
		"Filtering preserves slot identity and Bandage stays a combat item")
	hud.handle_walk_input(press(KEY_X))
	check(requested == [{"type": "discard", "slot": 1}], "Discard emits the original slot even when filtered")
	hud.handle_walk_input(press(KEY_E))
	check(pages.visible and hud._notebook.tab == 2 and not hud.get_node("%Supplies").visible and not pages._paper.visible,
		"Expedition displays its own dashboard with the paper initially folded")
	hud.handle_walk_input(press(KEY_O))
	check(requested.back() == {"type": "use_oil"}, "Refuel emits the existing expedition command")
	hud.handle_walk_input(press(KEY_R))
	pages.cancel_retreat()
	check(requested.size() == 2, "Releasing Retreat early sends no command")
	hud.handle_walk_input(press(KEY_R))
	pages._hold_at -= pages.RETREAT_MS
	pages._process(0.0)
	check(requested.back() == {"type": "desperate_retreat"}, "Holding Retreat emits exactly one command after one second")
	requested.clear()
	check(hud.handle_walk_input(press(KEY_I)) and hud._notebook.tab == 1, "I opens Pack directly")
	stocked["expedition"]["pack"].append({"id": ExplorationHud.FIELD_ITEMS[0], "kind": "mineral", "quantity": 1})
	stocked["expedition"]["actions"].append("use_field_item")
	stocked["expedition"]["party"].push_front({"id": "rogue_2", "hp": 20, "max_hp": 20, "stress": 0})
	check(hud.present(stocked) == OK, "Pack accepts a forged field-use projection")
	pages._set_filter("all")
	pages._cells[3].pressed.emit()
	check(pages._recipients[0].disabled and not pages._recipients[1].disabled
		and pages._member_id == "knight_1", "A full-health hero cannot receive Moondew and a wounded hero is selected")
	hud.handle_walk_input(press(KEY_U))
	check(requested == [{"type": "use_field_item", "member_id": "knight_1", "item_id": ExplorationHud.FIELD_ITEMS[0]}],
		"U uses the selected field item on the eligible hero")
	requested.clear()
	stocked["expedition"]["party"][1]["hp"] = 30
	check(hud.present(stocked) == OK and pages._buttons["use"].disabled,
		"With no wounded heroes the medicine button is disabled")
	hud.handle_walk_input(press(KEY_U))
	check(requested.is_empty(), "U does not submit an unusable field item")
	check(hud.handle_walk_input(press(KEY_I)) and not hud.has_overlay(), "I closes Pack and returns to travel")
	hud.present(view)
	hud.handle_walk_input(press(KEY_TAB))
	hud.handle_walk_input(press(KEY_E))
	Localization.set_language("vi", false)
	check(hud.get_node("%Member").get_item_text(0) == "Knight"
		and RankedArena.short_name("12:barber_surgeon_3") == "Barber-Surgeon"
		and Localization.display("canto1:priestess") == "Priestess", "Classes stay in English without instance numbers")
	check(hud.handle_walk_input(press(KEY_M)) and pages._paper.visible
		and hud._chart_rooms.is_empty(), "M unfolds a blank paper map")
	check(hud.handle_walk_input(press(KEY_G)) and hud._chart_rooms.has("a1") and not hud._chart_rooms.has("a2"),
		"G records only the occupied room")
	check(hud.handle_walk_input(press(KEY_M)) and not pages._paper.visible, "M folds the map")
	hud.handle_walk_input(press(KEY_TAB))
	var second: Dictionary = view.duplicate(true)
	second["room_id"] = "a2"
	second["expedition"]["room_template"] = "canto1:ossuary.a2"
	second["expedition"]["map"][1]["visited"] = true
	check(hud.present(second) == OK and hud.handle_walk_input(press(KEY_M))
		and hud._chart_rooms.size() == 1, "Walking into a new room leaves the paper unchanged")
	check(hud.handle_walk_input(press(KEY_G)) and hud._chart_passages.size() == 1 and hud._chart_rooms.has("a2"),
		"Recording an arrived-at room inks the passage from the previous recorded room")
	hud.handle_walk_input(press(KEY_ESCAPE))
	hud.present(view)
	Localization.set_language("en", false)
	check(hud.request_action("interact") == ERR_UNAVAILABLE, "Station button waits for the party to approach")
	room.player.position = room._station_marker.position
	room._update_station_proximity()
	check(hud.request_action("interact") == OK and requested.size() == 1
		and requested[0].get("supply_id") == "ossuary_operation", "Station sends an interaction when in reach")
	view["expedition"]["ossuary_station"]["started"] = true
	check(hud.present(view) == OK and hud.request_action("interact") == ERR_UNAVAILABLE, "Station timer disables early confirmation")

	view["room_id"] = "h1_flood"
	view["exits"] = ["east"]
	view["expedition"]["room_template"] = "canto1:ossuary.h1_flood"
	view["expedition"]["actions"] = ["move"]
	view["expedition"]["map"] = [{"room_id": "h1_flood", "x": 2, "y": 7, "visited": true}]
	view["expedition"].erase("ossuary_station")
	check(room.present(view) == OK and is_instance_valid(room._tidal_pool)
		and not room._can_walk(Vector2(32, 56)) and room._can_walk(room._door_position("east")),
		"Flooded foyer uses water art and keeps the escape walkable")
	hud.reset_expedition()
	check(hud._chart_rooms.is_empty() and hud._chart_passages.is_empty(), "A fresh expedition receives a blank chart")
	view["expedition"]["chart_mode"] = "provided"
	view["expedition"]["map"].append({"room_id": "a2", "x": 0, "y": 1, "visited": false})
	view["expedition"]["chart_links"] = [[view["room_id"], "a2"]]
	check(hud.present(view) == OK and hud.handle_walk_input(press(KEY_M))
		and hud.get_node("%ChartPaper").get("_rooms").has("a2") and not hud.get_node("%ChartRecord").visible,
		"Easy opens the supplied chart including rooms the party has not entered")
	view["expedition"]["chart_mode"] = "none"
	view["expedition"]["map"] = []
	view["expedition"].erase("chart_links")
	check(hud.present(view) == OK and not hud.handle_walk_input(press(KEY_M))
		and not hud.get_node("Expedition/Chart").visible and not hud.get_node("%OpenChart").visible,
		"Hell has neither a map shortcut nor a paper map in the pack")
	hud.handle_walk_input(press(KEY_TAB))
	hud.handle_walk_input(press(KEY_E))
	check(not pages._buttons["paper"].visible, "Hell hides the notebook's Paper map action")
	hud.handle_walk_input(press(KEY_E))
	check(not pages._buttons["map"].visible and not pages._paper.visible
		and not hud.handle_walk_input(press(KEY_M)), "Hell hides the Expedition chart and does not open it by shortcut")
	var cue := {"input": "test", "started": true, "beats": 0, "mechanism": "echo"}
	check(ExplorationRoom.station_target(cue) == "relays", "Echo starts at the redirector")
	cue["beats"] = 1
	check(ExplorationRoom.station_target(cue) == "resonators", "Echo sends the party to the dampener on its second beat")
	cue["mechanism"] = "bell"
	check(ExplorationRoom.station_target(cue) == "relays", "Bell uses a different tuning sequence")
	hud.reset_expedition()
	var live: Dictionary = view.duplicate(true)
	live["room_id"] = "x1"
	live["exits"] = []
	var data: Dictionary = live["expedition"]
	data["room_template"] = "canto1:ossuary.x1"
	data["actions"] = ["interact"]
	data["ossuary_evidence"] = true
	data["ossuary_station"] = {"step": 1, "started": false, "remaining_ms": 15000,
		"window_ms": 27000, "beats": 0, "total": 8, "input": "ossuary_operation_x1_1_0"}
	check(room.present(live) == OK and hud.present(live) == OK and room._evidence.visible
		and room._evidence_rope.visible, "The extraction passage shows the cargo and rope")
	room.player.position = room._station_marker.position
	room._evidence.position = room.player.position
	room._update_station_proximity()
	check(hud.request_action("interact") == OK and requested[-1]["supply_id"] == "ossuary_operation_x1_1_0",
		"Starting a live station sends the exact room, operation and beat")
	var anchor := room.player.position
	data["ossuary_station"] = data["ossuary_station"].duplicate()
	data["ossuary_station"]["started"] = true
	check(room.present(live) == OK and hud.present(live) == OK and room._station_marker.position != anchor
		and hud.request_action("interact") == ERR_UNAVAILABLE, "High water moves the target to the relay and closes the timing window")
	var relay := room._station_marker.position
	room.player.position = room._tile_center(room._current_cells[0])
	room._step_current()
	check(room.player.position == anchor and room._evidence.position == anchor, "High current returns the party and its cargo to dry ground")
	data["ossuary_station"] = data["ossuary_station"].duplicate()
	data["ossuary_station"]["remaining_ms"] = 0
	data["ossuary_station"]["window_ms"] = 12000
	room.player.position = relay
	room._update_station_proximity()
	check(room.present(live) == OK and hud.present(live) == OK and hud.request_action("interact") == ERR_UNAVAILABLE,
		"The relay waits for the cargo to reach the anchor")
	room._follow_evidence(1.0)
	room._update_station_proximity()
	check(hud.request_action("interact") == OK, "The low-water window accepts the rope action with the cargo in reach")
	hud.queue_free()


func press(key: Key) -> InputEventKey:
	var event := InputEventKey.new()
	event.physical_keycode = key
	event.pressed = true
	return event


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
	room.set_process(false)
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
