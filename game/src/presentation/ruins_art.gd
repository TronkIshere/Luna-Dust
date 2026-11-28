class_name RuinsArt
extends RefCounted
## Authored environment views. The server still supplies topology and encounters.

const PATH := "res://assets/art/environment/ruins/"
const TIDECAVE_ART := "res://assets/art/phase65/environment/"
const FLOOR_CASTERS := preload("res://assets/art/phase65/environment/stage_floor_casters.tres")
const HALL_BACKDROP := preload("res://scenes/ruins_hall_combat.tscn")
const TILES := preload("res://assets/art/environment/ruins/ruins-tiles.png")
const ROOM_SIZE := Vector2(288, 176)
const MAP_LAYERS := ["background", "flagstones", "foreground"]
const COMBAT_LAYERS := ["far_wall", "mid_props", "floor_strip", "foreground_frame"]
const TIDECAVE_STAGES := ["tidecaves_tunnel", "tidecaves_pool", "tidecaves_grotto"]
const TIDECAVE_BOSS_STAGES := ["boss_tide_matriarch", "boss_tidewarden_grotto"]
const BOSS_MAP_CUES := {
	"boss_ossuary_well": [Vector2(148, 84), Color("#a077bb")],
	"boss_moonwatch": [Vector2(144, 78), Color("#97c3d4")],
	"boss_tide_matriarch": [Vector2(164, 72), Color("#77c8bc")],
	"boss_tidewarden_grotto": [Vector2(150, 102), Color("#8ba9cf")],
}
const TIDECAVE_BOSS_GEOMETRY := {
	"floor": Rect2(12, 86, 264, 30), "blocks": [],
	"doors": {"west": Vector2(22, 99), "east": Vector2(266, 99)}, "spawn": Vector2(144, 101),
}
const ARENA_BY_TEMPLATE := {
	"hall": "ruins_hall",
	"cloister": "ruins_corridor", "collapsed_corridor": "ruins_corridor", "ruins_corridor": "ruins_corridor",
	"marker_shrine": "ruins_shrine", "ruins_shrine": "ruins_shrine",
	"ossuary": "boss_ossuary_well", "ossuary_well": "boss_ossuary_well",
	"moonwatch_temple": "boss_moonwatch", "prologue_ruin": "prologue_ruin",
	"boss_ossuary_well": "boss_ossuary_well", "boss_moonwatch": "boss_moonwatch",
	"boss_tide_matriarch": "boss_tide_matriarch", "boss_tidewarden_grotto": "boss_tidewarden_grotto",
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
	var id: String = "prologue_ruin" if template == "gate" else ARENA_BY_TEMPLATE.get(template.trim_prefix("canto1:"), "")
	var geometry := room_geometry(id)
	if geometry.is_empty() or exits.size() != geometry["doors"].size():
		return ""
	for exit: String in exits:
		if not geometry["doors"].has(exit):
			return ""
	return id


static func room_geometry(id: String) -> Dictionary:
	return TIDECAVE_BOSS_GEOMETRY if id in TIDECAVE_BOSS_STAGES else MAP_GEOMETRY.get(id, {})


static func combat_id(template: String, fighters: Array) -> String:
	for fighter: Dictionary in fighters:
		if fighter.get("side") != "enemy":
			continue
		var id := PlaceholderArt.enemy_id(str(fighter.get("type_id", fighter.get("id", ""))))
		match id:
			"canto1:root_mother": return "boss_ossuary_well"
			"canto1:moonwatch_beast": return "boss_moonwatch"
			"canto1:tide_eye_matriarch": return "boss_tide_matriarch"
			"canto1:tidewarden": return "boss_tidewarden_grotto"
	var name := template.trim_prefix("canto1:")
	if name in TIDECAVE_STAGES:
		return name
	return ARENA_BY_TEMPLATE.get(name, "")


static func make_combat_stage(id: String) -> Node2D:
	if id in TIDECAVE_STAGES:
		var scene := load(TIDECAVE_ART + id + "/combat/stage.tscn") as PackedScene
		return scene.instantiate()
	var stage := HALL_BACKDROP.instantiate() as Node2D if id == "ruins_hall" else make_layers(id, true)
	var props := stage.get_node("MidProps" if id == "ruins_hall" else "mid_props")
	for footprint: Rect2 in FLOOR_CASTERS.get_meta("stages").get(id, []):
		props.add_child(SceneLighting.occluder(footprint))
	return stage


static func make_layers(id: String, combat: bool) -> Node2D:
	var room := Node2D.new()
	room.name = id
	room.texture_filter = CanvasItem.TEXTURE_FILTER_NEAREST
	room.z_index = -1 if combat else 0
	var mode := "combat" if combat else "map"
	var directory := TIDECAVE_ART if id in TIDECAVE_BOSS_STAGES else PATH
	for layer: String in (COMBAT_LAYERS if combat else MAP_LAYERS):
		var image := Sprite2D.new()
		image.name = layer
		image.centered = false
		image.texture = load(directory + "%s/%s/%s.png" % [id, mode, layer])
		if layer.begins_with("foreground"):
			image.z_index = 3 if combat else 1
		room.add_child(image)
	if not combat:
		var background := room.get_child(0) as Sprite2D
		room.scale = ROOM_SIZE / background.texture.get_size()
		if BOSS_MAP_CUES.has(id):
			var card: Array = BOSS_MAP_CUES[id]
			var point := PointLight2D.new()
			point.name = "BossRoomCue"
			var at: Vector2 = card[0]
			SceneLighting.configure_point(point, at / room.scale, 122.0 / room.scale.x, false)
			point.color = card[1]
			point.energy = 0.48
			room.add_child(point)
	return room


static func tile_set(tile_size: int) -> TileSet:
	var source := TileSetAtlasSource.new()
	var pixels := TILES.get_image()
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
