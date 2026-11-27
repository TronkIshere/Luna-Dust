class_name SharedSanctuary
extends HBoxContainer
## The shared Sanctuary town (#307): a small walkable area where signed-in players see each other, invite and form a
## party of two. The server owns every position (ADR-09: HTTP request-response, polled); this client walks locally,
## proposes its own position with a rising seq and snaps to the server's answer. #106 replaces the area with the map.

signal party_embarked
signal service_requested(service: String)

const TICK_SECONDS := 0.2
const AVATARS := ["awakened", "knight"]  # approved shared map sprites until avatars are account settings
const SNAP_PIXELS := 2.0

var remote: RemoteSession
var snapshot: Dictionary = {}
var opened := false
var _seq := 0
var _sent := Vector2.INF
var _since_tick := 0.0
var _in_flight := false
var _entering := false  # an embarked party seen on entry is the one coming back, not a new embark
var _area := Vector2.ZERO
var _layout := ""
var _hall: CantoMap
var _camera: Camera2D
var _shown_social := ""
var _avatars: Dictionary[String, AnimatedSprite2D] = {}
var _seen_seq: Dictionary[String, int] = {}

var _frame := SubViewportContainer.new()
var _viewport := SubViewport.new()
var _world := Node2D.new()
var _me := AnimatedSprite2D.new()
var _side := VBoxContainer.new()
var _players := VBoxContainer.new()
var _social := VBoxContainer.new()
var notice := Label.new()


func _init() -> void:
	name = "Town"
	_frame.stretch = true
	_frame.size_flags_vertical = Control.SIZE_SHRINK_BEGIN
	_frame.add_child(_viewport)
	_viewport.add_child(_world)
	add_child(_frame)
	_side.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	var heading := Label.new()
	heading.text = "ui.shared.players"
	_side.add_child(heading)
	_side.add_child(_players)
	_side.add_child(_social)
	notice.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	notice.text = "ui.shared.solo"
	_side.add_child(notice)
	add_child(_side)


## Enters (or re-enters after an expedition or a reconnect). Back from a party expedition, the party is left.
func open() -> void:
	if opened or remote == null:
		return
	opened = true
	var result := await remote.call_api(HTTPClient.METHOD_POST, "/sanctuary/enter")
	if not _accept_entry(result):
		opened = false
		return
	var own := _own_row()
	_seq = int(own.get("seq", "0"))
	_me.position = Vector2(own.get("x", 0), own.get("y", 0))
	_sent = _me.position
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
	await remote.call_api(HTTPClient.METHOD_POST, "/sanctuary/leave")


## Renders an authoritative snapshot: the area, every present player and the caller's invitations and party.
func present(view: Dictionary) -> Error:
	var area: Variant = view.get("area")
	if not area is Dictionary or not view.get("players") is Array or not view.get("invitations") is Array or not view.has("you"):
		return ERR_INVALID_DATA
	snapshot = view
	var size := Vector2(area["width"], area["height"])
	var layout: String = area.get("layout", "")
	if size != _area or layout != _layout:
		_build_area(size, layout)
	var present_ids: Array[String] = []
	for row: Dictionary in view["players"]:
		var account := str(row["account"])
		present_ids.append(account)
		var at := Vector2(row["x"], row["y"])
		if account == view["you"]:
			if int(row["seq"]) == _seq and _me.position.distance_to(at) > SNAP_PIXELS:
				_me.position = at  # the server clamped this move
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
		notice.text = "ui.shared.party_embarked"
		party_embarked.emit()
	return OK


## Other players' avatars, keyed by account ID.
func avatars() -> Dictionary[String, AnimatedSprite2D]:
	return _avatars


func own_position() -> Vector2:
	return _me.position


func _process(delta: float) -> void:
	for avatar: AnimatedSprite2D in _avatars.values():
		var target: Vector2 = avatar.get_meta("target", avatar.position)
		var step := target - avatar.position
		var next := avatar.position.lerp(target, minf(1.0, delta * 8.0))
		avatar.position = next if _hall == null or _hall.can_stand(next) else target
		_animate(avatar, step)
	if not opened or remote == null:
		return
	if is_visible_in_tree():
		var direction := Input.get_vector("walk_left", "walk_right", "walk_up", "walk_down")
		var speed := ExplorationRoom.RUN_SPEED if Input.is_action_pressed("walk_run") else ExplorationRoom.WALK_SPEED
		var step := direction * speed * minf(delta, 0.05)
		_me.position = _walk(_me.position, step)
		if _hall != null:
			var half := Vector2(_viewport.size) * 0.5
			var aim := _me.position - Vector2(0, 43)
			_camera.position = aim.clamp(half, (_area - half).max(half)).round()
			var service := _hall.nearby_service(_me.position)
			notice.text = tr("ui.shared.interact") if not service.is_empty() else tr("ui.shared.solo")
		_animate(_me, direction)
	_since_tick += delta
	if _since_tick >= TICK_SECONDS and not _in_flight:
		_since_tick = 0.0
		_sync()


func _walk(at: Vector2, step: Vector2) -> Vector2:
	if _hall == null:
		return (at + step).clamp(Vector2.ZERO, _area)
	for axis: Vector2 in [Vector2(step.x, 0), Vector2(0, step.y)]:
		if _hall.can_stand(at + axis):
			at += axis
	return at


func _unhandled_key_input(event: InputEvent) -> void:
	if _hall == null or not opened or not is_visible_in_tree() or not event is InputEventKey:
		return
	if event.physical_keycode != KEY_E or not event.pressed or event.echo:
		return
	var service := _hall.nearby_service(_me.position)
	if not service.is_empty():
		get_viewport().set_input_as_handled()
		service_requested.emit(service)


func _sync() -> void:
	_in_flight = true
	var result: Dictionary
	var at := _me.position.round()
	if at != _sent:
		_seq += 1
		_sent = at
		result = await remote.call_api(HTTPClient.METHOD_POST, "/sanctuary/moves", {"seq": _seq, "x": int(at.x), "y": int(at.y)})
	if not result.has("status") or result["status"] == 409 and result["response"].get("code") == "not_in_sanctuary":
		result = await remote.call_api(HTTPClient.METHOD_GET, "/sanctuary")
	if opened and _accept(result) and opened and _own_row().is_empty():
		# Not listed although open: the presence timed out (a long stall). Reconnect; the server keeps one row.
		if _accept_entry(await remote.call_api(HTTPClient.METHOD_POST, "/sanctuary/enter")):
			_seq = int(_own_row().get("seq", "0"))
	_in_flight = false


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
		notice.text = tr("ui.shared.refused") % result.get("response", {}).get("code", result.get("transport_error", "invalid_response"))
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
		_players.add_child(row)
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
		if party["leader"] == you and party["status"] == "forming":
			_social.add_child(_button("ui.shared.embark_together", _act.bind("/parties/current/embark")))
		_social.add_child(_button("ui.shared.leave_party", _act.bind("/parties/current/leave")))


func _build_area(size: Vector2, layout: String) -> void:
	_area = size
	_layout = layout
	_hall = null
	_camera = null
	_frame.custom_minimum_size = Vector2(384, 258) if layout == "z5_guild_hall" else size
	_viewport.canvas_item_default_texture_filter = Viewport.DEFAULT_CANVAS_ITEM_TEXTURE_FILTER_NEAREST
	for child in _world.get_children():
		_world.remove_child(child)
		if child != _me and not child in _avatars.values():
			child.queue_free()
	if layout == "z5_guild_hall":
		var candidate := CantoMap.new()
		var data: Variant = CantoMap.pack_file("maps/z5_guild_hall.json")
		if data is Dictionary and data.has("shared_spawn") \
				and candidate.build(data, CantoMap.pack_file("maps/legend.json")) == OK and candidate.world_size() == size:
			_hall = candidate
			_world.add_child(_hall)
			_hall.apply_flags({"FLAG_FIRE_LIT": true})
			_camera = Camera2D.new()
			_world.add_child(_camera)
		else:
			candidate.free()
			notice.text = tr("ui.shared.refused") % "missing_guild_hall"
	_world.y_sort_enabled = _hall != null
	if _hall == null:
		_draw_legacy_floor(size)
	if _me.sprite_frames == null:
		_me.free()
		_me = _avatar(str(snapshot.get("you", "0")), false)
	_me.z_index = 0 if _hall != null else 1
	_world.add_child(_me)
	for avatar: AnimatedSprite2D in _avatars.values():
		avatar.z_index = _me.z_index
		_world.add_child(avatar)


func _draw_legacy_floor(size: Vector2) -> void:
	var floor_tiles := ["sanctuary_floor_0", "sanctuary_floor_1", "sanctuary_floor_2", "sanctuary_floor_3"]
	var cell := PlaceholderArt.sanctuary_tile(floor_tiles[0])
	var step := cell.get_size() if cell != null else size
	for y in range(ceili(size.y / step.y)):
		for x in range(ceili(size.x / step.x)):
			var tile := Sprite2D.new()
			tile.centered = false
			tile.texture = PlaceholderArt.sanctuary_tile(floor_tiles[(x * 7 + y * 3) % floor_tiles.size()])
			tile.position = Vector2(x, y) * step
			_world.add_child(tile)


func _avatar(account: String, labelled: bool) -> AnimatedSprite2D:
	var avatar := AnimatedSprite2D.new()
	var role: String = AVATARS[int(account) % AVATARS.size()]
	avatar.sprite_frames = CharacterArt.frames(role, false)
	avatar.z_index = 0 if _hall != null else 1
	avatar.set_meta("account", account)
	if avatar.sprite_frames != null:
		CharacterArt.place_sprite(avatar, avatar.sprite_frames.get_frame_texture(&"walk_S", 0), CharacterArt.map_extent(), 0.0)
		avatar.play(&"walk_S")
		avatar.pause()
	if labelled:
		var tag := _text(_name(account))
		tag.position = Vector2(-29, -52) / avatar.scale.x
		tag.scale = Vector2.ONE / avatar.scale.x
		tag.z_index = 2
		tag.add_theme_font_size_override("font_size", 8)
		tag.add_theme_color_override("font_outline_color", Color("#121212"))
		tag.add_theme_constant_override("outline_size", 3)
		avatar.add_child(tag)
	return avatar


func _animate(avatar: AnimatedSprite2D, motion: Vector2) -> void:
	if avatar.sprite_frames == null:
		return
	if motion.length() < 0.5:
		avatar.pause()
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
	button.pressed.connect(pressed)
	return button
