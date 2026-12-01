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
var _director: CINEMATIC_DIRECTOR
var _closeup_root: Node2D
var _closeup_copies: Array[AnimatedSprite2D] = []
var _cinematic_reactions: Array[Tween] = []
var _cinematic_sources: Dictionary[AnimatedSprite2D, AnimatedSprite2D] = {}
var _reduced_motion := false
var _lighter_cinematics := false
var _closeup_actor: AnimatedSprite2D
var _tactical_actor: AnimatedSprite2D
var _closeup_target: AnimatedSprite2D
var _lunging_actor: AnimatedSprite2D
var _lunge_origin := Vector2.ZERO
var _lunge_flip := false
var _boss_fx: Array[CantoBossArt] = []
var _boss_actor: AnimatedSprite2D
var _boss_alpha := 1.0
var _boss_variant := {}
var _boss_moves := {}
var _boss_move_tweens: Array[Tween] = []

const CINEMATIC_DIRECTOR := preload("res://src/presentation/combat_cinematic_director.gd")
const CINEMATIC_VFX := preload("res://src/presentation/combat_cinematic_vfx.gd")
const INK_TRAIL := preload("res://src/presentation/combat_ink_trail.gd")
const PROJECTILES := ["knife_throw", "dust_bolt"]
const PROJECTILE_TRAVEL := 0.16
const LEGACY_SKILLS := {
	"strike": {"kind": "strength", "motion": "step"},
	"claw": {"kind": "dexterity", "motion": "jab"},
	"watch_cut": {"kind": "strength", "motion": "step"},
	"watch_push": {"kind": "strength", "motion": "bash"},
	"watch_guard": {"kind": "effect", "motion": "hold"},
	"watch_mend": {"kind": "heal", "motion": "hold"},
}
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


func attach(queue: PresentationQueue, units: Dictionary[String, AnimatedSprite2D], camera: Camera2D,
		effects_enabled: bool = true) -> Error:
	if _queue != queue:
		if is_instance_valid(_queue):
			return ERR_ALREADY_IN_USE
		if queue.has_presenter("action_resolved") or queue.has_presenter("unit_died"):
			return ERR_ALREADY_EXISTS
		queue.register("action_resolved", _show_action)
		queue.register("unit_died", _show_death)
		queue.register("boss_cue", _boss_cue)
		queue.event_applied.connect(_apply_pose)
		_queue = queue
	_effects_enabled = effects_enabled
	_units = units
	_camera = camera
	# Screen shake, flicker reduction and close-ups come from Settings (#299) and follow changes at once.
	set_shake_enabled(bool(GameSettings.value("shake")))
	set_flicker_enabled(not GameSettings.value("flicker_reduction"))
	set_closeups_enabled(bool(GameSettings.value("closeups")))
	_reduced_motion = bool(GameSettings.value("reduced_combat_motion"))
	_lighter_cinematics = GameSettings.value("cinematic_intensity") == "reduced"
	if not GameSettings.bus.changed.is_connected(_on_setting):
		GameSettings.bus.changed.connect(_on_setting)
	return OK


func _on_setting(key: String, value: Variant) -> void:
	match key:
		"shake": set_shake_enabled(bool(value))
		"flicker_reduction": set_flicker_enabled(not value)
		"closeups": set_closeups_enabled(bool(value))
		"reduced_combat_motion":
			_reduced_motion = bool(value)
			if _reduced_motion:
				_reset_camera()
				_reset_flash()
				if is_instance_valid(_director):
					_director.reduce_current_motion()
		"cinematic_intensity": _lighter_cinematics = value == "reduced"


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
	if actor != null and actor.has_meta(&"boss_type") and (
			CantoBossArt.clip(skill).has("frames") or not CantoBossArt.phase_clip(skill, actor.get_meta(&"boss_type")).is_empty()):
		return _approved_boss_action(event, actor)
	if skill in ["canto1:close_shutter", "canto1:open_sluice", "canto1:burn_root_bed"]:
		return null
	var clip := CharacterArt.skill_clip(actor, skill)
	var opposed := _opposed(actor, target)
	var attack := _attack_profile(skill)
	var authored := _timed_clip(actor, clip, attack)
	var motion := _motion(skill, attack) if opposed else "hold"
	var melee := motion not in ["hold", "throw"]
	if _closeups_enabled and actor != null and (opposed or authored or LEGACY_SKILLS.has(skill)):
		return _show_closeup(event, actor, target, clip, _cinematic_motion(skill, motion), attack)
	_play(actor, clip)
	var timeline := create_tween()
	var receiver := target if target != null else actor
	var missed: bool = event.get("result", "") == "miss"
	var damage := int(event.get("hp_delta", 0))
	if not authored and not opposed and (actor == null or target == null or damage >= 0):
		_play_skill_fx(skill, actor, receiver, self, missed)
		timeline.tween_interval(maxf(0.24, _clip_seconds(actor, clip) if clip != &"attack" else 0.0))
		return timeline
	var contact := _contact_frame(actor, clip, attack)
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
		if flight > 0.0:
			timeline.tween_interval(flight)
			if not UiArt.effects(skill).is_empty():
				timeline.tween_callback(_play_skill_fx.bind(skill, actor, receiver, self))
		var follow := _follow_through(timeline, actor, clip, contact)
		if hit:
			var heavy: bool = attack.get("weight") == "heavy"
			var physical: bool = attack.get("kind") in ["strength", "dexterity"]
			var flash := 0.08 if heavy else 0.04
			timeline.parallel().tween_callback(_impact.bind(target, damage, actor, melee, heavy, physical))
			timeline.parallel().tween_method(_float_number, 0.0, 12.0, follow)
			timeline.parallel().tween_callback(_reset_flash).set_delay(flash)
			if physical:
				timeline.parallel().tween_callback(_release_hit.bind(target)).set_delay(flash)
		elif missed and opposed:
			timeline.parallel().tween_callback(_play.bind(target, &"dodge"))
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


func _boss_cue(event: Dictionary) -> Tween:
	var actor: AnimatedSprite2D = _units.get(event["actor_id"])
	var record := CantoBossArt.clip(event["skill_id"])
	if actor == null or not _effects_enabled or not record.has("frames"):
		return null
	var cue: String = event["cue"]
	var positions: Array[float] = []
	for rank: Variant in event["ranks"]:
		positions.append(RankedArena.rank_x("party", int(rank)))
	for id: String in event["targets"]:
		if _units.has(id):
			positions.append(_units[id].global_position.x)
	if cue == "dark" and str(event["skill_id"]).ends_with("_crescent"):
		_boss_variant[event["actor_id"]] = cue
		return null
	if cue == "dark" and str(event["skill_id"]).ends_with("_lost_howl"):
		_boss_variant[event["actor_id"]] = cue
		return null
	if cue in ["phase_cancel", "stun", "empty"]:
		return null
	if cue == "prepare":
		return _play_boss_clip(actor, record, positions, [], "main", true)
	if record["layers"].has(cue):
		return _play_boss_clip(actor, record, positions, [], cue, false)
	return null


func _approved_boss_action(event: Dictionary, actor: AnimatedSprite2D) -> Tween:
	var skill: String = event["skill_id"]
	var type: String = actor.get_meta(&"boss_type")
	var transition := CantoBossArt.phase_clip(skill, type)
	if not transition.is_empty():
		var name := StringName(skill.trim_prefix("canto1:"))
		_play(actor, name)
		skill_cue_shown.emit(skill, actor)
		var tween := create_tween()
		tween.tween_interval(_clip_seconds(actor, name))
		return tween
	var record := CantoBossArt.clip(skill)
	if not record.has("frames"):
		return null
	var context := _queue.action_context(event)
	var combatants: Array[Dictionary] = context.filter(func(item: Dictionary) -> bool:
		return item.get("type", "action_resolved") == "action_resolved")
	var target: AnimatedSprite2D = _units.get(event.get("target_id", ""))
	var profile := {}
	if _closeups_enabled and _opposed(actor, target):
		var attack := _attack_profile(skill)
		profile = _cinematic_profile(skill, attack, _motion(skill, attack), event)
		# The approved sheets already carry the complete attack effect.
		profile["asset"] = ""
		profile["fallback_trail"] = false
		profile["kind"] = ""
		_begin_closeup(actor, &"idle", combatants, profile, _from_left(actor, target))
	var positions: Array[float] = []
	for item: Dictionary in combatants:
		var receiver: AnimatedSprite2D = _units.get(item.get("target_id", ""))
		if receiver != null and receiver != actor:
			var copy: AnimatedSprite2D = _cinematic_sources.get(receiver)
			positions.append(copy.position.x if copy != null else receiver.global_position.x)
	_queue.cover_other_targets(context)
	if positions.is_empty() and skill.contains("_feed"):
		for unit: AnimatedSprite2D in _units.values():
			if unit.get_meta(&"party_blight", false):
				positions.append(unit.global_position.x)
	var variant: String = _boss_variant.get(event["actor_id"], "main")
	_boss_variant.erase(event["actor_id"])
	var full := _play_boss_clip(actor, record, positions, combatants, variant, false, context, profile)
	skill_cue_shown.emit(skill, actor)
	return full


func _play_boss_clip(actor: AnimatedSprite2D, record: Dictionary, positions: Array[float], results: Array[Dictionary],
		variant: String, preparing: bool, context: Array[Dictionary] = [], profile: Dictionary = {}) -> Tween:
	_clear_boss_clip()
	var cinematic := not profile.is_empty()
	var model := _closeup_actor if cinematic else actor
	var parent := _closeup_root if cinematic else self
	var layers: Dictionary = record["layers"].get(variant, record["layers"]["main"]).duplicate()
	if not layers.has("body") and variant in ["dark", "calm", "low-water", "cut"]:
		layers["body"] = record["layers"]["main"]["body"]
	if actor.get_meta(&"phase_idle", &"") != CantoBossArt.idle(int(record["phase"])):
		layers.erase("body")
	for side: String in ["behind", "front"]:
		var layer := CantoBossArt.new()
		layer.configure(layers, model, record["sourceRanks"], positions, side, cinematic)
		parent.add_child(layer)
		_boss_fx.append(layer)
	if layers.has("body"):
		_boss_actor = model
		_boss_alpha = model.self_modulate.a
		model.self_modulate.a = 0.0
	var first := int(record.get("fromFrame", 0))
	var last := int(record.get("endFrame", record["frames"])) - 1
	var contact: int = int(record["contacts"][0] if first == 0 else record["contacts"][-1])
	if preparing:
		last = mini(contact - 1, first + 10)
	elif variant != "main":
		first = maxi(first, contact - 5)
	var successful := results.is_empty() or results.any(func(hit: Dictionary) -> bool: return hit.get("result") != "miss")
	var speed := 20.0 if _reduced_motion else 12.0
	_boss_frame(float(first))
	var play := create_tween()
	if cinematic:
		play.tween_method(_director.set_entry, 0.0, 1.0, float(profile["entry"]))
	play.tween_method(_boss_frame, float(first), float(mini(last, contact)), (mini(last, contact) - first + 1) / speed)
	if last > contact:
		if cinematic:
			play.tween_callback(_present_cinematic_results.bind(results, context, profile))
		else:
			play.tween_callback(_boss_contact.bind(results, successful, actor, context))
		play.tween_method(_boss_frame, float(contact + 1), float(last), (last - contact) / speed)
	play.tween_callback(_clear_boss_clip)
	if cinematic:
		play.tween_callback(_release_reactions.bind(_closeup_copies))
		play.tween_method(_director.recover, 1.0, 0.0, float(profile["return"]))
	return play


func _boss_frame(cel: float) -> void:
	for layer: CantoBossArt in _boss_fx:
		if is_instance_valid(layer):
			layer.show_cel(cel)


func _boss_contact(results: Array[Dictionary], successful: bool, actor: AnimatedSprite2D,
		context: Array[Dictionary]) -> void:
	var attacked := false
	for result: Dictionary in results:
		var unit: AnimatedSprite2D = _units.get(result.get("target_id"))
		if unit == null or unit == actor:
			continue
		if result.get("result") == "miss":
			_play(unit, &"dodge")
		elif int(result.get("hp_delta", 0)) < 0:
			if not attacked:
				_impact(unit, int(result["hp_delta"]), actor, false)
				attacked = true
			else:
				_play(unit, &"hit")
	if attacked:
		get_tree().create_timer(0.10).timeout.connect(_reset_flash)
	if not successful or _reduced_motion:
		return
	for event: Dictionary in context:
		if event["type"] != "rank_changed":
			continue
		var unit: AnimatedSprite2D = _units.get(event["unit_id"])
		if unit == null or unit.get_meta(&"combat_side") != "party":
			continue
		var moved := RankedArena.rank_x("party", int(event["to_rank"])) - RankedArena.rank_x("party", int(event["from_rank"]))
		if not _boss_moves.has(unit):
			_boss_moves[unit] = unit.position
			_boss_move_tweens.append(_boss_slide(unit, moved))


func _boss_slide(unit: AnimatedSprite2D, moved: float) -> Tween:
	var tween := create_tween()
	tween.tween_property(unit, "position:x", unit.position.x + moved, 0.36).set_trans(Tween.TRANS_QUAD).set_ease(Tween.EASE_OUT)
	return tween


func _clear_boss_clip() -> void:
	for layer: Node2D in _boss_fx:
		layer.hide()
		layer.queue_free()
	_boss_fx.clear()
	if is_instance_valid(_boss_actor):
		_boss_actor.self_modulate.a = _boss_alpha
		_boss_actor = null
	for tween: Tween in _boss_move_tweens:
		if tween.is_valid():
			tween.kill()
	_boss_move_tweens.clear()
	for unit: AnimatedSprite2D in _boss_moves:
		if is_instance_valid(unit):
			unit.position = _boss_moves[unit]
	_boss_moves.clear()



func _show_closeup(event: Dictionary, actor: AnimatedSprite2D, target: AnimatedSprite2D,
		clip: StringName, motion: String, attack: Dictionary) -> Tween:
	var skill: String = event.get("skill_id", "")
	var context := _queue.action_context(event)
	var results: Array[Dictionary] = context.filter(func(next: Dictionary) -> bool: return next.get("type", "action_resolved") == "action_resolved")
	var profile := _cinematic_profile(skill, attack, motion, event)
	var from_left := _from_left(actor, target)
	var participants := _begin_closeup(actor, clip, results, profile, from_left)
	var lead: AnimatedSprite2D = _cinematic_sources.get(target, _closeup_actor)
	_queue.cover_other_targets(context)

	var authored := _timed_clip(actor, clip, attack)
	_play(actor, clip)
	actor.pause()
	_tactical_actor = actor
	_play(_closeup_actor, clip)
	_closeup_actor.pause()
	var contact := _contact_frame(_closeup_actor, clip, attack)
	var timeline := create_tween()
	var initial_duration: float = profile["entry"]
	timeline.tween_method(_director.set_entry, 0.0, 1.0, initial_duration)
	if not _reduced_motion and _flicker_enabled:
		var preparation := _clip_seconds(_closeup_actor, clip, contact)
		if preparation > 0.0:
			timeline.tween_callback(_prepare_v3_effect.bind(results, context, profile, preparation))
	_stage_windup(timeline, _closeup_actor, lead, clip, contact, motion, _closeup_root, authored, float(profile["zoom"]))
	timeline.tween_callback(func() -> void: _director.set_camera(float(profile["zoom"])))
	var missed: bool = event.get("result", "") == "miss"
	var replace_effect := not missed and _opposed(_closeup_actor, lead) and CINEMATIC_VFX.available(profile["asset"])
	var flight := _cue_contact(timeline, skill, _closeup_actor, lead, _closeup_root, clip, contact, missed, replace_effect)
	timeline.tween_callback(_present_launch.bind(skill, results, lead, flight > 0.0))
	var stop: float = profile["stop"] if results.any(func(result: Dictionary) -> bool:
		return int(result.get("hp_delta", 0)) < 0 and result.get("result") != "miss") else 0.0
	if flight > 0.0:
		timeline.tween_interval(flight)
		for result: Dictionary in results:
			var receiver: AnimatedSprite2D = _cinematic_sources.get(_units.get(result.get("target_id", "")), _closeup_actor)
			if result.get("result") != "miss":
				timeline.tween_callback(_play_skill_fx.bind(skill, _closeup_actor, receiver, _closeup_root))
	timeline.tween_callback(_present_cinematic_results.bind(results, context, profile))
	var recoil := Vector2.ZERO
	if _shake_enabled and not _reduced_motion and stop > 0.0:
		recoil = Vector2((1.0 if from_left else -1.0) * float(profile["shake"]), -2.0)
	if authored:
		stop = minf(stop, _clip_seconds(_closeup_actor, clip, contact + 1) - _clip_seconds(_closeup_actor, clip, contact))
	if stop > 0.0:
		timeline.tween_callback(func() -> void:
			_director.set_camera(float(profile["zoom"]), recoil if _shake_enabled else Vector2.ZERO))
		timeline.tween_interval(stop)
		timeline.tween_callback(_release_reactions.bind(participants))
	if authored:
		_follow_through(timeline, _closeup_actor, clip, contact, stop)
	else:
		timeline.tween_interval(maxf(0.21, _clip_seconds(_closeup_actor, clip) - _clip_seconds(_closeup_actor, clip, contact)))

	if not recoil.is_zero_approx():
		timeline.parallel().tween_method(func(amount: float) -> void:
			_director.set_camera(float(profile["zoom"]) * (0.75 + amount * 0.25),
				recoil * amount if _shake_enabled else Vector2.ZERO),
			1.0, 0.0, 0.12).set_trans(Tween.TRANS_QUAD)
	var restore: float = profile["return"]
	timeline.tween_callback(func() -> void:
		if clip == &"phase_change":
			_closeup_actor.set_meta(&"phase_idle", &"idle_phase_2")
		_play(_closeup_actor, &"idle"))
	timeline.tween_method(_director.recover, 1.0, 0.0, restore).set_trans(Tween.TRANS_SINE)
	return timeline


func _from_left(actor: AnimatedSprite2D, target: AnimatedSprite2D) -> bool:
	if _opposed(actor, target):
		return actor.global_position.x < target.global_position.x
	return actor.get_meta(&"combat_side", "party") == "party"


func _begin_closeup(actor: AnimatedSprite2D, clip: StringName, results: Array[Dictionary],
		profile: Dictionary, from_left: bool) -> Array[AnimatedSprite2D]:
	_ensure_closeup()
	if _lighter_cinematics:
		profile["darkening"] *= 0.72
		profile["height"] *= 0.85
		profile["zoom"] *= 0.61
		profile["shake"] *= 0.55
	_dress(_closeup_actor, actor)
	_cinematic_sources[actor] = _closeup_actor
	var participants: Array[AnimatedSprite2D] = []
	var unique: Array[AnimatedSprite2D] = []
	for result: Dictionary in results:
		var receiver: AnimatedSprite2D = _units.get(result.get("target_id", ""))
		if receiver != null and receiver != actor and receiver not in unique:
			unique.append(receiver)
	unique.sort_custom(func(a: AnimatedSprite2D, b: AnimatedSprite2D) -> bool:
		return absf(a.global_position.x - actor.global_position.x) < absf(b.global_position.x - actor.global_position.x))
	for unit: AnimatedSprite2D in unique:
		var copy := _copy_at(participants.size())
		_dress(copy, unit)
		_cinematic_sources[unit] = copy
		participants.append(copy)
	_director.begin(_camera, _cinematic_sources, actor, clip, _reduced_motion, profile, from_left)
	_director.quiet_tactical_layer(_units.values())
	_director.set_darkening(lerpf(float(profile["darkening"]), 0.33, 0.45 if _reduced_motion else 0.0))

	return participants


func _cinematic_motion(skill: String, motion: String) -> String:
	match skill.trim_prefix("canto1:"):
		"moonwatch_beast_pounce": return "leap"
		"moonwatch_beast_maul": return "charge"
		"moonwatch_beast_maul_chained", "tide_eye_matriarch_bite": return "jab"
		"tidewarden_crush": return "bash"
	return motion


func _cinematic_profile(skill: String, attack: Dictionary, motion: String, result: Dictionary) -> Dictionary:
	var effect: String = attack.get("effect", "")
	var effects := UiArt.effects(skill)
	var heavy: bool = attack.get("weight") == "heavy" or result.get("result") == "critical"
	var signature: bool = attack.get("weight") == "phase"
	var family := "slash"
	var focus := 0.55
	if signature:
		family = "phase"
	elif attack.get("kind") == "heal" or int(result.get("hp_delta", 0)) > 0:
		family = "heal"
	elif "guard_ring" in effects or skill.ends_with("_brace") or skill.ends_with("_still") or skill == "watch_guard":
		family = "guard"
	elif skill.ends_with("_sprout") or skill.ends_with("_brood_call"):
		family = "summon"
	elif effect in ["root_lash", "threads", "poison_spore", "blight_burst", "root_tether"] or skill.contains("root_mother_"):
		family = "poison"
	elif skill.ends_with("_gaze") or skill.ends_with("_murmur") or skill.ends_with("_howl"):
		family = "psychic"
	elif skill.ends_with("_tide") or skill.ends_with("_undertow"):
		family = "tide"
	elif motion in ["jab", "backstab", "throw"] or "thrust_streak" in effects:
		family = "pierce"
	elif motion == "bash" or skill.ends_with("_crush") or effect == "impact_sparks":
		family = "blunt"
	elif motion == "leap" or "slash_arc" in effects:
		family = "sweep"
	elif int(result.get("hp_delta", 0)) >= 0:
		family = "support"
	if family in ["phase", "summon", "guard"]:
		focus = 0.94
	elif family == "heal":
		focus = 0.35
	elif motion in ["tether", "leap"] or skill.ends_with("_undertow"):
		focus = 0.45
	var kind: String = attack.get("kind", "")
	var fallback_trail := family in ["psychic", "poison", "tide"] or (kind in ["strength", "dexterity"] and motion != "throw")
	return {"family": family, "asset": attack.get("cinematic_vfx", CINEMATIC_VFX.recipe_for(family, kind)),
		"fallback_trail": fallback_trail or (effects.is_empty() and effect.is_empty()),
		"heavy": heavy, "kind": kind, "focus": focus, "anchor": attack.get("contact_xy", {}),
		"ground_impact": attack.get("ground_impact", false),
		"height": 169.0 if signature or heavy else (153.0 if motion == "leap" else 156.0),
		"darkening": 0.57 if heavy or signature else (0.46 if family in ["heal", "guard"] else 0.53),
		"camera_travel": 0.46 if heavy or signature else 0.38,
		"zoom": 1.0 if heavy or signature else 0.83, "stop": 0.085 if heavy else 0.035,
		"shake": 7.0 if heavy else 3.0, "entry": 0.09 if heavy or signature else 0.07,
		"return": 0.15 if signature or heavy else 0.12}


func _present_launch(skill: String, results: Array[Dictionary], lead: AnimatedSprite2D, projectile: bool) -> void:
	for result: Dictionary in results:
		var receiver: AnimatedSprite2D = _cinematic_sources.get(_units.get(result.get("target_id", "")), _closeup_actor)
		if receiver == _closeup_actor or result.get("result") == "miss":
			continue
		if receiver != lead:
			_play_skill_fx(skill, _closeup_actor, receiver, _closeup_root, false, projectile)


func _present_cinematic_results(results: Array[Dictionary], context: Array[Dictionary], profile: Dictionary) -> void:
	for result: Dictionary in results:
		var target_id: String = result.get("target_id", "")
		var source := _closeup_actor
		var target: AnimatedSprite2D = _cinematic_sources.get(_units.get(target_id))
		if target == null:
			continue
		var delta := int(result.get("hp_delta", 0))
		var missed: bool = result.get("result") == "miss"
		var critical: bool = result.get("result") == "critical"
		var point := _effect_point(target, source if _opposed(source, target) else null, 0.63)
		if missed:
			_play(target, &"dodge")
		elif delta < 0 and target != source:
			_cinematic_hit(target, source, profile)
		var family: String = profile["family"]
		var offensive_effect := family in ["psychic", "tide", "poison"] and _opposed(source, target)
		if not missed and target != source and (delta < 0 or offensive_effect):
			if not _show_v3_effect(target, target_id, context, profile, 0.0) and profile["fallback_trail"]:
				var trail := INK_TRAIL.new()
				_closeup_root.add_child(trail)
				var start := _effect_point(source, target, 0.66)
				trail.fire(_closeup_root.to_local(start), _closeup_root.to_local(point),
					family, profile["heavy"], _reduced_motion or not _flicker_enabled)
		if not missed and delta < 0 and target != source and profile["kind"] in ["strength", "dexterity"]:
			_cinematic_contact_layer(target, point, profile)
		if delta != 0 or missed:
			var value := tr("ui.feedback.miss") if missed else (("+%d" % delta) if delta > 0 else str(delta))
			var ink := Color("#9fdfc2") if delta > 0 else (Color("#ffe6ac") if critical else Color("#efe2cc"))
			_cinematic_number(value, target, ink, 26 if critical else (21 if profile["heavy"] else 17))
		if not missed:
			_confirmed_reaction(target_id, target, context)


func _prepare_v3_effect(results: Array[Dictionary], context: Array[Dictionary], profile: Dictionary,
		duration: float) -> void:
	var family: String = profile["family"]
	for result: Dictionary in results:
		if result.get("result") == "miss":
			continue
		var id: String = result.get("target_id", "")
		var target: AnimatedSprite2D = _cinematic_sources.get(_units.get(id))
		if target == null or not _opposed(_closeup_actor, target):
			continue
		if int(result.get("hp_delta", 0)) < 0 or family == "tide":
			_show_v3_effect(target, id, context, profile, duration)
			return


func _show_v3_effect(target: AnimatedSprite2D, target_id: String, context: Array[Dictionary],
		profile: Dictionary, anticipation: float) -> bool:
	var recipe: String = profile["asset"]
	if recipe.is_empty():
		return false
	var source := _closeup_root.to_local(_effect_point(_closeup_actor, target, 0.63))
	var contact := _closeup_root.to_local(_effect_point(target, _closeup_actor, 0.63))
	if profile["ground_impact"]:
		contact = target.position - Vector2(0.0, 5.0)
	if anticipation <= 0.0:
		var anchors: Dictionary = profile["anchor"]
		var clip := str(_closeup_actor.animation)
		if anchors.has(clip):
			var xy: Array = anchors[clip]
			var texture := _closeup_actor.sprite_frames.get_frame_texture(_closeup_actor.animation, _closeup_actor.frame)
			var local := Vector2(float(xy[0]), float(xy[1])) - texture.get_size() * 0.5 + _closeup_actor.offset
			if _closeup_actor.flip_h:
				local.x = -local.x
			source = _closeup_root.to_local(_closeup_actor.to_global(local))
			if profile["ground_impact"]:
				contact = source
				source = _closeup_actor.position
	if recipe == "sea_sweep":
		source = _closeup_actor.position - Vector2(0.0, 12.0)
		contact = target.position - Vector2(0.0, 12.0)
		for event: Dictionary in context:
			if event.get("type") == "rank_changed" and event.get("unit_id") == target_id \
					and int(event["to_rank"]) < int(event["from_rank"]):
				# A resolved pull reverses the flow without modifying the actor's rank or the target's hitbox.
				var stream := source
				source = contact
				contact = stream
				break
	var apparent_height := CharacterArt.rendered_extent(_closeup_actor)
	return CINEMATIC_VFX.emit(_closeup_root, recipe, source, contact, apparent_height,
		anticipation, _reduced_motion or not _flicker_enabled)


func _cinematic_contact_layer(target: AnimatedSprite2D, point: Vector2, profile: Dictionary) -> void:
	var material_fx := "stone_dust" if profile["family"] == "blunt" and not profile["ground_impact"] else "impact_sparks"
	var texture := UiArt.texture("vfx", material_fx)
	if texture == null:
		return
	var accent := Sprite2D.new()
	accent.add_to_group(&"combat_skill_fx")
	accent.z_index = 7 if material_fx == "stone_dust" else 13
	accent.texture_filter = CanvasItem.TEXTURE_FILTER_NEAREST
	accent.texture = texture
	accent.hframes = maxi(1, texture.get_width() / 32)
	accent.scale = Vector2.ONE * (1.6 if profile["heavy"] else 1.08)
	_closeup_root.add_child(accent)
	accent.global_position = target.global_position - Vector2(0, 7) if material_fx == "stone_dust" else point
	var duration := 0.25 if profile["heavy"] else 0.15
	var fade := accent.create_tween().set_parallel()
	if _flicker_enabled and not _reduced_motion:
		fade.tween_method(func(n: float) -> void: accent.frame = floori(n), 0.0, accent.hframes - 0.01, duration)
	else:
		accent.frame = accent.hframes / 2
	fade.tween_property(accent, "modulate:a", 0.0, duration)
	fade.chain().tween_callback(accent.queue_free)


func _cinematic_hit(target: AnimatedSprite2D, actor: AnimatedSprite2D, profile: Dictionary) -> void:
	var frames := target.sprite_frames
	var reaction := _phase_reaction(target, &"hit_heavy" if profile["heavy"] else &"hit_light")
	if frames == null or not frames.has_animation(reaction):
		reaction = &"hit"
	_play(target, reaction)
	target.pause()
	if not _reduced_motion:
		var family: String = profile["family"]
		var strength := 13.0 if family == "blunt" else (8.0 if profile["heavy"] else 4.0)
		var recoil := strength / float(target.get_meta(&"recoil_mass", 1.0))
		var direction := signf(target.position.x - actor.position.x)
		var saved := target.position
		var flinch := _reaction_tween(target).set_trans(Tween.TRANS_QUAD).set_ease(Tween.EASE_OUT)
		flinch.tween_property(target, "position", saved + Vector2(direction * recoil, 0.0), 0.05)
		flinch.tween_property(target, "position", saved, 0.14)
		if _flicker_enabled:
			var warm := Color(1.0, 0.70, 0.60)
			var cold := Color(0.66, 0.91, 1.0)
			target.self_modulate = cold if family in ["tide", "psychic"] else warm
	impact_shown.emit(target)


func _confirmed_reaction(target_id: String, target: AnimatedSprite2D, context: Array[Dictionary]) -> void:
	for event: Dictionary in context:
		if event["type"] == "stress_changed":
			if event.get("member_id", "") == target_id and event.get("source", "") == "enemy_stress":
				var stress := int(event.get("delta", 0))
				if stress > 0:
					_cinematic_number("%s +%d" % [tr("ui.combat.cinematic_stress"), stress], target, Color("#b9abdc"), 14, 17.0)
			continue
		if event.get("unit_id", "") != target_id:
			continue
		if event["type"] == "rank_changed" and not _reduced_motion:
			var distance := float(event["to_rank"]) - float(event["from_rank"])
			if target.get_meta(&"combat_side") == "party":
				distance = -distance
			var bounds := CINEMATIC_DIRECTOR.FIELD.x
			var landing := clampf(target.position.x + 23.0 * distance, 64.0, bounds - 64.0)
			var reaction := _phase_reaction(target, &"pulled" if int(event["to_rank"]) < int(event["from_rank"]) else &"knockback")
			_play(target, reaction)
			var shove := _reaction_tween(target).set_trans(Tween.TRANS_QUAD).set_ease(Tween.EASE_IN_OUT)
			shove.tween_property(target, "position:x", landing, 0.22).set_delay(0.08)
		elif event["type"] == "status_applied":
			var status: String = event.get("status", {}).get("status_id", "")
			if status in ["stun", "blight", "bleed", "guard"]:
				var id := "ui.status." + status
				var title := tr(id)
				if title != id:
					_cinematic_number(title, target, Color("#c9b4e1"), 13, 24.0)


func _reaction_tween(target: AnimatedSprite2D) -> Tween:
	var timeline := target.create_tween()
	_cinematic_reactions.append(timeline)
	return timeline


func _cinematic_number(text: String, target: AnimatedSprite2D, ink: Color, font_size: int, drop := 0.0) -> void:
	var label := Label.new()
	label.add_to_group(&"combat_skill_fx")
	label.z_index = 14
	label.mouse_filter = Control.MOUSE_FILTER_IGNORE
	label.add_theme_color_override("font_color", ink)
	label.add_theme_color_override("font_outline_color", Color("#120d11"))
	label.add_theme_constant_override("outline_size", 5)
	label.add_theme_font_size_override("font_size", font_size)
	label.text = text
	_closeup_root.add_child(label)
	var unit_x := target.position.x
	var outside := signf(unit_x - _closeup_actor.position.x)
	var width := label.get_minimum_size().x
	var shoulder := clampf(CharacterArt.rendered_extent(target) * 0.30, 18.0, 43.0)
	label.position = Vector2(clampf(unit_x + outside * shoulder - width * 0.5, 8.0, 632.0 - width),
		clampf(_closeup_root.to_local(_effect_point(target)).y - 43.0 + drop, 27.0, 164.0))
	var float_up := label.create_tween()
	if not _reduced_motion:
		float_up.tween_property(label, "position:y", label.position.y - 11.0, 0.20)
	float_up.tween_property(label, "modulate:a", 0.0, 0.21).set_delay(0.15)
	float_up.tween_callback(label.queue_free)


func _release_reactions(participants: Array[AnimatedSprite2D]) -> void:
	for unit: AnimatedSprite2D in participants:
		unit.self_modulate = Color.WHITE
		_release_hit(unit)


func _contact_frame(actor: AnimatedSprite2D, clip: StringName, attack: Dictionary) -> int:
	var frames := actor.sprite_frames
	if frames == null or not frames.has_animation(clip):
		return 0
	return mini(attack.get("contact", CharacterArt.contact_frame(actor, clip)), frames.get_frame_count(clip) - 1)


func _attack_profile(skill: String) -> Dictionary:
	var profile := UiArt.attack(skill)
	if profile.is_empty():
		profile = PlaceholderArt.enemy_action(skill)
	return LEGACY_SKILLS.get(skill, {}) if profile.is_empty() else profile


func _timed_clip(actor: AnimatedSprite2D, clip: StringName, profile: Dictionary) -> bool:
	return actor != null and (CharacterArt.contact_frame(actor, clip) == CharacterArt.SKILL_CONTACT_FRAME
		or profile.has("timing_ms") and str(clip).trim_suffix("_phase_2") == str(profile.get("clip", "")))


func _motion(skill: String, attack: Dictionary) -> String:
	return attack.get("motion", "step" if skill.trim_prefix("canto1:") in FALLBACK_CONTACT_SKILLS else "hold")


func _stage_windup(timeline: Tween, actor: AnimatedSprite2D, target: AnimatedSprite2D, clip: StringName,
		contact: int, motion: String, layer: CanvasItem, authored: bool, camera_zoom := 0.0) -> void:
	var windup := _clip_seconds(actor, clip, contact)
	if authored and motion != "backstab":
		var origin := actor.global_position
		var destination := origin
		if motion not in ["hold", "throw"]:
			destination = _contact_position(actor, target, clip, contact, origin.x < target.global_position.x)
			if motion == "tether":
				destination.x = origin.x + clampf(destination.x - origin.x, -54.0, 54.0)
		var body := actor.get_parent() as Node2D
		var local_origin := actor.position
		var local_destination := body.to_local(destination) if body != null else destination
		timeline.tween_method(func(progress: float) -> void:
			_set_timed_frame(progress * windup, actor, clip, 0, contact)
			if camera_zoom > 0.0:
				_director.set_camera(lerpf(0.4, camera_zoom, smoothstep(0.0, 1.0, progress)))
			var advance := progress * progress
			var lift := 0.0
			if motion == "leap":
				advance = clampf((progress - 0.25) / 0.75, 0.0, 1.0)
				lift = 27.0 * sin(PI * advance)
			elif motion == "jab":
				var chamber := 1.0 / contact
				advance = clampf((progress - chamber) / (1.0 - chamber), 0.0, 1.0)
			actor.position = local_origin.lerp(local_destination, advance) - Vector2(0, lift),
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
		if camera_zoom > 0.0:
			timeline.parallel().tween_method(func(v: float) -> void: _director.set_camera(v), 0.4, 0.57, crouch)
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
		var fall := windup - crouch - leap
		_slide(timeline, actor, back, fall, Tween.TRANS_QUAD, Tween.EASE_IN)
		if camera_zoom > 0.0:
			timeline.parallel().tween_method(func(v: float) -> void: _director.set_camera(v), 0.57, camera_zoom, fall)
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
	var body := actor.get_parent() as Node2D
	var local := body.to_local(destination) if body != null else destination
	timeline.tween_property(actor, "position", local, duration).set_trans(curve).set_ease(easing)


func _follow_through(timeline: Tween, actor: AnimatedSprite2D, clip: StringName, contact: int, held := 0.0) -> float:
	var frames := actor.sprite_frames.get_frame_count(clip)
	var seconds := _clip_seconds(actor, clip) - _clip_seconds(actor, clip, contact)
	timeline.tween_method(func(elapsed: float) -> void: _set_timed_frame(elapsed, actor, clip, contact, frames),
		held, seconds, maxf(0.001, seconds - held))
	return maxf(0.001, seconds - held)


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
		parent: CanvasItem, clip: StringName, contact: int, missed: bool, replace_effect := false) -> float:
	var profile := _attack_profile(skill)
	var authored := _timed_clip(actor, clip, profile)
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
	if not replace_effect:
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
		if _flicker_enabled and not (layer == _closeup_root and _reduced_motion):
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
		var staged: AnimatedSprite2D = _cinematic_sources.get(unit)
		var source := _effect_point(staged) if staged != null else _effect_point(unit)
		if layer == _closeup_root and staged == null:
			source = unit.get_global_transform_with_canvas() * unit.to_local(source)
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


func _dress(big: AnimatedSprite2D, unit: AnimatedSprite2D) -> void:
	big.sprite_frames = unit.sprite_frames
	big.set_meta(&"combat_side", unit.get_meta(&"combat_side", unit.flip_h))
	big.set_meta(&"recoil_mass", unit.get_meta(&"recoil_mass", 1.0))
	if unit.has_meta(&"boss_type"):
		big.set_meta(&"boss_type", unit.get_meta(&"boss_type"))
	elif big.has_meta(&"boss_type"):
		big.remove_meta(&"boss_type")
	if unit.has_meta(&"phase_idle"):
		big.set_meta(&"phase_idle", unit.get_meta(&"phase_idle"))
	else:
		big.remove_meta(&"phase_idle")
	big.flip_h = unit.flip_h
	big.modulate = unit.modulate
	big.self_modulate = Color.WHITE
	var idle: StringName = unit.get_meta(&"phase_idle", &"idle")
	var rest := big.sprite_frames.get_frame_texture(idle, 0)
	CharacterArt.place_sprite(big, rest, CharacterArt.silhouette_extent(rest) * unit.scale.x, 0.0)
	var shadow := big.get_node_or_null("GroundShadow") as Sprite2D
	if shadow == null:
		shadow = Sprite2D.new()
		shadow.name = "GroundShadow"
		shadow.show_behind_parent = true
		shadow.texture_filter = CanvasItem.TEXTURE_FILTER_LINEAR
		var material := ShaderMaterial.new()
		material.shader = preload("res://src/presentation/combat_ground_shadow.gdshader")
		shadow.material = material
		big.add_child(shadow)
		var sync := func() -> void:
			shadow.texture = big.sprite_frames.get_frame_texture(big.animation, big.frame)
			shadow.flip_h = big.flip_h
		big.frame_changed.connect(sync)
		big.animation_changed.connect(sync)
	var original_shadow := unit.get_node_or_null("GroundShadow") as Sprite2D
	shadow.visible = original_shadow != null and original_shadow.visible
	shadow.texture = rest
	shadow.flip_h = big.flip_h
	shadow.offset = big.offset
	var slant := 0.18 if big.get_meta(&"combat_side") == "enemy" else -0.18
	shadow.transform = Transform2D(Vector2.RIGHT, Vector2(slant, -0.17), Vector2.ZERO)
	(shadow.material as ShaderMaterial).set_shader_parameter("silhouette_height",
		Vector2(0.0, maxf(1.0, CharacterArt.silhouette(rest).size.y)))
	_play(big, &"idle")


func _opposed(actor: AnimatedSprite2D, target: AnimatedSprite2D) -> bool:
	if actor == null or target == null or actor == target:
		return false
	return actor.get_meta(&"combat_side", actor.flip_h) != target.get_meta(&"combat_side", target.flip_h)


func _ensure_closeup() -> void:
	if _closeup_root != null:
		return
	_director = CINEMATIC_DIRECTOR.new()
	add_child(_director)
	_closeup_root = _director.stage
	_closeup_actor = AnimatedSprite2D.new()
	_closeup_actor.z_index = 4
	_closeup_root.add_child(_closeup_actor)
	_closeup_actor.frame_changed.connect(_sync_tactical_pose)
	_closeup_target = _copy_at(0)


func _sync_tactical_pose() -> void:
	if is_instance_valid(_tactical_actor) and _tactical_actor.animation == _closeup_actor.animation:
		_tactical_actor.set_frame_and_progress(_closeup_actor.frame, _closeup_actor.frame_progress)


func _copy_at(index: int) -> AnimatedSprite2D:
	if _closeup_copies.size() <= index:
		var copy := AnimatedSprite2D.new()
		copy.z_index = 3
		_closeup_root.add_child(copy)
		_closeup_copies.append(copy)
	return _closeup_copies[index]


func _reset_closeup() -> void:
	if _closeup_root == null:
		return
	_director.reset()
	_tactical_actor = null
	for reaction: Tween in _cinematic_reactions:
		reaction.kill()
	_cinematic_reactions.clear()
	_cinematic_sources.clear()
	for copy: AnimatedSprite2D in _closeup_copies:
		copy.hide()
	for effect: CanvasItem in get_tree().get_nodes_in_group(&"combat_skill_fx"):
		if _closeup_root.is_ancestor_of(effect):
			effect.hide()
			effect.queue_free()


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

	if _flicker_enabled and not _reduced_motion:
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
		_flashed_target = target
		_target_color = target.self_modulate
		target.self_modulate = _target_color.lerp(Color(1.0, 0.55, 0.47), 0.55)
	if _shake_enabled and not _reduced_motion and _camera != null:
		_camera_moved = true
		_camera_offset = _camera.offset
		_camera_rotation = _camera.rotation
		_camera_zoom = _camera.zoom
		_camera.offset += Vector2(5, -3) if heavy else Vector2(3, -2)
		_camera.rotation += 0.023 if heavy else 0.015
		_camera.zoom *= 1.04 if heavy else 1.015
	impact_shown.emit(target)


func _float_number(rise: float) -> void:
	if _number != null and not _reduced_motion:
		_number.global_position = _number_origin - Vector2(0, rise)


func _release_hit(target: AnimatedSprite2D) -> void:
	if is_instance_valid(target) and str(target.animation).trim_suffix("_phase_2") in ["hit", "hit_light", "hit_heavy"]:
		_play(target, target.animation)


func _phase_reaction(target: AnimatedSprite2D, reaction: StringName) -> StringName:
	var variant := StringName(str(reaction) + "_phase_2")
	if target.sprite_frames != null and target.get_meta(&"phase_idle", &"idle") == &"idle_phase_2":
		return variant if target.sprite_frames.has_animation(variant) else &"idle"
	return reaction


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
	if event["type"] in ["action_resolved", "boss_cue", "battle_ended"]:
		_clear_boss_clip()
	match event["type"]:
		"battle_ended":
			_reset_closeup()
			for effect: CanvasItem in get_tree().get_nodes_in_group(&"combat_skill_fx"):
				if is_ancestor_of(effect):
					effect.queue_free()
		"action_resolved":
			if is_instance_valid(_lunging_actor):
				_lunging_actor.position = _lunge_origin
				_lunging_actor.flip_h = _lunge_flip
				_lunging_actor = null
			var actor: AnimatedSprite2D = _units.get(event.get("actor_id", ""))
			if actor != null and actor.has_meta(&"boss_type"):
				var transform := CantoBossArt.phase_clip(event.get("skill_id", ""), actor.get_meta(&"boss_type"))
				if not transform.is_empty():
					actor.set_meta(&"phase_idle", CantoBossArt.idle(int(transform["phase"])))
			elif CharacterArt.skill_clip(actor, event.get("skill_id", "")) == &"phase_change":
				actor.set_meta(&"phase_idle", &"idle_phase_2")
			_play(actor, &"idle")
			var receiver: AnimatedSprite2D = _units.get(event.get("target_id", ""))
			if is_instance_valid(receiver) and receiver.animation != &"death":
				_play(receiver, &"idle")
			if _number != null:
				_number.queue_free()
				_number = null
			if _sparks != null:
				_sparks.queue_free()
				_sparks = null
			_reset_camera()
			_reset_flash()
			_reset_closeup()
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
