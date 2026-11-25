extends SceneTree
## Captures the attack close-up mid-impact for a party attack and an enemy attack.
## Run with the renderer (not --headless) and pass an existing output directory after --.


func _initialize() -> void:
	_capture.call_deferred()


func _capture() -> void:
	var arguments := OS.get_cmdline_user_args()
	if arguments.size() != 1 or not DirAccess.dir_exists_absolute(arguments[0]):
		push_error("Pass one existing capture directory after --.")
		quit(1)
		return
	root.size = Vector2i(640, 360)
	var arena := RankedArena.new()
	var queue := PresentationQueue.new()
	var camera := Camera2D.new()
	var feedback := CombatFeedback.new()
	for node: Node in [arena, queue, camera, feedback]:
		root.add_child(node)
	camera.position = Vector2(320, 180)
	camera.make_current()
	var view := {
		"type": "combat", "frame": "normal", "round": 1, "active_actor_id": "knight_1", "light": 70,
		"turn_order": ["knight_1", "foe_warden"],
		"combatants": [_fighter("knight_1", "party", 1, 2), _fighter("foe_warden", "enemy", 1, 2)],
		"intents": [], "actions": [], "move_target_ids": [], "items": [], "retreat": {"available": false},
	}
	if arena.present(view) != OK or feedback.attach(queue, arena.sprites(), camera) != OK:
		push_error("Could not present the capture view.")
		quit(1)
		return
	for shot: Array in [["party-attack", "knight_1", "foe_warden"], ["enemy-attack", "foe_warden", "knight_1"]]:
		queue.enqueue([{"type": "action_resolved", "actor_id": shot[1], "skill_id": "strike", "target_id": shot[2],
			"result": "hit", "hp_delta": -6}])
		await create_timer(0.27).timeout
		await RenderingServer.frame_post_draw
		root.get_texture().get_image().save_png(arguments[0].path_join("closeup-%s.png" % shot[0]))
		await queue.drained
	quit(0)


func _fighter(id: String, side: String, rank: int, size: int) -> Dictionary:
	return {"id": id, "side": side, "rank": rank, "rank_size": size, "hp": 22, "max_hp": 25,
		"stress": 0, "last_breath": false, "dead": false, "statuses": []}
