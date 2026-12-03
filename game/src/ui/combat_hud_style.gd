extends RefCounted

const FOOTER_TOP := 262
# Carved stone, iron, bone and brass from the Art Bible's UI palette.
const INK := Color("#121212")
const SURFACE := Color("#1e1e1e")
const RULE := Color("#34352f")
const EDGE := Color("#6e6a5c")
const TEXT := Color("#d2d2c6")
const MUTED := Color("#aeaea2")
const GOLD := Color("#b8862b")
const GOLD_TEXT := Color("#c9b26a")
const ALLY := Color("#96968a")
const ENEMY := Color("#a3463a")
const HEALTH := Color("#a3463a")
const HEALTH_TRACK := Color("#2a0808")
const STRESS := Color("#c6c6ba")
const HEAL_PREVIEW := Color("#c9c4b0")
const HEALTH_ICON := preload("res://assets/ui/combat-heart.png")
const BODY_FONT := preload("res://assets/fonts/body_readable.tres")
const TITLE_FONT := preload("res://assets/fonts/heading_16.tres")
const DAMAGE_TRAIL := Color("#8a5a2b")
const HEAL_TRAIL := Color("#727266")
const HP_SECONDS := 0.28
const TURN_SECONDS := 0.20
const STATUS_SECONDS := 0.18
const TARGET_SECONDS := 0.12

static var _plates: Dictionary = {}


static func motion_enabled() -> bool:
	return not GameSettings.value("reduced_combat_motion") and not GameSettings.value("fast_combat")


static func plate(fill: Color, edge: Color, emphasis := 1) -> StyleBoxFlat:
	var key := "%s:%s:%d" % [fill.to_html(), edge.to_html(), emphasis]
	if _plates.has(key):
		return _plates[key]
	var box := StyleBoxFlat.new()
	box.bg_color = fill
	box.border_color = edge
	box.set_border_width_all(1)
	box.border_width_bottom = emphasis
	_plates[key] = box
	return box


static func style_button(button: Button, accent := EDGE, selected := false) -> void:
	button.add_theme_stylebox_override("normal", plate(Color("#3a2e18") if selected else SURFACE, accent, 2))
	button.add_theme_stylebox_override("hover", plate(Color("#232624"), GOLD if selected else EDGE, 2))
	button.add_theme_stylebox_override("pressed", plate(Color("#3a2e18"), GOLD, 2))
	button.add_theme_stylebox_override("disabled", plate(INK, RULE))
	button.add_theme_stylebox_override("focus", plate(Color.TRANSPARENT, GOLD_TEXT, 2))
	button.add_theme_color_override("font_color", TEXT)
	button.add_theme_color_override("font_disabled_color", ALLY)


static func draw_caption(canvas: Control, text: String, box: Rect2, color: Color, font_size: int,
		alignment := HORIZONTAL_ALIGNMENT_LEFT, font: Font = BODY_FONT) -> void:
	canvas.draw_string(font, Vector2(box.position.x, floorf(box.get_center().y +
		(font.get_ascent(font_size) - font.get_descent(font_size)) / 2.0)), text, alignment, box.size.x, font_size, color)


static func draw_key(canvas: Control, key: String, box: Rect2, tint: Color) -> void:
	canvas.draw_rect(box, tint.darkened(0.38), false)
	draw_caption(canvas, key, box, tint, 13, HORIZONTAL_ALIGNMENT_CENTER)


static func draw_diamond(canvas: Control, at: Vector2, color: Color, radius := 3.0) -> void:
	canvas.draw_colored_polygon(PackedVector2Array([at + Vector2(0, -radius), at + Vector2(radius, 0),
		at + Vector2(0, radius), at + Vector2(-radius, 0)]), color)


static func draw_brain(canvas: Control, at: Vector2, tint: Color) -> void:
	# A small pixel silhouette with two folds so the two vitals stay distinct at 1x.
	for row: Vector3i in [Vector3i(2, 0, 6), Vector3i(0, 1, 10), Vector3i(0, 2, 11), Vector3i(0, 3, 11),
			Vector3i(0, 4, 10), Vector3i(2, 5, 7), Vector3i(4, 6, 3), Vector3i(5, 7, 2)]:
		canvas.draw_rect(Rect2(at + Vector2(row.x, row.y), Vector2(row.z, 1)), tint)
	for fold: Vector2 in [Vector2(3, 2), Vector2(6, 1), Vector2(8, 3)]:
		canvas.draw_rect(Rect2(at + fold, Vector2(1, 2)), tint.darkened(0.44))


static func draw_vital(canvas: Control, box: Rect2, value: int, maximum: int, stress := false) -> void:
	var well := RULE if stress else HEALTH_TRACK
	var fill := STRESS if stress else HEALTH
	var width := floorf(box.size.x * clampf(float(value) / maxi(1, maximum), 0.0, 1.0))
	canvas.draw_rect(box, well)
	if width > 0.0:
		canvas.draw_rect(Rect2(box.position, Vector2(width, box.size.y)), fill)
		if not stress:
			canvas.draw_rect(Rect2(box.position, Vector2(width, 1)), Color("#b5483a"))
	if stress:
		for tick in range(1, 10):
			canvas.draw_rect(Rect2(box.position + Vector2(floorf(box.size.x * tick / 10.0), 0),
				Vector2(2, box.size.y)), INK)


static func action_key(button: Button, key: String, label_key: String, accent := MUTED) -> void:
	button.accessibility_name = label_key
	for color: String in ["font_color", "font_hover_color", "font_pressed_color", "font_focus_color",
			"font_hover_pressed_color", "font_disabled_color"]:
		button.add_theme_color_override(color, Color.TRANSPARENT)
	button.draw.connect(func() -> void:
		var tint: Color = accent.darkened(0.22) if button.disabled else accent
		var key_width := 12.0 if key.length() == 1 else 24.0
		var y := floorf((button.size.y - 12.0) / 2.0)
		draw_key(button, key, Rect2(2, y, key_width, 12), tint)
		var label := TranslationServer.translate(label_key)
		var box := Rect2(key_width + 4, 0, button.size.x - key_width - 6, button.size.y)
		var size := 16
		while size > 11 and BODY_FONT.get_string_size(label, HORIZONTAL_ALIGNMENT_LEFT, -1, size).x > box.size.x:
			size -= 1
		draw_caption(button, label, box, tint, size))


static func stat_mark(canvas: Control, at: Vector2, stat: int, tint: Color) -> void:
	var points: PackedVector2Array
	match stat:
		0: points = PackedVector2Array([Vector2(0, 1), Vector2(2, 0), Vector2(5, 1),
			Vector2(7, 3), Vector2(5, 5), Vector2(3, 5), Vector2(2, 7), Vector2(0, 6)])
		1: points = PackedVector2Array([Vector2(1, 0), Vector2(3, 0), Vector2(3, 3),
			Vector2(6, 4), Vector2(7, 6), Vector2(0, 6)])
		2:
			for index in 3:
				canvas.draw_rect(Rect2(at + Vector2(index % 2 * 2, index * 2 + 1), Vector2(6 - index % 2, 1)), tint)
			return
		_: points = PackedVector2Array([Vector2(0, 0), Vector2(2, 0), Vector2(3, 2), Vector2(4, 2),
			Vector2(5, 0), Vector2(7, 0), Vector2(7, 4), Vector2(4, 7), Vector2(3, 7), Vector2(0, 4)])
	for index in points.size():
		points[index] += at
	canvas.draw_colored_polygon(points, tint)


static func status_name(id: String) -> String:
	var key := "ui.status." + id
	var title := TranslationServer.translate(key)
	return title if title != key else Localization.display(id)


static func inspection(fighter: Dictionary, name_text: String) -> String:
	var hp := TranslationServer.translate("ui.arena.hp")
	var lines: PackedStringArray = [name_text, hp % [fighter["hp"], fighter["max_hp"]]]
	if fighter.get("dead", false):
		lines.append(TranslationServer.translate("ui.arena.fallen"))
	elif fighter.get("last_breath", false):
		lines.append(TranslationServer.translate("ui.combat.last_breath"))
	for status: Dictionary in fighter.get("statuses", []):
		var detail := TranslationServer.translate("ui.combat.turns_left") % int(status["remaining"])
		if status.has("stacks"):
			detail += ", " + (TranslationServer.translate("ui.combat.stacks") % int(status["stacks"]))
		lines.append("%s (%s)" % [status_name(status["status_id"]), detail])
	return "\n".join(lines)
