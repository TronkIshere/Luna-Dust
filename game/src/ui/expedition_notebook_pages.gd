extends Control

signal requested(action: String, value: Variant)

const STYLE := preload("res://src/ui/combat_hud_style.gd")
const CHART := preload("res://src/ui/expedition_chart.gd")
const LAMP := preload("res://assets/art/environment/props/hanging_lamp.png")
const PREFIX := "ui.notebook."
const GROUPS := ["all", "food", "medicine", "light", "tools", "loot"]
const GROUP_ICONS := ["ration", "bandage", "lantern_oil", "tool"]
const ALERT := Color("#b5483a")
const CELLS := preload("res://src/exploration/exploration_projection.gd").PACK_CAPACITY
const REFUEL_LIGHT := 25
const RETREAT_MS := 1000
const MAP_BOX := Rect2(426, 182, 203, 166)

var map_open := false
var _tab := 0
var _model := {}
var _party: Array = []
var _entries: Array = []
var _filter := "all"
var _indices: Array[int] = []
var _counts: Dictionary = {}
var _member_id := ""
var _groups: Array[Button] = []
var _cells: Array[Button] = []
var _recipients: Array[Button] = []
var _buttons: Dictionary[String, Button] = {}
var _paper: CHART
var _description: Label
var _hold_at := -1


func _ready() -> void:
	texture_filter = CanvasItem.TEXTURE_FILTER_NEAREST
	for group: String in GROUPS:
		_groups.append(_button(Rect2(), _set_filter.bind(group)))
	for index in CELLS:
		_cells.append(_button(_cell(index), _select_cell.bind(index)))
	for index in 4:
		_recipients.append(_button(_receiver_box(index), _select_receiver.bind(index)))
	_buttons["paper"] = _button(Rect2(260, 190, 53, 18), _send.bind("paper"))
	_buttons["use"] = _button(Rect2(354, 318, 128, 18), _use)
	_buttons["discard"] = _button(Rect2(552, 318, 77, 18), _send.bind("discard"))
	_buttons["actor"] = _button(Rect2(64, 182, 102, 18), _send.bind("actor"))
	_buttons["context"] = _button(Rect2(271, 182, 139, 18), _send.bind("context"))
	_buttons["oil"] = _button(_action_box(0), _send.bind("use_oil"))
	_buttons["drop"] = _button(_action_box(1), _send.bind("discard"))
	_buttons["retreat"] = _button(_action_box(2), func() -> void: pass)
	_buttons["retreat"].button_down.connect(_begin_retreat)
	_buttons["retreat"].button_up.connect(cancel_retreat)
	_buttons["retreat"].mouse_exited.connect(cancel_retreat)
	_buttons["map"] = _button(Rect2(576, 161, 53, 18), _toggle_map)
	_buttons["record"] = _button(Rect2(436, 321, 180, 19), _send.bind("record"))
	_paper = CHART.new()
	_paper.position = MAP_BOX.position + Vector2(6, 6)
	_paper.size = Vector2(191, 126)
	_paper.mouse_filter = Control.MOUSE_FILTER_PASS
	add_child(_paper)
	move_child(_paper, 0)
	_description = Label.new()
	_description.position = Vector2(354, 108)
	_description.size = Vector2(270, 42)
	_description.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	_description.max_lines_visible = 3
	_description.text_overrun_behavior = TextServer.OVERRUN_TRIM_ELLIPSIS
	_description.add_theme_color_override("font_color", STYLE.MUTED)
	_description.add_theme_font_override("font", STYLE.BODY_FONT)
	_description.add_theme_font_size_override("font_size", 17)
	_description.mouse_filter = Control.MOUSE_FILTER_IGNORE
	add_child(_description)
	visibility_changed.connect(cancel_retreat)
	set_process(false)


func present(tab: int, party: Array, data: Dictionary) -> void:
	if tab != _tab or data.get("locked", false):
		cancel_retreat()
	_tab = tab
	_party = party
	_model = data
	_entries = data["entries"]
	visible = tab != 0
	if data["chart_mode"] == "none":
		map_open = false
	if not party.any(func(member: Dictionary) -> bool: return member["id"] == _member_id):
		_member_id = party[0]["id"] if not party.is_empty() else ""
	_refresh()


func _refresh() -> void:
	var pack_open := _tab == 1
	var trip_open := _tab == 2
	var unlocked: bool = not _model["locked"]
	_counts = {"all": _entries.size()}
	_indices.clear()
	for index in _entries.size():
		var group: String = _entries[index]["group"]
		_counts[group] = int(_counts.get(group, 0)) + 1
		if _filter == "all" or _filter == group:
			_indices.append(index)
	var x := 14.0
	for index in GROUPS.size():
		var group: String = GROUPS[index]
		var count := int(_counts.get(group, 0))
		var label := "%s %d" % [tr(PREFIX + group), count]
		var width := minf(50, ceilf(STYLE.BODY_FONT.get_string_size(label, HORIZONTAL_ALIGNMENT_LEFT, -1, 17).x) + 10)
		var button := _groups[index]
		button.position = Vector2(x, 58)
		button.size = Vector2(width, 15)
		_show(button, pack_open and (index == 0 or count > 0 or _filter == group), label)
		if button.visible:
			x += width + 3
	for index in CELLS:
		var item_index := _indices[index] if index < _indices.size() else -1
		var label := str(_entries[item_index]["name"]) if item_index >= 0 else tr("ui.explore.empty_slot")
		_show(_cells[index], pack_open, label, unlocked and item_index >= 0)
		if item_index >= 0:
			_cells[index].tooltip_text = str(_entries[item_index].get("tip", label))
	var item: Dictionary = _model["item"]
	var selectable: bool = not item.is_empty() and item.get("recipients", false)
	var eligible: Array = item.get("eligible", [])
	if selectable and not eligible.is_empty() and _member_id not in eligible:
		_member_id = eligible.front()
	for index in 4:
		var label := RankedArena.short_name(_party[index]["id"]) if index < _party.size() else ""
		_show(_recipients[index], pack_open and selectable and index < _party.size(), label,
			unlocked and index < _party.size() and _party[index]["id"] in eligible)
	var map_available: bool = _model["chart_mode"] != "none"
	_show(_buttons["paper"], pack_open and map_available, tr(PREFIX + "open"))
	_show(_buttons["use"], pack_open and not item.is_empty() and item.has("use_label"),
		_use_label(), unlocked and item.get("can_use", false))
	var can_drop: bool = unlocked and _model["can_discard"]
	_show(_buttons["discard"], pack_open, tr(PREFIX + "discard"), can_drop)
	_show(_buttons["actor"], trip_open, tr(PREFIX + "acting") + " " + _model["actor"], unlocked)
	_show(_buttons["context"], trip_open and _model["context"], tr(PREFIX + "room_actions"), unlocked)
	_show(_buttons["oil"], trip_open, tr(PREFIX + "refuel"), unlocked and _model["can_oil"])
	_show(_buttons["drop"], trip_open, tr(PREFIX + "discard"), can_drop)
	_show(_buttons["retreat"], trip_open, tr(PREFIX + "hold"), unlocked and _model["can_retreat"])
	_show(_buttons["map"], trip_open and map_available, tr(PREFIX + ("fold" if map_open else "open")))
	_show(_buttons["record"], trip_open and map_open and _model["chart_mode"] == "sketch",
		tr("ui.explore.chart_record"), unlocked and _model["can_record"])
	_paper.visible = trip_open and map_open and map_available
	if _paper.visible:
		var chart: Dictionary = _model["chart"]
		_paper.present(chart["rooms"], chart["links"], chart["mark"])
	_description.visible = pack_open and not item.is_empty()
	_description.text = item.get("description", "")
	_description.tooltip_text = _description.text
	queue_redraw()


func _button(box: Rect2, action: Callable) -> Button:
	var button := Button.new()
	button.position = box.position
	button.size = box.size
	var empty := StyleBoxEmpty.new()
	for state: String in ["normal", "pressed", "hover", "disabled"]:
		button.add_theme_stylebox_override(state, empty)
	button.add_theme_stylebox_override("focus", STYLE.plate(Color.TRANSPARENT, STYLE.GOLD_TEXT))
	button.pressed.connect(action)
	add_child(button)
	return button


func _show(button: Button, shown: bool, label: String, enabled := true) -> void:
	button.visible = shown
	button.disabled = not enabled
	button.accessibility_name = label
	button.tooltip_text = label


func focus_pack() -> void:
	if not _indices.is_empty() and not _model["locked"]:
		var index := _indices.find(int(_model["slot"]))
		_cells[maxi(index, 0)].grab_focus()


func menu_position(kind: String) -> Vector2i:
	var anchor := _buttons["use" if kind == "field" else kind].get_global_rect()
	return Vector2i(anchor.position.x, anchor.end.y + 2)


func _notification(what: int) -> void:
	if what == NOTIFICATION_APPLICATION_FOCUS_OUT:
		cancel_retreat()


func handle_key(event: InputEvent) -> bool:
	if not is_visible_in_tree() or _tab == 0 or event.is_echo():
		return false
	if _tab == 2:
		if event.is_action_pressed("expedition_chart") and _model["chart_mode"] != "none":
			_toggle_map()
			return true
		if map_open and event.is_action_pressed("expedition_record"):
			_send("record")
			return true
		if map_open and event.is_action_pressed("ui_cancel"):
			_toggle_map()
			return true
	if not event is InputEventKey:
		return false
	if _tab == 2 and event.physical_keycode == KEY_R:
		if event.pressed:
			_begin_retreat()
		else:
			cancel_retreat()
		return true
	if not event.pressed:
		return false
	match event.physical_keycode:
		KEY_X:
			if _model["can_discard"]:
				_send("discard")
		KEY_U:
			if _tab != 1:
				return false
			_use()
		KEY_O:
			if _tab != 2:
				return false
			_send("use_oil")
		_:
			return false
	return true


func _toggle_map() -> void:
	if _model["chart_mode"] != "none":
		map_open = not map_open
		_refresh()


func _set_filter(group: String) -> void:
	_filter = group
	_refresh()


func _select_cell(index: int) -> void:
	if index < _indices.size():
		_send("select_item", _indices[index])


func _select_receiver(index: int) -> void:
	if index < _party.size():
		_member_id = _party[index]["id"]
		_refresh()


func _send(action: String, value: Variant = null) -> void:
	if not _model.get("locked", true):
		requested.emit(action, value)


func _use() -> void:
	if _model["item"].get("can_use", false):
		_send("use", _member_id)


func _use_label() -> String:
	var item: Dictionary = _model["item"]
	if item.get("can_use", false) and item.get("recipients", false) and not _member_id.is_empty():
		return tr(PREFIX + "use_on") % RankedArena.short_name(_member_id)
	return item.get("use_label", "")


func _begin_retreat() -> void:
	if _tab == 2 and not _buttons["retreat"].disabled and _hold_at < 0:
		_hold_at = Time.get_ticks_msec()
		set_process(true)


func cancel_retreat() -> void:
	if _hold_at < 0:
		return
	_hold_at = -1
	set_process(false)
	queue_redraw()


func _process(_delta: float) -> void:
	if _hold_at >= 0 and Time.get_ticks_msec() - _hold_at >= RETREAT_MS:
		cancel_retreat()
		_send("desperate_retreat")
	queue_redraw()


func _draw() -> void:
	if _model.is_empty():
		return
	if _tab == 1:
		_draw_pack()
	elif _tab == 2:
		_draw_expedition()


func _draw_pack() -> void:
	_divider(344, 34, 349)
	_heading("all_pack", 14, 43, 320)
	_right("%d / %d  %s" % [_entries.size(), CELLS, tr(PREFIX + "full") if _entries.size() == CELLS else ""],
		Rect2(218, 34, 115, 17), STYLE.GOLD_TEXT, 18)
	_segments(Rect2(14, 50, 319, 2), _entries.size(), CELLS, STYLE.STRESS)
	for index in GROUPS.size():
		if not _groups[index].visible:
			continue
		var active: bool = GROUPS[index] == _filter
		var box := _groups[index].get_rect()
		_plate(box, STYLE.SURFACE, STYLE.GOLD if active else STYLE.RULE)
		_text(_groups[index].accessibility_name, box.grow(-2), STYLE.TEXT if active else STYLE.MUTED, 17, HORIZONTAL_ALIGNMENT_CENTER)
	for index in CELLS:
		var item_index := _indices[index] if index < _indices.size() else -1
		var active: bool = item_index >= 0 and item_index == _model["slot"]
		var box := _cell(index)
		_plate(box, STYLE.SURFACE if item_index >= 0 else STYLE.INK, STYLE.GOLD if active else STYLE.RULE)
		if active:
			draw_rect(box.grow(-2), Color("#6b5a30"), false)
		if item_index >= 0:
			var item: Dictionary = _entries[item_index]
			_icon(item["icon"], Rect2(box.position + Vector2(9, 6), Vector2(20, 22)))
			draw_rect(Rect2(box.position + Vector2(3, 33), Vector2(3, 3)), _group_color(item["group"]))
			if int(item["quantity"]) > 1:
				_right(str(item["quantity"]), Rect2(box.position + Vector2(13, 25), Vector2(21, 12)), STYLE.TEXT, 14)
	_heading("key_items", 14, 178, 320)
	_plate(Rect2(14, 186, 320, 29), STYLE.SURFACE)
	_map_icon(Vector2(19, 191))
	_text(tr(PREFIX + ("paper_map" if _buttons["paper"].visible else "no_map")),
		Rect2(47, 186, 208, 16), STYLE.TEXT, 18)
	if _buttons["paper"].visible:
		_text(tr(PREFIX + "no_slot"), Rect2(47, 201, 190, 13), STYLE.MUTED, 15)
		_key_button(_buttons["paper"].get_rect(), "M", tr(PREFIX + "open"))
	_heading("how_to", 14, 235, 320)
	for index in 3:
		STYLE.draw_diamond(self, Vector2(18, 248 + 15 * index), STYLE.EDGE, 2)
		_text(tr(PREFIX + ["pick_hint", "field_hint", "full_hint"][index]),
			Rect2(25, 240 + 15 * index, 309, 15), STYLE.MUTED, 16)
	_draw_item()


func _draw_item() -> void:
	var item: Dictionary = _model["item"]
	if item.is_empty():
		_heading("effect", 354, 44, 274)
		_text(tr("ui.explore.select_item"), Rect2(354, 53, 270, 24), STYLE.MUTED, 17)
		return
	var box := Rect2(354, 34, 44, 44)
	_plate(box, STYLE.SURFACE, STYLE.EDGE)
	_icon(item.get("icon"), box.grow(-9))
	_text(str(item["name"]), Rect2(405, 31, 222, 24), STYLE.TEXT, 27, HORIZONTAL_ALIGNMENT_LEFT, STYLE.TITLE_FONT)
	_text(str(item["summary"]), Rect2(405, 51, 222, 17), STYLE.MUTED, 17)
	_text(str(item["slot_note"]), Rect2(405, 65, 222, 14), STYLE.MUTED, 15)
	_heading("effect", 354, 96, 274)
	var x := 354.0
	var y := 151.0
	for effect: String in item["effects"]:
		var width := minf(209, ceilf(STYLE.BODY_FONT.get_string_size(effect, HORIZONTAL_ALIGNMENT_LEFT, -1, 16).x) + 12)
		if x + width > 629:
			x = 354
			y += 14
		if y >= 182:
			break
		var badge := Rect2(x, y, width, 13)
		_plate(badge, STYLE.SURFACE)
		_text(effect, badge.grow(-2), STYLE.TEXT, 15, HORIZONTAL_ALIGNMENT_CENTER)
		x += width + 5
	if item.get("recipients", false):
		_heading("recipient", 354, 183, 274)
		for index in mini(4, _party.size()):
			var member: Dictionary = _party[index]
			var selected: bool = member["id"] == _member_id
			var can_receive: bool = member["id"] in item["eligible"]
			var portrait := CharacterArt.decision_portrait(RankedArena.character_id(member["id"]), 0)
			var card := _receiver_box(index)
			_plate(card, STYLE.SURFACE, STYLE.GOLD if selected and item["can_use"] else STYLE.RULE)
			_icon(portrait, Rect2(card.position + Vector2(18, 3), Vector2(25, 25)))
			STYLE.draw_vital(self, Rect2(card.position + Vector2(5, 30), Vector2(54, 3)),
				int(member["hp"]), int(member["max_hp"]))
			_text(RankedArena.short_name(member["id"]), Rect2(card.position + Vector2(0, 40), Vector2(65, 13)),
				STYLE.TEXT if can_receive else STYLE.MUTED, 15, HORIZONTAL_ALIGNMENT_CENTER)
	_text(str(item.get("use_hint", "")), Rect2(354, 252, 274, 20), STYLE.GOLD_TEXT, 16)
	if _buttons["use"].visible:
		_key_button(_buttons["use"].get_rect(), "U", _use_label(), STYLE.GOLD_TEXT if item["can_use"] else STYLE.MUTED)
	_key_button(_buttons["discard"].get_rect(), "X", tr(PREFIX + "discard"), ALERT if _model["can_discard"] else STYLE.MUTED)


func _draw_expedition() -> void:
	_plate(Rect2(12, 36, 617, 19), STYLE.SURFACE)
	STYLE.draw_diamond(self, Vector2(22, 45), STYLE.GOLD, 3)
	_text(tr(PREFIX + "objective"), Rect2(30, 36, 72, 18), STYLE.GOLD_TEXT, 17)
	_text(_model["objective"], Rect2(105, 36, 516, 18), STYLE.TEXT, 17)
	_draw_trip_cards()
	_divider(419, 162, 349)
	_heading("actions", 12, 174, 399)
	_text(tr(PREFIX + "acting"), Rect2(12, 182, 49, 18), STYLE.MUTED, 16)
	_key_button(_buttons["actor"].get_rect(), "›", _model["actor"], STYLE.GOLD_TEXT)
	if _buttons["context"].visible:
		_key_button(_buttons["context"].get_rect(), "›", tr(PREFIX + "room_actions"))
	_draw_action(0, "refuel", tr(PREFIX + "oil_left") % int(_model["oil"]), "O", _model["can_oil"], "lantern_oil")
	if _model["can_oil"]:
		var next: int = mini(100, int(_model["light"]) + REFUEL_LIGHT)
		_text("%d → %d  %s" % [_model["light"], next, tr("ui.combat.light." + RankedArena.light_band(next))],
			Rect2(250, 211, 121, 14), STYLE.HEAL_PREVIEW, 16)
		_meter(Rect2(250, 231, 92, 3), float(next) / 100.0, STYLE.HEAL_PREVIEW)
		draw_rect(Rect2(250, 231, floorf(92.0 * float(_model["light"]) / 100.0), 3), STYLE.GOLD)
	_draw_action(1, "discard", str(_model["drop_hint"]), "X", _model["can_discard"])
	_draw_action(2, "retreat", tr(PREFIX + "retreat_hint"), "R", _model["can_retreat"])
	_text(tr(PREFIX + "hold_hint"), Rect2(12, 333, 399, 14), STYLE.MUTED, 15)
	_heading("map", 426, 174, 203)
	_plate(MAP_BOX, STYLE.INK)
	if not _paper.visible:
		_map_icon(Vector2(517, 238))
		_text(tr(PREFIX + ("map_folded" if _buttons["map"].visible else "no_map")),
			Rect2(436, 269, 183, 19), STYLE.MUTED, 17, HORIZONTAL_ALIGNMENT_CENTER)
	if _buttons["map"].visible:
		_key_button(_buttons["map"].get_rect(), "M", tr(PREFIX + ("fold" if map_open else "open")))
	if _buttons["record"].visible:
		_key_button(_buttons["record"].get_rect(), "G", tr(PREFIX + "record"))


func _draw_trip_cards() -> void:
	for index in 3:
		var x := 12 + index * 208
		_plate(Rect2(x, 62, 201, 94), STYLE.SURFACE)
		_text(tr(PREFIX + ["lantern", "food", "all_pack"][index]).to_upper(), Rect2(x + 7, 63, 187, 17), STYLE.MUTED, 17)
	_icon(LAMP, Rect2(20, 82, 18, 23), Rect2(6, 25, 21, 39))
	_text(str(_model["light"]), Rect2(44, 78, 32, 25), STYLE.GOLD_TEXT, 29, HORIZONTAL_ALIGNMENT_LEFT, STYLE.TITLE_FONT)
	_text(_model["light_band"], Rect2(77, 85, 63, 18), STYLE.TEXT, 16)
	_right(tr(PREFIX + "oil_count") % int(_model["oil"]), Rect2(137, 86, 68, 18), STYLE.MUTED, 16)
	_meter(Rect2(20, 118, 184, 4), float(_model["light"]) / 100.0, STYLE.GOLD)
	for index in 4:
		var band: String = ["pitch", "dark", "dim", "bright"][index]
		_text(tr(PREFIX + "pitch" if index == 0 else "ui.combat.light." + band), Rect2(20 + index * 46, 126, 46, 18),
			STYLE.TEXT if band == _model["band_id"] else STYLE.MUTED, 15, HORIZONTAL_ALIGNMENT_CENTER)
	_text(str(int(_model["meal"])), Rect2(228, 78, 17, 26), STYLE.TEXT, 29, HORIZONTAL_ALIGNMENT_LEFT, STYLE.TITLE_FONT)
	_text(tr(PREFIX + "next_meal"), Rect2(245, 85, 169, 18), STYLE.MUTED, 16)
	_segments(Rect2(228, 110, 184, 6), int(_model["meal"]), 6, STYLE.STRESS)
	_icon(PlaceholderArt.item_icon("ration"), Rect2(228, 126, 14, 13))
	_text(tr(PREFIX + "rations"), Rect2(247, 124, 74, 17), STYLE.MUTED, 16)
	_right(tr(PREFIX + "ration_stock") % [_model["ration_stock"], _model["rations"]],
		Rect2(300, 123, 111, 18), STYLE.TEXT, 16)
	_text("%d/%d" % [_entries.size(), CELLS], Rect2(436, 78, 83, 25), STYLE.GOLD_TEXT, 29, HORIZONTAL_ALIGNMENT_LEFT, STYLE.TITLE_FONT)
	if _entries.size() == CELLS:
		_text(tr(PREFIX + "full"), Rect2(518, 84, 71, 19), ALERT, 18)
	_segments(Rect2(436, 112, 184, 2), _entries.size(), CELLS, STYLE.STRESS)
	for index in GROUP_ICONS.size():
		var x := 436 + index * 46
		_icon(PlaceholderArt.item_icon(GROUP_ICONS[index]), Rect2(x, 126, 15, 13))
		_text(str(_counts.get(GROUPS[index + 1], 0)), Rect2(x + 19, 123, 24, 18), STYLE.TEXT, 17)


func _draw_action(index: int, key: String, hint: String, shortcut: String, enabled: bool, icon := "") -> void:
	var box := _action_box(index)
	var danger := index == 2
	_plate(box, STYLE.SURFACE if enabled else STYLE.INK, ALERT if danger else STYLE.RULE)
	var emblem := Rect2(box.position + Vector2(4, 4), Vector2(27, 27))
	_plate(emblem, STYLE.INK, ALERT if danger else STYLE.RULE)
	if not icon.is_empty():
		_icon(PlaceholderArt.item_icon(icon), emblem.grow(-6))
	else:
		for index_mark in (3 if danger else 1):
			var at := emblem.position + Vector2(5 + 5 * index_mark, 6)
			draw_line(at, at + Vector2(10, 16), ALERT if danger else STYLE.EDGE)
	_text(tr(PREFIX + key), Rect2(box.position + Vector2(39, 2), Vector2(192, 16)),
		STYLE.TEXT if enabled else STYLE.MUTED, 17)
	_text(hint, Rect2(box.position + Vector2(39, 16), Vector2(192 if index == 0 else 308, 16)), STYLE.MUTED, 15)
	var keybox := Rect2(box.end.x - (46 if danger else 18), box.position.y + 11, 41 if danger else 13, 12)
	STYLE.draw_key(self, tr(PREFIX + "hold") if danger else shortcut, keybox, STYLE.GOLD_TEXT if danger else STYLE.MUTED)
	if danger and _hold_at >= 0:
		_meter(Rect2(box.position + Vector2(2, 33), Vector2(box.size.x - 4, 2)),
			clampf(float(Time.get_ticks_msec() - _hold_at) / RETREAT_MS, 0.0, 1.0), ALERT)


func _heading(key: String, x: float, y: float, width: float) -> void:
	var label := tr(PREFIX + key).to_upper()
	var span := STYLE.BODY_FONT.get_string_size(label, HORIZONTAL_ALIGNMENT_LEFT, -1, 17).x
	draw_line(Vector2(x + span + 7, y), Vector2(x + width, y), STYLE.RULE)
	_text(label, Rect2(x, y - 8, width, 16), STYLE.MUTED, 17)


func _plate(box: Rect2, fill: Color, edge := STYLE.RULE) -> void:
	draw_rect(box, fill)
	draw_rect(box, edge, false)


func _meter(box: Rect2, ratio: float, tint: Color) -> void:
	draw_rect(box, STYLE.INK)
	draw_rect(Rect2(box.position, Vector2(floorf(box.size.x * ratio), box.size.y)), tint)


func _segments(box: Rect2, count: int, total: int, tint: Color) -> void:
	var step := box.size.x / total
	for index in total:
		draw_rect(Rect2(box.position + Vector2(roundf(step * index), 0), Vector2(floorf(step) - 2, box.size.y)),
			tint if index < count else STYLE.RULE)


func _key_button(box: Rect2, key: String, label: String, tint := STYLE.MUTED) -> void:
	_plate(box, STYLE.SURFACE, tint.darkened(0.36))
	STYLE.draw_key(self, key, Rect2(box.position + Vector2(3, 3), Vector2(12, 12)), tint)
	_text(label, Rect2(box.position + Vector2(19, 0), Vector2(box.size.x - 21, box.size.y)), tint, 16)


func _map_icon(at: Vector2) -> void:
	_plate(Rect2(at, Vector2(22, 16)), STYLE.INK, STYLE.EDGE)
	for y in [4, 8, 12]:
		draw_line(at + Vector2(4, y), at + Vector2(18, y), STYLE.EDGE)
	draw_line(at + Vector2(12, 2), at + Vector2(12, 14), STYLE.GOLD)


func _icon(texture: Texture2D, box: Rect2, region := Rect2()) -> void:
	if texture == null:
		return
	var source := region if region.has_area() else Rect2(Vector2.ZERO, texture.get_size())
	var factor := minf(box.size.x / source.size.x, box.size.y / source.size.y)
	var fitted := (source.size * factor).round()
	draw_texture_rect_region(texture, Rect2((box.get_center() - fitted * 0.5).round(), fitted), source)


func _divider(x: float, start: float, end: float) -> void:
	draw_line(Vector2(x, start), Vector2(x, end), STYLE.RULE)
	STYLE.draw_diamond(self, Vector2(x, start), STYLE.EDGE, 2)
	STYLE.draw_diamond(self, Vector2(x, end), STYLE.EDGE, 2)


func _cell(index: int) -> Rect2:
	return Rect2(14 + 40 * (index % 8), 80 + 40 * floori(index / 8.0), 37, 38)


func _receiver_box(index: int) -> Rect2:
	return Rect2(354 + 69 * index, 190, 65, 41)


func _action_box(index: int) -> Rect2:
	return Rect2(12, 206 + 40 * index, 399, 36)


func _group_color(group: String) -> Color:
	match group:
		"food": return Color("#8a5a2b")
		"light": return STYLE.GOLD
		"medicine": return STYLE.HEAL_PREVIEW
		_: return STYLE.EDGE


func _right(value: String, box: Rect2, tint: Color, font_size: int) -> void:
	_text(value, box, tint, font_size, HORIZONTAL_ALIGNMENT_RIGHT)


func _text(value: String, box: Rect2, tint: Color, font_size: int,
		alignment := HORIZONTAL_ALIGNMENT_LEFT, font: Font = STYLE.BODY_FONT) -> void:
	while font_size > 12 and font.get_string_size(value, HORIZONTAL_ALIGNMENT_LEFT, -1, font_size).x > box.size.x:
		font_size -= 1
	STYLE.draw_caption(self, value, box, tint, font_size, alignment, font)
