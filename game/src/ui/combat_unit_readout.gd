extends Control

const STYLE := preload("res://src/ui/combat_hud_style.gd")

var _fighter: Dictionary
var _active := false
var _targetable := false
var _focused := false
var _tells: Array[String] = []
var _icons: Array[Texture2D] = []
var _status_count := 0
var _surface := STYLE.plate(Color("#121814"), STYLE.EDGE)


func _ready() -> void:
	name = "Readout"
	mouse_filter = Control.MOUSE_FILTER_PASS
	var unshaded := CanvasItemMaterial.new()
	unshaded.light_mode = CanvasItemMaterial.LIGHT_MODE_UNSHADED
	material = unshaded
	GameSettings.bus.changed.connect(_setting)


func update_fighter(fighter: Dictionary, full_name: String, active: bool, tells: Array[String]) -> void:
	_fighter = fighter
	_active = active
	_tells = tells
	tooltip_text = STYLE.inspection(fighter, full_name)
	for tell: String in _tells:
		tooltip_text += "\n" + tell
	_setting("colorblind_icons", null)


func target_state(targetable: bool, focused: bool) -> void:
	_targetable = targetable
	_focused = focused
	queue_redraw()


func _setting(key: String, _value: Variant) -> void:
	if key != "colorblind_icons" or _fighter.is_empty():
		return
	_icons.clear()
	var ids: Array = _fighter.get("statuses", []).map(func(status: Dictionary) -> String: return status["status_id"])
	if _fighter.get("last_breath", false):
		ids.push_front("last_breath")
	_status_count = ids.size()
	for id: String in ids.slice(0, 3):
		var icon := UiArt.texture("status_cb", id) if GameSettings.value("colorblind_icons") else null
		_icons.append(icon if icon != null else UiArt.texture("status", id))
	queue_redraw()


func _draw() -> void:
	if _fighter.is_empty():
		return
	var hp := int(_fighter["hp"])
	var cap := maxi(1, int(_fighter["max_hp"]))
	var fraction := clampf(float(hp) / float(cap), 0.0, 1.0)
	var health := STYLE.ENEMY if fraction <= 0.25 else STYLE.HEALTH
	var accent: Color = STYLE.ALLY if _fighter["side"] == "party" else STYLE.ENEMY
	var font := get_theme_default_font()
	draw_style_box(_surface, Rect2(Vector2.ZERO, size))
	draw_rect(Rect2(4, 5, size.x - 8, 5), Color("#31392f"))
	draw_rect(Rect2(4, 5, floorf((size.x - 8) * fraction), 5), health)
	if _active:
		draw_rect(Rect2(2, 1, size.x - 4, 2), STYLE.GOLD)
		draw_colored_polygon(PackedVector2Array([Vector2(size.x * 0.5 - 4, -4),
			Vector2(size.x * 0.5 + 4, -4), Vector2(size.x * 0.5, 1)]), STYLE.GOLD)
	if _targetable:
		for x: float in [1.0, size.x - 2.0]:
			var inward := 5.0 if x < 2.0 else -5.0
			draw_line(Vector2(x, 2), Vector2(x, size.y - 2), accent, 2.0 if _focused else 1.0)
			draw_line(Vector2(x, 2), Vector2(x + inward, 2), accent, 2.0 if _focused else 1.0)
			draw_line(Vector2(x, size.y - 2), Vector2(x + inward, size.y - 2), accent, 2.0 if _focused else 1.0)
	var hp_text := "×" if _fighter.get("dead", false) else "%d/%d" % [hp, int(_fighter["max_hp"])]
	draw_string(font, Vector2(0, 21), hp_text, HORIZONTAL_ALIGNMENT_CENTER, size.x, 10, STYLE.TEXT)
	if not _tells.is_empty():
		draw_string(font, Vector2(size.x - 10, 21), "!", HORIZONTAL_ALIGNMENT_LEFT, -1, 10, STYLE.GOLD)
	for i: int in _icons.size():
		var tile := Rect2(4 + i * 13, 24, 11, 11)
		if _icons[i] != null:
			draw_texture_rect(_icons[i], tile, false)
		else:
			draw_rect(tile.grow(-3.0), STYLE.GOLD)
	if _status_count > _icons.size():
		draw_string(font, Vector2(43, 34), "+%d" % (_status_count - _icons.size()),
			HORIZONTAL_ALIGNMENT_LEFT, -1, 10, STYLE.TEXT)
