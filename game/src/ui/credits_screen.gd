class_name CreditsScreen
extends Control
## Credits (#299): who made the game and the licences of what it bundles (fonts OFL 1.1, pxl and Godot MIT).
## Canto I audio sources and the full credit record ship with the game. Esc or B goes back.

signal closed

const LINES := [
	["heading", "ui.credits.team"], ["body", "ui.credits.team_body"],
	["heading", "ui.credits.fonts"], ["body", "ui.credits.font_ark"], ["body", "ui.credits.font_unifont"],
	["heading", "ui.credits.tools"], ["body", "ui.credits.tool_godot"], ["body", "ui.credits.tool_pxl"],
	["heading", "ui.credits.audio"], ["body", "ui.credits.audio_body"],
	["link", "ui.credits.audio_wind", "https://opengameart.org/node/101110"],
	["link", "ui.credits.audio_town", "https://commons.wikimedia.org/wiki/File:Restaurant_in_Leeuwarden_at_grachten_leeuwarden_-_SoundCloud_-_lottebelice.ogg"],
	["link", "ui.credits.audio_combat", "https://opengameart.org/content/orchestral-battle-music-0"],
	["link", "ui.credits.audio_license", "https://creativecommons.org/licenses/by/3.0/"],
]


func _ready() -> void:
	theme = load("res://assets/ui/ui_kit_theme.tres")
	set_anchors_preset(Control.PRESET_FULL_RECT)
	size = Vector2(640, 360)   # the world screen; anchors cannot resolve under a CanvasLayer
	mouse_filter = Control.MOUSE_FILTER_STOP
	var shade := ColorRect.new()
	shade.color = Color("#121212")
	shade.size = Vector2(640, 360)
	add_child(shade)
	var panel := PanelContainer.new()
	panel.position = Vector2(60, 16)
	panel.size = Vector2(520, 328)
	add_child(panel)
	var column := VBoxContainer.new()
	panel.add_child(column)
	var title := Label.new()
	title.text = "ui.title.credits"
	title.theme_type_variation = &"HeadingLabel"
	column.add_child(title)
	var scroll := ScrollContainer.new()
	scroll.size_flags_vertical = Control.SIZE_EXPAND_FILL
	scroll.horizontal_scroll_mode = ScrollContainer.SCROLL_MODE_DISABLED
	column.add_child(scroll)
	var rows := VBoxContainer.new()
	rows.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	scroll.add_child(rows)
	for line: Array in LINES:
		if line[0] == "link":
			var credit := LinkButton.new()
			credit.text = line[1]
			credit.uri = line[2]
			rows.add_child(credit)
			continue
		var label := Label.new()
		label.text = line[1]
		label.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
		label.custom_minimum_size = Vector2(490, 0)
		if line[0] == "heading":
			label.add_theme_color_override("font_color", Color("#96968A"))
		rows.add_child(label)
	var back := Button.new()
	back.text = "ui.common.back"
	back.size_flags_horizontal = Control.SIZE_SHRINK_END
	back.pressed.connect(close)
	column.add_child(back)
	UiFocus.later(back)


func close() -> void:
	closed.emit()
	queue_free()


func _unhandled_input(event: InputEvent) -> void:
	if event.is_action_pressed("ui_cancel"):
		get_viewport().set_input_as_handled()
		close()
