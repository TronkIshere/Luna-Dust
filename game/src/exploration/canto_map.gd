class_name CantoMap
extends Node2D
## A Canto I zone from the pack map data (#106): kit tiles, props, damage overlays and named anchors (Marker2D under
## $Anchors), plus walk, area and exit queries in world positions. One tile is PlaceholderArt.tile_size(kit) (D-52).
## Everything keeps the default material so the runtime Light2D reaches it; no light is drawn here (D-53).

const TERRAIN := preload("res://src/exploration/canto_terrain.gd")
const PACK := "cantos/canto_01/"
const RISING_DUST := preload("res://src/exploration/rising_dust.gd")
const MMO_ART := "res://assets/art/environment/canto_mmo/"
const NPC_ART := "res://assets/art/characters/canto_npcs/"
const FEET := [Vector2.ZERO, Vector2(-6, 0), Vector2(6, 0), Vector2(0, -4), Vector2(0, 4)]
const MODULES := "res://assets/art/environment/canto_modules/"
const MATERIALS := {"Z0": "slate", "Z1a": "flagstone", "Z1b": "flagstone",
	"Z1c": "flagstone", "Z2": "earth", "Z3": "earth", "Z4": "cobbles", "Z5": "timber"}

## The map file to build on ready (for example "z4_poor_quarter"); empty = call build() yourself.
@export var zone := ""

var data := {}
var tile := Vector2i.ZERO
var tiles := TileMapLayer.new()
var terrain: CantoTerrain
var props := Node2D.new()
var anchors := Node2D.new()
var _landmarks := Node2D.new()
var _collision: Array[Rect2] = []
var _solid_landforms: Array[PackedVector2Array] = []
var _flames: Array[AnimatedSprite2D] = []
var _patrols: Array[Tween] = []
var _walkable: Array = []
var _ground_source := -1
var _water_source := -1
var _wall_source := -1
var _trail_source := -1
var _blocked := {}
var _fissure: Node2D
var _prop_sprites: Array = []  # [Sprite2D, prop entry]
var _plate: Sprite2D
var _plate_depth: Node2D


func _ready() -> void:
	if not zone.is_empty():
		build(CantoMap.pack_file("maps/%s.json" % zone), CantoMap.pack_file("maps/legend.json"))


## A JSON file of the Canto I pack, or null.
## shortcut: reads content/ next to the executable, else the source tree; #114 bundles the pack with the client.
static func pack_file(path: String) -> Variant:
	for root: String in [OS.get_executable_path().get_base_dir().path_join("content"),
			ProjectSettings.globalize_path("res://").path_join("../content")]:
		var file := root.path_join(PACK + path)
		if FileAccess.file_exists(file):
			return JSON.parse_string(FileAccess.get_file_as_string(file))
	return null


func build(map: Variant, legend: Variant) -> Error:
	if not map is Dictionary or not legend is Dictionary or not map.get("rows") is Array:
		return ERR_INVALID_DATA
	tile = PlaceholderArt.tile_size(map["kit"])
	var size := Vector2i(map["size"][0], map["size"][1])
	if tile == Vector2i.ZERO or map["rows"].size() != size.y or map["rows"].any(func(r: String) -> bool: return r.length() != size.x):
		return ERR_INVALID_DATA
	data = map
	_walkable = legend["walkable"]
	for child: Node in [tiles, props, anchors, _landmarks]:
		if child.get_parent() == null:
			add_child(child)
	tiles.name = "Tiles"
	props.name = "Props"
	anchors.name = "Anchors"
	tiles.tile_set = PlaceholderArt.kit_tiles(map["kit"])
	var material: String = MATERIALS.get(data["zone"], "slate")
	_ground_source = _add_material(material)
	_wall_source = _add_material("stone_wall" if material in ["flagstone", "cobbles"] else "slate_dark")
	_trail_source = _add_material(material + "_trail")
	_water_source = _add_material("water")
	_paint(legend["tiles"])
	if is_instance_valid(terrain):
		terrain.free()
	terrain = null
	var profile: Dictionary = data.get("terrain_profile", {})
	var reconstruction: Dictionary = data.get("reconstruction", {})
	if not profile.is_empty() or data.has("terrain_grid"):
		var construction := TERRAIN.new()
		var built := construction.build(Vector2(size * tile), profile) if not profile.is_empty() \
			else construction.build_grid(data["rows"], tile.x, data["terrain_grid"], data.get("paved", []),
				reconstruction.get("floor", "bedrock"), reconstruction.get("path", ""))
		if built:
			construction.build_landforms(reconstruction)
			terrain = construction
			terrain.name = "Terrain"
			terrain.z_index = -2
			add_child(terrain)
		else:
			construction.free()
	if not _place_plate(data.get("plate", {})):
		return ERR_INVALID_DATA
	tiles.visible = terrain == null and _plate == null
	y_sort_enabled = terrain != null or _plate != null
	props.y_sort_enabled = y_sort_enabled
	_landmarks.y_sort_enabled = y_sort_enabled
	_collision.clear()
	_solid_landforms.clear()
	if terrain != null:
		for ridge: Dictionary in reconstruction.get("ridges", []):
			if ridge.get("blocks_walk", false):
				var face := terrain.get_node(ridge["name"]) as Polygon2D
				_solid_landforms.append(face.polygon)
	for rect: Array in data.get("collision", []):
		_collision.append(Rect2(rect[0], rect[1], rect[2], rect[3]))
	_place_props()
	_place_environment(reconstruction)
	_place_landmarks()
	for child: Node in anchors.get_children():
		child.free()
	for name: String in map["anchors"]:
		var marker := Marker2D.new()
		marker.name = name
		marker.position = center(_cell(map["anchors"][name]))
		anchors.add_child(marker)
	_fissure = null
	if data["zone"] == "Z0":
		_fissure = RISING_DUST.new()
		_fissure.position = anchor_position("sea_edge") + Vector2(-15, 55)
		anchors.add_child(_fissure)
	return OK


func _place_plate(spec: Dictionary) -> bool:
	if is_instance_valid(_plate):
		_plate.free()
	if is_instance_valid(_plate_depth):
		_plate_depth.free()
	_plate = null
	_plate_depth = null
	if spec.is_empty():
		return true
	var texture := load(spec["image"]) as Texture2D
	if texture == null or not Rect2(Vector2.ZERO, world_size()).encloses(Rect2(Vector2.ZERO, texture.get_size())):
		return false
	var unshaded := CanvasItemMaterial.new()
	unshaded.light_mode = CanvasItemMaterial.LIGHT_MODE_UNSHADED
	_plate = Sprite2D.new()
	_plate.name = "MapPlate"
	_plate.texture = texture
	_plate.centered = false
	_plate.material = unshaded
	_plate.z_index = -2
	add_child(_plate)
	var margin := ColorRect.new()
	margin.color = Color("#1b1b1a")
	margin.size = world_size()
	margin.mouse_filter = Control.MOUSE_FILTER_IGNORE
	margin.show_behind_parent = true
	margin.material = unshaded
	_plate.add_child(margin)

	_plate_depth = Node2D.new()
	_plate_depth.name = "PlateDepth"
	_plate_depth.y_sort_enabled = true
	add_child(_plate_depth)
	for outline: Array in spec.get("occluders", []):
		var uv := PackedVector2Array()
		var baseline := 0.0
		for point: Array in outline:
			var at := Vector2(_cell(point))
			uv.append(at)
			baseline = maxf(baseline, at.y)
		var cutout := Polygon2D.new()
		cutout.position.y = baseline
		cutout.uv = uv
		cutout.polygon = Transform2D(0.0, Vector2(0.0, -baseline)) * uv
		cutout.texture = texture
		cutout.material = unshaded
		_plate_depth.add_child(cutout)
	if spec.has("firebox"):
		var bounds: Array = spec["firebox"]
		# Cover the reference's painted flame so the story flag and live animation own the firebox.
		var firebox := ColorRect.new()
		firebox.color = Color("#060707")
		firebox.position = Vector2(bounds[0], bounds[1])
		firebox.size = Vector2(bounds[2], bounds[3])
		firebox.mouse_filter = Control.MOUSE_FILTER_IGNORE
		firebox.material = unshaded
		_plate.add_child(firebox)
	return true


## The map's size in world pixels (the walkable town area for #307).
func world_size() -> Vector2:
	return Vector2(data["size"][0] * tile.x, data["size"][1] * tile.y)


func cell_at(at: Vector2) -> Vector2i:
	return Vector2i(floori(at.x / tile.x), floori(at.y / tile.y))


func center(cell: Vector2i) -> Vector2:
	return Vector2(cell * tile) + Vector2(tile) / 2.0


## Arrive just inside a reciprocal door, so entering a scene cannot immediately
## trigger its return exit. Existing maps without a previous zone use their spawn.
func arrival_position(entry := "") -> Vector2:
	if entry.is_empty():
		var spawn := _cell(data["spawn"])
		return center(spawn) if walkable_cell(spawn) else Vector2.INF
	if not data["exits"].has(entry):
		return Vector2.INF
	var connection: Dictionary = data["exits"][entry]
	if connection.has("arrival_cell"):
		var at := center(_cell(connection["arrival_cell"]))
		return at if can_stand(at) and exit_at(at).is_empty() else Vector2.INF
	var door := _cell(connection["cell"])
	var size := Vector2i(int(data["size"][0]), int(data["size"][1]))
	var inward := Vector2i.ZERO
	if door.x == 0:
		inward = Vector2i.RIGHT
	elif door.x == size.x - 1:
		inward = Vector2i.LEFT
	elif door.y == 0:
		inward = Vector2i.DOWN
	elif door.y == size.y - 1:
		inward = Vector2i.UP
	var inside := door + inward
	if inward == Vector2i.ZERO or not walkable_cell(inside):
		return Vector2.INF
	return center(inside)


func anchor_position(name: String) -> Vector2:
	var cell: Variant = data.get("anchors", {}).get(name)
	return Vector2.INF if cell == null else center(_cell(cell))


func hide_pickup(anchor: String) -> void:
	for pair: Array in _prop_sprites:
		if pair[1].get("pickup") == anchor:
			(pair[0] as Sprite2D).hide()


func walkable_cell(cell: Vector2i) -> bool:
	return can_walk(center(cell))


func _walkable_tile(cell: Vector2i) -> bool:
	var rows: Array = data["rows"]
	if cell.y < 0 or cell.y >= rows.size() or cell.x < 0 or cell.x >= (rows[cell.y] as String).length():
		return false
	return (rows[cell.y] as String)[cell.x] in _walkable and not _blocked.has(cell)


func can_walk(at: Vector2) -> bool:
	if not _walkable_tile(cell_at(at)):
		return false
	for barrier: PackedVector2Array in _solid_landforms:
		if Geometry2D.is_point_in_polygon(at, barrier):
			return false
	return not _collision.any(func(rect: Rect2) -> bool: return rect.has_point(at))


func can_stand(at: Vector2) -> bool:
	return FEET.all(func(offset: Vector2) -> bool: return can_walk(at + offset))


func nearby_service(at: Vector2) -> String:
	var distance := 55.0
	var service := ""
	for entry: Dictionary in data.get("npcs", []):
		if not entry.has("service"):
			continue
		var near := at.distance_to(_npc_position(entry))
		if near < distance:
			service = entry["service"]
			distance = near
	return service


func _npc_position(entry: Dictionary) -> Vector2:
	if entry.has("anchor"):
		return center(_cell(data["anchors"][entry["anchor"]]))
	return Vector2(_cell(entry["at"]))


## Plays a scripted NPC move only along ground the map already allows actors to stand on.
func walk_npc(id: String, destination: Vector2, speed: float) -> Tween:
	var actor := _landmarks.get_node_or_null(id) as AnimatedSprite2D
	if actor == null or not destination.is_finite() or not is_finite(speed) or speed <= 0.0:
		return null
	var motion := destination - actor.position
	if motion.is_zero_approx() or String(actor.animation).begins_with("walk_") and actor.is_playing():
		return null
	var clip := CharacterArt.walk_clip(motion, actor.sprite_frames)
	if not actor.sprite_frames.has_animation(clip):
		return null
	var distance := motion.length()
	if not _clear_walk(actor.position, destination):
		return null
	actor.play(clip)
	var travel := create_tween()
	travel.tween_property(actor, "position", destination, distance / speed)
	travel.tween_callback(actor.play.bind(&"idle"))
	return travel


func _clear_walk(origin: Vector2, destination: Vector2) -> bool:
	var samples := maxi(1, ceili(origin.distance_to(destination) / 4.0))
	for step in range(1, samples + 1):
		var at := origin.lerp(destination, float(step) / samples)
		if not can_stand(at) or not exit_at(at).is_empty():
			return false
	return true


func _patrol(actor: AnimatedSprite2D, route: Array, delay: float) -> void:
	var start := actor.position
	var points: Array[Vector2] = []
	for raw: Array in route:
		points.append(Vector2(_cell(raw)))
	points.append(start)
	var from := start
	for at: Vector2 in points:
		if at == from or not _clear_walk(from, at) or not actor.sprite_frames.has_animation(
				CharacterArt.walk_clip(at - from, actor.sprite_frames)):
			push_warning("Hall patrol does not have a clear walk segment for " + str(actor.name))
			return
		from = at
	var loop := create_tween().set_loops()
	_patrols.append(loop)
	from = start
	if delay > 0.0:
		loop.tween_interval(delay)
	for at: Vector2 in points:
		loop.tween_callback(actor.play.bind(CharacterArt.walk_clip(at - from, actor.sprite_frames)))
		loop.tween_property(actor, "position", at, at.distance_to(from) / 44.0)
		loop.tween_callback(actor.play.bind(&"idle"))
		loop.tween_interval(0.8)
		from = at


## The named areas (trigger regions such as "court" or "hunt_boundary") that contain this position.
func areas_at(at: Vector2) -> Array:
	var cell := cell_at(at)
	return data.get("areas", {}).keys().filter(func(name: String) -> bool:
		var r: Array = data["areas"][name]
		return Rect2i(r[0], r[1], r[2], r[3]).has_point(cell))


## The exit whose door cell holds this position, or "".
func exit_at(at: Vector2) -> String:
	var cell := cell_at(at)
	for name: String in data["exits"]:
		var door: Dictionary = data["exits"][name]
		if door.has("rect"):
			var span: Array = door["rect"]
			if Rect2i(span[0], span[1], span[2], span[3]).has_point(cell):
				return name
		elif _cell(door["cell"]) == cell:
			return name
	return ""


func exit_open(name: String, flags: Dictionary) -> bool:
	return data["exits"].has(name) and data["exits"][name]["requires"].all(func(flag: String) -> bool: return flags.has(flag))


## Props with an "on_flag" state (the fireplace's teal fire, the opened hatch) follow the current flags.
func apply_flags(flags: Dictionary) -> void:
	if is_instance_valid(_fissure):
		_fissure.set("settled", flags.has("FLAG_TIDEWARDEN_DOWN"))
	for pair: Array in _prop_sprites:
		var state: String = pair[1].get("state", "intact")
		for flag: String in pair[1].get("on_flag", {}):
			if flags.has(flag):
				state = pair[1]["on_flag"][flag]
		var sprite := pair[0] as Sprite2D
		sprite.texture = _prop_texture(pair[1], state)
		if sprite.has_node("FloorCaster"):
			SceneLighting.prop_shadow(sprite)
	for flame: AnimatedSprite2D in _flames:
		var flag: String = flame.get_meta("flag")
		flame.visible = flag.is_empty() or flags.has(flag)
		if flame.visible and not GameSettings.value("flicker_reduction"):
			flame.play()
		else:
			flame.pause()


func _paint(legend: Dictionary) -> void:
	tiles.clear()
	var kit: String = data["kit"]
	var rows: Array = data["rows"]
	for y in range(rows.size()):
		for x in range(rows[y].length()):
			var name: String = legend[(rows[y] as String)[x]]
			var source := -1
			match name:
				"edge": source = _water_source
				"wall", "pillar_base": source = _wall_source
				"door":
					if data["zone"] == "Z0":
						source = _ground_source
				_:
					if name.begins_with("floor"):
						source = _trail_source if name == "floor_detail_2" and _trail_source >= 0 else _ground_source
			if source >= 0:
				var atlas := tiles.tile_set.get_source(source) as TileSetAtlasSource
				var period := atlas.get_atlas_grid_size()
				tiles.set_cell(Vector2i(x, y), source, Vector2i(x % period.x, y % period.y))
				continue
			if name == "floor":
				name = "floor_%d" % ((x * 7 + y * 3) % 4)
			elif name == "wall":
				var below := (rows[y + 1] as String)[x] if y + 1 < rows.size() else "#"
				name = "wall_face_%d" % (x % 3) if below in _walkable else "wall_top"
			tiles.set_cell(Vector2i(x, y), 0, PlaceholderArt.kit_cell(kit, "%s_%s" % [kit, name]))


func _add_material(material: String) -> int:
	var texture := module_texture("terrain", material)
	if texture == null:
		return -1
	var atlas := TileSetAtlasSource.new()
	atlas.texture = texture
	atlas.texture_region_size = tile
	var count := atlas.get_atlas_grid_size()
	for y in range(count.y):
		for x in range(count.x):
			atlas.create_tile(Vector2i(x, y))
	return tiles.tile_set.add_source(atlas)


static func module_texture(category: String, key: String) -> Texture2D:
	var path := MODULES.path_join(category).path_join(key + ".png")
	return load(path) if ResourceLoader.exists(path, "Texture2D") else null


func _mmo_texture(id: String) -> Texture2D:
	var path := MMO_ART + id + ".png"
	return load(path) if not id.is_empty() and ResourceLoader.exists(path, "Texture2D") else null


func _prop_texture(entry: Dictionary, state: String) -> Texture2D:
	var replacement_art := _mmo_texture(entry.get("asset_mmo", ""))
	if replacement_art != null:
		return replacement_art
	var prop: String = entry["prop"]
	if terrain != null and entry.has("art_v3"):
		var variant: String = entry["art_v3"]
		if prop == "fireplace" and state != "intact":
			variant += "_lit"
		var custom := TERRAIN.texture_for(variant)
		if custom == null:
			custom = module_texture("props", variant)
		if custom != null:
			return custom
	var key := prop if state == "intact" else prop + "_" + state
	if prop == "fireplace" and state != "intact":
		key = "fireplace_lit"
	var replacement := module_texture("props", key)
	return replacement if replacement != null else PlaceholderArt.prop_texture(prop, state)


func _place_props() -> void:
	for child: Node in props.get_children():
		child.free()
	_blocked.clear()
	_prop_sprites.clear()
	for entry: Dictionary in data.get("overlays", []):
		var overlay := Sprite2D.new()
		overlay.texture = PlaceholderArt.overlay_texture(entry["overlay"], int(entry["variant"]))
		overlay.centered = false
		overlay.position = Vector2(_cell(entry["cell"]) * tile)
		props.add_child(overlay)
	for entry: Dictionary in data.get("props", []):
		var sprite := Sprite2D.new()
		var state: String = entry.get("state", "intact")
		var original := PlaceholderArt.prop_texture(entry["prop"], state)
		sprite.texture = _prop_texture(entry, state)
		var cell := _cell(entry["cell"])
		var cells := Vector2i((Vector2(original.get_size()) / Vector2(tile)).round())
		sprite.position = center(_cell(data["anchors"][entry["anchor"]])) if entry.has("anchor") \
			else Vector2(cell * tile) + Vector2(cells * tile) / 2.0
		sprite.name = entry["prop"]
		if entry.has("pickup"):
			sprite.z_index = -1
		if entry.has("at"):
			sprite.position = Vector2(_cell(entry["at"]))
			sprite.offset.y = -sprite.texture.get_height() / 2.0
		elif not entry.get("walk", false):
			sprite.offset.y = minf(0.0, (original.get_height() - sprite.texture.get_height()) / 2.0)
		props.add_child(sprite, true)
		if not entry.get("walk", false) and not entry.has("pickup"):
			SceneLighting.prop_shadow(sprite)
		_prop_sprites.append([sprite, entry])
		if not entry.get("walk", false) and not entry.has("at"):
			for dy in range(cells.y):
				for dx in range(cells.x):
					_blocked[cell + Vector2i(dx, dy)] = true

	for entry: Dictionary in data.get("decor", []):
		var texture := _mmo_texture(entry.get("asset_mmo", ""))
		if texture == null and terrain != null and entry.has("art_v3"):
			texture = TERRAIN.texture_for(entry["art_v3"])
		if texture == null and entry.has("asset"):
			texture = module_texture("structures", entry["asset"])
		if texture == null:
			continue
		var piece := Sprite2D.new()
		piece.texture = texture
		piece.position = Vector2(_cell(entry["at"])) if entry.has("at") else center(_cell(entry["cell"]))
		piece.flip_h = entry.get("flip", false)
		piece.z_index = -1 if entry.get("layer") == "floor" else 0
		piece.offset.y = -texture.get_height() / 2.0 if entry.get("floor_contact", true) else 0.0
		props.add_child(piece)


func _place_environment(spec: Dictionary) -> void:
	if terrain == null or spec.is_empty():
		return
	var lighting := Node2D.new()
	lighting.name = "EnvironmentLight"
	terrain.add_child(lighting)
	var ambient := CanvasModulate.new()
	ambient.color = SceneLighting.ambient(Color(String(spec["ambient"])), data["kit"], 1.0)
	lighting.add_child(ambient)
	for footprint: PackedVector2Array in _solid_landforms:
		var caster := LightOccluder2D.new()
		caster.sdf_collision = false
		caster.occluder = OccluderPolygon2D.new()
		caster.occluder.polygon = footprint
		lighting.add_child(caster)
	for structure: Dictionary in spec["structures"]:
		var texture := TERRAIN.texture_for(structure["art"])
		if texture == null:
			continue
		var sprite := Sprite2D.new()
		sprite.name = structure["name"]
		sprite.texture = texture
		sprite.texture_filter = CanvasItem.TEXTURE_FILTER_NEAREST
		sprite.position = Vector2(_cell(structure["at"]))
		sprite.z_index = -1 if structure.get("behind", false) else 0
		sprite.scale = Vector2.ONE * float(structure["width"]) / texture.get_width()
		sprite.offset.y = -texture.get_height() * 0.5
		props.add_child(sprite)
		if structure.has("footprint"):
			var box: Array = structure["footprint"]
			var footprint := Rect2(box[0], box[1], box[2], box[3])
			_collision.append(footprint)
			lighting.add_child(SceneLighting.occluder(footprint))
	for point: Dictionary in spec["lights"]:
		var light := PointLight2D.new()
		SceneLighting.configure_point(light, Vector2(_cell(point["at"])), point["diameter"], true)
		light.color = SceneLighting.source_colour(point["kind"])
		light.energy = point["energy"]
		lighting.add_child(light)


func _place_landmarks() -> void:
	for patrol: Tween in _patrols:
		patrol.kill()
	_patrols.clear()
	for child: Node in _landmarks.get_children():
		child.free()
	_flames.clear()
	for row: Dictionary in data.get("npcs", []):
		var id: String = row.get("skin", row["id"].trim_prefix("canto1:"))
		var path := NPC_ART + id + ".tres"
		var frames := load(path) as SpriteFrames if ResourceLoader.exists(path, "SpriteFrames") else null
		var authored := frames != null
		var idle := &"idle"
		if not authored:
			var still := _mmo_texture(id)
			if still == null:
				continue
			idle = &"default"
			frames = SpriteFrames.new()
			frames.set_animation_speed(idle, 2.0)
			frames.add_frame(idle, still, 6.0)
			var gesture := _mmo_texture(id + "_idle")
			if gesture != null:
				frames.add_frame(idle, gesture, 1.0)
		var npc := AnimatedSprite2D.new()
		npc.name = id
		npc.sprite_frames = frames
		npc.position = _npc_position(row)
		var texture := frames.get_frame_texture(idle, 0)
		# The registered canvas has two art pixels per world pixel, including shorter bodies.
		var extent := CharacterArt.silhouette_extent(texture) * 0.5 if authored else CharacterArt.map_extent()
		CharacterArt.place_sprite(npc, texture, extent, 0)
		if row.has("service"):
			var title := Label.new()
			var key := "ui.shared.npc." + id
			title.text = key
			title.position = Vector2(-55, -50)
			title.size.x = 110
			title.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
			title.add_theme_font_override("font", preload("res://assets/fonts/body_12.tres"))
			title.add_theme_font_size_override("font_size", 9)
			title.add_theme_color_override("font_outline_color", Color("#121212"))
			title.add_theme_constant_override("outline_size", 3)
			title.scale = Vector2.ONE / npc.scale.x
			npc.add_child(title)
		_landmarks.add_child(npc)
		npc.play(idle)
		if authored and not row.get("patrol", []).is_empty():
			_patrol(npc, row["patrol"], row.get("patrol_delay", 0.0))
	for row: Dictionary in data.get("flames", []):
		var frames: SpriteFrames
		if row.has("animation"):
			frames = load(row["animation"]) as SpriteFrames
		else:
			frames = SpriteFrames.new()
			frames.set_animation_speed(&"default", 4.0)
			for i in range(3):
				var art := _mmo_texture("flame_%d" % (i + 1))
				if art != null:
					frames.add_frame(&"default", art)
			if frames.get_frame_count(&"default") != 3:
				continue
		if frames == null or not frames.has_animation(&"default"):
			continue
		var flame := AnimatedSprite2D.new()
		flame.sprite_frames = frames
		flame.position = Vector2(_cell(row["at"]))
		flame.scale = Vector2.ONE * float(row.get("scale", 1.0))
		flame.z_index = 1
		flame.texture_filter = CanvasItem.TEXTURE_FILTER_NEAREST
		flame.set_meta("flag", row["flag"])
		if row.has("glow"):
			var glow := PointLight2D.new()
			SceneLighting.configure_point(glow, Vector2.ZERO, row["glow"], false)
			glow.color = SceneLighting.source_colour("crystal")
			glow.energy = 0.75
			flame.add_child(glow)
		_landmarks.add_child(flame)
		_flames.append(flame)
		flame.hide()
	apply_flags({})


static func _cell(value: Array) -> Vector2i:
	return Vector2i(int(value[0]), int(value[1]))
