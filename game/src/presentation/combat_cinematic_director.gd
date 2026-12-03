extends Node

const UI_STYLE := preload("res://src/ui/combat_hud_style.gd")
const FIELD := Vector2(640, UI_STYLE.FOOTER_TOP)
const VIGNETTE := preload("res://src/presentation/combat_cinematic_vignette.gdshader")

var layer := CanvasLayer.new()
var stage := Node2D.new()
var _shade := ColorRect.new()
var _under_hud := ColorRect.new()
var _camera: Camera2D
var _camera_zoom := Vector2.ONE
var _camera_offset := Vector2.ZERO
var _subjects: Dictionary[CanvasItem, Color] = {}
var _spectators: Dictionary[CanvasItem, Color] = {}
var _positions: Dictionary[AnimatedSprite2D, Vector2] = {}
var _focus := Vector2.ZERO
var _pan := Vector2.ZERO
var _zoom_limit := 1.0
var _motion := 1.0
var _background_zoom := 0.40


func _ready() -> void:
	layer.layer = 1
	add_child(layer)
	_shade.size = FIELD
	_shade.mouse_filter = Control.MOUSE_FILTER_IGNORE
	var shader := ShaderMaterial.new()
	shader.shader = VIGNETTE
	_shade.material = shader
	layer.add_child(_shade)
	_under_hud.position.y = FIELD.y
	_under_hud.size = Vector2(FIELD.x, 360.0 - FIELD.y)
	_under_hud.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_under_hud.color = Color("#141421")
	layer.add_child(_under_hud)
	layer.add_child(stage)
	layer.hide()


func begin(camera: Camera2D, subjects: Dictionary[AnimatedSprite2D, AnimatedSprite2D], actor: AnimatedSprite2D,
		clip: StringName, reduced: bool, profile: Dictionary, from_left: bool) -> void:
	reset()
	_camera = camera
	if is_instance_valid(camera):
		_camera_zoom = camera.zoom
		_camera_offset = camera.offset
	_motion = 0.0 if reduced else 1.0
	_background_zoom = profile["camera_travel"]
	var count := subjects.size()
	var actor_x := 0.30 if from_left else 0.70
	var target_x := 1.0 - actor_x if count < 3 else (0.58 if from_left else 0.42)
	var actor_focus: float = profile["focus"]
	var solo := count == 1
	var floor_y := 214.0
	var max_scale := INF
	var peak_height := 0.0
	var i := 0
	_focus = Vector2(lerpf(target_x, actor_x, actor_focus) * FIELD.x, floor_y)
	_pan = Vector2((_focus.x - FIELD.x * 0.5) * 0.23, -10.0)
	for unit: AnimatedSprite2D in subjects:
		var sprite := subjects[unit]
		var bounds := _silhouette(sprite, clip if unit == actor else &"hit", unit == actor)
		var center_x := FIELD.x * actor_x
		if solo:
			center_x = FIELD.x * 0.5
		elif unit != actor:
			var step := minf(76.0, 178.0 / maxi(1, count - 2))
			center_x = FIELD.x * target_x + step * i * (1.0 if from_left else -1.0)
			i += 1
		var mark := Vector2(center_x, floor_y + (i - 1) * 4.0 if unit != actor else floor_y)
		_positions[sprite] = mark
		_subjects[unit] = unit.self_modulate
		var shadow := unit.get_node_or_null("GroundShadow") as Sprite2D
		if shadow != null:
			_subjects[shadow] = shadow.self_modulate
		peak_height = maxf(peak_height, -bounds.position.y)
		if sprite.has_meta(&"boss_type"):
			var cap := CantoBossArt.limit_boss_scale(sprite, INF, CantoBossArt.CLOSEUP_BOSS_BOUNDS * CharacterArt.COMBAT_SCALE)
			max_scale = minf(max_scale, cap / sprite.scale.x)
		max_scale = minf(max_scale, (center_x - 24.0) / maxf(1.0, -bounds.position.x))
		max_scale = minf(max_scale, (FIELD.x - 24.0 - center_x) / maxf(1.0, bounds.end.x))
		max_scale = minf(max_scale, (mark.y - 26.0) / maxf(1.0, -bounds.position.y))
		max_scale = minf(max_scale, (FIELD.y - 11.0 - mark.y) / maxf(1.0, bounds.end.y))
	var desired := float(profile["height"]) * CharacterArt.COMBAT_SCALE / maxf(1.0, peak_height)
	_zoom_limit = minf(1.13, max_scale / maxf(0.01, minf(desired, max_scale * 0.90)))
	var magnification := minf(desired, max_scale * 0.90)
	for sprite: AnimatedSprite2D in _positions:
		sprite.scale *= magnification
		sprite.position = _positions[sprite]
		sprite.show()
	set_entry(0.0)
	layer.show()


func _silhouette(sprite: AnimatedSprite2D, clip: StringName, moving_actor: bool) -> Rect2:
	var frames := sprite.sprite_frames
	var idle: StringName = sprite.get_meta(&"phase_idle", &"idle")
	var bounds := Rect2()
	for name: StringName in [idle, clip]:
		if not frames.has_animation(name):
			continue
		for index in frames.get_frame_count(name):
			var texture := frames.get_frame_texture(name, index)
			var used := Rect2(CharacterArt.silhouette(texture))
			used.position += sprite.offset - texture.get_size() * 0.5
			if sprite.flip_h:
				used.position.x = -used.end.x
			if moving_actor and name != idle and (clip == &"rogue_backstab" or str(clip).ends_with("_pounce")):
				used.position.y -= 27.0 / sprite.scale.y
			bounds = used if not bounds.has_area() else bounds.merge(used)
	return Rect2(bounds.position * sprite.scale, bounds.size * sprite.scale)


func quiet_tactical_layer(units: Array[AnimatedSprite2D]) -> void:
	for unit: AnimatedSprite2D in units:
		if not _subjects.has(unit):
			_spectators[unit] = unit.self_modulate
			var shadow := unit.get_node_or_null("GroundShadow") as Sprite2D
			if shadow != null:
				_spectators[shadow] = shadow.self_modulate
		for child: Node in unit.get_parent().get_children():
			var label := child as Control if child is Label or child.name == &"Readout" else null
			if label != null and not _subjects.has(label):
				_subjects[label] = label.self_modulate


func set_entry(progress: float) -> void:
	_shade.material.set_shader_parameter("strength", progress)
	_under_hud.modulate.a = progress
	stage.modulate.a = progress
	for unit: CanvasItem in _subjects:
		if not is_instance_valid(unit):
			continue
		unit.self_modulate.a = _subjects[unit].a * (1.0 - progress)
	_quiet_spectators(progress)
	set_camera(progress * 0.4)


func set_camera(amount: float, recoil := Vector2.ZERO) -> void:
	var zoom := minf(1.0 + 0.11 * amount * _motion, _zoom_limit)
	stage.scale = Vector2.ONE * zoom
	stage.position = (_focus * (1.0 - zoom) + recoil * _motion).round()
	if is_instance_valid(_camera):
		var background_zoom := 1.0 + _background_zoom * amount * _motion
		_camera.zoom = _camera_zoom * background_zoom
		_camera.offset = _camera_offset + _pan * amount * _motion + recoil * 0.45 * _motion


func reduce_current_motion() -> void:
	_motion = 0.0
	if layer.visible:
		set_camera(0.0)


func set_darkening(value: float) -> void:
	_shade.material.set_shader_parameter("darkening", value)


func recover(progress: float) -> void:
	_shade.material.set_shader_parameter("strength", progress)
	_under_hud.modulate.a = progress
	stage.modulate.a = progress
	for unit: CanvasItem in _subjects:
		if is_instance_valid(unit):
			unit.self_modulate.a = _subjects[unit].a * (1.0 - progress)
	_quiet_spectators(progress)
	set_camera(progress * 0.75)


func _quiet_spectators(amount: float) -> void:
	for item: CanvasItem in _spectators:
		if is_instance_valid(item):
			var original := _spectators[item]
			item.self_modulate = original.lerp(Color(original.r * 0.69,
				original.g * 0.69, original.b * 0.69, original.a), amount)


func reset() -> void:
	_quiet_spectators(0.0)
	_spectators.clear()
	for unit: CanvasItem in _subjects:
		if is_instance_valid(unit):
			unit.self_modulate = _subjects[unit]
	_subjects.clear()
	_positions.clear()
	layer.hide()
	stage.position = Vector2.ZERO
	stage.scale = Vector2.ONE
	if is_instance_valid(_camera):
		_camera.zoom = _camera_zoom
		_camera.offset = _camera_offset
	_camera = null
