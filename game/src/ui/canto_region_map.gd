class_name CantoRegionMap
extends Control

const TITLE := preload("res://assets/fonts/heading_16.tres")
const SITES := {
	"canto1:z0_cliff_outcrop": Vector2(106, 120),
	"canto1:z1a_ruin_court": Vector2(248, 120),
	"canto1:z1b_fallen_shrine": Vector2(390, 120),
	"canto1:z1c_collapsed_corridor": Vector2(532, 120),
	"canto1:z2_hill_road": Vector2(532, 196),
	"canto1:z3_hill_foot": Vector2(390, 196),
	"canto1:z4_poor_quarter": Vector2(248, 196),
	"canto1:z5_guild_hall": Vector2(106, 196),
	"expedition": Vector2(248, 272),
}
const INK := Color("#cfc4ad")
const BRASS := Color("#d8af73")
const IRON := Color("#615747")

var location := ""
var _links: Array[PackedVector2Array] = []
var _names: Dictionary[String, Label] = {}
var _close := Button.new()
var _return_focus: Control


func _ready() -> void:
	size = Vector2(640, 360)
	mouse_filter = Control.MOUSE_FILTER_STOP
	var heading := _label("ui.region_map.title", Vector2(49, 39), 22)
	heading.add_theme_font_override("font", TITLE)
	_close.text = "ui.region_map.close"
	_close.position = Vector2(486, 40)
	_close.size = Vector2(103, 25)
	_close.focus_mode = Control.FOCUS_ALL
	_close.pressed.connect(_dismiss)
	add_child(_close)
	for id: String in SITES:
		var key := id.trim_prefix("canto1:")
		var center: Vector2 = SITES[id]
		var label_y := -32.0 if key == "z4_poor_quarter" else 9.0
		var label := _label("ui.region_map." + key, center + Vector2(-69, label_y), 12)
		label.size.x = 138
		label.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
		_names[id] = label
		if id == "expedition":
			continue
		var area: Variant = CantoMap.pack_file("maps/%s.json" % key)
		if not area is Dictionary:
			continue
		for exit: Dictionary in area["exits"].values():
			var target: String = exit["to"]
			if SITES.has(target) and (target == "expedition" or id < target):
				_links.append(PackedVector2Array([center, SITES[target]]))
	hide()


func open(site: String) -> void:
	location = site
	for id: String in _names:
		_names[id].add_theme_color_override("font_color", BRASS if id == location else INK)
	_return_focus = get_viewport().gui_get_focus_owner()
	show()
	_close.grab_focus()
	queue_redraw()


func _dismiss() -> void:
	hide()
	if is_instance_valid(_return_focus) and _return_focus.is_visible_in_tree():
		_return_focus.grab_focus()


func _input(event: InputEvent) -> void:
	if visible and (event.is_action_pressed("ui_cancel") or event.is_action_pressed("expedition_chart")):
		get_viewport().set_input_as_handled()
		_dismiss()


func _draw() -> void:
	draw_rect(Rect2(Vector2.ZERO, size), Color("#050505dc"))
	var panel := Rect2(30, 22, 580, 316)
	draw_rect(panel, Color("#191714"))
	draw_rect(panel, IRON, false, 1.0)
	draw_rect(panel.grow(-5), Color("#343028"), false, 1.0)
	draw_line(Vector2(49, 76), Vector2(591, 76), IRON, 1.0)
	for link: PackedVector2Array in _links:
		if link[0].x == link[1].x and link[1] != SITES["expedition"]:
			var bend := link[0].x + 62.0
			draw_polyline(PackedVector2Array([link[0], Vector2(bend, link[0].y),
				Vector2(bend, link[1].y), link[1]]), IRON, 2.0, true)
		else:
			draw_polyline(link, IRON, 2.0, true)
	for id: String in SITES:
		var at: Vector2 = SITES[id]
		var radius := 7.0 if id == location else 4.0
		var shape := PackedVector2Array([at + Vector2.UP * radius, at + Vector2.RIGHT * radius,
			at + Vector2.DOWN * radius, at + Vector2.LEFT * radius])
		draw_colored_polygon(shape, BRASS if id == location else INK)
		if id == location:
			draw_arc(at, 12.0, 0.0, TAU, 24, BRASS, 1.0, true)


func _label(key: String, at: Vector2, font_size: int) -> Label:
	var label := Label.new()
	label.text = key
	label.position = at
	label.mouse_filter = Control.MOUSE_FILTER_IGNORE
	label.add_theme_font_size_override("font_size", font_size)
	label.add_theme_color_override("font_color", INK)
	add_child(label)
	return label
