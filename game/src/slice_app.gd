extends Node2D

const RULES := "p2-rules-v1"

@onready var _room: ExplorationRoom = $ExplorationRoom
@onready var _stage: Node2D = $CombatStage
@onready var _party: AnimatedSprite2D = $CombatStage/Party
@onready var _foe: AnimatedSprite2D = $CombatStage/Foe
@onready var _camera: Camera2D = $CombatStage/Camera
@onready var _feedback: CombatFeedback = $CombatStage/Feedback
@onready var _queue: PresentationQueue = $CombatStage/Queue
@onready var _combat: CombatHud = $Interface/CombatHud
@onready var _explore: ExplorationHud = $Interface/ExplorationHud
@onready var _encounters: HBoxContainer = $Interface/Encounters
@onready var _pass: Button = $Interface/Pass
@onready var _status: Label = $Interface/Status
@onready var _brightness: HSlider = $Interface/Brightness/Slider

var _session: LocalSession
var _content: ContentPresentation
var _versions: Dictionary
var _session_id := ""
var _revision := 0
var _serial := 0
var _busy := false
var _view: Dictionary = {}
var _test_outcome := ""
var _test_enemy := "foe"
var _capture_directory := ""
var _effects := "normal"
var _brightness_value := 1.0
var _playtest_log: PlaytestLog


func _ready() -> void:
	_room.move_requested.connect(_command)
	_combat.command_requested.connect(_command)
	_combat.preview_requested.connect(_query_preview)
	_pass.pressed.connect(_command.bind({"type": "pass_turn"}))
	_brightness.value_changed.connect(_set_brightness)
	_queue.event_applied.connect(_display_combat_event)
	for flag in OS.get_cmdline_user_args():
		if flag.begins_with("--ip1="):
			_test_outcome = flag.trim_prefix("--ip1=")
		if flag.begins_with("--ip1-enemy="):
			_test_enemy = flag.trim_prefix("--ip1-enemy=")
		if flag.begins_with("--ip1-capture="):
			_capture_directory = flag.trim_prefix("--ip1-capture=")
		if flag == "--no-combat-shake":
			GameSettings.set_value("shake", false, false)
		if flag == "--no-combat-flicker":
			GameSettings.set_value("flicker_reduction", true, false)
		if flag.begins_with("--ip1-effects="):
			_effects = flag.trim_prefix("--ip1-effects=")
	_update_combat_speed()
	GameSettings.bus.changed.connect(func(key: String, _value: Variant) -> void:
		if key == "fast_combat":
			_update_combat_speed())
	_start.call_deferred()


func _start() -> void:
	var runtime := get_tree().root.get_node_or_null("LocalRulesRuntime") as LocalRuntime
	if runtime == null:
		_fail(tr("ui.slice.start_exported"))
		return
	var schema_file := OS.get_executable_path().get_base_dir().path_join("contracts/v1/schema.json")
	var wire := WireContract.load_from(schema_file)
	_content = ContentPresentation.load_default()
	if wire == null or _content == null or _content.content_hash != runtime.content_hash:
		_fail(tr("ui.slice.content_mismatch"))
		return
	_room.set_map_character(_content.party_member)
	_session = LocalSession.new(runtime.port, runtime.command_path(), wire)
	add_child(_session)
	_playtest_log = get_tree().root.get_node_or_null("LocalPlaytestLog") as PlaytestLog
	_versions = {"contract": "v1", "rules": RULES, "content": _content.content_hash}
	_session_id = "run-" + Crypto.new().generate_random_bytes(12).hex_encode()
	await _command({"type": "start_run", "scenario_id": "slice"})
	if not _test_outcome.is_empty():
		await _drive_test()


func _new_request(kind: String) -> Dictionary:
	_serial += 1
	return {"type": kind, "request_id": "r-%d" % _serial, "session_id": _session_id, "versions": _versions}


func _command(command: Dictionary) -> void:
	if _session == null or _busy:
		return
	_busy = true
	var request := _new_request("command_request")
	request.merge({"expected_revision": _revision, "idempotency_key": "cmd-%d" % _revision, "command": command})
	var result: Dictionary = await _session.exchange(request)
	var response: Dictionary = result.get("response", {})
	if response.get("request_id") != request["request_id"] or response.get("type") != "command_result":
		_busy = false
		_room.reject_move()
		_fail(_error_text(result))
		return
	var revision := int(response["revision"])
	if revision != _revision + 1:
		_busy = false
		_room.reject_move()
		_fail(tr("ui.error.rules_revision"))
		return
	_revision = revision
	var next: Dictionary = response["view"]
	_log_accepted(command, response["events"], next)
	if next["type"] == "combat" and _view.get("type") != "combat":
		if not _enter_combat(next):
			_busy = false
			_fail(tr("ui.slice.load_combatants"))
			return
	if _stage.visible and not response["events"].is_empty():
		if _queue.enqueue(response["events"]) != OK:
			_busy = false
			_fail(tr("ui.error.presentation_events"))
			return
		if _effects == "skip":
			_queue.skip()
		await _queue.drained
	_present(next)
	_busy = false


func _query_preview(query: Dictionary) -> void:
	if _busy or _session == null:
		return
	var request := _new_request("query_request")
	request["query"] = query
	var result: Dictionary = await _session.exchange(request)
	var response: Dictionary = result.get("response", {})
	if response.get("type") == "preview_result" and response.get("request_id") == request["request_id"]:
		if int(response["revision"]) == _revision:
			_combat.show_preview(response["preview"])


func _present(next: Dictionary) -> void:
	var previous := _view
	_view = next
	_status.text = ""
	match next["type"]:
		"exploration":
			if _room.present(next) != OK or _explore.present(next) != OK:
				_fail(tr("ui.slice.room_layout"))
				return
			_room.set_display_brightness(_brightness_value * _light_factor())
			_sync_encounters(next["encounters"])
			if not _test_outcome.is_empty() and previous.get("room_id") != next["room_id"]:
				print("IP1 ROOM ", next["room_id"], " light=", int(next["light"]))
		"combat":
			if _combat.present(next) != OK:
				_fail(tr("ui.slice.combat_view"))
				return
			_update_hp(next["combatants"])
			_set_brightness(_brightness_value)
		"complete":
			_combat.hide()
			_pass.hide()
			_status.text = "ui.outcome.victory" if next["outcome"] == "victory" else "ui.outcome.defeat"
			$Interface/ReturnToTitle.show()


func _enter_combat(view: Dictionary) -> bool:
	var units: Dictionary[String, AnimatedSprite2D] = {}
	for fighter: Dictionary in view["combatants"]:
		var sprite := _party if fighter["side"] == "party" else _foe
		var frames := _content.sprite_frames(fighter["id"], fighter["side"], true)
		if frames == null:
			return false
		sprite.sprite_frames = frames
		if CharacterArt.is_combat_art(sprite):
			CharacterArt.place_combat(sprite, 90.0, 40.0)
		else:
			sprite.texture_filter = CanvasItem.TEXTURE_FILTER_PARENT_NODE
			sprite.scale = Vector2.ONE
			sprite.offset = Vector2.ZERO
		sprite.play(&"idle")
		units[fighter["id"]] = sprite
	if units.size() != 2 or _feedback.attach(_queue, units, _camera, _effects != "off") != OK:
		return false
	if _combat.attach(_queue, _effects != "off") != OK:
		return false

	_room.hide()
	_room.set_physics_process(false)
	_room.camera.enabled = false
	_explore.hide()
	_encounters.hide()
	_stage.show()
	_camera.enabled = true
	_combat.show()
	_pass.show()
	if not _test_outcome.is_empty():
		print("IP1 COMBAT ", ",".join(units.keys()))
	return true


func _sync_encounters(ids: Array) -> void:
	for child in _encounters.get_children():
		_encounters.remove_child(child)
		child.queue_free()
	for id: String in ids:
		var button := Button.new()
		button.auto_translate_mode = Node.AUTO_TRANSLATE_MODE_DISABLED
		button.text = tr("ui.slice.engage") % Localization.display(id)
		button.pressed.connect(_command.bind({"type": "engage", "encounter_id": id}))
		button.set_meta("encounter_id", id)
		_encounters.add_child(button)


func _update_hp(fighters: Array) -> void:
	for fighter: Dictionary in fighters:
		var label: Label = $CombatStage/PartyHp if fighter["side"] == "party" else $CombatStage/FoeHp
		label.text = "%s   %d / %d" % [Localization.display(fighter["id"]), int(fighter["hp"]), int(fighter["max_hp"])]
		if fighter["last_breath"]:
			label.text += "\n" + tr("ui.combat.last_breath")


func _log_accepted(command: Dictionary, events: Array, view: Dictionary) -> void:
	if _playtest_log == null:
		return
	if command["type"] == "start_run":
		_record("expedition_started", {"run": _session_id})
	var causes: Dictionary = {}
	var shown_intents: Dictionary = {}
	for intent: Dictionary in _view.get("intents", []):
		if intent.has("target_id") and intent.has("skill_id"):
			shown_intents[intent["target_id"]] = intent["skill_id"]
	for event: Dictionary in events:
		match event["type"]:
			"action_resolved":
				if event["result"] != "miss":
					causes[event["target_id"]] = event["skill_id"]
			"last_breath":
				_record("last_breath", {"run": _session_id, "character": event["unit_id"]})
			"unit_died":
				var unit: String = event["unit_id"]
				_record("death", {"run": _session_id, "character": unit,
					"cause": causes.get(unit, "unreported"), "telegraph": shown_intents.get(unit, "unreported"),
					"choice": command["type"]})
	if view["type"] == "complete":
		_record("expedition_outcome", {"run": _session_id, "outcome": view["outcome"]})


func _record(kind: String, data: Dictionary) -> void:
	if _playtest_log == null:
		return
	var result := _playtest_log.record(kind, data)
	if result != OK:
		push_warning("Local playtest log stopped: %s" % error_string(result))
		_playtest_log.queue_free()
		_playtest_log = null


func _display_combat_event(event: Dictionary) -> void:
	if event["type"] == "action_resolved" and not _test_outcome.is_empty():
		print("IP1 ACTION ", event["actor_id"], " ", event["skill_id"], " ", event["result"])


func _light_factor() -> float:
	return lerpf(0.62, 1.0, float(_view.get("light", 100)) / 100.0)


func _set_brightness(value: float) -> void:
	_brightness_value = value
	if _stage.visible:
		var light := value * _light_factor()
		_stage.modulate = Color(light, light, light, 1.0)
	else:
		_room.set_display_brightness(value * _light_factor())


func _error_text(result: Dictionary) -> String:
	var response: Dictionary = result.get("response", {})
	var error: Dictionary = response.get("error", {})
	return tr("ui.error.rules_request") % error.get("code", result.get("transport_error", "invalid_response"))


func _fail(message: String) -> void:
	_status.auto_translate_mode = Node.AUTO_TRANSLATE_MODE_DISABLED
	_status.text = message
	if not _test_outcome.is_empty():
		print("IP1 FAIL ", message)
		get_tree().quit(2)


func _drive_test() -> void:
	await _capture("exploration")
	Input.action_press("walk_run")
	Input.action_press("walk_right")
	var entered := await _wait_for(func() -> bool: return _view.get("room_id") == "crypt" and not _busy, 8000)
	Input.action_release("walk_right")
	Input.action_release("walk_run")
	if not entered:
		_fail(tr("ui.slice.test_rooms"))
		return
	var selected: Button
	for item: Button in _encounters.get_children():
		if item.get_meta("encounter_id") == _test_enemy:
			selected = item
			break
	if selected == null:
		_fail(tr("ui.slice.test_enemy"))
		return
	selected.pressed.emit()
	if not await _wait_for(func() -> bool: return _view.get("type") == "combat" and not _busy, 8000):
		_fail(tr("ui.slice.test_combat"))
		return
	await _capture("combat")

	for turn in range(40):
		if _view.get("type") == "complete":
			break
		if _test_outcome == "defeat":
			_pass.pressed.emit()
		else:
			(_combat.skills.get_child(0) as Button).pressed.emit()
			if not await _wait_for(func() -> bool: return not _combat.preview.text.is_empty(), 3000):
				_fail(tr("ui.error.test_preview"))
				return
			(_combat.targets.get_child(0) as Button).pressed.emit()
		if not await _wait_for(func() -> bool: return not _busy, 10000):
			_fail(tr("ui.error.test_command"))
			return
	if _view.get("outcome") != _test_outcome:
		_fail(tr("ui.error.test_outcome") % [_test_outcome, _view.get("outcome", "none")])
		return
	print("IP1 PASS ", _test_outcome)
	get_tree().quit()


func _capture(name: String) -> void:
	if _capture_directory.is_empty() or DisplayServer.get_name() == "headless":
		return
	await RenderingServer.frame_post_draw
	var file := _capture_directory.path_join(name + ".png")
	var saved := get_viewport().get_texture().get_image().save_png(file)
	if saved != OK:
		_fail(tr("ui.error.test_capture"))


func _wait_for(condition: Callable, timeout: int) -> bool:
	var deadline := Time.get_ticks_msec() + timeout
	while not condition.call():
		if Time.get_ticks_msec() >= deadline:
			return false
		await get_tree().process_frame
	return true

func _update_combat_speed() -> void:
	_queue.set_fast_forward(_effects == "fast" or bool(GameSettings.value("fast_combat")))
