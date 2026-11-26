class_name LoadingScreen
extends Control
## Loading (#299, spec §5.5): a region illustration on the detail layer, a rotating EN/VI tip and the dust vial.
## The vial shows real progress only: a threaded resource load, or progress reported by a download (report()).
## It finishes the frame the work finishes: no minimum time, no fake delay.

signal finished(resource: Resource)

const ART := "res://assets/art/frontend/"
const TIPS := ["ui.loading.tip_1", "ui.loading.tip_2", "ui.loading.tip_3", "ui.loading.tip_4", "ui.loading.tip_5", "ui.loading.tip_6"]
const TIP_SECONDS := 6.0
const LOADING_DUST := preload("res://src/ui/loading_dust.gdshader")

var region := "ruins"
var path := ""                    # the resource being loaded with ResourceLoader's threads, if any
var progress := 0.0               # 0..1, what the vial shows
var history: Array[float] = []    # every progress value shown (tests check it never runs backwards)
var bar := TextureProgressBar.new()
var tip := Label.new()
var _tip_index := 0
var _tip_time := 0.0
var _done := false
var _dust_material: ShaderMaterial
var _dust_levels: Array = []
var _stream_time := 0.0
var _grain_time := 0.0


## Loads `scene_path` in the background behind the region's illustration, then switches to it.
static func change_scene(tree: SceneTree, scene_path: String, region_id: String) -> LoadingScreen:
	var screen := LoadingScreen.new()
	screen.region = region_id
	screen.path = scene_path
	screen.finished.connect(func(resource: Resource) -> void:
		if resource is PackedScene:
			tree.change_scene_to_packed(resource))
	var layer := CanvasLayer.new()
	layer.layer = 100
	tree.root.add_child(layer)
	layer.add_child(screen)
	screen.tree_exited.connect(layer.queue_free)
	return screen


func _ready() -> void:
	theme = load("res://assets/ui/ui_kit_theme.tres")
	set_anchors_preset(Control.PRESET_FULL_RECT)
	size = Vector2(640, 360)   # the world screen; anchors cannot resolve under a CanvasLayer
	mouse_filter = Control.MOUSE_FILTER_STOP
	DetailLayer.enter(get_tree())
	var back := ColorRect.new()
	back.color = Color("#121212")
	back.size = Vector2(640, 360)
	add_child(back)
	var art := Sprite2D.new()
	art.centered = false
	art.scale = Vector2(0.5, 0.5)
	var replacement := PhaseArt.texture("loading", region)
	art.texture = replacement if replacement != null else load(ART + "loading/%s.png" % region)
	art.texture_filter = DetailLayer.filter_for(get_tree())
	add_child(art)
	tip.position = Vector2(16, 294)
	tip.size = Vector2(608, 30)
	tip.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	tip.text = TIPS[0]
	add_child(tip)
	bar.texture_under = load(ART + "loading/vial_under.png")
	bar.texture_progress = load(ART + "loading/vial_fill.png")
	bar.texture_over = load(ART + "loading/vial_over.png")
	bar.max_value = 1.0
	bar.step = 0.0
	bar.position = Vector2(240, 330)
	add_child(bar)
	_mount_slanted_vial()
	if not path.is_empty() and ResourceLoader.load_threaded_request(path) != OK:
		push_error("Could not start loading " + path)
		_finish(null)


func _exit_tree() -> void:
	DetailLayer.exit(get_tree())


## Progress reported by work the screen cannot observe itself (a pack download, #114).
func report(fraction: float) -> void:
	_show(fraction)
	if fraction >= 1.0 and path.is_empty():
		_finish(null)


func _process(delta: float) -> void:
	if _dust_material != null:
		_stream_time = maxf(0.0, _stream_time - delta)
		var animate: bool = _stream_time > 0.0 and not GameSettings.value("flicker_reduction")
		if animate:
			_grain_time += delta
		_dust_material.set_shader_parameter("grain_time", _grain_time)
		_dust_material.set_shader_parameter("stream_on", 1.0 if animate else 0.0)
	_tip_time += delta
	if _tip_time >= TIP_SECONDS:
		_tip_time = 0.0
		_tip_index = (_tip_index + 1) % TIPS.size()
		tip.text = TIPS[_tip_index]
	if path.is_empty() or _done:
		return
	var amount: Array = []
	match ResourceLoader.load_threaded_get_status(path, amount):
		ResourceLoader.THREAD_LOAD_IN_PROGRESS:
			_show(float(amount[0]) if not amount.is_empty() else progress)
		ResourceLoader.THREAD_LOAD_LOADED:
			_show(1.0)
			_finish(ResourceLoader.load_threaded_get(path))
		_:
			push_error("Loading failed: " + path)
			_finish(null)


func _show(fraction: float) -> void:
	var previous := progress
	progress = maxf(progress, clampf(fraction, 0.0, 1.0))   # real progress never runs backwards
	bar.value = progress
	history.append(progress)
	if _dust_material != null:
		_dust_material.set_shader_parameter("fill_y", _dust_levels[roundi(progress * 100.0)])
		if progress > previous and progress < 1.0:
			_stream_time = 0.45
		elif progress >= 1.0:
			_stream_time = 0.0


func _mount_slanted_vial() -> void:
	var data := PhaseArt.table("vial")
	if data.is_empty():
		return
	var glass := PhaseArt.texture("vial", "glass")
	var mask := PhaseArt.texture("vial", "mask")
	if glass == null or mask == null:
		return
	_dust_levels = data["levels"]
	var at := Vector2((640.0 - glass.get_width()) / 2.0, 357.0 - glass.get_height())
	var dust := Sprite2D.new()
	dust.name = "VialDust"
	dust.centered = false
	dust.position = at
	dust.texture = mask
	dust.texture_filter = CanvasItem.TEXTURE_FILTER_NEAREST
	_dust_material = ShaderMaterial.new()
	_dust_material.shader = LOADING_DUST
	dust.material = _dust_material
	add_child(dust)
	var rim := Sprite2D.new()
	rim.name = "VialGlass"
	rim.centered = false
	rim.position = at
	rim.texture = glass
	rim.texture_filter = CanvasItem.TEXTURE_FILTER_NEAREST
	add_child(rim)
	bar.hide()


func _finish(resource: Resource) -> void:
	if _done:
		return
	_done = true
	finished.emit(resource)
	queue_free()
