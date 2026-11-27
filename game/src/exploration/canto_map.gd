class_name CantoMap
extends Node2D
## A Canto I zone from the pack map data (#106): kit tiles, props, damage overlays and named anchors (Marker2D under
## $Anchors), plus walk, area and exit queries in world positions. One tile is PlaceholderArt.tile_size(kit) (D-52).
## Everything keeps the default material so the runtime Light2D reaches it; no light is drawn here (D-53).

const PACK := "cantos/canto_01/"
const RISING_DUST := preload("res://src/exploration/rising_dust.gd")
const ART := "res://assets/art/environment/canto_world/"

## The map file to build on ready (for example "z4_poor_quarter"); empty = call build() yourself.
@export var zone := ""

var data := {}
var tile := Vector2i.ZERO
var tiles := TileMapLayer.new()
var backdrop := Sprite2D.new()
var props := Node2D.new()
var anchors := Node2D.new()
var _walkable: Array = []
var _blocked := {}
var _fissure: Node2D
var _hearth: Sprite2D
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
	for child: Node in [backdrop, tiles, props, anchors]:
		if child.get_parent() == null:
			add_child(child)
	backdrop.name = "Backdrop"
	backdrop.centered = false
	backdrop.texture_filter = CanvasItem.TEXTURE_FILTER_NEAREST
	backdrop.texture = null
	var art: String = data.get("art", "")
	if not art.is_empty() and ResourceLoader.exists(ART + art, "Texture2D"):
		backdrop.texture = load(ART + art)
	tiles.name = "Tiles"
	props.name = "Props"
	anchors.name = "Anchors"
	tiles.tile_set = PlaceholderArt.kit_tiles(map["kit"])
	_paint(legend["tiles"])
	_place_props()
	for child: Node in anchors.get_children():
		child.free()
	for name: String in map["anchors"]:
		var marker := Marker2D.new()
		marker.name = name
		marker.position = center(_cell(map["anchors"][name]))
		anchors.add_child(marker)
	_fissure = null
	_hearth = null
	if data["zone"] == "Z0" and backdrop.texture != null:
		_fissure = RISING_DUST.new()
		_fissure.position = anchor_position("sea_edge") + Vector2(-15, 55)
		anchors.add_child(_fissure)
	if data["zone"] == "Z5" and backdrop.texture != null:
		_hearth = Sprite2D.new()
		_hearth.texture = preload("res://assets/art/environment/light/dust_glow.png")
		_hearth.scale = Vector2.ONE * 0.25
		_hearth.position = anchor_position("fireplace") + Vector2(0, -77)
		_hearth.hide()
		anchors.add_child(_hearth)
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
	if is_instance_valid(_hearth):
		_hearth.visible = flags.has("FLAG_FIRE_LIT")
	for pair: Array in _prop_sprites:
		var state: String = pair[1].get("state", "intact")
		for flag: String in pair[1].get("on_flag", {}):
			if flags.has(flag):
				state = pair[1]["on_flag"][flag]
		(pair[0] as Sprite2D).texture = PlaceholderArt.prop_texture(pair[1]["prop"], state)


func _paint(legend: Dictionary) -> void:
	tiles.clear()
	var kit: String = data["kit"]
	var rows: Array = data["rows"]
	for y in range(rows.size()):
		for x in range(rows[y].length()):
			var name: String = legend[(rows[y] as String)[x]]
			if backdrop.texture != null and name != "door":
				continue
			if name == "floor":
				name = "floor_%d" % ((x * 7 + y * 3) % 4)
			elif name == "wall":
				var below := (rows[y + 1] as String)[x] if y + 1 < rows.size() else "#"
				name = "wall_face_%d" % (x % 3) if below in _walkable else "wall_top"
			tiles.set_cell(Vector2i(x, y), 0, PlaceholderArt.kit_cell(kit, "%s_%s" % [kit, name]))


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
		sprite.texture = PlaceholderArt.prop_texture(entry["prop"], entry.get("state", "intact"))
		var cell := _cell(entry["cell"])
		# footprint in whole tiles; the sheet's outline pixels round away
		var cells := Vector2i(roundi(sprite.texture.get_width() / float(tile.x)), roundi(sprite.texture.get_height() / float(tile.y)))
		sprite.position = Vector2(cell * tile) + Vector2(cells * tile) / 2.0
		# Keep the furniture footprint even where the painted plate supplies its art.
		sprite.visible = backdrop.texture == null or entry.get("show_over_art", false)
		props.add_child(sprite)
		_prop_sprites.append([sprite, entry])
		if not entry.get("walk", false):
			for dy in range(cells.y):
				for dx in range(cells.x):
					_blocked[cell + Vector2i(dx, dy)] = true


static func _cell(value: Array) -> Vector2i:
	return Vector2i(int(value[0]), int(value[1]))
