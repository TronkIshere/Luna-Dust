class_name SettingsScreen
extends Control
## Settings (#299, spec §4.4 item 1 and §5.5): the only screen that holds switches, sliders and selectors for
## options. Opens over the title and the pause menu. Every change applies at once and is saved (GameSettings).
## Esc or B goes back (or cancels a rebind in progress).

signal closed

const TABS := [
	["display", [["window_mode", "select"], ["scale", "select"], ["brightness", "slider"]]],
	["audio", [["master", "slider"], ["music", "slider"], ["sfx", "slider"], ["ambience", "slider"]]],
	["language", [["language", "select"]]],
	["gameplay", [["hints", "toggle"], ["closeups", "toggle"], ["cinematic_intensity", "select"], ["shake", "toggle"], ["fast_combat", "toggle"]]],
	["accessibility", [["distortion_off", "toggle"], ["flicker_reduction", "toggle"], ["reduced_combat_motion", "toggle"], ["colorblind_icons", "toggle"],
		["text_size", "select"], ["plain_warning", "toggle"]]],
	["controls", []],
	["privacy", [["playtest_consent", "toggle"]]],
]
const CHOICES := {
	"cinematic_intensity": [["full", "ui.settings.cinematic_full"], ["reduced", "ui.settings.cinematic_reduced"]],
	"window_mode": [["windowed", "ui.settings.windowed"], ["fullscreen", "ui.settings.fullscreen"]],
	"scale": [[1, "ui.settings.scale_1"], [2, "ui.settings.scale_2"], [3, "ui.settings.scale_3"], [4, "ui.settings.scale_4"]],
	"text_size": [["normal", "ui.settings.text_normal"], ["large", "ui.settings.text_large"]],
}

var tabs := TabContainer.new()
var controls: Dictionary = {}       # setting key -> its control (tests drive them)
var rebind_buttons: Dictionary = {} # "action:key" / "action:pad" -> Button
var _listening := ""                # "action:key" while waiting for the next key or button
var _back := Button.new()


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
	panel.position = Vector2(16, 12)
	panel.size = Vector2(608, 336)
	add_child(panel)
	var column := VBoxContainer.new()
	column.add_theme_constant_override("separation", 4)
	panel.add_child(column)
	var title := Label.new()
	title.text = "ui.settings.title"
	title.theme_type_variation = &"HeadingLabel"
	column.add_child(title)
	tabs.size_flags_vertical = Control.SIZE_EXPAND_FILL
	column.add_child(tabs)
	for tab: Array in TABS:
		var rows := VBoxContainer.new()
		rows.name = tab[0]
		rows.add_theme_constant_override("separation", 6)
		tabs.add_child(rows)
		tabs.set_tab_title(tabs.get_tab_count() - 1, "ui.settings.tab_" + tab[0])
		for row: Array in tab[1]:
			_row(rows, row[0], row[1])
		if tab[0] == "controls":
			_controls(rows)
	var footer := HBoxContainer.new()
	footer.alignment = BoxContainer.ALIGNMENT_END
	column.add_child(footer)
	_back.text = "ui.common.back"
	_back.pressed.connect(close)
	footer.add_child(_back)
	GameSettings.bus.changed.connect(_on_changed)
	UiFocus.later(tabs.get_tab_bar())


func close() -> void:
	_listening = ""
	closed.emit()
	queue_free()


func _row(parent: Control, key: String, kind: String) -> void:
	var line := HBoxContainer.new()
	line.add_theme_constant_override("separation", 8)
	parent.add_child(line)
	var label := Label.new()
	var id := "ui.settings." + key   # the row label is the setting's string ID
	label.text = id
	label.custom_minimum_size = Vector2(250, 0)
	label.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	line.add_child(label)
	var current: Variant = GameSettings.value(key)
	var control: Control
	match kind:
		"toggle":
			var box := CheckBox.new()
			box.button_pressed = bool(current)
			box.toggled.connect(func(on: bool) -> void: GameSettings.set_value(key, on))
			control = box
		"slider":
			var slider := HSlider.new()
			var def: Array = GameSettings.DEFS[key]
			slider.min_value = def[3][0]
			slider.max_value = def[3][1]
			slider.step = 0.05
			slider.value = float(current)
			slider.custom_minimum_size = Vector2(150, 16)
			var number := Label.new()
			number.custom_minimum_size = Vector2(44, 0)
			number.horizontal_alignment = HORIZONTAL_ALIGNMENT_RIGHT   # numbers are right-aligned (spec §4.4)
			number.auto_translate_mode = Node.AUTO_TRANSLATE_MODE_DISABLED
			number.text = "%d %%" % roundi(float(current) * 100)
			slider.value_changed.connect(func(v: float) -> void:
				number.text = "%d %%" % roundi(v * 100)
				GameSettings.set_value(key, v))
			line.add_child(slider)
			line.add_child(number)
			controls[key] = slider
			return
		"select":
			var choices: Array = CHOICES.get(key, [])
			var own_language := key == "language"
			if own_language:
				choices = []
				for code: String in Localization.LANGUAGES:
					choices.append([code, Localization.LANGUAGES[code]])   # language names stay in their own language
			var selector := KitSelector.new(choices, current, not own_language)
			selector.changed.connect(func(v: Variant) -> void: GameSettings.set_value(key, v))
			control = selector
	line.add_child(control)
	controls[key] = control


func _controls(parent: Control) -> void:
	var head := HBoxContainer.new()
	parent.add_child(head)
	for id in ["ui.settings.action", "ui.settings.keyboard", "ui.settings.controller"]:
		var label := Label.new()
		label.text = id
		label.custom_minimum_size = Vector2(180, 0)
		head.add_child(label)
	for action: String in GameSettings.ACTIONS:
		var line := HBoxContainer.new()
		parent.add_child(line)
		var label := Label.new()
		label.text = "ui.settings.action_" + action
		label.custom_minimum_size = Vector2(180, 0)
		line.add_child(label)
		for kind in ["key", "pad"]:
			var button := Button.new()
			button.auto_translate_mode = Node.AUTO_TRANSLATE_MODE_DISABLED
			button.custom_minimum_size = Vector2(170, 0)
			button.pressed.connect(_listen.bind(action + ":" + kind))
			line.add_child(button)
			rebind_buttons[action + ":" + kind] = button
	_refresh_bindings()


func _listen(slot: String) -> void:
	_listening = slot
	rebind_buttons[slot].text = tr("ui.settings.press_key")


## While listening, the next key (keyboard slot) or controller button (controller slot) becomes the binding.
func _input(event: InputEvent) -> void:
	if _listening.is_empty():
		if event.is_action_pressed("ui_cancel") and is_visible_in_tree():
			get_viewport().set_input_as_handled()
			close()
		return
	if not event.is_pressed() or event.is_echo():
		return
	var parts := _listening.split(":")
	if event is InputEventKey and event.keycode == KEY_ESCAPE:
		_listening = ""
		_refresh_bindings()
	elif (parts[1] == "key" and event is InputEventKey) or (parts[1] == "pad" and event is InputEventJoypadButton):
		_listening = ""
		GameSettings.rebind(parts[0], event)
	else:
		return
	get_viewport().set_input_as_handled()


func _refresh_bindings() -> void:
	for slot: String in rebind_buttons:
		var parts := slot.split(":")
		var event: Variant = GameSettings.binding(parts[0])[parts[1]]
		rebind_buttons[slot].text = GameSettings.event_name(event) if event else tr("ui.settings.unbound")


func _on_changed(key: String, _value: Variant) -> void:
	if key == "controls" and is_inside_tree():
		_refresh_bindings()
