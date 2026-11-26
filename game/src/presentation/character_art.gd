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
}


static func frames(unit_id: String, combat: bool) -> SpriteFrames:
	var id := unit_id.trim_prefix("canto1:")
	var role := id.get_slice("_", 0) if id.get_slice("_", 1).is_valid_int() and id.get_slice_count("_") == 2 else id
	match role:
		"knight": return KNIGHT_COMBAT if combat else KNIGHT_MAP
		"awakened": return AWAKENED_COMBAT if combat else AWAKENED_MAP
	return PhaseArt.frames(unit_id, "party", combat)


static func walk_clip(direction: Vector2) -> StringName:
	var octant := posmod(roundi(direction.angle() / (PI / 4.0)), MAP_DIRECTIONS.size())
	return StringName("walk_" + MAP_DIRECTIONS[octant])


static func is_combat_art(sprite: AnimatedSprite2D) -> bool:
	return sprite.sprite_frames in [KNIGHT_COMBAT, AWAKENED_COMBAT]


static func place_combat(sprite: AnimatedSprite2D, height: float, feet_y: float) -> void:
	var draw_scale := height / COMBAT_BODY_HEIGHT
	sprite.texture_filter = CanvasItem.TEXTURE_FILTER_NEAREST
	sprite.scale = Vector2.ONE * draw_scale
	sprite.offset = Vector2(0, feet_y / draw_scale - (244.0 - 128.0))


static func skill_clip(sprite: AnimatedSprite2D, skill_id: String) -> StringName:
	if sprite != null and is_combat_art(sprite):
		var clip: StringName = SKILL_CLIPS.get(skill_id.trim_prefix("canto1:"), &"")
		if sprite.sprite_frames.has_animation(clip):
			return clip
	return &"attack"
