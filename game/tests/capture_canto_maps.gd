extends SceneTree
## #106 walkthrough captures (renderer): each prologue and Sanctuary zone at 1:1, with its anchors (yellow), trigger
## areas (blue) and exits (green open, red gated at the start) marked for review. Markers are review-only, not game UI.
##   godot --path game --script res://tests/capture_canto_maps.gd -- <existing output directory>

const LANDMARKS := {"z0_cliff_outcrop": "east", "z1a_ruin_court": "embers",
	"z1b_fallen_shrine": "armour_shard", "z1c_collapsed_corridor": "passage_gate", "z2_hill_road": "carved_stone",
	"z3_hill_foot": "dust_merchant", "z4_poor_quarter": "square", "z5_guild_hall": "fireplace"}

const ZONES := ["z0_cliff_outcrop", "z1a_ruin_court", "z1b_fallen_shrine", "z1c_collapsed_corridor", "z2_hill_road",
	"z3_hill_foot", "z4_poor_quarter", "z5_guild_hall"]


func _initialize() -> void:
	_run.call_deferred()


func _run() -> void:
	var args := OS.get_cmdline_user_args()
	if args.is_empty() or not DirAccess.dir_exists_absolute(args[0]) or DisplayServer.get_name() == "headless":
		push_error("Provide an existing capture directory and a rendering driver.")
		quit(1)
		return
	var out: String = args[0]
	var gameplay := "--gameplay" in args
	var legend: Variant = CantoMap.pack_file("maps/legend.json")
	var studies := {}
	if "--alternatives" in args:
		studies = JSON.parse_string(FileAccess.get_file_as_string("res://tests/previews/canto_layout_studies.json"))
	for zone: String in ZONES:
		var data: Dictionary = CantoMap.pack_file("maps/%s.json" % zone)
		if studies.has(zone):
			data.erase("art")
			data.erase("terrain_profile")
			await _capture(data, legend, gameplay, out, zone + "_selected")
			for variant: String in studies[zone]:
				var candidate := data.duplicate()
				candidate["rows"] = studies[zone][variant]
				await _capture(candidate, legend, gameplay, out, zone + "_" + variant)
		else:
			await _capture(data, legend, gameplay, out, zone)
			if gameplay and "--landmarks" in args:
				await _capture(data, legend, gameplay, out, zone + "_landmark", LANDMARKS[zone])
	quit(0)


func _capture(data: Dictionary, legend: Dictionary, gameplay: bool, out: String, zone: String, focus := "") -> void:
	var map := CantoMap.new()
	if map.build(data, legend) != OK:
		push_error("Cannot build " + zone)
		map.free()
		quit(1)
		return
	var view := SubViewport.new()
	view.size = Vector2i(640, 360) if gameplay else Vector2i(map.world_size())
	view.render_target_update_mode = SubViewport.UPDATE_ALWAYS
	view.canvas_item_default_texture_filter = Viewport.DEFAULT_CANVAS_ITEM_TEXTURE_FILTER_NEAREST
	root.add_child(view)
	view.add_child(map)
	if gameplay:
		var avatar := Sprite2D.new()
		var frames := CharacterArt.frames("awakened", false)
		avatar.texture = frames.get_frame_texture(&"walk_S", 0)
		var at := map.arrival_position()
		if focus == "east":
			at = Vector2(815, 207)
		elif not focus.is_empty():
			at = map.anchor_position(focus)
		if map.data["zone"] == "Z5":
			map.apply_flags({"FLAG_FIRE_LIT": true})
		avatar.position = at
		avatar.z_index = 0 if map.y_sort_enabled else 2
		CharacterArt.place_sprite(avatar, avatar.texture, CharacterArt.map_extent(), 0.0)
		map.add_child(avatar)
		var extent := map.world_size()
		var half := Vector2(view.size) / 2.0
		var camera := Camera2D.new()
		camera.position = Vector2(
			clampf(at.x, half.x, extent.x - half.x) if extent.x >= view.size.x else extent.x / 2.0,
			clampf(at.y, half.y, extent.y - half.y) if extent.y >= view.size.y else extent.y / 2.0,
		).round()
		view.add_child(camera)
	else:
		for raw: Array in map.data.get("collision", []):
			_box(map, Rect2(raw[0], raw[1], raw[2], raw[3]), Color(0.94, 0.48, 0.12, 0.48), "")
		for name: String in map.data.get("areas", {}):
			var r: Array = map.data["areas"][name]
			_box(map, Rect2(Vector2(r[0], r[1]) * Vector2(map.tile), Vector2(r[2], r[3]) * Vector2(map.tile)), Color(0.3, 0.6, 1, 0.18), name)
		for name: String in map.data["exits"]:
			var at := map.center(Vector2i(map.data["exits"][name]["cell"][0], map.data["exits"][name]["cell"][1]))
			var tint := Color(0.3, 1, 0.4, 0.6) if map.exit_open(name, {}) else Color(1, 0.3, 0.3, 0.6)
			_box(map, Rect2(at - Vector2(map.tile) / 2.0, Vector2(map.tile)), tint, name)
		for name: String in map.data["anchors"]:
			_box(map, Rect2(map.anchor_position(name) - Vector2(5, 5), Vector2(10, 10)), Color(1, 0.85, 0.2, 0.9), name)
	for i in 3:
		await process_frame
	await RenderingServer.frame_post_draw
	var name := "play_%s.png" % zone if gameplay else "P6_LD01_%s.png" % zone
	if view.get_texture().get_image().save_png(out.path_join(name)) != OK:
		push_error("Could not save " + name)
		quit(1)
		return
	view.queue_free()

func _box(map: CantoMap, rect: Rect2, color: Color, label: String) -> void:
	var box := ColorRect.new()
	box.color = color
	box.position = rect.position
	box.size = rect.size
	map.add_child(box)
	var text := Label.new()
	text.text = label
	text.position = rect.position + Vector2(rect.size.x if rect.size.x < 16 else 2, 0)
	text.add_theme_font_size_override("font_size", 10)
	text.add_theme_color_override("font_outline_color", Color.BLACK)
	text.add_theme_constant_override("outline_size", 3)
	map.add_child(text)
