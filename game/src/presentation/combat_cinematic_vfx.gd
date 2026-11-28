extends RefCounted
## Pixel VFX strips share one stable contact pivot across anticipation, impact and decay.

const ROOT := "res://assets/art/phase65/vfx/cinematic_v3/"
static var _recipes: Dictionary
static var _checked := false


static func recipe_for(family: String, kind: String) -> String:
	if family == "tide":
		return "sea_sweep"
	if kind not in ["strength", "dexterity"]:
		return ""
	match family:
		"slash", "sweep": return "physical_slash"
		"blunt": return "heavy_impact"
	return ""


static func _recipe(id: String) -> Dictionary:
	if id.is_empty():
		return {}
	if not _checked:
		_checked = true
		var data: Variant = JSON.parse_string(FileAccess.get_file_as_string(ROOT + "recipes.json"))
		if data is Dictionary:
			_recipes = data
	return _recipes.get(id, UiArt.cinematic_effect(id))


static func available(id: String) -> bool:
	var recipe := _recipe(id)
	return not recipe.is_empty() and ResourceLoader.exists(str(recipe.get("resource", ROOT + str(recipe["file"]))), "Texture2D")


static func emit(parent: Node2D, id: String, source: Vector2, contact: Vector2,
		height: float, anticipation: float, reduced: bool) -> bool:
	if not available(id):
		return false
	var recipe := _recipe(id)
	var texture := load(str(recipe.get("resource", ROOT + str(recipe["file"])))) as Texture2D
	if texture == null:
		return false
	var prelude := anticipation > 0.0
	var timing: Array = recipe["durations_ms"]
	var end := 3 if prelude else (4 if reduced else 6)
	var start := 0 if prelude else 3
	var period := 0.0
	for index in range(start, end):
		period += float(timing[index]) / 1000.0
	var playback_scale := anticipation / period if prelude else 1.0
	var art := Sprite2D.new()
	art.add_to_group(&"combat_skill_fx")
	art.set_meta(&"cinematic_v3_effect", id)
	art.set_meta(&"cinematic_v3_prelude", prelude)
	art.z_index = 2 if id == "crush_impact" else (9 if recipe["placement"] == "ground" else 12)
	art.texture = texture
	art.texture_filter = CanvasItem.TEXTURE_FILTER_NEAREST
	art.hframes = int(recipe["grid"][0])
	art.vframes = int(recipe["grid"][1])
	art.centered = false
	art.offset = -Vector2(float(recipe["pivot"][0]), float(recipe["pivot"][1]))
	art.frame = start
	art.modulate.a = 0.64 if prelude else 1.0
	var direction := contact - source
	var look := -1.0 if direction.x < 0.0 else 1.0
	var right := Vector2.RIGHT.rotated(atan2(direction.y * look, absf(direction.x)))
	if recipe["placement"] != "directional":
		right = Vector2.RIGHT
	var placement: String = recipe["placement"]
	var emphasis := 2.05 if placement == "ground" else (1.85 if placement == "impact" else 1.55)
	if prelude or reduced:
		emphasis = lerpf(1.0, emphasis, 0.58)
	var scale := height * float(recipe["extent"]) * emphasis / float(recipe["cell"][0])
	var shape: Array = recipe["content_bounds"][3]
	var upper := maxf(1.0, float(recipe["pivot"][1]) - float(shape[1]))
	var lower := maxf(1.0, float(shape[3]) - float(recipe["pivot"][1]))
	var vertical_limit := minf((contact.y - 12.0) / upper, (204.0 - contact.y) / lower)
	scale = maxf(0.35, minf(scale, vertical_limit))
	var reach := scale
	if recipe["placement"] != "impact":
		reach = clampf(direction.length() / (float(recipe["pivot"][0]) - 9.0), scale * 0.7, 2.18)
	parent.add_child(art)
	var down := Vector2(-right.y, right.x)
	art.transform = Transform2D(right * reach * look, down * scale, contact)
	var playback := art.create_tween()
	for index in range(start, end):
		playback.tween_callback(art.set_frame.bind(index))
		playback.tween_interval(float(timing[index]) / 1000.0 * playback_scale)
	playback.tween_callback(art.queue_free)
	return true
