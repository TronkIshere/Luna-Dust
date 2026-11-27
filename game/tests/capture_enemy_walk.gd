extends SceneTree
## Magnify the runtime sprite size for visual review on the Ruins tile kit.

const DIRECTIONS := {&"walk_S": "South", &"walk_E": "East", &"walk_N": "North", &"walk_W": "West"}
const FPS := 16.0
const SAMPLES := 24


func _initialize() -> void:
	_capture.call_deferred()


func _capture() -> void:
	var args := OS.get_cmdline_user_args()
	if args.size() != 1 or not DirAccess.dir_exists_absolute(args[0]) or DisplayServer.get_name() == "headless":
		push_error("Pass an existing output directory and use a renderer.")
		quit(1)
		return
	root.content_scale_size = Vector2i(640, 360)
	root.size = Vector2i(640, 360)
	var floor := TileMapLayer.new()
	floor.tile_set = RuinsArt.tile_set(32)
	floor.texture_filter = CanvasItem.TEXTURE_FILTER_NEAREST
	root.add_child(floor)
	for y in range(12):
		for x in range(20):
			floor.set_cell(Vector2i(x, y), 0, RuinsArt.tile_coords((x * 13 + y * 7) % 6))
	var ambient := CanvasModulate.new()
	ambient.color = SceneLighting.ambient(Color(0.88, 0.89, 0.90), "ruins", 1.0)
	root.add_child(ambient)
	var title := _label(Vector2(0, 17), 640, 18, "")
	var actors: Array[AnimatedSprite2D] = []
	for id: String in PlaceholderArt.enemy_ids():
		if PlaceholderArt.is_boss(id):
			continue
		var index := actors.size()
		var actor := AnimatedSprite2D.new()
		actor.sprite_frames = PlaceholderArt.enemy_frames(id, false)
		var foot := Vector2(64 + posmod(index, 5) * 128, 132 + floori(index / 5.0) * 126)
		actor.position = foot
		CharacterArt.place_sprite(actor, actor.sprite_frames.get_frame_texture(&"idle", 0), CharacterArt.map_extent(), 0)
		actor.scale *= 2.0
		root.add_child(actor)
		SceneLighting.actor_shadow(actor, actor.sprite_frames.get_frame_texture(&"idle", 0))
		actors.append(actor)
		var name := id.trim_prefix("canto1:").replace("_", " ").capitalize()
		_label(foot + Vector2(-64, 15), 128, 11, name)
	var frame_number := 0
	for animation: StringName in DIRECTIONS:
		title.text = "Canto I  ·  " + DIRECTIONS[animation] + "  ·  2×"
		for sample in range(SAMPLES):
			for actor: AnimatedSprite2D in actors:
				var frames := actor.sprite_frames
				var clip := &"shudder" if frames.has_animation(&"shudder") else animation
				actor.animation = clip
				var elapsed := fposmod(sample / FPS * frames.get_animation_speed(clip), 4.0)
				for index in range(4):
					var duration := frames.get_frame_duration(clip, index)
					if elapsed < duration:
						actor.frame = index
						break
					elapsed -= duration
			await process_frame
			await RenderingServer.frame_post_draw
			var path: String = args[0].path_join("walk-%03d.png" % frame_number)
			if root.get_texture().get_image().save_png(path) != OK:
				push_error("Cannot save " + path)
				quit(1)
				return
			frame_number += 1
	print("CAPTURE ", actors.size(), " runtime sprites across ", frame_number, " rendered frames")
	quit()


func _label(at: Vector2, width: int, font_size: int, text: String) -> Label:
	var label := Label.new()
	label.position = at
	label.size.x = width
	label.text = text
	label.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	label.add_theme_font_size_override("font_size", font_size)
	label.add_theme_color_override("font_color", Color("#deceb1"))
	label.add_theme_color_override("font_outline_color", Color("#161618"))
	label.add_theme_constant_override("outline_size", 4)
	root.add_child(label)
	return label
