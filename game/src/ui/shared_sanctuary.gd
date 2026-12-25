class_name SharedSanctuary
extends Control
## Signed-in players share the authored Sanctuary street and can form a party there.

signal guild_hall_closed
signal party_embarked
signal quest_preparation_requested(selection: Dictionary)
signal coop_choose_roster
signal notebook_requested

const TICK_SECONDS := 0.2
const AVATARS := ["knight", "rogue", "barber", "dustreader"]  # shared map sprites until #106 assigns avatars
const TOWN := preload("res://scenes/sanctuary.tscn")
const FORGE_AT := Vector2(740, 728)
const SMITH_AT := Vector2(812, 732)
const FORGE_APPROACH := Vector2(778, 751)
const FORGE_RANGE := 48.0
const MARKET_APPROACH := Vector2(466, 597)
const MARKET_RANGE := 42.0
const TOWN_FOOTPRINTS := [Rect2(684, 704, 112, 25), Rect2(802, 724, 20, 12), Rect2(425, 571, 83, 19)]

var ledger := preload("res://src/ui/character_legacy.gd").new()
var remote: RemoteSession
var cooperative := false
var hunt_roster: Array[String] = []
var coop_scenario := "expedition"
var coop_tier := "easy"
var snapshot: Dictionary = {}
var opened := false
var notebook_open := false:
	set(value):
		notebook_open = value
		_toolbar.visible = not value
		if value:
			_services.hide()
var paused := false
var _seq := 0
var _sent := Vector2.INF
var _since_tick := 0.0
var _in_flight := false
var _entering := false  # an embarked party seen on entry is the one coming back, not a new embark
var _area := Vector2.ZERO
var _map_scale := Vector2.ONE
var _position := Vector2.ZERO
var _correction_offset := Vector2.ZERO
var _shown_social := ""
var _avatars: Dictionary[String, AnimatedSprite2D] = {}
var _seen_seq: Dictionary[String, int] = {}

var _street := Control.new()
var _frame := SubViewportContainer.new()
var _viewport := SubViewport.new()
var _camera := TopDownCamera.new()
var _world := Node2D.new()
var _me := AnimatedSprite2D.new()
var _side := VBoxContainer.new()
var _players := VBoxContainer.new()
var _social := VBoxContainer.new()
var _toolbar := HBoxContainer.new()
var _services := PanelContainer.new()
var notice := Label.new()
var _trade: SanctuaryTrade
var _recovery: SanctuaryRecovery
var _bounties: SanctuaryBounties
var _guild_hall: CanvasLayer
var _forge: SanctuaryForge
var _forge_prompt: Button
var _market: SanctuaryMarket
var _market_prompt: Button
var _hall_prompt: Button
var _map: CantoMap
var _region_map: CantoRegionMap
var quest_preparation: Dictionary = {}
var _traces := preload("res://src/ui/canto_traces.gd").new()


func _init() -> void:
	name = "Town"
	_street.clip_contents = true
	_frame.stretch = true
	_frame.add_child(_viewport)
	_viewport.add_child(_world)
	_viewport.add_child(_camera)
	_world.add_child(_me)
	_street.add_child(_frame)
	add_child(_street)
	_street.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	_street.resized.connect(_resize_street)
	_toolbar.position = Vector2(12, 8)
	_toolbar.add_child(_button("ui.town.book", notebook_requested.emit))
	_toolbar.add_child(_button("ui.region_map.open", _show_region_map))
	_toolbar.add_child(_button("ui.shared.players", func() -> void: _services.visible = not _services.visible))
	add_child(_toolbar)
	_side.add_child(_players)
	_side.add_child(_social)
	_side.add_child(_button("ui.quest_board.hall", _show_guild_hall))
	_side.add_child(_button("ui.recovery.title", _show_recovery))
	_side.add_child(_button("ui.bounty.title", _show_bounties))
	notice.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	notice.text = "ui.shared.solo"
	_traces.vertical = true
	_traces.town()
	_side.add_child(_traces)
	_side.add_child(notice)
	var services := ScrollContainer.new()
	services.horizontal_scroll_mode = ScrollContainer.SCROLL_MODE_DISABLED
	services.follow_focus = true
	_side.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	services.add_child(_side)
	_services.position = Vector2(12, 38)
	_services.size = Vector2(210, 306)
	_services.add_child(services)
	_services.hide()
	add_child(_services)


func _ready() -> void:
	ledger.remote = remote
	add_child(ledger)
	get_tree().root.size_changed.connect(_resize_street)
	_resize_street()


func _resize_street() -> void:
	if _frame.is_inside_tree():
		DetailLayer.fit_viewport(_frame, _viewport, _street.size.max(Vector2(2, 2)))


## Enters (or re-enters after an expedition or a reconnect). Back from a party expedition, the party is left.
func open() -> void:
	if opened or remote == null:
		return
	opened = true
	_sent = Vector2.INF
	var result := await remote.call_api(HTTPClient.METHOD_POST, "/sanctuary/enter")
	if not opened:
		return
	if not _accept_entry(result):
		opened = false
		return
	var party: Variant = snapshot.get("party")
	if party is Dictionary and party["status"] == "embarked":
		await _act("/parties/current/leave")


func _accept_entry(result: Dictionary) -> bool:
	_entering = true
	var accepted := _accept(result)
	_entering = false
	return accepted


func close() -> void:
	if not opened:
		return
	opened = false
	ledger.hide()
	_services.hide()
	if is_instance_valid(_region_map):
		_region_map.hide()
	_close_guild_hall()
	if is_instance_valid(_trade):
		_trade.hide()
	if is_instance_valid(_recovery):
		_recovery.hide()
	if is_instance_valid(_bounties):
		_bounties.hide()
	if is_instance_valid(_forge):
		_forge.hide()
	if is_instance_valid(_market):
		_market.hide()
	await remote.call_api(HTTPClient.METHOD_POST, "/sanctuary/leave")


## Renders an authoritative snapshot: the area, every present player and the caller's invitations and party.
func present(view: Dictionary) -> Error:
	var area: Variant = view.get("area")
	if not area is Dictionary or not view.get("players") is Array or not view.get("invitations") is Array or not view.has("you"):
		return ERR_INVALID_DATA
	snapshot = view
	_traces.set_profile(str(view.you))
	var size := Vector2(area["width"], area["height"])
	if minf(size.x, size.y) <= 0.0:
		return ERR_INVALID_DATA
	if size != _area and not _build_area(size):
		return ERR_INVALID_DATA
	var present_ids: Array[String] = []
	for row: Dictionary in view["players"]:
		var account := str(row["account"])
		present_ids.append(account)
		var wire_at := Vector2(row["x"], row["y"])
		var at := wire_at * _map_scale
		if account == view["you"]:
			if _entering or _sent == Vector2.INF:
				_seq = int(row["seq"])
				_sent = wire_at
				_position = at if _map.can_stand(at) else _map.anchor_position("square")
				_me.position = _position
				_correction_offset = Vector2.ZERO
			continue
		if not _avatars.has(account):
			_avatars[account] = _avatar(account, true)
			_avatars[account].position = at
			_world.add_child(_avatars[account])
		if int(row["seq"]) >= _seen_seq.get(account, 0):  # ordered: never step back to an older position
			_seen_seq[account] = int(row["seq"])
			_avatars[account].set_meta("target", at)
	for account: String in _avatars.keys():
		if account not in present_ids:
			_avatars[account].queue_free()
			_avatars.erase(account)
			_seen_seq.erase(account)
	var social := JSON.stringify([present_ids, view["invitations"], view.get("party")])
	if social != _shown_social:
		_shown_social = social
		_rebuild_social(view, present_ids)
	var party: Variant = view.get("party")
	if opened and not _entering and party is Dictionary and party["status"] == "embarked":
		opened = false  # the server already moved both members out of the town
		if is_instance_valid(_region_map):
			_region_map.hide()
		_close_guild_hall()
		if is_instance_valid(_trade):
			_trade.hide()
		if is_instance_valid(_recovery):
			_recovery.hide()
		if is_instance_valid(_bounties):
			_bounties.hide()
		if is_instance_valid(_forge):
			_forge.hide()
		if is_instance_valid(_market):
			_market.hide()
		notice.text = "ui.shared.party_embarked"
		party_embarked.emit()
	return OK


## Other players' avatars, keyed by account ID.
func avatars() -> Dictionary[String, AnimatedSprite2D]:
	return _avatars


func own_position() -> Vector2:
	return _position / _map_scale


func _process(delta: float) -> void:
	for avatar: AnimatedSprite2D in _avatars.values():
		var target: Vector2 = avatar.get_meta("target", avatar.position)
		var step := target - avatar.position
		avatar.position = avatar.position.lerp(target, minf(1.0, delta * 8.0))
		_animate(avatar, step)
	if not opened or remote == null or _sent == Vector2.INF:
		if is_instance_valid(_forge_prompt):
			_forge_prompt.hide()
		if is_instance_valid(_market_prompt):
			_market_prompt.hide()
		return
	var motion := Vector2.ZERO
	if is_visible_in_tree() and not _overlay_visible() and not _services.visible and not notebook_open and not paused:
		var direction := Input.get_vector("walk_left", "walk_right", "walk_up", "walk_down")
		var speed := ExplorationRoom.RUN_SPEED if Input.is_action_pressed("walk_run") else ExplorationRoom.WALK_SPEED
		var previous := _position
		_position = _town_step(previous, direction * speed * minf(delta, 0.05))
		motion = (_position - previous).normalized()
	_correction_offset *= exp(-18.0 * delta)
	_me.position = _position + _correction_offset
	_animate(_me, motion)
	_camera.follow(_me.position, _map.world_size())
	if is_instance_valid(_forge_prompt):
		_forge_prompt.visible = _at_forge()
	if is_instance_valid(_market_prompt):
		_market_prompt.visible = _at_market()
	if is_instance_valid(_hall_prompt):
		_hall_prompt.visible = _at_hall()
	_since_tick += delta
	if _since_tick >= TICK_SECONDS and not _in_flight:
		_since_tick = 0.0
		_sync()


func _sync() -> void:
	_in_flight = true
	var result: Dictionary
	var at := own_position().round()
	var moved := at != _sent
	if moved:
		_seq += 1
		result = await remote.call_api(HTTPClient.METHOD_POST, "/sanctuary/moves", {"seq": _seq, "x": int(at.x), "y": int(at.y)})
	if not moved or not result.has("status") or result["status"] == 409 and result["response"].get("code") == "not_in_sanctuary":
		result = await remote.call_api(HTTPClient.METHOD_GET, "/sanctuary")
	if opened and _accept(result) and opened:
		var own := _own_row()
		if own.is_empty():
			var entry := await remote.call_api(HTTPClient.METHOD_POST, "/sanctuary/enter")
			if opened:
				_accept_entry(entry)
		elif moved and int(own["seq"]) == _seq:
			_acknowledge_move(at, Vector2(own["x"], own["y"]))
	_in_flight = false


func _acknowledge_move(sent_at: Vector2, accepted_at: Vector2) -> void:
	_sent = accepted_at
	# Reconcile only the rejected part of this request. Local movement continued while it was in flight.
	var old := _position
	_position = _town_step(old, (accepted_at - sent_at) * _map_scale)
	_correction_offset += old - _position


func _own_row() -> Dictionary:
	for row: Dictionary in snapshot.get("players", []):
		if row["account"] == snapshot["you"]:
			return row
	return {}


func _accept(result: Dictionary) -> bool:
	if result.get("status") != 200:
		var code: String = result.get("response", {}).get("code", result.get("transport_error", "invalid_response"))
		notice.text = tr("ui.shared.refused") % code
		return false
	if present(result["response"]) != OK:
		notice.text = tr("ui.shared.refused") % "invalid_response"
		return false
	return true


func _act(path: String, body: Variant = null) -> void:
	var result := await remote.call_api(HTTPClient.METHOD_POST, path, body)
	if result.get("status", 0) / 100 != 2:
		var code: String = result.get("response", {}).get("code", result.get("transport_error", "invalid_response"))
		if code == "board_party_changed" or code == "coop_not_found" and not quest_preparation.is_empty():
			notice.text = "ui.quest_board.party_changed"
		elif code in ["board_paper_unavailable", "board_party_required"]:
			notice.text = tr("ui.quest_board." + code.trim_prefix("board_"))
		elif code == "coop_party_not_ready" and not quest_preparation.is_empty():
			notice.text = "ui.quest_board.party_not_ready"
		else:
			notice.text = tr("ui.error.update_required") if code == "update_required" else tr("ui.shared.refused") % code
	_since_tick = TICK_SECONDS  # refresh on the next frame


func _rebuild_social(view: Dictionary, present_ids: Array[String]) -> void:
	for box: VBoxContainer in [_players, _social]:
		for child in box.get_children():
			box.remove_child(child)
			child.queue_free()
	var you: String = view["you"]
	var party: Variant = view.get("party")
	for account in present_ids:
		var row := HBoxContainer.new()
		row.add_child(_text(tr("ui.shared.you") if account == you else _name(account)))
		if account != you and party == null:
			row.add_child(_button("ui.shared.invite", _act.bind("/sanctuary/invitations", {"to": account})))
		if account != you and remote != null:
			row.add_child(_button("ui.trade.title", _show_trade.bind(account)))
			row.add_child(_button(ledger.words("Pages", "Ký ức"), ledger.open.bind("", account)))
		_players.add_child(row)
	if remote != null:
		_social.add_child(_button(ledger.words("Memories & Memorial", "Ký ức và Tưởng niệm"), ledger.open))
		_social.add_child(_button("ui.trade.pending", _show_trade.bind("")))
	for invitation: Dictionary in view["invitations"]:
		var row := HBoxContainer.new()
		var path := "/sanctuary/invitations/%s/" % invitation["id"]
		if invitation["to"] == you:
			row.add_child(_text(tr("ui.shared.invited_by") % _name(invitation["from"])))
			row.add_child(_button("ui.shared.accept", _act.bind(path + "accept")))
			row.add_child(_button("ui.shared.decline", _act.bind(path + "decline")))
		else:
			row.add_child(_text(tr("ui.shared.waiting") % _name(invitation["to"])))
			row.add_child(_button("ui.shared.cancel", _act.bind(path + "cancel")))
		_social.add_child(row)
	if party is Dictionary:
		var names := PackedStringArray()
		for member: String in party["members"]:
			names.append(tr("ui.shared.you") if member == you else _name(member))
		_social.add_child(_text(tr("ui.shared.party") % ", ".join(names)))
		if cooperative and party["status"] == "forming":
			_social.add_child(_button("ui.coop.choose", coop_choose_roster.emit))
		if party["leader"] == you and party["status"] == "forming":
			var invite := _start_cooperative.bind(party["id"]) if cooperative else _act.bind("/parties/current/embark")
			_social.add_child(_button("ui.shared.embark_together", invite))
		_social.add_child(_button("ui.shared.leave_party", _act.bind("/parties/current/leave")))


func _start_cooperative(party: String) -> void:
	var payload := {"scenario_id": coop_scenario, "tier": coop_tier}
	if not quest_preparation.is_empty():
		if quest_preparation["party_id"] != party:
			notice.text = "ui.quest_board.party_changed"
			return
		payload["scenario_id"] = quest_preparation["route"]
		payload["quest_paper_id"] = quest_preparation["paper_id"]
		payload["party_revision"] = quest_preparation["party_revision"]
	await _act("/coop/v1/parties/%s/embark" % party, payload)


func _show_trade(peer: String) -> void:
	if not opened or remote == null or not snapshot.has("you"):
		return
	if not is_instance_valid(_trade):
		var overlay := CanvasLayer.new()
		overlay.layer = 40
		add_child(overlay)
		_trade = SanctuaryTrade.new()
		overlay.add_child(_trade)
	_trade.show_trade(remote, snapshot["you"], peer)


func _show_recovery() -> void:
	if not opened or remote == null:
		return
	if not is_instance_valid(_recovery):
		var overlay := CanvasLayer.new()
		overlay.layer = 40
		add_child(overlay)
		_recovery = SanctuaryRecovery.new()
		overlay.add_child(_recovery)
	_recovery.open_recovery(remote)


func _show_bounties() -> void:
	if not opened or remote == null or not snapshot.has("you"):
		return
	if not is_instance_valid(_bounties):
		var overlay := CanvasLayer.new()
		overlay.layer = 40
		add_child(overlay)
		_bounties = SanctuaryBounties.new()
		overlay.add_child(_bounties)
	_bounties.open_bounties(remote, snapshot["you"], hunt_roster)


func _show_guild_hall() -> void:
	if not opened or _overlay_visible():
		return
	_guild_hall = CanvasLayer.new()
	_guild_hall.layer = 40
	add_child(_guild_hall)
	var frame := SubViewportContainer.new()
	frame.stretch = true
	_guild_hall.add_child(frame)
	var viewport := SubViewport.new()
	frame.add_child(viewport)
	var resize := DetailLayer.fit_viewport.bind(frame, viewport, Vector2(640, 360))
	var window := get_tree().root
	window.size_changed.connect(resize)
	frame.tree_exiting.connect(func() -> void: window.size_changed.disconnect(resize), CONNECT_ONE_SHOT)
	resize.call()
	var hall = load("res://scenes/canto_campaign.tscn").instantiate()
	hall.guild_hall_only = true
	hall.guild_board_session = remote
	hall.guild_hall_exited.connect(_close_guild_hall)
	hall.quest_preparation_requested.connect(quest_preparation_requested.emit)
	viewport.add_child(hall)


func _close_guild_hall() -> void:
	if is_instance_valid(_guild_hall):
		_guild_hall.hide()
		_guild_hall.queue_free()
		_guild_hall = null
		guild_hall_closed.emit()


func _overlay_visible() -> bool:
	return ledger.visible or _traces.reader.visible or (is_instance_valid(_trade) and _trade.visible) or (is_instance_valid(_recovery) and _recovery.visible) \
		or (is_instance_valid(_bounties) and _bounties.visible) or is_instance_valid(_guild_hall) \
		or (is_instance_valid(_forge) and _forge.visible) or (is_instance_valid(_market) and _market.visible) \
		or (is_instance_valid(_region_map) and _region_map.visible)


func _show_region_map() -> void:
	if not is_instance_valid(_map) or _overlay_visible():
		return
	if not is_instance_valid(_region_map):
		var overlay := CanvasLayer.new()
		overlay.layer = 40
		add_child(overlay)
		_region_map = CantoRegionMap.new()
		overlay.add_child(_region_map)
	_region_map.open(_map.data["id"])


func _town_step(at: Vector2, motion: Vector2) -> Vector2:
	for axis: Vector2 in [Vector2(motion.x, 0), Vector2(0, motion.y)]:
		var next := at + axis
		if not _map.can_stand(next):
			continue
		for obstacle: Rect2 in TOWN_FOOTPRINTS:
			if obstacle.has_point(next) and not obstacle.has_point(at):
				next = at
		at = next
	return at


func _at_forge() -> bool:
	return _can_interact(_forge_prompt, FORGE_APPROACH, FORGE_RANGE)


func _at_market() -> bool:
	return _can_interact(_market_prompt, MARKET_APPROACH, MARKET_RANGE)


func _at_hall() -> bool:
	return is_instance_valid(_map) and _can_interact(_hall_prompt, _map.arrival_position("east"), 38.0)


func _can_interact(prompt: Button, approach: Vector2, reach: float) -> bool:
	return opened and remote != null and is_instance_valid(prompt) and is_visible_in_tree() \
		and not notebook_open and not paused and not _overlay_visible() and _position.distance_to(approach) <= reach


func _unhandled_input(event: InputEvent) -> void:
	if event.is_action_pressed("expedition_chart") and opened and is_visible_in_tree() \
			and not notebook_open and not paused and not _overlay_visible():
		get_viewport().set_input_as_handled()
		_show_region_map()
		return
	if not event is InputEventKey or event.physical_keycode != KEY_E or not event.pressed or event.echo:
		return
	if _at_forge():
		get_viewport().set_input_as_handled()
		_show_forge()
	elif _at_market():
		get_viewport().set_input_as_handled()
		_show_market()
	elif _at_hall():
		get_viewport().set_input_as_handled()
		_show_guild_hall()


func _show_forge() -> void:
	if not _at_forge():
		return
	if not is_instance_valid(_forge):
		var overlay := CanvasLayer.new()
		overlay.layer = 40
		add_child(overlay)
		_forge = SanctuaryForge.new()
		overlay.add_child(_forge)
	_forge_prompt.hide()
	_forge.open_forge(remote)


func _show_market() -> void:
	if not _at_market():
		return
	if not is_instance_valid(_market):
		var overlay := CanvasLayer.new()
		overlay.layer = 40
		add_child(overlay)
		_market = SanctuaryMarket.new()
		overlay.add_child(_market)
	_market_prompt.hide()
	_market.open_market(remote)


func _build_area(size: Vector2) -> bool:
	if not is_instance_valid(_map):
		_map = TOWN.instantiate()
		_world.add_child(_map)
		_world.move_child(_map, 0)
	if _map.data.is_empty():
		return false
	_area = size
	# Retain the server's presence coordinate space across client versions.
	_map_scale = _map.world_size() / size
	if _me.sprite_frames != null:
		return true
	_world.y_sort_enabled = true
	_smithy_prop("smithy", FORGE_AT)
	_smithy_prop("blacksmith", SMITH_AT)
	var smith_name := Label.new()
	smith_name.text = "ui.forge.smith"
	smith_name.position = SMITH_AT - Vector2(29, 63)
	smith_name.z_index = 2
	_world.add_child(smith_name)
	_forge_prompt = _button("ui.forge.interact", _show_forge)
	_forge_prompt.position = FORGE_APPROACH + Vector2(-57, 20)
	_forge_prompt.z_index = 2
	_forge_prompt.hide()
	_world.add_child(_forge_prompt)
	_build_market_stall()
	_hall_prompt = _button("ui.quest_board.hall", _show_guild_hall)
	_hall_prompt.position = _map.arrival_position("east") + Vector2(-42, 24)
	_hall_prompt.z_index = 2
	_hall_prompt.hide()
	_world.add_child(_hall_prompt)
	_me.free()
	_me = _avatar(str(snapshot.get("you", "0")), false)
	_world.add_child(_me)
	return true


func _smithy_prop(id: String, at: Vector2) -> void:
	_ground_prop(UiArt.texture("smithy", id), at)


func _build_market_stall() -> void:
	var cloth_counter := AtlasTexture.new()
	cloth_counter.atlas = preload("res://assets/art/environment/props/counter.png")
	cloth_counter.region = Rect2(98, 0, 98, 34)
	_ground_prop(cloth_counter, MARKET_APPROACH + Vector2(0, -9))
	var merchant := AtlasTexture.new()
	merchant.atlas = preload("res://assets/art/characters/canto_npcs/dust_merchant.png")
	merchant.region = Rect2(0, 0, 64, 96)
	_ground_prop(merchant, MARKET_APPROACH + Vector2(-1, -27), 0.5)
	_ground_prop(preload("res://assets/art/environment/canto_modules/props/crate.png"), MARKET_APPROACH + Vector2(-41, -12))
	_ground_prop(preload("res://assets/art/environment/canto_modules/props/sack.png"), MARKET_APPROACH + Vector2(41, -12))
	var nameplate := Label.new()
	nameplate.text = "ui.market.title"
	nameplate.position = MARKET_APPROACH + Vector2(-49, -76)
	nameplate.z_index = 2
	_world.add_child(nameplate)
	_market_prompt = _button("ui.market.interact", _show_market)
	_market_prompt.position = MARKET_APPROACH + Vector2(-45, 20)
	_market_prompt.z_index = 2
	_market_prompt.hide()
	_world.add_child(_market_prompt)


func _ground_prop(texture: Texture2D, at: Vector2, density := 1.0) -> void:
	if texture == null:
		return
	var sprite := Sprite2D.new()
	sprite.texture = texture
	sprite.offset.y = -texture.get_height() * 0.5
	sprite.scale = Vector2.ONE * density
	sprite.position = at
	sprite.texture_filter = CanvasItem.TEXTURE_FILTER_NEAREST
	_world.add_child(sprite)


func _avatar(account: String, labelled: bool) -> AnimatedSprite2D:
	var avatar := AnimatedSprite2D.new()
	avatar.sprite_frames = CharacterArt.frames(AVATARS[posmod(int(account), AVATARS.size())], false)
	avatar.centered = true
	CharacterArt.place_map(avatar)
	avatar.set_meta("account", account)
	if labelled:
		var tag := _text(_name(account))
		tag.position = Vector2(-24, -49) / avatar.scale.x
		tag.scale = Vector2.ONE / avatar.scale.x
		tag.add_theme_font_size_override("font_size", 10)
		avatar.add_child(tag)
	avatar.animation = &"walk_S"
	return avatar


func _animate(avatar: AnimatedSprite2D, motion: Vector2) -> void:
	if avatar.sprite_frames == null:
		return
	if motion.length() < 0.5:
		avatar.pause()
		avatar.set_frame_and_progress(0, 0.0)
		return
	avatar.play(CharacterArt.walk_clip(motion, avatar.sprite_frames))


func _name(account: Variant) -> String:
	return tr("ui.shared.player") % str(account)


func _text(value: String) -> Label:
	var label := Label.new()
	label.auto_translate_mode = Node.AUTO_TRANSLATE_MODE_DISABLED
	label.text = value
	return label


func _button(id: String, pressed: Callable) -> Button:
	var button := Button.new()
	button.text = id
	button.tooltip_text = id
	button.pressed.connect(pressed)
	return button
