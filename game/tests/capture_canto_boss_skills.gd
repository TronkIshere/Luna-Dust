extends SceneTree
## The normal ranked combat HUD and queue consume command-by-command authority replies.

const SCENE := preload("res://scenes/ranked_combat.tscn")
var _covered := {}
var _cue_title: Label
var _replay: Node
var _queue: PresentationQueue
var _arena: RankedArena
var _boss_id := ""


func _initialize() -> void:
	_record.call_deferred()


func _record() -> void:
	var args := OS.get_cmdline_user_args()
	if args.size() < 2 or args.size() > 3:
		_fail("Expected a boss authority trace, v2 schema and optional --closeups")
		return
	var wire := WireContract.load_from(args[1])
	var takes: Variant = JSON.parse_string(FileAccess.get_file_as_string(args[0]))
	if wire == null or not takes is Array or takes.is_empty():
		_fail("Missing valid authority combat takes")
		return
	Localization.set_language("vi", false)
	GameSettings.set_value("brightness", 1.12, false)
	GameSettings.set_value("closeups", "--closeups" in args, false)
	GameSettings.set_value("shake", false, false)
	GameSettings.set_value("reduced_combat_motion", false, false)
	root.size = Vector2i(640, 360)
	for take: Dictionary in takes:
		_boss_id = "foe_" + str(take["boss"])
		_replay = SCENE.instantiate()
		root.add_child(_replay)
		await process_frame
		_queue = _replay.get_node("Arena/Queue") as PresentationQueue
		_arena = _replay.get_node("Arena") as RankedArena
		var feedback := _arena.get_node("Feedback") as CombatFeedback
		var hud := _replay.get_node("UI/CombatHud") as CombatHud
		hud.attach(_queue, true, _arena.show_status_tick)
		_cue_title = Label.new()
		_cue_title.position = Vector2(10, 66)
		_cue_title.size = Vector2(620, 21)
		_cue_title.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
		_cue_title.add_theme_font_size_override("font_size", 15)
		_cue_title.add_theme_color_override("font_color", Color("#e8ce9c"))
		_cue_title.mouse_filter = Control.MOUSE_FILTER_IGNORE
		_replay.get_node("UI").add_child(_cue_title)
		feedback.skill_cue_shown.connect(_label_skill)
		for response: Dictionary in take["replies"]:
			if not wire.valid_response(response):
				_fail("Invalid authority response in capture")
				return
			var view: Dictionary = response["view"]
			var events: Array = response["events"]
			if _replay.get("_view").is_empty():
				_sync(view, hud)
				_arena.queue_redraw()
				_replay._audio.combat(view, events)
			var selected := _select_cut(events)
			var start := Engine.get_process_frames()
			_queue.set_fast_forward(false)
			if not selected.is_empty():
				_cue_title.text = Localization.display(selected["skill_id"])
				var already := _replay.get("_view") as Dictionary
				if already.get("type") == "combat":
					_sync(already, hud)
				await create_timer(0.2).timeout
			if not events.is_empty():
				if _queue.enqueue(events) != OK:
					_fail("The real combat presentation rejected an event")
					return
				if selected.is_empty():
					_queue.skip()
				await _queue.drained
			if view["type"] == "combat":
				_sync(view, hud)
			if not selected.is_empty():
				_cue_title.text = Localization.display(selected["skill_id"])
				await create_timer(0.42).timeout
				print("BOSS_CUT|", start, "|", Engine.get_process_frames(), "|", selected["skill_id"], "|",
					selected.get("cue", "action"))
		_replay._audio.result({"outcome": "victory"})
		root.remove_child(_replay)
		_replay.queue_free()
		await process_frame
	print("BOSS_CAPTURE_PASS ", _boss_id, " labeled cuts=", _covered.size())
	await create_timer(0.65).timeout
	quit()


func _sync(view: Dictionary, hud: CombatHud) -> void:
	if not _replay._prepare_arena(view) or hud.present(view) != OK:
		_fail("Ranked arena or HUD rejected the authority's combat formation")
		return
	_replay.set("_view", view)
	_replay.get_node("UI/Status").text = ""
	_replay._update_light()


func _label_skill(skill: String, actor: AnimatedSprite2D) -> void:
	if actor != null and actor.has_meta(&"boss_type"):
		_cue_title.text = Localization.display(skill)


func _select_cut(events: Array) -> Dictionary:
	var pick := {}
	for event: Dictionary in events:
		if event.get("actor_id") != _boss_id:
			continue
		if event["type"] == "action_resolved":
			var key: String = event["skill_id"]
			if not _covered.has(key):
				_covered[key] = true
				pick = event
		if event["type"] == "boss_cue" and event["cue"] not in ["phase_cancel", "empty", "stun"]:
			var key := "%s/%s" % [event["skill_id"], event["cue"]]
			if not _covered.has(key):
				_covered[key] = true
				if pick.is_empty():
					pick = event
	return pick


func _fail(message: String) -> void:
	push_error(message)
	quit(1)
