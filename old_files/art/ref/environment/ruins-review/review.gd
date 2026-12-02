extends Node2D

const MAP_LAYERS := ["background", "flagstones", "foreground"]
const COMBAT_LAYERS := ["far_wall", "mid_props", "floor_strip", "foreground_frame"]
var _catalog: Array
var _canvas := Node2D.new()
var _stage := OptionButton.new()
var _view := OptionButton.new()
var _show_foreground := CheckButton.new()


func _ready() -> void:
	_catalog = JSON.parse_string(FileAccess.get_file_as_string("res://catalog.json"))
	add_child(_canvas)
	var toolbar := HBoxContainer.new()
	toolbar.position = Vector2(14, 14)
	add_child(toolbar)
	for entry: Dictionary in _catalog:
		_stage.add_item(entry["label"])
	_view.add_item("Sân combat")
	_view.add_item("Map khám phá")
	_view.add_item("Bộ tile 32×32")
	_stage.select(0)
	_view.select(0)
	_show_foreground.text = "Tiền cảnh"
	_show_foreground.button_pressed = true
	for control: Control in [_stage, _view, _show_foreground]:
		toolbar.add_child(control)
	_stage.item_selected.connect(_redraw.unbind(1))
	_view.item_selected.connect(_redraw.unbind(1))
	_show_foreground.toggled.connect(_redraw.unbind(1))
	_redraw()


func _redraw() -> void:
	for child in _canvas.get_children():
		_canvas.remove_child(child)
		child.queue_free()
	if _view.selected == 2:
		var atlas := _add_sprite("res://assets/ruins-tiles.png", Vector2(0, 120))
		atlas.scale = Vector2(2, 2)
		return
	var combat := _view.selected == 0
	var kind := "combat" if combat else "map"
	var entry: Dictionary = _catalog[_stage.selected]
	var path := "res://assets/%s/%s/" % [entry["id"], kind]
	var layers := COMBAT_LAYERS if combat else MAP_LAYERS
	var origin := Vector2(0, 62)
	if not combat:
		var map_texture := load(path + "background.png") as Texture2D
		origin = Vector2(32, roundf((384.0 - map_texture.get_height()) / 2.0) + 14.0)
	for layer: String in layers:
		if layer.begins_with("foreground") and not _show_foreground.button_pressed:
			continue
		var art := _add_sprite(path + layer + ".png", origin)
		art.z_index = 2 if layer.begins_with("foreground") else 0
	if combat:
		for i in range(2):
			var actor: String = ["knight", "awakened"][i]
			var draw_scale := 90.0 * 0.68 / 181.0 * 1.2
			var feet := Vector2(216 if i == 0 else 438, 222) + origin
			var sprite := _add_sprite("res://actors/%s_combat.png" % actor, feet - Vector2(128, 244) * draw_scale)
			sprite.scale = Vector2.ONE * draw_scale
			sprite.z_index = 1


func _add_sprite(path: String, position_px: Vector2) -> Sprite2D:
	var sprite := Sprite2D.new()
	sprite.texture = load(path)
	sprite.position = position_px
	sprite.centered = false
	_canvas.add_child(sprite)
	return sprite
