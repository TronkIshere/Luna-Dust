class_name CantoTerrain
extends Node2D
## Continuous terrain assembled at native scale from independent material patches.

const MATERIALS := "res://assets/art/environment/canto_v3/"
const WORLD_ART := "res://assets/art/environment/canto_reconstruction/"
const WATER := preload("res://src/exploration/water_drift.gdshader")
const BLEND := preload("res://src/exploration/terrain_blend.gdshader")

var _water := ShaderMaterial.new()


func _ready() -> void:
	_water.shader = WATER
	_set_motion("flicker_reduction", GameSettings.value("flicker_reduction"))
	GameSettings.bus.changed.connect(_set_motion)


func _set_motion(key: String, value: Variant) -> void:
	if key == "flicker_reduction":
		_water.set_shader_parameter("reduced_motion", value)


static func texture_for(id: String) -> Texture2D:
	var directory := WORLD_ART if id.begins_with("world_") else MATERIALS
	var path := directory.path_join(id + ".png")
	return load(path) if ResourceLoader.exists(path, "Texture2D") else null


static func points(raw: Array) -> PackedVector2Array:
	var result := PackedVector2Array()
	for pair: Array in raw:
		result.append(Vector2(pair[0], pair[1]))
	return result


func build(size: Vector2, profile: Dictionary) -> bool:
	var base := texture_for(profile.get("base", ""))
	if base == null:
		return false
	texture_filter = CanvasItem.TEXTURE_FILTER_NEAREST
	texture_repeat = CanvasItem.TEXTURE_REPEAT_ENABLED
	var base_layer := _surface("Base", base, _rectangle(Vector2.ZERO, size), {})
	if profile.get("base") == "deep_water":
		base_layer.material = _water
	for row: Dictionary in profile.get("surfaces", []):
		var art := texture_for(row["material"])
		var contour := points(row["contour"])
		if art == null or Geometry2D.triangulate_polygon(contour).is_empty():
			push_warning("Invalid terrain surface: " + row["name"])
			return false
		_surface(row["name"], art, contour, row)
	return true


## Raised sections share an exact edge across crest, face and foot.
func build_landforms(spec: Dictionary) -> void:
	for patch: Dictionary in spec.get("surfaces", []):
		_surface(patch["name"], texture_for(patch["material"]), points(patch["contour"]), patch)
	for entry: Dictionary in spec.get("ridges", []):
		var crest := points(entry["crest"])
		var face := PackedVector2Array()
		for i in crest.size():
			face.append(crest[i])
		for i in range(crest.size() - 1, -1, -1):
			face.append(crest[i] + Vector2(0, entry["drop"]))
		_surface(entry["name"], texture_for(entry["material"]), face, {})
		if entry.has("foot"):
			var foot := face.duplicate()
			for i in foot.size():
				foot[i].y += float(entry["drop"]) * 0.38
			# Only the band below the rock face should remain exposed.
			var under := _surface(entry["name"] + "Foot", texture_for(entry["foot"]), foot, {})
			move_child(under, under.get_index() - 1)


## Paint continuous world-UV materials over the existing passage grid.
func build_grid(rows: Array, tile_px: int, style: String, paving: Array, floor_id := "bedrock", path_id := "") -> bool:
	var cells := {"#": texture_for("basalt"), "o": texture_for("masonry"),
		".": texture_for(floor_id),
		";": texture_for("footpath"), "p": texture_for(path_id if not path_id.is_empty() else ("footpath" if style == "road" else "street")),
		",": texture_for("damp_rock"), "+": texture_for("footpath"), "~": texture_for("wash")}
	var face := texture_for("masonry" if style == "ruin" else "cliff_face")
	if cells.values().has(null) or face == null:
		return false
	var width: int = rows[0].length()
	if not build(Vector2(width, rows.size()) * tile_px, {"base": "basalt" if style == "road" else "interior_void"}):
		return false
	if style == "road":
		return _build_road(rows, tile_px, paving, cells["."], cells["p"], face)
	for y in rows.size():
		var line: String = rows[y]
		for raw: Array in paving:
			if y < raw[1] or y >= raw[1] + raw[3]:
				continue
			for x in range(raw[0], mini(width, raw[0] + raw[2])):
				if line[x] in ".,;":
					line[x] = "p"
		var start := 0
		for x in range(1, width + 1):
			if x < width and line[x] == line[start]:
				continue
			var origin := Vector2(start, y) * tile_px
			_rect_surface("Terrain_%d_%d" % [start, y], cells[line[start]], origin, Vector2(x - start, 1) * tile_px)
			start = x
		if y == rows.size() - 1:
			continue
		var next: String = rows[y + 1]
		for x in width:
			if line[x] == "#" and next[x] in ".,;+":
				var origin := Vector2(x * tile_px, (y + 1) * tile_px - 12)
				_rect_surface("Face_%d_%d" % [x, y], face, origin, Vector2(tile_px, 12))
	return true


func _build_road(rows: Array, tile_px: int, paving: Array, stone: Texture2D, path: Texture2D, face: Texture2D) -> bool:
	var extent := Vector2(rows[0].length(), rows.size()) * tile_px
	var limits := _rectangle(Vector2.ZERO, extent)
	var banks: Array[PackedVector2Array] = []
	for y in rows.size():
		var line: String = rows[y]
		var start := -1
		for x in range(line.length() + 1):
			if x < line.length() and line[x] in ".,;+o":
				if start == -1:
					start = x
			elif start != -1:
				_join_shore(banks, _rectangle(Vector2(start, y) * tile_px, Vector2(x - start, 1) * tile_px))
				start = -1
	for index in banks.size():
		var ground := _bevel(banks[index], 7.0)
		var shelf := ground.duplicate()
		for i in shelf.size():
			shelf[i].y += 14.0
		for outline: PackedVector2Array in Geometry2D.offset_polygon(shelf, 9.0, Geometry2D.JOIN_SQUARE):
			for clipped: PackedVector2Array in Geometry2D.intersect_polygons(outline, limits):
				_surface("RoadFace", face, clipped, {})
		_surface("RoadBed_%d" % index, stone, ground, {})
		for rect: Array in paving:
			var patch := _rectangle(Vector2(rect[0], rect[1]) * tile_px, Vector2(rect[2], rect[3]) * tile_px)
			for clipped: PackedVector2Array in Geometry2D.intersect_polygons(ground, patch):
				_surface("RoadTrail", path, clipped, {"feather": 7})
	return not banks.is_empty()


## Assembles the Golden Tidecaves chamber from the actual projected walk grid.
## Runs share UVs across rows; a socket only opens when the authority supplies it.
func build_tidal_pool(rows: Array, doors: Dictionary, tile_px: int, style := "", phase := Vector2i.ZERO) -> bool:
	var width: int = rows[0].length()
	var extent := Vector2(width, rows.size()) * tile_px
	var materials := {
		"stone": texture_for("world_ruins_wall" if style == "ruin" else ("world_tidecaves_wall" if style == "tide" else "cliff_face")),
		"cap": texture_for("basalt" if style != "ruin" else "masonry"),
		"pool": texture_for("wash"), "water": texture_for("deep_water"),
		"threshold": texture_for("footpath"),
		"floor": texture_for("world_ruins_floor" if style == "ruin" else ("world_tidecaves_floor" if style == "tide" else "damp_rock")),
		"trim": texture_for("world_ruins_path" if style == "ruin" else ("world_tidecaves_path" if style == "tide" else "footpath")),
	}
	var seeded := not style.is_empty()
	if materials.values().has(null) or not build(extent, {"base": "interior_void" if seeded else "damp_rock"}):
		return false
	var sockets := {}
	var shores: Array[PackedVector2Array] = []
	for door: String in doors:
		var cell: Array = doors[door]
		var axis: Vector2i = {"north": Vector2i.UP, "south": Vector2i.DOWN,
			"east": Vector2i.RIGHT, "west": Vector2i.LEFT}[door]
		sockets[Vector2i(cell[0], cell[1]) + axis] = true
	for y in rows.size():
		var line: String = rows[y]
		if seeded:
			for x in width:
				if line[x] == "#" and _chamber_wall(rows, x, y):
					line[x] = "W"
		var start := 0
		for x in range(width + 1):
			if x < width and not sockets.has(Vector2i(x, y)) and (x == start or line[x] == line[start]):
				continue
			if start < x:
				var label := "%d_%d" % [start, y]
				var position := Vector2(start, y) * tile_px
				var size := Vector2(x - start, 1) * tile_px
				match line[start]:
					"#", "W":
						if not seeded or line[start] == "W":
							_rect_surface("Face_" + label, materials["stone"], position, size)
							_rect_surface("Cap_" + label, materials["cap"], position, Vector2(size.x, 5))
							if seeded and y + 1 < rows.size():
								for wall_x in range(start, x):
									if String(rows[y + 1])[wall_x] in ".pO+~":
										var lip := Vector2(wall_x * tile_px, (y + 1) * tile_px - 3)
										var edge := _surface("WallFoot", materials["stone"], _rectangle(lip, Vector2(tile_px, 3)), {})
										edge.color = Color("#9d9da5")
					".", "O", "p":
						if seeded:
							var art: Texture2D = materials["trim"] if line[start] == "p" else materials["floor"]
							var floor := _surface("Floor_" + label, art, _rectangle(position, size), {})
							floor.texture_offset = Vector2(phase)
					"~":
						_join_shore(shores, _rectangle(position, size))
					"+":
						_rect_surface("Threshold_" + label, materials["threshold"], position, size)
			if sockets.has(Vector2i(x, y)):
				_rect_surface("Socket_%d_%d" % [x, y], materials["threshold"],
					Vector2(x, y) * tile_px, Vector2.ONE * tile_px)
				start = x + 1
			else:
				start = x
	for i in shores.size():
		var edge := _bevel(shores[i])
		var banks := Geometry2D.offset_polygon(edge, 4.0, Geometry2D.JOIN_SQUARE)
		if not banks.is_empty():
			_surface("Bank_%d" % i, materials["pool"], banks[0], {}).z_index = -1
		var pool := _surface("Pool_%d" % i, materials["water"], edge, {})
		pool.z_index = -1
		pool.material = _water
	get_node("Base").z_index = -2
	return true


func _chamber_wall(rows: Array, x: int, y: int) -> bool:
	var width: int = rows[0].length()
	for point: Vector2i in [Vector2i(x - 1, y), Vector2i(x + 1, y), Vector2i(x, y - 1), Vector2i(x, y + 1)]:
		if point.x >= 0 and point.x < width and point.y >= 0 and point.y < rows.size():
			if rows[point.y][point.x] in [".", "p", "O", "+", "~"]:
				return true
	return false


func _join_shore(shores: Array[PackedVector2Array], piece: PackedVector2Array) -> void:
	var i := 0
	while i < shores.size():
		var joined := Geometry2D.merge_polygons(shores[i], piece)
		if joined.size() == 1:
			piece = joined[0]
			shores.remove_at(i)
			i = 0
		else:
			i += 1
	shores.append(piece)


func _bevel(contour: PackedVector2Array, radius := 5.0) -> PackedVector2Array:
	var edge := PackedVector2Array()
	for i in contour.size():
		var corner := contour[i]
		edge.append(corner.move_toward(contour[i - 1], radius))
		edge.append(corner.move_toward(contour[(i + 1) % contour.size()], radius))
	return edge


func _rectangle(origin: Vector2, size: Vector2) -> PackedVector2Array:
	return PackedVector2Array([origin, origin + Vector2(size.x, 0),
		origin + size, origin + Vector2(0, size.y)])


func _rect_surface(label: String, art: Texture2D, origin: Vector2, size: Vector2) -> void:
	_surface(label, art, _rectangle(origin, size), {})


func _surface(label: String, art: Texture2D, contour: PackedVector2Array, row: Dictionary) -> Polygon2D:
	var layer := Polygon2D.new()
	layer.name = label
	layer.texture = art
	layer.polygon = contour
	layer.uv = contour
	layer.antialiased = false
	if row.has("phase"):
		layer.texture_offset = points([row["phase"]])[0]
	if row.has("feather") and contour.size() <= 32:
		var blend := ShaderMaterial.new()
		blend.shader = BLEND
		var vertices := contour.duplicate()
		vertices.resize(32)
		blend.set_shader_parameter("contour", vertices)
		blend.set_shader_parameter("vertex_count", contour.size())
		blend.set_shader_parameter("width_px", float(row["feather"]))
		layer.material = blend
	add_child(layer)
	return layer
