extends "res://src/qa/expedition_package_driver.gd"
## Opt-in IP-2 driver: three consecutive expeditions from the packaged Sanctuary, checking the hub after each one.
## Policies: the founders fight and extract, a lone Wayfarer holds until they fall, and the survivors linger in
## the dark until a break, then press on to the exit.
## With "minutes" in the fixture it instead plays a paced machine session of consecutive expeditions (#71).

const POLICIES := ["fight", "hold", "linger"]
const HOLD_LIMIT := 400
const LINGER_LIMIT := 160

var _screen: SanctuaryScreen
var _policy := ""
var _held := 0
var _fallen := false
var _breaks := 0
var _commands := 0
var _fights := 0
var _pace_ms := 0


func run(controller: Node, fixture_path: String) -> void:
	_controller = controller
	_room = controller.get_node("ExplorationRoom") as ExplorationRoom
	_hud = controller.get_node("UI/ExplorationHud") as ExplorationHud
	_combat = controller.get_node("UI/CombatHud") as CombatHud
	_screen = controller.get_node("UI/SanctuaryScreen") as SanctuaryScreen
	var test: Variant = JSON.parse_string(FileAccess.get_file_as_string(fixture_path))
	if not test is Dictionary:
		_fail("Invalid core loop fixture")
		return
	_record = str(test.get("record", ""))
	if float(test.get("minutes", 0)) > 0:
		await _session(float(test["minutes"]), int(test.get("tester", 0)), int(test.get("pace_ms", 400)))
		return
	var totals := {"deaths": 0, "breaks": 0, "extractions": 0}
	await _capture("sanctuary-0")
	for index in range(POLICIES.size()):
		_policy = POLICIES[index]
		var before: Dictionary = _hub()
		var ready: Array = []
		for member: Dictionary in before["roster"]:
			if member["status"] == "ready":
				ready.append(member["id"])
		var party: Array = [ready[-1]] if _policy == "hold" else ready.slice(0, 4)
		_held = 0
		_fallen = false
		_breaks = 0
		if _policy == "hold" and before.get("rest_currency") == "gold":
			if not await _buy_test_ration():
				return
		if not _embark_ids(party) or not await _advanced(1):
			return
		if not await _play(party):
			return
		var ending: String = _view()["ending"]
		await _capture("expedition-%d-result" % (index + 1))
		(_controller.get_node("UI/Result/Again") as Button).pressed.emit()
		if not await _until(_back_home):
			_fail("The game did not return to the Sanctuary")
			return
		var after: Dictionary = _hub()
		if not _reflects(before, after, party):
			return
		var receipt: Dictionary = after["settlements"][-1]
		totals["deaths"] += receipt["deaths"].size()
		totals["breaks"] += _breaks
		if ending.ends_with("_extraction"):
			totals["extractions"] += 1
		print("P3 LOOP EXPEDITION ", index + 1, " ", JSON.stringify({"policy": _policy, "party": party,
			"ending": ending, "deaths": receipt["deaths"].map(func(row: Dictionary) -> String: return row["member_id"]),
			"breaks": _breaks, "commands": _revision(), "week": after["week"], "dust": after["dust"],
			"gold": _controller.get("_provisions").get("gold", 0),
			"roster": after["roster"], "memorial": _screen.memorial.get_child_count(), "company": _screen.summary.text}))
		await _capture("sanctuary-%d" % (index + 1))
		if index == 0 and not await _hire():
			return
		if index == 1 and not await _rest():
			return
	if totals["deaths"] == 0 or totals["breaks"] == 0 or totals["extractions"] == 0:
		_fail("The loop did not cover deaths, breaks and extraction: " + JSON.stringify(totals))
		return
	print("P3 LOOP PASS ", JSON.stringify(totals))
	get_tree().quit()


func _play(party: Array) -> bool:
	for step in range(1200):
		for event: Dictionary in _controller.get("last_events"):
			if event["type"] == "stress_break":
				_breaks += 1
			if event["type"] == "unit_died" and event["unit_id"] in party:
				_fallen = true
			if event["type"] == "battle_started":
				_fights += 1
		var view := _view()
		if _pace_ms > 0 and view.get("type") != "complete":
			await get_tree().create_timer(_pace_ms / 1000.0).timeout
		match view.get("type"):
			"complete":
				return true
			"combat":
				var wanted := _revision() + 1
				var hold := (_policy == "hold" and not _fallen and _held < HOLD_LIMIT)
				_held += 1
				if hold:
					(_controller.get("_pass") as Button).pressed.emit()
					if not await _advanced(wanted):
						return false
				elif not await _fight_turn():
					return false
			"exploration":
				_held = 0
				if not await _wander(view, step):
					return false
			_:
				_fail("Unknown authoritative view")
				return false
	_fail("The expedition did not end")
	return false


func _wander(view: Dictionary, step: int) -> bool:
	var data: Dictionary = view["expedition"]
	var actions: Array = data["actions"]
	var room: String = view["room_id"]
	if _policy == "linger" and _breaks == 0 and step < LINGER_LIMIT and room in ["room-0", "room-1"]:
		var next := "room-1" if room == "room-0" else "room-0"
		for cell: Dictionary in data["map"]:
			if cell["room_id"] == next:
				return await _move_to(view, Vector2i(int(cell["x"]), int(cell["y"])))
	if "extract" in actions:
		return await _send("extract")
	if _policy == "retreat" and _fights > 0 and "desperate_retreat" in actions:
		return await _send("desperate_retreat")
	if _policy == "linger" and "use_oil" in actions and int(view["light"]) < 50:
		return await _send("use_oil")
	for action: String in ["approach", "camp", "interact"]:
		if action in actions:
			var revision := _revision()
			if _hud.request_action(action) != OK or not await _idle():
				_fail("Could not request " + action)
				return false
			if _revision() == revision + 1:
				return true
			var status := (_controller.get("_status") as Label).text
			if not status.contains("pack_full"):
				_fail("Unexpected rejection: " + status)
				return false
			var slots := _hud.get_node("%PackSlots") as GridContainer
			(slots.get_child(data["pack"].size() - 1) as Button).pressed.emit()
			return await _send("discard")
	var direction := _main_route_direction(view)
	if direction.is_empty():
		_fail("No projected route from " + room)
		return false
	var wanted := _revision() + 1
	_room.move_requested.emit({"type": "move", "exit_id": direction})
	return await _advanced(wanted)


func _move_to(view: Dictionary, target: Vector2i) -> bool:
	var current := Vector2i.ZERO
	for cell: Dictionary in view["expedition"]["map"]:
		if cell["room_id"] == view["room_id"]:
			current = Vector2i(int(cell["x"]), int(cell["y"]))
	var direction: String = DIRECTIONS.get(target - current, "")
	if direction not in view["exits"]:
		_fail("No exit toward the lingering room")
		return false
	var wanted := _revision() + 1
	_room.move_requested.emit({"type": "move", "exit_id": direction})
	return await _advanced(wanted)


func _reflects(before: Dictionary, after: Dictionary, party: Array) -> bool:
	var receipt: Dictionary = after["settlements"][-1]
	var names: Array = after["roster"].map(func(row: Dictionary) -> String: return row["id"])
	var dead: Array = receipt["deaths"].map(func(row: Dictionary) -> String: return row["member_id"])
	var fallen := 0
	for settled: Dictionary in after["settlements"]:
		fallen += settled["deaths"].size()
	var checks := {
		"week": int(after["week"]) == int(before["week"]) + 1,
		"dust": int(after["dust"]) == int(before["dust"]) + int(receipt["dust_awarded"]),
		"dead_removed": dead.all(func(id: String) -> bool: return id in party and id not in names),
		"survivors_kept": receipt["survivors"].all(func(id: String) -> bool: return id in names),
		"memorial": _screen.memorial.get_child_count() == fallen,
		"company_listed": _screen.company.get_child_count() == names.size(),
		"summary": _screen.get_node("%WeekValue").text == str(int(after["week"])) and
			_screen.get_node("%DustValue").text == str(int(after["dust"])) and
			_screen.get_node("%RosterSizeValue").text == "%d / %d" % [names.size(), int(after.get("roster_limit", names.size()))],
	}
	for check: String in checks:
		if not checks[check]:
			_fail("Sanctuary does not reflect the settlement (%s): %s" % [check, JSON.stringify(after)])
			return false
	return true


func _hire() -> bool:
	var size: int = _hub()["roster"].size()
	if _screen.recruits.get_child_count() == 0:
		_fail("No free Wayfarer on offer")
		return false
	(_screen.recruits.get_child(0) as Button).pressed.emit()
	if not await _until(func() -> bool: return not _controller.get("_busy") and _hub()["roster"].size() == size + 1):
		_fail("Hiring a Wayfarer did not change the company")
		return false
	print("P3 LOOP HIRED ", _hub()["roster"][-1]["id"])
	return true


func _buy_test_ration() -> bool:
	var remote: RemoteSession = _controller.get("_shared").remote
	var funds := _rest_funds(_hub())
	var stock := int(_controller.get("_provisions").get("stock", {}).get("ration", 0))
	var result := await remote.call_api(HTTPClient.METHOD_POST, "/sanctuary/provisions/v1",
		{"item": "ration", "quantity": 1}, "Idempotency-Key: online-loop-ration")
	if result.get("status") != 200 or not await _controller._open_sanctuary():
		_fail("The online Sanctuary could not purchase a ration: " + str(result))
		return false
	var catalog: Dictionary = _controller.get("_provisions")
	if int(catalog.gold) != funds - int(catalog.prices.ration) or int(catalog.stock.ration) != stock + 1:
		_fail("The provision purchase did not update the displayed gold and stock")
		return false
	for amount: SpinBox in _screen.get("_supply_amounts"):
		if amount.get_meta("supply_id") == "ration":
			amount.value = 1
			return true
	_fail("The purchased ration was absent from the embark screen")
	return false


func _rest_funds(hub: Dictionary) -> int:
	if hub.get("rest_currency") == "gold":
		return int(_controller.get("_provisions").get("gold", 0))
	return int(hub["dust"])


func _rest() -> bool:
	var hub := _hub()
	if _rest_funds(hub) < int(hub["rest_cost"]) or _screen.recovery.get_child_count() == 0:
		print("P3 LOOP REST SKIPPED funds=", _rest_funds(hub))
		return true
	var funds := _rest_funds(hub)
	(_screen.recovery.get_child(0) as Button).pressed.emit()
	if not await _until(func() -> bool: return not _controller.get("_busy") and _rest_funds(_hub()) == funds - int(hub["rest_cost"])):
		_fail("Recovery did not deduct the displayed fee")
		return false
	var resting: Array = _hub()["roster"].filter(func(row: Dictionary) -> bool: return row["status"] == "resting")
	if resting.size() != 1:
		_fail("Recovery did not bench exactly one character")
		return false
	print("P3 LOOP RESTED ", JSON.stringify(resting[0]))
	return true


## Offline the Sanctuary screen returns; online the town does, with the notebook closed (#482).
func _back_home() -> bool:
	var town: Variant = _controller.get("_shared")
	return (_screen.visible or (is_instance_valid(town) and town.visible)) and not _controller.get("_busy")


func _hub() -> Dictionary:
	return _controller.get("_hub_view")


func _until(condition: Callable) -> bool:
	var deadline := Time.get_ticks_msec() + 12000
	while not condition.call():
		if _failed or Time.get_ticks_msec() > deadline:
			return false
		await get_tree().process_frame
	return true


func _fail(message: String) -> void:
	if _failed:
		return
	_failed = true
	print("P3 LOOP FAIL ", message)
	get_tree().quit(1)


## A paced session: real presentation speed, a decision delay before every command, and the Sanctuary between
## expeditions. Policies rotate per tester. Any failed command, rejected hub check or stall ends the session.
func _session(minutes: float, tester: int, pace_ms: int) -> void:
	var rotation := ["fight", "linger", "retreat", "fight", "hold"]
	var started := Time.get_ticks_msec()
	_pace_ms = pace_ms
	(_controller.get_node("Arena/Queue") as PresentationQueue).set_fast_forward(false)
	var played := 0
	var endings := {}
	var deaths := 0
	var breaks := 0
	while Time.get_ticks_msec() - started < int(minutes * 60000.0):
		_policy = rotation[(played + tester) % rotation.size()]
		var before: Dictionary = _hub()
		if not await _muster(before):
			return
		before = _hub()
		var ready: Array = []
		for member: Dictionary in before["roster"]:
			if member["status"] == "ready":
				ready.append(member["id"])
		var party: Array = [ready[-1]] if _policy == "hold" else ready.slice(0, 4)
		_held = 0
		_fallen = false
		_breaks = 0
		_fights = 0
		if not _embark_ids(party) or not await _advanced(1) or not await _play(party):
			return
		var ending: String = _view()["ending"]
		await get_tree().create_timer(pace_ms / 1000.0).timeout
		(_controller.get_node("UI/Result/Again") as Button).pressed.emit()
		if not await _until(_back_home):
			_fail("The game did not return to the Sanctuary")
			return
		var after: Dictionary = _hub()
		if not _reflects(before, after, party):
			return
		played += 1
		endings[ending] = int(endings.get(ending, 0)) + 1
		deaths += after["settlements"][-1]["deaths"].size()
		breaks += _breaks
		print("P3 LOOP SESSION EXPEDITION ", JSON.stringify({"index": played, "policy": _policy, "party": party,
			"ending": ending, "breaks": _breaks, "deaths": after["settlements"][-1]["deaths"].size(),
			"week": after["week"], "dust": after["dust"], "elapsed_s": (Time.get_ticks_msec() - started) / 1000}))
	print("P3 LOOP SESSION PASS ", JSON.stringify({"tester": tester, "minutes": (Time.get_ticks_msec() - started) / 60000.0,
		"expeditions": played, "endings": endings, "deaths": deaths, "breaks": breaks, "week": _hub()["week"],
		"dust": _hub()["dust"], "roster": _hub()["roster"].size()}))
	get_tree().quit()


## Hires free Wayfarers until four members are ready, and rests one strained member when the company can afford it.
func _muster(hub: Dictionary) -> bool:
	var ready: Array = hub["roster"].filter(func(row: Dictionary) -> bool: return row["status"] == "ready")
	var strained: Array = ready.filter(func(row: Dictionary) -> bool: return int(row["stress"]) >= 60)
	if not strained.is_empty() and ready.size() > 1 and _rest_funds(hub) >= int(hub["rest_cost"]):
		if not await _rest():
			return false
	while _screen.recruits.get_child_count() > 0 and _hub()["roster"].filter(
			func(row: Dictionary) -> bool: return row["status"] == "ready").size() < 4:
		await get_tree().create_timer(_pace_ms / 1000.0).timeout
		if not await _hire():
			return false
	if _hub()["roster"].filter(func(row: Dictionary) -> bool: return row["status"] == "ready").is_empty():
		_fail("The company has no one ready and no Wayfarer on offer")
		return false
	return true
