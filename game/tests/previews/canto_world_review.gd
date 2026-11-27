extends Node2D
## Traversal review for the authored pack. This scene previews geometry and the
## map avatar without granting rewards or mutating campaign state.

const FIRST_ZONE := "z0_cliff_outcrop"
const OPENING_BEATS := [
	"Đi tới kiếm gỉ và nhấn E.",
	"Đến vũng nước và nhấn E để nhìn xuống.",
	"Ra mỏm nhìn biển phía nam.",
	"Theo yên đá về phía cửa đông để vào sân phế tích.",
]
const SPEED := 100.0
const VIEW := Vector2(640, 360)
const FOOTPRINT := [Vector2(-6, 0), Vector2(6, 0), Vector2(0, -4), Vector2(0, 4)]

@onready var avatar: AnimatedSprite2D = $Avatar
@onready var camera: Camera2D = $Camera2D
@onready var caption: Label = $HUD/Caption

var map: CantoMap
var facing := Vector2.DOWN
var opening: PrologueTriggers
var gear: Node2D


func _ready() -> void:
	avatar.sprite_frames = CharacterArt.frames("awakened", false)
	var script_data: Variant = CantoMap.pack_file("triggers.json")
	if not script_data is Dictionary:
		push_error("Could not load Canto I opening triggers")
		return
	opening = PrologueTriggers.new(script_data)
	_show_zone(FIRST_ZONE)
	if is_instance_valid(map):
		_handle_opening("start", "")


func _physics_process(delta: float) -> void:
	if not is_instance_valid(map):
		return
	var direction := Input.get_vector("walk_left", "walk_right", "walk_up", "walk_down")
	if map.data["zone"] == "Z0" and not opening.flags.has("FLAG_SEA_SEEN"):
		for area: String in map.areas_at(avatar.position):
			_handle_opening("enter", area)
	if direction.is_zero_approx():
		avatar.pause()
		return
	var step := direction * SPEED * delta
	_try_step(Vector2(step.x, 0))
	_try_step(Vector2(0, step.y))
	_follow_avatar()
	facing = direction
	_pose_avatar(false)
	var exit_name := map.exit_at(avatar.position)
	if exit_name.is_empty():
		return
	if map.data["zone"] == "Z0" and not map.exit_open(exit_name, opening.flags):
		return
	var door: Dictionary = map.data["exits"][exit_name]
	var destination: String = door["to"]
	if destination.begins_with("canto1:"):
		_show_zone(destination.trim_prefix("canto1:"), door["entry"])


func _unhandled_key_input(event: InputEvent) -> void:
	if not is_instance_valid(map) or map.data["zone"] != "Z0" or not event is InputEventKey:
		return
	if event.physical_keycode != KEY_E or not event.pressed or event.echo:
		return
	for target in ["sword", "puddle"]:
		if avatar.position.distance_to(map.anchor_position(target)) <= 25.0:
			_handle_opening("interact", target)
			break


func _handle_opening(kind: String, target: String) -> void:
	var event := {"on": kind, "zone": map.data["id"], "target": target}
	if opening.handle(event).is_empty():
		return
	if is_instance_valid(gear):
		gear.visible = not opening.flags.has("FLAG_GEAR")
	_caption()


func _try_step(step: Vector2) -> void:
	var at := avatar.position + step
	# On edge doors, visuals can extend outside the map but the foot origin must
	# still enter the actual authored arrival cell.
	if not map.can_walk(at):
		return
	if map.exit_at(at).is_empty() and not FOOTPRINT.all(
		func(offset: Vector2) -> bool: return map.can_walk(at + offset)
	):
		return
	avatar.position = at


func _show_zone(zone: String, entry := "") -> void:
	var next := CantoMap.new()
	var legend: Variant = CantoMap.pack_file("maps/legend.json")
	if next.build(CantoMap.pack_file("maps/%s.json" % zone), legend) != OK:
		next.free()
		push_error("Could not load authored review zone %s" % zone)
		return
	var at := next.arrival_position(entry)
	if at == Vector2.INF:
		next.free()
		push_error("No walkable arrival for %s via %s" % [zone, entry])
		return
	if is_instance_valid(map):
		remove_child(map)
		map.queue_free()
	map = next
	add_child(map)
	move_child(map, 0)
	avatar.position = at
	_follow_avatar()
	camera.reset_smoothing()
	_pose_avatar(true)
	if zone == FIRST_ZONE:
		gear = Node2D.new()
		gear.position = map.anchor_position("sword")
		for item: String in ["canto1:rusted_sword", "canto1:holed_plate"]:
			var icon := Sprite2D.new()
			icon.texture = PlaceholderArt.item_icon(item)
			icon.position.x = -10 if gear.get_child_count() == 0 else 10
			icon.scale = Vector2.ONE * 0.55
			gear.add_child(icon)
		gear.visible = not opening.flags.has("FLAG_GEAR")
		map.add_child(gear)
	_caption()


func _caption() -> void:
	var instruction := "WASD / phím mũi tên"
	if map.data["zone"] == "Z0" and not opening.fired.is_empty():
		instruction += " · " + OPENING_BEATS[mini(opening.fired.size(), OPENING_BEATS.size()) - 1]
	caption.text = "%s · %s\n%s" % [
		map.data["zone"], (map.data["id"] as String).substr((map.data["id"] as String).find("_") + 1)
			.replace("_", " ").capitalize(), instruction,
	]


func _follow_avatar() -> void:
	var extent := map.world_size()
	var half := VIEW / 2.0
	camera.position = Vector2(
		clampf(avatar.position.x, half.x, extent.x - half.x) if extent.x >= VIEW.x else extent.x / 2.0,
		clampf(avatar.position.y, half.y, extent.y - half.y) if extent.y >= VIEW.y else extent.y / 2.0,
	).round()


func _pose_avatar(still: bool) -> void:
	var clip := CharacterArt.walk_clip(facing, avatar.sprite_frames)
	avatar.play(clip)
	if still:
		avatar.set_frame_and_progress(0, 0.0)
		avatar.pause()
	CharacterArt.place_sprite(avatar, avatar.sprite_frames.get_frame_texture(clip, avatar.frame),
		CharacterArt.map_extent(), 0.0)
