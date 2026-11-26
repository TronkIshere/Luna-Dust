class_name RuinsArt
extends RefCounted
## Authored environment views. The server still supplies topology and encounters.

const PATH := "res://assets/art/environment/ruins/"
const TILES := preload("res://assets/art/environment/ruins/ruins-tiles.png")
const ROOM_SIZE := Vector2(288, 176)
const MAP_LAYERS := ["background", "flagstones", "foreground"]
const COMBAT_LAYERS := ["far_wall", "mid_props", "floor_strip", "foreground_frame"]
const ARENA_BY_TEMPLATE := {
	"hall": "ruins_hall",
	"cloister": "ruins_corridor", "collapsed_corridor": "ruins_corridor", "ruins_corridor": "ruins_corridor",
	"marker_shrine": "ruins_shrine", "ruins_shrine": "ruins_shrine",
	"ossuary": "boss_ossuary_well", "ossuary_well": "boss_ossuary_well",
	"moonwatch_temple": "boss_moonwatch", "prologue_ruin": "prologue_ruin",
}
const MAP_GEOMETRY := {
	"ruins_corridor": {
		"floor": Rect2(12, 70, 264, 98), "blocks": [Rect2(179, 70, 82, 24)],
		"doors": {"west": Vector2(22, 100), "east": Vector2(266, 100)}, "spawn": Vector2(128, 116),
	},
	"ruins_shrine": {
		"floor": Rect2(13, 62, 263, 106),
		"blocks": [Rect2(85, 62, 20, 22), Rect2(127, 62, 34, 17), Rect2(180, 62, 20, 23),
			Rect2(248, 62, 10, 21), Rect2(248, 107, 10, 61)],
		"doors": {"west": Vector2(22, 93), "east": Vector2(269, 93)}, "spawn": Vector2(140, 118),
	},
	"boss_ossuary_well": {
		"floor": Rect2(12, 56, 264, 112), "blocks": [Rect2(121, 57, 47, 66)],
		"doors": {"west": Vector2(22, 94), "east": Vector2(266, 94)}, "spawn": Vector2(144, 143),
	},
	"boss_moonwatch": {
		"floor": Rect2(12, 85, 264, 83), "blocks": [Rect2(119, 85, 51, 10)],
		"doors": {"west": Vector2(22, 103), "east": Vector2(266, 103)}, "spawn": Vector2(144, 123),
	},
	"prologue_ruin": {
		"floor": Rect2(13, 65, 262, 108), "blocks": [Rect2(13, 150, 112, 23), Rect2(159, 150, 116, 23)],
		"doors": {"south": Vector2(143, 161)}, "spawn": Vector2(143, 114),
	},
}


static func map_id(template: String, exits: Array) -> String:
	var token := template.trim_prefix("canto1:")
	var id: String = "prologue_ruin" if token == "gate" else ARENA_BY_TEMPLATE.get(token, token)
	var layout := geometry(id)
	if layout.is_empty() or exits.size() != layout["doors"].size():
		return ""
	for exit: String in exits:
		if not layout["doors"].has(exit):
			return ""
	return id


static func combat_id(template: String, fighters: Array) -> String:
	for fighter: Dictionary in fighters:
		if fighter.get("side") != "enemy":
			continue
		var id: String = fighter.get("id", "")
		match id.trim_prefix("foe_").trim_prefix("canto1:"):
			"root_mother": return "boss_ossuary_well"
			"moonwatch_beast": return "boss_moonwatch"
			"tide_eye_matriarch":
				if PhaseArt.table("stages").has("boss_tide_matriarch"):
					return "boss_tide_matriarch"
			"tidewarden":
				if PhaseArt.table("stages").has("boss_tidewarden_grotto"):
					return "boss_tidewarden_grotto"
	var token := template.trim_prefix("canto1:")
	return ARENA_BY_TEMPLATE.get(token, token if PhaseArt.table("stages").has(token) else "")


static func geometry(id: String) -> Dictionary:
	if MAP_GEOMETRY.has(id):
		return MAP_GEOMETRY[id]
	var row: Dictionary = PhaseArt.table("maps").get(id, {})
	if row.is_empty():
		return {}
	var floor_rect: Array = row["floor"]
	var layout := {"floor": Rect2(floor_rect[0], floor_rect[1], floor_rect[2], floor_rect[3]),
		"spawn": Vector2(row["spawn"][0], row["spawn"][1]), "doors": {}, "blocks": []}
	for exit: String in row["doors"]:
		var at: Array = row["doors"][exit]
		layout["doors"][exit] = Vector2(at[0], at[1])
	for block: Array in row["blocks"]:
		layout["blocks"].append(Rect2(block[0], block[1], block[2], block[3]))
	return layout


static func make_layers(id: String, combat: bool) -> Node2D:
	var room := Node2D.new()
	room.name = id
	room.texture_filter = CanvasItem.TEXTURE_FILTER_NEAREST
	room.z_index = -1 if combat else 0
	for layer: String in (COMBAT_LAYERS if combat else MAP_LAYERS):
		var image := Sprite2D.new()
		image.name = layer
		image.centered = false
		if combat:
			image.texture = combat_layer(id, layer)
		else:
			var directory := PhaseArt.PATH + "environment/" if PhaseArt.table("maps").has(id) else PATH
			image.texture = load(directory + "%s/map/%s.png" % [id, layer])
		if layer.begins_with("foreground"):
			image.z_index = 3 if combat else 1
		room.add_child(image)
	if not combat:
		var background := room.get_child(0) as Sprite2D
		room.scale = ROOM_SIZE / background.texture.get_size()
	return room


static func combat_layer(id: String, layer: String) -> Texture2D:
	if id == "ruins_hall":
		return load("res://assets/art/environment/ruins_hall/combat/%s.png" % layer) as Texture2D
	var directory := PhaseArt.PATH + "environment/" if PhaseArt.table("stages").has(id) else PATH
	return load(directory + "%s/combat/%s.png" % [id, layer]) as Texture2D


static func tile_set(tile_size: int, texture: Texture2D = TILES) -> TileSet:
	var source := TileSetAtlasSource.new()
	var pixels := texture.get_image()
	pixels.resize(10 * tile_size, 2 * tile_size, Image.INTERPOLATE_NEAREST)
	source.texture = ImageTexture.create_from_image(pixels)
	source.texture_region_size = Vector2i(tile_size, tile_size)
	for index in range(20):
		source.create_tile(tile_coords(index))
	var result := TileSet.new()
	result.tile_size = Vector2i(tile_size, tile_size)
	result.add_source(source, 0)
	return result


static func tile_coords(index: int) -> Vector2i:
	return Vector2i(index % 10, floori(index / 10.0))


static func door_transform(direction: String) -> int:
	match direction:
		"south": return TileSetAtlasSource.TRANSFORM_FLIP_H | TileSetAtlasSource.TRANSFORM_FLIP_V
		"east": return TileSetAtlasSource.TRANSFORM_TRANSPOSE | TileSetAtlasSource.TRANSFORM_FLIP_H
		"west": return TileSetAtlasSource.TRANSFORM_TRANSPOSE | TileSetAtlasSource.TRANSFORM_FLIP_V
	return 0
