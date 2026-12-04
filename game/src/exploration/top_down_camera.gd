class_name TopDownCamera
extends Camera2D


func _init() -> void:
	zoom = Vector2(1.5, 1.5)


func follow(target: Vector2, map_size: Vector2, right_margin := 0.0) -> void:
	var view := get_viewport_rect().size
	var available := (view - Vector2(right_margin, 0)).max(Vector2.ONE)
	var half_zoom := zoom * 2.0
	var inset := (available / half_zoom).min(map_size * 0.5)
	position = target.clamp(inset, map_size - inset) + (view - available) / half_zoom
	force_update_scroll()
