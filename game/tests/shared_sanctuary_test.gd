extends SceneTree
## #307 shared town presentation: other players' avatars come from the Canto class SpriteFrames, updates are ordered by
## seq, absent players disappear, invitation and party buttons follow the authoritative snapshot. Headless, no server.

var failures := 0


class MemorySession extends RemoteSession:
	var shared := false

	func _init() -> void:
		super("http://127.0.0.1", "/fixture")

	func call_api(method: int, path: String, body: Variant = null, _extra_header: String = "") -> Dictionary:
		if method == HTTPClient.METHOD_POST:
			assert(path == "/coop/v1/legacy/share" and body["member"] == "knight_5" and body["kind"] == "memorial")
			shared = body["visible"]
		var grave := {"route": "canto1:root_mother", "place": "a1", "cause": "combat", "at": "2026-12-22"}
		if path == "/coop/v1/legacy/7":
			var page := {"entry": grave, "kind": "memorial", "role": "knight"}
			return {"status": 200, "response": {"published": [page] if shared else []}}
		var stats := {"trips": 1, "victories": 2, "bosses": 0, "rescues": 1, "escapes": 1}
		return {"status": 200, "response": {"characters": [
			{"member": "knight_1", "stats": stats, "milestones": {}, "companions": [], "recent": []},
			{"member": "knight_5", "stats": stats, "milestones": {"memorial": grave},
				"shared": ["memorial"] if shared else [], "companions": [{"together": 1}],
				"recent": [{"at": grave["at"], "route": grave["route"], "fallen": true}]}
		]}}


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


class TownController extends "res://src/ranked_combat.gd":
	func _start() -> void:
		pass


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
	check(other.get_meta("target") == Vector2(50, 60) * town._map_scale, "the avatar targets the server position on the authored map")
	check(other.sprite_frames == CharacterArt.frames("rogue", false), "the guest sees the authored Rogue model")
	town._animate(other, Vector2(2, -2))
	check(other.animation == &"walk_NE" and other.is_playing(), "party avatars animate diagonal movement")
	town._animate(other, Vector2.ZERO)
	check(other.animation == &"walk_NE" and other.frame == 0 and not other.is_playing(), "idle retains the last facing")
	town.present(_snapshot([me, {"account": "9", "x": 80, "y": 60, "seq": "6"}]))
	town.present(_snapshot([me, {"account": "9", "x": 0, "y": 0, "seq": "5"}]))
	check(other.get_meta("target") == Vector2(80, 60) * town._map_scale, "an older seq never moves the avatar back")
	check(town._map.data["id"] == "canto1:z4_poor_quarter", "Town uses the Sanctuary street in Canto I")
	town._show_region_map()
	check(town._region_map.location == town._map.data["id"] and town._region_map._links.size() == 8
		and town._overlay_visible(), "The region map highlights Sanctuary and follows the authored exits")
	town._region_map._dismiss()
	check(not town._overlay_visible(), "Closing the map returns control to the street")

	var square := town._map.anchor_position("square")
	town._position = square
	var sent_at := town.own_position().round()
	town._position += Vector2(10, 0)
	var predicted := town._position
	town._acknowledge_move(sent_at, sent_at)
	check(town._position == predicted and town._correction_offset == Vector2.ZERO,
		"An accepted delayed move preserves the progress made since the request")
	town._acknowledge_move(sent_at, sent_at - Vector2(1, 0))
	check(town._position.is_equal_approx(predicted - Vector2(town._map_scale.x, 0))
		and (town._position + town._correction_offset).is_equal_approx(predicted),
		"A clamped move corrects only the rejected distance and keeps the displayed character continuous")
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
	var session := MemorySession.new()
	root.add_child(session)
	town.ledger.remote = session
	await town.ledger.open("7:knight_5")
	await process_frame
	check(town.ledger.visible and town.ledger._selected == "knight_5" and town.ledger._nav.get_child_count() == 4,
		"Party opens the right Knight while the street is hidden")
	await town.ledger._share("memorial", true)
	check(session.shared, "the selected memorial can be shared")
	town.ledger.hide()
	await town.ledger.open("", "7")
	check(town.ledger._nav.get_child_count() == 1 and town.ledger._rows.get_child_count() == 3,
		"public pages omit companions and roster")
	town.ledger.hide()
	session.queue_free()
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
	await _check_town_notebook()
	print("shared_sanctuary_test: ", "PASS" if failures == 0 else "FAIL")
	quit(0 if failures == 0 else 1)


func _buttons(node: Node, label: String) -> int:
	return node.find_children("*", "Button", true, false).filter(func(b: Button) -> bool: return b.text == label).size()


func _check_town_notebook() -> void:
	var controller := (load("res://scenes/expedition.tscn") as PackedScene).instantiate()
	controller.set_script(TownController)
	root.add_child(controller)
	controller._mount_town(null)
	var street: SharedSanctuary = controller._shared
	var book: SanctuaryScreen = controller._sanctuary
	var tabs_before := book.tabs.get_tab_count()
	controller._show_town()
	check(street.get_parent() == book.get_parent() and street.visible and not book.visible
		and tabs_before == 4, "Sanctuary is a separate scene surface and the company book has no Town tab")
	for expected: bool in [true, false]:
		var tab := InputEventKey.new()
		tab.physical_keycode = KEY_TAB
		tab.pressed = true
		Input.parse_input_event(tab)
		await process_frame
		check(book.visible == expected and street.notebook_open == expected and street.visible,
			"Tab opens the company book over the street" if expected else "Tab closes the book and returns to the street")
		tab.pressed = false
		Input.parse_input_event(tab)
	controller.queue_free()
	await process_frame


func check(condition: bool, label: String) -> void:
	if condition:
		print("PASS ", label)
	else:
		failures += 1
		push_error("FAIL " + label)
