class_name CharacterArt
extends RefCounted
## Approved gothic comic SpriteFrames and their placement on the existing world grid.

const KNIGHT_MAP := preload("res://assets/art/characters/heroes/knight/knight_map.tres")
const KNIGHT_COMBAT := preload("res://assets/art/characters/heroes/knight/knight_combat.tres")
const AWAKENED_MAP := preload("res://assets/art/characters/heroes/awakened/awakened_map.tres")
const AWAKENED_COMBAT := preload("res://assets/art/characters/heroes/awakened/awakened_combat.tres")
const AWAKENED_WAKE := preload("res://assets/art/characters/base/awakened_wake.tres")
const BASE_CLASSES := ["rogue", "barber", "dustreader", "priestess"]
const GUEST_COMBAT := {
	"julian": preload("res://assets/art/characters/guests/julian.tres"),
	"alice": preload("res://assets/art/characters/guests/alice.tres"),
}
const SKILL_CONTACT_FRAME := 3
const MAP_DIRECTIONS := ["E", "SE", "S", "SW", "W", "NW", "N", "NE"]
const MAP_SCALE := 0.75
const MAP_BOSS_SCALE := 1.25
const COMBAT_BOSS_SCALE := 2.0
const COMBAT_SCALE := 1.3
const COMBAT_BODY_HEIGHT := 181.0
const PORTRAIT_FRAME_SIZE := 96
const RECRUIT_CLASSES := ["knight", "rogue", "barber", "dustreader", "priestess"]
const STORY_PORTRAITS := ["awakened", "julian", "alice"]
const STORY_EXPRESSIONS := ["steady", "strained", "afraid", "dying", "surprised", "doubtful"]
const MERCHANT_EXPRESSIONS := ["steady", "surprised", "doubtful"]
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
	var base := _portrait_id(unit_id)
	var recruit := _recruit_id(unit_id, base)
	var recruit_class := recruit.get_slice("_", 0)
	if recruit_class in RECRUIT_CLASSES and recruit in [recruit_class + "_r1", recruit_class + "_r2"]:
		var view := "combat" if combat else "walk"
		return load("res://assets/art/characters/recruits/%s/%s.tres" % [view, recruit])
	if combat:
		var guest: SpriteFrames = GUEST_COMBAT.get(base)
		if guest != null:
			return _with_cinematic_clips(guest, base)
	if base in BASE_CLASSES:
		var view := "combat" if combat else "walk"
		var art := load("res://assets/art/characters/base/%s/%s.tres" % [view, base]) as SpriteFrames
		return _with_cinematic_clips(art, "barber_surgeon" if base == "barber" else base) if combat else art
	match base:
		"knight": return UiArt.fighter_frames(base, KNIGHT_COMBAT) if combat else KNIGHT_MAP
		"awakened": return UiArt.fighter_frames(base, AWAKENED_COMBAT) if combat else AWAKENED_MAP
	return null


## Base actors use the reviewed cinematic body rows. Hires keep their own skill poses.
static func _with_cinematic_clips(art: SpriteFrames, role: String) -> SpriteFrames:
	if not art.has_meta(&"cinematic_clips_loaded"):
		UiArt.add_cinematic_clips(art, role)
		art.set_meta(&"cinematic_clips_loaded", true)
	return art


## #296 sheets begin with steady, strained, afraid and dying (D-47).
static func decision_portrait(unit_id: String, expression: int, projected_id := "") -> AtlasTexture:
	var base := _portrait_id(unit_id)
	var id := base if projected_id.is_empty() else _portrait_id(projected_id)
	if id == base:
		id = _recruit_id(unit_id, base)
	var role := id.get_slice("_", 0)
	if id not in STORY_PORTRAITS and (role not in RECRUIT_CLASSES or id not in [role, role + "_r1", role + "_r2"]):
		return null
	return _portrait_frame(id, expression)


static func dialogue_portrait(speaker: String, expression: String) -> AtlasTexture:
	var id := speaker.trim_prefix("canto1:spk_")
	if id == "merchant":
		return _portrait_frame(id, maxi(0, MERCHANT_EXPRESSIONS.find(expression)))
	if id in STORY_PORTRAITS:
		return _portrait_frame(id, maxi(0, STORY_EXPRESSIONS.find(expression)))
	return null


static func _portrait_frame(id: String, expression: int) -> AtlasTexture:
	var path := "res://assets/art/portraits/%s.png" % id
	if not ResourceLoader.exists(path, "Texture2D"):
		return null
	var atlas := AtlasTexture.new()
	atlas.atlas = load(path)
	atlas.region = Rect2(PORTRAIT_FRAME_SIZE * expression, 0, PORTRAIT_FRAME_SIZE, PORTRAIT_FRAME_SIZE)
	atlas.filter_clip = true
	return atlas


static func _recruit_id(unit_id: String, base: String) -> String:
	var suffix := unit_id.get_slice("_", unit_id.get_slice_count("_") - 1)
	# LocalSettlement keeps the four founders at ordinals 1–4 and allocates later hires from 5.
	if base in RECRUIT_CLASSES and suffix.is_valid_int() and int(suffix) >= 5:
		return base + "_r%d" % (1 + posmod(int(suffix) - 5, 2))
	return base


static func _portrait_id(unit_id: String) -> String:
	var prefix := unit_id.get_slice(":", 0)
	var id := unit_id.trim_prefix(prefix + ":") if prefix.is_valid_int() else unit_id
	id = id.trim_prefix("canto1:").replace("barber_surgeon", "barber")
	var suffix := id.get_slice("_", id.get_slice_count("_") - 1)
	if suffix.is_valid_int():
		id = id.trim_suffix("_" + suffix)
	return "knight" if id == "knight_heavy" else id


static func walk_clip(direction: Vector2, sheet: SpriteFrames = null) -> StringName:
	var octant := posmod(roundi(direction.angle() / (PI / 4.0)), MAP_DIRECTIONS.size())
	var clip := StringName("walk_" + MAP_DIRECTIONS[octant])
	if sheet == null or sheet.has_animation(clip):
		return clip
	if absf(direction.y) >= absf(direction.x):
		return &"walk_S" if direction.y >= 0.0 else &"walk_N"
	return &"walk_E" if direction.x >= 0.0 else &"walk_W"


static func is_combat_art(sprite: AnimatedSprite2D) -> bool:
	return sprite.has_meta(&"class_combat") or _uses_six_keys(sprite) or sprite.sprite_frames in [KNIGHT_COMBAT, AWAKENED_COMBAT]


static func place_combat(sprite: AnimatedSprite2D, height: float, feet_y: float) -> void:
	var draw_scale := height / COMBAT_BODY_HEIGHT
	sprite.texture_filter = CanvasItem.TEXTURE_FILTER_NEAREST
	sprite.scale = Vector2.ONE * draw_scale
	sprite.offset = Vector2(0, feet_y / draw_scale - (244.0 - 128.0))


static func frame_image(texture: Texture2D) -> Image:
	var atlas := texture as AtlasTexture
	var diffuse := atlas.atlas if atlas != null else texture
	if diffuse is CanvasTexture:
		diffuse = (diffuse as CanvasTexture).diffuse_texture
	var pixels := diffuse.get_image()
	return pixels.get_region(Rect2i(atlas.region)) if atlas != null else pixels


static func silhouette(texture: Texture2D) -> Rect2i:
	if not _silhouettes.has(texture):
		_silhouettes[texture] = frame_image(texture).get_used_rect()
	return _silhouettes[texture]


static func silhouette_extent(texture: Texture2D) -> float:
	var size := silhouette(texture).size
	return maxf(size.x, size.y)


static func place_map(sprite: AnimatedSprite2D) -> void:
	sprite.texture_filter = CanvasItem.TEXTURE_FILTER_NEAREST
	sprite.scale = Vector2.ONE * MAP_SCALE
	sprite.offset = Vector2(0, -26)


static func map_extent() -> float:
	return silhouette_extent(KNIGHT_MAP.get_frame_texture(&"walk_S", 0)) * MAP_SCALE


static func place_sprite(sprite: Node2D, texture: Texture2D, extent: float, feet_y: float,
		target_size := Vector2.ZERO) -> void:
	var bounds := silhouette(texture)
	var draw_scale := extent / maxf(1.0, maxf(bounds.size.x, bounds.size.y))
	sprite.texture_filter = CanvasItem.TEXTURE_FILTER_NEAREST
	sprite.scale = Vector2.ONE * draw_scale if target_size == Vector2.ZERO else target_size / Vector2(bounds.size).max(Vector2.ONE)
	sprite.set("offset", Vector2(0, feet_y / sprite.scale.y - (bounds.end.y - texture.get_height() * 0.5)))


static func rendered_extent(sprite: AnimatedSprite2D) -> float:
	var clip := CantoBossArt.idle(1) if sprite.has_meta(&"boss_type") else &"idle"
	return silhouette_extent(sprite.sprite_frames.get_frame_texture(clip, 0)) * sprite.scale.x


static func _uses_six_keys(sprite: AnimatedSprite2D) -> bool:
	if sprite == null or sprite.sprite_frames == null:
		return false
	var art := sprite.sprite_frames
	return art.has_meta(&"canto_skill_keys") or art in GUEST_COMBAT.values()


static func contact_frame(sprite: AnimatedSprite2D, clip: StringName) -> int:
	if _uses_six_keys(sprite) and sprite.sprite_frames.has_animation(clip):
		if sprite.sprite_frames.get_frame_count(clip) == 6:
			return SKILL_CONTACT_FRAME
	return 1


static func skill_clip(sprite: AnimatedSprite2D, skill_id: String) -> StringName:
	var id := StringName(skill_id.trim_prefix("canto1:"))
	if _uses_six_keys(sprite) and sprite.sprite_frames.has_animation(id):
		return id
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
