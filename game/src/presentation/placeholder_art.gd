class_name PlaceholderArt
extends RefCounted
## Phase 6 shared placeholders (D-50): each content ID maps to the one shared asset of its function.
## Replaced in Phase 6.5 (#331, #329); the per-ID art direction lives in docs/art/specs/.

const SKILL_MAP := "res://assets/art/skills/skill_art.json"
const ENEMY_MAP := "res://assets/art/enemies/enemy_art.json"
const ITEM_MAP := "res://assets/art/items/item_art.json"
const KIT_SHEETS := "res://assets/art/environment/tiles/"
const PROPS := "res://assets/art/environment/props/"
const OVERLAYS := "res://assets/art/environment/overlays/"
const PROP_STATES := ["intact", "damaged", "broken"]  # #107 prop sheet frame order
const PHASE_PROPS := {
	"fallen_column": "column", "barnacle_rock": "wet_rock", "root_bed": "root_mound",
	"notice_board": "contracts", "barrel": "barrel", "bench": "bench",
}
const CHARACTER_ART := "res://assets/art/characters/"
const SANCTUARY_TILES := "res://assets/art/environment/tiles/sanctuary_tiles"

static var _maps := {}
static var _frames := {}
static var _replacement_props: Dictionary[String, Texture2D] = {}


static func skill_ids() -> Array:
	return _map(SKILL_MAP).get("skills", {}).keys()


## The skill's individual icon (32x32), or null for an unmapped ID.
static func skill_icon(id: String) -> Texture2D:
	return PhaseArt.icon("skills", id.trim_prefix("canto1:"))


## The decisive keyframe of a skill, from the caster's active SpriteFrames.
static func skill_pose(id: String) -> Texture2D:
	var entry := _entry(SKILL_MAP, "skills", id)
	if entry.is_empty():
		return null
	var sheet := CharacterArt.frames(entry["owner"], true)
	var clip := CharacterArt.skill_clip_for(sheet, id)
	if sheet == null or not sheet.has_animation(clip):
		return null
	return sheet.get_frame_texture(clip, mini(1, sheet.get_frame_count(clip) - 1))


## First effect strip for a skill. Combat plays all effects in the corresponding index entry.
static func skill_vfx(id: String) -> Texture2D:
	var effects: Array = PhaseArt.table("skill_vfx").get(id.trim_prefix("canto1:"), [])
	return null if effects.is_empty() else PhaseArt.texture("vfx", effects[0])


static func enemy_ids() -> Array:
	return _map(ENEMY_MAP).get("enemies", {}).keys()


static func is_boss(id: String) -> bool:
	return _entry(ENEMY_MAP, "enemies", id).get("kind") == "boss"


## An individual enemy's combat clips or exploration sprite, including boss markers.
static func enemy_frames(id: String, combat: bool) -> SpriteFrames:
	return PhaseArt.frames(id, "enemies", combat)


## The boss phase-2 tint (D-50 placeholder phase change); white for phase 1 or non-bosses.
static func enemy_tint(id: String, hp: int, max_hp: int) -> Color:
	return Color(_map(ENEMY_MAP)["phase_tint"]) if is_boss(id) and max_hp > 0 and hp * 2 <= max_hp else Color.WHITE


static func item_ids() -> Array:
	return _map(ITEM_MAP).get("items", {}).keys()


## The item's individual icon (32x32), or null for an unmapped ID.
static func item_icon(id: String) -> Texture2D:
	return PhaseArt.icon("items", id.trim_prefix("canto1:"))


## The world size of one map tile of an environment kit, read from its sheet JSON (#106). Every map position is
## cells x this size, so a denser kit (#326, D-52) changes it here and nowhere else. Zero for an unknown kit.
static func tile_size(kit: String) -> Vector2i:
	if not FileAccess.file_exists(KIT_SHEETS + kit + "_tiles.json"):
		return Vector2i.ZERO
	var frames: Dictionary = _map(KIT_SHEETS + kit + "_tiles.json").get("frames", {})
	if frames.is_empty():
		return Vector2i.ZERO
	var size: Dictionary = frames.values()[0]["sourceSize"]
	return Vector2i(int(size["w"]), int(size["h"]))


## The atlas cell of a named kit frame (for example "sanctuary_floor_0"), or (-1, -1).
static func kit_cell(kit: String, frame_name: String) -> Vector2i:
	var frame: Dictionary = _map(KIT_SHEETS + kit + "_tiles.json").get("frames", {}).get(frame_name, {}).get("frame", {})
	var size := tile_size(kit)
	return Vector2i(-1, -1) if frame.is_empty() else Vector2i(int(frame["x"]) / size.x, int(frame["y"]) / size.y)


## A TileSet with one atlas tile per frame of the kit sheet (source 0). Default material: Light2D reaches it (D-53).
static func kit_tiles(kit: String) -> TileSet:
	var size := tile_size(kit)
	var replacement := PhaseArt.texture("tiles", kit)
	if replacement != null:
		return RuinsArt.tile_set(size.x, replacement)
	if kit == "ruins":
		return RuinsArt.tile_set(size.x)
	var atlas := TileSetAtlasSource.new()
	atlas.texture = load(KIT_SHEETS + kit + "_tiles.png")
	atlas.texture_region_size = size
	for frame_name: String in _map(KIT_SHEETS + kit + "_tiles.json")["frames"]:
		atlas.create_tile(kit_cell(kit, frame_name))
	var tiles := TileSet.new()
	tiles.tile_size = size
	tiles.add_source(atlas, 0)
	return tiles


## One state ("intact", "damaged" or "broken") of an environment prop sheet, or null.
static func prop_texture(prop: String, state: String) -> Texture2D:
	if state not in PROP_STATES:
		return null
	var key := prop + "/" + state
	if _replacement_props.has(key):
		return _replacement_props[key]
	var replacement := PhaseArt.texture("prop_states", key)
	if replacement == null and state == "intact" and PHASE_PROPS.has(prop):
		replacement = PhaseArt.texture("props", PHASE_PROPS[prop])
	var cells: Array = PhaseArt.table("prop_cells").get(prop, [])
	if replacement != null and cells.size() == 2:
		var size := Vector2i(int(cells[0]), int(cells[1]))
		var image := replacement.get_image()
		var factor := minf(float(size.x) / image.get_width(), float(size.y) / image.get_height())
		var render_size := Vector2i((Vector2(image.get_size()) * factor).round())
		image.resize(render_size.x, render_size.y, Image.INTERPOLATE_NEAREST)
		var box := Image.create_empty(size.x, size.y, false, Image.FORMAT_RGBA8)
		box.blit_rect(image, Rect2i(Vector2i.ZERO, render_size), (size - render_size) / 2)
		_replacement_props[key] = ImageTexture.create_from_image(box)
		return _replacement_props[key]
	var path := PROPS + prop + ".png"
	if not ResourceLoader.exists(path):
		return null
	var sheet := load(path) as Texture2D
	var size := Vector2i(sheet.get_width() / PROP_STATES.size(), sheet.get_height())
	return _cell(sheet, PROP_STATES.find(state), size)


## One square cell of a damage overlay set (cracks, rubble, roots, tide, soot), or null.
static func overlay_texture(overlay: String, variant: int) -> Texture2D:
	var replacement := PhaseArt.texture("overlays", overlay)
	if replacement != null:
		return null if variant < 0 or variant * 32 >= replacement.get_width() else _cell(replacement, variant, Vector2i(32, 32))
	var path := OVERLAYS + overlay + ".png"
	if not ResourceLoader.exists(path):
		return null
	var sheet: Texture2D = load(path)
	return _cell(sheet, variant, Vector2i(sheet.get_height(), sheet.get_height()))


static func _cell(sheet: Texture2D, index: int, size: Vector2i) -> Texture2D:
	if sheet == null or index < 0:
		return null
	var atlas := AtlasTexture.new()
	atlas.atlas = sheet
	atlas.region = Rect2(index * size.x, 0, size.x, size.y)
	return atlas


static func _entry(path: String, table: String, id: String) -> Dictionary:
	return _map(path).get(table, {}).get(id, {})


static func _map(path: String) -> Dictionary:
	if not _maps.has(path):
		var parsed: Variant = JSON.parse_string(FileAccess.get_file_as_string(path))
		_maps[path] = parsed if parsed is Dictionary else {}
	return _maps[path]


## A character's map walk frames from its sheet JSON (#307 shared Sanctuary avatars): "idle" and "walk_<direction>"
## from the sheet's "<id>_map_<direction>" tags, cell sizes from the sheet. Null for a character without a map sheet.
static func character_map_frames(id: String) -> SpriteFrames:
	var key := "map:" + id
	if not _frames.has(key):
		var sheet := _map(CHARACTER_ART + id + "_map.json") if FileAccess.file_exists(CHARACTER_ART + id + "_map.json") else {}
		if sheet.is_empty():
			return null
		var texture := load(CHARACTER_ART + str(sheet["meta"]["image"])) as Texture2D
		var frames := SpriteFrames.new()
		frames.remove_animation(&"default")
		for tag: Dictionary in sheet["meta"]["frameTags"]:
			var anim := "walk_" + str(tag["name"]).get_slice("_map_", 1)
			frames.add_animation(anim)
			frames.set_animation_speed(anim, 9.0)
			for index in range(int(tag["to"]) - int(tag["from"]) + 1):
				frames.add_frame(anim, _region(texture, sheet["frames"]["%s_%d" % [tag["name"], index]]["frame"]))
		frames.add_animation(&"idle")
		frames.add_frame(&"idle", frames.get_frame_texture(&"walk_down", 0))
		_frames[key] = frames
	return _frames[key]


## A named cell of the Sanctuary tile sheet (for example "sanctuary_floor_0"), or null.
static func sanctuary_tile(name: String) -> Texture2D:
	var frame: Dictionary = _map(SANCTUARY_TILES + ".json").get("frames", {}).get(name, {})
	return null if frame.is_empty() else _region(load(SANCTUARY_TILES + ".png"), frame["frame"])


static func _region(sheet: Texture2D, rect: Dictionary) -> Texture2D:
	var atlas := AtlasTexture.new()
	atlas.atlas = sheet
	atlas.region = Rect2(rect["x"], rect["y"], rect["w"], rect["h"])
	return atlas
