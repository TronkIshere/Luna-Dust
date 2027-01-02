extends Control

signal legacy_requested(id: String)
signal tab_requested(index: int)
signal close_requested
signal member_requested(id: String)
signal leader_requested(id: String)
signal equipment_requested(slot: String)

const STYLE := preload("res://src/ui/combat_hud_style.gd")
const BODY := STYLE.BODY_FONT
const TITLE := STYLE.TITLE_FONT
const TEXT := STYLE.TEXT
const MUTE := STYLE.MUTED
const EDGE := STYLE.EDGE
const RULE := STYLE.RULE
const GOLD := STYLE.GOLD
const INK := STYLE.INK
const TILE := STYLE.SURFACE
const TABS := ["ui.explore.tab_company", "ui.explore.tab_pack", "ui.explore.tab_expedition"]
const GEAR := ["weapon", "armour", "trinket_1", "trinket_2"]
const GEAR_BOXES := [Rect2(214, 258, 191, 29), Rect2(214, 289, 191, 29),
	Rect2(214, 320, 94, 27), Rect2(311, 320, 94, 27)]
const MEMORY_BOX := Rect2(420, 303, 208, 22)
const LEAD_BOX := Rect2(89, 309, 110, 20)

var members: Array = []
var selected: Dictionary = {}
var tab := 0
var _chamber := ""
var _gear: Dictionary = {}
var _cards: Array[Button] = []
var _slots: Array[Button] = []
var _tab_buttons: Array[Button] = []
var _previous: Button
var _next: Button
var _memory: Button
var _lead: Button
var _leader := ""


func _ready() -> void:
	texture_filter = CanvasItem.TEXTURE_FILTER_NEAREST
	for index in 3:
		_tab_buttons.append(_hotspot(Rect2(), tab_requested.emit.bind(index)))
	_hotspot(Rect2(565, 7, 62, 21), close_requested.emit).accessibility_name = tr("ui.explore.details_close")
	for index in 4:
		_cards.append(_hotspot(_card_box(index), _pick.bind(index)))
		_slots.append(_hotspot(GEAR_BOXES[index], equipment_requested.emit.bind(GEAR[index])))
	_previous = _hotspot(Rect2(242, 36, 20, 19), _cycle.bind(-1))
	_next = _hotspot(Rect2(357, 36, 20, 19), _cycle.bind(1))
	_previous.accessibility_name = tr("ui.explore.notebook_prev")
	_next.accessibility_name = tr("ui.explore.notebook_next")
	_memory = _hotspot(MEMORY_BOX, func() -> void: legacy_requested.emit(selected["id"]))
	_memory.hide()
	_lead = _hotspot(LEAD_BOX, func() -> void: leader_requested.emit(selected["id"]))


func present(active_tab: int, chamber: String, party: Array, member: Dictionary, gear: Dictionary,
		leader: String, locked: bool) -> void:
	tab = active_tab
	_chamber = chamber
	members = party
	selected = member
	_gear = gear
	_leader = leader
	var leading: bool = selected.get("id") == _leader
	_lead.visible = tab == 0 and not selected.is_empty()
	_memory.visible = _lead.visible and legacy_requested.has_connections()
	_memory.disabled = locked
	_memory.accessibility_name = "Ký ức nhân vật" if TranslationServer.get_locale().begins_with("vi") else "Character memories"
	_lead.disabled = locked or leading
	_lead.accessibility_name = tr("ui.notebook.leading" if leading else "ui.notebook.lead")
	_lead.tooltip_text = _lead.accessibility_name
	var x := 29.0
	for index in 3:
		var label := tr(TABS[index])
		var width := ceilf(BODY.get_string_size(label, HORIZONTAL_ALIGNMENT_LEFT, -1, 20).x) + 10
		var button := _tab_buttons[index]
		button.position = Vector2(x, 7)
		button.size = Vector2(width, 21)
		button.accessibility_name = label
		x += width + 3
	for index in 4:
		var card := _cards[index]
		card.visible = tab == 0 and index < members.size()
		if card.visible:
			card.accessibility_name = RankedArena.short_name(members[index]["id"])
		var slot := _slots[index]
		var item: Dictionary = gear.get(GEAR[index], {})
		slot.visible = tab == 0 and not selected.is_empty()
		slot.mouse_filter = Control.MOUSE_FILTER_STOP if item.get("inspectable", false) else Control.MOUSE_FILTER_IGNORE
		slot.focus_mode = Control.FOCUS_ALL if item.get("inspectable", false) else Control.FOCUS_NONE
		slot.tooltip_text = str(item.get("name", ""))
		slot.accessibility_name = slot.tooltip_text
	_previous.visible = tab == 0 and members.size() > 1
	_next.visible = _previous.visible
	queue_redraw()


func _hotspot(box: Rect2, action: Callable) -> Button:
	var button := Button.new()
	button.position = box.position
	button.size = box.size
	var empty := StyleBoxEmpty.new()
	for state: String in ["normal", "pressed", "hover", "disabled"]:
		button.add_theme_stylebox_override(state, empty)
	button.add_theme_stylebox_override("focus", STYLE.plate(Color.TRANSPARENT, GOLD))
	button.pressed.connect(action)
	add_child(button)
	return button


func _pick(index: int) -> void:
	if index >= 0 and index < members.size():
		member_requested.emit(members[index]["id"])


func _cycle(step: int) -> void:
	if not members.is_empty():
		_pick(posmod(members.find(selected) + step, members.size()))


func _draw() -> void:
	var page := Rect2(Vector2(4, 4), Vector2(632, 352))
	draw_rect(page, INK)
	draw_rect(page, EDGE, false)
	draw_rect(page.grow(-2), RULE, false)
	for x in [4, 636]:
		for y in [4, 356]:
			STYLE.draw_diamond(self, Vector2(x, y), EDGE)
	_line(12, 32, 628)
	STYLE.draw_key(self, "Q", Rect2(14, 11, 13, 12), MUTE)
	for index in 3:
		var box := _tab_buttons[index].get_rect()
		_text(tr(TABS[index]), box, TEXT if index == tab else MUTE, 17)
		if index == tab:
			_line(box.position.x, 27, box.end.x - 10, GOLD, 2)
			STYLE.draw_diamond(self, Vector2(floorf(box.get_center().x - 5), 27), GOLD, 2)
	STYLE.draw_key(self, "E", Rect2(_tab_buttons[2].position.x + _tab_buttons[2].size.x + 2, 11, 13, 12), MUTE)
	var room_width := minf(173.0, BODY.get_string_size(_chamber, HORIZONTAL_ALIGNMENT_LEFT, -1, 18).x)
	STYLE.draw_diamond(self, Vector2(541 - room_width, 15), MUTE, 2)
	_text(_chamber, Rect2(547 - room_width, 8, room_width, 16), TEXT, 15, HORIZONTAL_ALIGNMENT_RIGHT)
	draw_line(Vector2(552, 9), Vector2(552, 25), RULE)
	STYLE.draw_key(self, "Tab", Rect2(568, 11, 25, 12), TEXT)
	_text(tr("ui.explore.notebook_close"), Rect2(596, 7, 32, 21), MUTE, 15)
	if tab != 0:
		return
	for x in [206, 412]:
		draw_line(Vector2(x, 40), Vector2(x, 349), RULE)
		for y in [40, 349]:
			STYLE.draw_diamond(self, Vector2(x, y), EDGE, 2)
	_draw_company()
	if not selected.is_empty():
		_draw_member()
		_draw_stats()


func _card_box(index: int) -> Rect2:
	return Rect2(12, 48 + 64 * index, 187, 59)


func _draw_company() -> void:
	_text(tr("ui.explore.notebook_formation"), Rect2(14, 34, 150, 14), MUTE, 16)
	_text(tr("ui.explore.notebook_front"), Rect2(155, 34, 41, 14), MUTE, 14, HORIZONTAL_ALIGNMENT_RIGHT)
	_text(tr("ui.explore.notebook_back"), Rect2(14, 309, 75, 19), MUTE, 14)
	if _lead.visible:
		_plate(LEAD_BOX, TILE, RULE if _lead.disabled else GOLD)
		_text(_lead.accessibility_name, LEAD_BOX, MUTE if _lead.disabled else STYLE.GOLD_TEXT,
			16, HORIZONTAL_ALIGNMENT_CENTER)
	for index in members.size():
		var member: Dictionary = members[index]
		var box := _card_box(index)
		var y := box.position.y
		var active: bool = member["id"] == selected.get("id")
		_plate(box, Color("#232624") if active else TILE, GOLD if active else RULE)
		if active:
			draw_rect(box.grow(-2), Color("#6b5a30"), false)
			STYLE.draw_diamond(self, Vector2(box.end.x, floorf(box.get_center().y)), GOLD, 3)
		_text(str(index + 1), Rect2(17, y + 8, 18, 28), STYLE.GOLD_TEXT if active else MUTE, 27, HORIZONTAL_ALIGNMENT_LEFT, TITLE)
		var portrait := CharacterArt.decision_portrait(RankedArena.character_id(member["id"]), 0)
		_texture(portrait, Rect2(37, y + 7, 24, 24))
		draw_rect(Rect2(36, y + 6, 26, 26), EDGE if active else RULE, false)
		_text(RankedArena.short_name(member["id"]), Rect2(67, y + 1, 127, 17), TEXT, 16)
		if member["id"] == _leader:
			STYLE.draw_diamond(self, Vector2(187, y + 22), STYLE.GOLD_TEXT, 3)
		var stats: Dictionary = member.get("dossier", {}).get("stats", {})
		if stats.has("level"):
			_text(tr("ui.combat.level_short") % int(stats["level"]), Rect2(67, y + 15, 89, 13), MUTE, 15)
		_vitals(member, Vector2(36, y + 35), 110)


func _draw_member() -> void:
	var name_text := RankedArena.short_name(selected["id"])
	_text(name_text, Rect2(261, 35, 97, 24), TEXT, 27, HORIZONTAL_ALIGNMENT_CENTER, TITLE)
	_triangle(Vector2(253, 45), -1)
	_triangle(Vector2(365, 45), 1)
	var dossier: Dictionary = selected.get("dossier", {})
	var stats: Dictionary = dossier.get("stats", {})
	if stats.has("level"):
		_text(tr("ui.combat.level_short") % int(stats["level"]), Rect2(230, 55, 158, 16), MUTE, 17, HORIZONTAL_ALIGNMENT_CENTER)
	var experience: Dictionary = dossier.get("experience", {})
	if not experience.is_empty():
		var step := int(experience["next"])
		var line := Rect2(231, 72, 112, 2)
		draw_rect(line, RULE)
		draw_rect(Rect2(line.position, Vector2(112 * (float(experience["current"]) / step if step > 0 else 1.0), 2)), TEXT)
		_text("%d/%d" % [int(experience["current"]), step] if step > 0 else tr("ui.explore.notebook_max"),
			Rect2(348, 69, 53, 16), MUTE, 15)
	var arch := PackedVector2Array([Vector2(244, 247)])
	for i in range(33):
		var angle := PI + i * PI / 32.0
		arch.append((Vector2(309, 158) + Vector2(cos(angle) * 65, sin(angle) * 65)).round())
	arch.append(Vector2(374, 247))
	var arch_fill := arch.duplicate()
	draw_colored_polygon(arch_fill, Color("#060707"))
	draw_polyline(arch, RULE)
	for ring in range(8, 0, -1):
		draw_circle(Vector2(309, 167), 7.0 * ring, Color(EDGE, 0.035))
	var disc := PackedVector2Array()
	for i in range(24):
		var angle := TAU * i / 24.0
		disc.append((Vector2(309, 246) + Vector2(50 * cos(angle), 10 * sin(angle))).round())
	draw_colored_polygon(disc, TILE)
	var border := disc.duplicate()
	border.append(border[0])
	draw_polyline(border, EDGE)
	var frames := CharacterArt.frames(RankedArena.character_id(selected["id"]), true)
	if frames != null and frames.has_animation(&"idle"):
		var sprite := frames.get_frame_texture(&"idle", 0)
		var silhouette := CharacterArt.silhouette(sprite)
		var scaled := (Vector2(silhouette.size) * minf(68.0 / maxf(1.0, silhouette.size.y),
			100.0 / maxf(1.0, silhouette.size.x))).round()
		draw_texture_rect_region(sprite, Rect2((Vector2(309 - scaled.x / 2, 242 - scaled.y)).round(), scaled),
			Rect2(silhouette))
	for index in 4:
		_draw_gear(index)


func _draw_gear(index: int) -> void:
	var slot: Dictionary = _gear.get(GEAR[index], {})
	var box: Rect2 = GEAR_BOXES[index]
	var has_item: bool = not str(slot.get("name", "")).is_empty()
	_plate(box, TILE if has_item else INK, EDGE if has_item else RULE)
	var icon_box := Rect2(box.position + Vector2(3, 3), Vector2(22, 22) if index < 2 else Vector2(20, 20))
	draw_rect(icon_box, EDGE if has_item else RULE, false)
	_item_texture(slot.get("icon"), icon_box.grow(-2), index == 0)
	if not has_item:
		draw_circle(icon_box.get_center(), 4, RULE, false, 1)
	var left := box.position.x + (31 if index < 2 else 28)
	var name_text := str(slot.get("name", ""))
	var label := str(slot.get("label", "")).to_upper()
	_text(name_text if has_item else label, Rect2(left, box.position.y + 1, box.end.x - left - 4, 15),
		TEXT if has_item else MUTE, 16 if index < 2 else 14)
	_text(label if has_item else tr("ui.explore.notebook_empty"), Rect2(left, box.position.y + 14, 66, 13), MUTE, 14)
	var measure: String = str(slot.get("measure", ""))
	if not measure.is_empty():
		_text(measure, Rect2(box.end.x - 75, box.position.y + 14, 69, 13), TEXT, 15, HORIZONTAL_ALIGNMENT_RIGHT)


func _draw_stats() -> void:
	if _memory.visible:
		_plate(MEMORY_BOX, TILE, GOLD)
		_text(_memory.accessibility_name, MEMORY_BOX, TEXT, 16, HORIZONTAL_ALIGNMENT_CENTER)
	_section("ui.explore.notebook_vitals", 43)
	_vitals(selected, Vector2(419, 52), 140, true)
	_section("ui.explore.notebook_combat", 96)
	var dossier: Dictionary = selected.get("dossier", {})
	var stats: Dictionary = dossier.get("stats", {})
	if not stats.is_empty():
		_stat(tr("ui.explore.notebook_damage"), "%d–%d" % [int(stats["damage_min"]), int(stats["damage_max"])], 420, 102, 0)
		_stat(tr("ui.explore.notebook_dodge"), str(int(stats["dodge"])), 526, 102, 2)
		_stat(tr("ui.explore.notebook_speed"), str(int(stats["speed"])), 420, 122, 1)
		_stat(tr("ui.explore.notebook_protection"), "%d%%" % int(stats["protection"]), 526, 122, 3)
	_section("ui.explore.notebook_attributes", 158)
	var names := ["STR", "DEX", "INT", "WIS"]
	var keys := ["strength", "dexterity", "intelligence", "wisdom"]
	for index in 4:
		var box := Rect2(420 + 53 * index, 164, 48, 32)
		_plate(box, TILE, RULE)
		_text(names[index], Rect2(box.position, Vector2(48, 14)), MUTE, 15, HORIZONTAL_ALIGNMENT_CENTER)
		_text(str(int(stats[keys[index]])) if stats.has(keys[index]) else "–", Rect2(box.position + Vector2(0, 13),
			Vector2(48, 17)), TEXT, 16, HORIZONTAL_ALIGNMENT_CENTER)
	_section("ui.explore.notebook_effects", 216)
	var conditions := PackedStringArray()
	if int(selected["hp"]) == 0:
		conditions.append(tr("ui.combat.last_breath"))
	for status: String in dossier.get("statuses", []):
		conditions.append(STYLE.status_name(status))
	_text(", ".join(conditions) if not conditions.is_empty() else tr("ui.explore.no_effects"),
		Rect2(420, 226, 207, 18), TEXT if not conditions.is_empty() else MUTE, 16)
	_plate(Rect2(420, 250, 208, 34), TILE, RULE)
	_text(tr("ui.explore.notebook_compare"), Rect2(425, 253, 196, 25), MUTE, 14)


func _vitals(member: Dictionary, at: Vector2, width: float, show_tier := false) -> void:
	var hp := int(member["hp"])
	var maximum := int(member["max_hp"])
	var stress := int(member["stress"])
	_texture(STYLE.HEALTH_ICON, Rect2(at, Vector2(12, 12)))
	STYLE.draw_vital(self, Rect2(at + Vector2(14, 4), Vector2(width, 4)), hp, maximum)
	_text("%d/%d" % [hp, maximum], Rect2(at + Vector2(14 + width, 0), Vector2(36, 13)), TEXT, 16, HORIZONTAL_ALIGNMENT_RIGHT)
	STYLE.draw_brain(self, at + Vector2(0, 13), STYLE.STRESS)
	STYLE.draw_vital(self, Rect2(at + Vector2(14, 16), Vector2(width, 2)), stress, 100, true)
	if show_tier:
		var tier := tr(StressPresentation.TIERS[StressPresentation.tier_index(stress)])
		_text(tier, Rect2(at + Vector2(14 + width, 13), Vector2(54, 13)), TEXT, 15, HORIZONTAL_ALIGNMENT_RIGHT)


func _section(key: String, y: float) -> void:
	var title := tr(key)
	_text(title, Rect2(420, y - 7, 200, 14), MUTE, 16)
	var width := BODY.get_string_size(title, HORIZONTAL_ALIGNMENT_LEFT, -1, 19).x
	_line(426 + width, y, 628)


func _stat(label: String, measure: String, x: float, y: float, icon: int) -> void:
	draw_rect(Rect2(x, y, 101, 17), TILE)
	STYLE.stat_mark(self, Vector2(x + 4, y + 5), icon, EDGE.lightened(0.17))
	_text(label, Rect2(x + 15, y, 62, 17), MUTE, 15)
	_text(measure, Rect2(x + 69, y, 28, 17), TEXT, 15, HORIZONTAL_ALIGNMENT_RIGHT)


func _plate(box: Rect2, fill: Color, edge: Color) -> void:
	draw_rect(box, fill)
	draw_rect(box, edge, false)


func _line(from: float, y: float, to: float, color := RULE, thickness := 1.0) -> void:
	draw_line(Vector2(from, y), Vector2(to, y), color, thickness)


func _triangle(point: Vector2, direction: int) -> void:
	if members.size() > 1:
		draw_colored_polygon(PackedVector2Array([point + Vector2(direction * 3, 0), point + Vector2(-direction * 3, -5),
			point + Vector2(-direction * 3, 5)]), MUTE)


func _texture(texture: Texture2D, box: Rect2) -> void:
	if texture != null:
		draw_texture_rect(texture, box, false)


func _item_texture(texture: Texture2D, box: Rect2, weapon: bool) -> void:
	if texture == null:
		return
	var source := Rect2(CharacterArt.silhouette(texture))
	var slender := weapon and source.size.y > source.size.x * 2
	var extent := box.size.y + (2 if slender else 0)
	var fitted := (source.size * (extent / maxf(1.0, source.size[source.size.max_axis_index()]))).round()
	draw_set_transform(box.get_center().round(), PI / 4.0 if slender else 0.0)
	draw_texture_rect_region(texture, Rect2((-fitted * 0.5).round(), fitted), source)
	draw_set_transform(Vector2.ZERO)


func _text(value: String, box: Rect2, color: Color, font_size: int, alignment := HORIZONTAL_ALIGNMENT_LEFT,
		font: Font = BODY) -> void:
	font_size = roundi(font_size * 1.20)
	while font_size > 10 and font.get_string_size(value, HORIZONTAL_ALIGNMENT_LEFT, -1, font_size).x > box.size.x:
		font_size -= 1
	STYLE.draw_caption(self, value, box, color, font_size, alignment, font)
