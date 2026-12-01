extends SceneTree
## Run at --fixed-fps 60. An optional output directory enables rendered evidence.

const STAGES := {
	"canto1:root_mother": "boss_ossuary_well",
	"canto1:moonwatch_beast": "boss_moonwatch",
	"canto1:tide_eye_matriarch": "boss_tide_matriarch",
	"canto1:tidewarden": "boss_tidewarden_grotto",
}
const SHOWCASE := {
	"canto1:root_mother": "root_mother_entangle",
	"canto1:moonwatch_beast": "moonwatch_beast_pounce",
	"canto1:tide_eye_matriarch": "tide_eye_matriarch_wake_eyes",
	"canto1:tidewarden": "tidewarden_crush",
	"canto1:ossuary_hound": "ossuary_hound_leap",
	"canto1:repeater": "repeater_cut",
	"canto1:tide_caller": "tide_caller_conch",
	"canto1:dust_root": "dust_root_entwine",
	"canto1:lamp_keeper": "lamp_keeper_flare",
	"canto1:crystal_sentinel": "crystal_sentinel_hammer",
	"canto1:tide_eye": "tide_eye_bite",
	"canto1:maddened_merfolk": "maddened_merfolk_lunge",
	"canto1:shellback": "shellback_withdraw",
	"canto1:dust_drowned_miner": "dust_drowned_miner_pick",
	"canto1:knight": "knight_strike",
	"canto1:rogue": "rogue_backstab",
	"canto1:dustreader": "dust_pale_bolt",
}
const KNIGHT := "knight_1"
const BACK_RANK := "knight_2"
const BOSS_CLOSEUPS := {
	"canto1:root_mother": "root_mother_entangle",
	"canto1:moonwatch_beast": "moonwatch_beast_pounce",
	"canto1:tide_eye_matriarch": "tide_eye_matriarch_bite",
	"canto1:tidewarden": "tidewarden_crush",
}
var output := ""
var failures := 0
var tested := 0
var variants := 0
var heroes := 0


func _initialize() -> void:
	_run.call_deferred()


func _run() -> void:
	var args := OS.get_cmdline_user_args()
	if not args.is_empty():
		output = args[0]
		if DisplayServer.get_name() == "headless" or not DirAccess.dir_exists_absolute(output):
			push_error("Enemy combat captures need rendering and an existing directory.")
			quit(1)
			return
		root.size = Vector2i(640, 360)
		root.content_scale_size = Vector2i(640, 360)
	var path := ProjectSettings.globalize_path("res://").path_join("../content/cantos/canto_01/enemies.json").simplify_path()
	var pack: Dictionary = JSON.parse_string(FileAccess.get_file_as_string(path))
	var definitions := {}
	for skill: Dictionary in pack["skills"]:
		definitions[skill["id"]] = skill
	for enemy: Dictionary in pack["enemies"]:
		await _check_enemy(enemy, definitions)
	var approved := CantoBossArt.catalog()
	var count := 0
	for id: String in definitions:
		var skill := CantoBossArt.clip(id)
		if skill.has("frames"):
			var body: Dictionary = skill["layers"]["main"]["body"]
			var texture := load(CantoBossArt.DIRECTORY + body["file"]) as Texture2D
			_check(texture != null and int(skill["contacts"][0]) < int(skill["frames"]), id + " has registered approved cels")
			count += 1
	_check(count == 40, "Thirty-nine approved boss skills and the second tide pulse are registered")
	for id: String in approved["characters"]:
		var frames := PlaceholderArt.enemy_frames(id, true)
		for phase: String in approved["characters"][id]["transitions"]:
			_check(frames.get_frame_count(StringName(phase.trim_prefix("canto1:"))) == 16, phase + " has sixteen cels")
	_check(variants == 8, "All shared boss skills retain separate phase-two art")
	print("Enemy choreography: ", tested, " skills, ", variants, " phase variants, ", failures, " failures")
	var roster: Dictionary = JSON.parse_string(FileAccess.get_file_as_string(path.get_base_dir().path_join("classes.json")))
	for hero: Dictionary in roster["classes"] + roster["prologue"]["kits"]:
		await _check_hero(hero)
	_check(heroes == 43, "All forty-three hero skills use six keys")
	print("Hero choreography: ", heroes, " skills, ", failures, " failures")
	quit(1 if failures else 0)


func _check_enemy(enemy: Dictionary, definitions: Dictionary) -> void:
	var id: String = enemy["id"]
	var actor_id := "foe_" + id
	var boss: bool = enemy["kind"] == "boss"
	var arena := RankedArena.new()
	var queue := PresentationQueue.new()
	var feedback := CombatFeedback.new()
	root.add_child(arena)
	root.add_child(queue)
	root.add_child(feedback)
	arena.set_ruins_stage(STAGES.get(id, "ruins_hall"))
	arena.set_lighting(79, 1.0)
	var ally_id := "foe_canto1:tide_eye_2"
	var knight := _fighter(KNIGHT, "knight", "party", 1, 1)
	knight["statuses"] = [{"status_id": "blight", "remaining": 2, "stacks": 1}]
	arena.present({"combatants": [
		knight,
		_fighter(BACK_RANK, "knight", "party", 4, 1),
		_fighter(actor_id, id, "enemy", 1, int(enemy["size"])),
		_fighter(ally_id, "canto1:tide_eye", "enemy", int(enemy["size"]) + 1, 1),
	], "intents": []})
	var units := arena.sprites()
	feedback.attach(queue, units, null)
	feedback.set_closeups_enabled(false)
	feedback.set_shake_enabled(false)
	feedback.set_flicker_enabled(true)
	var actor := units[actor_id]
	var skills: Array = enemy.get("skills", []).duplicate()
	for phase: Dictionary in enemy.get("phases", []):
		if phase.has("tell"):
			skills.append(phase["tell"])
		for skill: String in phase["skills"]:
			if skill not in skills:
				skills.append(skill)
	for skill: String in skills:
		var profile := PlaceholderArt.enemy_action(skill)
		if not profile.has("timing_ms"):
			continue
		var definition: Dictionary = definitions[skill]
		var front: bool = definition["target_ranks"].any(func(rank: Variant) -> bool: return int(rank) == 1)
		var target := KNIGHT if front else BACK_RANK
		if definition["target"] == "self":
			target = actor_id
		elif definition["target"] == "ally":
			target = ally_id
		await _check_action(queue, feedback, actor, actor_id, skill, target, definition["kind"], PlaceholderArt.enemy_action(skill))
		tested += 1
	if boss:
		for skill: String in skills:
			var profile := PlaceholderArt.enemy_action(skill)
			if not profile.has("phase_two_row"):
				continue
			var variant := CharacterArt.skill_clip(actor, skill)
			_check(str(variant).ends_with("_phase_2") and actor.sprite_frames.get_frame_count(variant) == 6,
				skill + " uses separate phase-two keys")
			var definition: Dictionary = definitions[skill]
			var target := actor_id if definition["target"] == "self" else KNIGHT
			await _check_action(queue, feedback, actor, actor_id, skill, target, definition["kind"], profile)
			variants += 1
		await _check_closeup(queue, feedback, actor_id, BOSS_CLOSEUPS[id])
	for node: Node in [feedback, queue, arena]:
		node.queue_free()
	await process_frame


func _check_action(queue: PresentationQueue, feedback: CombatFeedback, actor: AnimatedSprite2D, actor_id: String,
		skill: String, target: String, kind: String, profile: Dictionary) -> void:
	var clip := CharacterArt.skill_clip(actor, skill)
	var count := actor.sprite_frames.get_frame_count(clip)
	_check(str(clip).trim_suffix("_phase_2") == str(profile.get("clip", "")) and count == 6
		and int(profile["contact"]) == 3, skill + " uses six keys and F04")
	for i in count:
		var duration := actor.sprite_frames.get_frame_duration(clip, i) / actor.sprite_frames.get_animation_speed(clip)
		_check(is_equal_approx(duration, float(profile["timing_ms"][i]) / 1000.0), "%s uses timing for F0%d" % [skill, i + 1])
	var seen := {}
	var state := {"done": false, "cue": -1, "rendered": false, "frame": 0}
	var began := actor.global_position
	var track := func() -> void:
		if actor.animation == clip:
			seen[actor.frame] = true
	var cue := func(id: String, sprite: AnimatedSprite2D) -> void:
		if id == skill and sprite == actor:
			state["cue"] = sprite.frame
			if profile["motion"] == "hold":
				_check(sprite.global_position.is_equal_approx(began), skill + " stays planted")
	var end := func() -> void: state["done"] = true
	actor.frame_changed.connect(track)
	feedback.skill_cue_shown.connect(cue)
	queue.drained.connect(end, CONNECT_ONE_SHOT)
	var delta := -4 if kind in ["strength", "dexterity", "magic"] else (3 if kind == "heal" else 0)
	queue.enqueue([{"type": "action_resolved", "actor_id": actor_id, "target_id": target,
		"skill_id": skill, "result": "hit", "hp_delta": delta}])
	await process_frame
	track.call()
	var name := skill.trim_prefix("canto1:")
	var record := name in SHOWCASE.values() or clip == &"phase_change"
	if str(clip).ends_with("_phase_2"):
		name += "_phase_2"
		record = false
	for unused in range(150):
		if state["done"]:
			break
		if output.is_empty():
			await process_frame
			continue
		await RenderingServer.frame_post_draw
		var has_cue: bool = int(state["cue"]) >= 0 and not state["rendered"]
		if has_cue or (record and int(state["frame"]) % 2 == 0):
			var image := root.get_texture().get_image()
			if has_cue:
				state["rendered"] = image.save_png(output.path_join(name + "_cue.png")) == OK
			if record and int(state["frame"]) % 2 == 0:
				image.save_png(output.path_join("%s-%02d.png" % [name, int(state["frame"]) / 2]))
		state["frame"] = int(state["frame"]) + 1
	actor.frame_changed.disconnect(track)
	feedback.skill_cue_shown.disconnect(cue)
	_check(state["done"] and int(state["cue"]) == int(profile.get("contact", -1)) and seen.size() == count,
		"%s plays %d/%d frames and cues at frame %d" % [skill, seen.size(), count, int(state["cue"]) + 1])
	_check(actor.global_position.is_equal_approx(began), skill + " restores its formation position")
	if clip == &"phase_change":
		_check(actor.animation == &"idle_phase_2", skill + " settles into phase two")
	if not output.is_empty():
		_check(state["rendered"], skill + " rendered at its cue")


func _check_hero(hero: Dictionary) -> void:
	var arena := RankedArena.new()
	var queue := PresentationQueue.new()
	var feedback := CombatFeedback.new()
	for node: Node in [arena, queue, feedback]:
		root.add_child(node)
	arena.set_ruins_stage("ruins_hall")
	arena.set_lighting(79, 1.0)
	var actor_id := str(hero["id"]).trim_prefix("canto1:") + "_1"
	var enemy := "foe_canto1:repeater"
	arena.present({"combatants": [
		_fighter(actor_id, hero["id"], "party", 1, 1),
		_fighter(BACK_RANK, "knight", "party", 4, 1),
		_fighter(enemy, "canto1:repeater", "enemy", 1, 1),
	], "intents": []})
	var units := arena.sprites()
	feedback.attach(queue, units, null)
	feedback.set_closeups_enabled(false)
	feedback.set_shake_enabled(false)
	feedback.set_flicker_enabled(true)
	for ability: Dictionary in hero["skills"]:
		var skill: String = ability["id"]
		var target := actor_id if ability["target"] == "self" else (enemy if ability["target"] == "opponent" else BACK_RANK)
		await _check_action(queue, feedback, units[actor_id], actor_id, skill, target, ability["kind"], UiArt.attack(skill))
		heroes += 1
	for node: Node in [feedback, queue, arena]:
		node.queue_free()
	await process_frame


func _check_closeup(queue: PresentationQueue, feedback: CombatFeedback, actor_id: String, skill: String) -> void:
	feedback.set_closeups_enabled(true)
	var cues := []
	var seen := {}
	var cue := func(id: String, sprite: AnimatedSprite2D) -> void:
		if id == skill and sprite == feedback._closeup_actor:
			cues.append(sprite.frame)
	feedback.skill_cue_shown.connect(cue)
	var target := BACK_RANK if skill == "moonwatch_beast_pounce" else KNIGHT
	queue.enqueue([{"type": "action_resolved", "actor_id": actor_id, "target_id": target,
		"skill_id": skill, "result": "hit", "hp_delta": -4}])
	await process_frame
	var actor := feedback._closeup_actor
	seen[actor.frame] = true
	var track := func() -> void: seen[actor.frame] = true
	actor.frame_changed.connect(track)
	await queue.drained
	actor.frame_changed.disconnect(track)
	feedback.skill_cue_shown.disconnect(cue)
	_check(cues == [int(PlaceholderArt.enemy_action(skill)["contact"])] and seen.size() == 6,
		skill + " plays all six keys and cues in close-up")


func _fighter(id: String, type: String, side: String, rank: int, size: int) -> Dictionary:
	return {"id": id, "type_id": type, "side": side, "rank": rank, "rank_size": size,
		"hp": 24, "max_hp": 24, "dead": false, "statuses": []}


func _check(result: bool, message: String) -> void:
	print("PASS " if result else "FAIL ", message)
	if not result:
		failures += 1
