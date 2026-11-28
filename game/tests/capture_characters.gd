extends SceneTree
## #329: capture all authored characters in both views, plus the six wake poses.
## Run with the renderer: godot --path game --script res://tests/capture_characters.gd -- <existing output directory>
## Writes characters_main.png, characters_recruits.png and characters_npcs.png (each rendered x2), and
## portraits_main.png and portraits_recruits.png (#296: every expression strip at its 2x-density art size).

const NPC_ART := "res://assets/art/characters/canto_npcs/"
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
	await _silhouettes()
	await _portraits(["awakened", "julian", "alice", "merchant", "knight", "rogue", "barber", "dustreader", "priestess"], "portraits_main.png")
	await _portraits(RECRUITS, "portraits_recruits.png")
	quit(0)


## Combat idle above the map south, east and north views.
func _pairs(ids: Array, file: String) -> void:
	var viewport := _viewport(Vector2i(ids.size() * 116 + 12, 287))
	for i in ids.size():
		var id: String = ids[i]
		var x := 8 + i * 116
		_text(viewport, id, Vector2(x, 4))
		var combat := CharacterArt.frames(id, true)
		_draw(viewport, combat.get_frame_texture(&"idle", 0), Vector2(x, 25), 0.45)
		var guest := id in ["julian", "alice"]
		var walk := load(NPC_ART + id + ".tres") as SpriteFrames if guest else CharacterArt.frames(id, false)
		_draw(viewport, walk.get_frame_texture(&"walk_S", 0), Vector2(x + 24, 141), 0.95)
		_draw(viewport, walk.get_frame_texture(&"walk_E", 0), Vector2(x + 1, 213), 0.8)
		_draw(viewport, walk.get_frame_texture(&"walk_N", 0), Vector2(x + 56, 213), 0.8)
	await _save(viewport, file, 1)


func _npcs() -> void:
	var viewport := _viewport(Vector2i(640, 360))
	var ids := ["dust_merchant", "old_woman", "child", "corwin", "marta", "ines", "odo", "pell"]
	for i in ids.size():
		var id: String = ids[i]
		var at := Vector2(8 + (i % 4) * 156, 5 + (i / 4) * 110)
		_text(viewport, id, at)
		var frames := load(NPC_ART + id + ".tres") as SpriteFrames
		for pose in frames.get_frame_count(&"idle"):
			_draw(viewport, frames.get_frame_texture(&"idle", pose), at + Vector2(pose * 60, 14), 1.0)
	_text(viewport, "Awakened wake-up", Vector2(8, 245))
	for f in 6:
		_draw(viewport, CharacterArt.AWAKENED_WAKE.get_frame_texture(&"wake", f), Vector2(8 + f * 101, 265), 2.0)
	await _save(viewport, "characters_npcs.png", 1)


func _silhouettes() -> void:
	var cast: Dictionary[String, Texture2D] = {}
	for id: String in MAIN + RECRUITS:
		cast[id] = CharacterArt.frames(id, true).get_frame_texture(&"idle", 0)
	for id: String in ["dust_merchant", "old_woman", "child", "corwin", "marta", "ines", "odo", "pell"]:
		var frames := load(NPC_ART + id + ".tres") as SpriteFrames
		cast[id] = frames.get_frame_texture(&"idle", 0)
	for id: String in ["registrar", "quartermaster", "recruiter"]:
		cast[id] = load("res://assets/art/environment/canto_mmo/%s.png" % id)
	for id: String in PlaceholderArt.enemy_ids():
		cast[id.trim_prefix("canto1:")] = PlaceholderArt.enemy_frames(id, true).get_frame_texture(&"idle", 0)
	var viewport := _viewport(Vector2i(992, 24 + ceili(cast.size() / 8.0) * 111))
	(viewport.get_child(0) as ColorRect).color = Color("#9C9A82")
	_text(viewport, "Canto I | In-game silhouettes", Vector2(7, 3))
	var i := 0
	for id: String in cast:
		var frame := CharacterArt.frame_image(cast[id])
		var art := frame.get_region(frame.get_used_rect())
		var x := 8 + (i % 8) * 123
		var y := 25 + (i / 8) * 111
		var scale := minf(106.0 / art.get_width(), 77.0 / art.get_height())
		var drawn := Vector2(art.get_size()) * scale
		_draw(viewport, ImageTexture.create_from_image(art), Vector2(x + (106 - drawn.x) / 2.0, y + 78 - drawn.y), scale).self_modulate = Color.BLACK
		_text(viewport, id.replace("_", " "), Vector2(x, y + 82))
		(viewport.get_child(viewport.get_child_count() - 1) as Label).add_theme_color_override("font_color", Color("#1B1A16"))
		i += 1
	await _save(viewport, "characters_silhouettes.png", 1)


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
	_draw(parent, atlas, at, float(scale))


func _draw(parent: Node, texture: Texture2D, at: Vector2, scale: float) -> Sprite2D:
	var sprite := Sprite2D.new()
	sprite.centered = false
	sprite.texture = texture
	sprite.position = at
	sprite.scale = Vector2.ONE * scale
	parent.add_child(sprite)
	return sprite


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
