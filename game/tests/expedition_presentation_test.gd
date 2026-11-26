extends SceneTree

const ROOM := preload("res://scenes/exploration_room.tscn")
const HUD := preload("res://scenes/ui/exploration_hud.tscn")
const BANDS: Dictionary = {"bright": 86, "dim": 65, "dark": 40, "pitch": 14}
const SHARED_EVENTS: Array[String] = [
	"room_entered", "battle_started", "hp_changed", "last_breath", "last_breath_ended", "unit_died",
]

var failures := 0


func _initialize() -> void:
	run.call_deferred()


func run() -> void:
	var args := OS.get_cmdline_user_args()
	if args.size() < 2:
		push_error("Provide shared fixture JSON, v2 schema, and optionally a rendered PNG destination.")
		quit(1)
		return
	var fixture: Array = JSON.parse_string(FileAccess.get_file_as_string(args[0]))
	var schemas: Dictionary = JSON.parse_string(FileAccess.get_file_as_string(args[1]))
	var events_by_type: Dictionary = {}
	var view: Dictionary = {}
	for item: Dictionary in fixture:
		var name: String = item["name"]
		var value: Dictionary = item["value"]
		if name == "public expedition projection with sixteen pack slots":
			view = value["view"]
		if not item["v2"] or not value.has("events"):
			continue
		for event: Dictionary in value["events"]:
			if name.begins_with("expedition event ") or event["type"] in SHARED_EVENTS:
				events_by_type[event["type"]] = event
	var room := ROOM.instantiate() as ExplorationRoom
	var canvas := CanvasLayer.new()
	var hud := HUD.instantiate() as ExplorationHud
	root.add_child(room)
	root.add_child(canvas)
	canvas.add_child(hud)
	room.set_physics_process(false)
	root.content_scale_size = Vector2i(640, 360)
	root.size = Vector2i(640, 360)
	await process_frame

	check(not view.is_empty() and room.present(view) == OK and hud.present(view) == OK, "Bright expedition projection")
	var with_knight := view.duplicate(true)
	with_knight["expedition"]["party"][0]["id"] = "knight_1"
	check(room.present(with_knight) == OK and room.sprite.sprite_frames == CharacterArt.KNIGHT_MAP,
		"The expedition projection draws the Knight when he leads the party")
	check(room.present(view) == OK and room.sprite.sprite_frames != CharacterArt.KNIGHT_MAP,
		"A different expedition leader restores the legacy sprite")
	var hall := view.duplicate(true)
	hall["expedition"]["room_template"] = "hall"
	hall["exits"] = ["west", "east"]
	check(room.present(hall) == OK and room.get_node("RuinsHallMap").visible
		and room._can_walk(Vector2(24, 88)) and room._can_walk(Vector2(264, 88)),
		"Expedition Hall uses the plate with both drawn exits reachable")
	check(room.camera.position == Vector2(232, 88), "Both Hall exits are framed left of the inventory panel")
	hall["exits"] = ["north", "east"]
	check(room.present(hall) == OK and not room.get_node("RuinsHallMap").visible and room.tiles.visible,
		"Expedition Hall with a north exit keeps its matching modular layout")
	check(room.present(view) == OK, "Restore the expedition fixture after the Hall checks")
	var pack_slots := hud.get_node_or_null("%PackSlots") as Control
	var meal := hud.get_node_or_null("%Meal") as Label
	var meal_before := meal.text if meal != null else ""
	check(pack_slots != null and pack_slots.get_child_count() == 16, "Exactly sixteen pack slots visible")
	var rejected := view.duplicate(true)
	rejected["expedition"]["pack"].append({"id": "lantern_oil", "kind": "supply"})
	check(hud.present(rejected) == ERR_INVALID_DATA and room.present(rejected) == ERR_INVALID_DATA, "Seventeenth item rejected by presenters")
	rejected = view.duplicate(true)
	rejected["expedition"]["hunger"]["rooms_until_meal"] = "unknown"
	check(hud.present(rejected) == ERR_INVALID_DATA and room.present(rejected) == ERR_INVALID_DATA, "Malformed hunger does not update presenters")
	check(meal != null and not meal_before.is_empty() and meal.text == meal_before
		and room.display_light_band() == "bright", "Rejected projection leaves previous HUD and room intact")
	var requested: Array[Dictionary] = []
	hud.action_requested.connect(func(action: Dictionary) -> void: requested.append(action))
	var actions := hud.get_node_or_null("%Actions") as GridContainer
	if actions != null and pack_slots != null:
		(actions.get_node("Interact") as Button).pressed.emit()
		(pack_slots.get_child(15) as Button).pressed.emit()
		(actions.get_node("Discard") as Button).pressed.emit()
	check(requested == [{"type": "interact", "member_id": "scout"}, {"type": "discard", "slot": 15}],
		"Interaction and the sixteenth slot emit intent using authority IDs")
	check(hud.request_action("extract") == ERR_UNAVAILABLE and requested.size() == 2,
		"Unavailable action cannot be emitted")
	var fight := view.duplicate(true)
	fight["expedition"]["feature"] = "encounter"
	fight["expedition"]["actions"] = ["approach", "discard", "desperate_retreat"]
	check(room.present(fight) == OK and room._foe.visible, "An unresolved encounter shows its foe in the room")
	var entered := fight.duplicate(true)
	entered["expedition"]["room_template"] = "hall"
	room._exited = "west"
	check(room.present(entered) == OK and room.player.position == room._tile_center([15, 5]),
		"Entering through a door places the party beside the way back, not in the middle")
	var cleared := entered.duplicate(true)
	cleared["expedition"]["feature"] = "none"
	check(room.present(cleared) == OK and not room._foe.visible, "A resolved encounter hides its foe")
	var engaged: Array[String] = []
	room.encounter_requested.connect(func(initiative: String) -> void: engaged.append(initiative))
	check(room.present(entered) == OK and room._foe.visible, "The foe returns while its encounter is unresolved")
	room._foe.position = room.player.position + Vector2(8, 0)
	room._foe_alert = true
	room._update_foe(0.016)
	check(engaged == ["enemy"], "A foe that reaches the party takes the first turn")
	var recovery := view.duplicate(true)
	recovery["expedition"]["feature"] = "none"
	recovery["expedition"]["actions"] = ["move", "recover_gear"]
	recovery["expedition"]["fallen_gear"] = [{"id": "knight_1.weapon", "template_id": "iron_sword", "member_id": "knight_1"}]
	check(hud.present(recovery) == OK and room.present(recovery) == OK, "Won fight projects Fallen gear")
	(actions.get_node("RecoverGear") as Button).pressed.emit()
	check(requested.back() == {"type": "recover_gear", "member_id": "scout", "item_id": "knight_1.weapon"},
		"Recovery control emits the selected member and gear IDs")
	check(hud.present_events([{"type": "gear_recovered", "member_id": "scout", "item_id": "knight_1.weapon"}]) == OK,
		"Recovered gear event is presented")
	hud.present(view)

	var expected: Array[String] = SHARED_EVENTS.duplicate()
	for entry: Dictionary in schemas["$defs"]["event"]["oneOf"]:
		var kind: String = entry["properties"]["type"]["const"]
		if events_by_type.has(kind) and kind not in expected:
			expected.append(kind)
	check(expected.size() == 21, "Shared fixtures cover all 21 projected exploration events")
	for kind: String in expected:
		check(events_by_type.has(kind) and kind in hud.EVENT_TYPES
			and hud.present_events([events_by_type.get(kind, {})]) == OK, "Exploration presenter for " + kind)
	var history := hud.recent_events()
	check(hud.present_events([{"type": "unrevealed_trap"}]) == ERR_INVALID_DATA, "Unknown event is rejected")
	check(hud.recent_events() == history, "Rejected event leaves event history intact")

	var ambient_samples: Array[Color] = []
	var strip := Image.create_empty(1280, 720, false, Image.FORMAT_RGB8)
	var should_capture := args.size() == 3 and DisplayServer.get_name() != "headless"
	if should_capture:
		hud.present_events([{"type": "room_entered", "room_id": "gate"}])
		view["expedition"]["pack"] = [
			{"id": "ration", "kind": "supply"}, {"id": "lantern_oil", "kind": "supply"},
			{"id": "key", "kind": "supply"}, {"id": "relic", "kind": "found_loot"},
		]
		view["expedition"]["map"].append({"room_id": "hall", "x": 0, "y": 0, "visited": false})
	var index := 0
	for band: String in BANDS:
		view["light"] = BANDS[band]
		view["expedition"]["light_band"] = band
		check(room.present(view) == OK and hud.present(view) == OK, "Presents " + band)
		var ambient := room.get_node("Ambient") as CanvasModulate
		check(ambient.color not in ambient_samples, "Distinct ambient for " + band)
		ambient_samples.append(ambient.color)
		if should_capture:
			await RenderingServer.frame_post_draw
			var image := root.get_texture().get_image()
			image.convert(Image.FORMAT_RGB8)
			image.resize(640, 360, Image.INTERPOLATE_NEAREST)
			strip.blit_rect(image, Rect2i(0, 0, 640, 360), Vector2i((index % 2) * 640, floori(index / 2.0) * 360))
		index += 1
	if args.size() == 3:
		check(should_capture and strip.save_png(args[2]) == OK, "Saved four rendered light states")
	quit(1 if failures else 0)


func check(passed: bool, description: String) -> void:
	print("PASS " if passed else "FAIL ", description)
	if not passed:
		failures += 1
