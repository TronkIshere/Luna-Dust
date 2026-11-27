class_name CombatFeedback
extends Node2D

## Emitted at the moment a hit lands, after its flash and camera kick are applied (hit sounds, tests).
signal impact_shown(target: AnimatedSprite2D)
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
var _closeups_enabled := true
var _closeup: CanvasLayer
var _closeup_root: Control
var _closeup_actor: AnimatedSprite2D
var _closeup_target: AnimatedSprite2D
var _closeup_number: Label

const CLOSEUP_SIZE := Vector2(640, 360)
const CLOSEUP_HEIGHT := 168.0
## The close-up stays above the command bar, which the game UI draws crisp on a higher canvas layer.
const CLOSEUP_FLOOR := 210.0
const PROJECTILES := ["knife_throw", "dust_bolt", "thrust_streak"]
# Light colour, radius, lifetime in frames and attachment from the skill cards.
const SKILL_LIGHTS := {
	"knight_rally": ["#8FC7C4", 24, 3, "target"],
	"barber_field_surgery": ["#8FC7C4", 16, 2, "target"],
	"barber_leech_jar": ["#9A6FB5", 12, 4, "target"],
	"barber_amputate": ["#8FC7C4", 24, 3, "target"],
	"dust_pale_bolt": ["#8FC7C4", 20, 5, "projectile"],
	"dust_moonsight": ["#8FC7C4", 16, 4, "caster"],
	"dust_silver_seams": ["#8FC7C4", 12, 4, "target"],
	"dust_weave_wounds": ["#8FC7C4", 20, 4, "target"],
	"dust_unmaking": ["#8FC7C4", 32, 3, "target"],
	"priestess_mending": ["#8FC7C4", 20, 4, "target"],
	"priestess_prayer": ["#C9B26A", 24, 4, "caster"],
	"priestess_cleanse_dust": ["#8FC7C4", 16, 4, "target"],
	"priestess_vigil": ["#C9B26A", 32, 4, "target"],
	"awakened_command": ["#8FC7C4", 12, 4, "target"],
	"julian_rallying_call": ["#8FC7C4", 32, 4, "target"],
	"alice_healing": ["#8FC7C4", 20, 4, "target"],
	"alice_prayer": ["#C9B26A", 20, 4, "caster"],
	"alice_cleanse_dust": ["#8FC7C4", 16, 4, "target"],
}
const BLUR_SHADER := """
shader_type canvas_item;
uniform sampler2D screen : hint_screen_texture, filter_linear_mipmap;
void fragment() {
	vec3 blurred = textureLod(screen, SCREEN_UV, 3.0).rgb;
	COLOR = vec4(blurred * 0.45, 1.0);
}
"""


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
	# Screen shake, flicker reduction and close-ups come from Settings (#299) and follow changes at once.
	set_shake_enabled(bool(GameSettings.value("shake")))
	set_flicker_enabled(not GameSettings.value("flicker_reduction"))
	set_closeups_enabled(bool(GameSettings.value("closeups")))
	if not GameSettings.bus.changed.is_connected(_on_setting):
		GameSettings.bus.changed.connect(_on_setting)
	return OK


func _on_setting(key: String, value: Variant) -> void:
	match key:
		"shake": set_shake_enabled(bool(value))
		"flicker_reduction": set_flicker_enabled(not value)
		"closeups": set_closeups_enabled(bool(value))


func set_shake_enabled(enabled: bool) -> void:
	_shake_enabled = enabled
	if not enabled:
		_reset_camera()


func set_closeups_enabled(enabled: bool) -> void:
	_closeups_enabled = enabled


func set_flicker_enabled(enabled: bool) -> void:
	_flicker_enabled = enabled
	if not enabled:
		_reset_flash()


func _show_action(event: Dictionary) -> Tween:
	if not _effects_enabled:
		return null
	var actor: AnimatedSprite2D = _units.get(event.get("actor_id", ""))
	var target: AnimatedSprite2D = _units.get(event.get("target_id", ""))
	var clip := CharacterArt.skill_clip(actor, event.get("skill_id", ""))
	var clip_length := _clip_seconds(actor, clip)
	var impact_at := _clip_seconds(actor, clip, 1) if clip != &"attack" else 0.045
	if _closeups_enabled and _opposed(actor, target):
		return _show_closeup(event, actor, target, clip, clip_length, impact_at)
	_play(actor, clip)
	var timeline := create_tween()
	var skill: String = event.get("skill_id", "")
	var receiver := target if target != null else actor
	var landed: bool = receiver != null and event.get("result", "") != "miss"
	if target == null or int(event.get("hp_delta", 0)) >= 0:
		_play_skill_fx(skill, actor, receiver, self, not landed)
		timeline.tween_interval(maxf(0.24, clip_length if clip != &"attack" else 0.0))
		return timeline
	if clip == &"attack" and actor != null:
		actor.pause()
	timeline.tween_interval(impact_at)
	if landed:
		timeline.tween_callback(_play_skill_fx.bind(skill, actor, receiver, self))
	timeline.tween_callback(_impact.bind(actor, target, int(event["hp_delta"]), clip))
	timeline.tween_method(_float_number, 0.0, 3.0, 0.06)
	timeline.tween_callback(_reset_flash)
	timeline.tween_method(_float_number, 3.0, 12.0, maxf(0.21, clip_length - impact_at - 0.06) if clip != &"attack" else 0.21)
	return timeline


## An attack between the two sides: both fighters appear large at once over a blurred arena.
## A party attacker slides right and an enemy attacker slides left, then the target reacts.
func _show_closeup(event: Dictionary, actor: AnimatedSprite2D, target: AnimatedSprite2D,
		clip: StringName, clip_length: float, impact_at: float) -> Tween:
	_ensure_closeup()
	var party_attacks := actor.global_position.x < target.global_position.x
	var delta := int(event.get("hp_delta", 0))
	var missed: bool = event.get("result", "") == "miss"
	_dress(_closeup_actor, actor)
	_dress(_closeup_target, target)
	if actor.has_meta(&"arena_silhouette") and target.has_meta(&"arena_silhouette"):
		var actor_extent := CharacterArt.rendered_extent(actor)
		var target_extent := CharacterArt.rendered_extent(target)
		var zoom := CLOSEUP_HEIGHT / maxf(actor_extent, target_extent)
		CharacterArt.place_sprite(_closeup_actor, actor.sprite_frames.get_frame_texture(&"idle", 0), actor_extent * zoom, 0.0)
		CharacterArt.place_sprite(_closeup_target, target.sprite_frames.get_frame_texture(&"idle", 0), target_extent * zoom, 0.0)
	var closeup_clip := clip
	if clip == &"attack" and not actor.has_meta(&"arena_silhouette"):
		var poses := UiArt.caster_poses(event.get("skill_id", ""))
		if poses != null:
			closeup_clip = &"cast"
			_closeup_actor.sprite_frames = poses
			_closeup_actor.modulate = Color.WHITE
			CharacterArt.place_sprite(_closeup_actor, poses.get_frame_texture(closeup_clip, 0), CLOSEUP_HEIGHT, 0.0)
	var floor_y := CLOSEUP_FLOOR
	var actor_from := Vector2(110.0 if party_attacks else 530.0, floor_y)
	var actor_to := Vector2(250.0 if party_attacks else 390.0, floor_y)
	var target_at := Vector2(440.0 if party_attacks else 200.0, floor_y)
	_closeup_actor.position = actor_from
	_closeup_target.position = target_at
	_closeup_number.text = tr("ui.feedback.miss") if missed else (str(delta) if delta != 0 else "")
	_closeup_number.hide()
	_closeup_root.position = Vector2.ZERO
	_closeup_root.rotation_degrees = 0.0
	_closeup.show()
	_play(_closeup_actor, closeup_clip)
	_play(_closeup_target, &"idle")
	_play(actor, clip)
	var timeline := create_tween()
	timeline.tween_property(_closeup_actor, "position", actor_to, 0.2).set_trans(Tween.TRANS_QUART).set_ease(Tween.EASE_OUT)
	if impact_at > 0.2:
		timeline.tween_interval(impact_at - 0.2)
	timeline.tween_callback(_closeup_impact.bind(target_at, missed or delta >= 0))
	timeline.tween_callback(_play_skill_fx.bind(event.get("skill_id", ""), _closeup_actor, _closeup_target, _closeup_root, missed))
	if _shake_enabled and not missed and delta < 0:
		# The frame tips a few degrees away from the attacker to give the blow weight, then settles while it shakes.
		var tilt := 3.5 if party_attacks else -3.5
		timeline.tween_property(_closeup_root, "rotation_degrees", tilt, 0.05).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT)
		for offset: Vector2 in [Vector2(9, -6), Vector2(-8, 5), Vector2(6, 4), Vector2(-4, -3), Vector2.ZERO]:
			timeline.tween_property(_closeup_root, "position", offset, 0.035)
		timeline.tween_property(_closeup_root, "rotation_degrees", 0.0, 0.18).set_trans(Tween.TRANS_SINE)
	timeline.tween_interval(maxf(0.42, clip_length - maxf(0.2, impact_at)) if clip != &"attack" else 0.42)
	timeline.tween_callback(_closeup.hide)
	return timeline


func _play_skill_fx(skill: String, actor: AnimatedSprite2D, receiver: AnimatedSprite2D,
		parent: CanvasItem, missed := false) -> void:
	if not is_instance_valid(receiver):
		return
	var effects := UiArt.effects(skill)
	var key := skill.trim_prefix("canto1:")
	if missed:
		effects = ["prayer_failure"] if key in ["priestess_prayer", "alice_prayer"] else []
	var light_profile: Array = SKILL_LIGHTS.get(key, [])
	for id: String in effects:
		# These two effects are tied to status events, including failed applications and later ticks.
		if id in ["guard_ring", "bleed"]:
			continue
		var art := Sprite2D.new()
		art.texture = UiArt.texture("vfx", id)
		art.hframes = art.texture.get_width() / 32
		art.texture_filter = CanvasItem.TEXTURE_FILTER_NEAREST
		var material := CanvasItemMaterial.new()
		material.light_mode = CanvasItemMaterial.LIGHT_MODE_UNSHADED
		art.material = material
		art.z_index = 8
		art.add_to_group(&"combat_skill_fx")
		parent.add_child(art)
		var closeup := parent == _closeup_root
		art.scale = Vector2.ONE * (2.0 if closeup else 1.0)
		var offset := Vector2(0, -58.0 if closeup else 0.0)
		var destination := receiver.global_position + offset
		var travels := _flicker_enabled and id in PROJECTILES and is_instance_valid(actor) and actor != receiver
		art.global_position = actor.global_position + offset if travels else destination
		art.flip_h = travels and art.global_position.x > destination.x
		var lifetime := maxf(0.28, art.hframes / 14.0)
		var playback := art.create_tween().set_parallel()
		if _flicker_enabled:
			playback.tween_method(func(frame: float) -> void: art.frame = floori(frame), 0.0, art.hframes - 0.01, lifetime)
			if not closeup and not missed and not light_profile.is_empty():
				var light := PointLight2D.new()
				SceneLighting.configure_point(light, Vector2.ZERO, 2.0 * float(light_profile[1]), false)
				light.color = Color(light_profile[0])
				light.energy = 0.65 if key == "dust_unmaking" else 0.30
				if light_profile[3] == "caster" and is_instance_valid(actor):
					light.position = actor.global_position + offset - art.global_position
				art.add_child(light)
				playback.tween_property(light, "energy", 0.0, float(light_profile[2]) / 14.0)
				light_profile = []
		else:
			art.frame = art.hframes / 2
		if travels:
			playback.tween_property(art, "global_position", destination, lifetime * 0.8)
		playback.tween_property(art, "self_modulate:a", 0.0, lifetime)
		playback.chain().tween_callback(art.queue_free)


func _closeup_impact(target_at: Vector2, harmless: bool) -> void:
	if not harmless:
		_play(_closeup_target, &"hit")
		if _flicker_enabled:
			_closeup_target.self_modulate = Color(1.0, 0.55, 0.47)
	_closeup_number.position = target_at + Vector2(-40, -CLOSEUP_HEIGHT - 10)
	_closeup_number.visible = not _closeup_number.text.is_empty()


func _dress(big: AnimatedSprite2D, unit: AnimatedSprite2D) -> void:
	big.sprite_frames = unit.sprite_frames
	if unit.has_meta(&"phase_idle"):
		big.set_meta(&"phase_idle", unit.get_meta(&"phase_idle"))
	else:
		big.remove_meta(&"phase_idle")
	big.flip_h = unit.flip_h
	big.modulate = unit.modulate
	big.self_modulate = Color.WHITE
	big.offset = Vector2(0, -48)
	big.texture_filter = unit.texture_filter
	if CharacterArt.is_combat_art(unit):
		CharacterArt.place_combat(big, CLOSEUP_HEIGHT, 0.0)
		return
	var frame_height := 96.0
	if unit.sprite_frames != null and unit.sprite_frames.has_animation(&"idle"):
		frame_height = unit.sprite_frames.get_frame_texture(&"idle", 0).get_size().y
	big.scale = Vector2.ONE * (CLOSEUP_HEIGHT / frame_height)


func _opposed(actor: AnimatedSprite2D, target: AnimatedSprite2D) -> bool:
	if actor == null or target == null or actor == target:
		return false
	return actor.get_meta(&"combat_side", actor.flip_h) != target.get_meta(&"combat_side", target.flip_h)


func _ensure_closeup() -> void:
	if _closeup != null:
		return
	_closeup = CanvasLayer.new()
	_closeup.layer = 1
	add_child(_closeup)
	var blur := ColorRect.new()
	blur.size = CLOSEUP_SIZE
	blur.mouse_filter = Control.MOUSE_FILTER_IGNORE
	var shader := Shader.new()
	shader.code = BLUR_SHADER
	var material := ShaderMaterial.new()
	material.shader = shader
	blur.material = material
	_closeup.add_child(blur)
	_closeup_root = Control.new()
	_closeup_root.size = CLOSEUP_SIZE
	_closeup_root.pivot_offset = CLOSEUP_SIZE * 0.5
	_closeup_root.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_closeup.add_child(_closeup_root)
	_closeup_target = AnimatedSprite2D.new()
	_closeup_actor = AnimatedSprite2D.new()
	_closeup_root.add_child(_closeup_target)
	_closeup_root.add_child(_closeup_actor)
	_closeup_number = Label.new()
	_closeup_number.theme_type_variation = &"TitleLabel"
	_closeup_number.add_theme_color_override("font_color", Color(1.0, 0.86, 0.62))
	_closeup_number.add_theme_constant_override("outline_size", 6)
	_closeup_number.add_theme_color_override("font_outline_color", Color(0.12, 0.05, 0.05))
	_closeup_root.add_child(_closeup_number)
	_closeup.hide()


func _impact(actor: AnimatedSprite2D, target: AnimatedSprite2D, delta: int, clip: StringName) -> void:
	if clip == &"attack":
		_play(actor, clip)
	_play(target, &"hit")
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
	_sparks.texture = UiArt.texture("fx", "impact")
	_sparks.scale_amount_min = 0.09
	_sparks.scale_amount_max = 0.17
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
	impact_shown.emit(target)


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
		"battle_ended":
			for effect: Sprite2D in get_tree().get_nodes_in_group(&"combat_skill_fx"):
				if is_ancestor_of(effect):
					effect.queue_free()
		"action_resolved":
			var actor: AnimatedSprite2D = _units.get(event.get("actor_id", ""))
			if CharacterArt.skill_clip(actor, event.get("skill_id", "")) == &"phase_change":
				actor.set_meta(&"phase_idle", &"idle_phase_2")
			_play(actor, &"idle")
			_play(_units.get(event.get("target_id", "")), &"idle")
			if _number != null:
				_number.queue_free()
				_number = null
			if _sparks != null:
				_sparks.queue_free()
				_sparks = null
			_reset_camera()
			_reset_flash()
			if _closeup != null:
				_closeup.hide()
		"unit_died":
			var unit: AnimatedSprite2D = _units.get(event.get("unit_id", ""))
			if unit != null and unit.sprite_frames != null and unit.sprite_frames.has_animation(&"death"):
				unit.animation = &"death"
				unit.set_frame_and_progress(unit.sprite_frames.get_frame_count(&"death") - 1, 0.0)
				unit.pause()


func _play(unit: AnimatedSprite2D, clip: StringName) -> void:
	if clip == &"idle" and unit != null and unit.has_meta(&"phase_idle"):
		clip = unit.get_meta(&"phase_idle")
	if unit != null and unit.sprite_frames != null and unit.sprite_frames.has_animation(clip):
		unit.play(clip)


func _clip_seconds(unit: AnimatedSprite2D, clip: StringName, limit: int = -1) -> float:
	if unit == null or unit.sprite_frames == null or not unit.sprite_frames.has_animation(clip):
		return 0.0
	var count := unit.sprite_frames.get_frame_count(clip)
	var duration := 0.0
	for i in range(count if limit < 0 else mini(count, limit)):
		duration += unit.sprite_frames.get_frame_duration(clip, i)
	return duration / unit.sprite_frames.get_animation_speed(clip)
