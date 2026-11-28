extends SceneTree
## Exercises the prologue guests through the ranked arena and combat presentation queue.
## With a renderer, pass an existing output directory after -- to capture contact poses.

const SCENE := preload("res://scenes/ranked_combat.tscn")
const JULIAN := "canto1:julian"
const ALICE := "canto1:alice"
const ENEMY := "ossuary_hound_1"
const CONTACT := 3

var _failures := 0


func _initialize() -> void:
	_run.call_deferred()


func _run() -> void:
	var args := OS.get_cmdline_user_args()
	var output := args[0] if not args.is_empty() else ""
	var capture := not output.is_empty()
	if capture and (DisplayServer.get_name() == "headless" or not DirAccess.dir_exists_absolute(output)):
		push_error("Captures require a renderer and an existing directory")
		quit(1)
		return
	if capture:
		root.size = Vector2i(640, 360)
	var classes: Variant = JSON.parse_string(FileAccess.get_file_as_string("res://../content/cantos/canto_01/classes.json"))
	if not classes is Dictionary:
		push_error("Could not load the prologue skill kits")
		quit(1)
		return
	var scene := SCENE.instantiate()
	root.add_child(scene)
	await process_frame
	var view := {"type": "combat", "frame": "normal", "round": 1, "active_actor_id": JULIAN, "light": 72,
		"turn_order": [JULIAN, ALICE, ENEMY], "intents": [], "combatants": [
			_fighter(JULIAN, "party", 1), _fighter(ALICE, "party", 2), _fighter(ENEMY, "enemy", 1),
		]}
	if not scene.call("_prepare_arena", view):
		push_error("Could not build the prologue combat view")
		quit(1)
		return
	var arena := scene.get_node("Arena") as RankedArena
	arena.set_ruins_stage("ruins_hall")
	arena.set_lighting(view["light"], 1.0)
	var queue := arena.get_node("Queue") as PresentationQueue
	var feedback := arena.get_node("Feedback") as CombatFeedback
	feedback.set_shake_enabled(false)
	if capture:
		(scene.get_node("UI") as CanvasLayer).hide()
	var units := arena.sprites()
	var count := 0
	_check(RankedArena.short_name(JULIAN) == "Julian" and RankedArena.short_name(ALICE) == "Alice", "Guest labels use their story names")
	for kit: Dictionary in classes["prologue"]["kits"]:
		var id: String = kit["id"]
		if id not in [JULIAN, ALICE]:
			continue
		var actor := units[id]
		var art := actor.sprite_frames
		_check(CharacterArt.is_combat_art(actor) and art == CharacterArt.frames(id + "_2", true), id + " resolves its authored body at runtime")
		for pose: StringName in [&"idle", &"guard", &"hit", &"dodge", &"death"]:
			_check(art.has_animation(pose), id + " has " + str(pose))
		var baseline := actor.global_position.y + (actor.offset.y + 116.0) * actor.scale.y
		_check(is_equal_approx(baseline, actor.global_position.y + 34.0), id + " is registered to the arena floor")
		for skill: Dictionary in kit["skills"]:
			var skill_id: String = skill["id"]
			var clip := CharacterArt.skill_clip(actor, skill_id)
			var contact := CharacterArt.contact_frame(actor, clip)
			var valid := clip == StringName(skill_id.trim_prefix("canto1:")) and art.get_frame_count(clip) == 6 and contact == CONTACT
			_check(valid, skill_id + " resolves a six-frame clip with contact at F04")
			if not valid:
				continue
			for frame in 6:
				var texture := art.get_frame_texture(clip, frame)
				_check(texture.get_size() == Vector2(256, 256) and CharacterArt.silhouette(texture).end.y == 244,
					skill_id + " frame %d keeps the 256-pixel cell and foot baseline" % (frame + 1))
			var opponent: bool = skill["target"] == "opponent"
			var target := ENEMY if opponent else (ALICE if id == JULIAN else JULIAN)
			var event := {"type": "action_resolved", "actor_id": id, "target_id": target, "skill_id": skill_id,
				"result": "hit", "hp_delta": -4 if opponent else (4 if skill_id == "canto1:alice_healing" else 0)}
			await _play(queue, feedback, actor, units[target], event, clip, false, output)
			if opponent:
				await _play(queue, feedback, actor, units[target], event, clip, true, output)
			count += 1
	for id: String in [JULIAN, ALICE]:
		var actor := units[id]
		queue.enqueue([{"type": "unit_died", "unit_id": id}])
		await queue.drained
		_check(actor.animation == &"death" and actor.frame == actor.sprite_frames.get_frame_count(&"death") - 1 and not actor.is_playing(), id + " holds its own fallen pose")
	_check(count == 8, "Covered all eight canonical prologue guest skills")
	print("Godot Canto guest combat: ", "PASS" if _failures == 0 else "FAIL")
	CantoAudio.for_tree(self).request_quit(0 if _failures == 0 else 1)


func _play(queue: PresentationQueue, feedback: CombatFeedback, actor: AnimatedSprite2D, target: AnimatedSprite2D,
		event: Dictionary, clip: StringName, closeup: bool, output: String) -> void:
	feedback.set_closeups_enabled(closeup)
	var visited := []
	var read_frame := func() -> void:
		if actor.animation == clip and actor.frame not in visited:
			visited.append(actor.frame)
	actor.animation_changed.connect(read_frame)
	actor.frame_changed.connect(read_frame)
	var hit := []
	var receiver := target
	if closeup:
		feedback._ensure_closeup()
		receiver = feedback._closeup_target
	var read_hit := func() -> void:
		if receiver.animation in [&"hit", &"hit_light", &"hit_heavy"]:
			hit.append(actor.frame)
			if closeup:
				hit.append(feedback._closeup_actor.frame)
	receiver.animation_changed.connect(read_hit)
	queue.enqueue([event])
	await process_frame
	read_frame.call()
	if not output.is_empty():
		# Only save a view where the contact pose and, for strikes, the actual hit are both on screen.
		for sample in 130:
			await RenderingServer.frame_post_draw
			if actor.animation == clip and actor.frame == CONTACT and (event["hp_delta"] >= 0 or not hit.is_empty()):
				var file := output.path_join(str(clip) + ("_closeup.png" if closeup else ".png"))
				_check(root.get_texture().get_image().save_png(file) == OK, "Saved " + file.get_file())
				break
			if actor.animation == &"idle":
				_check(false, "Could not capture the F04 pose for " + str(clip))
				break
	await queue.drained
	actor.animation_changed.disconnect(read_frame)
	actor.frame_changed.disconnect(read_frame)
	receiver.animation_changed.disconnect(read_hit)
	_check(visited == [0, 1, 2, 3, 4, 5] and actor.animation == &"idle", str(clip) + " shows all six frames and returns to idle " + str(visited))
	if event["hp_delta"] < 0:
		_check(hit == ([CONTACT, CONTACT] if closeup else [CONTACT]), str(clip) + " target reacts on F04" + (" in the close-up" if closeup else " in the arena"))


func _fighter(id: String, side: String, rank: int) -> Dictionary:
	var entry := {"id": id, "side": side, "rank": rank, "rank_size": 1, "hp": 22, "max_hp": 25, "stress": 0,
		"last_breath": false, "dead": false, "statuses": []}
	if side == "enemy":
		entry["type_id"] = "canto1:ossuary_hound"
	return entry


func _check(valid: bool, description: String) -> void:
	if not valid:
		_failures += 1
	print("PASS " if valid else "FAIL ", description)
