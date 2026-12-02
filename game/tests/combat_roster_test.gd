extends SceneTree
## V4 roster playback. Optional arguments are capture directory and authoritative High Tide trace.

const REGISTRY := "res://assets/art/characters/combat/registry.json"
const HIGH_TIDE_TRACE := "res://tests/fixtures/cinematic_v4_high_tide.json"
const PHASE_TWO_HP := 1
const STAGES := {"root_mother": "boss_ossuary_well", "moonwatch_beast": "boss_moonwatch",
	"tide_eye_matriarch": "boss_tide_matriarch", "tidewarden": "boss_tidewarden_grotto"}
const FOCUS := ["canto1:tidewarden_crush", "canto1:tide_eye_matriarch_high_tide",
	"canto1:knight_strike", "canto1:repeater_cut"]
const LEGACY := [
	["scout", "strike", "party", "strength", "opponent"],
	["foe", "claw", "enemy", "dexterity", "opponent"],
	["watchman", "watch_cut", "enemy", "strength", "opponent"],
	["warden", "watch_cut", "enemy", "strength", "opponent"],
	["warden", "watch_guard", "enemy", "effect", "ally"],
	["drummer", "watch_cut", "enemy", "strength", "opponent"],
	["drummer", "watch_mend", "enemy", "heal", "ally"],
	["shade", "watch_cut", "enemy", "strength", "opponent"],
	["shade", "watch_push", "enemy", "strength", "opponent"],
]
var output := ""
var authoritative_tide: Array = []
var definitions := {}
var counts := {"actors": {}, "body": 0, "legacy": 0, "reaction_sets": 0}
var failures := 0
var baseline := false


func _initialize() -> void:
	_run.call_deferred()


func _run() -> void:
	var args := OS.get_cmdline_user_args()
	baseline = args.has("--baseline")
	if not args.is_empty():
		output = args[0]
		if DisplayServer.get_name() == "headless" or not DirAccess.dir_exists_absolute(output):
			push_error("Captures require a renderer and an existing directory")
			quit(1)
			return
		root.size = Vector2i(640, 360)
		root.content_scale_size = Vector2i(640, 360)
	var trace_path := args[1] if args.size() > 1 else HIGH_TIDE_TRACE
	var trace: Dictionary = JSON.parse_string(FileAccess.get_file_as_string(trace_path))
	authoritative_tide = trace["events"]
	var base := ProjectSettings.globalize_path("res://").path_join("../content/cantos/canto_01").simplify_path()
	var foes: Dictionary = JSON.parse_string(FileAccess.get_file_as_string(base.path_join("enemies.json")))
	var heroes: Dictionary = JSON.parse_string(FileAccess.get_file_as_string(base.path_join("classes.json")))
	for ability: Dictionary in foes["skills"]:
		definitions[ability["id"]] = ["enemy", ability["kind"], ability["target"]]
	for hero: Dictionary in heroes["classes"] + heroes["prologue"]["kits"]:
		for ability: Dictionary in hero["skills"]:
			definitions[ability["id"]] = ["party", ability["kind"], ability["target"]]
	var registry_path := args[2] if baseline else REGISTRY
	var registry: Dictionary = JSON.parse_string(FileAccess.get_file_as_string(registry_path))
	for entry: Dictionary in registry["art_review"]["integrated"]:
		if str(entry["skill"]).ends_with("_reaction"):
			if not baseline:
				_reactions(entry["character"], entry["phase"])
			continue
		var id := "canto1:" + str(entry["skill"])
		if baseline and id not in FOCUS:
			continue
		var profile: Array = definitions[id]
		await _case(entry["character"], id, entry["phase"], profile, true, entry.get("clip", ""))
	if not baseline:
		for legacy: Array in LEGACY:
			await _case(legacy[0], legacy[1], "base", legacy.slice(2), false)
		_check(counts["actors"].size() == 28, "Every current combat-capable type was exercised")
	print("Roster: ", counts["actors"].size(), " types, ", counts["body"], " captured attack rows, ",
		counts["reaction_sets"], " reaction sets, ", counts["legacy"], " legacy ability paths, ", failures, " failures")
	quit(1 if failures else 0)


func _case(role: String, skill: String, phase: String, profile: Array, authored: bool, expected_clip := "") -> void:
	var arena := RankedArena.new()
	var camera := Camera2D.new()
	var queue := PresentationQueue.new()
	var feedback := CombatFeedback.new()
	var hud_layer := CanvasLayer.new()
	hud_layer.layer = 2
	for element: Node in [arena, camera, queue, feedback, hud_layer]:
		root.add_child(element)
	var hud := preload("res://scenes/ui/ranked_combat_hud.tscn").instantiate() as CombatHud
	hud_layer.add_child(hud)
	camera.position = Vector2(320, 180)
	camera.make_current()
	arena.set_ruins_stage(STAGES.get(role, "ruins_hall"))
	arena.set_lighting(79, 1.0)
	var side: String = profile[0]
	var kind: String = profile[1]
	var targeting: String = profile[2]
	var actor_id := role + "_1" if side == "party" else "foe_" + role
	var target_id := "knight_7" if side == "enemy" else "foe_repeater"
	if targeting in ["ally", "party"]:
		target_id = "knight_7" if side == "party" else "foe_repeater"
	elif targeting == "self":
		target_id = actor_id
	var replay := not authoritative_tide.is_empty() and skill == "canto1:tide_eye_matriarch_high_tide"
	if replay:
		actor_id = authoritative_tide[0]["actor_id"]
		target_id = authoritative_tide[0]["target_id"]
	var actors := [_fighter(actor_id, role, side, 1, 2 if STAGES.has(role) or role == "warden" else 1, phase == "p02")]
	if replay:
		actors.append_array([_fighter("knight_1", "knight", "party", 1), _fighter("rogue_2", "rogue", "party", 2),
			_fighter("barber_surgeon_3", "barber_surgeon", "party", 3), _fighter(target_id, "dustreader", "party", 4)])
	else:
		actors.append(_fighter("knight_7", "knight", "party", 2 if side == "party" else 1))
		var wing := "shellback" if role == "repeater" else "repeater"
		actors.append(_fighter("foe_" + wing, wing, "enemy", (actors[0]["rank_size"] + 1) if side == "enemy" else 1))
	var roster: Array = actors.map(func(fighter: Dictionary) -> String: return fighter["id"])
	var view := {"type": "combat", "frame": "normal", "round": 6 if replay else 1, "active_actor_id": actor_id,
		"light": 79, "turn_order": roster, "intents": [], "combatants": actors, "actions": [],
		"move_target_ids": [], "items": [], "retreat": {"available": true, "chance_percent": 63}}
	_check(arena.present(view) == OK and hud.present(view) == OK, skill + " forms a valid arena")
	var units := arena.sprites()
	var actor := units[actor_id]
	feedback.attach(queue, units, camera)
	feedback.set_closeups_enabled(true)
	feedback.set_flicker_enabled(true)
	feedback.set_shake_enabled(false)
	if authored and not baseline:
		var clip := CharacterArt.skill_clip(actor, skill)
		_check(str(clip) == expected_clip, "%s activates the exact %s clip" % [skill, phase])
		var key := actor.sprite_frames.get_frame_texture(clip, 3) as AtlasTexture
		var material := key.atlas as CanvasTexture
		_check("/characters/combat/" in material.diffuse_texture.resource_path, skill + " loads the V4 body row")
	var delta := -6 if kind in ["strength", "dexterity", "magic"] else (4 if kind == "heal" else 0)
	var events := [{"type": "action_resolved", "actor_id": actor_id, "target_id": target_id,
		"skill_id": skill, "result": "hit", "hp_delta": delta}]
	if replay:
		events = authoritative_tide
	var applied: Array[Dictionary] = []
	var ended := [false]
	var hits := [0]
	feedback.impact_shown.connect(func(_unit: AnimatedSprite2D) -> void: hits[0] += 1)
	queue.event_applied.connect(func(event: Dictionary) -> void: applied.append(event))
	queue.event_applied.connect(arena.apply_event)
	queue.drained.connect(func() -> void: ended[0] = true, CONNECT_ONE_SHOT)
	var frames := {}
	var stress_seen := false
	var pull_departure := -1.0
	var pull_travel := 0.0
	var directory := skill.trim_prefix("canto1:") + "-" + phase
	if not output.is_empty() and authored:
		await RenderingServer.frame_post_draw
		root.get_texture().get_image().save_png(output.path_join(directory + "-tactical.png"))
	queue.enqueue(events)
	for tick in range(210):
		if ended[0]:
			break
		await process_frame
		if feedback._closeup_actor == null or not feedback._director.layer.visible:
			continue
		var frame := feedback._closeup_actor.frame + 1
		var resolved_number := false
		if frame == 4 and (delta != 0 or replay):
			for child: Node in feedback._closeup_root.get_children():
				if child is Label:
					resolved_number = true
					if replay and child.text.ends_with("+3"):
						stress_seen = true
		if replay:
			var receiver: AnimatedSprite2D = feedback._cinematic_sources.get(units[target_id])
			if receiver != null:
				if pull_departure < 0.0:
					pull_departure = receiver.position.x
				pull_travel = maxf(pull_travel, receiver.position.x - pull_departure)
		var first_key := authored and frame in [1, 3, 4, 5, 6] and not frames.has(frame)
		if frame == 4 and (delta != 0 or (replay and not baseline)):
			first_key = first_key and resolved_number
		var sample := authored and tick % (3 if skill in FOCUS else 5) == 0
		if first_key:
			frames[frame] = true
		if not output.is_empty() and (first_key or sample):
			await RenderingServer.frame_post_draw
			var image := root.get_texture().get_image()
			if first_key:
				image.save_png(output.path_join("%s-F%02d.png" % [directory, frame]))
			if sample:
				image.save_png(output.path_join("%s-t%03d.png" % [directory, tick]))
	_check(ended[0] and applied == events and camera.zoom == Vector2.ONE
		and feedback._closeup_actor != null and not feedback._director.layer.visible,
		skill + " restores the camera and applies the event order once")
	if authored:
		_check(frames.size() == 5, skill + " exposes F01/F03/F04/F05/F06")
		if phase == "transition":
			_check(actor.animation == &"idle_phase_2", skill + " ends in the phase-two tactical pose")
		counts["body"] += 1
	else:
		counts["legacy"] += 1
	if replay and not baseline:
		_check(stress_seen and hits[0] == 0, "High Tide shows the authority's +3 Stress and no physical hit")
		_check(pull_travel > 16.0 and arena.unit_position(target_id).x == RankedArena.rank_x("party", 3),
			"High Tide visibly pulls the target toward the caster and keeps the authority's rank")
	if not output.is_empty() and authored:
		await RenderingServer.frame_post_draw
		root.get_texture().get_image().save_png(output.path_join(directory + "-return.png"))
	counts["actors"][role] = true
	for element: Node in [hud_layer, feedback, queue, camera, arena]:
		element.queue_free()
	await process_frame


func _reactions(role: String, phase: String) -> void:
	var frames := PlaceholderArt.enemy_frames(role, true)
	if frames == null:
		frames = CharacterArt.frames(role, true)
	for name: String in ["hit_light", "hit_heavy", "pulled"]:
		var clip := StringName(name + "_phase_2" if phase == "p02" else name)
		_check(frames != null and frames.has_animation(clip), "%s loads %s" % [role, clip])
	counts["reaction_sets"] += 1


func _fighter(id: String, role: String, side: String, rank: int, size := 1, phase_two := false) -> Dictionary:
	return {"id": id, "type_id": role, "side": side, "rank": rank, "rank_size": size,
		"hp": PHASE_TWO_HP if phase_two else 30, "max_hp": 30, "dead": false, "last_breath": false,
		"stress": 24, "statuses": []}


func _check(passed: bool, description: String) -> void:
	if not passed:
		failures += 1
		push_error(description)
