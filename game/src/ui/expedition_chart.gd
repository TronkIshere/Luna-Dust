extends Control
## The map shows the supplied chart or the player's own marks on the same sheet.

const INK := Color("#3e3a32")
const FAINT := Color("#6e6a5c")
const PARCHMENT := preload("res://assets/art/phase65/controls/expedition_parchment.png")
const PAPER_REGION := Rect2(23, 108, 1730, 668)
const ACCENT := Color("#8a5a2b")

var _rooms: Dictionary = {}
var _links: Array = []
var _last_mark := ""
var _points: Dictionary = {}
var _mark_size := Vector2.ZERO


func present(rooms: Dictionary, passages: Array, last_mark: String) -> void:
	_rooms = rooms
	_links = passages
	_last_mark = last_mark
	queue_redraw()


func _draw() -> void:
	texture_filter = CanvasItem.TEXTURE_FILTER_NEAREST
	draw_texture_rect_region(PARCHMENT, Rect2(Vector2.ZERO, size), PAPER_REGION)
	_points.clear()
	if _rooms.is_empty():
		return
	var lower := Vector2.INF
	var upper := -Vector2.INF
	for room: Dictionary in _rooms.values():
		var cell: Vector2 = room["point"]
		lower = lower.min(cell)
		upper = upper.max(cell)
	var span := (upper - lower).max(Vector2.ONE)
	var step := ((size - Vector2(74, 58)) / span).min(Vector2(39, 36))
	_mark_size = (step - Vector2(3, 3)).min(Vector2(21, 13)).max(Vector2(4, 4))
	for id: String in _rooms:
		var point: Vector2 = _rooms[id]["point"]
		_points[id] = (size * 0.5 + (point - (lower + upper) * 0.5) * step).round()
	for path: Array in _links:
		draw_line(_points[path[0]], _points[path[1]], FAINT, 1.5, true)
	var font := get_theme_default_font()
	for id: String in _points:
		var point: Vector2 = _points[id]
		var label: String = _rooms[id]["label"]
		var box := Rect2(point - _mark_size * 0.5, _mark_size)
		draw_rect(box, Color("#b7a07b") if id == _last_mark else Color("#d6c3a0"))
		draw_rect(box, ACCENT if id == _last_mark else INK, false)
		if step.x >= 18.0 and step.y >= 14.0:
			var width := font.get_string_size(label, HORIZONTAL_ALIGNMENT_LEFT, -1, 10).x
			draw_string(font, point + Vector2(-width * 0.5, 4), label, HORIZONTAL_ALIGNMENT_LEFT, -1, 10, INK)


func _get_tooltip(at_position: Vector2) -> String:
	for id: String in _points:
		var point: Vector2 = _points[id]
		if Rect2(point - _mark_size * 0.5, _mark_size).grow(1.0).has_point(at_position):
			return Localization.display(_rooms[id]["template"])
	return ""
