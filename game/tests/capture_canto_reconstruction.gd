extends SceneTree
## Godot capture harness for authored zones, seeded approaches and combat environments.

const ZONES := {
	"z0_cliff_outcrop": "sea_edge", "z1a_ruin_court": "embers", "z1b_fallen_shrine": "armour_shard",
	"z1c_collapsed_corridor": "soldier_corpse", "z2_hill_road": "cart", "z3_hill_foot": "merchant_customer",
	"z4_poor_quarter": "square", "z5_guild_hall": "guild_anchor",
}
const BOSSES := {
	"ossuary_vault": ["root_mother", "boss_ossuary_well"],
	"moonwatch_dial": ["moonwatch_beast", "boss_moonwatch"],
	"tide_gauge": ["tide_eye_matriarch", "boss_tide_matriarch"],
	"tidewarden_seep": ["tidewarden", "boss_tidewarden_grotto"],
}
var out: String
var failed := false

func _initialize() -> void:
	_capture.call_deferred()

func _capture() -> void:
	var args := OS.get_cmdline_user_args()
	if args.size() != 2 or not DirAccess.dir_exists_absolute(args[0]) or not FileAccess.file_exists(args[1]):
		push_error("Pass an existing output folder and public projection fixture JSON.")
		quit(1)
		return
	out = args[0]
	root.size = Vector2i(640, 360)
	root.content_scale_size = Vector2i(640, 360)
	GameSettings.set_value("flicker_reduction", true, false)
	var campaign := (load("res://scenes/canto_campaign.tscn") as PackedScene).instantiate()
	root.add_child(campaign)
	campaign.set_physics_process(false)
	for zone: String in ZONES:
		campaign._show_zone(zone)
		var terrain: CantoMap = campaign.map
		if terrain.data["id"] != "canto1:" + zone:
			failed = true
			continue
		await _save(zone + "-entry")
		var focus := terrain.anchor_position(ZONES[zone])
		if terrain.can_stand(focus):
			campaign.avatar.position = focus
		campaign._follow_avatar()
		campaign.camera.reset_smoothing()
		campaign._pose_avatar(true)
		await _save(zone + "-landmark")
		var exit: Dictionary = terrain.data["exits"].values()[0]
		var toward := terrain.center(Vector2i(int(exit["cell"][0]), int(exit["cell"][1])))
		campaign._follow_position(toward)
		await _save(zone + "-transition")
		campaign.caption.hide()
		var extent := terrain.world_size()
		campaign.camera.position = extent * 0.5
		campaign.camera.zoom = Vector2.ONE * minf(640.0 / extent.x, 360.0 / extent.y)
		await _save(zone + "-overview")
		terrain.props.hide()
		terrain._landmarks.hide()
		campaign.avatar.hide()
		for shape: Polygon2D in terrain.terrain.get_children().filter(func(item: Node) -> bool: return item is Polygon2D):
			shape.texture = null
			shape.material = null
			var title := String(shape.name)
			shape.color = Color("#334448") if title == "Base" else Color("#626658")
			if "Face" in title or "Terrace" in title or "Ridge" in title or "Wall" in title:
				shape.color = Color("#41474a")
			elif "Trail" in title or "Aisle" in title or "Court" in title or "Route" in title or "Street" in title:
				shape.color = Color("#9d896d")
		await _save(zone + "-macro")
		campaign.camera.zoom = Vector2.ONE
		campaign.avatar.show()
		campaign.caption.show()
	campaign.free()
	var fixture: Variant = JSON.parse_string(FileAccess.get_file_as_string(args[1]))
	if not fixture is Array:
		push_error("The public projection fixture is not a case list.")
		quit(1)
		return
	var view: Dictionary
	for record: Dictionary in fixture:
		if record["name"] == "public expedition projection with sixteen pack slots":
			view = record["value"]["view"]
			break
	if view.is_empty():
		push_error("Projection fixture is missing the Expedition case.")
		quit(1)
		return
	var room := (load("res://scenes/exploration_room.tscn") as PackedScene).instantiate() as ExplorationRoom
	root.add_child(room)
	room.set_physics_process(false)
	for seed in [1, 11]:
		for template: String in ["ruin_gallery", "ruin_reliquary", "ruin_cistern", "tide_channel", "tide_basin", "tide_workshop"] + BOSSES.keys():
			var projected := view.duplicate(true)
			projected["exits"] = ["north", "west", "east"]
			projected["expedition"]["room_seed"] = seed
			projected["expedition"]["room_template"] = "canto1:" + template
			projected["expedition"]["party"][0]["id"] = "knight_1"
			if room.present(projected) != OK:
				push_error("Could not present " + template)
				failed = true
				continue
			await _save(template + "-seed-" + str(seed))
			if BOSSES.has(template) and is_instance_valid(room._tidal_pool):
				var landmark := room._tidal_pool.get_node_or_null("RegionalLandmark") as Sprite2D
				if landmark != null:
					var saved_camera := room.camera.position
					room.camera.position = (landmark.global_position - Vector2(0, 28)).round()
					await _save(template + "-landmark-seed-" + str(seed))
					room.camera.position = saved_camera
	room.free()
	for key: String in BOSSES:
		var arena := RankedArena.new()
		root.add_child(arena)
		arena.set_ruins_stage(BOSSES[key][1])
		var view_data := {"intents": [], "active_actor_id": "knight_1",
			"combatants": [_fighter("knight_1", "knight", "party"), _fighter("boss", "canto1:" + BOSSES[key][0], "enemy")]}
		if arena.present(view_data) != OK:
			failed = true
		else:
			arena.set_lighting(60, 1.0)
			await _save(key + "-combat")
		arena.free()
	quit(1 if failed else 0)

func _fighter(id: String, type: String, side: String) -> Dictionary:
	return {"id": id, "type_id": type, "side": side, "rank": 1, "rank_size": 2 if side == "enemy" else 1,
		"hp": 22, "max_hp": 25, "stress": 0, "last_breath": false, "dead": false, "statuses": []}

func _save(name: String) -> void:
	for i in 3:
		await process_frame
	await RenderingServer.frame_post_draw
	if root.get_texture().get_image().save_png(out.path_join(name + ".png")) != OK:
		failed = true
