extends SceneTree

const ROOM := preload("res://scenes/exploration_room.tscn")
const HUD := preload("res://scenes/ui/exploration_hud.tscn")
const BANDS: Dictionary = {"bright": 86, "dim": 65, "dark": 40, "pitch": 14}
const SHARED_EVENTS: Array[String] = [
	"room_entered", "battle_started", "hp_changed", "last_breath", "last_breath_ended", "unit_died",
]

var failures := 0


func _initialize() -> void:
	run.call_deferred()


func run() -> void:
	var args := OS.get_cmdline_user_args()
	if args.size() < 2:
		push_error("Provide shared fixture JSON, v2 schema, and optionally a rendered PNG destination.")
		quit(1)
		return
	var fixture: Array = JSON.parse_string(FileAccess.get_file_as_string(args[0]))
	var schemas: Dictionary = JSON.parse_string(FileAccess.get_file_as_string(args[1]))
	var events_by_type: Dictionary = {}
	var view: Dictionary = {}
	for item: Dictionary in fixture:
		var name: String = item["name"]
		var value: Dictionary = item["value"]
		if name == "public expedition projection with sixteen pack slots":
			view = value["view"]
		if not item["v2"] or not value.has("events"):
			continue
		for event: Dictionary in value["events"]:
			if name.begins_with("expedition event ") or event["type"] in SHARED_EVENTS:
				events_by_type[event["type"]] = event
	var room := ROOM.instantiate() as ExplorationRoom
	var canvas := CanvasLayer.new()
	var hud := HUD.instantiate() as ExplorationHud
	root.add_child(room)
	root.add_child(canvas)
	canvas.add_child(hud)
	room.set_process(false)
	root.content_scale_size = Vector2i(640, 360)
	root.size = Vector2i(640, 360)
	await process_frame

	check(not view.is_empty() and room.present(view) == OK and hud.present(view) == OK, "Bright expedition projection")
	var with_knight := view.duplicate(true)
	with_knight["expedition"]["party"][0]["id"] = "knight_1"
	check(room.present(with_knight) == OK and room.sprite.sprite_frames == CharacterArt.KNIGHT_MAP,
		"The expedition projection draws the Knight when he leads the party")
	check(room.present(view) == OK and room.sprite.sprite_frames != CharacterArt.KNIGHT_MAP,
		"A different expedition leader restores the legacy sprite")
	var hired := view.duplicate(true)
	for role: String in ["knight", "rogue", "barber_surgeon", "dustreader", "priestess"]:
		for ordinal in [5, 6]:
			var id := "9:canto1:%s_%d" % [role, ordinal]
			var identity := "%s_r%d" % [role.replace("barber_surgeon", "barber"), ordinal - 4]
			hired["expedition"]["party"][0]["id"] = id
			var portrait := CharacterArt.decision_portrait(id, 0)
			check(room.present(hired) == OK and room.sprite.sprite_frames.resource_path.get_file() == identity + ".tres"
				and portrait != null and portrait.atlas.resource_path.get_file() == identity + ".png",
				"Expedition sprite and portrait select the same persistent recruit " + id)
			room.reset_room()
			check(room.present(hired) == OK and room.sprite.sprite_frames.resource_path.get_file() == identity + ".tres",
				"Reload preserves the same recruit " + id)
	check(room.present(view) == OK, "Restore the original leader after checking hires")
	room.set_map_character("rogue_2")
	var walking_frames := room.sprite.sprite_frames
	check(room.present(view) == OK and room.sprite.sprite_frames == walking_frames,
		"Refreshing the same party keeps the player's selected walking character")
	var hall := view.duplicate(true)
	hall["expedition"]["room_template"] = "hall"
	hall["exits"] = ["west", "east"]
	check(room.present(hall) == OK and room.get_node("RuinsHallMap").visible
		and room._can_walk(Vector2(24, 88)) and room._can_walk(Vector2(264, 88)),
		"Expedition Hall uses the plate with both drawn exits reachable")
	check(_exits_clear_of_pack(room, hall["exits"]), "Both Hall exits remain visible left of the inventory panel at close zoom")
	hall["exits"] = ["north", "east"]
	check(room.present(hall) == OK and not room.get_node("RuinsHallMap").visible and room.tiles.visible,
		"Expedition Hall with a north exit keeps its matching modular layout")
	await _check_tidal_pool(room, with_knight, args)
	_check_seeded_rooms(room, with_knight)
	await _check_descent_gate(room, hud, with_knight)
	check(room.present(view) == OK and hud.present(view) == OK, "Restore the expedition fixture after the room checks")
	var pack_slots := hud.get_node_or_null("%PackSlots") as Control
	var meal := hud.get_node_or_null("%Meal") as Label
	var meal_before := meal.text if meal != null else ""
	check(pack_slots != null and pack_slots.get_child_count() == 16, "Exactly sixteen pack slots visible")
	var rejected := view.duplicate(true)
	rejected["expedition"]["pack"].append({"id": "lantern_oil", "kind": "supply"})
	check(hud.present(rejected) == ERR_INVALID_DATA and room.present(rejected) == ERR_INVALID_DATA, "Seventeenth item rejected by presenters")
	rejected = view.duplicate(true)
	rejected["expedition"]["hunger"]["rooms_until_meal"] = "unknown"
	check(hud.present(rejected) == ERR_INVALID_DATA and room.present(rejected) == ERR_INVALID_DATA, "Malformed hunger does not update presenters")
	check(meal != null and not meal_before.is_empty() and meal.text == meal_before
		and room.display_light_band() == "bright", "Rejected projection leaves previous HUD and room intact")
	var requested: Array[Dictionary] = []
	hud.action_requested.connect(func(action: Dictionary) -> void: requested.append(action))
	var actions := hud.get_node_or_null("%Actions") as GridContainer
	if actions != null and pack_slots != null:
		(actions.get_node("Interact") as Button).pressed.emit()
		(pack_slots.get_child(15) as Button).pressed.emit()
		(actions.get_node("Discard") as Button).pressed.emit()
	check(requested == [{"type": "interact", "member_id": "scout"}, {"type": "discard", "slot": 15}],
		"Interaction and the sixteenth slot emit intent using authority IDs")
	check(hud.request_action("extract") == ERR_UNAVAILABLE and requested.size() == 2,
		"Unavailable action cannot be emitted")
	var fight := view.duplicate(true)
	fight["expedition"]["feature"] = "encounter"
	fight["expedition"]["actions"] = ["approach", "discard", "desperate_retreat"]
	check(room.present(fight) == OK and room._foe.visible, "An unresolved encounter shows its foe in the room")
	check(room._foe.sprite_frames == room.FOE_MAP, "A foe without a mapped type keeps the slice foe")
	var typed := fight.duplicate(true)
	typed["expedition"]["foe_type_id"] = "canto1:repeater"
	check(room.present(typed) == OK and room._foe.sprite_frames == PlaceholderArt.enemy_frames("canto1:repeater", false)
		and not room._foe.flip_h, "#288: the room shows its foe's map art by foe_type_id")
	var normal_extent := CharacterArt.silhouette_extent(room._foe.sprite_frames.get_frame_texture(&"idle", 0)) * room._foe.scale.x
	check(is_equal_approx(normal_extent, CharacterArt.map_extent()), "A regular enemy matches the class map extent")
	check_regular_enemy_movement(room, typed)
	for boss_id: String in ["root_mother", "moonwatch_beast", "tide_eye_matriarch", "tidewarden"]:
		typed["expedition"]["foe_type_id"] = "canto1:" + boss_id
		check(room.present(typed) == OK, "Presents the map encounter for " + boss_id)
		var extent := CharacterArt.silhouette_extent(room._foe.sprite_frames.get_frame_texture(&"idle", 0)) * room._foe.scale.x
		check(is_equal_approx(extent, normal_extent * 1.25), "Boss renders at 1.25x the class extent " + boss_id)
		room._foe.position = room.player.position + Vector2(42, 0)
		room._foe_alert = true
		room._update_foe(0.016)
		check(room._foe.animation == &"walk_W" and room._foe.is_playing(), "Boss plays a walk clip when chasing " + boss_id)
	check(room.present(fight) == OK and room._foe.sprite_frames == room.FOE_MAP and room._foe.flip_h,
		"A room without foe_type_id goes back to the slice foe")
	var entered := fight.duplicate(true)
	entered["expedition"]["room_template"] = "hall"
	room._exited = "west"
	check(room.present(entered) == OK and room.player.position == room._tile_center([15, 5]),
		"Entering through a door places the party beside the way back, not in the middle")
	var cleared := entered.duplicate(true)
	cleared["expedition"]["feature"] = "none"
	check(room.present(cleared) == OK and not room._foe.visible, "A resolved encounter hides its foe")
	var engaged: Array[String] = []
	room.encounter_requested.connect(func(initiative: String) -> void: engaged.append(initiative))
	check(room.present(entered) == OK and room._foe.visible, "The foe returns while its encounter is unresolved")
	room._foe.position = room.player.position + Vector2(8, 0)
	room._foe_alert = true
	room._update_foe(0.016)
	check(engaged == ["enemy"], "A foe that reaches the party takes the first turn")
	var recovery := view.duplicate(true)
	recovery["expedition"]["feature"] = "none"
	recovery["expedition"]["actions"] = ["move", "recover_gear"]
	recovery["expedition"]["fallen_gear"] = [{"id": "knight_1.weapon", "template_id": "iron_sword", "member_id": "knight_1"}]
	check(hud.present(recovery) == OK and room.present(recovery) == OK, "Won fight projects Fallen gear")
	(actions.get_node("RecoverGear") as Button).pressed.emit()
	check(requested.back() == {"type": "recover_gear", "member_id": "scout", "item_id": "knight_1.weapon"},
		"Recovery control emits the selected member and gear IDs")
	check(hud.present_events([{"type": "gear_recovered", "member_id": "scout", "item_id": "knight_1.weapon"}]) == OK,
		"Recovered gear event is presented")
	var shared := recovery.duplicate(true)
	shared["expedition"]["peer_corpse_gear"] = [{"id": "rogue_2.weapon", "template_id": "canto1:rogue_paired_knives",
		"member_id": "rogue_2", "room_id": shared["room_id"]}]
	var loot := actions.get_node("LootCorpse") as MenuButton
	check(hud.present(shared) == OK and loot.visible and loot.get_popup().item_count == 1,
		"The co-op loot menu displays the current room corpse independently of own gear")
	loot.get_popup().id_pressed.emit(0)
	check(requested.back() == {"type": "loot_corpse", "item_id": "rogue_2.weapon"},
		"The selected corpse item emits its exact server instance ID")
	var count_before := requested.size()
	hud.set_input_locked(true)
	loot.get_popup().id_pressed.emit(0)
	check(requested.size() == count_before, "Pending commands prevent a second corpse action")
	hud.set_input_locked(false)
	hud.present(view)
	check(not loot.visible, "Legacy v2 views keep the corpse action hidden")

	var expected: Array[String] = SHARED_EVENTS.duplicate()
	for entry: Dictionary in schemas["$defs"]["event"]["oneOf"]:
		var kind: String = entry["properties"]["type"]["const"]
		if events_by_type.has(kind) and kind not in expected:
			expected.append(kind)
	check(expected.size() == 21, "Shared fixtures cover all 21 projected exploration events")
	for kind: String in expected:
		check(events_by_type.has(kind) and kind in hud.EVENT_TYPES
			and hud.present_events([events_by_type.get(kind, {})]) == OK, "Exploration presenter for " + kind)
	var history := hud.recent_events()
	check(hud.present_events([{"type": "unrevealed_trap"}]) == ERR_INVALID_DATA, "Unknown event is rejected")
	check(hud.recent_events() == history, "Rejected event leaves event history intact")

	var ambient_samples: Array[Color] = []
	var strip := Image.create_empty(1280, 720, false, Image.FORMAT_RGB8)
	var should_capture := args.size() == 3 and DisplayServer.get_name() != "headless"
	if should_capture:
		hud.present_events([{"type": "room_entered", "room_id": "gate"}])
		view["expedition"]["pack"] = [
			{"id": "ration", "kind": "supply"}, {"id": "lantern_oil", "kind": "supply"},
			{"id": "key", "kind": "supply"}, {"id": "relic", "kind": "found_loot"},
		]
		view["expedition"]["map"].append({"room_id": "hall", "x": 0, "y": 0, "visited": false})
	var index := 0
	for band: String in BANDS:
		view["light"] = BANDS[band]
		view["expedition"]["light_band"] = band
		check(room.present(view) == OK and hud.present(view) == OK, "Presents " + band)
		var ambient := room.get_node("Ambient") as CanvasModulate
		check(ambient.color not in ambient_samples, "Distinct ambient for " + band)
		ambient_samples.append(ambient.color)
		if should_capture:
			await RenderingServer.frame_post_draw
			var image := root.get_texture().get_image()
			image.convert(Image.FORMAT_RGB8)
			image.resize(640, 360, Image.INTERPOLATE_NEAREST)
			strip.blit_rect(image, Rect2i(0, 0, 640, 360), Vector2i((index % 2) * 640, floori(index / 2.0) * 360))
		index += 1
	if args.size() == 3:
		check(should_capture and strip.save_png(args[2]) == OK, "Saved four rendered light states")
	check_ruins_routes(room, view)
	quit(1 if failures else 0)


func check_regular_enemy_movement(room: ExplorationRoom, view: Dictionary) -> void:
	var count := 0
	for id: String in PlaceholderArt.enemy_ids():
		if PlaceholderArt.is_boss(id):
			continue
		count += 1
		view["expedition"]["foe_type_id"] = id
		check(room.present(view) == OK, "Presents regular enemy " + id)
		var foe := room._foe
		var frames := foe.sprite_frames
		var rooted := id == "canto1:dust_root"
		var clips := [&"shudder"] if rooted else [&"walk_S", &"walk_E", &"walk_N", &"walk_W"]
		var registered := true
		for clip: StringName in clips:
			if not frames.has_animation(clip) or frames.get_frame_count(clip) != 4 or not frames.get_animation_loop(clip):
				registered = false
				continue
			for index in range(4):
				var texture := frames.get_frame_texture(clip, index)
				registered = registered and texture.get_size() == Vector2(32, 48) and CharacterArt.silhouette(texture).end.y == 46
		check(registered, id + " loops registered 32×48 frames on the idle foot line")
		var spawn := room.player.position + Vector2(42, 0)
		foe.position = spawn
		room._foe_alert = true
		room._update_foe(0.016)
		if rooted:
			check(foe.position == spawn and foe.animation == &"shudder", "Dust Root shudders in place")
			var encounter: Array[String] = []
			room.encounter_requested.connect(func(initiative: String) -> void: encounter.append(initiative), CONNECT_ONE_SHOT)
			foe.position = room.player.position + Vector2(8, 0)
			room._update_foe(0.016)
			check(encounter == ["enemy"], "Approaching Dust Root still starts the encounter")
		else:
			check(foe.position.x < spawn.x and foe.animation == &"walk_W" and foe.is_playing(),
				id + " uses its own walk during an expedition chase")
	check(count == 10, "All ten regular Canto I enemies exercised")

func _check_seeded_rooms(room: ExplorationRoom, fixture: Dictionary) -> void:
	var data := fixture.duplicate(true)
	var generated := CantoDungeonRoom.new()
	var unique := {}
	var connected := true
	var directions := ["north", "east", "south", "west"]
	for style: String in CantoDungeonRoom.SHAPES:
		for sample in 16:
			var exits := []
			for bit in directions.size():
				if sample & (1 << bit):
					exits.append(directions[bit])
			var layout := generated.build("canto1:" + style, sample * 1313 - 3, exits)
			connected = _room_is_connected(layout) and connected
			unique[str(layout["rows"]) + str(layout["pavement"]) + str(layout["phase"])] = true
	check(connected, "Seeded chambers keep every entry, door and floor cell connected")
	check(unique.size() == 16 * CantoDungeonRoom.SHAPES.size(), "288 chamber and tile samples have distinct signatures")
	var samples := {"ruins": 0, "tidecaves": 0}
	var annexes := {"ruins": 0, "tidecaves": 0}
	var replay := true
	for style: String in CantoDungeonRoom.SHAPES:
		var template := "canto1:" + style
		for seed: int in [1, 11, 19, 30, 47, 62, 71, 86, 99, 112, 129, 156]:
			var exits := ["west", "east", "north"] if seed % 2 else ["south", "west"]
			var first := generated.build(template, seed, exits)
			var second := generated.build(template, seed, _reversed_exits(exits))
			replay = replay and first == second and first["geometry_version"] == 2 and _room_is_connected(first)
			var region := "tidecaves" if first["tide"] else "ruins"
			samples[region] += 1
			var annex: Rect2i = first["annex"]
			if annex.has_area():
				annexes[region] += 1
				var center_tile: String = first["rows"][annex.get_center().y][annex.get_center().x]
				replay = replay and center_tile == "."
	check(replay and samples["ruins"] == 108 and samples["tidecaves"] == 108,
		"108 seeds/chunks per region deterministically recover their topology and annexes regardless of exit order")
	check(annexes["ruins"] > 0 and annexes["tidecaves"] > 0,
		"Both regions expose reachable optional spaces: " + str(annexes))
	data["expedition"]["room_template"] = "canto1:tide_gauge"
	data["expedition"]["room_seed"] = 11
	data["exits"] = directions
	check(room.present(data) == OK and is_instance_valid(room._tidal_pool) and not room.tiles.visible,
		"A projected seed builds its chamber in Godot")
	var geometry := room._seeded_spec.duplicate(true)
	var art := room._tidal_pool
	check(room.present(data) == OK and room._seeded_spec == geometry and room._tidal_pool == art,
		"Replaying a projection keeps both geometry and the existing art nodes")
	for id: String in directions:
		var at := room._door_position(id)
		check(room._can_walk(at) and room._can_walk(at + Vector2(CantoDungeonRoom.INWARD[id]) * room.TILE),
			"Seeded " + id + " has a safe inner arrival at real foot size")
	data["expedition"]["room_seed"] = 23
	check(room.present(data) == OK and room._seeded_spec != geometry and not is_instance_valid(art),
		"A different seed changes room geometry and tiles even with the same room ID")
	data["expedition"]["room_seed"] = 1.5
	check(room.present(data) == ERR_INVALID_DATA, "The renderer rejects a non-integer seed")
	data["expedition"]["room_seed"] = 11
	for route: Array in [
		["canto1:tide_channel", "tidecaves_tunnel"],
		["canto1:tide_gauge", "tidecaves_pool"],
		["canto1:tide_chamber", "tidecaves_grotto"],
	]:
		data["expedition"]["room_template"] = route[0]
		check(room.present(data) == OK and room.combat_stage_id([]) == route[1],
			"Seeded " + route[0] + " leads to its own battle scene")


func _room_is_connected(layout: Dictionary) -> bool:
	var rows: Array = layout["rows"]
	var spawn := Vector2i(layout["spawn"][0], layout["spawn"][1])
	var reachable := {spawn: true}
	var pending: Array[Vector2i] = [spawn]
	var bounds := Rect2i(0, 0, rows[0].length(), rows.size())
	var index := 0
	while index < pending.size():
		var at := pending[index]
		index += 1
		for step: Vector2i in CantoDungeonRoom.STEPS:
			var next := at + step
			if bounds.has_point(next) and not reachable.has(next) and rows[next.y][next.x] in [".", "+"]:
				reachable[next] = true
				pending.append(next)
	for id: String in layout["doors"]:
		var door: Array = layout["doors"][id]
		var at := Vector2i(door[0], door[1])
		if not reachable.has(at + CantoDungeonRoom.INWARD[id]):
			return false
	for row: String in rows:
		index -= row.count(".") + row.count("+")
	return index == 0


func _reversed_exits(exits: Array) -> Array:
	var reversed := exits.duplicate()
	reversed.reverse()
	return reversed

func _exits_clear_of_pack(room: ExplorationRoom, exits: Array) -> bool:
	room.camera.force_update_scroll()
	var transform := room.get_canvas_transform()
	var area := room.camera.get_viewport_rect().size - Vector2(ExplorationRoom.LEGACY_PACK_MARGIN, 0)
	var visible := Rect2(Vector2.ZERO, area)
	return exits.all(func(exit: String) -> bool: return visible.has_point(transform * room._door_position(exit)))


func _check_tidal_pool(room: ExplorationRoom, with_knight: Dictionary, args: PackedStringArray) -> void:
	var pool := with_knight.duplicate(true)
	pool["expedition"]["room_template"] = "tidecaves_pool"
	pool["exits"] = ["west", "east", "south", "north"]
	check(room.present(pool) == OK and is_instance_valid(room._tidal_pool) and not room.tiles.visible,
		"Tidecaves pool builds separate terrain and hides its fallback tiles")
	if not is_instance_valid(room._tidal_pool):
		return
	check(_exits_clear_of_pack(room, pool["exits"]), "Tidecaves exits remain visible left of the inventory at close zoom")
	var terrain := room._tidal_pool
	for direction: String in pool["exits"]:
		var cell: Array = room._doors[direction]
		var wall: Vector2i = Vector2i(cell[0], cell[1]) - room.INWARD[direction]
		var at := room._door_position(direction)
		check(terrain.has_node("Socket_%d_%d" % [wall.x, wall.y]) and room._can_walk(at)
			and room._can_walk(at + Vector2(room.INWARD[direction]) * room.TILE),
			"Tidecaves %s follows the projected doorway and leaves a clear path inside" % direction)
	check(not room._can_walk(Vector2(144, 88)), "The central tidal pool stays impassable")
	check(room.present(pool) == OK and room._tidal_pool == terrain and not room.tiles.visible,
		"Tidecaves terrain stays active across updates to the same room")
	pool["exits"] = ["east", "west"]
	check(room.present(pool) == OK and is_instance_valid(room._tidal_pool) and not is_instance_valid(terrain)
		and not room._tidal_pool.has_node("Socket_9_0") and not room._tidal_pool.has_node("Socket_9_10"),
		"Tidecaves rebuilds only the supplied door configuration")
	if args.size() < 4 or DisplayServer.get_name() == "headless":
		return
	room.player.position = Vector2(72, 88)
	var out: String = args[3]
	for legacy in [true, false]:
		room._tidal_pool.visible = not legacy
		room.tiles.visible = legacy
		await process_frame
		await RenderingServer.frame_post_draw
		root.get_texture().get_image().save_png(out.path_join("tidecaves_pool_%s.png" % ("before" if legacy else "after")))


func check_ruins_routes(room: ExplorationRoom, baseline: Dictionary) -> void:
	var cases := [
		["cloister", "ruins_corridor", ["west", "east"]],
		["marker_shrine", "ruins_shrine", ["west", "east"]],
		["ossuary", "boss_ossuary_well", ["west", "east"]],
		["canto1:moonwatch_temple", "boss_moonwatch", ["west", "east"]],
		["prologue_ruin", "prologue_ruin", ["south"]],
		["gate", "prologue_ruin", ["south"]],
	]
	var commands: Array[Dictionary] = []
	room.move_requested.connect(func(command: Dictionary) -> void: commands.append(command))
	var arena := RankedArena.new()
	root.add_child(arena)
	for entry: Array in cases:
		room.reset_room()
		var data := baseline.duplicate(true)
		data["expedition"]["room_template"] = entry[0]
		data["expedition"]["actions"] = ["move"]
		data["exits"] = entry[2]
		var id: String = entry[1]
		var art_path := NodePath(id)
		check(room.present(data) == OK and room.has_node(art_path) and not room.tiles.visible,
			"Approved room plate is selected for " + str(entry[0]))
		if not room.has_node(art_path):
			continue
		var open := true
		var geometry: Dictionary = RuinsArt.MAP_GEOMETRY[id]
		for block: Rect2 in geometry["blocks"]:
			open = open and not room._can_walk(block.get_center())
		open = open and not room._can_walk(Vector2(144, 12))
		check(open, "Room collision blocks props and back wall for " + id)
		var visited := walkable_points(room)
		for direction: String in entry[2]:
			var door: Vector2 = geometry["doors"][direction]
			var interior := door + Vector2(ExplorationRoom.INWARD[direction]) * ExplorationRoom.TILE
			var reachable := false
			for point: Vector2i in visited:
				if Vector2(point).distance_squared_to(door) < 36.0:
					reachable = true
					break
			check(reachable and room._can_walk(interior), "%s reaches %s door and its inward arrival" % [id, direction])
			room.player.position = door
			room._last_door = ""
			room._check_door()
			check(not commands.is_empty() and commands.pop_back() == {"type": "move", "exit_id": direction},
				"%s emits the projected %s exit ID" % [id, direction])
		var stage := room.combat_stage_id([])
		arena.set_ruins_stage(stage)
		var backdrop := arena.get_node_or_null(art_path)
		check(stage == id and backdrop != null and RuinsArt.COMBAT_LAYERS.all(
			func(layer: String) -> bool: return backdrop.has_node(layer)),
			"Room encounter selects its four-layer arena " + id)
	check(RuinsArt.combat_id("hall", [{"side": "enemy", "id": "foe_canto1:root_mother"}]) == "boss_ossuary_well"
		and RuinsArt.combat_id("hall", [{"side": "enemy", "id": "canto1:moonwatch_beast"}]) == "boss_moonwatch",
		"Canonical boss IDs take precedence over the room template")
	var modular := baseline.duplicate(true)
	modular["expedition"]["room_template"] = "cloister"
	modular["exits"] = ["north", "east"]
	check(room.present(modular) == OK and room.tiles.visible, "Unpainted exit arrangement uses the approved Ruins TileMap")
	check(room.tiles.get_cell_atlas_coords(Vector2i(9, 0)) == RuinsArt.tile_coords(11)
		and room.tiles.get_cell_atlas_coords(Vector2i(17, 5)) == RuinsArt.tile_coords(11)
		and room.tiles.get_cell_atlas_coords(Vector2i(16, 5)) != RuinsArt.tile_coords(11)
		and room.tiles.get_cell_alternative_tile(Vector2i(17, 5)) == RuinsArt.door_transform("east"),
		"Modular doors are aligned to the outer walls and leave walkable thresholds inside")
	var atlas := room.tiles.tile_set.get_source(0) as TileSetAtlasSource
	var tile_image := atlas.texture.get_image()
	var seamless := atlas.get_tiles_count() == 20 and atlas.texture_region_size == Vector2i(16, 16)
	for first in range(6):
		for second in range(6):
			for edge_pixel in range(16):
				seamless = seamless and tile_image.get_pixel(first * 16 + 15, edge_pixel) == tile_image.get_pixel(second * 16, edge_pixel)
				seamless = seamless and tile_image.get_pixel(first * 16 + edge_pixel, 15) == tile_image.get_pixel(second * 16 + edge_pixel, 0)
	check(seamless, "All 36 floor tile pairings meet exactly on both axes in the rendered atlas")
	arena.queue_free()


func _check_descent_gate(room: ExplorationRoom, hud: ExplorationHud, baseline: Dictionary) -> void:
	var dust_id := DescentGateArt.DUST_VEIN_PREFIX + "1"
	for entry: Array in [
		["canto1:ossuary.a1", ["east"]],
		["canto1:ossuary.p1", ["west"]],
		["canto1:ossuary.p2", ["west", "east"]],
		["canto1:ossuary.p3", ["west"]],
		["canto1:ossuary.p5", ["west"]],
	]:
		room.reset_room()
		var data := baseline.duplicate(true)
		data["expedition"]["room_template"] = entry[0]
		data["expedition"]["chart_mode"] = "sketch"
		data["expedition"]["actions"] = ["move"]
		data["exits"] = entry[1]
		if entry[0] == "canto1:ossuary.p3":
			data["expedition"]["dust_veins"] = [{"id": dust_id, "strikes": 0}]
			data["expedition"]["dust_budget"] = 10.0
			data["expedition"]["dust_carried"] = 0.0
		check(room.present(data) == OK and room._geometry.has("art") and not room.tiles.visible,
			"Descent Gate V3 shows the approved plate for " + str(entry[0]))
		if not room._geometry.has("art"):
			continue
		var reachable := walkable_points(room)
		for exit: String in entry[1]:
			var threshold := room._door_position(exit)
			var nodes := reachable.keys()
			check(room._can_walk(threshold) and room._can_walk(room._geometry["arrival"][exit])
				and nodes.any(func(point: Vector2i) -> bool: return Vector2(point).distance_to(threshold) < 6.0),
				"Descent Gate V3 reaches the %s door in %s" % [exit, entry[0]])
		if data["expedition"].has("dust_veins"):
			var vein: Vector2 = room._mineral_sites.get(dust_id, Vector2.INF)
			check(reachable.keys().any(func(point: Vector2i) -> bool: return Vector2(point).distance_to(vein) < 24.0),
				"Hang Rễ Bụi vein is reachable from the room spawn")
			var at: Vector2 = reachable.keys().reduce(func(closest: Vector2, point: Vector2i) -> Vector2:
				return Vector2(point) if Vector2(point).distance_to(vein) < closest.distance_to(vein) else closest,
				room.player.position)
			room.player.position = at
			room._update_mineral_proximity()
			check(room._mineral_in_reach.get("strikes") == 0, "The active vein projects mining progress")
			var requests: Array[Dictionary] = []
			var record := func(action: Dictionary) -> void: requests.append(action)
			hud.action_requested.connect(record)
			hud.present(data)
			hud.set_mineral_in_reach(room._mineral_in_reach)
			var press := InputEventKey.new()
			press.physical_keycode = KEY_E
			press.pressed = true
			hud.handle_walk_input(press)
			press.echo = true
			hud.handle_walk_input(press)
			check(requests == [{"type": "mine", "deposit_id": dust_id}],
				"Only a new E press strikes the Luna Dust vein")
			var glow := room.lantern.energy
			var fuel_before := room._light_level
			room.play_dust_strike(dust_id, int(data["light"]) - 2)
			check(room._mining_fx.visible, "A confirmed strike raises the pick")
			while room._mining_fx.visible:
				await process_frame
			if room._light_fade.is_running():
				await room._light_fade.finished
			check(not room._mining_fx.visible and room.sprite.rotation == 0.0
				and is_equal_approx(room._light_level, fuel_before - 2) and room.lantern.energy < glow,
				"One strike finishes, restores the pose and fades the light")
			var flame: float = (room._carried_lantern.material as ShaderMaterial).get_shader_parameter("flame")
			room._set_lantern_level(fuel_before, true)
			await room._light_fade.finished
			check(room.lantern.energy > glow - 0.001
				and (room._carried_lantern.material as ShaderMaterial).get_shader_parameter("flame") > flame,
				"Refilling restores the glass flame and the glow")
			data["expedition"]["dust_veins"][0]["strikes"] = 4
			check(room.present(data) == OK and room._mineral_markers.get_child(0).animation == &"chipped"
				and room._mineral_sites[dust_id] == vein, "The fourth strike chips the same vein in place")
			var landed := true
			for direction: String in CharacterArt.MAP_DIRECTIONS:
				var angle := CharacterArt.MAP_DIRECTIONS.find(direction) * PI / 4.0
				var target := room.player.global_position + Vector2.from_angle(angle) * 20 - Vector2(0, 8)
				var hits := []
				var fx := room._mining_fx
				var contact := func() -> void: hits.append(fx._pick.to_global(fx.TOOTH))
				await fx.swing(room.sprite, target, contact, room._place_player_lantern, false)
				landed = landed and hits.size() == 1 and target.distance_to(hits[0]) < 0.1 \
					and room.sprite.position == Vector2.ZERO and room.sprite.rotation == 0.0 and not fx.visible
			check(landed, "All eight swing directions place one tooth on the seam and restore the foot pivot")
			data["expedition"]["dust_veins"][0]["strikes"] = 8
			check(room.present(data) == OK and room._mineral_in_reach.get("strikes") == 8
				and room._mineral_markers.get_child(0).animation == &"mined", "The spent vein uses the broken sprite")
			hud.set_mineral_in_reach(room._mineral_in_reach)
			press.echo = false
			hud.handle_walk_input(press)
			check(requests.size() == 1, "E cannot collect a Luna Dust vein twice")
			hud.set_mineral_in_reach({})
			hud.action_requested.disconnect(record)


func walkable_points(room: ExplorationRoom) -> Dictionary:
	var start := Vector2i(room.player.position)
	var cells: Array[Vector2i] = [start]
	var seen := {start: true}
	var cursor := 0
	while cursor < cells.size():
		var position := cells[cursor]
		cursor += 1
		for direction: Vector2i in [Vector2i.LEFT, Vector2i.RIGHT, Vector2i.UP, Vector2i.DOWN]:
			var next := position + direction * 4
			if not seen.has(next) and room._can_walk(Vector2(next)):
				seen[next] = true
				cells.append(next)
	return seen


func check(passed: bool, description: String) -> void:
	print("PASS " if passed else "FAIL ", description)
	if not passed:
		failures += 1
