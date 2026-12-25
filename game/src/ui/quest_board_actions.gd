class_name QuestBoardActions
extends VBoxContainer

var _source: Variant
var _post := ""
var _kind := ""
var _status := Label.new()
var _content := VBoxContainer.new()
var _version := 0
var _acting := false
var _timers: Array[Dictionary] = []


func _ready() -> void:
	add_child(_status)
	add_child(_content)


func show_paper(source: Variant, post: Dictionary) -> void:
	_source = source
	_post = str(post.get("id", "")).uri_encode()
	_kind = str(post.get("kind", ""))
	_refresh()


func show_activity(source: Variant) -> void:
	_source = source
	_kind = "activity"
	_post = ""
	_refresh()


func _refresh() -> void:
	_version += 1
	var version := _version
	_timers.clear()
	set_process(false)
	for child: Node in _content.get_children():
		_content.remove_child(child)
		child.queue_free()
	_status.text = "ui.quest_board.loading"
	match _kind:
		"event":
			var response: Dictionary = await _source.request("/posts/" + _post + "/registration")
			if not is_inside_tree() or _version != version:
				return
			if response.get("status") != 200:
				_status.text = "ui.quest_board.unavailable"
				return
			var row: Dictionary = response["response"]
			_event(row, _post)
		"recruitment":
			var route := "/posts/" + _post + "/applications"
			var response: Dictionary = await _source.request(route)
			if not is_inside_tree() or _version != version:
				return
			if response.get("status") != 200:
				_status.text = "ui.quest_board.unavailable"
				return
			_render_applicants(response["response"], route)
		"activity":
			var events: Dictionary = await _source.request("/registrations")
			if not is_inside_tree() or _version != version:
				return
			var applications: Dictionary = await _source.request("/applications")
			if not is_inside_tree() or _version != version:
				return
			if events.get("status") != 200 or applications.get("status") != 200:
				_status.text = "ui.quest_board.unavailable"
				return
			_render_activity(events["response"], applications["response"])
			if _source is HostedQuestBoard:
				var contracts: Dictionary = await _source.request("/contracts")
				if not is_inside_tree() or _version != version:
					return
				var vi := Localization.language() == "vi"
				_action(_content, "Xin cứu hộ cho tổn thất gần nhất" if vi else "Request rescue for latest loss", "/rescue")
				for entry: Dictionary in contracts.get("response", {}).get("contracts", []):
					var amount := 0 if entry["status"] == "failed" else int(entry["reward"])
					var badge := "Đã xuất phát · Quyền thưởng còn hiệu lực" if vi else "Departed · Reward protected"
					if entry["status"] == "failed":
						badge = "Thất bại" if vi else "Failed"
					elif entry["status"] == "paid":
						badge = "Đã trả" if vi else "Paid"
					_line("%s   /   %s   /   %d %s" % [Localization.display(entry["route"]), badge, amount, "vàng" if vi else "gold"])
	_status.text = ""


func _event(data: Dictionary, paper: String) -> void:
	var state := str(data.get("status", "not_registered"))
	var registration := str(data.get("registration", "closed"))
	if state == "waitlisted" and data.has("waitlist_position"):
		_line(tr("ui.quest_board.waiting_position") % int(data["waitlist_position"]))
	else:
		_line(_state(state))
	if registration == "closed" and state != "cancelled":
		_line(_state("closed"))
	var route := "/posts/" + paper + "/registration/"
	if state in ["confirmed", "waitlisted"] and registration != "cancelled":
		_action(_content, "ui.quest_board.withdraw_signup", route + "withdraw")
	elif registration in ["open", "full"]:
		_action(_content, "ui.quest_board.join_waitlist" if registration == "full" else "ui.quest_board.register", route + "register")


func _render_applicants(response: Dictionary, route: String) -> void:
	var leader: bool = response.get("leader", false)
	var rows: Array = response.get("applications", [])
	var active := false
	for row: Dictionary in rows:
		_application(row, leader)
		if row.get("status") in ["pending", "held", "confirmed", "full"]:
			active = true
	if not leader and not active:
		_action(_content, "ui.quest_board.apply", route)


func _render_activity(events: Dictionary, applications: Dictionary) -> void:
	_action(_content, "ui.quest_board.form_party", "/parties")
	_line(tr("ui.quest_board.my_events"))
	for row: Dictionary in events.get("registrations", []):
		_line(_paper_title(row))
		_event(row, str(row.get("paper_id", "")).uri_encode())
	_line(tr("ui.quest_board.my_applications"))
	for row: Dictionary in applications.get("applications", []):
		_line(_paper_title(row))
		_application(row, false)


func _application(row: Dictionary, leader: bool) -> void:
	var state := str(row.get("status", "closed"))
	var line := HBoxContainer.new()
	_content.add_child(line)
	var text := Label.new()
	text.text = _state(state)
	if leader:
		text.text = str(row.get("account", "")) + " · " + text.text
	text.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	line.add_child(text)
	var route := "/applications/" + str(row.get("id", "")).uri_encode() + "/"
	if leader and state == "pending":
		_action(line, "ui.quest_board.approve", route + "approve")
	if leader and state in ["pending", "held", "full"]:
		_action(line, "ui.quest_board.reject", route + "reject")
	if not leader and state in ["pending", "held", "full"]:
		if state == "held":
			var button := _action(line, "ui.quest_board.confirm_seat", route + "confirm")
			var start := Time.get_unix_time_from_datetime_string(str(row["server_time"]).substr(0, 19))
			var end := Time.get_unix_time_from_datetime_string(str(row["deadline_at"]).substr(0, 19))
			_timers.append({"until": Time.get_ticks_msec() + int(maxf(0, end - start) * 1000.0), "label": text, "button": button})
			set_process(true)
			_process(0.0)
		_action(line, "ui.quest_board.withdraw_application", route + "withdraw")


func _process(_delta: float) -> void:
	for timer: Dictionary in _timers:
		var left := ceili(float(int(timer["until"]) - Time.get_ticks_msec()) / 1000.0)
		timer["button"].disabled = left <= 0
		timer["label"].text = tr("ui.quest_board.hold_time") % maxi(left, 0) if left > 0 else _state("expired")


func _perform(path: String) -> void:
	if _acting:
		return
	_acting = true
	var version := _version
	_status.text = "ui.quest_board.loading"
	var result: Dictionary = await _source.request(path, HTTPClient.METHOD_POST)
	if not is_inside_tree() or version != _version:
		return
	_acting = false
	if result.get("status", 0) in [200, 201]:
		await _refresh()
		if is_inside_tree() and path == "/rescue":
			_status.text = "Đã đăng tin cứu hộ." if Localization.language() == "vi" else "Rescue request posted."
		if is_inside_tree() and path == "/parties":
			_status.text = "ui.quest_board.party_created"
	else:
		var code := str(result.get("response", {}).get("code", ""))
		_status.text = _state({
			"party_full": "full", "hold_expired": "expired", "party_closed": "closed",
			"board_post_closed": "closed", "event_closed": "closed", "already_in_party": "already_in_party",
			"player_already_has_hold": "already_held", "application_closed": "closed",
		}.get(code, "unavailable"))


func _line(value: String) -> void:
	var text := Label.new()
	text.text = value
	text.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	_content.add_child(text)


func _action(parent: Control, key: String, route: String) -> Button:
	var button := Button.new()
	button.text = key
	button.pressed.connect(_perform.bind(route))
	parent.add_child(button)
	return button


func _paper_title(row: Dictionary) -> String:
	return str(row.get("title_vi", row.get("title", ""))) if Localization.language() == "vi" else str(row.get("title", ""))


func _state(value: String) -> String:
	if value in ["open", "closed", "full", "cancelled", "unavailable"]:
		return tr("ui.quest_board." + value)
	return tr("ui.quest_board.state_" + value)
