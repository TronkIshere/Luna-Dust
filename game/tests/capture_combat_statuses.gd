extends SceneTree
## Run with the renderer, then pass the existing output directory after --.


func _initialize() -> void:
	_capture.call_deferred()


func _capture() -> void:
	var arguments := OS.get_cmdline_user_args()
	if arguments.size() != 1 or not DirAccess.dir_exists_absolute(arguments[0]):
		push_error("Pass one existing capture directory after --.")
		quit(1)
		return

	var app := (load("res://scenes/slice_app.tscn") as PackedScene).instantiate()
	app.set_script(null)
	root.add_child(app)
	root.size = Vector2i(640, 360)
	var room := app.get_node("ExplorationRoom") as ExplorationRoom
	room.hide()
	room.set_physics_process(false)
	room.camera.enabled = false
	app.get_node("Interface/ExplorationHud").hide()
	app.get_node("Interface/Encounters").hide()
	app.get_node("Interface/Pass").show()

	var stage := app.get_node("CombatStage") as Node2D
	stage.show()
	(stage.get_node("Camera") as Camera2D).enabled = true
	var party := stage.get_node("Party") as AnimatedSprite2D
	party.sprite_frames = CharacterArt.KNIGHT_COMBAT
	CharacterArt.place_combat(party, 78.0, 34.0)
	party.play(&"idle")
	var enemy := stage.get_node("Foe") as AnimatedSprite2D
	enemy.sprite_frames = PhaseArt.frames("repeater", "enemies", true)
	enemy.scale = Vector2.ONE * 0.66
	enemy.play(&"idle")

	var fixture: Dictionary = JSON.parse_string(
		FileAccess.get_file_as_string("res://tests/fixtures/combat_hud_v0.json"))
	var view: Dictionary = fixture["view"]
	var scout: Dictionary = view["combatants"][0]
	var queue := stage.get_node("Queue") as PresentationQueue
	var hud := app.get_node("Interface/CombatHud") as CombatHud
	hud.attach(queue, false)
	hud.preview_requested.connect(func(_query: Dictionary) -> void: hud.show_preview(fixture["preview"]))
	hud.show()
	(stage.get_node("FoeHp") as Label).text = "foe  12 / 12"
	var scout_hp := stage.get_node("PartyHp") as Label

	for status: String in ["bleed", "blight", "stun", "mark", "weaken", "blind", "guard", "taunt", "last_breath"]:
		var last_breath := status == "last_breath"
		var visible_status := {"status_id": status, "remaining": 2}
		scout["hp"] = 0 if last_breath else 16
		scout["last_breath"] = last_breath
		scout["statuses"] = [] if last_breath else [visible_status]
		scout_hp.text = "scout  %d / 16" % int(scout["hp"])
		hud.present(view)
		(hud.skills.get_child(0) as Button).pressed.emit()
		var event := {"type": "last_breath", "unit_id": "scout"} if last_breath else {
			"type": "status_applied", "unit_id": "scout", "status": visible_status,
		}
		queue.enqueue([event])
		await queue.drained
		await process_frame
		await RenderingServer.frame_post_draw
		var image := root.get_texture().get_image()
		if image == null or image.save_png(arguments[0].path_join(status + ".png")) != OK:
			push_error("Could not capture " + status)
			quit(1)
			return
		print("CAPTURE ", status)
	quit(0)
