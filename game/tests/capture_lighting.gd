extends SceneTree
## Captures the combat arena in each light band. Run with the renderer and pass an existing output directory after --.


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
	var camera := Camera2D.new()
	root.add_child(arena)
	root.add_child(camera)
	camera.position = Vector2(320, 180)
	camera.make_current()
	var view := {
		"active_actor_id": "knight_1", "intents": [],
		"combatants": [_fighter("knight_1", "party", 1, 2), _fighter("rogue_2", "party", 3, 1),
			_fighter("dustreader_3", "party", 4, 1), _fighter("foe_warden", "enemy", 1, 2), _fighter("foe_shade", "enemy", 3, 1)],
	}
	if arena.present(view) != OK:
		push_error("Could not present the capture view.")
		quit(1)
		return
	for shot: Array in [["bright", 90], ["dim", 60], ["dark", 40], ["pitch", 10]]:
		arena.set_lighting(shot[1], 1.0)
		await create_timer(0.2).timeout
		await RenderingServer.frame_post_draw
		root.get_texture().get_image().save_png(arguments[0].path_join("light-%s.png" % shot[0]))
	quit(0)


func _fighter(id: String, side: String, rank: int, size: int) -> Dictionary:
	return {"id": id, "side": side, "rank": rank, "rank_size": size, "hp": 22, "max_hp": 25,
		"stress": 0, "last_breath": false, "dead": false, "statuses": []}
