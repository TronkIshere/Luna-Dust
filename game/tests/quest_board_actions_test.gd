extends SceneTree


class Feed extends RefCounted:
	var event_state := "not_registered"
	var party_state := "held"
	var sent: Array[String] = []

	func request(path: String, method := HTTPClient.METHOD_GET) -> Dictionary:
		if method == HTTPClient.METHOD_POST:
			sent.append(path)
			if path.ends_with("/register"):
				event_state = "waitlisted"
			elif path.ends_with("/confirm"):
				party_state = "confirmed"
			return {"status": 200, "response": {}}
		if path == "/registrations":
			return {"status": 200, "response": {"registrations": []}}
		if path == "/applications":
			return {"status": 200, "response": {"applications": [{
				"id": "7", "paper_id": "recruit", "status": party_state, "title": "Recruitment",
				"server_time": "2026-11-30T04:00:00Z", "deadline_at": "2026-11-30T04:02:00Z",
			}]}}
		return {"status": 200, "response": {"registration": "full", "status": event_state, "waitlist_position": 1}}


func _initialize() -> void:
	_run.call_deferred()


func _run() -> void:
	Localization.set_language("en", false)
	var feed := Feed.new()
	var actions := QuestBoardActions.new()
	root.add_child(actions)
	actions.show_paper(feed, {"id": "evt", "kind": "event"})
	var signup := _button(actions, "ui.quest_board.join_waitlist")
	if not _check(signup != null, "a full event offers the waitlist"):
		return
	signup.pressed.emit()
	if not _check(feed.sent == ["/posts/evt/registration/register"] and _text(actions).contains("Waitlist position 1"),
			"signup displays the position returned by the server"):
		return
	actions.show_activity(feed)
	var confirm := _button(actions, "ui.quest_board.confirm_seat")
	if not _check(confirm != null and not confirm.disabled and _text(actions).contains("120"),
			"the activity view restores the held seat and server countdown"):
		return
	confirm.pressed.emit()
	if not _check(feed.sent.back() == "/applications/7/confirm" and _text(actions).contains("Confirmed"),
			"confirmation displays the new state"):
		return
	feed.party_state = "expired"
	actions.show_activity(feed)
	if not _check(_button(actions, "ui.quest_board.confirm_seat") == null and _text(actions).contains("Hold expired"),
			"expired holds have no confirmation action"):
		return
	print("PASS Quest Board UI: waitlist position, reconnect deadline, confirmation and expiry.")
	quit()


func _button(node: Node, key: String) -> Button:
	for child: Node in node.get_children():
		if child is Button and child.text == key:
			return child
		var found := _button(child, key)
		if found != null:
			return found
	return null


func _text(node: Node) -> String:
	var text := ""
	for child: Node in node.get_children():
		if child is Label:
			text += child.text + "\n"
		text += _text(child)
	return text


func _check(ok: bool, message: String) -> bool:
	if not ok:
		printerr("FAIL Quest Board actions: " + message)
		quit(1)
	return ok
