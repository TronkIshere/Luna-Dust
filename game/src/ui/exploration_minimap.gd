extends Control
## Draws only rooms projected by the authority, without guessing links or hidden rooms.

var _cells: Array = []
var _current := ""


func present(cells: Array, current: String) -> void:
	_cells = cells.duplicate(true)
	_current = current
	queue_redraw()


func _draw() -> void:
	draw_rect(Rect2(Vector2.ZERO, size), Color("#151421"))
	if _cells.is_empty():
		return
	var low := _position(_cells[0])
	var high := low
	for cell: Dictionary in _cells:
		var point := _position(cell)
		low = low.min(point)
		high = high.max(point)
	var span := high - low
	var extent := size - Vector2(14, 14)
	var step := maxf(0.0, minf(16.0, minf(extent.x / maxf(1.0, span.x), extent.y / maxf(1.0, span.y))))
	var origin := (size - span * step) * 0.5
	var marker := maxf(2.0, minf(9.0, step - 2.0))
	for cell: Dictionary in _cells:
		var point := origin + (_position(cell) - low) * step
		var tile := Rect2((point - Vector2.ONE * marker * 0.5).round(), Vector2.ONE * marker)
		if cell["room_id"] == _current:
			draw_rect(tile, Color("#e9bb72"))
		elif cell["visited"]:
			draw_rect(tile, Color("#81999d"))
		else:
			draw_rect(tile, Color("#68747e"), false, 1.0)


func _position(cell: Dictionary) -> Vector2:
	return Vector2(float(cell["x"]), float(cell["y"]))
