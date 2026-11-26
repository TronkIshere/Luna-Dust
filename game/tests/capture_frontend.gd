extends SceneTree
## #298 evidence captures, rendered by Godot from the imported art. Run with the renderer (not --headless):
##   godot --path game --script res://tests/capture_frontend.gd -- <existing output directory>
## Writes title_screen.png (key art + logo + dust, 1280x720 detail layer), logo_64.png (the logo at 64x64),
## ui_kit_states.png (every kit component in its 5 states, plus live themed controls) and loading_<region>.png.

const ART := "res://assets/art/frontend/"
const STATES := ["normal", "hover", "pressed", "focus", "disabled"]
# 9-slice strips: frame size and the theme stylebox whose margins they use
const NINE := [
	["panel", Vector2i(24, 24), "panel", "PanelContainer", Vector2(56, 28)],
	["button", Vector2i(32, 16), "normal", "Button", Vector2(56, 18)],
	["tab", Vector2i(32, 14), "tab_unselected", "TabBar", Vector2(56, 16)],
	["tooltip", Vector2i(16, 16), "panel", "TooltipPanel", Vector2(56, 18)],
	["dialog", Vector2i(32, 32), "panel", "PopupPanel", Vector2(56, 34)],
	["list_row", Vector2i(32, 14), "hovered", "ItemList", Vector2(56, 14)],
	["focus_frame", Vector2i(16, 16), "focus", "HSlider", Vector2(56, 18)],
	["slider_track", Vector2i(16, 6), "slider", "HSlider", Vector2(56, 6)],
	["slider_fill", Vector2i(16, 6), "grabber_area", "HSlider", Vector2(56, 6)],
]
const ICON_STRIPS := [["slider_grabber", Vector2i(8, 12)], ["selector_left", Vector2i(8, 12)], ["selector_right", Vector2i(8, 12)],
	["toggle_off", Vector2i(12, 12)], ["toggle_on", Vector2i(12, 12)], ["cursor", Vector2i(12, 12)]]

var out := ""


func _initialize() -> void:
	_capture.call_deferred()


func _capture() -> void:
	var arguments := OS.get_cmdline_user_args()
	if arguments.size() != 1 or not DirAccess.dir_exists_absolute(arguments[0]):
		push_error("Pass one existing capture directory after --.")
		quit(1)
		return
	out = arguments[0]
	await _title()
	await _logo()
	await _kit()
	for region in ["ruins", "tidecaves", "sanctuary"]:
		await _loading(region)
	quit(0)


func _viewport(size: Vector2i) -> SubViewport:
	var viewport := SubViewport.new()
	viewport.size = size
	viewport.render_target_update_mode = SubViewport.UPDATE_ALWAYS
	viewport.canvas_item_default_texture_filter = Viewport.DEFAULT_CANVAS_ITEM_TEXTURE_FILTER_NEAREST
	root.add_child(viewport)
	return viewport


func _save(viewport: SubViewport, file: String, scale := 1) -> void:
	for i in 3:
		await process_frame
	await RenderingServer.frame_post_draw
	var image := viewport.get_texture().get_image()
	if scale > 1:
		image.resize(image.get_width() * scale, image.get_height() * scale, Image.INTERPOLATE_NEAREST)
	image.save_png(out.path_join(file))
	viewport.queue_free()


func _title() -> void:
	var viewport := _viewport(TitleBackdrop.SIZE)
	viewport.add_child((load("res://scenes/ui/title_backdrop.tscn") as PackedScene).instantiate())
	await _save(viewport, "title_screen.png")


## The logo icon drawn for 64x64, and the full logo reduced to 64 px wide (box filter, as a launcher would), each at
## 1x and enlarged x4 for inspection.
func _logo() -> void:
	var viewport := _viewport(Vector2i(640, 360))
	_rect(viewport, Vector2(640, 360), Color("#121212"))
	var icon := PhaseArt.texture("title", "icon")
	var full := Image.create_empty(64, 64, false, Image.FORMAT_RGBA8)
	var emblem := icon.get_image()
	emblem.resize(40, 40, Image.INTERPOLATE_NEAREST)
	var wordmark := PhaseArt.texture("title", "wordmark").get_image()
	wordmark.resize(64, 20, Image.INTERPOLATE_NEAREST)
	full.blit_rect(emblem, Rect2i(0, 0, 40, 40), Vector2i(12, 2))
	full.blit_rect(wordmark, Rect2i(0, 0, 64, 20), Vector2i(0, 44))
	var reduced := ImageTexture.create_from_image(full)
	_tex(viewport, icon, Vector2(16, 16), 1)
	_tex(viewport, icon, Vector2(96, 16), 4)
	_tex(viewport, reduced, Vector2(16, 300), 1)
	_tex(viewport, reduced, Vector2(368, 16), 4)
	_text(viewport, "Launcher emblem (1x, x4)", Vector2(96, 276))
	_text(viewport, "Emblem and wordmark (1x, x4)", Vector2(368, 276))
	await _save(viewport, "logo_64.png", 2)


func _kit() -> void:
	var theme: Theme = load("res://assets/ui/ui_kit_theme.tres")
	var viewport := _viewport(Vector2i(640, 400))
	_rect(viewport, Vector2(640, 400), Color("#1A1F1E"))
	for i in STATES.size():
		_text(viewport, STATES[i], Vector2(92 + i * 64, 2))
	var y := 18
	for row in NINE:
		var reference := theme.get_stylebox(row[2], row[3]) as StyleBoxTexture
		_text(viewport, row[0], Vector2(4, y + row[4].y / 2 - 7))
		for i in STATES.size():
			var box := reference.duplicate() as StyleBoxTexture
			box.region_rect = Rect2(i * row[1].x, 0, row[1].x, row[1].y)
			box.draw_center = true
			var panel := Panel.new()
			panel.add_theme_stylebox_override("panel", box)
			panel.position = Vector2(92 + i * 64, y)
			panel.size = row[4]
			viewport.add_child(panel)
		y += int(row[4].y) + 4
	for row in ICON_STRIPS:
		var strip := PhaseArt.texture("controls", row[0])
		if strip == null:
			strip = load(ART + "ui/%s.png" % row[0]) as Texture2D
		_text(viewport, row[0], Vector2(4, y - 1))
		for i in STATES.size():
			_tex(viewport, _frame(strip, i, row[1]), Vector2(92 + i * 64 + 22, y), 1)
		y += row[1].y + 3
	var glyphs := ["bleed", "blight", "stun", "mark", "weaken", "blind", "guard", "taunt"]
	for row in [["Statuses", "status", glyphs], ["Accessible", "status_cb", glyphs],
			["Rarity", "status", ["common", "uncommon", "rare", "story"]]]:
		_text(viewport, row[0], Vector2(4, y - 1))
		for i in row[2].size():
			var marker := Sprite2D.new()
			marker.centered = false
			marker.texture = PhaseArt.texture(row[1], row[2][i])
			marker.position = Vector2(92 + i * 15, y)
			marker.scale = Vector2(0.5, 0.5)
			viewport.add_child(marker)
		y += 15
	# live controls with the theme: a focused button, a disabled one, a selector, a toggle, a slider, tabs and a list
	var live := HBoxContainer.new()
	live.theme = theme
	live.position = Vector2(4, y + 4)
	live.add_theme_constant_override("separation", 6)
	viewport.add_child(live)
	var focused := Button.new()
	focused.text = "Continue"
	live.add_child(focused)
	var disabled := Button.new()
	disabled.text = "Online"
	disabled.disabled = true
	live.add_child(disabled)
	var toggle := CheckBox.new()
	toggle.text = "Hints"
	toggle.button_pressed = true
	live.add_child(toggle)
	var slider := HSlider.new()
	slider.custom_minimum_size = Vector2(80, 12)
	slider.value = 60
	live.add_child(slider)
	var tabs := TabBar.new()
	tabs.clip_tabs = false
	for title in ["Display", "Audio", "Language"]:
		tabs.add_tab(title)
	live.add_child(tabs)
	for node: Control in [focused, disabled, toggle, tabs]:
		node.auto_translate_mode = Node.AUTO_TRANSLATE_MODE_DISABLED
	await process_frame
	focused.grab_focus()
	await _save(viewport, "ui_kit_states.png", 2)


## One loading screen at the detail layer: the illustration above a 72 world px strip holding the dust vial (shown
## here at 2x, as world-tier art sits on the detail layer) at a sample fill.
func _loading(region: String) -> void:
	var viewport := _viewport(Vector2i(640, 360))
	var screen := LoadingScreen.new()
	screen.region = region
	viewport.add_child(screen)
	screen._show({"ruins": 0.35, "tidecaves": 0.7, "sanctuary": 1.0}[region])
	await _save(viewport, "loading_%s.png" % region, 2)


func _frame(strip: Texture2D, index: int, size: Vector2i) -> AtlasTexture:
	var frame := AtlasTexture.new()
	frame.atlas = strip
	frame.region = Rect2(index * size.x, 0, size.x, size.y)
	return frame


func _tex(parent: Node, texture: Texture2D, at: Vector2, scale: int) -> void:
	var sprite := Sprite2D.new()
	sprite.centered = false
	sprite.texture = texture
	sprite.position = at
	sprite.scale = Vector2(scale, scale)
	parent.add_child(sprite)


func _rect(parent: Node, size: Vector2, color: Color) -> void:
	var rect := ColorRect.new()
	rect.size = size
	rect.color = color
	parent.add_child(rect)


func _text(parent: Node, text: String, at: Vector2) -> void:
	var label := Label.new()
	label.auto_translate_mode = Node.AUTO_TRANSLATE_MODE_DISABLED
	label.text = text
	label.position = at
	label.add_theme_color_override("font_color", Color("#96968A"))
	parent.add_child(label)
