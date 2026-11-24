class_name CombatFeedback
extends Node2D
## Local combat effects. Unit positions and authoritative time remain untouched.

var _units: Dictionary[String, AnimatedSprite2D] = {}
var _camera: Camera2D
var _camera_offset := Vector2.ZERO
var _camera_rotation := 0.0
var _number: Label
var _number_origin := Vector2.ZERO
var _sparks: CPUParticles2D
var _queue: PresentationQueue
var _effects_enabled := true
var _shake_enabled := true
var _flicker_enabled := true
var _camera_moved := false
var _flashed_target: AnimatedSprite2D
var _target_color := Color.WHITE


func attach(queue: PresentationQueue, units: Dictionary[String, AnimatedSprite2D], camera: Camera2D,
		effects_enabled: bool = true) -> Error:
	if _queue != queue:
		if is_instance_valid(_queue):
			return ERR_ALREADY_IN_USE
		if queue.has_presenter("action_resolved") or queue.has_presenter("unit_died"):
			return ERR_ALREADY_EXISTS
		queue.register("action_resolved", _show_action)
		queue.register("unit_died", _show_death)
		queue.event_applied.connect(_apply_pose)
		_queue = queue
	_effects_enabled = effects_enabled
	_units = units
	_camera = camera
	return OK


func set_shake_enabled(enabled: bool) -> void:
	_shake_enabled = enabled
	if not enabled:
		_reset_camera()


func set_flicker_enabled(enabled: bool) -> void:
	_flicker_enabled = enabled
	if not enabled:
		_reset_flash()


func _show_action(event: Dictionary) -> Tween:
	if not _effects_enabled:
		return null
	var actor: AnimatedSprite2D = _units.get(event.get("actor_id", ""))
	var target: AnimatedSprite2D = _units.get(event.get("target_id", ""))
	_play(actor, &"attack")
	var timeline := create_tween()
	if target == null or int(event.get("hp_delta", 0)) >= 0:
		timeline.tween_interval(0.24)
		return timeline
	_play(target, &"hit")
	if actor != null:
		actor.pause()
	timeline.tween_interval(0.045)
	timeline.tween_callback(_impact.bind(actor, target, int(event["hp_delta"])))
	timeline.tween_method(_float_number, 0.0, 3.0, 0.06)
	timeline.tween_callback(_reset_flash)
	timeline.tween_method(_float_number, 3.0, 12.0, 0.21)
	return timeline


func _impact(actor: AnimatedSprite2D, target: AnimatedSprite2D, delta: int) -> void:
	_play(actor, &"attack")
	_number = Label.new()
	_number.text = str(delta)
	_number.mouse_filter = Control.MOUSE_FILTER_IGNORE
	add_child(_number)
	_number_origin = target.global_position + Vector2(-10, -44)
	_number.global_position = _number_origin

	_sparks = CPUParticles2D.new()
	_sparks.amount = 6
	_sparks.one_shot = true
	_sparks.emitting = false
	_sparks.explosiveness = 1.0
	_sparks.lifetime = 0.22
	_sparks.initial_velocity_min = 22.0
	_sparks.initial_velocity_max = 48.0
	_sparks.gravity = Vector2(0, 60)
	add_child(_sparks)
	_sparks.global_position = target.global_position + Vector2(0, -8)
	_sparks.emitting = true
	if _flicker_enabled:
		_flashed_target = target
		_target_color = target.self_modulate
		target.self_modulate = _target_color.lerp(Color(1.0, 0.55, 0.47), 0.55)
	if _shake_enabled and _camera != null:
		_camera_moved = true
		_camera_offset = _camera.offset
		_camera_rotation = _camera.rotation
		_camera.offset += Vector2(3, -2)
		_camera.rotation += 0.015


func _float_number(rise: float) -> void:
	if _number != null:
		_number.global_position = _number_origin - Vector2(0, rise)


func _reset_camera() -> void:
	if _camera_moved:
		_camera.offset = _camera_offset
		_camera.rotation = _camera_rotation
		_camera_moved = false


func _reset_flash() -> void:
	if is_instance_valid(_flashed_target):
		_flashed_target.self_modulate = _target_color
	_flashed_target = null


func _show_death(event: Dictionary) -> Tween:
	if not _effects_enabled:
		return null
	_play(_units.get(event.get("unit_id", "")), &"death")
	var timeline := create_tween()
	timeline.tween_interval(0.34)
	return timeline


func _apply_pose(event: Dictionary) -> void:
	match event["type"]:
		"action_resolved":
			_play(_units.get(event.get("actor_id", "")), &"idle")
			_play(_units.get(event.get("target_id", "")), &"idle")
			if _number != null:
				_number.queue_free()
				_number = null
			if _sparks != null:
				_sparks.queue_free()
				_sparks = null
			_reset_camera()
			_reset_flash()
		"unit_died":
			var unit: AnimatedSprite2D = _units.get(event.get("unit_id", ""))
			if unit != null and unit.sprite_frames != null and unit.sprite_frames.has_animation(&"death"):
				unit.animation = &"death"
				unit.set_frame_and_progress(unit.sprite_frames.get_frame_count(&"death") - 1, 0.0)
				unit.pause()


func _play(unit: AnimatedSprite2D, clip: StringName) -> void:
	if unit != null and unit.sprite_frames != null and unit.sprite_frames.has_animation(clip):
		unit.play(clip)
