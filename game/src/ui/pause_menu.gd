class_name PauseMenu
extends Control
## Pause (#299, spec §4.4 item 10): Resume, Settings, Journal, and Quit to Sanctuary or title. During an expedition
## Quit first shows the GDD §9 consequence (leaving outside combat is a Desperate Retreat); in combat Quit is not
## offered (combat ends only by victory, Retreat or wipe). Esc or B goes back one step.

signal resumed
signal quit_confirmed      # the owner performs the quit: a Desperate Retreat in an expedition, else the title

var state := "free"        # "combat" | "expedition" | "free"
var buttons: Dictionary = {}
var journal_entries: Array[Dictionary] = []
var _panel := PanelContainer.new()
var _confirm: Control
var _overlay: Control      # settings or journal, opened over the menu


func _init(current_state := "free") -> void:
	state = current_state


func _ready() -> void:
	theme = load("res://assets/ui/ui_kit_theme.tres")
	set_anchors_preset(Control.PRESET_FULL_RECT)
	size = Vector2(640, 360)   # the world screen; anchors cannot resolve under a CanvasLayer
	mouse_filter = Control.MOUSE_FILTER_STOP
	var shade := ColorRect.new()
	shade.color = Color(0.07, 0.07, 0.07, 0.85)
	shade.size = Vector2(640, 360)
	add_child(shade)
	_panel.position = Vector2(240, 96)
	_panel.custom_minimum_size = Vector2(160, 0)
	add_child(_panel)
	var rows := VBoxContainer.new()
	rows.add_theme_constant_override("separation", 4)
	_panel.add_child(rows)
	var title := Label.new()
	title.text = "ui.pause.title"
	title.theme_type_variation = &"HeadingLabel"
	rows.add_child(title)
	for entry: Array in [["resume", "ui.pause.resume", resume], ["settings", "ui.title.settings", _open_settings],
		["journal", "ui.pause.journal", _open_journal], ["quit", "ui.pause.quit_title", _quit]]:
		var button := Button.new()
		button.text = entry[1]
		button.pressed.connect(entry[2])
		rows.add_child(button)
		buttons[entry[0]] = button
	update_context(state)
	UiFocus.later(buttons["resume"])


func update_context(current_state: String, command_pending := false) -> void:
	state = current_state
	var leave: Button = buttons["quit"]
	leave.text = "ui.pause.leave_expedition" if state == "expedition" else "ui.pause.quit_title"
	leave.disabled = state == "combat" or command_pending
	leave.tooltip_text = "ui.pause.no_quit_combat" if state == "combat" else ""
	if leave.disabled and is_instance_valid(_confirm):
		_confirm.queue_free()
		_confirm = null
		UiFocus.later(buttons["resume"])


func resume() -> void:
	resumed.emit()
	queue_free()


func _unhandled_input(event: InputEvent) -> void:
	if event.is_action_pressed("ui_cancel"):
		get_viewport().set_input_as_handled()
		if is_instance_valid(_confirm):
			_close_confirm()
		elif not is_instance_valid(_overlay):
			resume()


func _open_settings() -> void:
	_overlay = SettingsScreen.new()
	_overlay.closed.connect(_back_from_overlay)
	add_child(_overlay)


func _open_journal() -> void:
	var journal := Journal.new()
	journal.entries = journal_entries
	_overlay = journal
	_overlay.name = "Journal"
	_overlay.closed.connect(_back_from_overlay)
	add_child(_overlay)


func _back_from_overlay() -> void:
	UiFocus.later(buttons["resume"])


func _quit() -> void:
	if buttons["quit"].disabled:
		return
	if state != "expedition":
		quit_confirmed.emit()
		queue_free()
		return
	_confirm = ConfirmPanel.make(self, "ui.pause.leave_title", "ui.pause.leave_body", "ui.pause.leave", "ui.pause.stay")
	_confirm.confirmed.connect(func() -> void:
		quit_confirmed.emit()
		queue_free())
	_confirm.cancelled.connect(_close_confirm)


func _close_confirm() -> void:
	if is_instance_valid(_confirm):
		_confirm.queue_free()
	UiFocus.later(buttons["quit"])


## The journal shows entries the caller has unlocked.
class Journal extends Control:
	signal closed
	var entries: Array[Dictionary] = []

	func _ready() -> void:
		set_anchors_preset(Control.PRESET_FULL_RECT)
		size = Vector2(640, 360)   # the world screen; anchors cannot resolve under a CanvasLayer
		mouse_filter = Control.MOUSE_FILTER_STOP
		var panel := PanelContainer.new()
		panel.position = Vector2(140, 80)
		panel.custom_minimum_size = Vector2(360, 0)
		add_child(panel)
		var rows := VBoxContainer.new()
		panel.add_child(rows)
		var title := Label.new()
		title.text = "ui.pause.journal"
		title.theme_type_variation = &"HeadingLabel"
		rows.add_child(title)
		if entries.is_empty():
			var empty := Label.new()
			empty.text = "ui.journal.empty"
			empty.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
			empty.custom_minimum_size = Vector2(340, 0)
			rows.add_child(empty)
		else:
			var scroll := ScrollContainer.new()
			scroll.custom_minimum_size = Vector2(340, 168)
			scroll.horizontal_scroll_mode = ScrollContainer.SCROLL_MODE_DISABLED
			rows.add_child(scroll)
			var content := VBoxContainer.new()
			content.size_flags_horizontal = Control.SIZE_EXPAND_FILL
			scroll.add_child(content)
			for entry in entries:
				var heading := Label.new()
				heading.text = entry["title"]
				content.add_child(heading)
				var body := Label.new()
				body.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
				body.text = entry["body"]
				content.add_child(body)
		var back := Button.new()
		back.text = "ui.common.back"
		back.pressed.connect(close)
		rows.add_child(back)
		UiFocus.later(back)

	func close() -> void:
		closed.emit()
		queue_free()

	func _unhandled_input(event: InputEvent) -> void:
		if event.is_action_pressed("ui_cancel"):
			get_viewport().set_input_as_handled()
			close()
