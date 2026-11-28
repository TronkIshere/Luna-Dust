class_name CharacterArt
extends RefCounted
## Approved gothic comic SpriteFrames and their placement on the existing world grid.

const KNIGHT_MAP := preload("res://assets/art/characters/d54/knight/knight_map.tres")
const KNIGHT_COMBAT := preload("res://assets/art/characters/d54/knight/knight_combat.tres")
const AWAKENED_MAP := preload("res://assets/art/characters/d54/awakened/awakened_map.tres")
const AWAKENED_COMBAT := preload("res://assets/art/characters/d54/awakened/awakened_combat.tres")
const MAP_DIRECTIONS := ["E", "SE", "S", "SW", "W", "NW", "N", "NE"]
const MAP_SCALE := 0.75
const MAP_BOSS_SCALE := 1.25
const COMBAT_BOSS_SCALE := 2.0
const COMBAT_BODY_HEIGHT := 181.0
const PORTRAIT_FRAME_SIZE := 96
const DECISION_PORTRAITS := ["awakened", "julian", "alice", "knight", "rogue", "barber", "dustreader", "priestess"]
const SKILL_CLIPS := {
	"knight_strike": &"strike",
	"knight_interpose": &"interpose",
	"knight_bash": &"bash",
	"knight_rally": &"rally",
	"knight_brace": &"brace",
	"knight_oathblade": &"oathblade",
	"awakened_standing_cut": &"standing_cut",
	"awakened_forward_charge": &"forward_charge",
	"awakened_defensive_stance": &"defensive_stance",
	"awakened_command": &"command",
	"root_mother_uproot": &"phase_change",
	"moonwatch_beast_break_chain": &"phase_change",
	"tide_eye_matriarch_wake_eyes": &"phase_change",
	"tidewarden_shudder": &"phase_change",
}


static var _silhouettes: Dictionary = {}


static func frames(unit_id: String, combat: bool) -> SpriteFrames:
	var id := unit_id.trim_prefix("canto1:")
	var suffix := id.get_slice("_", id.get_slice_count("_") - 1)
	var role := id.trim_suffix("_" + suffix) if suffix.is_valid_int() else id
	match role:
		"knight": return UiArt.fighter_frames(role, KNIGHT_COMBAT) if combat else KNIGHT_MAP
		"awakened": return UiArt.fighter_frames(role, AWAKENED_COMBAT) if combat else AWAKENED_MAP
	return UiArt.fighter_frames(role) if combat else null


## #296 sheets begin with steady, strained, afraid and dying (D-47).
static func decision_portrait(unit_id: String, expression: int) -> AtlasTexture:
	var id := unit_id.trim_prefix("canto1:").replace("barber_surgeon", "barber")
	var suffix := id.get_slice("_", id.get_slice_count("_") - 1)
	if suffix.is_valid_int():
		id = id.trim_suffix("_" + suffix)
	if id == "knight_heavy":
		id = "knight"
	var role := id.get_slice("_", 0)
	if role not in DECISION_PORTRAITS or id not in [role, role + "_r1", role + "_r2"]:
		return null
	var path := "res://assets/art/portraits/%s.png" % id
	if not ResourceLoader.exists(path, "Texture2D"):
		return null
	var atlas := AtlasTexture.new()
	atlas.atlas = load(path)
	atlas.region = Rect2(PORTRAIT_FRAME_SIZE * expression, 0, PORTRAIT_FRAME_SIZE, PORTRAIT_FRAME_SIZE)
	atlas.filter_clip = true
	return atlas


static func walk_clip(direction: Vector2, sheet: SpriteFrames = null) -> StringName:
	var octant := posmod(roundi(direction.angle() / (PI / 4.0)), MAP_DIRECTIONS.size())
	var clip := StringName("walk_" + MAP_DIRECTIONS[octant])
	if sheet == null or sheet.has_animation(clip):
		return clip
	if absf(direction.y) >= absf(direction.x):
		return &"walk_S" if direction.y >= 0.0 else &"walk_N"
	return &"walk_E" if direction.x >= 0.0 else &"walk_W"


static func is_combat_art(sprite: AnimatedSprite2D) -> bool:
	return sprite.has_meta(&"class_combat") or sprite.sprite_frames in [KNIGHT_COMBAT, AWAKENED_COMBAT]


static func place_combat(sprite: AnimatedSprite2D, height: float, feet_y: float) -> void:
	var draw_scale := height / COMBAT_BODY_HEIGHT
	sprite.texture_filter = CanvasItem.TEXTURE_FILTER_NEAREST
	sprite.scale = Vector2.ONE * draw_scale
	sprite.offset = Vector2(0, feet_y / draw_scale - (244.0 - 128.0))


static func silhouette(texture: Texture2D) -> Rect2i:
	if not _silhouettes.has(texture):
		var atlas := texture as AtlasTexture
		var diffuse := atlas.atlas if atlas != null else texture
		if diffuse is CanvasTexture:
			diffuse = (diffuse as CanvasTexture).diffuse_texture
		var pixels := diffuse.get_image()
		if atlas != null:
			pixels = pixels.get_region(Rect2i(atlas.region))
		_silhouettes[texture] = pixels.get_used_rect()
	return _silhouettes[texture]


static func silhouette_extent(texture: Texture2D) -> float:
	var size := silhouette(texture).size
	return maxf(size.x, size.y)


static func map_extent() -> float:
	return silhouette_extent(KNIGHT_MAP.get_frame_texture(&"walk_S", 0)) * MAP_SCALE


static func place_sprite(sprite: Node2D, texture: Texture2D, extent: float, feet_y: float) -> void:
	var draw_scale := extent / maxf(1.0, silhouette_extent(texture))
	sprite.texture_filter = CanvasItem.TEXTURE_FILTER_NEAREST
	sprite.scale = Vector2.ONE * draw_scale
	sprite.set("offset", Vector2(0, feet_y / draw_scale - (silhouette(texture).end.y - texture.get_height() * 0.5)))


static func rendered_extent(sprite: AnimatedSprite2D) -> float:
	return silhouette_extent(sprite.sprite_frames.get_frame_texture(&"idle", 0)) * sprite.scale.x


static func skill_clip(sprite: AnimatedSprite2D, skill_id: String) -> StringName:
	if sprite != null and sprite.sprite_frames != null:
		var key := skill_id.trim_prefix("canto1:")
		var clip: StringName = SKILL_CLIPS.get(key, key)
		if sprite.get_meta(&"phase_idle", &"") == &"idle_phase_2":
			var variant := StringName(str(clip) + "_phase_2")
			if sprite.sprite_frames.has_animation(variant):
				return variant
		if sprite.sprite_frames.has_animation(clip):
			return clip
		if sprite.sprite_frames.has_animation(&"attack"):
			return &"attack"
		if key in ["julian_cover", "priestess_benediction"] and sprite.sprite_frames.has_animation(&"guard"):
			return &"guard"
	return &"attack"
