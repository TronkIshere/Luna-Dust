class_name ConfirmPanel
extends Control
## The UI kit dialog (#298) for a yes/no question. Confirm always sits on the left and cancel on the right
## (spec §4.4 item 5); Esc or B cancels. Focus starts on cancel, so a stray press never confirms.

signal confirmed
signal cancelled

var yes := Button.new()
var no := Button.new()
var _ids: Array = []


static func make(parent: Node, title_id: String, body_id: String, yes_id: String, no_id: String) -> ConfirmPanel:
	var panel := ConfirmPanel.new()
	panel._ids = [title_id, body_id, yes_id, no_id]
	parent.add_child(panel)
	return panel


func _ready() -> void:
	theme = load("res://assets/ui/ui_kit_theme.tres")
	set_anchors_preset(Control.PRESET_FULL_RECT)
	size = Vector2(640, 360)   # the world screen; anchors cannot resolve under a CanvasLayer
	mouse_filter = Control.MOUSE_FILTER_STOP
	var shade := ColorRect.new()
	shade.color = Color(0.07, 0.07, 0.07, 0.85)
	shade.size = Vector2(640, 360)
	add_child(shade)
	var dialog := PanelContainer.new()
	dialog.theme_type_variation = &"PopupPanel"
	dialog.position = Vector2(150, 110)
	dialog.custom_minimum_size = Vector2(340, 0)
	add_child(dialog)
	var rows := VBoxContainer.new()
	rows.add_theme_constant_override("separation", 6)
	dialog.add_child(rows)
	var title := Label.new()
	title.text = _ids[0]
	title.theme_type_variation = &"HeadingLabel"
	rows.add_child(title)
	var body := Label.new()
	body.text = _ids[1]
	body.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	body.custom_minimum_size = Vector2(320, 0)
	rows.add_child(body)
	var buttons := HBoxContainer.new()
	buttons.alignment = BoxContainer.ALIGNMENT_CENTER
	buttons.add_theme_constant_override("separation", 24)
	rows.add_child(buttons)
	yes.text = _ids[2]
	no.text = _ids[3]
	buttons.add_child(yes)
	buttons.add_child(no)
	yes.pressed.connect(func() -> void:
		confirmed.emit()
		queue_free())
	no.pressed.connect(_cancel)
	UiFocus.later(no)


func _unhandled_input(event: InputEvent) -> void:
	if event.is_action_pressed("ui_cancel"):
		get_viewport().set_input_as_handled()
		_cancel()


func _cancel() -> void:
	cancelled.emit()
	queue_free()
