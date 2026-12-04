extends "res://src/qa/expedition_package_driver.gd"
## Opt-in #307 machine run for one of two packaged clients in the shared Sanctuary town. Both walk and wait until they
## have seen the other avatar move; the host invites, the guest accepts, the host embarks the party and both clients
## start their campaign expedition. Prints an ordered trace ("SANCTUARY TRACE <json>") and "SANCTUARY PAIR PASS".
## Fixture: {"role": "host" | "guest", "record": "<capture directory or empty>", "mode": "trade" (optional)}.

const TIMEOUT_MS := 60000
const WALK_SECONDS := 1.5

var _town: SharedSanctuary
var _role := ""
var _partner := ""
var _trading := false
var _cooperating := false
var _canto_route := ""
var _production := false
var _warning := false
var _risk_light := -1
var _hunting := false
var _sync_dir := ""
var _elapsed := 0.0
var _frame := 0


func run(controller: Node, fixture_path: String) -> void:
	_controller = controller
	var test: Variant = JSON.parse_string(FileAccess.get_file_as_string(fixture_path))
	_town = controller.get("_shared")
	if not test is Dictionary or test.get("role") not in ["host", "guest"] or _town == null:
		_pair_fail("Needs an online client and a host or guest fixture")
		return
	_role = test["role"]
	_record = str(test.get("record", ""))
	_trading = test.get("mode") == "trade"
	_cooperating = test.get("mode") == "coop"
	_canto_route = str(test.get("scenario", ""))
	_production = test.get("production", false)
	_warning = test.get("warning", false)
	_risk_light = int(test["risk_light"]) if test.get("risk_light") != null else -1
	_hunting = test.get("mode") == "bounty"
	_sync_dir = str(test.get("sync", ""))
	var screen := _controller.get_node("UI/SanctuaryScreen") as SanctuaryScreen
	if not await _wait(func() -> bool: return _town.opened and _town.visible and not screen.visible, "enter the town"):
		return
	_trace("entered")
	var mode: String = test.get("mode", "")
	if not mode.is_empty():
		_town._services.show()
	if mode in ["quest-board", "quest-solo"]:
		await _quest_flow(mode)
		return
	if not await _wait(func() -> bool: return not _town.avatars().is_empty(), "see the partner"):
		return
	_partner = _town.avatars().keys()[0]
	if _trading:
		await _trade_flow()
		return
	if _cooperating:
		await _coop_flow()
		return
	if _hunting:
		await _bounty_flow()
		return
	var first := _partner_at()
	_trace("sees_partner")
	await _capture(_role + "-1-sees-partner")
	var walk := "walk_right" if _role == "host" else "walk_left"
	Input.action_press(walk)
	await get_tree().create_timer(WALK_SECONDS).timeout
	Input.action_release(walk)
	_trace("walked")
	if not await _wait(func() -> bool: return _partner_at() != Vector2.INF \
		and ((_partner_at() - first) * _town._map_scale).length() >= 40.0, "see the partner move"):
		return
	_trace("saw_partner_move")
	await _capture(_role + "-2-saw-partner-move")
	_controller._toggle_town_notebook()
	screen.tabs.current_tab = 1
	if not _embark_ids(FOUNDERS, false):  # each member chooses a company before the party embarks
		return
	_controller._show_town()
	_town._services.show()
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


func _process(delta: float) -> void:
	if not (_trading or _cooperating or _hunting) or _record.is_empty() or DisplayServer.get_name() == "headless":
		return
	_elapsed += delta
	if _elapsed < 0.2:
		return
	_elapsed = fmod(_elapsed, 0.2)
	var frame := get_viewport().get_texture().get_image()
	if frame.save_png(_record.path_join("frame-%05d.png" % _frame)) != OK:
		_pair_fail("Could not record a Sanctuary frame")
	_frame += 1


func _bounty_flow() -> void:
	if not _press("ui.bounty.title"):
		_pair_fail("The Sanctuary bounty board is missing")
		return
	var board: SanctuaryBounties = _town.get("_bounties")
	if not await _wait(func() -> bool: return not board.board.get("contracts", []).is_empty(), "read the bounty contract"):
		return
	_bounty_trace("board", board)
	if not await _wait(func() -> bool: return _bounty_button(board, "ui.bounty.join_area"), "enter the hunt area"):
		return
	if _role == "host":
		var contract: Dictionary = board.board["contracts"][0]
		var label := tr("ui.bounty.contract") % [contract["wanted"], int(board.board["reward_gold"])]
		if not await _wait(func() -> bool: return _bounty_button(board, label), "claim the visible eligible contract"):
			return
	if not await _wait(func() -> bool: return not board.hunt.is_empty(), "see both companies in the hunt"):
		return
	_bounty_trace("hunt", board)
	while board.hunt.get("state") == "active":
		var revision: int = board.hunt["revision"]
		if board.hunt.get("turn_owner") == _town.snapshot["you"]:
			await get_tree().create_timer(0.3).timeout
			var label := _bounty_action_label(board) if _role == "host" else "ui.combat.pass"
			if not await _wait(func() -> bool: return _bounty_button(board, label), "submit the owned hunt turn"):
				return
		if not await _wait(func() -> bool: return board.hunt["revision"] != revision or board.hunt["state"] != "active",
				"observe the next authoritative hunt decision"):
			return
	if board.hunt.get("state") != "hunter_won" or int(board.hunt["payout_gold"]) != (40 if _role == "host" else 0):
		_pair_fail("Unexpected hunt result: " + str(board.hunt))
		return
	_bounty_trace("settled", board)
	await get_tree().create_timer(1.5).timeout
	print("SANCTUARY BOUNTY PASS ", _role)
	get_tree().quit()


func _bounty_action_label(board: SanctuaryBounties) -> String:
	var view: Dictionary = board.hunt["view"]
	for action: Dictionary in view["actions"]:
		for target: String in action["target_ids"]:
			if target.begins_with(_partner + ":"):
				return "%s â†’ %s" % [Localization.display(action["skill_id"]), RankedArena.short_name(target)]
	return "ui.combat.pass"


func _bounty_button(board: SanctuaryBounties, label: String) -> bool:
	for button: Button in board.find_children("*", "Button", true, false):
		if button.text == label and button.is_visible_in_tree() and not button.disabled and not board.get("_busy"):
			button.pressed.emit()
			return true
	return false


func _bounty_trace(step: String, board: SanctuaryBounties) -> void:
	print("BOUNTY TRACE ", JSON.stringify({"step": step, "account": _town.snapshot["you"],
		"hunt": board.hunt.get("id", ""), "revision": board.hunt.get("revision", 0),
		"state": board.hunt.get("state", ""), "payout_gold": board.hunt.get("payout_gold", 0)}))


func _trade_flow() -> void:
	var host := _role == "host"
	var initial := await _trade_inventory()
	if initial.get("gear", []).is_empty():
		_pair_fail("Trade inventory has no eligible gear")
		return
	var own: String = initial["gear"][0 if host else initial["gear"].size() - 1]["id"]
	var incoming := ""
	for sale: bool in [false, true]:
		if not await _open_trade(host):
			return
		var trade := _town._trade
		if not await _wait(func() -> bool:
				return trade._form_loaded and not trade._busy and int(trade._offer.get("revision", -1)) == (0 if host else 1),
				"load the latest trade form"):
			return
		if not host and sale:
			trade._dust.value = 4
		else:
			var item := incoming if sale else own
			for index in range(trade._gear.item_count):
				if trade._gear.get_item_metadata(index) == item:
					trade._gear.select(index)
			if trade._draft()["gear"] != [item]:
				_pair_fail("Trade form does not contain the expected item")
				return
		trade._save.pressed.emit()
		if not await _wait(func() -> bool: return not trade._busy and not trade._confirm.disabled \
				and int(trade._offer.get("revision", -1)) == 2, "review revision 2"):
			return
		await get_tree().create_timer(1.0).timeout
		if not await _wait(func() -> bool: return not trade._busy and not trade._confirm.disabled, "submit confirmation"):
			return
		trade._confirm.pressed.emit()
		if not await _wait(func() -> bool: return not trade._busy and trade._offer.get("status") == "committed", "see committed trade"):
			return
		if not sale:
			incoming = trade._contribution(false)["gear"][0]
		var inventory := await _trade_inventory()
		var ids: Array = inventory.get("gear", []).map(func(row: Dictionary) -> String: return row["id"])
		var expected_ld := int(initial["ld"]) + ((4 if host else -4) if sale else 0)
		var expected_item := not sale or not host
		if ids.has(incoming) != expected_item or (not sale and ids.has(own)) or int(inventory.get("ld", -1)) != expected_ld:
			_pair_fail("Wrong authoritative inventory or LD after trade")
			return
		print("TRADE TRACE ", JSON.stringify({"role": _role, "sale": sale, "offer": trade._offer, "inventory": inventory}))
		await get_tree().create_timer(2.0).timeout
	print("SANCTUARY TRADE PASS ", _role)
	CantoAudio.for_tree(get_tree()).request_quit()


func _open_trade(host: bool) -> bool:
	if not await _wait(func() -> bool: return _press("ui.trade.title" if host else "ui.trade.pending"), "open the trade panel"):
		return false
	var trade := _town._trade
	if not host:
		if not await _wait(func() -> bool: return not trade._busy and _invitation_index(trade) > 0, "find the invitation"):
			return false
		var index := _invitation_index(trade)
		trade._offers.select(index)
		trade._offers.item_selected.emit(index)
		if not await _wait(func() -> bool: return not trade._busy and not trade._accept.disabled, "read the invitation"):
			return false
		trade._accept.pressed.emit()
	return true


func _invitation_index(trade: SanctuaryTrade) -> int:
	for index in range(1, trade._offers.item_count):
		if trade._offers.get_item_metadata(index).get("status") == "invited":
			return index
	return 0


func _trade_inventory() -> Dictionary:
	var result := await _town.remote.call_api(HTTPClient.METHOD_GET, SanctuaryTrade.PATH + "/inventory")
	return result.get("response", {})


func _quest_flow(mode: String) -> void:
	var solo := mode == "quest-solo"
	var host := _role == "host"
	if not _press("ui.quest_board.hall"):
		_pair_fail("Open the Guild Hall from the Town")
		return
	var hall = _town._guild_hall.get_child(0).get_child(0).get_child(0)
	hall.avatar.position = hall.map.anchor_position("quest_board")
	hall._follow_avatar()
	if not await _wait(func() -> bool: return _press("ui.quest_board.interact"), "open the physical Quest Board"):
		return
	var board: QuestBoard = hall.quest_board
	const API := "/sanctuary/quest-board/v1"
	var file := _sync_dir.path_join("quest-paper")
	if host:
		if not solo:
			if not await _wait(func() -> bool: return not board._busy and _press("ui.quest_board.activity"), "open board activity"):
				return
			if not await _wait(func() -> bool: return _press("ui.quest_board.form_party"), "form a party from the board"):
				return
			if not await _wait(func() -> bool: return not _party().is_empty(), "receive the forming party"):
				return
		var payload := {"kind": "expedition" if solo else "recruitment", "audience": "public",
			"subject_id": _canto_route,
			"expires_at": Time.get_datetime_string_from_unix_time(int(Time.get_unix_time_from_system()) + 1200) + "Z",
			"content": {"en": {"title": "Ossuary Well", "summary": "Leave from Sanctuary", "body": "Prepare for the Well."}}}
		if not solo:
			payload["party_id"] = _party()["id"]
		var post := await _town.remote.call_api(HTTPClient.METHOD_POST, API + "/posts", payload)
		if post.get("status") != 201:
			_pair_fail("Publish the fixture paper: " + str(post))
			return
		var output := FileAccess.open(file, FileAccess.WRITE)
		output.store_line(post["response"]["id"])
		output.close()
	if not await _wait(func() -> bool: return FileAccess.file_exists(file), "get the shared paper"):
		return
	var paper := FileAccess.get_file_as_string(file).strip_edges()
	board._return_to_list()
	board._refresh_list()
	if not await _wait(func() -> bool: return board._cards.has(paper) and not board._busy, "read the live paper"):
		return
	board._cards[paper].pressed.emit()
	if not solo:
		if not host:
			if not await _wait(func() -> bool: return _press("ui.quest_board.apply"), "apply to the advertised party"):
				return
			if not await _wait(func() -> bool: return _quest_has_text(board, "ui.quest_board.state_pending"), "see the pending application"):
				return
		if not await _barrier("applied"):
			return
		if host:
			board._read(paper)
			if not await _wait(func() -> bool: return _press("ui.quest_board.approve"), "hold the guest's seat"):
				return
			if not await _wait(func() -> bool: return _quest_has_text(board, "ui.quest_board.state_held"), "see the held seat"):
				return
		if not await _barrier("held"):
			return
		if not host:
			board._read(paper)
			if not await _wait(func() -> bool: return _press("ui.quest_board.confirm_seat"), "confirm the board seat"):
				return
		if not await _wait(func() -> bool: return _party().get("members", []).size() == 2, "see the confirmed crew"):
			return
		board._read(paper)
	if not await _wait(func() -> bool: return _press("ui.quest_board.prepare"), "prepare from the paper"):
		return
	var screen := _controller.get_node("UI/SanctuaryScreen") as SanctuaryScreen
	if not await _wait(func() -> bool: return _town.quest_preparation.get("paper_id") == paper \
			and screen.visible and screen.tabs.current_tab == 1,
			"open the existing preparation tab with the paper"):
		return
	if screen.selected_route() != _canto_route or not screen._route.disabled:
		_pair_fail("Preparation did not pin the paper's destination")
		return
	print(mode.to_upper(), " TRACE ", JSON.stringify({"step": "prepared", "paper": paper, "route": _canto_route}))
	if not _embark_ids(FOUNDERS if solo else ["knight_1", "rogue_2"]):
		return
	if not solo:
		if not await _wait(func() -> bool: return _town.notice.text in [tr("ui.quest_board.ready_count") % 1,
				tr("ui.quest_board.ready_count") % 2], "confirm the existing roster"):
			return
		if not await _barrier("rosters-ready"):
			return
		if host and not _press("ui.shared.embark_together"):
			_pair_fail("Click the leader's final embark")
			return
	if not await _wait(func() -> bool: return _view().get("type") == "exploration", "start the chosen expedition"):
		return
	var run: String = _controller.get("_session_id") if solo else _controller.get("_coop_id")
	print(mode.to_upper(), " TRACE ", JSON.stringify({"step": "embarked", "expedition": run, "paper": paper, "route": _canto_route}))
	print("SANCTUARY ", mode.to_upper(), " PASS ", _role)
	CantoAudio.for_tree(get_tree()).request_quit()


func _quest_has_text(board: QuestBoard, key: String) -> bool:
	for label: Label in board.find_children("*", "Label", true, false):
		if label.is_visible_in_tree() and label.text.contains(tr(key)):
			return true
	return false


func _coop_flow() -> void:
	var host := _role == "host"
	if not await _wait(func() -> bool: return _press("ui.shared.invite" if host else "ui.shared.accept"), "form the co-op party"):
		return
	if not await _wait(func() -> bool: return _party().get("members", []).size() == 2, "see both party members"):
		return
	var screen := _controller.get_node("UI/SanctuaryScreen") as SanctuaryScreen
	if _canto_route.is_empty():
		_controller._toggle_town_notebook()
		screen.tabs.current_tab = 1
	else:
		if not _press("ui.coop.choose") or not await _wait(func() -> bool: return screen.visible and screen.tabs.current_tab == 1, "open the real route selector"):
			return
		if not screen.select_route(_canto_route):
			_pair_fail("Scheduled V4 route is unavailable from the roster UI")
			return
		if _risk_light > 0:
			var risk := screen.ranks.get_node_or_null("Risk") as Label
			if risk == null or not risk.is_visible_in_tree() or risk.text != tr("ui.sanctuary.world_modifier") % _risk_light:
				_pair_fail("The activated Ruins modifier is missing from the displayed risk preview")
				return
			print("CANTO PACK RISK ", _risk_light)
	if not _embark_ids(["knight_1", "rogue_2"]):
		return
	if not await _wait(func() -> bool: return _town.notice.text == "ui.coop.ready", "confirm our co-op roster"):
		return
	if not await _barrier("ready"):
		return
	if host and not _press("ui.shared.embark_together"):
		_pair_fail("Co-op embark button was unavailable")
		return
	var ossuary := _canto_route == "canto1:root_mother" and not _production
	var entry := "a1" if ossuary else "room-0"
	if not await _wait(func() -> bool: return _view().get("room_id") == entry, "enter the shared expedition"):
		return
	_coop_trace("embarked")
	if ossuary:
		await _coop_ossuary_entry(host)
		return
	if not _canto_route.is_empty():
		await _coop_v4(host)
		return
	if not await _coop_move("south", "room-1"):
		return
	if host and not await _action_coop({"type": "interact", "member_id": "rogue_2", "supply_id": "key"}, _has_watch_relic):
		return
	if not await _coop_move("west", "room-2") or not await _barrier("joint-entry"):
		return
	if host and not await _approach_coop():
		return
	if not await _fight_coop("first_joint", 4, false):
		return
	if not await _coop_move("west", "room-3") or not await _coop_move("south", "room-4"):
		return
	if not await _action_coop({"type": "interact", "member_id": "rogue_2"},
			func() -> bool: return "move" in _view().get("expedition", {}).get("actions", [])):
		return
	if not await _coop_move("east" if host else "west", "room-9" if host else "room-5") or not await _approach_coop():
		return
	if not await _fight_coop("separate", 2, not host):
		return
	if host and not await _coop_move("west", "room-4"):
		return
	if _view().get("room_id") != "room-4":
		_pair_fail("Guest did not retreat back to the regroup point")
		return
	if not await _coop_move("west", "room-5") or not await _barrier("regrouped"):
		return
	if host and not await _approach_coop():
		return
	if not await _fight_coop("later_joint", 4, false):
		return
	if not await _coop_move("south", "room-6") or not await _coop_move("west", "room-7"):
		return
	if not await _action_coop({"type": "interact", "member_id": "knight_1"},
			func() -> bool: return _view().get("expedition", {}).get("feature") != "objective"):
		return
	if not await _coop_move("south", "room-8") or not await _action_coop({"type": "extract"},
			func() -> bool: return _view().get("ending") == "full_extraction"):
		return
	_coop_trace("extracted")
	await get_tree().create_timer(1.0).timeout
	print("SANCTUARY COOP PASS ", _role)
	CantoAudio.for_tree(get_tree()).request_quit()


func _coop_ossuary_entry(host: bool) -> void:
	_hud = _controller.get_node("UI/ExplorationHud") as ExplorationHud
	_room = _controller.get_node("ExplorationRoom") as ExplorationRoom
	for beat in range(4):
		var token := "ossuary_operation_a1_1_%d" % maxi(0, beat - 1)
		if not await _wait(func() -> bool:
			var station: Dictionary = _view().get("expedition", {}).get("ossuary_station", {})
			return station.get("input") == token and bool(station.get("started")) == (beat > 0)
		, "sync the shared rope station"):
			return
		if not await _barrier("ossuary-beat-%d" % beat):
			return
		if host == (beat % 2 == 0):
			_room.player.position = _room._station_marker.position
			_room._update_station_proximity()
			var ready: Button = _hud._buttons["interact"]
			if not await _wait(func() -> bool: return not ready.disabled, "wait for the rope action to open"):
				return
			if _hud.request_action("interact") != OK:
				_pair_fail("The shared rope action could not be sent")
				return
		if not await _wait(func() -> bool:
			var station: Dictionary = _view().get("expedition", {}).get("ossuary_station", {})
			return station.get("started", false) if beat == 0 else station.get("input") != token
		, "observe the partner's rope action"):
			return
	if not await _barrier("ossuary-rope-complete"):
		return
	var station: Dictionary = _view().get("expedition", {}).get("ossuary_station", {})
	if station.get("step") != 2 or station.get("started", true):
		_pair_fail("The shared rope operation did not advance both clients")
		return
	_coop_trace("shared-rope")
	if not await _barrier("ossuary-rope-observed"):
		return
	print("SANCTUARY COOP PASS ", _role)
	get_tree().quit()


func _coop_v4(host: bool) -> void:
	if _production and not _warning and not await _v4_split_and_regroup(host):
		return
	var trail := ["room-5", "room-10", "room-6", "room-11", "room-1"]
	var observed_seed := false
	for next: String in trail:
		var view := _view()
		var data: Dictionary = view.get("expedition", {})
		observed_seed = observed_seed or data.has("room_seed")
		if data.get("feature") == "trap":
			if not await _action_coop({"type": "interact", "member_id": "rogue_2"},
					func() -> bool: return _view()["expedition"]["feature"] != "trap"):
				return
		if not await _v4_step(next):
			return
	if not observed_seed:
		_pair_fail("No seeded V4 room reached")
		return
	if not await _barrier("v4-boss"):
		return
	if host and not await _approach_coop():
		return
	if not await _fight_coop("v4-joint-boss", 4, false):
		return
	if _warning:
		await _v4_warning(host)
		return
	if not await _v4_step("room-2"):
		return
	if not await _action_coop({"type": "interact", "member_id": "knight_1"},
			func() -> bool: return _view()["expedition"]["feature"] != "objective"):
		return
	_coop_trace("v4-objective")
	if not await _v4_step("room-3") or not await _action_coop({"type": "extract"},
			func() -> bool: return _view().get("ending") == "full_extraction"):
		return
	_coop_trace("v4-extracted")
	await get_tree().create_timer(1.0).timeout
	print("SANCTUARY COOP PASS ", _role)
	CantoAudio.for_tree(get_tree()).request_quit()


func _v4_warning(host: bool) -> void:
	if host:
		if not await _v4_step("room-2") or not await _v4_step("room-3"):
			return
	else:
		for room_id: String in ["room-11", "room-6", "room-10", "room-5", "room-8", "room-4"]:
			if not await _v4_step(room_id):
				return
		if not await _approach_coop() or not await _v4_request_assistance():
			return
	if not await _barrier("v4-assistance-requested"):
		return
	if host:
		await _controller.call("_command", {"type": "extract"})
		var panel: ConfirmPanel
		for node: Node in _controller.get_node("UI").get_children():
			if node is ConfirmPanel and node.yes.text == "ui.bounty.confirm_exit":
				panel = node
				break
		if panel == null or not panel.is_visible_in_tree():
			_pair_fail("No visible bounty warning before early extraction")
			return
		_coop_trace("v4-bounty-warning")
		await get_tree().create_timer(1.0).timeout
		panel.yes.pressed.emit()
		if not await _wait(func() -> bool: return _view().get("ending") == "partial_extraction", "confirm early extraction"):
			return
		_coop_trace("v4-bounty-confirmed")
	if not await _barrier("v4-warning-confirmed"):
		return
	if not host:
		for _turn in range(70):
			if _view().get("type") != "combat":
				break
			if not await _wait(func() -> bool: return _view().get("type") != "combat" or _owns_coop_turn(),
					"wait for the abandoned company turn"):
				return
			if _view().get("type") == "combat":
				var can_retreat: bool = _view().get("retreat", {}).get("available", false)
				await _controller.call("_command", {"type": "retreat" if can_retreat else "pass_turn"})
		if _view().get("type") == "exploration" and not await _action_coop({"type": "desperate_retreat"},
				func() -> bool: return _view().get("type") == "complete"):
			return
		if _view().get("type") != "complete":
			_pair_fail("The abandoned company did not resolve its expedition")
			return
		_coop_trace("v4-abandoned-settled")
	await get_tree().create_timer(1.0).timeout
	print("SANCTUARY COOP PASS ", _role)
	CantoAudio.for_tree(get_tree()).request_quit()


func _v4_request_assistance() -> bool:
	for _turn in range(70):
		if not await _wait(func() -> bool: return _view().get("type") != "combat" or _owns_coop_turn(),
				"wait for the separate patrol"):
			return false
		if _view().get("type") != "combat":
			break
		var state: Dictionary = _controller.get("_coop")
		if state.get("assistance_available", false):
			await _controller.call("_signal_bounty_assistance", "request")
			_coop_trace("v4-assistance-requested")
			return true
		await _controller.call("_command", {"type": "pass_turn"})
	_pair_fail("The separate patrol never put a party member in Last Breath")
	return false


func _v4_split_and_regroup(host: bool) -> bool:
	var approach := ["room-5", "room-8", "room-4"] if host else ["room-5", "room-10", "room-6", "room-11", "room-1"]
	for room_id: String in approach:
		if not await _v4_step(room_id):
			return false
	if not await _barrier("v4-at-separate-rooms") or not await _approach_coop():
		return false
	if not await _fight_coop("v4-separate", 2, true):
		return false
	var regroup := ["room-8", "room-5"] if host else ["room-11", "room-6", "room-10", "room-5"]
	for room_id: String in regroup:
		if not await _v4_step(room_id):
			return false
	if not await _barrier("v4-regrouped"):
		return false
	_coop_trace("v4-regrouped")
	return true


func _v4_step(next: String) -> bool:
	var view := _view()
	if view.get("room_id") == next:
		return true
	var cells := {}
	for row: Dictionary in view["expedition"]["map"]:
		cells[row["room_id"]] = Vector2i(int(row["x"]), int(row["y"]))
	if not cells.has(view["room_id"]) or not cells.has(next):
		_pair_fail("V4 route missing room " + next)
		return false
	var direction: String = DIRECTIONS.get(cells[next] - cells[view["room_id"]], "")
	if direction not in view["exits"]:
		_pair_fail("V4 route missing exit to " + next)
		return false
	return await _coop_move(direction, next)


func _coop_move(direction: String, room: String) -> bool:
	return await _action_coop({"type": "move", "exit_id": direction}, func() -> bool: return _view().get("room_id") == room)

func _has_watch_relic() -> bool:
	var pack: Array = _view().get("expedition", {}).get("pack", [])
	return pack.any(func(item: Dictionary) -> bool: return item.get("id") == "watch_relic")



func _approach_coop() -> bool:
	return await _action_coop({"type": "approach", "member_id": "knight_1", "initiative": "party"},
			func() -> bool: return _view().get("type") == "combat")


func _action_coop(command: Dictionary, done: Callable) -> bool:
	for _attempt in range(5):
		if done.call():
			return true
		if not await _idle():
			break
		await _controller.call("_command", command)
		if done.call():
			return true
		await get_tree().create_timer(0.65).timeout
	_pair_fail("Could not finish " + JSON.stringify(command) + " at " + str(_view().get("room_id", _view().get("outcome", ""))))
	return false


func _fight_coop(label: String, size: int, retreat: bool) -> bool:
	if not await _wait(func() -> bool: return _view().get("type") == "combat", "open " + label):
		return false
	var units: Array = _view().get("combatants", []).filter(func(unit: Dictionary) -> bool: return unit["side"] == "party")
	if units.size() != size:
		_pair_fail("Incorrect initial combat roster for " + label)
		return false
	_coop_trace(label)
	if not await _barrier(label):
		return false
	for _turn in range(70):
		if not await _wait(func() -> bool: return _view().get("type") != "combat" or _owns_coop_turn(), "wait for our turn in " + label):
			return false
		if _view().get("type") == "exploration":
			return true
		if _view().get("type") != "combat":
			break
		var command := {"type": "pass_turn"}
		if retreat and _view().get("retreat", {}).get("available", false):
			command = {"type": "retreat"}
		else:
			var enemies: Array = _view()["combatants"].filter(func(unit: Dictionary) -> bool: return unit["side"] == "enemy")
			for action: Dictionary in _view().get("actions", []):
				var targets: Array = enemies.filter(func(unit: Dictionary) -> bool: return unit["id"] in action["target_ids"])
				if not targets.is_empty():
					command = {"type": "use_skill", "skill_id": action["skill_id"], "target_id": targets[0]["id"]}
					break
		await _controller.call("_command", command)
	_pair_fail("Combat did not return to the expedition in " + label)
	return false


func _owns_coop_turn() -> bool:
	var state: Dictionary = _controller.get("_coop")
	return not _controller.get("_busy") and state.get("turn_owner") == state.get("account")


func _barrier(name: String) -> bool:
	var own := FileAccess.open(_sync_dir.path_join(_role + "-" + name), FileAccess.WRITE)
	if own == null:
		_pair_fail("Could not synchronize " + name)
		return false
	own.close()
	var other := "guest" if _role == "host" else "host"
	return await _wait(func() -> bool: return FileAccess.file_exists(_sync_dir.path_join(other + "-" + name)), "synchronize " + name)


func _coop_trace(step: String) -> void:
	var state: Dictionary = _controller.get("_coop")
	var view := _view()
	print("COOP TRACE ", JSON.stringify({"step": step, "role": _role, "expedition": state.get("expedition_id"),
		"account": _town.snapshot.get("you"), "room": view.get("room_id"), "encounter": state.get("encounter_id"), "decision": state.get("decision_id"),
		"settlement": view.get("settlement")}))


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
	if _trading or _cooperating:
		CantoAudio.for_tree(get_tree()).request_quit(1)
	else:
		get_tree().quit(1)
