extends SceneTree
## #106: the prologue Z0-Z5 and Sanctuary maps build from the pack data on the kit sheets, every place the walkthrough
## needs is reachable, the Sanctuary is safe with every service and a readable hunt gate, and T01-T15 fire once in order.
## Headless.

const ZONES := {  # Expanded review sizes. The instance boundary still follows D-37.
	"z0_cliff_outcrop": [Vector2i(28, 20), "player"],
	"z1a_ruin_court": [Vector2i(32, 24), "player"],
	"z1b_fallen_shrine": [Vector2i(24, 20), "player"],
	"z1c_collapsed_corridor": [Vector2i(42, 16), "player"],
	"z2_hill_road": [Vector2i(56, 24), "player"],
	"z3_hill_foot": [Vector2i(28, 20), "shared"],
	"z4_poor_quarter": [Vector2i(54, 28), "shared"],
	"z5_guild_hall": [Vector2i(93, 19), "shared"],
}
const SANCTUARY := {  # issue scope: guild hall anchor, merchant, recruiter, recovery, memorial, trade spot, bounty board
	"z4_poor_quarter": ["guild_hall_door", "odo", "corwin", "marta", "sister_ines", "memorial", "trade_spot", "pell",
		"bounty_board", "hunt_gate"],
	"z5_guild_hall": ["guild_anchor", "fireplace", "quest_board", "quest_board_west",
		"quest_board_center", "quest_board_east", "quest_board_far_east"],
}
var failures := 0
var maps := {}  # map id -> CantoMap


func _initialize() -> void:
	_run.call_deferred()


func _run() -> void:
	var legend: Variant = CantoMap.pack_file("maps/legend.json")
	var story: Dictionary = CantoMap.pack_file("triggers.json")
	for file: String in ZONES:
		var map := CantoMap.new()
		root.add_child(map)
		check(map.build(CantoMap.pack_file("maps/%s.json" % file), legend) == OK, "%s builds" % file)
		maps[map.data["id"]] = map
		_check_zone(file, map)
		_check_terrain(map)
	check(PlaceholderArt.tile_size("unknown") == Vector2i.ZERO, "an unknown kit has no tile size")
	_check_alternatives(legend)
	_check_links()
	_check_sanctuary()
	await _check_npc_art()
	_check_mmo_footprints()
	_check_story(story)
	_check_review_slice()
	await _check_wake_scene()
	await _check_dialogue_portraits(story)
	var scene := (load("res://scenes/sanctuary.tscn") as PackedScene).instantiate() as CantoMap
	root.add_child(scene)
	check(scene.has_node("Anchors/pell") and scene.get_node("Anchors/pell").position == scene.anchor_position("pell"),
		"the Sanctuary scene loads the Z4 map with its named anchors (#307 walks here)")
	print("Godot canto maps: ", "PASS" if failures == 0 else "FAIL")
	quit(0 if failures == 0 else 1)


func _check_wake_scene() -> void:
	var launch := LaunchOptions.extra
	LaunchOptions.extra = launch + PackedStringArray(["--canto-campaign"])
	var campaign: Node2D = (load("res://scenes/canto_campaign.tscn") as PackedScene).instantiate()
	root.add_child(campaign)
	LaunchOptions.extra = launch
	var avatar: AnimatedSprite2D = campaign.avatar
	var original := avatar.position
	var seen := []
	avatar.frame_changed.connect(func() -> void:
		if avatar.animation == &"wake" and avatar.frame not in seen:
			seen.append(avatar.frame))
	await process_frame
	if seen.is_empty() and avatar.animation == &"wake" and avatar.frame == 0:
		seen.append(0)
	check(campaign.story_busy and avatar.sprite_frames == CharacterArt.AWAKENED_WAKE, "T01 plays the authored wake clip in Z0")
	Input.action_press("walk_right")
	await physics_frame
	await process_frame
	Input.action_release("walk_right")
	check(avatar.position == original and not avatar.has_node("GroundCaster"), "Wake keeps the Awakened in place without a shadow")
	await create_timer(1.3).timeout
	check(seen == [0, 1, 2, 3, 4, 5] and campaign.message_panel.visible, "The six wake poses finish before the opening dialogue")
	for i in 16:
		if not campaign.story_busy:
			break
		campaign.story_next.emit()
		await process_frame
	check(not campaign.story_busy and avatar.sprite_frames == CharacterArt.AWAKENED_MAP and avatar.animation == &"walk_S",
		"Opening dialogue restores the approved walk and gives movement back")
	campaign.queue_free()


func _check_dialogue_portraits(story: Dictionary) -> void:
	var campaign = (load("res://scenes/canto_campaign.tscn") as PackedScene).instantiate()
	root.add_child(campaign)
	campaign._load_story(story)
	campaign._build_story_panel()
	campaign._dialogue("canto1:prologue_merchant")
	var portrait: TextureRect = campaign.message_portrait
	var steady := portrait.texture as AtlasTexture
	check(portrait.visible and steady != null and steady.atlas.resource_path.ends_with("/merchant.png")
		and steady.region.position.x == 0, "The authored merchant dialogue displays the steady portrait")
	campaign.story_next.emit()
	var doubtful := portrait.texture as AtlasTexture
	check(doubtful != null and doubtful.atlas.resource_path.ends_with("/awakened.png")
		and doubtful.region.position.x == 480, "The next speaker displays the Awakened's doubtful expression")
	campaign.story_next.emit()
	check(not portrait.is_visible_in_tree(), "Choice rows hide the previous speaker portrait")
	campaign.story_choice_selected.emit(0)
	var surprised := portrait.texture as AtlasTexture
	check(portrait.is_visible_in_tree() and surprised != null and surprised.atlas.resource_path.ends_with("/merchant.png")
		and surprised.region.position.x == 96, "Returning from a choice shows the merchant's surprised expression")
	campaign.story_next.emit()
	campaign.story_next.emit()
	campaign._message("Narration")
	check(not portrait.visible and portrait.texture == null, "Narration clears the previous speaker portrait")
	campaign.story_next.emit()

	campaign._show_zone("z4_poor_quarter")
	var town: CantoMap = campaign.map
	var child := town._landmarks.get_node("child") as AnimatedSprite2D
	var player_camera: Vector2 = campaign.camera.position
	check(town.walk_npc("child", Vector2(-48, -48), 112.0) == null and child.animation == &"idle",
		"A scripted walk through the town boundary is rejected")
	campaign._dialogue("canto1:prologue_quarter")
	campaign.story_next.emit()
	campaign.story_next.emit()
	check(child.animation == &"walk_E", "The B14 child line starts a rightward walk")
	await create_timer(0.8).timeout
	check(child.position == town.anchor_position("child_run_to") and child.animation == &"idle",
		"The child reaches the clear story destination and returns to idle")
	check(campaign.camera.position == player_camera, "The B14 cut returns the camera to the player")
	for line in range(4):
		campaign.story_next.emit()
	campaign.queue_free()


func _check_zone(file: String, map: CantoMap) -> void:
	var kit: String = map.data["kit"]
	check(Vector2i(map.data["size"][0], map.data["size"][1]) == ZONES[file][0], "%s is %s tiles in the expanded layout" % [file, ZONES[file][0]])
	check(map.data["instance"] == ZONES[file][1], "%s instance is %s" % [file, ZONES[file][1]])
	check(map.tile == PlaceholderArt.tile_size(kit) and map.tiles.tile_set.tile_size == map.tile and map.tile != Vector2i.ZERO,
		"%s takes its tile size from the %s sheet JSON" % [file, kit])
	check(map.world_size() == Vector2(ZONES[file][0] * map.tile), "%s world size is cells x tile size" % file)
	check(map.tiles.tile_set.has_source(1), "%s loads the modular terrain atlas" % file)
	var cells := map.tiles.get_used_cells()
	check(cells.size() == ZONES[file][0].x * ZONES[file][0].y and cells.all(func(c: Vector2i) -> bool:
		return map.tiles.get_cell_atlas_coords(c) != Vector2i(-1, -1)), "%s paints every tile from modular atlases" % file)
	check(map.tiles.material == null and map.props.get_children().all(func(n: Node) -> bool:
		return (n as Sprite2D).visible and (n as Sprite2D).material == null and (n as Sprite2D).texture != null), "%s uses default materials and real art (D-53)" % file)
	var reach := _reachable(map, map.data["spawn"])
	var bounds := Rect2i(Vector2i.ZERO, ZONES[file][0])
	var ids := {}
	for subzone: Dictionary in map.data.get("subzones", []):
		var id: String = subzone["id"]
		var r: Array = subzone["rect"]
		var rect := Rect2i(r[0], r[1], r[2], r[3])
		check(id.count(":") == 1 and id.begins_with("canto1:" + map.data["zone"].to_lower() + "_"),
			"%s preserves the pack subzone ID %s" % [file, id])
		check(not ids.has(id) and bounds.encloses(rect) and rect.has_area(), "%s subzone %s has unique id and valid bounds" % [file, id])
		ids[id] = true
		check(reach.any(func(cell: Vector2i) -> bool: return rect.has_point(cell)), "%s subzone %s reachable" % [file, id])
		if subzone.has("landmark"):
			var anchor := map.anchor_position(subzone["landmark"])
			check(anchor != Vector2.INF and rect.has_point(map.cell_at(anchor)), "%s subzone %s contains its landmark" % [file, id])
	check(ids.size() > 1, "%s has named spatial subzones" % file)
	for endpoint: Array in map.data.get("reconstruction", {}).get("optional_ends", []):
		check(Vector2i(endpoint[0], endpoint[1]) in reach, "%s optional wing is reachable at %s" % [file, endpoint])
	for ridge: Dictionary in map.data.get("reconstruction", {}).get("ridges", []):
		var face := map.terrain.get_node_or_null(ridge["name"]) as Polygon2D
		check(face != null and not Geometry2D.triangulate_polygon(face.polygon).is_empty(),
			"%s terrain %s is a valid face" % [file, ridge["name"]])
		if face != null and ridge.get("blocks_walk", false):
			check(face.polygon in map._solid_landforms,
				"%s places its collider on the painted face %s" % [file, ridge["name"]])
	for name: String in map.data["anchors"]:
		check(Vector2i(map.data["anchors"][name][0], map.data["anchors"][name][1]) in reach, "%s anchor %s is reachable" % [file, name])
	for name: String in map.data["exits"]:
		var door: Array = map.data["exits"][name]["cell"]
		check(Vector2i(door[0], door[1]) in reach, "%s exit %s is reachable" % [file, name])
	for name: String in map.data.get("areas", {}):
		var r: Array = map.data["areas"][name]
		check(reach.any(func(c: Vector2i) -> bool: return Rect2i(r[0], r[1], r[2], r[3]).has_point(c)), "%s area %s is reachable" % [file, name])


func _check_terrain(map: CantoMap) -> void:
	var profile: Dictionary = map.data.get("terrain_profile", {})
	if profile.is_empty():
		return
	var id: String = map.data["id"]
	check(map.terrain != null and not map.tiles.visible, "%s uses its authored terrain in gameplay" % id)
	if map.terrain == null:
		return
	var floor := map.terrain.get_node_or_null(profile["walk_surface"]) as Polygon2D
	check(floor != null, "%s has an explicit walk surface" % id)
	if floor == null:
		return
	var missed: Array[Vector2i] = []
	var walk_through_barrier: Array[Vector2i] = []
	var barriers: Array = profile["surfaces"].filter(func(row: Dictionary) -> bool: return row.get("barrier", false))
	for cell: Vector2i in map.tiles.get_used_cells():
		if not map.walkable_cell(cell):
			continue
		for delta: Vector2 in [Vector2(-4, -4), Vector2(4, -4), Vector2(4, 4), Vector2(-4, 4)]:
			var at := map.center(cell) + delta
			if not Geometry2D.is_point_in_polygon(at, floor.polygon) and cell not in missed:
				missed.append(cell)
			for row: Dictionary in barriers:
				var wall := map.terrain.get_node(row["name"]) as Polygon2D
				if Geometry2D.is_point_in_polygon(at, wall.polygon) and cell not in walk_through_barrier:
					walk_through_barrier.append(cell)
	check(missed.is_empty(), "%s walk centers have solid footing: %s" % [id, missed])
	check(walk_through_barrier.is_empty(), "%s wall faces stay clear of walk centers: %s" % [id, walk_through_barrier])


func _check_alternatives(legend: Dictionary) -> void:
	var studies: Dictionary = JSON.parse_string(FileAccess.get_file_as_string("res://tests/previews/canto_layout_studies.json"))
	for file: String in ZONES:
		var source: CantoMap = maps["canto1:" + file]
		if source.data.has("plate"):
			continue  # The historical tile blockouts use the previous hall's footprint.
		var silhouettes: Array = [source.data["rows"]]
		for name: String in studies[file]:
			var data := source.data.duplicate()
			data.erase("art")
			data.erase("terrain_profile")
			data.erase("reconstruction")
			data["rows"] = studies[file][name]
			data["npcs"] = data.get("npcs", []).filter(func(npc: Dictionary) -> bool: return not npc.has("patrol"))
			var trial := CantoMap.new()
			root.add_child(trial)
			check(trial.build(data, legend) == OK and data["rows"] not in silhouettes, "%s %s is a distinct blockout" % [file, name])
			silhouettes.append(data["rows"])
			var reach := _reachable(trial, data["spawn"])
			for exit: Dictionary in data["exits"].values():
				var target: Array = exit["cell"]
				check(Vector2i(target[0], target[1]) in reach, "%s %s route reaches its exit" % [file, name])
			for anchor: Array in data["anchors"].values():
				check(Vector2i(anchor[0], anchor[1]) in reach, "%s %s can reach %s" % [file, name, anchor])
			trial.queue_free()


## Walkable cells reachable from a cell, 4-way (Lore XIII-J §7).
func _reachable(map: CantoMap, from: Array) -> Array:
	var start := Vector2i(from[0], from[1])
	var seen := [start] if map.can_stand(map.center(start)) else []
	var i := 0
	while i < seen.size():
		for step: Vector2i in [Vector2i.LEFT, Vector2i.RIGHT, Vector2i.UP, Vector2i.DOWN]:
			var next: Vector2i = seen[i] + step
			if next not in seen and _foot_route(map, seen[i], next):
				seen.append(next)
		i += 1
	return seen


func _foot_route(map: CantoMap, first: Vector2i, next: Vector2i) -> bool:
	if not map.walkable_cell(next):
		return false
	var origin := map.center(first)
	var target := map.center(next)
	for step in range(1, int(origin.distance_to(target)) + 1):
		var at := origin.move_toward(target, step)
		if not map.can_stand(at) and (map.exit_at(at).is_empty() or not map.can_walk(at)):
			return false
	return true


## Every exit leads to a map whose entry exit leads back (the expedition gate leaves the maps).
func _check_links() -> void:
	for id: String in maps:
		var map: CantoMap = maps[id]
		for name: String in map.data["exits"]:
			var exit: Dictionary = map.data["exits"][name]
			if exit["to"] == "expedition":
				continue
			var other: CantoMap = maps.get(exit["to"])
			check(other != null and other.data["exits"].get(exit["entry"], {}).get("to") == id, "%s %s links back from %s" % [id, name, exit["to"]])
			if other != null:
				var at := other.arrival_position(exit["entry"])
				check(at != Vector2.INF and other.exit_at(at).is_empty() and other.can_walk(at),
					"%s %s arrives on traversable interior ground" % [id, name])


func _check_sanctuary() -> void:
	for file: String in SANCTUARY:
		var map: CantoMap = maps["canto1:" + file]
		check(map.data["safe"] and map.data["instance"] == "shared", "%s is the safe shared Sanctuary" % file)
		for anchor: String in SANCTUARY[file]:
			check(map.anchor_position(anchor) != Vector2.INF, "%s has the %s anchor" % [file, anchor])
	var town: CantoMap = maps["canto1:z4_poor_quarter"]
	var leaving := maps.values().filter(func(m: CantoMap) -> bool:
		return m.data["exits"].values().any(func(e: Dictionary) -> bool: return e["to"] == "expedition"))
	check(leaving == [town], "the hunt is entered only from the Sanctuary street")
	var gate: Dictionary = town.data["exits"]["south"]
	var cell := Vector2i(gate["cell"][0], gate["cell"][1])
	var r: Array = town.data["areas"]["hunt_boundary"]
	check(gate["to"] == "expedition" and Rect2i(r[0], r[1], r[2], r[3]).has_point(cell + Vector2i.UP), "the hunt boundary is just inside the gate")
	var row: String = town.data["rows"][cell.y]
	check(row.count("+") == 1 and row.replace("+", "").replace("#", "").is_empty(), "the gate is the one opening in the town wall")
	check(town.anchor_position("bounty_board").distance_to(town.center(cell)) <= 4.0 * town.tile.x, "the bounty board stands at the gate")
	var posts: Array = town.data["props"].filter(func(p: Dictionary) -> bool: return p["prop"] == "lantern_post")
	check(posts.size() == 2 and posts.all(func(p: Dictionary) -> bool: return absi(int(p["cell"][0]) - cell.x) == 2),
		"two lantern posts frame the gate")
	check(not town.exit_open("south", {}) and town.exit_open("south", {"FLAG_GUILD_NAMED": true}), "the hunt opens once the guild is named")
	var hall: CantoMap = maps["canto1:z5_guild_hall"]
	var facade: Dictionary = town.data["decor"].filter(func(entry: Dictionary) -> bool: return entry.get("asset") == "guild_front")[0]
	var threshold := Vector2(facade["at"][0], facade["at"][1] - 4)
	var doorway := town.anchor_position("guild_hall_door")
	var outside := town.arrival_position("east")
	var inside := hall.arrival_position("south")
	check(town.exit_at(threshold) == "east" and town.exit_at(doorway) == "east" and town.exit_at(Vector2(1328, 464)).is_empty(),
		"the guild exit is through the painted door and off the former street edge")
	check(town.can_stand(threshold) and not town.can_walk(threshold + Vector2(-22, 0))
		and not town.can_walk(threshold + Vector2(22, 0)), "the guild door is clear between the two solid facade sides")
	check(town.can_stand(outside) and town.exit_at(outside).is_empty() and outside.x == threshold.x
		and outside.y > threshold.y and _foot_route(town, town.cell_at(outside), town.cell_at(doorway)),
		"leaving the Guild Hall lands on its approach with room to come back through the door")
	var hall_door: Array = hall.data["exits"]["south"]["cell"]
	var south_cell := Vector2i(hall_door[0], hall_door[1])
	check(hall.can_stand(inside) and hall.exit_at(inside).is_empty() and inside == hall.anchor_position("hall_entry")
		and hall.cell_at(inside) == south_cell + Vector2i.UP and _foot_route(hall, hall.cell_at(inside), south_cell),
		"entering the Guild Hall lands north of its south door, clear of the return trigger")
	var hearth := hall.anchor_position("fireplace")
	check(hearth.x == inside.x and range(int(hearth.y), int(inside.y) + 1).all(
		func(y: int) -> bool: return hall.can_stand(Vector2(inside.x, y))),
		"the full northbound aisle from the south vestibule to the hearth is clear")
	check(not hall.can_walk(hall.center(south_cell) + Vector2(-58, 0))
		and not hall.can_walk(hall.center(south_cell) + Vector2(58, 0))
		and hall.exit_at(hall.center(south_cell) + Vector2(-28, 0)) == "south"
		and hall.exit_at(hall.center(south_cell) + Vector2(28, 0)) == "south",
		"both sides of the inner Guild Hall threshold block movement")
	check(hall._plate != null and not hall.tiles.visible and hall._plate.texture.get_size() == Vector2(2968, 584),
		"the Guild Hall displays the supplied plate at one texture pixel per world pixel")
	check(hall._plate_depth.get_child_count() == hall.data["plate"]["occluders"].size(),
		"the Hall depth cutouts sort in front of walkers behind the furniture")
	check(hall._flames.size() == 1, "the fireplace was loaded with its own flame")
	if hall._flames.is_empty():
		return
	var fire := hall._flames[0]
	check(not fire.visible, "the firebox is cold before FLAG_FIRE_LIT")
	hall.apply_flags({"FLAG_FIRE_LIT": true})
	check(fire.visible and fire.sprite_frames.get_frame_count(&"default") == 4
		and fire.is_playing() != bool(GameSettings.value("flicker_reduction")),
		"the hall fireplace animates after FLAG_FIRE_LIT, respecting reduced flicker")


func _check_npc_art() -> void:
	var groups := {
		"z1a_ruin_court": ["julian", "alice"],
		"z3_hill_foot": ["dust_merchant"],
		"z4_poor_quarter": ["marta", "ines", "odo", "pell", "corwin", "old_woman", "child"],
	}
	var watched: Dictionary = {}
	for zone: String in groups:
		var map: CantoMap = maps["canto1:" + zone]
		for id: String in groups[zone]:
			var npc := map._landmarks.get_node_or_null(id) as AnimatedSprite2D
			check(npc != null, "%s instantiates named NPC %s" % [zone, id])
			if npc == null:
				continue
			var frames := npc.sprite_frames
			check(npc.animation == &"idle" and npc.is_playing() and npc.scale == Vector2(0.5, 0.5)
				and frames.get_frame_count(&"idle") == 2 and frames.get_animation_loop(&"idle"),
				"%s runs its own registered two-pose loop at world scale" % id)
			if frames.get_frame_count(&"idle") != 2:
				continue
			watched[id] = false
			npc.frame_changed.connect(func() -> void:
				if npc.frame == 1:
					watched[id] = true)
			for index in range(2):
				var art := frames.get_frame_texture(&"idle", index) as AtlasTexture
				var material := art.atlas as CanvasTexture if art != null else null
				check(material != null and material.normal_texture != null and art.get_size() == Vector2(64, 96)
					and CharacterArt.silhouette(art).end.y == 92,
					"%s frame %d keeps its feet and normal map" % [id, index])
			if id in ["julian", "alice", "dust_merchant", "old_woman", "child"]:
				for direction: String in ["S", "W", "E", "N"]:
					var clip := StringName("walk_" + direction)
					check(frames.has_animation(clip) and frames.get_frame_count(clip) == 4
						and frames.get_animation_loop(clip), "%s has a four-pose %s walk" % [id, direction])
					if not frames.has_animation(clip):
						continue
					for step in frames.get_frame_count(clip):
						var pose := frames.get_frame_texture(clip, step) as AtlasTexture
						check(pose != null and pose.get_size() == Vector2(64, 96)
							and pose.atlas is CanvasTexture and CharacterArt.silhouette(pose).end.y == 92,
							"%s %s frame %d is registered at the original world density" % [id, direction, step])
	var town: CantoMap = maps["canto1:z4_poor_quarter"]
	for id: String in ["corwin", "old_woman", "child"]:
		var npc := town._landmarks.get_node_or_null(id) as AnimatedSprite2D
		check(npc != null and npc.position == town.anchor_position(id) and town.can_stand(npc.position),
			"%s is at the existing reachable story anchor" % id)
	await create_timer(3.6).timeout
	for id: String in watched:
		check(watched[id], "%s advanced to its idle gesture on the live map" % id)


func _check_mmo_footprints() -> void:
	for map: CantoMap in maps.values():
		check(map.data["safe"], "%s is a safe overland zone" % map.data["id"])
		for raw: Array in map.data.get("collision", []):
			var at := Vector2(raw[0] + raw[2] * 0.5, raw[1] + raw[3] * 0.5)
			check(not map.can_stand(at), "%s blocks foot contact at %s" % [map.data["id"], at])
	var gate: CantoMap = maps["canto1:z0_cliff_outcrop"]
	check(gate.can_stand(Vector2(820, 208)) and gate.props.get_child_count() >= 8,
		"the gate has separate architecture and a clear 32 px threshold")
	var hall: CantoMap = maps["canto1:z5_guild_hall"]
	check(not hall.can_stand(Vector2(382, 374)) and hall.can_stand(Vector2(450, 374)),
		"the table blocks feet and its aisle is open")
	var raw_spawn: Array = hall.data["shared_spawn"]
	var shared_spawn := Vector2(raw_spawn[0], raw_spawn[1])
	for slot in 7:
		check(hall.can_stand(shared_spawn + Vector2((slot - 3) * 24, 0)), "safe Guild Hall spawn %d" % slot)
	for npc: Dictionary in hall.data["npcs"]:
		if not npc.has("service"):
			continue
		var at := Vector2(npc["at"][0], npc["at"][1] + 46)
		check(hall.can_stand(at) and hall.nearby_service(at) == npc["service"],
			"%s is reachable from the public side of its counter" % npc["id"])
	check(hall._patrols.size() == 3, "three local walkers have collision-validated loops")


func _check_story(story: Dictionary) -> void:
	var triggers: Array = story["triggers"]
	var ids := triggers.map(func(t: Dictionary) -> String: return t["id"])
	check(triggers.size() == 15 and range(15).all(func(i: int) -> bool: return (ids[i] as String).begins_with("canto1:t%02d_" % (i + 1))),
		"triggers.json lists T01-T15 in order")
	for e: Dictionary in story["encounters"]:
		var map: CantoMap = maps.get(e["zone"])
		check(map != null and map.anchor_position(e["anchor"]) != Vector2.INF, "%s keeps its legacy encounter anchor" % e["id"])
		check(e["enemies"].all(func(x: Dictionary) -> bool: return x["enemy"] in PlaceholderArt.enemy_ids()), "%s enemies are roster IDs" % e["id"])
		check(e["no_loss"] and maps[e["fall_respawn"]["zone"]].anchor_position(e["fall_respawn"]["anchor"]) != Vector2.INF,
			"%s: a fall wakes you at the embers (Lore XVIII §10)" % e["id"])
	var items := PlaceholderArt.item_ids()
	for p: Dictionary in story["pickups"]:
		check(maps[p["zone"]].anchor_position(p["anchor"]) != Vector2.INF and (not p.has("item") or p["item"] in items), "pickup at %s" % p["anchor"])
	for t: Dictionary in triggers:
		var map: CantoMap = maps.get(t["zone"])
		check(map != null, "%s zone exists" % t["id"])
		match t["on"]:
			"interact": check(map.anchor_position(t["target"]) != Vector2.INF, "%s targets an anchor" % t["id"])
			"enter": check(map.data.get("areas", {}).has(t["target"]), "%s targets an area" % t["id"])
		for a: Dictionary in t["actions"]:
			check(a["do"] != "battle", "%s has no overworld combat" % t["id"])
			if a["do"] == "grant":
				check(a["items"].all(func(i: String) -> bool: return i in items), "%s grants roster items" % t["id"])

	# The walkthrough: each event in story order fires its trigger once; repeats and early events fire nothing.
	var runner := PrologueTriggers.new(story)
	var events := triggers.map(func(t: Dictionary) -> Dictionary: return {"on": t["on"], "zone": t["zone"], "target": t["target"]})
	check(runner.handle(events[14]).is_empty() and runner.handle(events[6]).is_empty(), "a later trigger does not fire early")
	var order: Array[String] = []
	for i in events.size():
		var exits_before := _open_exits(runner.flags)
		var trigger := runner.handle(events[i])
		order.append(trigger.get("id", ""))
		check(runner.handle(events[i]).is_empty(), "%s fires only once" % ids[i])
		var opened := _open_exits(runner.flags).filter(func(e: String) -> bool: return e not in exits_before)
		if not trigger.is_empty() and not trigger["sets"].is_empty():
			print("  %s sets %s, opens %s" % [trigger["id"], trigger["sets"], opened])
	check(order == ids, "T01-T15 fire once each, in order")
	check(runner.fired.size() == 15 and not runner.flags.has("FLAG_GUILD_NAMED"), "the guild name, not a trigger, ends the prologue")
	for i in events.size():
		check(runner.handle(events[i]).is_empty(), "replaying %s fires nothing" % ids[i])
	# every gated exit of the prologue is open by the end, so the path Z0 -> Z5 is walkable
	var gated := []
	for id: String in maps:
		for name: String in maps[id].data["exits"]:
			if maps[id].data["exits"][name]["to"] != "expedition" and not maps[id].exit_open(name, runner.flags):
				gated.append("%s %s" % [id, name])
	check(gated.is_empty(), "every prologue exit is open after T15 (%s)" % [gated])


func _check_review_slice() -> void:
	var review: Node2D = load("res://tests/previews/canto_world_review.tscn").instantiate()
	root.add_child(review)
	var opening: PrologueTriggers = review.opening
	var avatar: AnimatedSprite2D = review.avatar
	var map: CantoMap = review.map
	var key := InputEventKey.new()
	key.physical_keycode = KEY_E
	key.pressed = true
	check(opening.fired.size() == 1 and opening.flags.has("FLAG_WOKE"), "review wakes at T01")
	_walk_review(review, map.anchor_position("puddle"))
	review._unhandled_key_input(key)
	check(opening.fired.size() == 1, "review cannot inspect water before collecting gear")
	_walk_review(review, map.anchor_position("sword"))
	review._unhandled_key_input(key)
	check(opening.flags.has("FLAG_GEAR") and not review.gear.visible, "E at the sword records T02")
	_walk_review(review, map.anchor_position("puddle"))
	review._unhandled_key_input(key)
	check(opening.flags.has("FLAG_JOURNAL") and not map.exit_open("east", opening.flags), "T03 keeps the east exit closed")
	_walk_review(review, map.anchor_position("sea_edge"))
	review._physics_process(0.0)
	check(opening.flags.has("FLAG_SEA_SEEN") and map.exit_open("east", opening.flags), "the overlook records T04 and opens east")
	var door: Array = map.data["exits"]["east"]["cell"]
	_walk_review(review, map.center(Vector2i(door[0], door[1])))
	check(review.map.data["zone"] == "Z1a" and avatar.position == review.map.arrival_position("west"),
		"opening slice crosses into the Ruin Court at the inbound socket")
	review.queue_free()


func _walk_review(review: Node2D, target: Vector2) -> void:
	var map: CantoMap = review.map
	var start := map.cell_at(review.avatar.position)
	var end := map.cell_at(target)
	var seen := {start: start}
	var pending: Array[Vector2i] = [start]
	var actions := {Vector2i.RIGHT: "walk_right", Vector2i.LEFT: "walk_left",
		Vector2i.UP: "walk_up", Vector2i.DOWN: "walk_down"}
	while not pending.is_empty() and not seen.has(end):
		var at: Vector2i = pending.pop_front()
		for direction: Vector2i in actions:
			var cell := at + direction
			if map.walkable_cell(cell) and not seen.has(cell):
				seen[cell] = at
				pending.append(cell)
	check(seen.has(end), "opening route reaches %s" % target)
	if not seen.has(end):
		return
	var trail: Array[Vector2i] = []
	var cell := end
	while cell != start:
		trail.push_front(cell - seen[cell])
		cell = seen[cell]
	for direction: Vector2i in trail:
		Input.action_press(actions[direction])
		for step in 8:
			review._physics_process(0.04)
			if review.map != map:
				break
		Input.action_release(actions[direction])
		if review.map != map:
			return
	check(review.avatar.position.is_equal_approx(target), "player can walk to %s with foot collision" % target)


func _open_exits(flags: Dictionary) -> Array:
	var open := []
	for id: String in maps:
		for name: String in maps[id].data["exits"]:
			if maps[id].exit_open(name, flags):
				open.append("%s %s" % [(id as String).trim_prefix("canto1:"), name])
	return open


func check(passed: bool, description: String) -> void:
	if not passed:
		print("FAIL ", description)
		failures += 1
