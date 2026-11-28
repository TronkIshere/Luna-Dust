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
var _status_ids := PackedStringArray()
var _status_stacks: Dictionary = {}
var _fresh_statuses := PackedStringArray()
var _confirmed_hp := -1
var _confirmed_cap := 0
var _hp_tween: Tween
var _turn_tween: Tween
var _status_tween: Tween
var _target_tween: Tween
var _fill := 0.0:
	set(value):
		_fill = value
		queue_redraw()
var _trail := 0.0:
	set(value):
		_trail = value
		queue_redraw()
var _turn_emphasis := 0.0:
	set(value):
		_turn_emphasis = value
		queue_redraw()
var _status_emphasis := 0.0:
	set(value):
		_status_emphasis = value
		queue_redraw()
var _target_emphasis := 0.0:
	set(value):
		_target_emphasis = value
		queue_redraw()


func _ready() -> void:
	name = "Readout"
	mouse_filter = Control.MOUSE_FILTER_PASS
	var unshaded := CanvasItemMaterial.new()
	unshaded.light_mode = CanvasItemMaterial.LIGHT_MODE_UNSHADED
	material = unshaded
	GameSettings.bus.changed.connect(_setting)


func update_fighter(fighter: Dictionary, full_name: String, active: bool, tells: Array[String]) -> void:
	var first := _fighter.is_empty()
	_fighter = fighter
	if active and not _active and not first:
		_turn_tween = _pulse(_turn_tween, "_turn_emphasis", STYLE.TURN_SECONDS)
	_active = active
	_tells = tells
	tooltip_text = STYLE.inspection(fighter, full_name)
	for tell: String in _tells:
		tooltip_text += "\n" + tell
	_update_health()
	_update_status(first)
	queue_redraw()


func _update_health() -> void:
	var hp := int(_fighter["hp"])
	var cap := maxi(1, int(_fighter["max_hp"]))
	var dead: bool = _fighter.get("dead", false)
	if hp == _confirmed_hp and cap == _confirmed_cap and not dead:
		return
	var previous := _confirmed_hp
	var same_cap := cap == _confirmed_cap
	var ratio := clampf(float(hp) / cap, 0.0, 1.0)
	_confirmed_hp = hp
	_confirmed_cap = cap
	if _hp_tween != null:
		_hp_tween.kill()
	if not same_cap or dead or not STYLE.motion_enabled():
		_fill = ratio
		_trail = ratio
		return
	_hp_tween = create_tween().set_trans(Tween.TRANS_QUAD).set_ease(Tween.EASE_OUT)
	if hp < previous:
		_trail = maxf(_trail, _fill)
		_fill = ratio
		_hp_tween.tween_property(self, "_trail", ratio, STYLE.HP_SECONDS - 0.06).set_delay(0.06)
	else:
		_fill = minf(_fill, ratio)
		_trail = ratio
		_hp_tween.tween_property(self, "_fill", ratio, STYLE.HP_SECONDS)


func _update_status(first: bool) -> void:
	var ids := PackedStringArray()
	var stacks := {}
	if not _fighter.get("dead", false):
		if _fighter.get("last_breath", false):
			ids.append("last_breath")
			stacks["last_breath"] = 1
		for status: Dictionary in _fighter.get("statuses", []):
			var id: String = status["status_id"]
			ids.append(id)
			stacks[id] = int(status.get("stacks", 1))
	var fresh := PackedStringArray()
	for id: String in ids:
		if not _status_stacks.has(id) or stacks[id] > _status_stacks[id]:
			fresh.append(id)
	if ids != _status_ids:
		_status_ids = ids
		_refresh_icons()
	_status_stacks = stacks
	if not first and not fresh.is_empty():
		_fresh_statuses = fresh
		_status_tween = _pulse(_status_tween, "_status_emphasis", STYLE.STATUS_SECONDS)


func target_state(targetable: bool, focused: bool) -> void:
	if targetable == _targetable and focused == _focused:
		return
	if focused and not _focused:
		_target_tween = _pulse(_target_tween, "_target_emphasis", STYLE.TARGET_SECONDS)
	_targetable = targetable
	_focused = focused
	queue_redraw()


func _setting(key: String, _value: Variant) -> void:
	if _fighter.is_empty():
		return
	if key == "colorblind_icons":
		_refresh_icons()
		queue_redraw()
	elif key in ["reduced_combat_motion", "fast_combat", "flicker_reduction"]:
		if not STYLE.motion_enabled():
			if _hp_tween != null:
				_hp_tween.kill()
			_fill = clampf(float(_confirmed_hp) / _confirmed_cap, 0.0, 1.0)
			_trail = _fill
		if not STYLE.motion_enabled() or GameSettings.value("flicker_reduction"):
			for tween: Tween in [_turn_tween, _status_tween, _target_tween]:
				if tween != null:
					tween.kill()
			_turn_emphasis = 0.0
			_status_emphasis = 0.0
			_target_emphasis = 0.0


func _refresh_icons() -> void:
	_icons.clear()
	_status_count = _status_ids.size()
	for id: String in _status_ids.slice(0, 3):
		var icon := UiArt.texture("status_cb", id) if GameSettings.value("colorblind_icons") else null
		_icons.append(icon if icon != null else UiArt.texture("status", id))


func _pulse(previous: Tween, property: String, duration: float) -> Tween:
	if previous != null:
		previous.kill()
	if not STYLE.motion_enabled() or GameSettings.value("flicker_reduction"):
		set(property, 0.0)
		return null
	set(property, 1.0)
	var motion := create_tween()
	motion.tween_property(self, property, 0.0, duration)
	return motion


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
	if _trail > _fill:
		draw_rect(Rect2(4, 5, floorf((size.x - 8) * _trail), 5),
			STYLE.DAMAGE_TRAIL if _fill >= fraction else STYLE.HEAL_TRAIL)
	draw_rect(Rect2(4, 5, floorf((size.x - 8) * _fill), 5), health)
	if _active:
		draw_rect(Rect2(2, 1, size.x - 4, 2), STYLE.GOLD.lightened(_turn_emphasis * 0.23))
		draw_colored_polygon(PackedVector2Array([Vector2(size.x * 0.5 - 4, -4),
			Vector2(size.x * 0.5 + 4, -4), Vector2(size.x * 0.5, 1)]), STYLE.GOLD)
	if _targetable:
		if _focused:
			accent = accent.lightened(_target_emphasis * 0.21)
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
		if _status_emphasis > 0.0 and _status_ids[i] in _fresh_statuses:
			draw_rect(tile.grow(1.0), Color(STYLE.GOLD, 0.23 * _status_emphasis))
		if _icons[i] != null:
			draw_texture_rect(_icons[i], tile, false)
		else:
			draw_rect(tile.grow(-3.0), STYLE.GOLD)
	if _status_count > _icons.size():
		draw_string(font, Vector2(43, 34), "+%d" % (_status_count - _icons.size()),
			HORIZONTAL_ALIGNMENT_LEFT, -1, 10, STYLE.TEXT)
