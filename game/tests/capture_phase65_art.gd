extends SceneTree
## Render representative Phase 6.5 resources through the game at its 640×360 world size.


func _initialize() -> void:
	_capture.call_deferred()


func _capture() -> void:
	var args := OS.get_cmdline_user_args()
	if args.is_empty() or args.size() > 2 or DisplayServer.get_name() == "headless":
		push_error("Provide an output directory and optionally the wire fixtures. Use a rendering driver.")
		quit(1)
		return
	var output := args[0]
	DirAccess.make_dir_recursive_absolute(output)
	var viewport := SubViewport.new()
	viewport.size = Vector2i(640, 360)
	viewport.render_target_update_mode = SubViewport.UPDATE_ALWAYS
	root.add_child(viewport)
	var pairs := {
		"ruins_hall": ["repeater", 1], "boss_ossuary_well": ["root_mother", 2],
		"boss_moonwatch": ["moonwatch_beast", 2],
		"ruins_corridor": ["dust_root", 1], "ruins_shrine": ["lamp_keeper", 1],
		"prologue_ruin": ["ossuary_hound", 1],
		"tidecaves_tunnel": ["tide_eye", 1], "tidecaves_pool": ["maddened_merfolk", 1],
		"tidecaves_grotto": ["tide_caller", 1], "boss_tide_matriarch": ["tide_eye_matriarch", 2],
		"boss_tidewarden_grotto": ["tidewarden", 2],
	}
	for id: String in pairs:
		var arena := RankedArena.new()
		viewport.add_child(arena)
		arena.set_ruins_stage(id)
		arena.set_lighting(86, 1.0)
		var party := {"id": "knight_1", "side": "party", "rank": 1, "rank_size": 1, "hp": 15, "max_hp": 18}
		var foe := {"id": "canto1:" + pairs[id][0], "side": "enemy", "rank": 1,
			"rank_size": pairs[id][1], "hp": 17, "max_hp": 20}
		if arena.present({"combatants": [party, foe], "intents": []}) != OK:
			quit(2)
			return
		await RenderingServer.frame_post_draw
		if _save(viewport, output.path_join(id + ".png")) != OK:
			quit(3)
			return
		viewport.remove_child(arena)
		arena.queue_free()

	var lighting_arena := RankedArena.new()
	viewport.add_child(lighting_arena)
	lighting_arena.set_ruins_stage("tidecaves_grotto")
	var adventurers := [{"id": "knight_1", "side": "party", "rank": 1, "rank_size": 1, "hp": 15, "max_hp": 18},
		{"id": "awakened_2", "side": "party", "rank": 2, "rank_size": 1, "hp": 12, "max_hp": 18},
		{"id": "canto1:lamp_keeper", "side": "enemy", "rank": 1, "rank_size": 1, "hp": 17, "max_hp": 20}]
	if lighting_arena.present({"combatants": adventurers, "intents": []}) != OK:
		quit(2)
		return
	for band: int in [86, 65, 40, 14]:
		lighting_arena.set_lighting(band, 1.0)
		await RenderingServer.frame_post_draw
		if _save(viewport, output.path_join("lighting-%02d.png" % band)) != OK:
			quit(3)
			return
	viewport.remove_child(lighting_arena)
	lighting_arena.queue_free()
	var scale_arena := RankedArena.new()
	viewport.add_child(scale_arena)
	scale_arena.set_ruins_stage("tidecaves_pool")
	scale_arena.set_lighting(86, 1.0)
	for id: String in ["tide_eye", "tidewarden"]:
		var party := {"id": "knight_1", "side": "party", "rank": 1, "rank_size": 1, "hp": 15, "max_hp": 18}
		var foe := {"id": id, "type_id": "canto1:" + id, "side": "enemy", "rank": 1,
			"rank_size": 2 if id == "tidewarden" else 1, "hp": 17, "max_hp": 20}
		if scale_arena.present({"combatants": [party, foe], "intents": []}) != OK:
			quit(2)
			return
		await RenderingServer.frame_post_draw
		if _save(viewport, output.path_join("scale-combat-" + id + ".png")) != OK:
			quit(3)
			return
	for id: String in PhaseArt.table("enemies"):
		if PlaceholderArt.is_boss("canto1:" + id):
			continue
		scale_arena.set_ruins_stage("ruins_hall" if id in ["repeater", "dust_root", "lamp_keeper", "crystal_sentinel", "ossuary_hound"]
			else "tidecaves_pool")
		var party := {"id": "knight_1", "side": "party", "rank": 1, "rank_size": 1, "hp": 15, "max_hp": 18}
		var foe := {"id": id, "type_id": "canto1:" + id, "side": "enemy", "rank": 1, "rank_size": 1, "hp": 17, "max_hp": 20}
		if scale_arena.present({"combatants": [party, foe], "intents": []}) != OK:
			quit(2)
			return
		await RenderingServer.frame_post_draw
		if _save(viewport, output.path_join("enemy-combat-" + id + ".png")) != OK:
			quit(3)
			return
	viewport.remove_child(scale_arena)
	scale_arena.queue_free()

	for zone: String in ["z0_cliff_outcrop", "z2_hill_road", "z3_hill_foot", "z4_poor_quarter", "z5_guild_hall"]:
		var map := CantoMap.new()
		map.zone = zone
		viewport.add_child(map)
		var world := map.world_size()
		var factor := minf(640.0 / world.x, 360.0 / world.y)
		map.scale = Vector2.ONE * factor
		map.position = (Vector2(640, 360) - world * factor) / 2.0
		await RenderingServer.frame_post_draw
		if _save(viewport, output.path_join(zone + ".png")) != OK:
			quit(4)
			return
		viewport.remove_child(map)
		map.queue_free()
	if args.size() == 2 and not await _rooms(viewport, output, args[1]):
		quit(4)
		return

	var loader := LoadingScreen.new()
	loader.region = "tidecaves"
	root.size = Vector2i(640, 360)
	root.add_child(loader)
	for level: float in [0., 0.25, 0.5, 1.0]:
		loader._show(level)
		await RenderingServer.frame_post_draw
		if _save(root, output.path_join("vial-%02d.png" % roundi(level * 100))) != OK:
			quit(5)
			return
	print("Captured 11 arenas, four arena light bands, five authored zones and four loader levels.")
	quit()


func _rooms(viewport: SubViewport, output: String, fixture_path: String) -> bool:
	var records: Variant = JSON.parse_string(FileAccess.get_file_as_string(fixture_path))
	if not records is Array:
		return false
	var projection := {}
	for record: Dictionary in records:
		if record["name"] == "public expedition projection with sixteen pack slots":
			projection = record["value"]["view"].duplicate(true)
			break
	if projection.is_empty():
		return false
	var room := (load("res://scenes/exploration_room.tscn") as PackedScene).instantiate() as ExplorationRoom
	viewport.add_child(room)
	room.set_physics_process(false)
	var rooms := {
		"ruins_a": ["hall", ["west", "east"]],
		"ruins_b": ["cloister", ["west", "east"]],
		"ruins_c": ["marker_shrine", ["west", "east"]],
		"tidecaves_a": ["tidecaves_tunnel", ["west", "east"]],
		"tidecaves_b": ["tidecaves_pool", ["west", "east"]],
		"tidecaves_c": ["tidecaves_grotto", ["west", "east"]],
		"sanctuary_c": ["sanctuary_hall", ["west", "north", "east"]],
	}
	for name: String in rooms:
		room.reset_room()
		projection["expedition"]["party"][0]["id"] = "knight_1"
		projection["expedition"]["room_template"] = rooms[name][0]
		projection["expedition"]["actions"] = ["move"]
		projection["exits"] = rooms[name][1]
		if room.present(projection) != OK:
			return false
		await RenderingServer.frame_post_draw
		if _save(viewport, output.path_join("room-" + name + ".png")) != OK:
			return false
	var encounters := {
		"scale-map-tide_eye": ["tidecaves_pool", "tide_eye"],
		"scale-map-tidewarden": ["tidecaves_pool", "tidewarden"],
		"boss-map-root_mother": ["boss_ossuary_well", "root_mother"],
		"boss-map-moonwatch_beast": ["boss_moonwatch", "moonwatch_beast"],
		"boss-map-tide_eye_matriarch": ["boss_tide_matriarch", "tide_eye_matriarch"],
		"boss-map-tidewarden": ["boss_tidewarden_grotto", "tidewarden"],
	}
	for id: String in PhaseArt.table("enemies"):
		if not encounters.has("boss-map-" + id):
			encounters["enemy-map-" + id] = ["tidecaves_pool", id]
	for filename: String in encounters:
		room.reset_room()
		projection["expedition"]["room_template"] = encounters[filename][0]
		projection["expedition"]["feature"] = "encounter"
		projection["expedition"]["foe_type_id"] = "canto1:" + encounters[filename][1]
		projection["expedition"]["actions"] = ["approach"]
		projection["exits"] = ["west", "east"]
		if room.present(projection) != OK:
			return false
		await RenderingServer.frame_post_draw
		if _save(viewport, output.path_join(filename + ".png")) != OK:
			return false
		if not filename.begins_with("boss-map-"):
			continue
		var foe := room._foe
		for direction in ["S", "E", "N", "W"]:
			var clip := StringName("walk_" + direction)
			if not foe.sprite_frames.has_animation(clip):
				return false
			foe.play(clip)
			foe.pause()
			for frame in range(foe.sprite_frames.get_frame_count(clip)):
				foe.set_frame_and_progress(frame, 0.0)
				await RenderingServer.frame_post_draw
				var path := "%s-%s-%d.png" % [filename, direction, frame]
				if _save(viewport, output.path_join(path)) != OK:
					return false
	viewport.remove_child(room)
	room.queue_free()
	return true


func _save(viewport: Viewport, filename: String) -> Error:
	return viewport.get_texture().get_image().save_png(filename)
