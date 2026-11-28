class_name SceneLighting
extends RefCounted

const PALETTE := preload("res://assets/art/palette.tres")
const ACTOR_SHADOW_MASK := 2
static var enabled := not OS.get_cmdline_user_args().has("--no-scene-lighting")
static var _falloff: GradientTexture2D


static func region(id: String) -> String:
	if id.contains("tide") or id.contains("grotto"):
		return "tidecaves"
	if id.contains("sanctuary") or id.contains("guild"):
		return "sanctuary"
	if id.contains("cliff") or id.contains("prologue"):
		return "cliff"
	return "ruins"


static func ambient(base: Color, room_region: String, brightness: float) -> Color:
	if not enabled:
		return Color.WHITE
	var colour: Color = PALETTE.get_meta("scene_tints")[room_region]
	var tint := Color.WHITE.lerp(colour, 0.12)
	return Color(base.r * tint.r * brightness, base.g * tint.g * brightness, base.b * tint.b * brightness)


static func material_colour(material: String, role: String) -> Color:
	return PALETTE.get_meta("material_ramps")[material][role]


static func source_colour(kind: String) -> Color:
	match kind:
		"moon": return material_colour("steel", "rim")
		"crystal": return material_colour("crystal", "glow")
		_: return material_colour("wood", "glow")


static func configure_point(light: PointLight2D, at: Vector2, diameter: float, casts_shadows: bool) -> void:
	if _falloff == null:
		var gradient := Gradient.new()
		gradient.colors = PackedColorArray([Color.WHITE, Color(1, 1, 1, 0)])
		_falloff = GradientTexture2D.new()
		_falloff.gradient = gradient
		_falloff.fill = GradientTexture2D.FILL_RADIAL
		_falloff.fill_from = Vector2(0.5, 0.5)
		_falloff.fill_to = Vector2(1.0, 0.5)
		_falloff.width = 128
		_falloff.height = 128
	light.texture = _falloff
	light.texture_scale = diameter / _falloff.width
	light.position = at
	light.height = 24.0
	light.shadow_enabled = casts_shadows
	light.shadow_color = Color(material_colour("stone", "shadow"), 0.48)
	light.shadow_filter = Light2D.SHADOW_FILTER_PCF5
	light.shadow_filter_smooth = 2.0
	light.shadow_item_cull_mask = 1 | ACTOR_SHADOW_MASK
	light.enabled = enabled


static func occluder(bounds: Rect2, mask := 1) -> LightOccluder2D:
	var node := LightOccluder2D.new()
	node.occluder_light_mask = mask
	node.sdf_collision = false
	var shape := OccluderPolygon2D.new()
	shape.polygon = PackedVector2Array([bounds.position, Vector2(bounds.end.x, bounds.position.y),
		bounds.end, Vector2(bounds.position.x, bounds.end.y)])
	node.occluder = shape
	return node


## A small ground-plane caster derived from an opaque resting frame. The actor receives the key above its feet.
static func actor_shadow(sprite: AnimatedSprite2D, texture: Texture2D) -> void:
	var caster := sprite.get_node_or_null("GroundCaster") as LightOccluder2D
	if texture == null:
		if caster != null:
			caster.hide()
		return
	var box := CharacterArt.silhouette(texture)
	var half_width := clampf(box.size.x * 0.18, 2.0, 19.0)
	var center := Vector2(float(box.get_center().x), float(box.end.y)) - texture.get_size() * 0.5
	if sprite.flip_h:
		center.x = -center.x
	if caster == null:
		caster = occluder(Rect2(-1.0, -2.0, 2.0, 4.0), ACTOR_SHADOW_MASK)
		caster.name = "GroundCaster"
		sprite.add_child(caster)
	caster.scale.x = half_width
	caster.position = center + sprite.offset
	caster.show()


static func prop_shadow(sprite: Sprite2D) -> void:
	var caster := sprite.get_node_or_null("FloorCaster") as LightOccluder2D
	var box := Rect2i() if sprite.texture == null else CharacterArt.frame_image(sprite.texture).get_used_rect()
	if not box.has_area():
		if caster != null:
			caster.hide()
		return
	if caster == null:
		caster = occluder(Rect2(-0.5, -1.0, 1.0, 2.0))
		caster.name = "FloorCaster"
		sprite.add_child(caster)
	caster.position = Vector2(box.get_center().x, box.end.y) + sprite.offset
	if sprite.centered:
		caster.position -= sprite.texture.get_size() * 0.5
	caster.scale.x = maxf(2.0, box.size.x * 0.65)
	caster.show()


static func energy(base: float, amplitude: float, time: float) -> float:
	if GameSettings.value("flicker_reduction"):
		return base
	return base * (1.0 + amplitude * sin(time * 9.0) + amplitude * 0.6 * sin(time * 23.7))
