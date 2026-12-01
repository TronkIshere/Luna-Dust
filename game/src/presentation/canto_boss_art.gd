class_name CantoBossArt
extends Node2D
## Plays the approved transparent cels against the current formation and the live arena.

const DIRECTORY := "res://assets/art/phase65/boss_skills/"
const BOSS_ANCHOR := Vector2(502.0, 262.0)
const SLOT_X := [278.0, 214.0, 150.0, 86.0]
const PHASE_CELL := Vector2(256, 224)
const ARENA_BOSS_BOUNDS := Vector2(126, 110)
const CLOSEUP_BOSS_BOUNDS := Vector2(172, 124)
static var _manifest: Dictionary = {}

var sheets: Dictionary = {}
var cel := 0
var floor_y := 0.0
var body_scale := 1.0
var boss_x := 0.0
var map_x: Array[Vector2] = []
var timeline_layer := "front"


static func catalog() -> Dictionary:
	if _manifest.is_empty():
		_manifest = JSON.parse_string(FileAccess.get_file_as_string(DIRECTORY + "manifest.json"))
	return _manifest


static func clip(skill: String) -> Dictionary:
	return catalog()["skills"].get(skill, {})


static func phase_clip(skill: String, boss: String) -> Dictionary:
	return catalog()["characters"].get(boss, {}).get("transitions", {}).get(skill, {})


static func idle(phase: int) -> StringName:
	return StringName("boss_idle_%d" % phase)


static func limit_boss_scale(sprite: AnimatedSprite2D, baseline_scale: float, bounds: Vector2) -> float:
	# Size every form against the approved third-form framing.
	var texture := sprite.sprite_frames.get_frame_texture(idle(3), 0)
	var extent := Vector2(CharacterArt.silhouette(texture).size)
	return minf(baseline_scale, minf(bounds.x / extent.x, bounds.y / extent.y))


static func add_poses(frames: SpriteFrames, boss: String) -> void:
	var record: Dictionary = catalog()["characters"].get(boss, {})
	if record.is_empty():
		return
	var texture := load(DIRECTORY + record["idle"]) as Texture2D
	for phase in range(1, 4):
		var name := idle(phase)
		frames.add_animation(name)
		frames.add_frame(name, _tile(texture, phase - 1, 3))
	for id: String in record["transitions"]:
		var info: Dictionary = record["transitions"][id]
		var name := StringName(id.trim_prefix("canto1:"))
		frames.add_animation(name)
		frames.set_animation_speed(name, 10.0)
		frames.set_animation_loop(name, false)
		var sheet := load(DIRECTORY + info["file"]) as Texture2D
		for frame in range(16):
			frames.add_frame(name, _tile(sheet, frame, 4))


static func _tile(texture: Texture2D, frame: int, columns: int) -> AtlasTexture:
	var cell := AtlasTexture.new()
	cell.atlas = texture
	cell.region = Rect2(Vector2(frame % columns, floori(float(frame) / columns)) * PHASE_CELL, PHASE_CELL)
	cell.filter_clip = true
	return cell


func configure(layers: Dictionary, actor: AnimatedSprite2D, source: Array,
		dest: Array[float], layer: String, cinematic: bool) -> void:
	timeline_layer = layer
	var feet := actor.position if cinematic else actor.global_position + Vector2(0, 34)
	boss_x = feet.x
	floor_y = feet.y
	# Arena bosses share the same registered 128,202 ground anchor as the source art.
	body_scale = actor.scale.x
	texture_filter = CanvasItem.TEXTURE_FILTER_NEAREST
	for side: String in layers:
		if side == layer or side == "body" and layer == "front":
			var item: Dictionary = layers[side].duplicate()
			item["texture"] = load(DIRECTORY + item["file"]) as Texture2D
			sheets[side] = item
	var pairs: Array[Vector2] = []
	var mapped: Array[float] = dest.duplicate()
	mapped.sort()
	mapped.reverse()
	for i in range(mini(source.size(), mapped.size())):
		pairs.append(Vector2(SLOT_X[int(source[i]) - 1], mapped[i]))
	pairs.sort_custom(func(a: Vector2, b: Vector2) -> bool: return a.x < b.x)
	if pairs.is_empty():
		pairs.append(Vector2(SLOT_X[0], RankedArena.rank_x("party", 1)))
	pairs.append(Vector2(BOSS_ANCHOR.x, boss_x))
	pairs.push_front(Vector2(-64, pairs[0].y - (pairs[0].x + 64.0)))
	pairs.append(Vector2(704, boss_x + (704.0 - BOSS_ANCHOR.x) * body_scale))
	map_x = pairs
	if cinematic:
		z_index = 2 if layer == "behind" else 6
	else:
		z_index = 0 if layer == "behind" else 2


func show_cel(value: float) -> void:
	cel = floori(value)
	queue_redraw()


func _draw() -> void:
	for kind: String in ["body", timeline_layer]:
		if not sheets.has(kind):
			continue
		var item: Dictionary = sheets[kind]
		var columns := int(item["columns"])
		var index := clampi(cel, 0, int(item["frameCount"]) - 1)
		var size := Vector2(float(item["cell"][0]), float(item["cell"][1]))
		var region := Vector2(index % columns, floori(float(index) / columns)) * size
		var at := Vector2(float(item["origin"][0]), float(item["origin"][1]))
		var image: Texture2D = item["texture"]
		var top := floor_y + (at.y - BOSS_ANCHOR.y) * body_scale
		if kind == "body":
			var x := boss_x + (at.x - BOSS_ANCHOR.x) * body_scale
			draw_texture_rect_region(image, Rect2(Vector2(x, top), size * body_scale), Rect2(region, size))
			continue
		for i in range(map_x.size() - 1):
			var a := map_x[i]
			var b := map_x[i + 1]
			var left := maxf(a.x, at.x)
			var right := minf(b.x, at.x + size.x)
			if right <= left:
				continue
			var x1 := lerpf(a.y, b.y, inverse_lerp(a.x, b.x, left))
			var x2 := lerpf(a.y, b.y, inverse_lerp(a.x, b.x, right))
			if x2 <= x1:
				continue
			draw_texture_rect_region(image, Rect2(x1, top, x2 - x1, size.y * body_scale),
				Rect2(region.x + left - at.x, region.y, right - left, size.y))
