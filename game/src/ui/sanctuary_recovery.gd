class_name SanctuaryRecovery
extends PanelContainer

const PATH := "/recovery/v1/contracts"
const MINIMAP := preload("res://src/ui/exploration_minimap.gd")

var _remote: RemoteSession
var _contract: Dictionary = {}
var _rows := VBoxContainer.new()
var _notice := Label.new()
var _clock := Label.new()
var _map := MINIMAP.new()
var _back: Button
var _busy := false
var _deadline := 0


func _ready() -> void:
	theme = preload("res://assets/ui/panel_theme.tres")
	position = Vector2(12, 10)
	size = Vector2(616, 340)
	var scroll := ScrollContainer.new()
	scroll.horizontal_scroll_mode = ScrollContainer.SCROLL_MODE_DISABLED
	add_child(scroll)
	var body := VBoxContainer.new()
	body.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	scroll.add_child(body)
	var title := Label.new()
	title.text = "ui.recovery.title"
	title.theme_type_variation = &"HeadingLabel"
	body.add_child(title)
	body.add_child(_clock)
	_map.custom_minimum_size = Vector2(0, 78)
	body.add_child(_map)
	_notice.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	body.add_child(_notice)
	body.add_child(_rows)
	_back = _button(body, "ui.common.back", hide)
	hide()


func open_recovery(remote: RemoteSession) -> void:
	if _busy:
		return
	_remote = remote
	show()
	UiFocus.later(_back)
	await _browse()


func _browse() -> void:
	_contract.clear()
	_map.hide()
	_clock.hide()
	_clear_rows()
	_notice.text = ""
	var response := await _request(HTTPClient.METHOD_GET, PATH)
	if response.is_empty() or not visible:
		return
	var contracts: Array = response.get("contracts", [])
	if contracts.is_empty():
		_notice.text = "ui.recovery.empty"
	for contract: Dictionary in contracts:
		var name_text := Localization.display(contract["scenario"])
		var minutes := ceili(float(contract["remaining_ms"]) / 60000.0)
		_button(_rows, tr("ui.recovery.contract") % [name_text, minutes], _begin.bind(contract["id"]))


func _begin(id: String) -> void:
	var response := await _request(HTTPClient.METHOD_POST, PATH + "/" + id + "/start")
	if not response.is_empty() and visible:
		_render(response)


func _step(room: String) -> void:
	var response := await _request(HTTPClient.METHOD_POST, PATH + "/" + _contract["id"] + "/move",
		{"from": _contract["room_id"], "room_id": room})
	if not response.is_empty() and visible:
		_render(response)


func _claim(item: Dictionary) -> void:
	var response := await _request(HTTPClient.METHOD_POST, PATH + "/" + _contract["id"] + "/claim", {"item_id": item["id"]})
	if not response.is_empty() and visible:
		_render(response["contract"])
		_notice.text = tr("ui.recovery.received") % _item_name(item["template_id"])


func _render(view: Dictionary) -> void:
	_contract = view
	_deadline = Time.get_ticks_msec() + int(view["remaining_ms"])
	_clock.show()
	_map.show()
	_clear_rows()
	var rooms: Dictionary = view["map"]["rooms"]
	var cells: Array[Dictionary] = []
	var fallen_rooms: Dictionary = {}
	for item: Dictionary in view["items"]:
		if item["state"] == "fallen":
			fallen_rooms[item["room_id"]] = true
			if item["room_id"] == view["room_id"]:
				_button(_rows, tr("ui.recovery.claim") % _item_name(item["template_id"]), _claim.bind(item))
	for room: String in rooms:
		cells.append({"room_id": room, "x": rooms[room]["x"], "y": rooms[room]["y"], "visited": fallen_rooms.has(room)})
	_map.present(cells, view["room_id"])
	_notice.text = "ui.recovery.corpse_map" if not fallen_rooms.is_empty() else "ui.recovery.empty"
	for direction: String in view["exits"]:
		_button(_rows, tr("ui.recovery.move") % Localization.display(direction), _step.bind(view["exits"][direction]))
	_button(_rows, "ui.recovery.title", _browse)


func _process(_delta: float) -> void:
	if visible and not _contract.is_empty():
		var seconds := ceili(maxi(0, _deadline - Time.get_ticks_msec()) / 1000.0)
		_clock.text = tr("ui.recovery.time") % [seconds / 60, seconds % 60]


func _request(method: int, path: String, body: Variant = null) -> Dictionary:
	if _busy:
		return {}
	_busy = true
	var response := await _remote.call_api(method, path, body)
	_busy = false
	if response.get("status") == 200 and response.get("response") is Dictionary:
		return response["response"]
	_notice.text = "ui.recovery.expired" if response.get("response", {}).get("code") == "recovery_expired" else "ui.recovery.unavailable"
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


func _item_name(id: String) -> String:
	var key := "canto1:item.%s.name" % id.trim_prefix("canto1:")
	return tr(key) if id.begins_with("canto1:") and tr(key) != key else Localization.display(id)
