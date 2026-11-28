class_name SanctuaryBounties
extends PanelContainer

const PATH := "/bounties/v1"

var board: Dictionary = {}
var hunt: Dictionary = {}
var _remote: RemoteSession
var _account := ""
var _roster: Array[String] = []
var _busy := false
var _poll := 0.0
var _deadline := 0
var _notice := Label.new()
var _time := Label.new()
var _rows := VBoxContainer.new()
var _back: Button


func _ready() -> void:
	theme = preload("res://assets/ui/slice_theme.tres")
	position = Vector2(12, 10)
	size = Vector2(616, 340)
	var scroll := ScrollContainer.new()
	scroll.horizontal_scroll_mode = ScrollContainer.SCROLL_MODE_DISABLED
	add_child(scroll)
	var body := VBoxContainer.new()
	body.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	scroll.add_child(body)
	var heading := Label.new()
	heading.theme_type_variation = &"HeadingLabel"
	heading.text = "ui.bounty.title"
	body.add_child(heading)
	body.add_child(_notice)
	body.add_child(_time)
	body.add_child(_rows)
	_back = _button(body, "ui.common.back", hide)
	hide()


func open_bounties(remote: RemoteSession, account: String, roster: Array[String]) -> void:
	if _busy:
		return
	_remote = remote
	_account = account
	_roster.assign(roster.slice(0, 2))
	show()
	UiFocus.later(_back)
	await _browse()


func _browse() -> void:
	var result := await _request(HTTPClient.METHOD_GET, PATH + "/board")
	if result.is_empty() or not visible:
		return
	var id: String = result.get("hunt_id", "")
	if not id.is_empty():
		await _watch(id)
		return
	var changed := board != result or not hunt.is_empty()
	hunt.clear()
	board = result
	if changed:
		_render_board()


func opt_in() -> void:
	if _roster.size() != 2:
		return
	var result := await _request(HTTPClient.METHOD_POST, PATH + "/area", {"roster": _roster})
	if not result.is_empty():
		board = result
		_render_board()


func _opt_out() -> void:
	var result := await _request(HTTPClient.METHOD_DELETE, PATH + "/area")
	if not result.is_empty():
		board = result
		_render_board()


func claim(id: String) -> void:
	var result := await _request(HTTPClient.METHOD_POST, PATH + "/contracts/" + id + "/claim")
	if not result.is_empty():
		_accept_hunt(result)


func _watch(id: String) -> void:
	var result := await _request(HTTPClient.METHOD_GET, PATH + "/hunts/" + id)
	if not result.is_empty():
		_accept_hunt(result)


func decide(action: Dictionary) -> void:
	if hunt.get("state") != "active" or hunt.get("turn_owner") != _account:
		return
	var result := await _request(HTTPClient.METHOD_POST, PATH + "/hunts/" + hunt["id"] + "/decide",
		{"revision": int(hunt["revision"]), "action": action})
	if not result.is_empty():
		_accept_hunt(result)


func _accept_hunt(result: Dictionary) -> void:
	var changed: bool = hunt.get("id") != result.get("id") or hunt.get("revision") != result.get("revision") or hunt.get("state") != result.get("state")
	hunt = result
	_deadline = Time.get_ticks_msec() + int(hunt["remaining_ms"])
	if changed:
		_render_hunt()


func _render_board() -> void:
	_clear_rows()
	_time.hide()
	var in_area: bool = board.get("in_hunt_area", false)
	_notice.text = "ui.bounty.area_ready" if in_area else "ui.bounty.area_closed"
	if _roster.size() == 2:
		var lineup := Label.new()
		lineup.text = tr("ui.bounty.roster") % ", ".join(_roster.map(RankedArena.short_name))
		_rows.add_child(lineup)
	var area := _button(_rows, "ui.bounty.leave_area" if in_area else "ui.bounty.join_area", _opt_out if in_area else opt_in)
	area.disabled = not in_area and _roster.size() != 2
	for contract: Dictionary in board.get("contracts", []):
		var label := tr("ui.bounty.contract") % [contract["wanted"], int(board["reward_gold"])]
		var choice := _button(_rows, label, claim.bind(contract["id"]))
		choice.disabled = not in_area or contract["wanted"] == _account or not contract["wanted_ready"] \
			or contract["claimed"] or contract["pair_paid_today"] or not board["budget_available"]


func _render_hunt() -> void:
	_clear_rows()
	if hunt["state"] != "active":
		_time.hide()
		_notice.text = tr("ui.bounty.reward") % int(hunt["payout_gold"]) if int(hunt["payout_gold"]) > 0 else "ui.bounty.ended"
		_button(_rows, "ui.bounty.title", _browse)
		return
	_time.show()
	var owned: bool = hunt["turn_owner"] == _account
	_notice.text = "ui.coop.your_turn" if owned else "ui.coop.peer_turn"
	var view: Dictionary = hunt["view"]
	for fighter: Dictionary in view["combatants"]:
		var unit := Label.new()
		unit.text = tr("ui.bounty.health") % [RankedArena.short_name(fighter["id"]), int(fighter["hp"]), int(fighter["max_hp"])]
		_rows.add_child(unit)
	if not owned:
		return
	for skill: Dictionary in view["actions"]:
		for target: String in skill["target_ids"]:
			var action := {"type": "use_skill", "skill_id": skill["skill_id"], "target_id": target}
			_button(_rows, "%s â†’ %s" % [Localization.display(skill["skill_id"]), RankedArena.short_name(target)], decide.bind(action))
	for target: String in view["move_target_ids"]:
		_button(_rows, tr("ui.bounty.swap") % RankedArena.short_name(target), decide.bind({"type": "move_rank", "target_id": target}))
	_button(_rows, "ui.combat.pass", decide.bind({"type": "pass_turn"}))


func _process(delta: float) -> void:
	if not visible or _remote == null:
		return
	if hunt.get("state") == "active":
		_time.text = tr("ui.bounty.deadline") % ceili(maxi(0, _deadline - Time.get_ticks_msec()) / 1000.0)
	_poll += delta
	if _poll < 0.6 or _busy:
		return
	_poll = 0.0
	if hunt.get("state") == "active":
		_watch(hunt["id"])
	elif hunt.is_empty():
		_browse()


func _request(method: int, path: String, body: Variant = null) -> Dictionary:
	if _busy:
		return {}
	_busy = true
	var response := await _remote.call_api(method, path, body)
	_busy = false
	if response.get("status") == 200 and response.get("response") is Dictionary:
		return response["response"]
	_notice.text = "ui.bounty.unavailable"
	return {}


func _clear_rows() -> void:
	for row: Node in _rows.get_children():
		_rows.remove_child(row)
		row.queue_free()


func _button(container: Control, label: String, action: Callable) -> Button:
	var button := Button.new()
	button.text = label
	button.pressed.connect(action)
	container.add_child(button)
	return button
