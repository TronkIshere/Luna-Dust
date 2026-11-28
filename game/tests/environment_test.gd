extends SceneTree
## #107: every environment asset in spec §5.4 is imported with its layout, and each backdrop composes in 4 tones.

const ENV := "res://assets/art/environment/"
var failures := 0


func _initialize() -> void:
	_run.call_deferred()


func _run() -> void:
	for kit in ["cliff", "ruins", "tidecaves", "sanctuary"]:
		var tiles: Texture2D = load(ENV + "tiles/%s_tiles.png" % kit)
		check(tiles != null and tiles.get_size() == Vector2(320, 64), "%s kit: 20 tiles of 32x32" % kit)
		if tiles != null:
			var image := tiles.get_image()
			var joins := true
			for a in 6:
				for b in 6:
					for i in 32:
						joins = joins and image.get_pixel(a * 32 + 31, i) == image.get_pixel(b * 32, i)
						joins = joins and image.get_pixel(a * 32 + i, 31) == image.get_pixel(b * 32 + i, 0)
			check(joins, "%s kit all 36 floor pairs match on both axes" % kit)
		for material in ["floor", "wall", "path"]:
			var texture := load(ENV + "generated/%s_%s.png" % [kit, material]) as Texture2D
			check(texture != null and texture.get_size() == Vector2(96, 96), "%s %s is available to seeded terrain" % [kit, material])
		var room := CantoDungeonRoom.new().build("canto1:ruin_gallery", 330, ["west", "east"])
		var terrain := CantoTerrain.new()
		root.add_child(terrain)
		check(terrain.build_tidal_pool(room["pavement"], room["doors"], 16, kit, room["phase"]),
			"%s draws the seeded layout" % kit)
		check(terrain.find_children("Floor_*", "Polygon2D", true, false).size() > 0 and terrain.find_children("Face_*", "Polygon2D", true, false).size() > 0
			and terrain.find_children("Cap_*", "Polygon2D", true, false).size() > 0 and terrain.find_children("Socket_*", "Polygon2D", true, false).size() == 2,
			"%s retains floor, face, cap and doorway sockets" % kit)
		terrain.queue_free()
	for set_id in ["cracks", "rubble", "roots", "tide", "soot"]:
		var overlay: Texture2D = load(ENV + "overlays/%s.png" % set_id)
		check(overlay != null and overlay.get_size() == Vector2(224, 32), "overlay set %s: 7 tiles" % set_id)
	var props := Array(DirAccess.get_files_at(ENV + "props")).filter(func(f: String) -> bool: return f.ends_with(".png"))
	check(props.size() >= 40 and props.size() <= 60, "40-60 props (%d)" % props.size())
	for file: String in props:
		var sheet: Texture2D = load(ENV + "props/" + file)
		check(sheet != null and int(sheet.get_width()) % 3 == 0 and (sheet.get_width() / 3 - 2) % 32 == 0, "prop %s has 3 states on whole tiles" % file)
		if sheet != null:
			var previous := PackedByteArray()
			for state in ["intact", "damaged", "broken"]:
				var sprite := Sprite2D.new()
				sprite.texture = PlaceholderArt.prop_texture(file.get_basename(), state)
				var image := CharacterArt.frame_image(sprite.texture)
				SceneLighting.prop_shadow(sprite)
				check(image.get_used_rect().has_area() and image.get_data() != previous and sprite.has_node("FloorCaster"),
					"prop %s has a distinct %s state and a floor caster" % [file, state])
				previous = image.get_data()
				sprite.free()
	var key := PointLight2D.new()
	SceneLighting.configure_point(key, Vector2.ZERO, 256.0, true)
	check(key.texture is GradientTexture2D and key.shadow_enabled and is_equal_approx(key.texture_scale, 2.0),
		"the runtime key light generates its falloff and casts shadows")
	key.free()
	var stage := BackdropStage.new()
	root.add_child(stage)
	for id: String in BackdropStage.IDS:
		check(stage.show_backdrop(id) == OK and stage.layers.size() == 4 and stage.layers["far_wall"].texture != null, "backdrop %s has its 4 layers" % id)
		check(stage.find_children("*", "LightOccluder2D", true, false).size() >= 2,
			"backdrop %s casts floor shadows from its prop contacts" % id)
		var tints := {}
		for band in ["bright", "dim", "dark", "pitch"]:
			stage.set_tone(band)
			tints[stage.modulate] = true
		check(tints.size() == 4, "backdrop %s shows 4 distinct light tones" % id)
	for id: String in RuinsArt.TIDECAVE_STAGES:
		check(RuinsArt.combat_id("canto1:" + id, []) == id, "Tidecaves encounter routes to %s" % id)
		check(RuinsArt.map_id(id, ["west", "east"]).is_empty(), "%s does not change exploration geometry" % id)
		var arena := RuinsArt.make_combat_stage(id)
		var casters := arena.get_node("mid_props").find_children("*", "LightOccluder2D")
		check(casters.size() == 2, "%s contains two prop floor casters" % id)
		for caster: LightOccluder2D in casters:
			check(caster.occluder.polygon.size() == 4 and caster.occluder_light_mask == 1, "%s prop caster reaches the stage light" % id)
		arena.free()
	check(RuinsArt.combat_id("tidecaves_pool", [{"side": "enemy", "type_id": "canto1:tide_eye_matriarch"}]) == "boss_tide_matriarch",
		"boss arena takes precedence over Tidecaves encounter rooms")
	check(stage.show_backdrop("missing") == ERR_INVALID_PARAMETER, "an unknown backdrop is rejected")
	check(stage.layers["foreground_frame"].z_index > 0, "the foreground frame draws over the units")
	stage.set_light(30)
	check(stage.tone == "dark", "the authoritative light value picks the tone")
	stage.queue_free()
	print("Godot environment: ", "PASS" if failures == 0 else "FAIL")
	quit(0 if failures == 0 else 1)


func check(passed: bool, description: String) -> void:
	if not passed:
		print("FAIL ", description)
		failures += 1
