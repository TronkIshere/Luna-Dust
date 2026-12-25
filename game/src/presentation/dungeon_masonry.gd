extends Node2D
## Layered stonework for both authored and generated grid rooms. Decorations are
## planned once on entry, including the original server sockets and flood mask.
const Courses := preload("res://src/presentation/dungeon_courses.gd")
const TidePools := preload("res://src/presentation/riptide_pools.gd")
const BASE := "res://assets/art/environment/"
const KIT := BASE + "descent_gate/"
const OSSUARY := preload(KIT + "ossuary.png")
const MOON := preload(KIT + "sanctum.png")
const TIDE := preload(KIT + "tide.png")
const GROTTO := preload(KIT + "grotto.png")
const TILES := preload(KIT + "moonwatch.png")
const EDGES := preload(KIT + "edges.png")
const BRIAR := preload(KIT + "briar.png")
const OCULUS := preload(KIT + "oculus.png")
const BROOD := preload(KIT + "brood.png")
const IRONREEF := preload(KIT + "ironreef.png")
const RELIEF := preload("res://src/presentation/dungeon_relief.gdshader")
const REMNANTS := preload(KIT + "remnants.png")
const TIDE_LIGHT := preload("res://src/presentation/dungeon_tide.gdshader")
const VOID := preload(BASE + "materials/interior_void.png")
const COPING := preload(BASE + "canto_modules/terrain/stone_wall.png")
const BRICKS := preload(BASE + "generated/ruins_wall.png")
const REEF_BRICKS := preload(BASE + "generated/tidecaves_wall.png")
const EAST_WELL := preload(KIT + "eastwell.png")
const SOUTH_WELL := preload(KIT + "stairwell.png")
const LAMP := preload(BASE + "props/hanging_lamp.png")
const STEP := Courses.UNIT
const POOLS := [Rect2(13, 409, 360, 81), Rect2(396, 408, 359, 79)]
# Only sample the entrance between the two jambs in each painting.
const CRYPT_PORTAL := Rect2(298, 0, 178, 225)
const TEMPLE_PORTAL := Rect2(296, 0, 176, 211)
const REEF_PORTAL := Rect2(292, 0, 184, 220)
const MINE_PORTAL := Rect2(295, 0, 178, 203)
const DARK := Color(0.035, 0.045, 0.045, 0.4)
const REMNANT_TYPES := {"fallen_column": 1, "root_bed": 4, "carved_rock": 5,
	"table_broken": 6, "fallen_altar": 7}

var _rows: Array
var _width: int
var _rock: Texture2D
var _stone: Texture2D
var _portal: Rect2
var _seed: int
var _coast: bool
var _sockets := {}
var _courses: Courses
var _occupied: Array[Vector2] = []
var _islands: Array[Sprite2D] = []
var _reflection := ShaderMaterial.new()
var _pools: TidePools


func _ready() -> void:
	_reflection.shader = TIDE_LIGHT
	GameSettings.bus.changed.connect(_on_setting)


func _on_setting(key: String, value: Variant) -> void:
	if key == "flicker_reduction":
		material = _reflection if _coast and not value else null
		if _pools != null:
			_pools.set_still(value)


func build(template: String, rows: Array, doors: Dictionary) -> void:
	_pools = null
	for child in get_children():
		remove_child(child)
		child.queue_free()
	_rows = rows
	_width = rows[0].length()
	_seed = template.hash() ^ hash(rows)
	_coast = SceneLighting.region(template) == "tidecaves"
	_on_setting("flicker_reduction", GameSettings.value("flicker_reduction"))
	_rock = BRIAR
	_stone = OSSUARY
	_portal = CRYPT_PORTAL
	if _coast:
		var mine := template.contains("grotto")
		_rock = IRONREEF if mine else BROOD
		_stone = GROTTO if mine else TIDE
		_portal = MINE_PORTAL if mine else REEF_PORTAL
	elif template.contains("moonwatch"):
		_rock = OCULUS
		_stone = MOON
		_portal = TEMPLE_PORTAL
	_courses = Courses.new(rows, doors, _stone == MOON)
	_raise_walls()
	_sockets.clear()
	_occupied.clear()
	_islands.clear()
	for at in _courses.plinths:
		_plinth(at)
	for direction: String in doors:
		var cell: Array = doors[direction]
		var p := Vector2i(cell[0], cell[1])
		_sockets[p] = direction
		var landing: Vector2i = _courses.landings.get(direction, p)
		_lamp(Vector2(landing * STEP) + Vector2(8, 8), direction)
	for patch in _courses.shoals:
		for x in range(patch.position.x + 8, patch.end.x, STEP):
			_occupied.append(Vector2(x, patch.position.y + 8))
	_occupied.append_array(_courses.plinths)
	if _courses.inlay.has_area():
		_light(_courses.inlay.get_center(), "moon", 136, 0.36)
	elif _coast:
		_light(_courses.focus, "crystal", 140, 0.75)
	else:
		_light(_courses.focus, "lamp", 156, 0.28)
	texture_filter = TEXTURE_FILTER_NEAREST
	texture_repeat = TEXTURE_REPEAT_ENABLED
	queue_redraw()


func fill_shallows(room: Dictionary, veins: Array) -> void:
	if _pools != null:
		return
	_pools = TidePools.new()
	_pools.configure(room, veins, _seed, _stone, Vector2(_floor_offset(23) * 32))
	_pools.set_still(GameSettings.value("flicker_reduction"))
	add_child(_pools)
	move_child(_pools, 0) # Over the paving, beneath wall shadows and actors.
	queue_redraw()


func near_dressing(at: Vector2) -> bool:
	return _occupied.any(func(point: Vector2) -> bool: return point.distance_to(at) < 28)


func sort_islands(foot_y: float) -> void:
	# The masonry parent sits one layer below the party. Only the upper part
	# of a freestanding relic can obscure a character walking behind it.
	for prop in _islands:
		prop.z_index = 2 if prop.position.y > foot_y else 0


func fixture(asset: String) -> Texture2D:
	if asset not in REMNANT_TYPES:
		return null
	var id: int = REMNANT_TYPES[asset]
	if asset == "carved_rock" and not _coast:
		id = 2 if _stone == MOON else 1
	var texture := AtlasTexture.new()
	texture.atlas = REMNANTS
	texture.region = Rect2(id % 4 * 96, id / 4 * 84, 96, 84)
	texture.filter_clip = true
	return texture


func _lamp(centre: Vector2, side: String) -> void:
	var offset: Vector2 = {"north": Vector2(-17, -21), "west": Vector2(-11, -16),
		"east": Vector2(11, -16), "south": Vector2(18, 11)}[side]
	var lamp := Sprite2D.new()
	lamp.texture = LAMP
	lamp.hframes = 3
	lamp.position = centre + offset
	lamp.scale = Vector2.ONE * 0.42
	lamp.offset.y = -16
	add_child(lamp)
	_light(lamp.position - Vector2(0, 4), "lamp", 102, 0.85)


func _light(at: Vector2, kind: String, diameter: float, energy: float) -> void:
	var light := PointLight2D.new()
	SceneLighting.configure_point(light, at, diameter, false)
	light.color = SceneLighting.source_colour(kind)
	light.energy = energy
	add_child(light)


func _draw() -> void:
	if _rows.is_empty():
		return
	draw_texture_rect(VOID, Rect2(-480, -320, _width * STEP + 960, _rows.size() * STEP + 640),
		true, Color(0.35, 0.37, 0.4))
	_floor()
	if _pools == null:
		for patch in _courses.shoals:
			_pool(patch)
	for prop in _islands:
		var shadow := Rect2(prop.position - Vector2(21, 13), Vector2(43, 16))
		draw_texture_rect_region(REMNANTS, shadow.grow(2), prop.region_rect, Color(0.04, 0.05, 0.05, 0.18))
		draw_texture_rect_region(REMNANTS, shadow, prop.region_rect, DARK)


func _floor_offset(width: int) -> Vector2i:
	return Vector2i(posmod(_seed, width), posmod(_seed, 8))


func _floor() -> void:
	# Draw each run in world coordinates, wrapping only where the painting ends.
	var moon := _stone == MOON
	var image := TILES if moon else _stone
	var origin := Vector2i(0, 224 if moon else 256)
	var width := 24 if moon else 23
	var offset := _floor_offset(width)
	# Continue the same paving beneath the relief. Chips in the lip reveal
	# shaded stone, never a strip from another cell or an empty black corner.
	for y in range(-1, _rows.size() + 1):
		var x := -1
		while x <= _width:
			if _courses.sample(Vector2i(x, y)).g > 0.5:
				x += 1
				continue
			var start := x
			var u := posmod(x + offset.x, width)
			while x <= _width and x - start < width - u and _courses.sample(Vector2i(x, y)).g < 0.5:
				x += 1
			var uv := origin + Vector2i(u, posmod(y + offset.y, 8)) * 32
			var size := Vector2i(x - start, 1) * STEP
			draw_texture_rect_region(image, Rect2(Vector2i(start, y) * STEP, size), Rect2(uv, size * 2),
				Color(0.87, 0.89, 0.94) if moon else Color(0.91, 0.94, 0.95))
	if _courses.inlay.has_area():
		draw_texture_rect_region(MOON, _courses.inlay, Rect2(184, 236, 400, 240), Color(1, 1, 1, 0.88))


func _pool(patch: Rect2i) -> void:
	# Continuous water has one upper and one lower shore. Map each horizontal
	# slice to the wet run in that row, so coves can widen along the cliff.
	var north := _water_depth(patch, -STEP)
	var south := _water_depth(patch, STEP)
	var depth := north + south + 1
	var cell := patch.position / STEP
	var area := Rect2(patch).grow_individual(4, 3 if north == 0 else 0, 4, 3 if south == 0 else 0)
	if depth == 1:
		var variant := posmod(hash(cell) ^ _seed, 4)
		var single := patch.size.x == STEP
		var image := REMNANTS if single else EDGES
		var source: Rect2 = Rect2(variant * 96, 182, 96, 66) if single else POOLS[variant % 2]
		draw_texture_rect_region(image, area.grow(1), source, DARK)
		draw_texture_rect_region(image, area, source, Color(0.62, 0.79, 0.84))
		return
	# Both runs use the same two vertices at their joint, even at a bend.
	var top := _bank(patch, -STEP)
	var bottom := _bank(patch, STEP)
	var points := PackedVector2Array([Vector2(top.x, area.position.y), Vector2(top.y, area.position.y),
		Vector2(bottom.y, area.end.y), Vector2(bottom.x, area.end.y)])
	var atlas := Rect2(192 if depth >= 3 else 0, 182, 96, 66)
	var a := atlas.position.y + atlas.size.y * north / depth
	var b := atlas.position.y + atlas.size.y * (north + 1) / depth
	var uv := PackedVector2Array([Vector2(atlas.position.x, a), Vector2(atlas.end.x, a),
		Vector2(atlas.end.x, b), Vector2(atlas.position.x, b)])
	for i in uv.size():
		uv[i] /= REMNANTS.get_size()
	draw_colored_polygon(points, Color(0.69, 0.8, 0.83), uv, REMNANTS)


func _bank(run: Rect2i, step: int) -> Vector2:
	var edge := Vector2(run.position.x-4, run.end.x+4)
	var other := _next_run(run, step)
	if other.has_area():
		return (edge + Vector2(other.position.x-4, other.end.x+4)) * 0.5
	return edge


func _next_run(run: Rect2i, step: int) -> Rect2i:
	for other in _courses.shoals:
		if other.position.y == run.position.y + step and other.position.x < run.end.x and run.position.x < other.end.x:
			return other
	return Rect2i()


func _water_depth(run: Rect2i, step: int) -> int:
	var depth := 0
	var next := _next_run(run, step)
	while next.has_area():
		depth += 1
		next = _next_run(next, step)
	return depth


func _raise_walls() -> void:
	var plane := Sprite2D.new()
	plane.name = "Relief"
	plane.texture = ImageTexture.create_from_image(_courses.wall_grid)
	plane.centered = false
	plane.scale = Vector2.ONE * STEP
	plane.position = Vector2.ONE * -Courses.PAD * STEP
	plane.texture_filter = TEXTURE_FILTER_NEAREST
	var surface := ShaderMaterial.new()
	surface.shader = RELIEF
	surface.set_shader_parameter("grid", plane.texture)
	surface.set_shader_parameter("section", ImageTexture.create_from_image(_courses.section))
	surface.set_shader_parameter("coping", COPING)
	surface.set_shader_parameter("brick", REEF_BRICKS if _coast else BRICKS)
	surface.set_shader_parameter("drop", float(Courses.DROP_ROWS * STEP))
	surface.set_shader_parameter("weathering", 0.4 if _stone == MOON else 1.0)
	surface.set_shader_parameter("rock", _rock)
	surface.set_shader_parameter("cell", float(STEP))
	surface.set_shader_parameter("ledge", 320.0 / 480.0)
	var scale := Vector2(3.5 / 736.0, 4.0 / 320.0)
	surface.set_shader_parameter("atlas_scale", scale)
	var motif := Vector2(217, 189)
	if _stone == MOON:
		motif = Vector2(366, 153)
	elif _stone == TIDE:
		motif = Vector2(478, 174)
	elif _stone == GROTTO:
		motif = Vector2(618, 212)
	var focus := _courses.focus + Vector2.ONE * Courses.PAD * STEP
	surface.set_shader_parameter("temple", _stone == MOON)
	surface.set_shader_parameter("anchor", focus if _courses.broad_cap else Vector2(-100, -100))
	surface.set_shader_parameter("offset", motif / Vector2(3.5, 4.0) - focus)
	# Sample the arch on the same relief so its jambs shade adjoining courses.
	if _courses.gate.has_area():
		var portal := Rect2(_courses.gate)
		portal.position -= plane.position
		surface.set_shader_parameter("gate", Vector4(portal.position.x, portal.position.y, portal.size.x, portal.size.y))
		surface.set_shader_parameter("source", Vector4(_portal.position.x, _portal.position.y, _portal.size.x, _portal.size.y))
		surface.set_shader_parameter("entrance", _stone)
	# The left and right walls share the lateral projection. The south well
	# has its own top view, with an engraved sill facing into the room.
	surface.set_shader_parameter("side_flight", EAST_WELL)
	surface.set_shader_parameter("down_flight", SOUTH_WELL)
	for side: String in _courses.landings:
		var landing := Vector2(_courses.landings[side] * STEP) + Vector2(8, 8)
		surface.set_shader_parameter(side + "_mouth", landing - plane.position)
	plane.material = surface
	add_child(plane)


func _plinth(at: Vector2) -> void:
	# Freestanding two-cell blockers carry their own painted silhouette.
	var left := at.x < _width * 8
	var id := 0 if left else 4
	if _stone == GROTTO:
		id = 3 if left else 6
	elif _stone == TIDE:
		id = 5
	elif _stone == MOON:
		id = 2 if left else 7
	var prop := Sprite2D.new()
	prop.texture = REMNANTS
	prop.flip_h = _stone == TIDE and not left
	prop.region_enabled = true
	prop.region_rect = Rect2(id % 4 * 96, id / 4 * 84, 96, 84)
	prop.position = at
	prop.scale = Vector2.ONE * 0.4375
	prop.offset.y = -30
	prop.modulate = Color(0.8, 0.82, 0.83)
	_islands.append(prop)
	add_child(prop)
