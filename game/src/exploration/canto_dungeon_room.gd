class_name CantoDungeonRoom
extends RefCounted
## Room-scale geometry for the seeded Canto I exploration projection.

const SHAPES := {
	"ruin_gate": "gallery", "ruin_gallery": "gallery", "ruin_collapse": "bend",
	"ruin_reliquary": "apse", "ossuary_vault": "apse", "moonwatch_dial": "rotunda",
	"ruin_cistern": "basin", "ruin_refuge": "refuge", "ruin_escape": "bend",
	"tide_mouth": "bend", "tide_channel": "bend", "tide_basin": "basin", "tide_gauge": "basin",
	"tide_shelf": "ledge", "tide_workshop": "refuge", "tide_chamber": "rotunda",
	"tidewarden_seep": "ledge", "tide_escape": "bend",
}
const SIZES := {
	"gallery": Vector2i(26, 15), "apse": Vector2i(22, 17), "rotunda": Vector2i(25, 19),
	"bend": Vector2i(25, 12), "basin": Vector2i(24, 16), "ledge": Vector2i(21, 17),
	"refuge": Vector2i(18, 13),
}
const GEOMETRY_VERSION := 2
const ANNEXES := {
	"ruin_gate": "vestibule", "ruin_gallery": "archive", "ruin_collapse": "watch_bay",
	"ruin_reliquary": "reliquary", "ossuary_vault": "burial_aisle",
	"moonwatch_dial": "observatory", "ruin_cistern": "aqueduct",
	"ruin_refuge": "service_bay", "ruin_escape": "collapsed_entry",
	"tide_mouth": "wave_cut", "tide_channel": "ebb_passage", "tide_basin": "shell_bench",
	"tide_gauge": "tidal_shelf", "tide_shelf": "rock_ledge", "tide_workshop": "haulage_bay",
	"tide_chamber": "reef_pocket", "tidewarden_seep": "wreck_shelf", "tide_escape": "sea_notch",
}
const INWARD := {"north": Vector2i.DOWN, "south": Vector2i.UP, "west": Vector2i.RIGHT, "east": Vector2i.LEFT}
const STEPS := [Vector2i.UP, Vector2i.RIGHT, Vector2i.DOWN, Vector2i.LEFT]

var _rng := RandomNumberGenerator.new()
var _size: Vector2i
var _cells: Array[String] = []
var _reserved := {}


static func supports(template: String) -> bool:
	return template.begins_with("canto1:") and SHAPES.has(template.trim_prefix("canto1:"))


func build(template: String, seed: int, directions: Array) -> Dictionary:
	var key := template.trim_prefix("canto1:")
	var shape: String = SHAPES[key]
	var tide := key.begins_with("tide")
	_rng.seed = seed ^ key.hash()
	_size = SIZES[shape] + Vector2i(_rng.randi_range(0, 5), _rng.randi_range(0, 4))
	_cells.resize(_size.x * _size.y)
	_cells.fill("#")
	_reserved.clear()
	var mid := Vector2i(_size.x / 2, _size.y / 2)
	var inner := Rect2i(3, 3, _size.x - 6, _size.y - 6)
	match shape:
		"bend":
			_carve(Rect2i(3, mid.y - 2, mid.x - 1, 5))
			_carve(Rect2i(mid.x - 3, 3, 7, _size.y - 6))
			_carve(Rect2i(mid.x, mid.y + 1, _size.x - mid.x - 3, 4))
		"rotunda", "basin":
			for y in range(inner.position.y, inner.end.y):
				for x in range(inner.position.x, inner.end.x):
					var p := Vector2(x - mid.x, y - mid.y) / (Vector2(inner.size) * 0.52)
					if p.length_squared() < 1.0:
						_write_cell(Vector2i(x, y), ".")
		"apse":
			_carve(Rect2i(4, mid.y - 1, _size.x - 8, _size.y - mid.y - 2))
			_carve(Rect2i(mid.x - 4, 3, 9, mid.y - 1))
		"ledge":
			_carve(Rect2i(3, 3, _size.x - 6, mid.y))
			_carve(Rect2i(mid.x - 4, mid.y, 8, _size.y - mid.y - 3))
		_:
			_carve(inner)
	_carve(Rect2i(mid - Vector2i(2, 2), Vector2i(5, 5)), true)

	var doors := {}
	var sorted := directions.duplicate()
	sorted.sort()
	for id: String in sorted:
		var offset := Vector2i(_rng.randi_range(-3, 3), _rng.randi_range(-2, 2))
		var edge: Vector2i = {
			"north": Vector2i(mid.x + offset.x, 1), "south": Vector2i(mid.x + offset.x, _size.y - 2),
			"west": Vector2i(1, mid.y + offset.y), "east": Vector2i(_size.x - 2, mid.y + offset.y),
		}[id]
		var inward: Vector2i = INWARD[id]
		var elbow := Vector2i(mid.x, edge.y) if inward.x else Vector2i(edge.x, mid.y)
		_corridor(edge, elbow)
		_corridor(elbow, mid)
		_write_cell(edge, "+")
		doors[id] = [edge.x, edge.y]

	if shape in ["basin", "ledge"]:
		var side := -1 if _rng.randi_range(0, 1) == 0 else 1
		var bank := Vector2i(mid.x + _rng.randi_range(-4, 4), mid.y + side * maxi(3, _size.y / 4))
		for y in range(maxi(1, bank.y - 3), mini(bank.y + 4, _size.y - 1)):
			for x in range(maxi(1, bank.x - 7), mini(bank.x + 8, _size.x - 1)):
				var p := Vector2i(x, y)
				if not _reserved.has(p) and (_cell(p) == "." or tide) and absi(y - bank.y) * 2 + absi(x - bank.x) < 10:
					_write_cell(p, "~")

	var props: Array = []
	if shape == "gallery":
		for y in [4, _size.y - 5]:
			for x in range(5 + _rng.randi_range(0, 2), _size.x - 4, 4):
				_prop(Vector2i(x, y), "fallen_column", props)
	var landmark := key in ["ossuary_vault", "moonwatch_dial", "tide_gauge", "tidewarden_seep"]
	var ornament: String = {
		"ossuary_vault": "bone_pile", "moonwatch_dial": "fallen_altar", "tide_gauge": "carved_rock",
		"tidewarden_seep": "coral_shard", "ruin_reliquary": "fallen_altar", "tide_workshop": "cart",
		"ruin_refuge": "ember_pile",
	}.get(key, "driftwood" if tide else "urn")
	var candidates: Array[Vector2i] = []
	for y in range(3, _size.y - 3):
		for x in range(3, _size.x - 3):
			var p := Vector2i(x, y)
			if _cell(p) == "." and not _reserved.has(p):
				candidates.append(p)
	if not candidates.is_empty():
		var place := candidates[_rng.randi_range(0, candidates.size() - 1)]
		if landmark:
			var preferred := mid + Vector2i(4 if _rng.randi_range(0, 1) == 0 else -4, 2)
			candidates.sort_custom(func(a: Vector2i, b: Vector2i) -> bool:
				return a.distance_squared_to(preferred) < b.distance_squared_to(preferred))
			place = candidates[0]
		_prop(place, ornament, props)
		# Cluster scraps around a landmark rather than scattering them across the traversable lane.
		for x in [-2, 2]:
			_prop(place + Vector2i(x, 1), "crate" if tide else "bone_pile", props)

	_prune(mid)
	# The extension uses its own stream and only adds reachable cells to the original chamber.
	# Door and arrival coordinates therefore stay stable for previously saved room seeds.
	var extension := RandomNumberGenerator.new()
	extension.seed = seed ^ (key + "/geometry/v2").hash()
	var annex := _side_passage(mid, tide, extension)
	props = props.filter(func(row: Dictionary) -> bool:
		var p: Vector2i = row["cell"]
		return STEPS.any(func(step: Vector2i) -> bool: return _cell(p + step) in [".", "+"]))
	var rows := []
	var pavement := []
	var patch_y := mid.y + _rng.randi_range(-3, 3)
	var patch_x := mid.x + _rng.randi_range(-6, 6)
	for y in _size.y:
		var line := ""
		var surface := ""
		for x in _size.x:
			var tile := _cell(Vector2i(x, y))
			line += tile
			var band := absi(y - mid.y) <= 1 if shape in ["gallery", "apse"] else absi(x - mid.x) <= 1
			var ring := shape == "rotunda" and absf(Vector2i(x, y).distance_to(mid) - 5.0) <= 1
			var patch := absi(x - patch_x) + absi(y - patch_y) <= 2
			var trim := band or ring or patch
			surface += "p" if tile == "." and trim else tile
		rows.append(line)
		pavement.append(surface)
	return {"rows": rows, "pavement": pavement, "doors": doors, "spawn": [mid.x, mid.y],
		"props": props, "tide": tide, "phase": Vector2i(_rng.randi_range(0, 127), _rng.randi_range(0, 127)),
		"annex": annex, "annex_id": ANNEXES[key], "geometry_version": GEOMETRY_VERSION}


func _side_passage(mid: Vector2i, tide: bool, rng: RandomNumberGenerator) -> Rect2i:
	var bounds := Rect2i(Vector2i(2, 2), _size - Vector2i(4, 4))
	var starts: Array[Vector2i] = []
	for y in range(bounds.position.y, bounds.end.y):
		for x in range(bounds.position.x, bounds.end.x):
			var p := Vector2i(x, y)
			if _cell(p) == "." and not _reserved.has(p):
				starts.append(p)
	var axis := Vector2i.DOWN if rng.randi_range(0, 1) == 0 else Vector2i.UP
	var side := Vector2i.RIGHT if rng.randi_range(0, 1) == 0 else Vector2i.LEFT
	var options: Array[Dictionary] = []
	for start in starts:
		for direction: Vector2i in ([side, axis, -side, -axis] if tide else [axis, -axis]):
			var turn := start + direction * 2
			var end := turn + direction + (side if tide and direction.y != 0 else Vector2i.ZERO)
			var pad := Vector2i(1, 1) if tide else Vector2i(2, 1)
			var annex := Rect2i(end - pad, pad * 2 + Vector2i.ONE)
			if not bounds.encloses(annex) or start.distance_to(mid) < 4.0:
				continue
			var neck := start + direction
			if _cell(neck) != "#" or _cell(turn) != "#":
				continue
			var solid := true
			for y in range(annex.position.y, annex.end.y):
				for x in range(annex.position.x, annex.end.x):
					solid = solid and _cell(Vector2i(x, y)) == "#"
			if solid:
				options.append({"annex": annex, "neck": neck, "turn": turn})
	if options.is_empty():
		return Rect2i()
	var selected: Dictionary = options[rng.randi_range(0, options.size() - 1)]
	var result: Rect2i = selected["annex"]
	_write_cell(selected["neck"], ".")
	_write_cell(selected["turn"], ".")
	_carve(result)
	if tide:
		# The far corner shows the water returning through a cut in the rock.
		var notch := result.end - Vector2i.ONE
		if notch.distance_to(selected["turn"]) > 2.0:
			_write_cell(notch, "~")
	return result


func _corridor(a: Vector2i, b: Vector2i) -> void:
	var start := a.min(b) - Vector2i.ONE
	_carve(Rect2i(start, (b - a).abs() + Vector2i(3, 3)), true)


func _carve(rect: Rect2i, preserve := false) -> void:
	for y in range(rect.position.y, rect.end.y):
		for x in range(rect.position.x, rect.end.x):
			var p := Vector2i(x, y)
			if x > 0 and y > 0 and x < _size.x - 1 and y < _size.y - 1:
				_write_cell(p, ".")
				if preserve:
					_reserved[p] = true


func _prop(at: Vector2i, asset: String, props: Array) -> void:
	if _cell(at) != "." or _reserved.has(at):
		return
	_write_cell(at, "O")
	props.append({"cell": at, "asset": asset})


func _prune(start: Vector2i) -> void:
	var passable := {start: true}
	var pending: Array[Vector2i] = [start]
	var i := 0
	while i < pending.size():
		var current := pending[i]
		i += 1
		for step: Vector2i in STEPS:
			var next := current + step
			if not passable.has(next) and _cell(next) in [".", "+"]:
				passable[next] = true
				pending.append(next)
	for y in _size.y:
		for x in _size.x:
			var p := Vector2i(x, y)
			if _cell(p) == "." and not passable.has(p):
				_write_cell(p, "#")


func _cell(p: Vector2i) -> String:
	return _cells[p.y * _size.x + p.x] if Rect2i(Vector2i.ZERO, _size).has_point(p) else "#"


func _write_cell(p: Vector2i, value: String) -> void:
	_cells[p.y * _size.x + p.x] = value
