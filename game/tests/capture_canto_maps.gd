extends SceneTree
## #106 walkthrough captures (renderer): each prologue and Sanctuary zone at 1:1, with its anchors (yellow), trigger
## areas (blue) and exits (green open, red gated at the start) marked for review. Markers are review-only, not game UI.
##   godot --path game --script res://tests/capture_canto_maps.gd -- <existing output directory>

const ZONES := ["z0_cliff_outcrop", "z1a_ruin_court", "z1b_fallen_shrine", "z1c_collapsed_corridor", "z2_hill_road",
	"z3_hill_foot", "z4_poor_quarter", "z5_guild_hall"]


func _initialize() -> void:
	_run.call_deferred()


func _run() -> void:
	var out: String = OS.get_cmdline_user_args()[0]
	var legend: Variant = CantoMap.pack_file("maps/legend.json")
	for zone: String in ZONES:
		var map := CantoMap.new()
		map.build(CantoMap.pack_file("maps/%s.json" % zone), legend)
		var view := SubViewport.new()
		view.size = Vector2i(map.world_size())
		view.render_target_update_mode = SubViewport.UPDATE_ALWAYS
		view.canvas_item_default_texture_filter = Viewport.DEFAULT_CANVAS_ITEM_TEXTURE_FILTER_NEAREST
		root.add_child(view)
		view.add_child(map)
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
		view.get_texture().get_image().save_png(out.path_join("P6_LD01_%s.png" % zone))
		view.queue_free()
	quit(0)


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
