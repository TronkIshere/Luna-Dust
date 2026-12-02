extends SceneTree
## #307 shared town presentation: other players' avatars come from the Canto class SpriteFrames, updates are ordered by
## seq, absent players disappear, invitation and party buttons follow the authoritative snapshot. Headless, no server.

var failures := 0


class TraceSession extends RemoteSession:
	func _init() -> void:
		super("http://127.0.0.1", "/fixture")

	func call_api(method: int, path: String, _body: Variant = null, _extra_header: String = "") -> Dictionary:
		assert(method == HTTPClient.METHOD_GET and path == SanctuaryMarket.API + "/listings/1/trace")
		return {"status": 200, "response": {"lots": [
			{"lot": 14, "origin": "extraction", "coop": true, "item": "canto1:mineral_flint", "quantity": 1,
				"deposit": "canto1:ossuary.p1:canto1:mineral_flint", "inputs": [], "sales": []},
			{"lot": 17, "origin": "forge", "item": "canto1:forge_d01", "quantity": 2, "listed_quantity": 1,
				"inputs": [{"lot": 14, "quantity": 1}], "sales": [{"listing": 1, "quantity": 1}]},
		]}}


func _initialize() -> void:
	_run.call_deferred()


func _snapshot(players: Array, invitations: Array = [], party: Variant = null) -> Dictionary:
	return {"you": "7", "area": {"width": 384, "height": 224, "max_speed": 140}, "players": players,
		"invitations": invitations, "party": party}


func _run() -> void:
	for role: String in SharedSanctuary.AVATARS:
		var frames := CharacterArt.frames(role, false)
		check(frames != null and frames.get_frame_count(&"walk_NW") == 4
			and frames.get_frame_texture(&"walk_NW", 0).get_size() == Vector2(64, 64), role + " uses the class walk set")
	check(PlaceholderArt.sanctuary_tile("sanctuary_floor_0") != null and PlaceholderArt.sanctuary_tile("missing") == null,
		"Sanctuary floor tiles come from the tile sheet")

	var town := SharedSanctuary.new()
	root.add_child(town)
	check(town.present({"players": []}) == ERR_INVALID_DATA, "a malformed snapshot is rejected")
	var me := {"account": "7", "x": 100, "y": 100, "seq": "0"}
	check(town.present(_snapshot([me, {"account": "9", "x": 50, "y": 60, "seq": "4"}])) == OK, "a snapshot is presented")
	var other: AnimatedSprite2D = town.avatars().get("9")
	check(town.avatars().size() == 1 and other != null and other.sprite_frames != null, "the other player has an avatar")
	check(other.get_meta("target") == Vector2(50, 60), "the avatar targets the server position")
	check(other.sprite_frames == CharacterArt.frames("rogue", false), "the guest sees the authored Rogue model")
	town._animate(other, Vector2(2, -2))
	check(other.animation == &"walk_NE" and other.is_playing(), "party avatars animate diagonal movement")
	town._animate(other, Vector2.ZERO)
	check(other.animation == &"walk_NE" and other.frame == 0 and not other.is_playing(), "idle retains the last facing")
	town.present(_snapshot([me, {"account": "9", "x": 80, "y": 60, "seq": "6"}]))
	town.present(_snapshot([me, {"account": "9", "x": 0, "y": 0, "seq": "5"}]))
	check(other.get_meta("target") == Vector2(80, 60), "an older seq never moves the avatar back")
	check(_buttons(town, "ui.shared.invite") == 1, "an invite button per other player")

	town.present(_snapshot([me, {"account": "9", "x": 80, "y": 60, "seq": "6"}],
		[{"id": "3", "from": "9", "to": "7"}]))
	check(_buttons(town, "ui.shared.accept") == 1 and _buttons(town, "ui.shared.decline") == 1, "an incoming invitation")
	var party := {"id": "1", "leader": "7", "status": "forming", "members": ["7", "9"]}
	town.present(_snapshot([me, {"account": "9", "x": 80, "y": 60, "seq": "6"}], [], party))
	check(_buttons(town, "ui.shared.embark_together") == 1 and _buttons(town, "ui.shared.invite") == 0, "the leader can embark the party")

	var embarked := [false]
	town.party_embarked.connect(func() -> void: embarked[0] = true)
	town.opened = true
	party["status"] = "embarked"
	town.present(_snapshot([], [], party))
	check(embarked[0] and not town.opened, "the party embark is announced once and the town closes")
	await process_frame
	check(town.avatars().is_empty(), "players who left are removed")
	town.queue_free()

	var market := SanctuaryMarket.new()
	root.add_child(market)
	market._view = {"now": 1, "listings": [{"id": 1, "item": "canto1:mineral_quartz", "quantity": 4,
		"price_minor": 2000000, "expires_at": 86401, "buyable": true, "mine": false}]}
	market._render_browse()
	check(_buttons(market._browse_rows, "ui.market.take_lot") == 1, "an empty search shows the purchasable lot")
	market._search.text = "no match"
	market._render_browse()
	check(_buttons(market._browse_rows, "ui.market.take_lot") == 0, "a search hides unrelated lots")
	market._orders = {"now": 1, "orders": [
		{"id": 2, "item": "canto1:forge_v01", "quantity": 1, "net_minor": 1900000, "expires_at": 259201,
			"mine": false, "supplying": false, "claimed": false},
		{"id": 3, "item": "canto1:mineral_quartz", "quantity": 4, "net_minor": 950000, "expires_at": 3601,
			"mine": false, "supplying": true, "claimed": true},
		{"id": 4, "item": "canto1:mineral_quartz", "quantity": 4, "net_minor": 950000, "expires_at": 3601,
			"mine": true, "supplying": false, "claimed": true}],
		"mine": [{"id": 1, "item": "canto1:mineral_quartz", "quantity": 4, "status": "settled"}]}
	market._render_orders()
	check(_buttons(market._order_rows, "ui.orders.accept") == 1 and _buttons(market._order_rows, "ui.orders.deliver") == 1,
		"a wallet-free guild can accept an open order and deliver the one it claimed")
	check(market._order_rows.find_children("*", "Button", true, false).filter(
		func(b: Button) -> bool: return b.text == "ui.orders.cancel" and b.disabled).size() == 1,
		"a funder cannot cancel an order while a supplier holds it")
	var remote := TraceSession.new()
	root.add_child(remote)
	market._remote = remote
	await market._open_trace(1)
	check(market._trace_dialog.visible and market._trace_rows.get_child_count() == 2,
		"the source dialog lists a mined root and its crafted output")
	market._trace_dialog.hide()
	remote.queue_free()
	market.queue_free()
	print("shared_sanctuary_test: ", "PASS" if failures == 0 else "FAIL")
	quit(0 if failures == 0 else 1)


func _buttons(node: Node, label: String) -> int:
	return node.find_children("*", "Button", true, false).filter(func(b: Button) -> bool: return b.text == label).size()


func check(condition: bool, label: String) -> void:
	if condition:
		print("PASS ", label)
	else:
		failures += 1
		push_error("FAIL " + label)
