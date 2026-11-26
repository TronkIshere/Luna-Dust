class_name KitSelector
extends PanelContainer
## The UI kit's selector (#298 strips, #299): "< value >". Left/right (keyboard, controller or the arrows) steps
## through the options; the focus frame is the kit's focus overlay.

signal changed(value: Variant)

const ART := "res://assets/art/frontend/ui/"

var options: Array = []          # [[value, label id or literal], ...]
var index := 0
var translate := true            # false for values shown in their own language (language names)
var _label := Label.new()


func _init(choices: Array = [], current: Variant = null, translated := true) -> void:
	options = choices
	translate = translated
	focus_mode = Control.FOCUS_ALL
	mouse_filter = Control.MOUSE_FILTER_STOP
	custom_minimum_size = Vector2(150, 16)
	add_theme_stylebox_override("panel", StyleBoxEmpty.new())
	var row := HBoxContainer.new()
	row.add_theme_constant_override("separation", 4)
	add_child(row)
	row.add_child(_arrow("selector_left", -1))
	_label.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	_label.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	if not translate:
		_label.auto_translate_mode = Node.AUTO_TRANSLATE_MODE_DISABLED
	row.add_child(_label)
	row.add_child(_arrow("selector_right", 1))
	for i in options.size():
		if options[i][0] == current:
			index = i
	_show()
	focus_entered.connect(_focus.bind(true))
	focus_exited.connect(_focus.bind(false))


func value() -> Variant:
	return options[index][0] if not options.is_empty() else null


func step(direction: int) -> void:
	if options.is_empty():
		return
	index = wrapi(index + direction, 0, options.size())
	_show()
	changed.emit(value())


func _gui_input(event: InputEvent) -> void:
	if event.is_action_pressed("ui_left"):
		step(-1)
		accept_event()
	elif event.is_action_pressed("ui_right") or event.is_action_pressed("ui_accept"):
		step(1)
		accept_event()


func _show() -> void:
	if not options.is_empty():
		_label.text = str(options[index][1])


func _focus(on: bool) -> void:
	var overlay: StyleBox = get_theme_stylebox("focus", "Button") if on else StyleBoxEmpty.new()
	add_theme_stylebox_override("panel", overlay if overlay else StyleBoxEmpty.new())


func _arrow(strip: String, direction: int) -> TextureButton:
	var sheet := PhaseArt.texture("controls", strip)
	if sheet == null:
		sheet = load(ART + strip + ".png") as Texture2D
	var button := TextureButton.new()
	button.focus_mode = Control.FOCUS_NONE
	button.texture_normal = _frame(sheet, 0)
	button.texture_hover = _frame(sheet, 1)
	button.texture_pressed = _frame(sheet, 2)
	button.texture_disabled = _frame(sheet, 4)
	button.pressed.connect(step.bind(direction))
	return button


static func _frame(sheet: Texture2D, i: int) -> AtlasTexture:
	var frame := AtlasTexture.new()
	frame.atlas = sheet
	frame.region = Rect2(i * 8, 0, 8, 12)
	return frame
