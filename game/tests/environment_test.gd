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
	for set_id in ["cracks", "rubble", "roots", "tide", "soot"]:
		var overlay := PhaseArt.texture("overlays", set_id)
		check(overlay != null and overlay.get_size() == Vector2(224, 32)
			and PlaceholderArt.overlay_texture(set_id, 6) != null and PlaceholderArt.overlay_texture(set_id, 7) == null,
			"overlay set %s: 7 usable tiles" % set_id)
	var props := PhaseArt.table("prop_cells")
	check(props.size() >= 40 and props.size() <= 60, "40-60 props (%d)" % props.size())
	for name: String in props:
		var size := Vector2(props[name][0], props[name][1])
		for state: String in PlaceholderArt.PROP_STATES:
			var texture := PlaceholderArt.prop_texture(name, state)
			check(texture != null and texture.get_size() == size and (texture.get_width() - 2) % 32 == 0,
				"prop %s/%s keeps its whole-tile footprint" % [name, state])
	for mask in ["lantern", "torch", "shaft", "dust_glow"]:
		check(load(ENV + "light/%s.png" % mask) is Texture2D, "light mask %s" % mask)
	for fog in ["fog_low", "fog_high"]:
		check(load(ENV + "fog/%s.png" % fog) is Texture2D, "fog layer %s" % fog)
	var stage := BackdropStage.new()
	root.add_child(stage)
	for id: String in BackdropStage.IDS:
		check(stage.show_backdrop(id) == OK and stage.layers.size() == 4 and stage.layers["far_wall"].texture != null, "backdrop %s has its 4 layers" % id)
		var tints := {}
		for band in ["bright", "dim", "dark", "pitch"]:
			stage.set_tone(band)
			tints[stage.modulate] = true
		check(tints.size() == 4, "backdrop %s shows 4 distinct light tones" % id)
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
