extends SceneTree
## #293 AC 3: each character side by side in both views, at game scale (combat 80x160, exploration 32x48 shown x2).
## Run with the renderer: godot --path game --script res://tests/capture_characters.gd -- <existing output directory>
## Writes characters_main.png, characters_recruits.png and characters_npcs.png (each rendered x2), and
## portraits_main.png and portraits_recruits.png (#296: every expression strip at its 2x-density art size).

const ART := "res://assets/art/characters/"
const MAIN := ["awakened", "knight", "rogue", "barber", "dustreader", "priestess", "julian", "alice"]
const RECRUITS := ["knight_r1", "knight_r2", "rogue_r1", "rogue_r2", "barber_r1", "barber_r2", "dustreader_r1", "dustreader_r2",
	"priestess_r1", "priestess_r2"]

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
	await _pairs(MAIN, "characters_main.png")
	await _pairs(RECRUITS, "characters_recruits.png")
	await _npcs()
	await _portraits(["awakened", "julian", "alice", "merchant", "knight", "rogue", "barber", "dustreader", "priestess"], "portraits_main.png")
	await _portraits(RECRUITS, "portraits_recruits.png")
	quit(0)


## Per character: the combat idle frame above its exploration idle frames (down, right, up) at x2.
func _pairs(ids: Array, file: String) -> void:
	var viewport := _viewport(Vector2i(maxi(640, ids.size() * 84 + 8), 360))
	for i in ids.size():
		var x := 8 + i * 84
		_frame(viewport, ART + ids[i] + "_rig.png", 0, Vector2i(80, 160), Vector2(x, 20), 1)
		# exploration idle frames of the 7-column sheet: down (x2), right and up (x1)
		_frame(viewport, ART + ids[i] + "_map.png", 0, Vector2i(32, 48), Vector2(x, 190), 2)
		_frame(viewport, ART + ids[i] + "_map.png", 14, Vector2i(32, 48), Vector2(x + 16, 290), 1)
		_frame(viewport, ART + ids[i] + "_map.png", 21, Vector2i(32, 48), Vector2(x + 48, 290), 1)
		_text(viewport, ids[i], Vector2(x, 2))
	await _save(viewport, file)


func _npcs() -> void:
	var viewport := _viewport(Vector2i(640, 360))
	var x := 8
	for id in ["merchant", "old_woman", "child"]:
		_text(viewport, id, Vector2(x, 2))
		for col in 4:
			_frame(viewport, ART + id + "_map.png", col * 5, Vector2i(32, 48), Vector2(x + (col % 2) * 66, 20 + (col / 2) * 98), 2)
		x += 140
	for i in 5:
		var id: String = ["corwin", "marta", "ines", "odo", "pell"][i]
		_text(viewport, id, Vector2(8 + i * 70, 216))
		_frame(viewport, ART + id + "_map.png", 0, Vector2i(32, 48), Vector2(8 + i * 70, 232), 2)
	_text(viewport, "awakened wake-up", Vector2(430, 2))
	for f in 6:
		_frame(viewport, ART + "awakened_wake.png", f, Vector2i(32, 48), Vector2(430 + (f % 3) * 68, 20 + (f / 3) * 100), 2)
	await _save(viewport, "characters_npcs.png")


## Expression portraits at art size (the native detail layer): one row per character, expressions left to right.
func _portraits(ids: Array, file: String) -> void:
	var viewport := _viewport(Vector2i(128 + 6 * 100, 24 + ids.size() * 100))
	var names := ["steady", "strained", "afraid", "dying", "surprised", "doubtful"]
	for i in names.size():
		_text(viewport, names[i], Vector2(128 + i * 100, 4))
	for row in ids.size():
		var sheet: Texture2D = load("res://assets/art/portraits/%s.png" % ids[row])
		_text(viewport, ids[row], Vector2(8, 60 + row * 100))
		for f in sheet.get_width() / 96:
			var column: int = f if ids[row] != "merchant" else [0, 4, 5][f]
			_frame(viewport, "res://assets/art/portraits/%s.png" % ids[row], f, Vector2i(96, 96), Vector2(128 + column * 100, 24 + row * 100), 1)
	await _save(viewport, file, 1)


func _viewport(size: Vector2i) -> SubViewport:
	var viewport := SubViewport.new()
	viewport.size = size
	viewport.render_target_update_mode = SubViewport.UPDATE_ALWAYS
	viewport.canvas_item_default_texture_filter = Viewport.DEFAULT_CANVAS_ITEM_TEXTURE_FILTER_NEAREST
	root.add_child(viewport)
	var back := ColorRect.new()
	back.color = Color("#2E3A30")
	back.size = Vector2(size)
	viewport.add_child(back)
	return viewport


func _frame(parent: Node, path: String, index: int, cell: Vector2i, at: Vector2, scale: int) -> void:
	var sheet: Texture2D = load(path)
	var cols := sheet.get_width() / cell.x
	var atlas := AtlasTexture.new()
	atlas.atlas = sheet
	atlas.region = Rect2((index % cols) * cell.x, (index / cols) * cell.y, cell.x, cell.y)
	var sprite := Sprite2D.new()
	sprite.centered = false
	sprite.texture = atlas
	sprite.position = at
	sprite.scale = Vector2(scale, scale)
	parent.add_child(sprite)


func _text(parent: Node, text: String, at: Vector2) -> void:
	var label := Label.new()
	label.auto_translate_mode = Node.AUTO_TRANSLATE_MODE_DISABLED
	label.text = text
	label.position = at
	label.add_theme_color_override("font_color", Color("#D2D2C6"))
	parent.add_child(label)


func _save(viewport: SubViewport, file: String, scale := 2) -> void:
	for i in 3:
		await process_frame
	await RenderingServer.frame_post_draw
	var image := viewport.get_texture().get_image()
	if scale > 1:
		image.resize(image.get_width() * scale, image.get_height() * scale, Image.INTERPOLATE_NEAREST)
	image.save_png(out.path_join(file))
	viewport.queue_free()
