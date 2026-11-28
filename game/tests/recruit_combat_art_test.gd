extends SceneTree
## Exercise every Canto I hire ability through the same presentation queue as the ranked scene.
## Pass an existing directory after -- to save an arena capture for each F04.

const SCENE := preload("res://scenes/ranked_combat.tscn")
const ENEMY := "canto1:ossuary_hound"
const ALLY := "knight_1"
const FLOOR := 244
const CLOSEUP_CHECKS := [&"knight_bash", &"rogue_backstab", &"barber_bonesaw", &"dust_pale_bolt", &"priestess_rod_strike"]

var _failures := 0


func _initialize() -> void:
	_run.call_deferred()


func _run() -> void:
	var args := OS.get_cmdline_user_args()
	var output := args[0] if not args.is_empty() else ""
	if not output.is_empty() and (DisplayServer.get_name() == "headless" or not DirAccess.dir_exists_absolute(output)):
		push_error("Captures require a renderer and an existing directory")
		quit(1)
		return
	if not output.is_empty():
		root.size = Vector2i(640, 360)
	var content: Variant = JSON.parse_string(FileAccess.get_file_as_string("res://../content/cantos/canto_01/classes.json"))
	if not content is Dictionary:
		push_error("Could not load the Canto class kits")
		quit(1)
		return
	var scene := SCENE.instantiate()
	root.add_child(scene)
	await process_frame
	var arena := scene.get_node("Arena") as RankedArena
	var queue := arena.get_node("Queue") as PresentationQueue
	var feedback := arena.get_node("Feedback") as CombatFeedback
	var played := 0
	var checked := 0
	for kit: Dictionary in content["classes"]:
		var role: String = kit["id"].get_slice(":", 1)
		var variants := [1, 2] if role == "knight" else [0, 1, 2]
		for variant: int in variants:
			var base := role.replace("barber_surgeon", "barber")
			var identity := base if variant == 0 else "%s_r%d" % [base, variant]
			var id := "9:%s_%d" % [kit["id"], 2 if variant == 0 else variant + 4]
			var view := {"type": "combat", "frame": "normal", "round": 1, "active_actor_id": id, "light": 76,
				"turn_order": [id, ALLY, ENEMY], "intents": [], "combatants": [
					_fighter(id, "party", 1), _fighter(ALLY, "party", 4), _fighter(ENEMY, "enemy", 1),
				]}
			if not scene.call("_prepare_arena", view):
				_check(false, identity + " enters combat")
				continue
			arena.set_ruins_stage("ruins_hall")
			arena.set_lighting(view["light"], 1.0)
			feedback.set_shake_enabled(false)
			feedback.set_closeups_enabled(false)
			if not output.is_empty():
				(scene.get_node("UI") as CanvasLayer).hide()
			var units := arena.sprites()
			var actor := units[id]
			var art := actor.sprite_frames
			if not _check(CharacterArt.is_combat_art(actor) and art.resource_path.get_file() == identity + ".tres"
					and art == CharacterArt.frames(id, true), identity + " loads its registered combat actor from the persistent ID"):
				continue
			var walk := CharacterArt.frames(id, false)
			var portrait := CharacterArt.decision_portrait(id, 0)
			_check(walk.resource_path.get_file() == art.resource_path.get_file()
				and portrait.atlas.resource_path.get_file() == identity + ".png", identity + " matches the map and portrait variant")
			for pose: StringName in [&"idle", &"guard", &"hit", &"dodge", &"death"]:
				_check(art.has_animation(pose), identity + " has " + str(pose))
			checked += 1
			for skill: Dictionary in kit["skills"]:
				var key: String = skill["id"]
				var clip := CharacterArt.skill_clip(actor, key)
				if not _check(clip == StringName(key.trim_prefix("canto1:")) and art.get_frame_count(clip) == 6
						and CharacterArt.contact_frame(actor, clip) == CharacterArt.SKILL_CONTACT_FRAME,
						identity + " has six keys at F04 for " + key):
					continue
				for frame in 6:
					var tex := art.get_frame_texture(clip, frame)
					_check(tex.get_size() == Vector2(256, 256) and CharacterArt.silhouette(tex).end.y == FLOOR,
						identity + " " + key + " F%02d keeps its 256-pixel cell and foot line" % (frame + 1))
				var target: String = ENEMY if skill["target"] == "opponent" else (id if skill["target"] == "self" else ALLY)
				var attack: bool = target == ENEMY and (skill["percent"] > 0 or skill["roll"][1] > 0)
				var event := {"type": "action_resolved", "actor_id": id, "target_id": target, "skill_id": key,
					"result": "hit", "hp_delta": -3 if attack else 0}
				await _play(queue, actor, units[target], event, clip, identity, output)
				if variant == 1 and attack and clip in CLOSEUP_CHECKS:
					await _check_closeup(queue, feedback, event, clip, output)
				played += 1
			await _defeat(queue, actor, id)
	_check(checked == 14 and played == 87, "Covered four base classes and ten hires across 87 class ability clips")
	print("Godot recruit combat: ", "PASS" if _failures == 0 else "FAIL")
	CantoAudio.for_tree(self).request_quit(0 if _failures == 0 else 1)


func _play(queue: PresentationQueue, actor: AnimatedSprite2D, target: AnimatedSprite2D, event: Dictionary,
		clip: StringName, identity: String, output: String) -> void:
	var frames := []
	var read_frame := func() -> void:
		if actor.animation == clip and actor.frame not in frames:
			frames.append(actor.frame)
	var hit := []
	var read_hit := func() -> void:
		if target.animation == &"hit":
			hit.append(actor.frame)
	actor.animation_changed.connect(read_frame)
	actor.frame_changed.connect(read_frame)
	target.animation_changed.connect(read_hit)
	queue.enqueue([event])
	if not output.is_empty():
		var found := false
		for frame in 150:
			await RenderingServer.frame_post_draw
			if actor.animation == clip and actor.frame == CharacterArt.SKILL_CONTACT_FRAME:
				if event["hp_delta"] >= 0 or not hit.is_empty():
					var file := output.path_join("%s_%s.png" % [identity, clip])
					found = root.get_texture().get_image().save_png(file) == OK
					break
			if not frames.is_empty() and actor.animation == &"idle":
				break
		_check(found, "Saved F04 for " + identity + " " + str(clip))
		if actor.animation == clip:
			await queue.drained
	else:
		await queue.drained
	actor.animation_changed.disconnect(read_frame)
	actor.frame_changed.disconnect(read_frame)
	target.animation_changed.disconnect(read_hit)
	_check(frames == [0, 1, 2, 3, 4, 5] and actor.animation == &"idle", identity + " " + str(clip) + " plays all six poses and recovers")
	if event["hp_delta"] < 0:
		_check(hit == [CharacterArt.SKILL_CONTACT_FRAME], identity + " " + str(clip) + " reacts exactly at F04")


func _check_closeup(queue: PresentationQueue, feedback: CombatFeedback, event: Dictionary,
		clip: StringName, output: String) -> void:
	feedback.set_closeups_enabled(true)
	feedback._ensure_closeup()
	var contact_pose := []
	var position := []
	var receiver := feedback._closeup_target
	var striker := feedback._closeup_actor
	var start := [INF]
	var read_start := func() -> void:
		if striker.animation == clip:
			start[0] = striker.position.x
	striker.animation_changed.connect(read_start)
	var read_contact := func() -> void:
		if receiver.animation in [&"hit", &"hit_light", &"hit_heavy"]:
			contact_pose.append(striker.frame)
			position.append(striker.position.x)
	receiver.animation_changed.connect(read_contact)
	queue.enqueue([event])
	if not output.is_empty():
		var saved := false
		for frame in 150:
			await RenderingServer.frame_post_draw
			if not contact_pose.is_empty():
				saved = root.get_texture().get_image().save_png(output.path_join(str(clip) + "_closeup.png")) == OK
				break
		_check(saved, "Saved close-up F04 for " + str(clip))
		if feedback._director.layer.visible:
			await queue.drained
	else:
		await queue.drained
	receiver.animation_changed.disconnect(read_contact)
	striker.animation_changed.disconnect(read_start)
	var ranged := clip == &"dust_pale_bolt"
	_check(contact_pose == [CharacterArt.SKILL_CONTACT_FRAME] and position.size() == 1 and is_finite(start[0])
		and (is_equal_approx(position[0], start[0]) if ranged else position[0] > start[0]),
		str(clip) + " aligns range and F04 in the close-up")
	feedback.set_closeups_enabled(false)


func _defeat(queue: PresentationQueue, sprite: AnimatedSprite2D, id: String) -> void:
	queue.enqueue([{"type": "unit_died", "unit_id": id}])
	await queue.drained
	_check(sprite.animation == &"death" and not sprite.is_playing()
		and sprite.frame == sprite.sprite_frames.get_frame_count(&"death") - 1, id + " keeps its fallen pose")


func _fighter(id: String, side: String, rank: int) -> Dictionary:
	var entry := {"id": id, "side": side, "rank": rank, "rank_size": 1, "hp": 22, "max_hp": 25, "stress": 0,
		"last_breath": false, "dead": false, "statuses": []}
	if side == "enemy":
		entry["type_id"] = ENEMY
	return entry


func _check(valid: bool, description: String) -> bool:
	if not valid:
		_failures += 1
	print("PASS " if valid else "FAIL ", description)
	return valid
