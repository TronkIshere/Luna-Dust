class_name CantoTerrain
extends Node2D
## Continuous terrain assembled at native scale from independent material patches.

const MATERIALS := "res://assets/art/environment/canto_v3/"
const BLEND := preload("res://src/exploration/terrain_blend.gdshader")

static func texture_for(id: String) -> Texture2D:
	var path := MATERIALS.path_join(id + ".png")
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
	_surface("Base", base, PackedVector2Array([Vector2.ZERO, Vector2(size.x, 0), size, Vector2(0, size.y)]), {})
	for row: Dictionary in profile.get("surfaces", []):
		var art := texture_for(row["material"])
		var contour := points(row["contour"])
		if art == null or Geometry2D.triangulate_polygon(contour).is_empty():
			push_warning("Invalid terrain surface: " + row["name"])
			return false
		_surface(row["name"], art, contour, row)
	return true


## Assembles the Golden Tidecaves chamber from the actual projected walk grid.
## Runs share UVs across rows; a socket only opens when the authority supplies it.
func build_tidal_pool(rows: Array, doors: Dictionary, tile_px: int) -> bool:
	var width: int = rows[0].length()
	var extent := Vector2(width, rows.size()) * tile_px
	var materials := {
		"stone": texture_for("cliff_face"), "cap": texture_for("basalt"),
		"pool": texture_for("wash"), "water": texture_for("deep_water"),
		"threshold": texture_for("footpath"),
	}
	if materials.values().has(null) or not build(extent, {"base": "damp_rock"}):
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
		var start := 0
		for x in range(width + 1):
			if x < width and not sockets.has(Vector2i(x, y)) and (x == start or line[x] == line[start]):
				continue
			if start < x:
				var label := "%d_%d" % [start, y]
				var position := Vector2(start, y) * tile_px
				var size := Vector2(x - start, 1) * tile_px
				match line[start]:
					"#":
						_rect_surface("Face_" + label, materials["stone"], position, size)
						_rect_surface("Cap_" + label, materials["cap"], position, Vector2(size.x, 5))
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
		_surface("Pool_%d" % i, materials["water"], edge, {}).z_index = -1
	get_node("Base").z_index = -2
	return true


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


func _bevel(contour: PackedVector2Array) -> PackedVector2Array:
	var edge := PackedVector2Array()
	for i in contour.size():
		var corner := contour[i]
		edge.append(corner.move_toward(contour[i - 1], 5.0))
		edge.append(corner.move_toward(contour[(i + 1) % contour.size()], 5.0))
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
