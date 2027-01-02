extends Sprite2D
## A shallow tide lies over the existing walkable paving. Green marks the
## original deep basins and red the new shallows. Nothing edits room rows.
const SURFACE := preload("res://assets/art/environment/canto_modules/terrain/water.png")
const SHADER := preload("res://src/presentation/riptide_pools.gdshader")
const CELL := 16
const NEIGHBOURS := [Vector2i.LEFT, Vector2i.RIGHT, Vector2i.UP, Vector2i.DOWN]
var mask: Image
var centres: Array[Vector2i] = []


func configure(room: Dictionary, veins: Array, room_seed: int, paving: Texture2D, floor_origin: Vector2) -> void:
	name = "TidePools"
	var rows: Array = room.rows
	var size := Vector2i(rows[0].length(), rows.size())
	mask = Image.create_empty(size.x, size.y, false, Image.FORMAT_RGB8)
	mask.fill(Color.BLACK)
	var dry := {}
	for key in ["spawn", "foe"]:
		if room.has(key):
			dry[_cell(room[key])] = true
	for key in ["stations", "relays", "resonators", "current"]:
		for point in room.get(key, []):
			dry[_cell(point)] = true
	for prop in room.get("props", []):
		if prop[3] != "decal":
			dry[Vector2i(prop[1], prop[2])] = true
	for vein: Vector2 in veins:
		dry[Vector2i(vein / CELL)] = true
	for door in room.doors.values():
		var landing := _cell(door)
		dry[landing] = true
		for delta: Vector2i in NEIGHBOURS:
			dry[landing + delta] = true
	var free := {}
	var rng := RandomNumberGenerator.new()
	rng.seed = room_seed
	for y in size.y:
		for x in size.x:
			var p := Vector2i(x, y)
			if rows[y][x] == "~":
				mask.set_pixelv(p, Color.GREEN)
			elif rows[y][x] == "." and not dry.has(p):
				free[p] = rng.randf()
			else:
				mask.set_pixelv(p, Color.BLUE)
	# Prefer pockets along the walls, with occasional pools crossing the nave.
	# A seeded order keeps each shoreline fixed as deposits are depleted.
	var target := clampi(roundi(free.size() / 21.0), 3, 12)
	for index in target:
		var best := -INF
		var origin := Vector2i(-1, -1)
		for p: Vector2i in free:
			var open := 0
			for delta: Vector2i in NEIGHBOURS:
				if free.has(p + delta):
					open += 1
			if open < 2:
				continue
			var score: float = free[p] + (0.52 if open == 3 else 0.0)
			if score > best:
				best = score
				origin = p
		if origin.x < 0:
			break
		centres.append(origin)
		# Grow a connected cluster through neighbouring floor cells only.
		var fringe: Array[Vector2i] = [origin]
		var cluster: Array[Vector2i] = []
		var count := rng.randi_range(4, 8)
		while not fringe.is_empty() and cluster.size() < count:
			var p: Vector2i = fringe.pop_at(rng.randi_range(0, fringe.size()-1))
			cluster.append(p)
			mask.set_pixelv(p, Color.RED)
			free.erase(p)
			for delta: Vector2i in NEIGHBOURS:
				var q := p + delta
				if free.has(q) and q not in fringe and absi(q.y-origin.y) <= 1:
					fringe.append(q)
		for p: Vector2i in cluster:
			for delta: Vector2i in NEIGHBOURS:
				free.erase(p + delta)
	texture = ImageTexture.create_from_image(mask)
	texture_filter = TEXTURE_FILTER_LINEAR
	texture_repeat = TEXTURE_REPEAT_DISABLED
	centered = false
	scale = Vector2.ONE * CELL
	var water := ShaderMaterial.new()
	water.shader = SHADER
	water.set_shader_parameter("sea", SURFACE)
	water.set_shader_parameter("paving", paving)
	water.set_shader_parameter("floor_origin", floor_origin)
	water.set_shader_parameter("flow", Vector2(posmod(room_seed, 103), posmod(room_seed, 71)))
	material = water


func set_still(still: bool) -> void:
	material.set_shader_parameter("still", still)


static func _cell(at: Array) -> Vector2i:
	return Vector2i(at[0], at[1])
