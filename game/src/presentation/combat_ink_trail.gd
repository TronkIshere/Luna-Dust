extends Node2D

const PALE := Color("#eadfc5")
const INK := Color("#100e13")
const RED := Color("#a73e3b")
const TOXIC := Color("#9ba746")
const TIDE := Color("#4ca9a5")
const PSYCHIC := Color("#96a8d8")

# Local coordinates. The stroke points right and tapers down into the contact point.
const STROKE := [Vector2(-92, -23), Vector2(-57, -28), Vector2(-31, -23),
	Vector2(-44, -18), Vector2(-10, -15), Vector2(21, -3), Vector2(8, 4),
	Vector2(-28, 4), Vector2(-45, 14), Vector2(-65, 15), Vector2(-42, 2), Vector2(-84, -2),
	Vector2(-59, -8)]
const EDGE := [Vector2(-80, -22), Vector2(-47, -24), Vector2(-13, -14), Vector2(15, -3),
	Vector2(-19, -2), Vector2(-49, 6), Vector2(-36, -2), Vector2(-63, -8)]
const CORE := [Vector2(-74, -21), Vector2(-40, -19), Vector2(-8, -10), Vector2(14, -3),
	Vector2(-21, -7), Vector2(-43, -12), Vector2(-37, -14)]
const WAVE := [Vector2(-95, 15), Vector2(-65, 2), Vector2(-42, -27), Vector2(-24, -34),
	Vector2(0, -27), Vector2(18, -10), Vector2(5, -20), Vector2(-15, -17), Vector2(-13, -6),
	Vector2(19, -2), Vector2(6, 9), Vector2(-39, 13), Vector2(-22, 16), Vector2(-59, 23)]
const FOAM := [Vector2(-66, 12), Vector2(-48, 1), Vector2(-34, -22), Vector2(-17, -27),
	Vector2(7, -16), Vector2(-17, -21), Vector2(-29, -13), Vector2(-22, -2),
	Vector2(14, 0), Vector2(-7, 8), Vector2(-46, 12)]
const RIFT := [Vector2(-96, 3), Vector2(-76, -11), Vector2(-70, -3), Vector2(-51, -24),
	Vector2(-46, -11), Vector2(-23, -24), Vector2(-23, -11), Vector2(14, -8), Vector2(5, 0),
	Vector2(-15, 0), Vector2(-23, 9), Vector2(-37, 0), Vector2(-53, 12), Vector2(-63, 2),
	Vector2(-73, 12)]
const RIFT_LIGHT := [Vector2(-89, 3), Vector2(-77, -5), Vector2(-71, 1), Vector2(-51, -16),
	Vector2(-47, -8), Vector2(-28, -17), Vector2(-24, -7), Vector2(8, -6), Vector2(-20, -1),
	Vector2(-30, 4), Vector2(-38, -2), Vector2(-55, 5), Vector2(-64, -1), Vector2(-73, 7)]
const THORN := [Vector2(-96, 13), Vector2(-76, -8), Vector2(-62, -9), Vector2(-51, -27),
	Vector2(-48, -10), Vector2(-22, -15), Vector2(-4, -23), Vector2(-9, -14), Vector2(16, -2),
	Vector2(-7, 0), Vector2(-21, 17), Vector2(-27, 4), Vector2(-56, 5), Vector2(-78, 19)]
const THORN_LIGHT := [Vector2(-87, 12), Vector2(-72, -4), Vector2(-53, -3), Vector2(-48, -15),
	Vector2(-46, -6), Vector2(-24, -11), Vector2(-7, -13), Vector2(12, -3), Vector2(-22, -4),
	Vector2(-55, 1), Vector2(-68, 1)]
const CHIP := [Vector2(-4, -4), Vector2(4, -3), Vector2(13, 0),
	Vector2(3, 2), Vector2(0, 5), Vector2(-3, 1)]


func fire(source: Vector2, contact: Vector2, family: String, heavy: bool, reduced: bool) -> void:
	add_to_group(&"combat_skill_fx")
	z_index = 12
	position = contact.round()
	rotation = (contact - source).angle()
	var tint := RED
	var width := 1.0
	var depth := 1.0
	match family:
		"pierce":
			depth = 0.49
		"blunt":
			width = 0.68
			depth = 1.40
		"sweep":
			depth = 1.28
		"poison":
			tint = TOXIC
			depth = 0.68
		"tide":
			tint = TIDE
			depth = 1.12
		"psychic":
			tint = PSYCHIC
			depth = 0.74
	var reaches := clampf(source.distance_to(contact) / 84.0, 0.64, 2.30)
	var stroke := Vector2(reaches * width, depth * (1.14 if heavy else 0.84))
	match family:
		"tide":
			_ink(WAVE, INK, stroke)
			_ink(WAVE, tint.darkened(0.35), stroke * Vector2(0.96, 0.85))
			_ink(FOAM, PALE.lerp(tint, 0.58), stroke)
		"psychic":
			_ink(RIFT, INK, stroke)
			_ink(RIFT_LIGHT, PALE.lerp(tint, 0.65), stroke)
			var echo := _ink(RIFT_LIGHT, tint.darkened(0.35), stroke * Vector2(0.78, 0.58))
			echo.position = Vector2(-11, 11)
		"poison":
			_ink(THORN, INK, stroke)
			_ink(THORN, tint.darkened(0.29), stroke * Vector2(0.94, 0.80))
			_ink(THORN_LIGHT, tint.lightened(0.26), stroke)
		_:
			_ink(STROKE, INK, stroke)
			_ink(EDGE, tint, stroke)
			_ink(CORE, PALE.lerp(tint, 0.26), stroke)
	var fade := create_tween()
	if not reduced:
		for index in (5 if heavy else 3):
			var shard := _ink(CHIP, tint.lerp(PALE, index * 0.13), Vector2.ONE)
			shard.rotation = -1.16 + index * 0.56
			var direction := Vector2.RIGHT.rotated(shard.rotation)
			shard.position = direction * 8.0
			fade.parallel().tween_property(shard, "position", direction * (24.0 + index * 4.0), 0.18)
	fade.parallel().tween_property(self, "modulate:a", 0.0, 0.16).set_delay(0.055)
	fade.chain().tween_callback(queue_free)


func _ink(points: Array, color: Color, stretch: Vector2) -> Polygon2D:
	var stroke := Polygon2D.new()
	stroke.polygon = PackedVector2Array(points)
	stroke.color = color
	stroke.scale = stretch
	add_child(stroke)
	return stroke
