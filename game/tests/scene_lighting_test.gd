extends SceneTree

const ROOM := preload("res://scenes/exploration_room.tscn")
const STRESS_UI := preload("res://scenes/ui/stress_presentation.tscn")
const LEVELS := {"bright": 90, "dim": 60, "dark": 40, "pitch": 10}
var failures := 0


func _initialize() -> void:
	_run.call_deferred()


func _run() -> void:
	var args := OS.get_cmdline_user_args()
	if args.is_empty():
		push_error("Pass the v2 presentation fixture and optionally a capture directory")
		quit(1)
		return
	var output: String = args[1] if args.size() > 1 else ""
	var cases: Array = JSON.parse_string(FileAccess.get_file_as_string(args[0]))
	var fixture: Dictionary = {}
	for row: Dictionary in cases:
		if row["name"] == "public expedition projection with sixteen pack slots":
			fixture = row["value"]["view"].duplicate(true)
	if fixture.is_empty():
		push_error("The expedition projection is missing")
		quit(1)
		return
	root.content_scale_size = Vector2i(640, 360)
	root.size = Vector2i(640, 360)
	GameSettings.set_value("flicker_reduction", true, false)
	var room := ROOM.instantiate() as ExplorationRoom
	root.add_child(room)
	room.set_physics_process(false)
	fixture["expedition"]["room_template"] = "hall"
	fixture["expedition"]["party"][0]["id"] = "knight_1"
	fixture["exits"] = ["west", "east"]
	var tone := 1.0
	for band: String in LEVELS:
		fixture["expedition"]["light_band"] = band
		fixture["light"] = LEVELS[band]
		var before := fixture.duplicate(true)
		_check(room.present(fixture) == OK and fixture == before, "Exploration consumes " + band + " without changing the projection")
		var value := room.ambient.color.get_luminance()
		_check(value < tone, "Exploration %s ambient luminance %.4f" % [band, value])
		tone = value
		if not output.is_empty():
			await _save(output.path_join("map-" + band + ".png"))
	_check(room.lantern.shadow_enabled and room._occluders.get_child_count() > 0
		and room.sprite.has_node("GroundCaster"), "Exploration walls or props and Knight cast shadows")
	var room_lights := _energies(room)
	room._update_light()
	_check(room_lights == _energies(room), "Reduced flicker leaves the exploration lights steady")
	SceneLighting.enabled = false
	room._update_light()
	_check(not room.lantern.enabled and not room._crystal.enabled and room.ambient.color == Color.WHITE,
		"Exploration lights can be bypassed for the authority replay fixture")
	SceneLighting.enabled = true
	room.set_map_character("awakened")
	_check(not room.sprite.get_node("GroundCaster").visible, "Awakened map sprite stays shadowless")
	room.queue_free()
	await process_frame

	var arena := RankedArena.new()
	root.add_child(arena)
	arena.set_ruins_stage("boss_tide_matriarch")
	var view := {"type": "combat", "frame": "fractured", "intents": [], "active_actor_id": "knight_1", "combatants": [
		_fighter("knight_1", "party", 1), _fighter("awakened_2", "party", 2),
		_fighter("canto1:tide_eye", "enemy", 1), _fighter("canto1:shellback", "enemy", 2),
		_fighter("canto1:tide_caller", "enemy", 3), _fighter("canto1:dust_drowned_miner", "enemy", 4),
	]}
	_check(arena.present(view) == OK, "Approved figures in the production arena")
	tone = 1.0
	for band: String in LEVELS:
		arena.set_lighting(LEVELS[band], 1.0)
		var value := arena.ambient_color().get_luminance()
		_check(value < tone, "Combat %s ambient luminance %.4f" % [band, value])
		tone = value
		if not output.is_empty():
			await _save(output.path_join("combat-" + band + ".png"))
	_check(arena._crystal.visible and arena._crystal.shadow_enabled and arena._area.shadow_enabled,
		"Tidecaves key and crystal light cast shadows on the stage")
	var knight: AnimatedSprite2D = arena.sprites()["knight_1"]
	var awakened: AnimatedSprite2D = arena.sprites()["awakened_2"]
	var shellback: AnimatedSprite2D = arena.sprites()["canto1:shellback"]
	var atlas := knight.sprite_frames.get_frame_texture(&"idle", 0) as AtlasTexture
	var knight_shadow := knight.get_node_or_null("GroundShadow") as Sprite2D
	var foe_shadow := shellback.get_node_or_null("GroundShadow") as Sprite2D
	_check(knight_shadow != null and foe_shadow != null and not knight.has_node("GroundCaster")
		and not awakened.has_node("GroundShadow"), "Combat actors project a sprite shadow and the Awakened stays shadowless")
	if knight_shadow == null or foe_shadow == null:
		quit(1)
		return
	knight.play(&"strike")
	knight.set_frame_and_progress(1, 0.0)
	_check(knight_shadow.texture == knight.sprite_frames.get_frame_texture(&"strike", 1)
		and foe_shadow.texture == shellback.sprite_frames.get_frame_texture(shellback.animation, shellback.frame),
		"Knight strike and Shellback shadows use their own animation frames")
	var feet_y: float = (knight_shadow.material as ShaderMaterial).get_shader_parameter("silhouette_height").x
	var feet := Vector2(0.0, feet_y)
	_check((knight_shadow.transform * feet).is_equal_approx(feet)
		and (knight_shadow.transform * (feet - Vector2(0.0, 20.0))).y > feet_y,
		"Combat projection keeps the foot line fixed and casts the silhouette down")
	if not output.is_empty():
		knight.pause()
		arena.set_lighting(90, 1.0)
		await _save(output.path_join("combat-strike-shadow.png"))
	knight.play(&"idle")
	_check(atlas.atlas is CanvasTexture and (atlas.atlas as CanvasTexture).normal_texture != null,
		"Approved Knight frames retain the derived normal atlas")
	var fixed := arena._area.energy
	var arena_lights := _energies(arena)
	arena._process(0.15)
	_check(arena_lights == _energies(arena), "Reduced flicker holds every arena light at steady energy")
	GameSettings.set_value("flicker_reduction", false, false)
	arena._process(0.10)
	_check(not is_equal_approx(arena._area.energy, fixed), "Standard mode permits the key to flicker")
	var authority_view := view.duplicate(true)
	SceneLighting.enabled = false
	arena.set_lighting(40, 1.0)
	_check(not arena._area.enabled and not arena._crystal.enabled and arena.ambient_color() == Color.WHITE
		and not knight_shadow.visible and view == authority_view,
		"Disabling lighting also hides actor projections without changing the combat view")
	if not output.is_empty():
		await _save(output.path_join("combat-unlit.png"))
	SceneLighting.enabled = true
	arena.set_lighting(40, 1.0)
	if not output.is_empty():
		view["combatants"].append_array([_fighter("knight_3", "party", 3), _fighter("awakened_4", "party", 4)])
		_check(arena.present(view) == OK, "Eight fighters in the stress benchmark")
		var canvas := CanvasLayer.new()
		root.add_child(canvas)
		var stress := STRESS_UI.instantiate() as StressPresentation
		canvas.add_child(stress)
		_check(stress.present(view) == OK and stress.shows_fracture(), "Stress presentation fixture is active")
		stress.set_combat_sprite(knight)
		await _measure(output)
	quit(0 if failures == 0 else 1)


func _fighter(id: String, side: String, rank: int) -> Dictionary:
	return {"id": id, "side": side, "rank": rank, "rank_size": 1, "hp": 22, "max_hp": 25,
		"stress": 80, "last_breath": false, "dead": false, "statuses": []}


func _energies(scene: Node) -> Array[float]:
	var values: Array[float] = []
	for light: PointLight2D in scene.find_children("*", "PointLight2D", true, false):
		values.append(light.energy)
	return values


func _save(path: String) -> void:
	await process_frame
	await RenderingServer.frame_post_draw
	_check(root.get_texture().get_image().save_png(path) == OK, "Saved " + path.get_file())


func _measure(output: String) -> void:
	DisplayServer.window_set_vsync_mode(DisplayServer.VSYNC_DISABLED)
	Engine.max_fps = 0
	var samples: Array[float] = []
	for _frame in range(24):
		await RenderingServer.frame_post_draw
	var previous := Time.get_ticks_usec()
	for _frame in range(120):
		await RenderingServer.frame_post_draw
		var now := Time.get_ticks_usec()
		samples.append((now - previous) / 1000.0)
		previous = now
	samples.sort()
	var p95 := samples[113]
	var file := FileAccess.open(output.path_join("frame-timings.json"), FileAccess.WRITE)
	file.store_string(JSON.stringify({"median_ms": samples[59], "p95_ms": p95, "samples_ms": samples}))
	_check(p95 < 16.667, "Eight-fighter stress render p95 %.2f ms of 16.67 ms" % p95)


func _check(passed: bool, description: String) -> void:
	print("PASS " if passed else "FAIL ", description)
	if not passed:
		failures += 1
