extends SceneTree

var failures := 0


func _initialize() -> void:
	_run.call_deferred()


func _run() -> void:
	check(PhaseArt.table("enemies").size() == 14, "Each Canto I enemy and boss has its own generated combat atlas")
	check(PhaseArt.table("party").size() == 6, "Six additional party members resolve generated poses")
	check(PhaseArt.table("recruits").size() == 10, "Each recruit class has two derived variants")
	for id: String in PhaseArt.table("recruits"):
		var class_id := id.rsplit("_", true, 1)[0]
		var walk := CharacterArt.frames(id, false)
		var combat := CharacterArt.frames(id, true)
		var original := CharacterArt.frames(class_id, true)
		check(walk != null and combat != null and original != combat and walk.get_frame_count(&"walk_S") >= 2
			and PhaseArt.portrait(id, "strained") != null, "Variant resolves its independent sprite and portrait " + id)
	var items := PhaseArt.table("items")
	check(PhaseArt.table("skills").size() == 43 and PlaceholderArt.item_ids().size() == 26
		and PlaceholderArt.item_ids().all(func(id: String) -> bool: return items.has(id.trim_prefix("canto1:"))),
		"All Canto I skill and item icons are addressed by ID")
	check(PhaseArt.table("stages").size() == 5, "Five new Tidecaves arenas")
	check(PhaseArt.table("maps").size() == 10, "Five Tidecaves and five overland or town maps")
	for transition: String in ["root_mother_uproot", "moonwatch_beast_break_chain", "tide_eye_matriarch_wake_eyes", "tidewarden_shudder"]:
		var boss_id := transition.trim_suffix("_uproot").trim_suffix("_break_chain").trim_suffix("_wake_eyes").trim_suffix("_shudder")
		var boss := PhaseArt.frames(boss_id, "enemies", true)
		var clip := CharacterArt.skill_clip_for(boss, "canto1:" + transition)
		check(clip == &"phase_change" and boss.get_frame_count(clip) == 4, "Boss wire intent selects phase poses " + boss_id)
		var walk := PhaseArt.frames(boss_id, "enemies", false)
		for direction in ["S", "E", "N", "W"]:
			var name := StringName("walk_" + direction)
			var valid := walk != null and walk.has_animation(name) and walk.get_frame_count(name) == 4
			if valid:
				valid = walk.get_animation_loop(name)
				var unique := {}
				for frame in range(4):
					var texture := walk.get_frame_texture(name, frame)
					valid = valid and texture.get_size() == Vector2(32, 48)
					unique[texture.get_image().get_data().hex_encode()] = true
				valid = valid and unique.size() == 4
			check(valid, "Boss has four distinct 32x48 looping poses for %s %s" % [boss_id, name])
	var skill_vfx := PhaseArt.table("skill_vfx")
	for skill: String in PhaseArt.table("skills"):
		var effects: Array = skill_vfx.get(skill, [])
		check(not effects.is_empty() and effects.all(func(id: String) -> bool:
			var strip := PhaseArt.texture("vfx", id)
			return strip != null and strip.get_height() == 32 and strip.get_width() % 32 == 0),
			"Individual VFX by skill ID " + skill)
	var combatant := AnimatedSprite2D.new()
	combatant.sprite_frames = CharacterArt.frames("rogue_1", true)
	check(CharacterArt.skill_clip(combatant, "canto1:rogue_backstab") == &"rogue_backstab",
		"A combat event selects the Rogue's distinct Backstab animation")
	combatant.free()
	var rogue_walk := CharacterArt.frames("rogue", false)
	check(rogue_walk.has_animation(&"walk_W") and rogue_walk.get_frame_count(&"walk_W") == 2
		and rogue_walk.has_animation(CharacterArt.walk_clip(Vector2(-1, -1), rogue_walk)),
		"Cardinal walk animates both contact poses and handles diagonal motion")
	for id: String in PhaseArt.table("enemies"):
		var resolved := PhaseArt.frames("foe_canto1:" + id, "enemies", true)
		var marker := PhaseArt.frames("canto1:" + id, "enemies", false)
		check(resolved != null and marker != null and resolved.has_animation(&"attack")
			and marker.get_frame_texture(&"idle", 0).get_size() == Vector2(32, 48), "Unit poses and map art " + id)
	for id: String in PhaseArt.table("stages"):
		var arena := RankedArena.new()
		root.add_child(arena)
		arena.set_ruins_stage(id)
		var stage := arena.get_node_or_null(NodePath(id))
		var ok := stage != null and stage.get_child_count() == 4
		if ok:
			for layer: Sprite2D in stage.get_children():
				ok = ok and layer.texture != null and layer.texture.get_size() == Vector2(640, 272)
		check(ok, "RankedArena loads all four layers for " + id)
		arena.queue_free()
	var lighting := RankedArena.new()
	root.add_child(lighting)
	var state := {"combatants": [{"id": "knight_1", "side": "party", "rank": 1, "rank_size": 1, "hp": 10, "max_hp": 14},
		{"id": "awakened_2", "side": "party", "rank": 2, "rank_size": 1, "hp": 11, "max_hp": 15}], "intents": []}
	var original := JSON.stringify(state).sha256_text()
	check(lighting.present(state) == OK, "Combat lighting fixture accepts the projected state")
	var tone := 1.0
	for band: int in [86, 65, 40, 14]:
		lighting.set_lighting(band, 1.0)
		var measured := lighting.ambient_color().get_luminance()
		check(measured < tone, "Combat ambient decreases for light band at %d" % band)
		tone = measured
	var knight: AnimatedSprite2D = lighting.sprites()["knight_1"]
	var awakened: AnimatedSprite2D = lighting.sprites()["awakened_2"]
	check(knight.get_parent().has_node("FloorShadow") and not awakened.get_parent().has_node("FloorShadow"),
		"Knight casts a ground shadow and the Awakened does not")
	check(JSON.stringify(state).sha256_text() == original, "Lighting leaves the input projection byte-identical")
	lighting.set_ruins_stage("tidecaves_pool")
	state["combatants"].append({"id": "regular", "type_id": "canto1:tide_eye", "side": "enemy", "rank": 3, "rank_size": 1, "hp": 15, "max_hp": 15})
	state["combatants"].append({"id": "boss", "type_id": "canto1:tidewarden", "side": "enemy", "rank": 1, "rank_size": 2, "hp": 18, "max_hp": 18})
	check(lighting.present(state) == OK, "Combat scale fixture uses real enemy type IDs")
	var rendered := {}
	for id: String in ["knight_1", "regular", "boss"]:
		var unit: AnimatedSprite2D = lighting.sprites()[id]
		rendered[id] = CharacterArt.silhouette_extent(unit.sprite_frames.get_frame_texture(&"idle", 0)) * unit.scale.x
	check(is_equal_approx(rendered["regular"], rendered["knight_1"]) and is_equal_approx(rendered["boss"], rendered["knight_1"] * 2.0),
		"Combat silhouettes use the class scale for normal enemies and 2x for a boss")
	lighting.queue_free()
	for id: String in PhaseArt.table("maps"):
		var stage := RuinsArt.make_layers(id, false)
		var layout := RuinsArt.geometry(id)
		var floor_area: Rect2 = layout["floor"]
		check(stage.get_child_count() == 3 and floor_area.has_point(layout["spawn"])
			and floor_area.has_point(layout["doors"]["east"]) and floor_area.has_point(layout["doors"]["west"]),
			"Map resources, compatible doors and spawn " + id)
		stage.free()
	for region: String in ["cliff", "sanctuary", "tidecaves"]:
		var texture := PhaseArt.texture("tiles", region)
		check(texture != null, "Revised regional tile kit " + region)
		if texture == null:
			continue
		var set := PlaceholderArt.kit_tiles(region)
		var atlas := set.get_source(0) as TileSetAtlasSource
		var art := atlas.texture.get_image()
		var seamless := atlas.get_tiles_count() == 20
		for a in range(6):
			for b in range(6):
				for offset in range(32):
					seamless = seamless and art.get_pixel(a * 32 + 31, offset) == art.get_pixel(b * 32, offset)
					seamless = seamless and art.get_pixel(a * 32 + offset, 31) == art.get_pixel(b * 32 + offset, 0)
		check(seamless, "Both axes and all 36 floor variants meet for " + region)

	var reduced: bool = GameSettings.value("flicker_reduction")
	var screen := LoadingScreen.new()
	root.add_child(screen)
	var material := screen.get_node_or_null("VialDust") as Sprite2D
	check(material != null, "The regional loader mounts the slanted vial")
	if material != null:
		var shader := material.material as ShaderMaterial
		var before := 1.01
		for progress: float in [0., 0.25, 0.5, 1.0]:
			# Verify the final waterline before the loader releases the scene.
			screen._show(progress)
			var line: float = shader.get_shader_parameter("fill_y")
			check(line < before and screen.bar.value == progress, "Real progress %d%% raises the level" % roundi(progress * 100))
			before = line
		screen._process(0.6)
		check(shader.get_shader_parameter("fill_y") == before and shader.get_shader_parameter("stream_on") == 0.0,
			"Stalled progress keeps the level and stops the stream")
		GameSettings.set_value("flicker_reduction", true, false)
		screen._stream_time = 0.5
		screen._process(0.01)
		check(shader.get_shader_parameter("stream_on") == 0.0, "Reduced flicker hides the grains")
		GameSettings.set_value("flicker_reduction", reduced, false)
	print("Phase 6.5 art review: ", "PASS" if failures == 0 else "FAIL")
	quit(0 if failures == 0 else 1)


func check(condition: bool, description: String) -> void:
	print("PASS " if condition else "FAIL ", description)
	if not condition:
		failures += 1
