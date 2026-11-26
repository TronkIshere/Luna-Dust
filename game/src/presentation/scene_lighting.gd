class_name SceneLighting
extends RefCounted
## Light presentation shares the room geometry and sprite art, without modifying either.

const SHADOW_COLOUR := Color(0.024, 0.027, 0.029, 0.62)
static var _falloff: GradientTexture2D


static func occluder(bounds: Rect2) -> LightOccluder2D:
	var node := LightOccluder2D.new()
	var shape := OccluderPolygon2D.new()
	shape.polygon = PackedVector2Array([
		bounds.position, Vector2(bounds.end.x, bounds.position.y),
		bounds.end, Vector2(bounds.position.x, bounds.end.y),
	])
	node.occluder = shape
	return node


static func emission(id: String) -> PointLight2D:
	var color_hex: String = PhaseArt.table("emissions").get(PhaseArt.unit_id(id), "")
	if color_hex.is_empty():
		return null
	return point_light(Color(color_hex), 0.32)


static func point_light(color: Color, energy: float) -> PointLight2D:
	if _falloff == null:
		var ramp := Gradient.new()
		ramp.colors = PackedColorArray([Color.WHITE, Color(1, 1, 1, 0)])
		_falloff = GradientTexture2D.new()
		_falloff.gradient = ramp
		_falloff.fill = GradientTexture2D.FILL_RADIAL
		_falloff.fill_from = Vector2(0.5, 0.5)
		_falloff.fill_to = Vector2(1, 0.5)
		_falloff.width = 64
		_falloff.height = 64
	var light := PointLight2D.new()
	light.texture = _falloff
	light.color = color
	light.energy = energy
	return light
