extends "res://src/qa/expedition_package_driver.gd"
## Opt-in #307 machine run for one of two packaged clients in the shared Sanctuary town. Both walk and wait until they
## have seen the other avatar move; the host invites, the guest accepts, the host embarks the party and both clients
## start their campaign expedition. Prints an ordered trace ("SANCTUARY TRACE <json>") and "SANCTUARY PAIR PASS".
## Fixture: {"role": "host" | "guest", "record": "<capture directory or empty>"}.

const TIMEOUT_MS := 60000
const WALK_SECONDS := 1.5

var _town: SharedSanctuary
var _role := ""
var _partner := ""


func run(controller: Node, fixture_path: String) -> void:
	_controller = controller
	var test: Variant = JSON.parse_string(FileAccess.get_file_as_string(fixture_path))
	_town = controller.get("_shared")
	if not test is Dictionary or test.get("role") not in ["host", "guest"] or _town == null:
		_pair_fail("Needs an online client and a host or guest fixture")
		return
	_role = test["role"]
	_record = str(test.get("record", ""))
	var tabs := _town.get_parent() as TabContainer
	tabs.current_tab = _town.get_index()  # the town must be on screen to walk
	if not await _wait(func() -> bool: return _town.opened and not _town.snapshot.is_empty(), "enter the town"):
		return
	if _town._hall == null or _town._hall.data["zone"] != "Z5":
		_pair_fail("The signed-in client did not build the authoritative Guild Hall")
		return
	_trace("entered")
	if not await _wait(func() -> bool: return not _town.avatars().is_empty(), "see the partner"):
		return
	_partner = _town.avatars().keys()[0]
	var first: Vector2 = _town.avatars()[_partner].get_meta("target")
	_trace("sees_partner")
	await _capture(_role + "-1-sees-partner")
	var walk := "walk_right" if _role == "host" else "walk_left"
	Input.action_press(walk)
	await get_tree().create_timer(WALK_SECONDS).timeout
	Input.action_release(walk)
	_trace("walked")
	if not await _wait(func() -> bool: return _partner_at() != Vector2.INF and _partner_at().distance_to(first) >= 40.0, "see the partner move"):
		return
	_trace("saw_partner_move")
	await _capture(_role + "-2-saw-partner-move")
	tabs.current_tab = 1
	if not _embark_ids(FOUNDERS, false):  # each member chooses a company before the party embarks
		return
	tabs.current_tab = _town.get_index()
	if _role == "host":
		if not await _wait(func() -> bool: return _press("ui.shared.invite"), "invite the partner"):
			return
		_trace("invited")
	else:
		if not await _wait(func() -> bool: return _press("ui.shared.accept"), "accept the invitation"):
			return
		_trace("accepted")
	if not await _wait(func() -> bool: return _party().get("members", []).size() == 2, "form the party"):
		return
	_trace("party_formed")
	await _capture(_role + "-3-party")
	if _role == "host" and not await _wait(func() -> bool: return _press("ui.shared.embark_together"), "embark the party"):
		return
	if not await _wait(func() -> bool: return _view().get("type") == "exploration", "start the expedition"):
		return
	_trace("expedition_started")
	await _capture(_role + "-4-expedition")
	print("SANCTUARY PAIR PASS ", _role)
	get_tree().quit()


func _partner_at() -> Vector2:
	for row: Dictionary in _town.snapshot.get("players", []):
		if row["account"] == _partner:
			return Vector2(row["x"], row["y"])
	return Vector2.INF


func _party() -> Dictionary:
	var party: Variant = _town.snapshot.get("party")
	return party if party is Dictionary else {}


## Presses the first visible town button with this label; false while there is none yet.
func _press(label: String) -> bool:
	for button in _town.find_children("*", "Button", true, false):
		if (button as Button).text == label and (button as Button).is_visible_in_tree():
			(button as Button).pressed.emit()
			return true
	return false


func _trace(step: String) -> void:
	print("SANCTUARY TRACE ", JSON.stringify({"t": Time.get_unix_time_from_system(), "role": _role, "step": step,
		"you": _town.snapshot.get("you", ""), "at": [_town.own_position().x, _town.own_position().y],
		"partner": _partner, "partner_at": [_partner_at().x, _partner_at().y] if _partner_at() != Vector2.INF else [],
		"players": _town.snapshot.get("players", []).size(), "party": _party()}))


func _wait(condition: Callable, what: String) -> bool:
	var deadline := Time.get_ticks_msec() + TIMEOUT_MS
	while not condition.call():
		if Time.get_ticks_msec() >= deadline:
			_pair_fail("Timed out waiting to " + what)
			return false
		await get_tree().create_timer(0.1).timeout
	return true


func _pair_fail(message: String) -> void:
	print("SANCTUARY PAIR FAIL ", _role, " ", message)
	get_tree().quit(1)
