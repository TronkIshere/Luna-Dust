class_name CharacterArt
extends RefCounted
## Approved gothic comic SpriteFrames and their placement on the existing world grid.

const KNIGHT_MAP := preload("res://assets/art/characters/d54/knight/knight_map.tres")
const KNIGHT_COMBAT := preload("res://assets/art/characters/d54/knight/knight_combat.tres")
const AWAKENED_MAP := preload("res://assets/art/characters/d54/awakened/awakened_map.tres")
const AWAKENED_COMBAT := preload("res://assets/art/characters/d54/awakened/awakened_combat.tres")
const MAP_DIRECTIONS := ["E", "SE", "S", "SW", "W", "NW", "N", "NE"]
const MAP_SCALE := 0.75
const COMBAT_BODY_HEIGHT := 181.0
const COMBAT_BOSS_SCALE := 2.0
const MAP_BOSS_SCALE := 1.25
static var _silhouettes: Dictionary[Texture2D, Rect2i] = {}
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
	"root_mother_corpse_pull": &"attack_alt",
	"moonwatch_beast_howl": &"attack_alt",
	"moonwatch_beast_pounce": &"attack_alt",
	"tide_eye_matriarch_high_tide": &"attack_alt",
	"tide_eye_matriarch_spring_tide": &"attack_alt",
	"tide_eye_matriarch_gaze": &"attack_alt",
	"tidewarden_undertow": &"attack_alt",
}


static func frames(unit_id: String, combat: bool) -> SpriteFrames:
	var recruit := PhaseArt.frames(unit_id, "recruits", combat)
	if recruit != null:
		return recruit
	var id := unit_id.trim_prefix("canto1:")
	var role := id.get_slice("_", 0) if id.get_slice("_", 1).is_valid_int() and id.get_slice_count("_") == 2 else id
	match role:
		"knight": return KNIGHT_COMBAT if combat else KNIGHT_MAP
		"awakened": return AWAKENED_COMBAT if combat else AWAKENED_MAP
	return PhaseArt.frames(unit_id, "party", combat)


static func walk_clip(direction: Vector2, sheet: SpriteFrames = null) -> StringName:
	var octant := posmod(roundi(direction.angle() / (PI / 4.0)), MAP_DIRECTIONS.size())
	var clip := StringName("walk_" + MAP_DIRECTIONS[octant])
	if sheet == null or sheet.has_animation(clip):
		return clip
	if absf(direction.y) >= absf(direction.x):
		return &"walk_S" if direction.y >= 0.0 else &"walk_N"
	return &"walk_E" if direction.x >= 0.0 else &"walk_W"


static func is_combat_art(sprite: AnimatedSprite2D) -> bool:
	var sheet := sprite.sprite_frames
	return sheet != null and sheet.has_animation(&"idle") \
		and sheet.get_frame_count(&"idle") > 0 and sheet.get_frame_texture(&"idle", 0).get_size() == Vector2(256, 256)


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


static func skill_clip(sprite: AnimatedSprite2D, skill_id: String) -> StringName:
	return skill_clip_for(sprite.sprite_frames if sprite != null else null, skill_id)


static func skill_clip_for(sheet: SpriteFrames, skill_id: String) -> StringName:
	if sheet != null:
		var token := skill_id.trim_prefix("canto1:")
		var clip: StringName = SKILL_CLIPS.get(token, StringName(token))
		if sheet.has_animation(clip):
			return clip
	return &"attack"
