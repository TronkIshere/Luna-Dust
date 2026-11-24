class_name OnboardingPanel
extends PanelContainer
## First-run onboarding (#74): a short, skippable walk through the loop, shown once per player profile.
## Placeholder wording; the writing team owns the final text.

signal finished

const SEEN_FILE := "user://onboarding.cfg"
const PAGES := [
	["The Sanctuary", "This is your company. Every expedition takes one Week. Survivors come home with stress, the dead stay dead, and the Memorial remembers them."],
	["Difficulty and experience", "Pick Easy, Medium, Hard or Hell before you set out. Survivors earn more experience on harder tiers. New recruits are afraid of hard tiers, and veterans refuse easy ones."],
	["Prepare and Embark", "Place up to four characters in ranks, front rank first. The front takes the blows. Once you Embark, the party and supplies are locked."],
	["In the dark", "The lantern dims with every room. Use oil to keep it bright, and eat rations when hunger comes. Supplies and found loot share sixteen pack slots."],
	["Fights", "Each enemy shows its intent before it acts. Read it, then strike, guard, heal or retreat. A character at 0 HP enters Last Breath. One more blow may kill them."],
	["Getting out", "Extract at the exit to keep what you found. A Desperate Retreat saves lives but forfeits found loot. Stress that reaches 100 breaks a character's mind."],
]

var _page := 0
var _path := SEEN_FILE
var _title: Label
var _body: Label
var _progress: Label
var back: Button
var next: Button
var skip: Button


func _init(seen_path: String = SEEN_FILE) -> void:
	_path = seen_path
	name = "Onboarding"
	custom_minimum_size = Vector2(480, 220)
	var frame := StyleBoxFlat.new()
	frame.bg_color = Color("#14131a")
	frame.border_color = Color("#a3c2be")
	frame.set_border_width_all(2)
	frame.set_content_margin_all(14)
	add_theme_stylebox_override("panel", frame)
	var column := VBoxContainer.new()
	column.add_theme_constant_override("separation", 10)
	add_child(column)
	_title = Label.new()
	_title.add_theme_font_size_override("font_size", 20)
	column.add_child(_title)
	_body = Label.new()
	_body.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	_body.custom_minimum_size = Vector2(440, 110)
	column.add_child(_body)
	_progress = Label.new()
	column.add_child(_progress)
	var buttons := HBoxContainer.new()
	column.add_child(buttons)
	skip = _button(buttons, "Skip", _finish)
	back = _button(buttons, "Back", func() -> void: _show(_page - 1))
	next = _button(buttons, "Next", func() -> void: _show(_page + 1) if _page < PAGES.size() - 1 else _finish())
	_show(0)


## A full-screen overlay that keeps the panel centred on any screen size; it frees itself when onboarding ends.
static func overlay(seen_path: String = SEEN_FILE) -> CenterContainer:
	var center := CenterContainer.new()
	center.name = "Onboarding"
	center.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	center.mouse_filter = Control.MOUSE_FILTER_IGNORE
	var panel := OnboardingPanel.new(seen_path)
	panel.finished.connect(center.queue_free)
	center.add_child(panel)
	return center


## True until the player finishes or skips onboarding once.
static func should_show(seen_path: String = SEEN_FILE) -> bool:
	var config := ConfigFile.new()
	return config.load(seen_path) != OK or not config.get_value("onboarding", "seen", false)


func page() -> int:
	return _page


func _show(index: int) -> void:
	_page = clampi(index, 0, PAGES.size() - 1)
	_title.text = PAGES[_page][0]
	_body.text = PAGES[_page][1]
	_progress.text = "%d / %d" % [_page + 1, PAGES.size()]
	back.disabled = _page == 0
	next.text = "Begin" if _page == PAGES.size() - 1 else "Next"


func _finish() -> void:
	var config := ConfigFile.new()
	config.set_value("onboarding", "seen", true)
	if config.save(_path) != OK:
		push_warning("Could not remember that onboarding was seen.")
	hide()
	finished.emit()


func _button(parent: Control, text: String, action: Callable) -> Button:
	var button := Button.new()
	button.text = text
	button.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	button.pressed.connect(action)
	parent.add_child(button)
	return button
