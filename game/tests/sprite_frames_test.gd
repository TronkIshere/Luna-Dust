extends SceneTree

const UNITS := ["scout", "foe"]
const VIEWS := ["map", "combat"]
const MAP_CLIPS := [
	"idle", "walk_up", "walk_right", "walk_down", "walk_left",
	"run_up", "run_right", "run_down", "run_left", "attack", "hit", "death",
]
const COMBAT_CLIPS := ["idle", "attack", "hit", "death", "stress"]

var failures := 0


func _initialize() -> void:
	_run.call_deferred()


func _run() -> void:
	var samples: Array[AnimatedSprite2D] = []
	var index := 0
	for unit: String in UNITS:
		for view: String in VIEWS:
			var size := 64 if view == "map" else 96
			var clips := MAP_CLIPS if view == "map" else COMBAT_CLIPS
			var asset := "%s_%s" % [unit, view]
			var frames := load("res://assets/art/placeholder/%s.tres" % asset) as SpriteFrames
			check(frames != null, "%s loads" % asset)
			if frames == null:
				continue
			for clip: String in clips:
				var shape_ok := frames.has_animation(clip) and frames.get_frame_count(clip) == 2
				if shape_ok:
					for f in range(2):
						var texture := frames.get_frame_texture(clip, f)
						shape_ok = shape_ok and texture != null and texture.get_size() == Vector2(size, size)
						if texture is AtlasTexture:
							shape_ok = shape_ok and not texture.atlas.get_image().has_mipmaps()
				check(shape_ok, "%s %s has two %d-pixel lossless-size frames without mipmaps" % [asset, clip, size])
			for zoom in [1, 2]:
				var sprite := AnimatedSprite2D.new()
				sprite.sprite_frames = frames
				sprite.texture_filter = CanvasItem.TEXTURE_FILTER_NEAREST
				sprite.scale = Vector2(zoom, zoom)
				sprite.position = Vector2(120 + 195 * index, 100 + 220 * (zoom - 1))
				root.add_child(sprite)
				sprite.play(&"attack" if view == "combat" else &"run_right")
				samples.append(sprite)
			index += 1

	var starting_positions: Array[Vector2] = []
	for sprite in samples:
		starting_positions.append(sprite.position)
	await create_timer(0.18).timeout
	for i in range(samples.size()):
		var sprite := samples[i]
		var changed := sprite.frame > 0
		check(changed and sprite.position == starting_positions[i],
			"Sample %d advanced its animation at fixed position" % i)

	for flag in OS.get_cmdline_user_args():
		if flag.begins_with("--capture="):
			if DisplayServer.get_name() == "headless":
				check(false, "Capture needs a rendering display")
			else:
				for sprite in samples:
					sprite.pause()
				await RenderingServer.frame_post_draw
				var result := root.get_texture().get_image().save_png(flag.trim_prefix("--capture="))
				check(result == OK, "Saved rendered art capture")
	print("Godot sprite frames: ", "PASS" if failures == 0 else "FAIL")
	quit(0 if failures == 0 else 1)


func check(passed: bool, description: String) -> void:
	print("PASS " if passed else "FAIL ", description)
	if not passed:
		failures += 1
