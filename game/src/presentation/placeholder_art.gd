class_name PlaceholderArt
extends RefCounted
## Phase 6 shared placeholders (D-50): each content ID maps to the one shared asset of its function.
## Replaced in Phase 6.5 (#331, #329); the per-ID art direction lives in docs/art/specs/.

const SKILL_MAP := "res://assets/art/skills/skill_art.json"
const ENEMY_MAP := "res://assets/art/enemies/enemy_art.json"
const ENEMY_ART := "res://assets/art/enemies/"
const PHASE65_ART := "res://assets/art/phase65/"
const ENEMY_OVERWORLD := PHASE65_ART + "enemies/"
const ITEM_MAP := "res://assets/art/items/item_art.json"
const KIT_SHEETS := "res://assets/art/environment/tiles/"
const PROPS := "res://assets/art/environment/props/"
const OVERLAYS := "res://assets/art/environment/overlays/"
const PROP_STATES := ["intact", "damaged", "broken"]  # #107 prop sheet frame order
const CHARACTER_ART := "res://assets/art/characters/"
const SANCTUARY_TILES := "res://assets/art/environment/tiles/sanctuary_tiles"
# sheet frame order: combat idle_0, idle_1, attack, hit, death; map idle_0, idle_1, step, lunge
const COMBAT_ANIMS := {"idle": [0, 1], "attack": [2], "hit": [3], "death": [4], "stress": [3]}
const MAP_ANIMS := {"idle": [0, 1], "attack": [3]}

static var _maps := {}
static var _frames := {}
static var _enemy_actions := {}


static func skill_ids() -> Array:
	return _map(SKILL_MAP).get("skills", {}).keys()


## The authored icon (64x64 at 2×), or null for an unmapped ID.
static func skill_icon(id: String) -> Texture2D:
	return UiArt.texture("skills", id.trim_prefix("canto1:"))


## The first authored key frame of this specific skill.
static func skill_pose(id: String) -> Texture2D:
	var poses := UiArt.caster_poses(id)
	return poses.get_frame_texture(&"cast", 0) if poses != null else null


## The primary effect of the skill, as a horizontal strip of 32×32 frames.
static func skill_vfx(id: String) -> Texture2D:
	var effects := UiArt.effects(id)
	return null if effects.is_empty() else UiArt.texture("vfx", effects[0])


static func enemy_ids() -> Array:
	return _map(ENEMY_MAP).get("enemies", {}).keys()


static func enemy_id(id: String) -> String:
	var unit := id.trim_prefix("foe_").trim_prefix("canto1:")
	var suffix := unit.get_slice("_", unit.get_slice_count("_") - 1)
	if suffix.is_valid_int():
		unit = unit.trim_suffix("_" + suffix)
	return "canto1:" + unit


static func is_boss(id: String) -> bool:
	return _entry(ENEMY_MAP, "enemies", enemy_id(id)).get("kind") == "boss"


static func enemy_emission(id: String) -> String:
	return _entry(ENEMY_MAP, "enemies", enemy_id(id)).get("emission", "")


static func enemy_action(skill: String) -> Dictionary:
	if _enemy_actions.is_empty():
		for entry: Dictionary in _map(ENEMY_MAP)["enemies"].values():
			_enemy_actions.merge(entry.get("combat", {}).get("skills", {}))
	var key := skill.trim_prefix("canto1:")
	return UiArt.cinematic_profile(key, _enemy_actions.get(key, {}))


## The authority's foe type resolves the same creature in both views.
static func enemy_frames(id: String, combat: bool) -> SpriteFrames:
	id = enemy_id(id)
	var entry := _entry(ENEMY_MAP, "enemies", id)
	if entry.is_empty():
		return null
	if combat and entry.has("combat"):
		return _enemy_combat(id, entry["combat"])
	if not combat and entry.has("map_frames"):
		return load(ENEMY_OVERWORLD + entry["map_frames"]) as SpriteFrames
	if not combat and entry.has("map_atlas"):
		return _enemy_overworld(id, entry["map_atlas"], entry["kind"] == "boss")
	var key := ("boss_combat" if is_boss(id) else "enemy_combat") if combat else "enemy_map"
	if not _frames.has(key):
		var size := Vector2i(160, 208) if key == "boss_combat" else Vector2i(80, 160) if combat else Vector2i(32, 48)
		var anims := COMBAT_ANIMS.duplicate() if combat else MAP_ANIMS.duplicate()
		if not combat:
			for verb in ["walk", "run"]:
				for direction in ["up", "right", "down", "left"]:
					anims["%s_%s" % [verb, direction]] = [0, 2]
		_frames[key] = _sprite_frames(load(ENEMY_ART + key + ".png"), size, anims)
	return _frames[key]


static func _enemy_combat(id: String, row: Dictionary) -> SpriteFrames:
	var key := "combat:" + id
	if not _frames.has(key):
		var diffuse := load(PHASE65_ART + row["atlas"]) as Texture2D
		if diffuse == null:
			return null
		var material := CanvasTexture.new()
		material.diffuse_texture = diffuse
		material.normal_texture = load(PHASE65_ART + row["normal"]) as Texture2D
		var size := Vector2i(int(row["cell"][0]), int(row["cell"][1]))
		var frames := _sprite_frames(material, size, row["animations"])
		if row.has("action_atlas"):
			_add_enemy_actions(frames, row, size)
		UiArt.add_cinematic_clips(frames, id.trim_prefix("canto1:"))
		if frames.has_animation(&"idle_phase_2"):
			frames.set_animation_loop(&"idle_phase_2", true)
		_frames[key] = frames
	return _frames[key]


static func _add_enemy_actions(frames: SpriteFrames, row: Dictionary, size: Vector2i) -> void:
	var material := CanvasTexture.new()
	material.diffuse_texture = load(PHASE65_ART + row["action_atlas"]) as Texture2D
	material.normal_texture = load(PHASE65_ART + row["action_normal"]) as Texture2D
	for action: Dictionary in row["skills"].values():
		UiArt.add_key_clip(frames, material, size, action["clip"], action["row"], action["timing_ms"])
		if action.has("phase_two_row"):
			var phase_clip := StringName(str(action["clip"]) + "_phase_2")
			UiArt.add_key_clip(frames, material, size, phase_clip, action["phase_two_row"], action["timing_ms"])


static func _enemy_overworld(id: String, filename: String, boss: bool) -> SpriteFrames:
	var key := "overworld:" + id
	if not _frames.has(key):
		var texture := load(ENEMY_OVERWORLD + filename) as Texture2D
		if texture == null:
			return null
		var clips := {"idle": [0]}
		if boss:
			clips.merge({"walk_S": [0, 1, 2, 3], "walk_E": [4, 5, 6, 7],
				"walk_N": [8, 9, 10, 11], "walk_W": [12, 13, 14, 15]})
		var frames := _sprite_frames(texture, Vector2i(32, 48), clips)
		if boss:
			for clip: StringName in [&"walk_S", &"walk_E", &"walk_N", &"walk_W"]:
				frames.set_animation_speed(clip, 5.0)
		_frames[key] = frames
	return _frames[key]


## The boss phase-2 tint (D-50 placeholder phase change); white for phase 1 or non-bosses.
static func enemy_tint(id: String, hp: int, max_hp: int) -> Color:
	return Color(_map(ENEMY_MAP)["phase_tint"]) if is_boss(id) and max_hp > 0 and hp * 2 <= max_hp else Color.WHITE


static func item_ids() -> Array:
	return _map(ITEM_MAP).get("items", {}).keys()


## The item's authored icon (64x64 at 2×), or null for an unmapped ID.
static func item_icon(id: String) -> Texture2D:
	return UiArt.item_icon(id)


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
static func kit_tiles(kit: String, world_size := Vector2i.ZERO) -> TileSet:
	var size := tile_size(kit)
	var atlas := TileSetAtlasSource.new()
	atlas.texture = load(KIT_SHEETS + kit + "_tiles.png")
	if world_size != Vector2i.ZERO and world_size != size:
		var sheet := atlas.texture.get_image()
		sheet.resize(sheet.get_width() * world_size.x / size.x,
			sheet.get_height() * world_size.y / size.y, Image.INTERPOLATE_NEAREST)
		atlas.texture = ImageTexture.create_from_image(sheet)
		size = world_size
	atlas.texture_region_size = size
	for frame_name: String in _map(KIT_SHEETS + kit + "_tiles.json")["frames"]:
		atlas.create_tile(kit_cell(kit, frame_name))
	var tiles := TileSet.new()
	tiles.tile_size = size
	tiles.add_source(atlas, 0)
	return tiles


## One state ("intact", "damaged" or "broken") of an environment prop sheet, or null.
static func prop_texture(prop: String, state: String) -> Texture2D:
	var path := PROPS + prop + ".png"
	if not ResourceLoader.exists(path) or state not in PROP_STATES:
		return null
	var sheet: Texture2D = load(path)
	return _cell(sheet, PROP_STATES.find(state), Vector2i(sheet.get_width() / PROP_STATES.size(), sheet.get_height()))


## One square cell of a damage overlay set (cracks, rubble, roots, tide, soot), or null.
static func overlay_texture(overlay: String, variant: int) -> Texture2D:
	var path := OVERLAYS + overlay + ".png"
	if not ResourceLoader.exists(path):
		return null
	var sheet: Texture2D = load(path)
	return _cell(sheet, variant, Vector2i(sheet.get_height(), sheet.get_height()))


static func _sprite_frames(sheet: Texture2D, size: Vector2i, anims: Dictionary) -> SpriteFrames:
	var frames := SpriteFrames.new()
	frames.remove_animation(&"default")
	for anim: String in anims:
		frames.add_animation(anim)
		frames.set_animation_speed(anim, 9.0 if anim.begins_with("run") else 6.0)
		frames.set_animation_loop(anim, anim == "idle" or anim.begins_with("walk") or anim.begins_with("run"))
		for index: int in anims[anim]:
			frames.add_frame(anim, _cell(sheet, index, size))
	return frames


static func _cell(sheet: Texture2D, index: int, size: Vector2i) -> Texture2D:
	if sheet == null or index < 0:
		return null
	var atlas := AtlasTexture.new()
	atlas.atlas = sheet
	atlas.region = Rect2(index * size.x, 0, size.x, size.y)
	atlas.filter_clip = true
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
