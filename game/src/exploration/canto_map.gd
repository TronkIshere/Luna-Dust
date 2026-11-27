class_name CantoMap
extends Node2D
## A Canto I zone from the pack map data (#106): kit tiles, props, damage overlays and named anchors (Marker2D under
## $Anchors), plus walk, area and exit queries in world positions. One tile is PlaceholderArt.tile_size(kit) (D-52).
## Everything keeps the default material so the runtime Light2D reaches it; no light is drawn here (D-53).

const TERRAIN := preload("res://src/exploration/canto_terrain.gd")
const PACK := "cantos/canto_01/"
const RISING_DUST := preload("res://src/exploration/rising_dust.gd")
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
var _walkable: Array = []
var _ground_source := -1
var _water_source := -1
var _wall_source := -1
var _trail_source := -1
var _blocked := {}
var _fissure: Node2D
var _prop_sprites: Array = []  # [Sprite2D, prop entry]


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
	for child: Node in [tiles, props, anchors]:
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
	if not profile.is_empty():
		var construction := TERRAIN.new()
		if construction.build(Vector2(size * tile), profile):
			terrain = construction
			terrain.name = "Terrain"
			terrain.z_index = -1
			add_child(terrain)
		else:
			construction.free()
	tiles.visible = terrain == null
	y_sort_enabled = terrain != null
	props.y_sort_enabled = y_sort_enabled
	_place_props()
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
	var door := _cell(data["exits"][entry]["cell"])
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


func walkable_cell(cell: Vector2i) -> bool:
	var rows: Array = data["rows"]
	if cell.y < 0 or cell.y >= rows.size() or cell.x < 0 or cell.x >= (rows[cell.y] as String).length():
		return false
	return (rows[cell.y] as String)[cell.x] in _walkable and not _blocked.has(cell)


func can_walk(at: Vector2) -> bool:
	return walkable_cell(cell_at(at))


## The named areas (trigger regions such as "court" or "hunt_boundary") that contain this position.
func areas_at(at: Vector2) -> Array:
	var cell := cell_at(at)
	return data.get("areas", {}).keys().filter(func(name: String) -> bool:
		var r: Array = data["areas"][name]
		return Rect2i(r[0], r[1], r[2], r[3]).has_point(cell))


## The exit whose door cell holds this position, or "".
func exit_at(at: Vector2) -> String:
	for name: String in data["exits"]:
		if _cell(data["exits"][name]["cell"]) == cell_at(at):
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
		(pair[0] as Sprite2D).texture = _prop_texture(pair[1], state)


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


func _prop_texture(entry: Dictionary, state: String) -> Texture2D:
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
		if not entry.get("walk", false):
			sprite.offset.y = minf(0.0, (original.get_height() - sprite.texture.get_height()) / 2.0)
		props.add_child(sprite, true)
		_prop_sprites.append([sprite, entry])
		if not entry.get("walk", false):
			for dy in range(cells.y):
				for dx in range(cells.x):
					_blocked[cell + Vector2i(dx, dy)] = true

	for entry: Dictionary in data.get("decor", []):
		var texture := TERRAIN.texture_for(entry.get("art_v3", "")) if terrain != null and entry.has("art_v3") else null
		if texture == null:
			texture = module_texture("structures", entry["asset"])
		if texture == null:
			continue
		var piece := Sprite2D.new()
		piece.texture = texture
		piece.position = center(_cell(entry["cell"]))
		piece.offset.y = -texture.get_height() / 2.0 if entry.get("floor_contact", true) else 0.0
		props.add_child(piece)


static func _cell(value: Array) -> Vector2i:
	return Vector2i(int(value[0]), int(value[1]))
