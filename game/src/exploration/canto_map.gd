class_name CantoMap
extends Node2D
## A Canto I zone from the pack map data (#106): kit tiles, props, damage overlays and named anchors (Marker2D under
## $Anchors), plus walk, area and exit queries in world positions. One tile is PlaceholderArt.tile_size(kit) (D-52).
## Everything keeps the default material so the runtime Light2D reaches it; no light is drawn here (D-53).

const PACK := "cantos/canto_01/"
const NPC_ANCHORS := {
	"dust_merchant": "merchant", "sister_ines": "ines", "old_woman": "old_woman", "child": "child",
	"marta": "marta", "odo": "odo", "corwin": "corwin", "pell": "pell",
}

## The map file to build on ready (for example "z4_poor_quarter"); empty = call build() yourself.
@export var zone := ""

var data := {}
var tile := Vector2i.ZERO
var tiles := TileMapLayer.new()
var props := Node2D.new()
var anchors := Node2D.new()
var people := Node2D.new()
var _walkable: Array = []
var _blocked := {}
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
	for child: Node in [tiles, props, anchors, people]:
		if child.get_parent() == null:
			add_child(child)
	tiles.name = "Tiles"
	props.name = "Props"
	anchors.name = "Anchors"
	people.name = "PeopleArt"
	people.z_index = 1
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
	_place_people()
	return OK


func _place_people() -> void:
	for child in people.get_children():
		child.free()
	for anchor: Marker2D in anchors.get_children():
		var token := str(anchor.name)
		var portrait: Texture2D
		if NPC_ANCHORS.has(token):
			var role: String = NPC_ANCHORS[token]
			var movement := PhaseArt.frames(role, "town", false)
			portrait = movement.get_frame_texture(&"idle", 0) if movement != null else PhaseArt.texture("npcs", role)
		elif token in ["julian", "alice"]:
			var frames := PhaseArt.frames(token, "party", false)
			if frames != null:
				portrait = frames.get_frame_texture(&"idle", 0)
		if portrait == null:
			continue
		var sprite := Sprite2D.new()
		sprite.name = token
		sprite.texture = portrait
		sprite.texture_filter = CanvasItem.TEXTURE_FILTER_NEAREST
		sprite.position = anchor.position
		CharacterArt.place_sprite(sprite, portrait, CharacterArt.map_extent(), 0.0)
		people.add_child(sprite)


## The map's size in world pixels (the walkable town area for #307).
func world_size() -> Vector2:
	return Vector2(data["size"][0] * tile.x, data["size"][1] * tile.y)


func cell_at(at: Vector2) -> Vector2i:
	return Vector2i(floori(at.x / tile.x), floori(at.y / tile.y))


func center(cell: Vector2i) -> Vector2:
	return Vector2(cell * tile) + Vector2(tile) / 2.0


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
	for pair: Array in _prop_sprites:
		var state: String = pair[1].get("state", "intact")
		for flag: String in pair[1].get("on_flag", {}):
			if flags.has(flag):
				state = pair[1]["on_flag"][flag]
		var prop: Sprite2D = pair[0]
		prop.texture = PlaceholderArt.prop_texture(pair[1]["prop"], state)
		var flame := prop.get_node_or_null("DustFire") as PointLight2D
		if flame != null:
			flame.enabled = flags.has("FLAG_FIRE_LIT")


func _paint(legend: Dictionary) -> void:
	tiles.clear()
	var kit: String = data["kit"]
	var rows: Array = data["rows"]
	for y in range(rows.size()):
		for x in range(rows[y].length()):
			var name: String = legend[(rows[y] as String)[x]]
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
		props.add_child(sprite)
		_prop_sprites.append([sprite, entry])
		if entry["prop"] == "fireplace":
			var flame := SceneLighting.point_light(Color("#8FC7C4"), 0.48)
			flame.name = "DustFire"
			flame.position = Vector2(0, 8)
			flame.texture_scale = 2.0
			flame.enabled = false
			flame.shadow_enabled = true
			flame.shadow_color = SceneLighting.SHADOW_COLOUR
			sprite.add_child(flame)
		if not entry.get("walk", false):
			if entry["prop"] != "fireplace":
				var footprint := Vector2(cells * tile) * Vector2(0.72, 0.44)
				sprite.add_child(SceneLighting.occluder(Rect2(-footprint * 0.5, footprint)))
			for dy in range(cells.y):
				for dx in range(cells.x):
					_blocked[cell + Vector2i(dx, dy)] = true


static func _cell(value: Array) -> Vector2i:
	return Vector2i(int(value[0]), int(value[1]))
