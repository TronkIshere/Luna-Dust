extends SceneTree
## Render representative Phase 6.5 resources through the game at its 640×360 world size.


func _initialize() -> void:
	_capture.call_deferred()


func _capture() -> void:
	var args := OS.get_cmdline_user_args()
	if args.size() != 1 or DisplayServer.get_name() == "headless":
		push_error("Provide an output directory and use a rendering driver.")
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


func _save(viewport: Viewport, filename: String) -> Error:
	return viewport.get_texture().get_image().save_png(filename)
