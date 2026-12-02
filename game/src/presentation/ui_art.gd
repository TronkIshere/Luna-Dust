class_name UiArt
extends RefCounted
## Asset paths for UI and effects. Combat data still uses the pack's content IDs.

const ROOT := "res://assets/art/"
const INDEX := ROOT + "ui/ui_art.json"
const COMBAT_INDEX := ROOT + "skills/combat/attack_art.json"
const V4_INDEX := ROOT + "characters/combat/registry.json"
static var _v4: Dictionary
static var _v4_loaded := false
static var _index: Dictionary
static var _pose_sheets: Dictionary[String, SpriteFrames] = {}
static var _combat: Dictionary
static var _fighter_sheets: Dictionary[String, SpriteFrames] = {}


static func table(section: String) -> Dictionary:
	if _index.is_empty():
		_index = JSON.parse_string(FileAccess.get_file_as_string(INDEX))
	return _index[section]


static func texture(section: String, key: String) -> Texture2D:
	var path: String = table(section).get(key, "")
	return null if path.is_empty() else load(ROOT + path) as Texture2D


static func item_icon(id: String) -> Texture2D:
	return texture("items", item_key(id))


static func item_key(id: String) -> String:
	var key := id.trim_prefix("canto1:")
	return table("item_aliases").get(key, key)


static func rarity(id: String) -> Texture2D:
	return texture("status", table("rarities").get(item_key(id), ""))


static func effects(id: String) -> Array:
	return table("skill_vfx").get(id.trim_prefix("canto1:"), [])


static func attack(id: String) -> Dictionary:
	if _combat.is_empty():
		_combat = JSON.parse_string(FileAccess.get_file_as_string(COMBAT_INDEX))
	var key := id.trim_prefix("canto1:")
	return cinematic_profile(key, _combat["attacks"].get(key, {}))


static func fighter_frames(role: String, base: SpriteFrames = null) -> SpriteFrames:
	if _combat.is_empty():
		_combat = JSON.parse_string(FileAccess.get_file_as_string(COMBAT_INDEX))
	var fighter: Dictionary = _combat["cast"].get(role, {})
	if fighter.is_empty():
		return base
	if not _fighter_sheets.has(role):
		var sheet := load(ROOT + fighter["atlas"]) as Texture2D if fighter.has("atlas") else null
		var frames := base.duplicate() as SpriteFrames if base != null else SpriteFrames.new()
		if frames.has_animation(&"default"):
			frames.remove_animation(&"default")
		for clip: String in fighter["clips"]:
			var sequence: Array = fighter["clips"][clip]
			frames.add_animation(clip)
			frames.set_animation_speed(clip, 12.0)
			frames.set_animation_loop(clip, clip == "idle")
			for i in sequence[0].size():
				var frame := AtlasTexture.new()
				frame.atlas = sheet
				frame.region = Rect2(int(sequence[0][i]) * 256, 0, 256, 256)
				frame.filter_clip = true
				frames.add_frame(clip, frame, sequence[1][i])
		if fighter.has("key_atlas"):
			var material := CanvasTexture.new()
			material.diffuse_texture = load(ROOT + fighter["key_atlas"]) as Texture2D
			material.normal_texture = load(ROOT + fighter["key_normal"]) as Texture2D
			for action: Dictionary in _combat["attacks"].values():
				if action["role"] == role:
					add_key_clip(frames, material, Vector2i(256, 256),
						action["clip"], action["row"], action["timing_ms"])
		add_cinematic_clips(frames, role)
		_fighter_sheets[role] = frames
	return _fighter_sheets[role]


static func add_key_clip(frames: SpriteFrames, material: CanvasTexture, cell: Vector2i,
		clip: StringName, row: int, timing: Array) -> void:
	if frames.has_animation(clip):
		frames.remove_animation(clip)
	frames.add_animation(clip)
	frames.set_animation_loop(clip, false)
	frames.set_animation_speed(clip, 1000.0)
	for index in timing.size():
		var texture := AtlasTexture.new()
		texture.atlas = material
		texture.region = Rect2(index % 3 * cell.x, (row * 2 + index / 3) * cell.y, cell.x, cell.y)
		texture.filter_clip = true
		frames.add_frame(clip, texture, timing[index])


static func _cinematic_registry() -> Dictionary:
	if not _v4_loaded:
		_v4_loaded = true
		if FileAccess.file_exists(V4_INDEX):
			var result: Variant = JSON.parse_string(FileAccess.get_file_as_string(V4_INDEX))
			if result is Dictionary:
				_v4 = result
	return _v4


static func cinematic_effect(id: String) -> Dictionary:
	return _cinematic_registry().get("vfx", {}).get(id, {})


static func cinematic_profile(id: String, base: Dictionary) -> Dictionary:
	var metadata: Dictionary = _cinematic_registry().get("skills", {}).get(id, {})
	return base if base.is_empty() or metadata.is_empty() else base.merged(metadata, true)


static func add_cinematic_clips(frames: SpriteFrames, role: String) -> void:
	var data: Dictionary = _cinematic_registry().get("actors", {}).get(role, {})
	if data.is_empty() or not ResourceLoader.exists(ROOT + str(data["atlas"]), "Texture2D"):
		return
	var material := CanvasTexture.new()
	material.diffuse_texture = load(ROOT + str(data["atlas"])) as Texture2D
	material.normal_texture = load(ROOT + str(data["normal"])) as Texture2D
	var cell := Vector2i(int(data["cell"][0]), int(data["cell"][1]))
	for entry: Dictionary in data["rows"]:
		if entry.has("clip"):
			add_key_clip(frames, material, cell, entry["clip"], int(entry["row"]), entry["timing_ms"])
		else:
			for index in entry["reactions"].size():
				var clip: StringName = entry["reactions"][index]
				var region := AtlasTexture.new()
				region.atlas = material
				region.region = Rect2(index * cell.x, int(entry["row"]) * 2 * cell.y, cell.x, cell.y)
				region.filter_clip = true
				if frames.has_animation(clip):
					frames.remove_animation(clip)
				frames.add_animation(clip)
				frames.set_animation_loop(clip, false)
				frames.add_frame(clip, region)


static func caster_poses(id: String) -> SpriteFrames:
	var key := id.trim_prefix("canto1:")
	if not _pose_sheets.has(key):
		var row: Array = table("poses").get(key, [])
		if row.is_empty():
			return null
		var sheet := load(ROOT + row[0]) as Texture2D
		var poses := SpriteFrames.new()
		poses.add_animation(&"cast")
		poses.set_animation_loop(&"cast", false)
		poses.set_animation_speed(&"cast", 8.0)
		for index in range(int(row[1]), int(row[1]) + int(row[2])):
			var frame := AtlasTexture.new()
			frame.atlas = sheet
			frame.region = Rect2(index * 128, 0, 128, 160)
			frame.filter_clip = true
			poses.add_frame(&"cast", frame)
		_pose_sheets[key] = poses
	return _pose_sheets[key]
