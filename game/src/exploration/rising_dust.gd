extends Node2D
## Dust ascends the coastal fissure. Room topology is decided on Embark.

var clock := 0.0
var settled := false:
	set(value):
		settled = value
		queue_redraw()


func _process(delta: float) -> void:
	if not GameSettings.value("flicker_reduction"):
		clock = fmod(clock + delta, 24.0)
		queue_redraw()


func _draw() -> void:
	for index in range(7 if settled else 17):
		var lane := fposmod(float(index * 17), 44.0) - 22.0
		var rise := fposmod(float(index * 29) + clock * (3.0 if settled else 7.0), 75.0)
		var drift := roundf(sin(rise / 20.0 + index) * 5.0)
		var point := Vector2(lane + drift, -roundf(rise))
		var ink := Color("#5e8f8c") if index % 5 == 0 else Color("#2e4a48")
		draw_rect(Rect2(point, Vector2(2, 2) if index % 5 == 0 else Vector2.ONE), ink)
