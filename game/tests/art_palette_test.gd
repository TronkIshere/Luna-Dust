extends SceneTree


func _initialize() -> void:
	var source_path := ProjectSettings.globalize_path("res://").path_join("../art/palette.json").simplify_path()
	var parsed: Variant = JSON.parse_string(FileAccess.get_file_as_string(source_path))
	var palette := load("res://assets/art/palette.tres") as Resource
	if not parsed is Dictionary or palette == null:
		push_error("Palette source JSON and Godot resource are required")
		quit(1)
		return
	var source: Dictionary = parsed
	var swatches: PackedColorArray = palette.get_meta("swatches", PackedColorArray())
	var expected_swatches: Array[String] = []
	for entry: Dictionary in source["colours"]:
		expected_swatches.append(entry["hex"])
	var ramps: Dictionary = palette.get_meta("material_ramps", {})
	var tints: Dictionary = palette.get_meta("scene_tints", {})
	var outline: Color = palette.get_meta("outline", Color.TRANSPARENT)
	var matches: bool = _hexes(swatches) == expected_swatches and _hex(outline) == source["outline"] \
		and palette.get_meta("palette_format", "") == source["format"] \
		and ramps.size() == source["material_ramps"].size() and tints.size() == source["scene_tints"].size()
	for material: String in source["material_ramps"]:
		var expected: Dictionary = source["material_ramps"][material]
		var actual: Dictionary = ramps.get(material, {})
		matches = matches and _hexes(actual.get("shades", PackedColorArray())) == expected["shades"]
		for role in ["shadow", "highlight", "rim", "glow"]:
			matches = matches and _hex(actual.get(role, Color.TRANSPARENT)) == expected[role]
	for region: String in source["scene_tints"]:
		matches = matches and _hex(tints.get(region, Color.TRANSPARENT)) == source["scene_tints"][region]
	if matches:
		print("PASS Godot palette matches all %d swatches, %d ramps and %d scene tints" % [swatches.size(), ramps.size(), tints.size()])
	else:
		push_error("Godot palette differs from art/palette.json")
	quit(0 if matches else 1)


func _hexes(colours: PackedColorArray) -> Array[String]:
	var swatches: Array[String] = []
	for colour: Color in colours:
		swatches.append(_hex(colour))
	return swatches


func _hex(colour: Color) -> String:
	return "#" + colour.to_html(false).to_upper()
