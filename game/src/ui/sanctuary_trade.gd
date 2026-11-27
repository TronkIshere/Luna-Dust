class_name SanctuaryTrade
extends PanelContainer
## Two participants review the same revision. The service owns the outcome and both inventories.

const PATH := "/sanctuary/trades/v1"
const STATUS := {
	"invited": "ui.trade.invited", "open": "ui.trade.open", "committed": "ui.trade.committed",
	"cancelled": "ui.trade.cancelled", "invalidated": "ui.trade.invalidated",
}
const REASONS := {
	"stale_ownership": "ui.trade.stale_ownership", "ineligible_item": "ui.trade.ineligible_item",
	"insufficient_capacity": "ui.trade.insufficient_capacity", "insufficient_balance": "ui.trade.insufficient_balance",
	"empty_trade": "ui.trade.empty_trade", "presence_lost": "ui.trade.presence_lost",
}

var _remote: RemoteSession
var _account := ""
var _offer: Dictionary = {}
var _busy := false
var _elapsed := 0.0
var _form_loaded := false
var _offers := OptionButton.new()
var _mine := Label.new()
var _peer := Label.new()
var _status := Label.new()
var _receipt := Label.new()
var _pending_draft := Label.new()
var _gear := ItemList.new()
var _supplies := VBoxContainer.new()
var _dust := SpinBox.new()
var _form := VBoxContainer.new()
var _accept: Button
var _save: Button
var _confirm: Button
var _cancel: Button
var _close: Button


func _ready() -> void:
	theme = preload("res://assets/ui/ui_kit_theme.tres")
	position = Vector2(12, 10)
	size = Vector2(616, 340)
	var scroll := ScrollContainer.new()
	scroll.horizontal_scroll_mode = ScrollContainer.SCROLL_MODE_DISABLED
	add_child(scroll)
	var body := VBoxContainer.new()
	body.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	scroll.add_child(body)
	_label(body, "ui.trade.title")
	_button(body, "ui.trade.pending", _browse)
	body.add_child(_offers)
	_offers.item_selected.connect(_choose_offer)
	for label: Label in [_status, _mine, _peer, _receipt]:
		label.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
		body.add_child(label)
	body.add_child(_form)
	_label(_form, "ui.trade.inventory")
	_gear.select_mode = ItemList.SELECT_MULTI
	_gear.custom_minimum_size.y = 64
	_gear.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	_gear.multi_selected.connect(func(_index: int, _selected: bool) -> void: _update_confirm())
	_form.add_child(_gear)
	_form.add_child(_supplies)
	var payment := HBoxContainer.new()
	_form.add_child(payment)
	_label(payment, "ui.trade.ld")
	payment.add_child(_dust)
	_dust.step = 1.0
	_dust.value_changed.connect(func(_value: float) -> void: _update_confirm())
	_dust.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	_button(_form, "ui.trade.reset", _reload_form)
	_pending_draft.text = "ui.trade.draft"
	_form.add_child(_pending_draft)
	var actions := HBoxContainer.new()
	body.add_child(actions)
	_accept = _button(actions, "ui.trade.accept", _act.bind("accept"))
	_save = _button(actions, "ui.trade.save", _act.bind("edit"))
	_confirm = _button(actions, "ui.trade.confirm", _act.bind("confirm"))
	_cancel = _button(actions, "ui.shared.cancel", _act.bind("cancel"))
	_close = _button(actions, "ui.common.back", hide)
	hide()


func show_trade(remote: RemoteSession, account: String, recipient := "") -> void:
	if _busy:
		return
	_remote = remote
	_account = account
	_offer.clear()
	_offers.clear()
	_offers.add_item(tr("ui.trade.select"))
	_receipt.hide()
	_form_loaded = false
	_render()
	show()
	UiFocus.later(_close)
	_busy = true
	if recipient.is_empty():
		await _refresh_offers()
	else:
		var invited := await _remote.call_api(HTTPClient.METHOD_POST, PATH, {"to": recipient})
		if _ok(invited):
			_offer = invited["response"]
			_render()
		else:
			_show_problem(invited)
	_busy = false


func _browse() -> void:
	if not _busy and _remote != null:
		show_trade(_remote, _account)


func _process(delta: float) -> void:
	if not visible or _remote == null or _busy:
		return
	_elapsed += delta
	if _elapsed < 1.0:
		return
	_elapsed = 0.0
	_poll()


func _unhandled_input(event: InputEvent) -> void:
	if visible and event.is_action_pressed("ui_cancel"):
		get_viewport().set_input_as_handled()
		hide()


func _poll() -> void:
	_busy = true
	if _offer.is_empty():
		await _refresh_offers()
	elif _offer.get("status") in ["invited", "open"]:
		await _refresh_current()
	_busy = false


func _refresh_offers() -> void:
	var result := await _remote.call_api(HTTPClient.METHOD_GET, PATH)
	if not _ok(result):
		_show_problem(result)
		return
	var offers: Array = result["response"].get("offers", [])
	var recent: Array = result["response"].get("recent", [])
	_offers.clear()
	_offers.add_item(tr("ui.trade.select"))
	for offer: Dictionary in offers + recent:
		var peer: String = offer["recipient"] if offer["sender"] == _account else offer["sender"]
		var status_text := tr(STATUS[offer["status"]])
		_offers.add_item((tr("ui.trade.with_player") % peer) + "  ·  " + status_text)
		_offers.set_item_metadata(_offers.item_count - 1, offer)


func _choose_offer(index: int) -> void:
	if _busy or index == 0:
		return
	_busy = true
	_form_loaded = false
	_receipt.hide()
	var entry: Dictionary = _offers.get_item_metadata(index)
	_offer = {"id": str(entry["id"])}
	await _refresh_current()
	_busy = false



func _refresh_current() -> void:
	var result := await _remote.call_api(HTTPClient.METHOD_GET, "%s/%s" % [PATH, _offer["id"]])
	if _ok(result):
		await _show_offer(result["response"])
	else:
		_show_problem(result)


func _show_offer(offer: Dictionary) -> void:
	var load_form: bool = _offer.get("status") != "open" and offer.get("status") == "open"
	_offer = offer
	_render()
	if load_form:
		await _refresh_inventory()
	if offer.get("status") == "committed":
		await _show_receipt()
	_update_confirm()


func _reload_form() -> void:
	if _busy or _offer.get("status") != "open":
		return
	_busy = true
	await _refresh_inventory()
	_busy = false


func _show_receipt() -> void:
	var result := await _remote.call_api(HTTPClient.METHOD_GET, PATH + "/inventory")
	if not _ok(result):
		return
	var inventory: Dictionary = result["response"]
	var received := PackedStringArray()
	var peer := _contribution(false)
	var names := {}
	for item: Dictionary in inventory.get("gear", []):
		names[item["id"]] = _item_name(item["template_id"])
	for id: String in peer.get("gear", []):
		received.append(names.get(id, id.trim_prefix("account:")))
	for item: Dictionary in peer.get("supplies", []):
		received.append("%s ×%d" % [_item_name(item["item_id"]), int(item["quantity"])])
	if int(peer.get("ld", 0)) > 0:
		received.append("%d LD" % int(peer["ld"]))
	_receipt.text = tr("ui.trade.received") % (", ".join(received) if not received.is_empty() else tr("ui.trade.empty"))
	_receipt.text += "\n" + tr("ui.trade.balance") % [int(inventory["ld"]), int(inventory.get("occupied_slots", 0)), int(inventory.get("pack_slots", 0))]
	_receipt.show()


func _refresh_inventory() -> void:
	var result := await _remote.call_api(HTTPClient.METHOD_GET, PATH + "/inventory")
	if not _ok(result):
		_show_problem(result)
		return
	var inventory: Dictionary = result["response"]
	var own := _contribution(true)
	_gear.clear()
	_gear.fixed_icon_size = Vector2i(16, 16)
	for item: Dictionary in inventory.get("gear", []):
		var index := _gear.add_item(_item_name(item["template_id"]), UiArt.item_icon(item["template_id"]))
		_gear.set_item_metadata(index, item["id"])
		if item["id"] in own.get("gear", []):
			_gear.select(index, false)
	for previous: Node in _supplies.get_children():
		_supplies.remove_child(previous)
		previous.queue_free()
	var selected := {}
	for line: Dictionary in own.get("supplies", []):
		selected[line["item_id"]] = int(line["quantity"])
	for item: Dictionary in inventory.get("supplies", []):
		var row := HBoxContainer.new()
		_label(row, _item_name(item["item_id"]))
		var count := SpinBox.new()
		count.step = 1.0
		count.max_value = int(item["quantity"])
		count.value = int(selected.get(item["item_id"], 0))
		count.set_meta("item_id", item["item_id"])
		count.value_changed.connect(func(_value: float) -> void: _update_confirm())
		row.add_child(count)
		_supplies.add_child(row)
	_dust.max_value = int(inventory.get("ld", 0))
	_dust.value = int(own.get("ld", 0))
	_form_loaded = true
	_render()


func _act(verb: String) -> void:
	if _busy or not _offer.has("revision") or verb == "confirm" and _has_draft():
		return
	_busy = true
	var request := {"revision": int(_offer["revision"])}
	if verb == "edit":
		request["contribution"] = _draft()
	var result := await _remote.call_api(HTTPClient.METHOD_POST, "%s/%s/%s" % [PATH, _offer["id"], verb], request)
	if _ok(result):
		await _show_offer(result["response"])
	else:
		await _refresh_current()
		_show_problem(result)
	_busy = false


func _draft() -> Dictionary:
	var gear: Array[String] = []
	for index: int in _gear.get_selected_items():
		gear.append(str(_gear.get_item_metadata(index)))
	gear.sort()
	var supplies: Array[Dictionary] = []
	for row: HBoxContainer in _supplies.get_children():
		var count := row.get_child(1) as SpinBox
		if int(count.value) > 0:
			supplies.append({"item_id": count.get_meta("item_id"), "quantity": int(count.value)})
	return {"gear": gear, "supplies": supplies, "ld": int(_dust.value)}


func _has_draft() -> bool:
	if not _form_loaded:
		return true
	var accepted := _contribution(true)
	var supplies: Array[Dictionary] = []
	for line: Dictionary in accepted.get("supplies", []):
		supplies.append({"item_id": line["item_id"], "quantity": int(line["quantity"])})
	var draft := _draft()
	return draft["gear"] != accepted.get("gear", []) or draft["supplies"] != supplies or draft["ld"] != int(accepted.get("ld", 0))


func _render() -> void:
	var phase := str(_offer.get("status", ""))
	_status.text = tr(STATUS.get(phase, "ui.trade.select"))
	if _offer.has("revision"):
		_status.text += "  ·  " + tr("ui.trade.revision") % int(_offer["revision"])
	var reason := str(_offer.get("reason", ""))
	if REASONS.has(reason):
		_status.text += "\n" + tr(REASONS[reason])
	_mine.text = tr("ui.trade.mine") % _summary(_contribution(true))
	_peer.text = tr("ui.trade.peer") % _summary(_contribution(false))
	var is_sender: bool = _offer.get("sender") == _account
	if phase == "open":
		_mine.text += "  ·  " + _vote(is_sender)
		_peer.text += "  ·  " + _vote(not is_sender)
	_accept.disabled = phase != "invited" or is_sender
	_form.visible = phase == "open"
	_save.disabled = phase != "open" or not _form_loaded
	_update_confirm()
	_cancel.disabled = phase not in ["invited", "open"]


func _update_confirm() -> void:
	if _confirm == null:
		return
	var is_sender: bool = _offer.get("sender") == _account
	var unsaved := _has_draft()
	_pending_draft.visible = _form_loaded and unsaved
	_confirm.disabled = _offer.get("status") != "open" or unsaved \
		or bool(_offer.get("sender_confirmed" if is_sender else "recipient_confirmed", false))


func _vote(sender: bool) -> String:
	return tr("ui.trade.accepted_offer" if _offer.get("sender_confirmed" if sender else "recipient_confirmed", false) else "ui.trade.awaiting_offer")


func _contribution(own: bool) -> Dictionary:
	var sender: bool = _offer.get("sender") == _account
	return _offer.get("sender_offer" if sender == own else "recipient_offer", {})


func _summary(lines: Dictionary) -> String:
	var items := PackedStringArray()
	for id: String in lines.get("gear", []):
		items.append(id.trim_prefix("account:"))
	for item: Dictionary in lines.get("supplies", []):
		items.append("%s ×%d" % [_item_name(item["item_id"]), int(item["quantity"])])
	if int(lines.get("ld", 0)) > 0:
		items.append("%d LD" % int(lines["ld"]))
	return tr("ui.trade.empty") if items.is_empty() else ", ".join(items)


func _show_problem(result: Dictionary) -> void:
	var code := str(result.get("response", {}).get("code", result.get("transport_error", "invalid_response")))
	_status.text = tr("ui.trade.refused") % code


static func _item_name(template: String) -> String:
	var key := "canto1:item." + template.trim_prefix("canto1:") + ".name"
	var translated := TranslationServer.translate(key)
	return Localization.display(template) if translated == key else translated


static func _ok(result: Dictionary) -> bool:
	return int(result.get("status", 0)) in [200, 201] and result.get("response") is Dictionary


static func _label(parent: Node, caption: String) -> void:
	var label := Label.new()
	label.text = caption
	parent.add_child(label)


static func _button(parent: Node, caption: String, run: Callable) -> Button:
	var button := Button.new()
	button.text = caption
	button.pressed.connect(run)
	parent.add_child(button)
	return button
