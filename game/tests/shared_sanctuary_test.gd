extends SceneTree
## #307 shared town presentation: other players' avatars come from PlaceholderArt map sheets, updates are ordered by
## seq, absent players disappear, invitation and party buttons follow the authoritative snapshot. Headless, no server.

var failures := 0


func _initialize() -> void:
	_run.call_deferred()


func _snapshot(players: Array, invitations: Array = [], party: Variant = null) -> Dictionary:
	return {"you": "7", "area": {"width": 384, "height": 224, "max_speed": 140}, "players": players,
		"invitations": invitations, "party": party}


func _run() -> void:
	var frames := PlaceholderArt.character_map_frames("knight")
	check(frames != null and frames.has_animation(&"idle") and frames.get_frame_count(&"walk_left") > 1
		and frames.get_frame_texture(&"walk_up", 0).get_size() == Vector2(32, 48), "map walk frames come from the sheet JSON")
	check(PlaceholderArt.character_map_frames("canto1:nobody") == null, "a character without a map sheet has no frames")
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
	var guild := _snapshot([{"account": "7", "x": 288, "y": 208, "seq": "0"}])
	guild["area"] = {"width": 576, "height": 384, "max_speed": 140, "layout": "z5_guild_hall"}
	check(town.present(guild) == OK and town._hall != null, "a live Guild Hall payload loads authored geometry")
	if town._hall != null:
		var npc := town._hall.find_child("registrar", true, false) as AnimatedSprite2D
		check(npc != null and npc.is_playing() and npc.sprite_frames.get_frame_count(&"default") == 2,
			"the registrar uses the registered two-pose idle")
		check(town._walk(Vector2(213, 250), Vector2(0, 5)) == Vector2(213, 250)
			and town._walk(Vector2(300, 250), Vector2(0, 5)) == Vector2(300, 255),
			"client prediction blocks the table and keeps the aisle open")
		var services := []
		town.service_requested.connect(func(service: String) -> void: services.append(service))
		town.opened = true
		town._me.position = Vector2(189, 151)
		var event := InputEventKey.new()
		event.physical_keycode = KEY_E
		event.pressed = true
		town._unhandled_key_input(event)
		check(services == ["prep"], "the registrar opens real expedition preparation from the public side")
		town.opened = false
		check(town._me.sprite_frames == CharacterArt.KNIGHT_MAP
			and is_equal_approx(CharacterArt.silhouette_extent(town._me.sprite_frames.get_frame_texture(&"walk_S", 0)) * town._me.scale.x,
				CharacterArt.map_extent()), "the online actor keeps the approved scale")
	town.queue_free()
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
