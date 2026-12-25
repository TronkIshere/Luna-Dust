extends RefCounted
## Collision stays in the server's rows. A single padded grid describes the
## relief seen from above, including the solid centre of every enclosed island.
const UNIT := 16
const PAD := 4
const BACK_ROWS := 3
const DROP_ROWS := 3
const BACK_HEIGHT := 34
const FLOOR := Color(0, 0, 0)
const BACK := Color(0, 0, 1)
const ROCK := Color(1, 0, 0)
const OUTSIDE := Color(0, 1, 0)

var wall_grid: Image
var section: Image
var focus := Vector2.ZERO
var broad_cap := false
var gate := Rect2i()
var landings := {}
var plinths: Array[Vector2] = []
var shoals: Array[Rect2i] = []
var inlay := Rect2i()
var ground: Array
var _rows: Array
var _width: int


func _init(rows: Array, doors: Dictionary, observatory: bool) -> void:
	_rows = rows
	_width = rows[0].length()
	ground = rows.duplicate()
	for y in rows.size():
		_islands(y)
		_water(y)
	if doors.has("north"):
		var centre := Vector2i(doors.north[0] * UNIT + UNIT / 2, doors.north[1] * UNIT)
		gate = Rect2i(centre - Vector2i(22, 52), Vector2i(44, 52))
	if observatory:
		_inlay()
	_relief(doors)
	_sections()
	_find_focus()


func _islands(y: int) -> void:
	if y == 0 or y == _rows.size() - 1:
		return
	# Two isolated solid tiles share one object. Continue paving underneath the
	# object so its silhouette and its cast shadow meet the same floor.
	for x in range(1, _width - 2):
		if _rows[y].substr(x, 2) != "##" or _rows[y][x - 1] == "#" or _rows[y][x + 2] == "#":
			continue
		if "#" in _rows[y - 1].substr(x, 2) or "#" in _rows[y + 1].substr(x, 2):
			continue
		plinths.append(Vector2((x + 1) * UNIT, (y + 1) * UNIT))
		ground[y] = ground[y].substr(0, x) + ".." + ground[y].substr(x + 2)


func sample(p: Vector2i) -> Color:
	return wall_grid.get_pixelv(p + Vector2i(PAD, PAD))


func _relief(doors: Dictionary) -> void:
	var margin := Vector2i(PAD, PAD)
	var size := Vector2i(_width, _rows.size()) + margin * 2
	wall_grid = Image.create_empty(size.x, size.y, false, Image.FORMAT_RGB8)
	wall_grid.fill(ROCK)
	section = Image.create_empty(size.x, size.y, false, Image.FORMAT_RGBA8)
	# This is numeric data. Godot's Color.TRANSPARENT has white RGB channels.
	section.fill(Color(0, 0, 0, 0))
	var first := PackedInt32Array()
	first.resize(_width)
	first.fill(_rows.size())
	for y in ground.size():
		for x in _width:
			if ground[y][x] != "#":
				first[x] = mini(first[x], y)
				wall_grid.set_pixel(x + PAD, y + PAD, BACK if first[x] == y else FLOOR)
	# Flood only the exterior. A window surrounded by traversable tiles is
	# solid, even if its centre is multiple cells from the nearest passage.
	var pending: Array[Vector2i] = [Vector2i.ZERO]
	wall_grid.set_pixel(0, 0, OUTSIDE)
	var bounds := Rect2i(Vector2i.ZERO, size)
	while not pending.is_empty():
		var p: Vector2i = pending.pop_back()
		for d in [Vector2i.UP, Vector2i.RIGHT, Vector2i.DOWN, Vector2i.LEFT]:
			var q: Vector2i = p + d
			if bounds.has_point(q) and wall_grid.get_pixelv(q) == ROCK:
				wall_grid.set_pixelv(q, OUTSIDE)
				pending.append(q)
	# The perimeter is one tile thick, with a raised back wall.
	# Draw the thickness once for all directions, including concave corners.
	for y in ground.size():
		for x in _width:
			if ground[y][x] == "#":
				continue
			for dy in range(-BACK_ROWS if y == first[x] else -1, 2):
				for dx in range(-1, 2):
					var p := Vector2i(x + dx, y + dy) + margin
					if wall_grid.get_pixelv(p) == OUTSIDE:
						wall_grid.set_pixelv(p, ROCK)
						section.set_pixelv(p, FLOOR) # Alpha marks the outer coping.
	for side in doors:
		if side == "north":
			continue
		var cell: Array = doors[side]
		var direction: Vector2i = {"south": Vector2i.DOWN, "west": Vector2i.LEFT, "east": Vector2i.RIGHT}[side]
		var p := Vector2i(cell[0], cell[1])
		# A landing in some authored rooms continues one tile past the trigger.
		if sample(p + direction).r == 0.0:
			p += direction
		landings[side] = p
		wall_grid.set_pixelv(p + direction + margin, OUTSIDE)
		section.set_pixelv(p + direction + margin, Color(0, 0, 0, 0))
		# Return the masonry around the stairwell. The extra cheek blocks
		# sit beyond the original rim and never cover a walkable neighbour.
		if direction.x != 0:
			var throat := p + direction * 2 + margin
			for axis in [Vector2i.UP, Vector2i.DOWN]:
				var shoulder: Vector2i = throat + axis
				if wall_grid.get_pixelv(shoulder) == OUTSIDE:
					wall_grid.set_pixelv(shoulder, ROCK)
					section.set_pixelv(shoulder, FLOOR)


func _sections() -> void:
	# Red is the face height in world units. Green measures down to the toe
	# from this cell's bottom. Blue counts rows beneath an exposed ledge.
	# Occupancy is separate so the rendered drop can never change a route.
	var size := wall_grid.get_size()
	for x in size.x:
		var y := 0
		while y < size.y:
			if wall_grid.get_pixel(x, y) != ROCK:
				y += 1
				continue
			var head := y
			while y < size.y and wall_grid.get_pixel(x, y) == ROCK:
				y += 1
			var toe := y
			if toe == size.y:
				break
			var below := wall_grid.get_pixel(x, toe)
			if below == OUTSIDE:
				for depth in DROP_ROWS:
					if toe + depth >= size.y or wall_grid.get_pixel(x, toe + depth) != OUTSIDE:
						break
					section.set_pixel(x, toe + depth, Color8(0, 0, depth + 1, 255))
				continue
			var rise := BACK_HEIGHT if below == BACK else 16
			rise = mini(rise, (toe - head) * UNIT - 7)
			for row in range(toe - 1, head - 1, -1):
				var distance := (toe - 1 - row) * UNIT
				if distance >= rise:
					break
				var outer := section.get_pixel(x, row).a
				section.set_pixel(x, row, Color8(rise, distance, 0, int(outer * 255)))


func _water(y: int) -> void:
	var x := 0
	while x < _width:
		if _rows[y][x] != "~":
			x += 1
			continue
		var start := x
		while x < _width and _rows[y][x] == "~":
			x += 1
		shoals.append(Rect2i(start * UNIT, y * UNIT, (x - start) * UNIT, UNIT))


func _inlay() -> void:
	# Largest clear patch near the centre. A small side chamber can omit the dial.
	var centre := Vector2(_width, _rows.size()) * 0.5
	var score := -INF
	for y in range(1, _rows.size() - 1):
		for x in range(2, _width - 2):
			for width: int in [9, 7, 5]:
				var height := 3 if width == 5 else 5
				var first := Vector2i(x - width / 2, y - height / 2)
				if first.x < 0 or first.y < 0 or first.x + width > _width or first.y + height > _rows.size():
					continue
				var value := width * 6.0 - Vector2(x, y).distance_to(centre)
				if value <= score:
					break
				var clear := true
				for row in range(first.y, first.y + height):
					if ".".repeat(width) != _rows[row].substr(first.x, width):
						clear = false
						break
				if clear:
					inlay = Rect2i(first * UNIT, Vector2i(width, height) * UNIT).grow(-3)
					score = value
					break


func _find_focus() -> void:
	# Keep the signature (chain, fossil, roots or winch) on the widest raised
	# mass. Its atlas UV then continues through the full room, including returns.
	var best := Vector2(_width * 0.5, 0)
	var score := -1
	for y in _rows.size():
		var x := 0
		while x < _width:
			if ground[y][x] != "#":
				x += 1
				continue
			var start := x
			while x < _width and ground[y][x] == "#":
				x += 1
			if start == 0 or x == _width:
				continue
			var height := 1
			var blank := "#".repeat(x - start)
			while y + height < _rows.size() and ground[y + height].substr(start, x - start) == blank:
				height += 1
			if y + height == _rows.size():
				continue
			var value := mini(height, x - start) * 10 + x - start
			if value > score:
				best = Vector2((x + start) * 0.5, y + height * 0.5 - 0.25)
				score = value
				broad_cap = mini(height, x - start) >= 3
	if score < 0:
		var y := 0
		while y < _rows.size() and not "." in ground[y]:
			y += 1
		if y < _rows.size():
			best = Vector2(ground[y].find(".") + 1.5, y - 1.6)
	focus = best * UNIT
