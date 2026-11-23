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


func attach(queue: PresentationQueue, units: Dictionary[String, AnimatedSprite2D], camera: Camera2D,
		effects_enabled: bool = true) -> Error:
	if effects_enabled:
		if queue.has_presenter("action_resolved") or queue.has_presenter("unit_died"):
			return ERR_ALREADY_EXISTS
		var action := queue.register("action_resolved", _show_action)
		if action != OK:
			return action
		var death := queue.register("unit_died", _show_death)
		if death != OK:
			return death
	_units = units
	_camera = camera
	queue.event_applied.connect(_apply_pose)
	return OK


func _show_action(event: Dictionary) -> Tween:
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
	timeline.tween_method(_float_number, 0.0, 12.0, 0.27)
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
	if _camera != null:
		_camera_offset = _camera.offset
		_camera_rotation = _camera.rotation
		_camera.offset += Vector2(3, -2)
		_camera.rotation += 0.015


func _float_number(rise: float) -> void:
	if _number != null:
		_number.global_position = _number_origin - Vector2(0, rise)


func _show_death(event: Dictionary) -> Tween:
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
				if _camera != null:
					_camera.offset = _camera_offset
					_camera.rotation = _camera_rotation
		"unit_died":
			var unit: AnimatedSprite2D = _units.get(event.get("unit_id", ""))
			if unit != null and unit.sprite_frames != null and unit.sprite_frames.has_animation(&"death"):
				unit.animation = &"death"
				unit.set_frame_and_progress(unit.sprite_frames.get_frame_count(&"death") - 1, 0.0)
				unit.pause()


func _play(unit: AnimatedSprite2D, clip: StringName) -> void:
	if unit != null and unit.sprite_frames != null and unit.sprite_frames.has_animation(clip):
		unit.play(clip)
