extends SceneTree

const GEAR := "account:1:knight_1.weapon"

class TradeSession extends RemoteSession:
	var offer := {"id": "1", "sender": "1", "recipient": "2", "revision": 0, "status": "open",
		"sender_confirmed": false, "recipient_confirmed": false, "sender_offer": {"gear": [], "supplies": [], "ld": 0},
		"recipient_offer": {"gear": [], "supplies": [], "ld": 0}}
	var edits := 0
	var confirmations := 0

	func _init() -> void:
		super("http://127.0.0.1", "/fixture")

	func call_api(_method: int, path: String, body: Variant = null, _extra_header: String = "") -> Dictionary:
		if _method == HTTPClient.METHOD_GET and path == SanctuaryTrade.PATH:
			return {"status": 200, "response": {"offers": [], "recent": [offer.duplicate(true)]}}
		if path.ends_with("/inventory"):
			return {"status": 200, "response": {"gear": [{"id": GEAR, "template_id": "canto1:knight_longsword"}],
				"supplies": [], "ld": 10}}
		if path.ends_with("/edit"):
			edits += 1
			offer["revision"] = int(body["revision"]) + 1
			offer["sender_offer"] = body["contribution"]
		elif path.ends_with("/confirm"):
			if int(body["revision"]) != int(offer["revision"]):
				return {"status": 409, "response": {"code": "trade_stale_revision"}}
			confirmations += 1
			offer["sender_confirmed"] = true
		return {"status": 200, "response": offer.duplicate(true)}


var failures := 0


func _initialize() -> void:
	_run.call_deferred()


func _run() -> void:
	var service := TradeSession.new()
	root.add_child(service)
	var panel := SanctuaryTrade.new()
	root.add_child(panel)
	await panel.show_trade(service, "1", "2")
	await panel._show_offer(service.offer.duplicate(true))
	await panel._reload_form()
	_check(not panel._confirm.disabled, "Rendered revision is initially confirmable")
	panel._gear.select(0, false)
	panel._update_confirm()
	_check(panel._confirm.disabled, "Unsaved gear cannot be confirmed as a saved offer")
	await panel._act("confirm")
	_check(service.confirmations == 0, "Unsaved lines never send a confirm request")
	await panel._act("edit")
	_check(service.edits == 1 and service.offer["sender_offer"]["gear"] == [GEAR], "Save sends a stable owned item ID")
	_check(not panel._confirm.disabled, "Saved offer can be confirmed")
	await panel._act("confirm")
	_check(service.confirmations == 1 and panel._confirm.disabled, "Confirm uses the latest accepted revision")
	Localization.set_language("vi", false)
	await panel._show_offer(service.offer.duplicate(true))
	_check(panel._mine.text.begins_with("Đề nghị của bạn"), "Vietnamese offer labels")
	var committed := service.offer.duplicate(true)
	committed["status"] = "committed"
	committed["recipient_offer"]["ld"] = 4
	committed["recipient_offer"]["gear"] = ["account:2:rogue_2.armor"]
	service.offer = committed
	await panel.show_trade(service, "1")
	await panel._choose_offer(1)
	_check(panel._receipt.visible and "4 LD" in panel._receipt.text and "10 LD" in panel._receipt.text,
		"The receipt shows both received and current LD")
	_check("2:rogue_2.armor" in panel._receipt.text, "A reopened receipt retains gear no longer in stock")
	Localization.set_language("en", false)
	panel.queue_free()
	service.queue_free()
	await process_frame
	quit(0 if failures == 0 else 1)


func _check(condition: bool, summary: String) -> void:
	print("PASS " if condition else "FAIL ", summary)
	if not condition:
		failures += 1
