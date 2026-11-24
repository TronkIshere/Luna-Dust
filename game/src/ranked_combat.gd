extends Node2D
## Rank placement and choices display the Java v2 response. The client submits intent only.

const VERSIONS := {"contract": "v2", "rules": "p3", "content": "p3"}
const ROLES := {
	"knight": "Knight", "knight_heavy": "Heavy Knight", "rogue": "Rogue",
	"barber_surgeon": "Barber-Surgeon", "dustreader": "Dustreader",
}
const SCENARIOS := ["watch_post", "sealed_watch"]

@onready var _arena: RankedArena = $Arena
@onready var _camera: Camera2D = $Arena/Camera
@onready var _queue: PresentationQueue = $Arena/Queue
@onready var _feedback: CombatFeedback = $Arena/Feedback
@onready var _hud: CombatHud = $UI/CombatHud
@onready var _status: Label = $UI/Status
@onready var _brightness: HSlider = $UI/Brightness/Slider
@onready var _scenario: OptionButton = %Scenario
@onready var _roles: VBoxContainer = %Roles
@onready var _roster: VBoxContainer = %Roster
@onready var _start_button: Button = %Start
@onready var _pass: Button = $UI/Pass

var _session: LocalSession
var _session_id := ""
var _revision := 0
var _request_sequence := 0
var _party: Array[String] = ["knight", "rogue", "barber_surgeon", "dustreader"]
var _view: Dictionary = {}
var _busy := false
var _test_requested := false
var _test_failed := false
var _test_file := ""
var _capture_directory := ""


func _ready() -> void:
	_hud.command_requested.connect(_command)
	_hud.preview_requested.connect(_preview)
	_hud.retreat_requested.connect(_command.bind({"type": "retreat"}))
	_hud.targets_changed.connect(_arena.set_targets)
	_hud.shake.toggled.connect(_feedback.set_shake_enabled)
	_hud.flicker.toggled.connect(_feedback.set_flicker_enabled)
	_arena.fighter_selected.connect(_hud.select_target)
	_pass.pressed.connect(_command.bind({"type": "pass_turn"}))
	_brightness.value_changed.connect(_update_light.unbind(1))
	_start_button.pressed.connect(_enter)
	$UI/Result/Again.pressed.connect(_show_setup)
	$UI/Result/Title.pressed.connect(_go_to_title)
	%Leave.pressed.connect(_go_to_title)
	_queue.event_applied.connect(_arena.apply_event)
	_queue.event_applied.connect(_test_event)
	for flag in OS.get_cmdline_user_args():
		if flag.begins_with("--p3-combat="):
			_test_requested = true
			_test_file = flag.trim_prefix("--p3-combat=")
		if flag.begins_with("--p3-capture="):
			_capture_directory = flag.trim_prefix("--p3-capture=")
		if flag == "--no-combat-shake":
			_hud.shake.button_pressed = false
		if flag == "--no-combat-flicker":
			_hud.flicker.button_pressed = false
	_queue.set_fast_forward(_test_requested and _capture_directory.is_empty())
	_start.call_deferred()


func _start() -> void:
	var runtime := get_tree().root.get_node_or_null("LocalRulesRuntime") as LocalRuntime
	var schema := OS.get_executable_path().get_base_dir().path_join("contracts/v2/schema.json")
	var wire := WireContract.load_from(schema)
	if runtime == null or wire == null:
		_fail("Open Ranked Combat from an exported game with bundled rules v2.")
		_start_button.disabled = true
		return
	_session = LocalSession.new(runtime.port, runtime.command_path("v2"), wire)
	add_child(_session)
	if _hud.attach(_queue) != OK:
		_fail("Could not initialize battle controls.")
		return
	_setup_roster()
	if _test_requested:
		await _drive_test()


func _setup_roster() -> void:
	_scenario.add_item("Watch Post")
	_scenario.add_item("Sealed Watch")
	_scenario.select(0)
	for role: String in ROLES:
		var button := Button.new()
		button.text = "+  " + ROLES[role] + ("  ·  2 ranks" if _size_of(role) == 2 else "")
		button.set_meta("role_id", role)
		button.pressed.connect(_add_role.bind(role))
		_roles.add_child(button)
	_update_roster()


func _go_to_title() -> void:
	get_tree().change_scene_to_file("res://scenes/boot.tscn")


func _show_setup() -> void:
	_arena.reset()
	_arena.hide()
	_hud.hide()
	_pass.hide()
	$UI/Result.hide()
	$UI/Brightness.hide()
	_status.text = ""
	_view.clear()
	$UI/Setup.show()
	_update_roster()


func _add_role(role: String) -> void:
	if not _busy and _occupied_ranks() + _size_of(role) <= 4:
		_party.append(role)
		_update_roster()


func _remove_role(index: int) -> void:
	if not _busy and index >= 0 and index < _party.size():
		_party.remove_at(index)
		_update_roster()


func _update_roster() -> void:
	for node: Node in _roster.get_children():
		_roster.remove_child(node)
		node.queue_free()
	var rank := 1
	for index in _party.size():
		var role := _party[index]
		var width := _size_of(role)
		var positions := str(rank) if width == 1 else "%d–%d" % [rank, rank + 1]
		var remove := Button.new()
		remove.text = "%s   %s   ×" % [positions, ROLES[role]]
		remove.tooltip_text = "Remove this recruit"
		remove.pressed.connect(_remove_role.bind(index))
		_roster.add_child(remove)
		rank += width
	if _party.is_empty():
		var prompt := Label.new()
		prompt.text = "Choose a recruit."
		_roster.add_child(prompt)
	for button: Button in _roles.get_children():
		button.disabled = _busy or rank + _size_of(button.get_meta("role_id")) > 5
	_start_button.disabled = _busy or _party.is_empty()


func _occupied_ranks() -> int:
	var occupied := 0
	for role: String in _party:
		occupied += _size_of(role)
	return occupied


func _size_of(role: String) -> int:
	return 2 if role == "knight_heavy" else 1


func _enter() -> void:
	if _party.is_empty() or _busy or _session == null:
		return
	_session_id = "ranked-" + Crypto.new().generate_random_bytes(12).hex_encode()
	_revision = 0
	_view.clear()
	_command({"type": "start_run", "scenario_id": SCENARIOS[_scenario.selected], "party_roles": _party.duplicate()})


func _request(kind: String) -> Dictionary:
	_request_sequence += 1
	return {"type": kind, "request_id": "r-%d" % _request_sequence, "session_id": _session_id, "versions": VERSIONS}


func _command(command: Dictionary) -> void:
	if _busy or _session == null:
		return
	_set_busy(true)
	var request := _request("command_request")
	request.merge({"expected_revision": _revision, "idempotency_key": "cmd-%d" % _revision, "command": command})
	var result: Dictionary = await _session.exchange(request)
	var response: Dictionary = result.get("response", {})
	if response.get("request_id") != request["request_id"] or response.get("type") != "command_result":
		var error: Dictionary = response.get("error", {})
		_set_busy(false)
		_fail("Rules request failed (%s)." % error.get("code", result.get("transport_error", "invalid_response")))
		return
	if int(response["revision"]) != _revision + 1:
		_set_busy(false)
		_fail("Unexpected rules revision.")
		return
	_revision += 1
	var next: Dictionary = response["view"]
	var events: Array = response["events"]
	if _test_requested:
		print("P3 COMBAT ACCEPT ", command["type"], " revision=", _revision)
	if next["type"] == "combat" and _view.is_empty():
		if not _prepare_arena(next):
			_set_busy(false)
			_fail("Could not place the authoritative formation.")
			return
		if _test_requested:
			_print_roster(next)
	if _arena.visible and not events.is_empty():
		if _queue.enqueue(events) != OK:
			_set_busy(false)
			_fail("Invalid presentation events.")
			return
		await _queue.drained
	_view = next
	_status.text = ""
	match next["type"]:
		"combat":
			if not _prepare_arena(next) or _hud.present(next) != OK:
				_fail("Could not refresh the authoritative formation.")
			_update_light()
		"complete":
			_show_result(str(next["outcome"]))
		_:
			_fail("The ranked battle returned an unexpected screen.")
	_set_busy(false)


func _prepare_arena(next: Dictionary) -> bool:
	if _arena.present(next) != OK or _feedback.attach(_queue, _arena.sprites(), _camera) != OK:
		return false
	$UI/Setup.hide()
	_arena.show()
	_camera.enabled = true
	_camera.make_current()
	_hud.show()
	_pass.show()
	$UI/Brightness.show()
	return true


func _show_result(outcome: String) -> void:
	_hud.hide()
	_pass.hide()
	_arena.set_targets([])
	$UI/Setup.hide()
	$UI/Result/Outcome.text = {"victory": "Victory", "defeat": "Defeat", "retreat": "Retreated"}.get(outcome, "Encounter ended")
	$UI/Result.show()
	$UI/Result/Again.grab_focus()


func _update_light() -> void:
	var value := _brightness.value * lerpf(0.62, 1.0, float(_view.get("light", 100)) / 100.0)
	_arena.modulate = Color(value, value, value, 1.0)


func _set_busy(busy: bool) -> void:
	_busy = busy
	_pass.disabled = busy
	_start_button.disabled = busy or _party.is_empty()
	_hud.set_input_locked(busy)
	if busy:
		_arena.set_targets([])


func _preview(query: Dictionary) -> void:
	if _session == null or _busy:
		return
	var request := _request("query_request")
	request["query"] = query
	var result: Dictionary = await _session.exchange(request)
	var response: Dictionary = result.get("response", {})
	if response.get("request_id") == request["request_id"] and response.get("type") == "preview_result":
		if not _busy and int(response["revision"]) == _revision:
			_hud.show_preview(response["preview"])


func _fail(message: String) -> void:
	_status.text = message
	if _test_requested:
		_test_failed = true
		print("P3 COMBAT FAIL ", message)
		get_tree().quit(2)


func _print_roster(view: Dictionary) -> void:
	var groups := {"party": PackedStringArray(), "enemy": PackedStringArray()}
	for fighter: Dictionary in view["combatants"]:
		var members: PackedStringArray = groups[fighter["side"]]
		members.append("%s:%d:%d" % [fighter["id"], int(fighter["rank"]), int(fighter["rank_size"])])
		groups[fighter["side"]] = members
	print("P3 COMBAT ROSTER party=", ",".join(groups["party"]), " enemy=", ",".join(groups["enemy"]))


func _test_event(event: Dictionary) -> void:
	if _test_requested and event["type"] == "action_resolved":
		print("P3 COMBAT ACTION ", event["actor_id"], " ", event["skill_id"], " ", event["target_id"], " ", event["result"])


func _drive_test() -> void:
	var test: Variant = JSON.parse_string(FileAccess.get_file_as_string(_test_file))
	if not test is Dictionary or test.get("scenario") not in SCENARIOS or not test.get("party_roles") is Array 			or test.get("policy") not in ["attack", "pass", "retreat"] or not test.get("exercise", []) is Array:
		_fail("Invalid ranked combat test input.")
		return
	var occupied := 0
	for role: Variant in test["party_roles"]:
		if not role is String or not ROLES.has(role):
			_fail("Unknown party role.")
			return
		occupied += _size_of(role)
	if occupied < 1 or occupied > 4:
		_fail("Expected a party covering one to four ranks.")
		return
	_party.clear()
	_update_roster()
	_scenario.select(SCENARIOS.find(test["scenario"]))
	for role: String in test["party_roles"]:
		for button: Button in _roles.get_children():
			if button.get_meta("role_id") == role:
				button.pressed.emit()
				break
	_start_button.pressed.emit()
	if not await _wait_for_revision(1):
		return
	await _capture("ranked-combat")
	var exercises: Array = test.get("exercise", []).duplicate()
	var saw_preview := false
	for turn in range(180):
		if _view.get("type") == "complete":
			break
		var wanted := _revision + 1
		if _try_exercise(exercises):
			pass
		elif test["policy"] == "retreat" and not _hud.retreat.disabled:
			_hud.retreat.pressed.emit()
		elif test["policy"] == "attack" and _select_attack():
			if not saw_preview:
				if not await _wait_until(func() -> bool: return not _hud.preview.text.is_empty(), 4000):
					_fail("No authoritative skill preview arrived.")
					return
				saw_preview = true
				print("P3 COMBAT PREVIEW ", _hud.preview.text)
			(_hud.targets.get_child(0) as Button).pressed.emit()
		else:
			_pass.pressed.emit()
		if not await _wait_for_revision(wanted):
			return
	if _view.get("type") != "complete" or not exercises.is_empty():
		_fail("The test did not reach a complete outcome with all requested controls exercised.")
		return
	var outcome: String = _view["outcome"]
	if test.has("expected_outcome") and outcome != test["expected_outcome"]:
		_fail("Expected %s and saw %s." % [test["expected_outcome"], outcome])
		return
	await _capture("ranked-result")
	if not _test_failed:
		print("P3 COMBAT PASS ", outcome)
		get_tree().quit()


func _try_exercise(pending: Array) -> bool:
	for kind: String in pending:
		if kind == "move_rank" and not _hud.move.disabled:
			_hud.move.pressed.emit()
		elif kind == "use_item" and not _hud.items.disabled:
			_hud.items.select(1)
			_hud.items.item_selected.emit(1)
		else:
			continue
		if _hud.targets.get_child_count() > 0:
			pending.erase(kind)
			(_hud.targets.get_child(0) as Button).pressed.emit()
			return true
	return false


func _select_attack() -> bool:
	var enemies: Array = []
	for fighter: Dictionary in _view.get("combatants", []):
		if fighter["side"] == "enemy" and not fighter["dead"]:
			enemies.append(fighter["id"])
	for skill: Button in _hud.skills.get_children():
		if skill.disabled:
			continue
		var targets: Array = skill.get_meta("target_ids", [])
		if targets.is_empty() or targets[0] not in enemies:
			continue
		skill.pressed.emit()
		return _hud.targets.get_child_count() > 0
	return false


func _wait_for_revision(wanted: int) -> bool:
	if not await _wait_until(func() -> bool: return _revision >= wanted and not _busy, 12000):
		if not _test_failed:
			_fail("Ranked command did not finish.")
		return false
	return not _test_failed


func _wait_until(condition: Callable, milliseconds: int) -> bool:
	var deadline := Time.get_ticks_msec() + milliseconds
	while not condition.call():
		if _test_failed or Time.get_ticks_msec() > deadline:
			return false
		await get_tree().process_frame
	return true


func _capture(name: String) -> void:
	if _capture_directory.is_empty() or DisplayServer.get_name() == "headless":
		return
	await RenderingServer.frame_post_draw
	var result := get_viewport().get_texture().get_image().save_png(_capture_directory.path_join(name + ".png"))
	if result != OK:
		_fail("Could not save the ranked combat capture.")
