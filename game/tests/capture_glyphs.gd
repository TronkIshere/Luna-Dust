extends SceneTree
## #287 AC 2: renders every Vietnamese precomposed letter at 12 px (body) and 16 px (heading), and the title at 24 px.
## Run with the renderer (not --headless) and pass an existing output directory after --. Writes glyphs.png (640x360).

const VI := "aàảãáạăằẳẵắặâầẩẫấậeèẻẽéẹêềểễếệiìỉĩíịoòỏõóọôồổỗốộơờởỡớợuùủũúụưừửữứựyỳỷỹýỵđ"


func _initialize() -> void:
	_capture.call_deferred()


func _capture() -> void:
	var arguments := OS.get_cmdline_user_args()
	if arguments.size() != 1 or not DirAccess.dir_exists_absolute(arguments[0]):
		push_error("Pass one existing capture directory after --.")
		quit(1)
		return
	root.size = Vector2i(640, 360)
	var panel := ColorRect.new()
	panel.color = Color("#121212")
	panel.size = Vector2(640, 360)
	root.add_child(panel)
	var body: Font = load("res://assets/fonts/body_readable.tres")
	var heading: Font = load("res://assets/fonts/heading_16.tres")
	var rows := VBoxContainer.new()
	rows.position = Vector2(8, 4)
	rows.add_theme_constant_override("separation", 2)
	panel.add_child(rows)
	_line(rows, "Luna Dust", preload("res://assets/fonts/body_12.tres"), 24)
	_line(rows, "13 px body (Be Vietnam Pro)", body, 13, Color("#96968A"))
	for part in [VI.substr(0, 37), VI.substr(37), VI.to_upper().substr(0, 37), VI.to_upper().substr(37)]:
		_line(rows, part, body, 13)
	_line(rows, "Tiếng Việt: Người Tỉnh Dậy thức giấc trên mỏm đá. Hội Quán đang chờ.", body, 13)
	_line(rows, "16 px heading (Unifont)", body, 13, Color("#96968A"))
	for part in [VI.substr(0, 35), VI.substr(35), VI.to_upper().substr(0, 35), VI.to_upper().substr(35)]:
		_line(rows, part, heading, 16)
	await process_frame
	await RenderingServer.frame_post_draw
	root.get_texture().get_image().save_png(arguments[0].path_join("glyphs.png"))
	quit(0)


func _line(parent: Node, text: String, font: Font, size: int, color := Color("#D2D2C6")) -> void:
	var label := Label.new()
	label.auto_translate_mode = Node.AUTO_TRANSLATE_MODE_DISABLED
	label.text = text
	label.add_theme_font_override("font", font)
	label.add_theme_font_size_override("font_size", size)
	label.add_theme_color_override("font_color", color)
	parent.add_child(label)
