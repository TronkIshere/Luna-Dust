extends SceneTree
## #107 captures (renderer): every backdrop in its 4 light tones, and every prop in its 3 states.
##   godot --path game --script res://tests/capture_environment.gd -- <existing output directory>

func _initialize() -> void:
	_run.call_deferred()


func _run() -> void:
	var out: String = OS.get_cmdline_user_args()[0]
	# backdrops: 11 rows x 4 tones, each at half size
	var view := _viewport(Vector2i(4 * 324, 11 * 140 + 16))
	var tones := ["bright", "dim", "dark", "pitch"]
	for row in BackdropStage.IDS.size():
		for col in 4:
			var stage := BackdropStage.new()
			stage.scale = Vector2(0.5, 0.5)
			stage.position = Vector2(col * 324, 16 + row * 140)
			view.add_child(stage)
			stage.show_backdrop(BackdropStage.IDS[row])
			stage.set_tone(tones[col])
	await _save(view, out.path_join("backdrop_tones.png"))
	# props: all states, flowed left to right
	view = _viewport(Vector2i(1280, 1100))
	var x := 4
	var y := 4
	var row_h := 0
	for name: String in PhaseArt.table("prop_cells"):
		var first := PlaceholderArt.prop_texture(name, "intact")
		if first == null:
			continue
		if x + first.get_width() * 3 > 1276:
			x = 4
			y += row_h + 6
			row_h = 0
		for state: String in PlaceholderArt.PROP_STATES:
			var sprite := Sprite2D.new()
			sprite.centered = false
			sprite.texture = PlaceholderArt.prop_texture(name, state)
			sprite.position = Vector2(x, y)
			view.add_child(sprite)
			x += first.get_width()
		x += 8
		row_h = maxi(row_h, first.get_height())
	await _save(view, out.path_join("props.png"))
	quit(0)


func _viewport(size: Vector2i) -> SubViewport:
	var view := SubViewport.new()
	view.size = size
	view.render_target_update_mode = SubViewport.UPDATE_ALWAYS
	view.canvas_item_default_texture_filter = Viewport.DEFAULT_CANVAS_ITEM_TEXTURE_FILTER_NEAREST
	var back := ColorRect.new()
	back.color = Color("#2E3A30")
	back.size = Vector2(size)
	view.add_child(back)
	root.add_child(view)
	return view


func _save(view: SubViewport, path: String) -> void:
	for i in 3:
		await process_frame
	await RenderingServer.frame_post_draw
	view.get_texture().get_image().save_png(path)
	view.queue_free()
