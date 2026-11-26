class_name PlaceholderArt
extends RefCounted
## Phase 6 shared placeholders (D-50): each content ID maps to the one shared asset of its function.
## Replaced in Phase 6.5 (#331, #329); the per-ID art direction lives in docs/art/specs/.

const SKILL_MAP := "res://assets/art/skills/skill_art.json"
const SKILL_ICONS := "res://assets/art/skills/skill_icons.png"
const RIG_READY_FRAME := 2  # #293 rig frame order: idle_0, idle_1, ready, ...

static var _maps := {}


static func skill_ids() -> Array:
	return _map(SKILL_MAP).get("skills", {}).keys()


## The skill's type icon (32x32), or null for an unmapped ID.
static func skill_icon(id: String) -> Texture2D:
	var entry: Dictionary = _map(SKILL_MAP).get("skills", {}).get(id, {})
	if entry.is_empty():
		return null
	return _cell(load(SKILL_ICONS), _map(SKILL_MAP)["types"].find(entry["type"]), Vector2i(32, 32))


## The caster pose: the owner's own rig "ready" frame (80x160).
static func skill_pose(id: String) -> Texture2D:
	var entry: Dictionary = _map(SKILL_MAP).get("skills", {}).get(id, {})
	if entry.is_empty():
		return null
	return _cell(load("res://assets/art/characters/%s_rig.png" % entry["owner"]), RIG_READY_FRAME, Vector2i(80, 160))


## The shared VFX strip of the skill's effect category (4 frames of 32x32).
static func skill_vfx(id: String) -> Texture2D:
	var entry: Dictionary = _map(SKILL_MAP).get("skills", {}).get(id, {})
	return null if entry.is_empty() else load("res://assets/art/skills/skill_vfx_%s.png" % entry["vfx"])


static func _cell(sheet: Texture2D, index: int, size: Vector2i) -> Texture2D:
	if sheet == null or index < 0:
		return null
	var atlas := AtlasTexture.new()
	atlas.atlas = sheet
	atlas.region = Rect2(index * size.x, 0, size.x, size.y)
	return atlas


static func _map(path: String) -> Dictionary:
	if not _maps.has(path):
		var parsed: Variant = JSON.parse_string(FileAccess.get_file_as_string(path))
		_maps[path] = parsed if parsed is Dictionary else {}
	return _maps[path]
