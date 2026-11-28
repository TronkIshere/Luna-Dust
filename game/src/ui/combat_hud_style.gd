extends RefCounted

const FOOTER_TOP := 242
const GOLD := Color("#d4b477")
const ALLY := Color("#94bfce")
const ENEMY := Color("#d88777")
const INK := Color("#101612")
const TEXT := Color("#e5dfd0")
const HEALTH := Color("#8aaf77")
const EDGE := Color("#575445")
const DAMAGE_TRAIL := Color("#6d3d32")
const HEAL_TRAIL := Color("#467b58")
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
	button.add_theme_stylebox_override("normal", plate(Color("#303327") if selected else Color("#202822"), accent, 2))
	button.add_theme_stylebox_override("hover", plate(Color("#363a2d"), GOLD, 2))
	button.add_theme_stylebox_override("pressed", plate(Color("#373427"), GOLD, 2))
	button.add_theme_stylebox_override("disabled", plate(Color("#181e1b"), Color("#424840")))
	button.add_theme_stylebox_override("focus", plate(Color.TRANSPARENT, Color("#f2e0b6"), 2))
	button.add_theme_color_override("font_color", TEXT)
	button.add_theme_color_override("font_disabled_color", Color("#9da89f"))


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
