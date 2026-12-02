class_name ContentPresentation
extends RefCounted
## Projects asset keys from the pack. Rules values stay in the Java authority.

const TABLES := ["characters", "enemies", "skills", "statuses", "rooms"]
const SCOUT_MAP = preload("res://assets/art/placeholder/scout_map.tres")
const SCOUT_COMBAT = preload("res://assets/art/placeholder/scout_combat.tres")
const FOE_MAP = preload("res://assets/art/placeholder/foe_map.tres")
const FOE_COMBAT = preload("res://assets/art/placeholder/foe_combat.tres")

var content_hash := ""
var party_member := ""
var _ids: Dictionary = {}


static func load_default() -> ContentPresentation:
	var directory := OS.get_executable_path().get_base_dir().path_join("content/core")
	if OS.has_feature("editor"):
		directory = ProjectSettings.globalize_path("res://../content/core").simplify_path()
	return load_from(directory.path_join("catalog.json"))


static func load_from(path: String) -> ContentPresentation:
	var bytes := FileAccess.get_file_as_bytes(path)
	if bytes.is_empty():
		return null
	var parsed: Variant = JSON.parse_string(bytes.get_string_from_utf8())
	if not parsed is Dictionary or parsed.get("format") != "luna-content-v1":
		return null

	var view := ContentPresentation.new()
	if parsed.get("party_member") is String:
		view.party_member = parsed["party_member"]
	for table: String in TABLES:
		if not parsed.get(table) is Dictionary:
			return null
		var table_ids: Dictionary = {}
		for id: String in parsed[table].keys():
			table_ids[id] = true
		view._ids[table] = table_ids

	var digest := HashingContext.new()
	if digest.start(HashingContext.HASH_SHA256) != OK or digest.update(bytes) != OK:
		return null
	view.content_hash = digest.finish().hex_encode()
	return view


func has_id(table: String, id: String) -> bool:
	return _ids.has(table) and _ids[table].has(id)


func sprite_frames(unit_id: String, side: String, combat: bool) -> SpriteFrames:
	match side:
		"party":
			if has_id("characters", unit_id):
				var art := CharacterArt.frames(unit_id, combat)
				if art != null:
					return art
				return SCOUT_COMBAT if combat else SCOUT_MAP
		"enemy":
			if has_id("enemies", unit_id):
				var art := PlaceholderArt.enemy_frames(unit_id, combat)  # D-50 shared placeholder for Canto I IDs
				return art if art else (FOE_COMBAT if combat else FOE_MAP)
	return null
