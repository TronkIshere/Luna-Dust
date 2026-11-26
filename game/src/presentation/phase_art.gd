class_name PhaseArt
extends RefCounted
## Resource index for generated Phase 6.5 art. The wire contract stays independent of the art.

const PATH := "res://assets/art/phase65/"
const INDEX := PATH + "index.json"
static var _index: Dictionary = {}
static var _loaded := false
static var _sheets: Dictionary[String, SpriteFrames] = {}
static var _icons: Dictionary[String, Texture2D] = {}


static func table(kind: String) -> Dictionary:
	if not _loaded:
		_loaded = true
		if FileAccess.file_exists(INDEX):
			var parsed: Variant = JSON.parse_string(FileAccess.get_file_as_string(INDEX))
			if parsed is Dictionary:
				_index = parsed
	return _index.get(kind, {})


static func unit_id(id: String) -> String:
	var clean := id.trim_prefix("foe_").trim_prefix("canto1:")
	var last := clean.get_slice("_", clean.get_slice_count("_") - 1)
	if last.is_valid_int():
		clean = clean.trim_suffix("_" + last)
	if clean == "barber_surgeon" or clean.begins_with("barber_surgeon_r"):
		return "barber" + clean.trim_prefix("barber_surgeon")
	return clean


static func frames(id: String, section: String, combat: bool) -> SpriteFrames:
	var token := unit_id(id)
	var mode := "combat" if combat else "map"
	var row: Dictionary = table(section).get(token, {}).get(mode, {})
	if row.is_empty():
		return null
	var path: String = PATH + row["atlas"]
	if _sheets.has(path):
		return _sheets[path]
	var texture := load(path) as Texture2D
	if texture == null:
		return null
	if row.has("normal"):
		var material_texture := CanvasTexture.new()
		material_texture.diffuse_texture = texture
		material_texture.normal_texture = load(PATH + row["normal"])
		texture = material_texture
	var size := Vector2i(int(row["cell"][0]), int(row["cell"][1]))
	var result := SpriteFrames.new()
	result.remove_animation(&"default")
	for anim: String in row["animations"]:
		result.add_animation(anim)
		result.set_animation_loop(anim, anim.begins_with("idle") or anim.begins_with("walk"))
		result.set_animation_speed(anim, float(row.get("speeds", {}).get(anim, 6.0)))
		var durations: Array = row.get("timing", {}).get(anim, [])
		var position := 0
		for index: int in row["animations"][anim]:
			var frame := AtlasTexture.new()
			frame.atlas = texture
			frame.region = Rect2(Vector2(index * size.x, 0), Vector2(size))
			result.add_frame(anim, frame, float(durations[position]) if position < durations.size() else 1.0)
			position += 1
	_sheets[path] = result
	return result


static func texture(section: String, id: String) -> Texture2D:
	var path: String = table(section).get(id, "")
	return null if path.is_empty() else load(PATH + path) as Texture2D


static func icon(section: String, id: String) -> Texture2D:
	var key := section + "/" + id
	if not _icons.has(key):
		var generated := texture(section, id)
		if generated == null:
			return null
		var image := generated.get_image()
		image.resize(32, 32, Image.INTERPOLATE_NEAREST)
		_icons[key] = ImageTexture.create_from_image(image)
	return _icons[key]


static func portrait(id: String, expression := "steady") -> Texture2D:
	var role := unit_id(id)
	var art := texture("expressions", role + "/" + expression)
	return art if art != null else texture("portraits", role)
