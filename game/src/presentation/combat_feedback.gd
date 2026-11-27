class_name CombatFeedback
extends Node2D

## Emitted at the moment a hit lands, after its flash and camera kick are applied (hit sounds, tests).
signal impact_shown(target: AnimatedSprite2D)
signal skill_cue_shown(skill: String, actor: AnimatedSprite2D)
## Local combat effects. Unit positions and authoritative time remain untouched.

var _units: Dictionary[String, AnimatedSprite2D] = {}
var _camera: Camera2D
var _camera_offset := Vector2.ZERO
var _camera_rotation := 0.0
var _camera_zoom := Vector2.ONE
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
var _lunging_actor: AnimatedSprite2D
var _lunge_origin := Vector2.ZERO
var _lunge_flip := false

const CLOSEUP_SIZE := Vector2(640, 360)
const CLOSEUP_HEIGHT := 168.0
## The close-up stays above the command bar, which the game UI draws crisp on a higher canvas layer.
const CLOSEUP_FLOOR := 210.0
const PROJECTILES := ["knife_throw", "dust_bolt"]
const PROJECTILE_TRAVEL := 0.16
const FALLBACK_CONTACT_SKILLS := [
	"attack", "strike", "watch_cut", "watch_push",
	"repeater_cut", "crystal_sentinel_hammer",
	"ossuary_hound_leap", "ossuary_hound_bite", "moonwatch_beast_maul_chained", "moonwatch_beast_maul",
	"moonwatch_beast_pounce", "tide_eye_bite", "maddened_merfolk_lunge", "maddened_merfolk_rake",
	"shellback_crush", "tide_caller_lash", "dust_drowned_miner_pick", "tide_eye_matriarch_bite", "tidewarden_crush",
]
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
	var skill: String = event.get("skill_id", "")
	var clip := CharacterArt.skill_clip(actor, skill)
	var opposed := _opposed(actor, target)
	var attack := _attack_profile(skill)
	var authored := actor != null and _timed_clip(clip, attack)
	var motion := _motion(skill, attack) if opposed else "hold"
	var melee := motion not in ["hold", "throw"]
	if _closeups_enabled and opposed:
		return _show_closeup(event, actor, target, clip, motion, attack)
	_play(actor, clip)
	var timeline := create_tween()
	var receiver := target if target != null else actor
	var missed: bool = event.get("result", "") == "miss"
	var damage := int(event.get("hp_delta", 0))
	if not authored and not opposed and (actor == null or target == null or damage >= 0):
		_play_skill_fx(skill, actor, receiver, self, missed)
		timeline.tween_interval(maxf(0.24, _clip_seconds(actor, clip) if clip != &"attack" else 0.0))
		return timeline
	var contact := _contact_frame(actor.sprite_frames, clip, attack)
	actor.pause()
	if melee:
		_lunging_actor = actor
		_lunge_origin = actor.position
		_lunge_flip = actor.flip_h
	_stage_windup(timeline, actor, receiver, clip, contact, motion, self, authored)
	var flight := _cue_contact(timeline, skill, actor, target, self, clip, contact, missed)
	var recovery := maxf(0.27, _clip_seconds(actor, clip) - _clip_seconds(actor, clip, contact))
	var hit := not missed and damage < 0 and target != null
	if authored:
		var follow := _follow_through(timeline, actor, clip, contact)
		if flight > 0.0 and not UiArt.effects(skill).is_empty():
			timeline.parallel().tween_callback(_play_skill_fx.bind(skill, actor, receiver, self)).set_delay(flight)
		if hit:
			var heavy: bool = attack.get("weight") == "heavy"
			var physical: bool = attack.get("kind") in ["strength", "dexterity"]
			var flash := 0.08 if heavy else 0.04
			timeline.parallel().tween_callback(_impact.bind(target, damage, actor, melee, heavy, physical)).set_delay(flight)
			timeline.parallel().tween_method(_float_number, 0.0, 12.0, maxf(0.01, follow - flight)).set_delay(flight)
			timeline.parallel().tween_callback(_reset_flash).set_delay(flight + flash)
			if physical:
				timeline.parallel().tween_callback(_release_hit.bind(target)).set_delay(flight + flash)
		elif missed and opposed:
			timeline.parallel().tween_callback(_play.bind(target, &"dodge")).set_delay(flight)
	elif hit:
		timeline.tween_callback(_impact.bind(target, damage, actor, melee))
		timeline.tween_method(_float_number, 0.0, 3.0, 0.06)
		timeline.tween_callback(_reset_flash)
		timeline.tween_method(_float_number, 3.0, 12.0, recovery - 0.06)
	else:
		if missed:
			timeline.tween_callback(_play.bind(target, &"dodge"))
		timeline.tween_interval(recovery)
	if melee:
		timeline.tween_callback(func() -> void: actor.flip_h = _lunge_flip)
		timeline.tween_property(actor, "position", _lunge_origin, 0.14).set_trans(Tween.TRANS_QUAD).set_ease(Tween.EASE_IN_OUT)
	return timeline


## An attack between the two sides: both fighters appear large at once over a blurred arena.
## A melee attacker crosses the arena during the wind-up, then the target reacts on the contact frame.
func _show_closeup(event: Dictionary, actor: AnimatedSprite2D, target: AnimatedSprite2D,
		clip: StringName, motion: String, attack: Dictionary) -> Tween:
	_ensure_closeup()
	var from_left := actor.global_position.x < target.global_position.x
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
	var authored := _timed_clip(clip, attack)
	if clip == &"attack" and not actor.has_meta(&"arena_silhouette"):
		var poses := UiArt.caster_poses(event.get("skill_id", ""))
		if poses != null:
			closeup_clip = &"cast"
			_closeup_actor.sprite_frames = poses
			_closeup_actor.modulate = Color.WHITE
			CharacterArt.place_sprite(_closeup_actor, poses.get_frame_texture(closeup_clip, 0), CLOSEUP_HEIGHT, 0.0)
	var floor_y := CLOSEUP_FLOOR
	var start_x := 215.0 if motion in ["tap", "saw"] else 130.0
	var defender_x := 395.0 if motion == "backstab" else 440.0
	var actor_from := Vector2(start_x if from_left else CLOSEUP_SIZE.x - start_x, floor_y)
	var target_at := Vector2(defender_x if from_left else CLOSEUP_SIZE.x - defender_x, floor_y)
	_closeup_actor.position = actor_from
	_closeup_target.position = target_at
	_closeup_number.text = tr("ui.feedback.miss") if missed else (str(delta) if delta != 0 else "")
	_closeup_number.hide()
	_closeup_root.position = Vector2.ZERO
	_closeup_root.rotation_degrees = 0.0
	_closeup_root.scale = Vector2.ONE
	_closeup.show()
	_play(_closeup_target, &"idle")
	_play(actor, clip)
	var timeline := create_tween()
	var contact := _contact_frame(_closeup_actor.sprite_frames, closeup_clip, attack)
	# A single-frame close-up is the contact pose. Use the resting sprite during the approach.
	var contact_pose: SpriteFrames
	if closeup_clip == &"cast" and contact == 0:
		contact_pose = _closeup_actor.sprite_frames
	if contact_pose != null:
		_dress(_closeup_actor, actor)
		_play(_closeup_actor, &"idle")
	else:
		_play(_closeup_actor, closeup_clip)
		_closeup_actor.pause()
	_stage_windup(timeline, _closeup_actor, _closeup_target, closeup_clip, contact, motion, _closeup_root, authored)
	if contact_pose != null:
		timeline.tween_callback(func() -> void:
			_closeup_actor.sprite_frames = contact_pose
			_closeup_actor.modulate = Color.WHITE
			CharacterArt.place_sprite(_closeup_actor, contact_pose.get_frame_texture(closeup_clip, 0), CLOSEUP_HEIGHT, 0.0))
	var flight := _cue_contact(timeline, event.get("skill_id", ""), _closeup_actor, _closeup_target,
		_closeup_root, closeup_clip, contact, missed)
	if authored:
		var follow := _follow_through(timeline, _closeup_actor, closeup_clip, contact)
		var skill: String = event.get("skill_id", "")
		if flight > 0.0 and not UiArt.effects(skill).is_empty():
			timeline.parallel().tween_callback(_play_skill_fx.bind(skill, _closeup_actor, _closeup_target, _closeup_root)).set_delay(flight)
		var physical: bool = not missed and delta < 0 and attack.get("kind") in ["strength", "dexterity"]
		timeline.parallel().tween_callback(_closeup_impact.bind(target_at, missed or delta >= 0, physical)).set_delay(flight)
		if physical:
			var stop := 0.08 if attack.get("weight") == "heavy" else 0.04
			timeline.parallel().tween_callback(_release_hit.bind(_closeup_target)).set_delay(flight + stop)
		if missed:
			timeline.parallel().tween_callback(_play.bind(_closeup_target, &"dodge")).set_delay(flight)
		if _shake_enabled and not missed and delta < 0:
			var heavy: bool = attack.get("weight") == "heavy"
			var direction := 1.0 if from_left else -1.0
			var rotation := (2.5 if heavy else 1.2) * direction
			var magnification := 1.045 if heavy else 1.018
			timeline.parallel().tween_method(func(amount: float) -> void:
				_closeup_root.rotation_degrees = rotation * amount
				_closeup_root.scale = Vector2.ONE.lerp(Vector2.ONE * magnification, amount),
				1.0, 0.0, minf(0.19, follow)).set_delay(flight)
		if motion == "backstab":
			timeline.tween_callback(func() -> void: _closeup_actor.flip_h = actor.flip_h)
			_slide(timeline, _closeup_actor, actor_from, 0.16, Tween.TRANS_QUAD, Tween.EASE_IN)
		timeline.tween_callback(_closeup.hide)
		return timeline
	timeline.tween_callback(_closeup_impact.bind(target_at, missed or delta >= 0))
	if missed:
		timeline.tween_callback(_play.bind(_closeup_target, &"dodge"))
	if _shake_enabled and not missed and delta < 0:
		# The frame tips a few degrees away from the attacker to give the blow weight, then settles while it shakes.
		var tilt := 3.5 if from_left else -3.5
		timeline.tween_property(_closeup_root, "rotation_degrees", tilt, 0.05).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT)
		for offset: Vector2 in [Vector2(9, -6), Vector2(-8, 5), Vector2(6, 4), Vector2(-4, -3), Vector2.ZERO]:
			timeline.tween_property(_closeup_root, "position", offset, 0.035)
		timeline.tween_property(_closeup_root, "rotation_degrees", 0.0, 0.18).set_trans(Tween.TRANS_SINE)
	var rest := _clip_seconds(_closeup_actor, closeup_clip) - _clip_seconds(_closeup_actor, closeup_clip, contact)
	timeline.tween_interval(maxf(0.42, rest) if not _shake_enabled or missed or delta >= 0 else maxf(0.15, rest - 0.40))
	if motion == "backstab":
		timeline.tween_callback(func() -> void: _closeup_actor.flip_h = actor.flip_h)
		_slide(timeline, _closeup_actor, actor_from, 0.16, Tween.TRANS_QUAD, Tween.EASE_IN)
	timeline.tween_callback(_closeup.hide)
	return timeline


func _contact_frame(frames: SpriteFrames, clip: StringName, attack: Dictionary) -> int:
	if frames == null or not frames.has_animation(clip):
		return 0
	return mini(attack.get("contact", 1), frames.get_frame_count(clip) - 1)


func _attack_profile(skill: String) -> Dictionary:
	var profile := UiArt.attack(skill)
	return PlaceholderArt.enemy_action(skill) if profile.is_empty() else profile


func _timed_clip(clip: StringName, profile: Dictionary) -> bool:
	return profile.has("timing_ms") and str(clip).trim_suffix("_phase_2") == str(profile.get("clip", ""))


func _motion(skill: String, attack: Dictionary) -> String:
	return attack.get("motion", "step" if skill.trim_prefix("canto1:") in FALLBACK_CONTACT_SKILLS else "hold")


func _stage_windup(timeline: Tween, actor: AnimatedSprite2D, target: AnimatedSprite2D, clip: StringName,
		contact: int, motion: String, layer: CanvasItem, authored: bool) -> void:
	var windup := _clip_seconds(actor, clip, contact)
	if authored and motion != "backstab":
		var origin := actor.global_position
		var destination := origin
		if motion not in ["hold", "throw"]:
			destination = _contact_position(actor, target, clip, contact, origin.x < target.global_position.x)
			if motion == "tether":
				destination.x = origin.x + clampf(destination.x - origin.x, -54.0, 54.0)
		timeline.tween_method(func(progress: float) -> void:
			_set_timed_frame(progress * windup, actor, clip, 0, contact)
			var advance := progress * progress
			var lift := 0.0
			if motion == "leap":
				advance = clampf((progress - 0.25) / 0.75, 0.0, 1.0)
				lift = 27.0 * sin(PI * advance)
			elif motion == "jab":
				var chamber := 1.0 / contact
				advance = clampf((progress - chamber) / (1.0 - chamber), 0.0, 1.0)
			actor.global_position = origin.lerp(destination, advance) - Vector2(0, lift),
			0.0, 1.0, windup)
		return
	if motion in ["hold", "throw"]:
		timeline.tween_interval(maxf(0.08, windup))
		return
	var from_left := actor.global_position.x < target.global_position.x
	var origin := actor.global_position
	if motion == "backstab" and contact == 3:
		var crouch := _clip_seconds(actor, clip, 1)
		var leap := _clip_seconds(actor, clip, 2) - crouch
		timeline.tween_interval(crouch)
		timeline.tween_callback(func() -> void:
			actor.frame = 1
			_play_skill_fx("rogue_backstab", actor, actor, layer, false, false, true))
		var flipped := actor.flip_h
		actor.flip_h = not flipped
		var back := _contact_position(actor, target, clip, contact, not from_left)
		back.x += -9.0 if from_left else 9.0
		actor.flip_h = flipped
		var arc := back + Vector2(17 if from_left else -17, -29)
		_slide(timeline, actor, arc, leap, Tween.TRANS_SINE, Tween.EASE_IN)
		timeline.tween_callback(func() -> void:
			actor.flip_h = not flipped
			actor.frame = 2)
		_slide(timeline, actor, back, windup - crouch - leap, Tween.TRANS_QUAD, Tween.EASE_IN)
		return
	var destination := _contact_position(actor, target, clip, contact, from_left)
	windup = maxf(0.16, windup)
	match motion:
		"charge", "bash":
			_slide(timeline, actor, destination, windup, Tween.TRANS_CUBIC, Tween.EASE_IN)
		"step", "saw":
			_slide(timeline, actor, origin.lerp(destination, 0.57), windup * 0.53)
			_slide(timeline, actor, destination, windup * 0.47, Tween.TRANS_QUAD, Tween.EASE_IN)
		"tap":
			_slide(timeline, actor, destination, windup * 0.70)
			timeline.tween_interval(windup * 0.30)
		_:
			_slide(timeline, actor, destination, windup)


func _slide(timeline: Tween, actor: AnimatedSprite2D, destination: Vector2, duration: float,
		curve := Tween.TRANS_QUAD, easing := Tween.EASE_OUT) -> void:
	timeline.tween_property(actor, "global_position", destination, duration).set_trans(curve).set_ease(easing)


func _follow_through(timeline: Tween, actor: AnimatedSprite2D, clip: StringName, contact: int) -> float:
	var frames := actor.sprite_frames.get_frame_count(clip)
	var seconds := _clip_seconds(actor, clip) - _clip_seconds(actor, clip, contact)
	timeline.tween_method(func(elapsed: float) -> void: _set_timed_frame(elapsed, actor, clip, contact, frames),
		0.0, seconds, seconds)
	return seconds


func _set_timed_frame(elapsed: float, actor: AnimatedSprite2D, clip: StringName, from: int, until: int) -> void:
	var frames := actor.sprite_frames
	var rate := frames.get_animation_speed(clip)
	var ticks := elapsed * rate
	for index in range(from, until):
		ticks -= frames.get_frame_duration(clip, index)
		if ticks < 0.0:
			actor.frame = index
			return
	actor.frame = until - 1


func _contact_position(actor: AnimatedSprite2D, target: AnimatedSprite2D, clip: StringName, contact: int,
		from_left: bool) -> Vector2:
	var origin := actor.global_position
	var destination := target.global_position
	var sign_x := 1.0 if from_left else -1.0
	var attack := actor.sprite_frames.get_frame_texture(clip, contact) \
		if actor.sprite_frames.has_animation(clip) else actor.sprite_frames.get_frame_texture(&"idle", 0)
	var idle := target.sprite_frames.get_frame_texture(&"idle", 0)
	var gap := (_edge(actor, attack, from_left) - _edge(target, idle, not from_left)) * sign_x
	var stop := destination.x - sign_x * maxf(12.0, gap + 2.0)
	if (origin.x < destination.x) == from_left:
		stop = maxf(stop, origin.x) if from_left else minf(stop, origin.x)
	return Vector2(stop, destination.y)


func _edge(unit: AnimatedSprite2D, texture: Texture2D, right: bool) -> float:
	var bounds := CharacterArt.silhouette(texture)
	var x := bounds.end.x if right != unit.flip_h else bounds.position.x
	return (x - texture.get_width() * 0.5) * unit.global_scale.x * (-1.0 if unit.flip_h else 1.0)


func _cue_contact(timeline: Tween, skill: String, actor: AnimatedSprite2D, receiver: AnimatedSprite2D,
		parent: CanvasItem, clip: StringName, contact: int, missed: bool) -> float:
	var profile := _attack_profile(skill)
	var authored := _timed_clip(clip, profile)
	var enemy_travel: bool = profile.get("cue") == "travel"
	var destination := receiver if receiver != null else actor
	timeline.tween_callback(func() -> void:
		if not authored:
			_play(actor, clip)
		if actor.sprite_frames != null and actor.sprite_frames.has_animation(clip):
			actor.set_frame_and_progress(contact, 0.0)
		if authored:
			skill_cue_shown.emit(skill, actor))
	var projectile := enemy_travel or UiArt.effects(skill).any(func(id: String) -> bool: return id in PROJECTILES)
	if not missed and _flicker_enabled and projectile and actor != destination:
		timeline.tween_callback(_play_skill_fx.bind(skill, actor, destination, parent, false, true))
		if authored:
			return PROJECTILE_TRAVEL
		timeline.tween_interval(PROJECTILE_TRAVEL)
	timeline.tween_callback(_play_skill_fx.bind(skill, actor, destination, parent, missed))
	return 0.0


func _play_skill_fx(skill: String, actor: AnimatedSprite2D, receiver: AnimatedSprite2D,
		parent: CanvasItem, missed := false, projectile := false, prelude := false) -> void:
	if not is_instance_valid(receiver):
		return
	var effects := UiArt.effects(skill)
	var key := skill.trim_prefix("canto1:")
	var profile := PlaceholderArt.enemy_action(skill)
	var cue: String = profile.get("cue", "")
	if not profile.is_empty():
		effects = [profile["effect"]]
	if profile.get("weight") == "phase" and not missed:
		_play_phase_burst(actor, parent, Color(profile["tint"]), key)
		return
	if cue == "drain" and not missed:
		_play_drain(actor, parent, profile)
		return
	if key == "rogue_backstab":
		effects = ["smoke_step"] if prelude else ["thrust_streak"]
	if missed:
		effects = ["prayer_failure"] if key in ["priestess_prayer", "alice_prayer"] else []
	var light_profile: Array = SKILL_LIGHTS.get(key, [])
	var melee := _opposed(actor, receiver) and _motion(key, _attack_profile(key)) not in ["hold", "throw"]
	for id: String in effects:
		# These two effects are tied to status events, including failed applications and later ticks.
		var flies := _flicker_enabled and (id in PROJECTILES or cue == "travel") and actor != receiver
		if id in ["guard_ring", "bleed"] or flies != projectile:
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
		art.scale = Vector2.ONE * (2.30 if closeup else 1.15)
		if profile.has("size") and is_instance_valid(actor):
			art.scale = Vector2.ONE * clampf(CharacterArt.rendered_extent(actor) * float(profile["size"]) / 32.0, 0.95, 3.35)
		var destination := _effect_point(receiver, actor if melee else null, 0.74 if key == "rogue_backstab" else 0.80)
		art.global_position = _effect_point(actor) if projectile else destination
		art.flip_h = is_instance_valid(actor) and actor.global_position.x > receiver.global_position.x
		if profile.has("tint"):
			art.modulate = Color(profile["tint"])
		match cue:
			"caster":
				art.global_position = _effect_point(actor)
			"ground":
				art.global_position = actor.global_position + Vector2(0, 30 if not closeup else 0)
			"bridge", "pull":
				var source := _effect_point(actor)
				art.global_position = source.lerp(destination, 0.5)
				art.rotation = (source - destination).angle() if cue == "pull" else (destination - source).angle()
				art.scale.x = maxf(art.scale.x, source.distance_to(destination) / 23.0)
		var lifetime := PROJECTILE_TRAVEL if projectile else maxf(0.28, art.hframes / 14.0)
		if prelude:
			lifetime = 0.17
			art.self_modulate = Color(0.63, 0.59, 0.50, 0.64)
		elif key == "rogue_backstab":
			art.self_modulate = Color(1.0, 0.51, 0.44)
		var playback := art.create_tween().set_parallel()
		if _flicker_enabled:
			playback.tween_method(func(frame: float) -> void: art.frame = floori(frame), 0.0, art.hframes - 0.01, lifetime)
			if not closeup and not missed and not light_profile.is_empty():
				var light := PointLight2D.new()
				SceneLighting.configure_point(light, Vector2.ZERO, 2.0 * float(light_profile[1]), false)
				light.color = Color(light_profile[0])
				light.energy = 0.65 if key == "dust_unmaking" else 0.30
				if light_profile[3] == "caster" and is_instance_valid(actor):
					light.position = _effect_point(actor) - art.global_position
				art.add_child(light)
				playback.tween_property(light, "energy", 0.0, float(light_profile[2]) / 14.0)
				light_profile = []
		else:
			art.frame = art.hframes / 2
		if projectile:
			playback.tween_property(art, "global_position", destination, lifetime)
		playback.tween_property(art, "self_modulate:a", 0.0, lifetime)
		playback.chain().tween_callback(art.queue_free)


func _play_phase_burst(actor: AnimatedSprite2D, layer: CanvasItem, accent: Color, skill: String) -> void:
	var extent := CharacterArt.rendered_extent(actor)
	var origin := _effect_point(actor)
	var burst := Node2D.new()
	burst.z_index = 8
	burst.add_to_group(&"combat_skill_fx")
	layer.add_child(burst)
	burst.global_position = origin
	var ink := CanvasItemMaterial.new()
	ink.light_mode = CanvasItemMaterial.LIGHT_MODE_UNSHADED
	burst.material = ink
	var scatter := [Vector2(-0.51, -0.12), Vector2(-0.38, -0.44), Vector2(0.14, -0.48),
		Vector2(0.39, -0.31), Vector2(0.52, 0.07)]
	var rooted := skill == "root_mother_uproot"
	var gaze := skill == "tide_eye_matriarch_wake_eyes"
	var movement := burst.create_tween().set_parallel()
	for i in scatter.size():
		var direction: Vector2 = scatter[i]
		var chip := Polygon2D.new()
		var length := 16.0 if gaze else 10.0 + float(i % 3) * 3.0
		chip.polygon = PackedVector2Array([Vector2(-3, 4), Vector2(0, -4), Vector2(length, -2),
			Vector2(length * 0.58, 2), Vector2(3, 6)])
		chip.color = Color("#121212")
		chip.use_parent_material = true
		chip.rotation = direction.angle()
		chip.position = direction * (extent * 0.69)
		if rooted:
			chip.position.y += extent * 0.24
		burst.add_child(chip)
		var edge := Polygon2D.new()
		edge.polygon = PackedVector2Array([Vector2(-1, 2), Vector2(1, -2), Vector2(length - 1, -1), Vector2(3, 3)])
		edge.color = accent.lerp(Color("#E1DFCB"), 0.22 if i % 2 == 0 else 0.06)
		edge.use_parent_material = true
		chip.add_child(edge)
		if _flicker_enabled:
			movement.tween_property(chip, "position", chip.position + direction * (extent * 0.55), 0.28) \
				.set_trans(Tween.TRANS_QUAD).set_ease(Tween.EASE_OUT)
	movement.tween_property(burst, "modulate:a", 0.0, 0.33).set_delay(0.08)
	movement.chain().tween_callback(burst.queue_free)


func _play_drain(actor: AnimatedSprite2D, layer: CanvasItem, profile: Dictionary) -> void:
	var destination := _effect_point(actor)
	for unit: AnimatedSprite2D in _units.values():
		if not is_instance_valid(unit) or not _opposed(actor, unit):
			continue
		var status := unit.get_parent().get_node_or_null("StatusFx") as CombatStatusFx
		if status == null or not status.has_status("blight"):
			continue
		var stream := Sprite2D.new()
		stream.texture = UiArt.texture("vfx", profile["effect"])
		stream.hframes = stream.texture.get_width() / 32
		stream.texture_filter = CanvasItem.TEXTURE_FILTER_NEAREST
		var ink := CanvasItemMaterial.new()
		ink.light_mode = CanvasItemMaterial.LIGHT_MODE_UNSHADED
		stream.material = ink
		stream.modulate = Color(profile["tint"])
		stream.z_index = 8
		stream.add_to_group(&"combat_skill_fx")
		layer.add_child(stream)
		var source := _effect_point(unit)
		stream.rotation = (destination - source).angle()
		stream.global_position = source if _flicker_enabled else source.lerp(destination, 0.5)
		var fade := stream.create_tween().set_parallel()
		if _flicker_enabled:
			fade.tween_property(stream, "global_position", destination, 0.22)
			fade.tween_method(func(n: float) -> void: stream.frame = floori(n), 0.0, stream.hframes - 0.01, 0.22)
		else:
			stream.frame = stream.hframes / 2
		fade.tween_property(stream, "self_modulate:a", 0.0, 0.26)
		fade.chain().tween_callback(stream.queue_free)


func _effect_point(unit: AnimatedSprite2D, attacker: AnimatedSprite2D = null, melee_height := 0.8) -> Vector2:
	if unit.sprite_frames == null:
		return unit.global_position
	var texture := unit.sprite_frames.get_frame_texture(unit.animation, unit.frame)
	if texture == null:
		return unit.global_position
	var bounds := CharacterArt.silhouette(texture)
	var face := 0.5
	if attacker != null:
		face = 0.16 if attacker.global_position.x < unit.global_position.x else 0.84
	var x := bounds.position.x + bounds.size.x * (1.0 - face if unit.flip_h else face) - texture.get_width() * 0.5
	var y := bounds.position.y + bounds.size.y * (melee_height if attacker != null else 0.44) - texture.get_height() * 0.5
	return unit.to_global(unit.offset + Vector2(-x if unit.flip_h else x, y))


func _closeup_impact(target_at: Vector2, harmless: bool, freeze := false) -> void:
	if not harmless:
		_play(_closeup_target, &"hit")
		if freeze:
			_closeup_target.pause()
		if _flicker_enabled:
			_closeup_target.self_modulate = Color(1.0, 0.55, 0.47)
	_closeup_number.position = target_at + Vector2(-40, -CLOSEUP_HEIGHT - 10)
	_closeup_number.visible = not _closeup_number.text.is_empty()
	if not harmless:
		impact_shown.emit(_closeup_target)


func _dress(big: AnimatedSprite2D, unit: AnimatedSprite2D) -> void:
	big.sprite_frames = unit.sprite_frames
	big.set_meta(&"combat_side", unit.get_meta(&"combat_side", unit.flip_h))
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


func _impact(target: AnimatedSprite2D, delta: int, actor: AnimatedSprite2D, melee: bool,
		heavy := false, freeze := false) -> void:
	var point := _effect_point(target, actor if melee else null)
	_play(target, &"hit")
	if freeze:
		target.pause()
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
	_sparks.global_position = point
	_sparks.emitting = true
	if _flicker_enabled:
		_flashed_target = target
		_target_color = target.self_modulate
		target.self_modulate = _target_color.lerp(Color(1.0, 0.55, 0.47), 0.55)
	if _shake_enabled and _camera != null:
		_camera_moved = true
		_camera_offset = _camera.offset
		_camera_rotation = _camera.rotation
		_camera_zoom = _camera.zoom
		_camera.offset += Vector2(5, -3) if heavy else Vector2(3, -2)
		_camera.rotation += 0.023 if heavy else 0.015
		_camera.zoom *= 1.04 if heavy else 1.015
	impact_shown.emit(target)


func _float_number(rise: float) -> void:
	if _number != null:
		_number.global_position = _number_origin - Vector2(0, rise)


func _release_hit(target: AnimatedSprite2D) -> void:
	if is_instance_valid(target) and target.animation == &"hit":
		_play(target, &"hit")


func _reset_camera() -> void:
	if _camera_moved:
		_camera.offset = _camera_offset
		_camera.rotation = _camera_rotation
		_camera.zoom = _camera_zoom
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
			for effect: CanvasItem in get_tree().get_nodes_in_group(&"combat_skill_fx"):
				if is_ancestor_of(effect):
					effect.queue_free()
		"action_resolved":
			if is_instance_valid(_lunging_actor):
				_lunging_actor.position = _lunge_origin
				_lunging_actor.flip_h = _lunge_flip
				_lunging_actor = null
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
