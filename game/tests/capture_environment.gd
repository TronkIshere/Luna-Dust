extends SceneTree
## Every live combat stage under dynamic light, the full tone gallery and every prop in its 3 states.
##   godot --path game --script res://tests/capture_environment.gd -- <existing output directory>

func _initialize() -> void:
	_run.call_deferred()


func _run() -> void:
	var arguments := OS.get_cmdline_user_args()
	if arguments.size() != 1 or not DirAccess.dir_exists_absolute(arguments[0]):
		push_error("Pass one existing output directory after --.")
		quit(1)
		return
	var out: String = arguments[0]
	for id: String in BackdropStage.IDS:
		var arena_view := _viewport(Vector2i(640, 261))
		var arena := RankedArena.new()
		arena_view.add_child(arena)
		GameSettings.set_value("flicker_reduction", true, false)
		arena.set_ruins_stage(id)
		var enemy: String = {
			"boss_ossuary_well": "root_mother", "boss_moonwatch": "moonwatch_beast",
			"boss_tide_matriarch": "tide_eye_matriarch", "boss_tidewarden_grotto": "tidewarden",
		}.get(id, "maddened_merfolk" if SceneLighting.region(id) == "tidecaves" else "repeater")
		var battle := {
			"intents": [], "active_actor_id": "knight_1",
			"combatants": [_fighter("knight_1", "knight", "party"), _fighter(enemy, "canto1:" + enemy, "enemy")],
		}
		if arena.present(battle) != OK:
			push_error("Could not present arena " + id)
			quit(1)
			return
		arena.set_lighting(60, 1.0)
		await _save(arena_view, out.path_join(id + ".png"))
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
	for file: String in DirAccess.get_files_at("res://assets/art/environment/props"):
		if not file.ends_with(".png"):
			continue
		var sheet: Texture2D = load("res://assets/art/environment/props/" + file)
		if x + sheet.get_width() > 1276:
			x = 4
			y += row_h + 6
			row_h = 0
		var sprite := Sprite2D.new()
		sprite.centered = false
		sprite.texture = sheet
		sprite.position = Vector2(x, y)
		view.add_child(sprite)
		x += sheet.get_width() + 8
		row_h = maxi(row_h, sheet.get_height())
	await _save(view, out.path_join("props.png"))
	quit(0)


func _fighter(id: String, type: String, side: String) -> Dictionary:
	return {
		"id": id, "type_id": type, "side": side, "rank": 1, "rank_size": 1, "hp": 22, "max_hp": 25,
		"stress": 0, "last_breath": false, "dead": false, "statuses": [],
	}


func _viewport(size: Vector2i) -> SubViewport:
	var view := SubViewport.new()
	view.size = size
	view.render_target_update_mode = SubViewport.UPDATE_ALWAYS
	view.canvas_item_default_texture_filter = Viewport.DEFAULT_CANVAS_ITEM_TEXTURE_FILTER_NEAREST
	var back := ColorRect.new()
	back.color = Color("#2E3A30")
	back.z_index = -2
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
