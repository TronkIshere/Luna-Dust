class_name DescentGateArt
extends RefCounted
## Room plates and floor footprints from production/descent-gate-v3.zip.

const PATH := "res://assets/art/environment/descent_gate/"
const DUST_VEIN_PREFIX := "luna_dust_vein_"
const DUST_STRIKES := 8
const ROOMS := {
	"gate": "gate", "canto1:ossuary.a1": "gate",
	"canto1:ossuary.p1": "chapel-vigil", "canto1:ossuary.p2": "chapel",
	"canto1:ossuary.p3": "roots", "canto1:ossuary.p4": "chapel",
	"canto1:ossuary.p5": "chapel-reliquary", "canto1:ossuary.p6": "roots",
}
const ORDER := ["west", "east", "north", "south"]
const INWARD := {"west": Vector2.RIGHT, "east": Vector2.LEFT, "north": Vector2.DOWN, "south": Vector2.UP}

static var _geometry: Dictionary = JSON.parse_string(FileAccess.get_file_as_string(
	"res://assets/maps/descent_gate.json"))
static var _vein_frames: SpriteFrames


static func is_dust_vein(id: String) -> bool:
	return id.begins_with(DUST_VEIN_PREFIX)


static func geometry(template: String, exits: Array, match_directions := false) -> Dictionary:
	var id: String = ROOMS.get(template, "")
	var room: Dictionary = _geometry.get(id, {})
	if room.is_empty() or exits.size() != room["doors"].size():
		return {}
	var physical: Array = room["doors"].keys()
	if match_directions and not exits.all(func(id: String) -> bool: return id in physical):
		return {}
	var doors := {}
	var arrival := {}
	for logical: String in ORDER:
		if logical not in exits:
			continue
		var side: String = logical if match_directions else physical.pop_front()
		doors[logical] = _point(room["doors"][side])
		arrival[logical] = doors[logical] + INWARD[side] * 16.0
	return {"art": id, "floor": Rect2(Vector2.ZERO, _point(room["size"])),
		"spawn": _point(room["spawn"]), "doors": doors, "arrival": arrival,
		"blocks": room["blocks"].map(func(rect: Array) -> Rect2:
			return Rect2(rect[0], rect[1], rect[2], rect[3])),
		"polygons": room["polygons"].map(func(poly: Array) -> PackedVector2Array:
			return PackedVector2Array(poly.map(_point)))}


static func make_layers(id: String) -> Node2D:
	var room := Node2D.new()
	room.name = "Descent_" + id
	room.scale = Vector2.ONE * 0.5
	room.texture_filter = CanvasItem.TEXTURE_FILTER_NEAREST
	for layer in ["", "_foreground"]:
		var plate := Sprite2D.new()
		plate.centered = false
		plate.texture = load(PATH + id + layer + ".png")
		plate.z_index = 2 if layer else 0
		room.add_child(plate)
	return room


static func dust_marker(strikes: int) -> AnimatedSprite2D:
	if _vein_frames == null:
		_vein_frames = SpriteFrames.new()
		var states := [&"whole", &"chipped", &"mined"]
		for frame in states.size():
			var atlas := AtlasTexture.new()
			atlas.atlas = preload(PATH + "moon_vein.png")
			atlas.region = Rect2(frame * 56, 0, 56, 48)
			atlas.filter_clip = true
			_vein_frames.add_animation(states[frame])
			_vein_frames.add_frame(states[frame], atlas)
	var marker := AnimatedSprite2D.new()
	marker.sprite_frames = _vein_frames
	marker.texture_filter = CanvasItem.TEXTURE_FILTER_NEAREST
	marker.offset.y = -24.0
	marker.scale = Vector2.ONE * 0.5
	marker.play(&"mined" if strikes >= DUST_STRIKES else (&"chipped" if strikes >= 4 else &"whole"))
	if strikes < DUST_STRIKES:
		var light := PointLight2D.new()
		SceneLighting.configure_point(light, Vector2(0, -22), 98, false)
		light.color = SceneLighting.source_colour("crystal")
		light.energy = 0.58 - strikes * 0.043
		marker.add_child(light)
	return marker


static func _point(values: Array) -> Vector2:
	return Vector2(values[0], values[1])
