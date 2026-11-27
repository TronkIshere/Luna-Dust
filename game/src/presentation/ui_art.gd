class_name UiArt
extends RefCounted
## Asset paths for UI and effects. Combat data still uses the pack's content IDs.

const ROOT := "res://assets/art/phase65/"
const INDEX := ROOT + "ui_art.json"
const COMBAT_INDEX := ROOT + "skills/combat/attack_art.json"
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
	return _combat["attacks"].get(id.trim_prefix("canto1:"), {})


static func fighter_frames(role: String) -> SpriteFrames:
	if _combat.is_empty():
		_combat = JSON.parse_string(FileAccess.get_file_as_string(COMBAT_INDEX))
	var fighter: Dictionary = _combat["cast"].get(role, {})
	if fighter.is_empty():
		return null
	if not _fighter_sheets.has(role):
		var sheet := load(ROOT + fighter["atlas"]) as Texture2D
		var frames := SpriteFrames.new()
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
		_fighter_sheets[role] = frames
	return _fighter_sheets[role]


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
