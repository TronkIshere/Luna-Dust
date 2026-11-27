class_name UiArt
extends RefCounted
## Asset paths for UI and effects. Combat data still uses the pack's content IDs.

const ROOT := "res://assets/art/phase65/"
const INDEX := ROOT + "ui_art.json"
static var _index: Dictionary
static var _pose_sheets: Dictionary[String, SpriteFrames] = {}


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
