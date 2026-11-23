class_name ExplorationRoom
extends Node2D
## Applies the projected room after a session response. Walking is local presentation.

signal move_requested(command: Dictionary)

const TILE := 16
const WALK_SPEED := 76.0
const RUN_SPEED := 123.0
const LAYOUT_PATH := "res://assets/maps/slice_rooms.json"

@onready var tiles: TileMapLayer = $Tiles
@onready var player: Node2D = $Player
@onready var sprite: AnimatedSprite2D = $Player/Sprite
@onready var camera: Camera2D = $Camera
@onready var lantern: PointLight2D = $Player/Lantern
@onready var ambient: CanvasModulate = $Ambient

var _layouts: Dictionary = {}
var _rows: Array = []
var _doors: Dictionary = {}
var _available: Array = []
var _room_id := ""
var _last_door := ""
var _pending := false
var _dark := false
var _brightness := 1.0


func _ready() -> void:
	var parsed: Variant = JSON.parse_string(FileAccess.get_file_as_string(LAYOUT_PATH))
	if parsed is Dictionary:
		_layouts = parsed
	tiles.tile_set = _build_tiles()


func present(view: Dictionary) -> Error:
	if view.get("type") != "exploration" or not view.get("room_id") is String or not view.get("exits") is Array:
		return ERR_INVALID_DATA
	var room_id: String = view["room_id"]
	if not _layouts.has(room_id):
		return ERR_DOES_NOT_EXIST
	var room: Dictionary = _layouts[room_id]
	for exit_id: Variant in view["exits"]:
		if not room["doors"].has(exit_id):
			return ERR_INVALID_DATA
	_available = view["exits"].duplicate()
	_pending = false
	if _room_id == room_id:
		return OK
	_room_id = room_id
	_rows = room["rows"]
	_doors = room["doors"]
	_dark = room["dark"]
	_last_door = ""
	_repaint()
	player.position = _tile_center(room["spawn"])
	_update_camera()
	_update_light()
	return OK


func reject_move() -> void:
	_pending = false


func set_display_brightness(value: float) -> void:
	_brightness = clampf(value, 0.5, 1.5)
	_update_light()


func _physics_process(delta: float) -> void:
	if _room_id.is_empty() or _pending:
		return

	var direction := Input.get_vector("walk_left", "walk_right", "walk_up", "walk_down")
	var running := Input.is_action_pressed("walk_run")
	var motion := direction * (RUN_SPEED if running else WALK_SPEED) * delta
	var next := player.position + Vector2(motion.x, 0)
	if _can_walk(next):
		player.position.x = next.x
	next = player.position + Vector2(0, motion.y)
	if _can_walk(next):
		player.position.y = next.y

	if direction.is_zero_approx():
		sprite.play(&"idle")
	else:
		var facing: String
		if absf(direction.x) > absf(direction.y):
			facing = "right" if direction.x > 0.0 else "left"
		else:
			facing = "down" if direction.y > 0.0 else "up"
		sprite.play(StringName(("run_" if running else "walk_") + facing))
	_update_camera()
	_check_door()


func _repaint() -> void:
	tiles.clear()
	for row in range(_rows.size()):
		var line: String = _rows[row]
		for column in range(line.length()):
			var atlas_x: int = {".": 0, "#": 1, "O": 2, "+": 3}[line[column]]
			tiles.set_cell(Vector2i(column, row), 0, Vector2i(atlas_x, 0))


func _can_walk(at: Vector2) -> bool:
	for corner: Vector2 in [Vector2(-4, -4), Vector2(-4, 4), Vector2(4, -4), Vector2(4, 4)]:
		var position_px := at + corner
		var cell := Vector2i(floori(position_px.x / TILE), floori(position_px.y / TILE))
		if cell.y < 0 or cell.y >= _rows.size():
			return false
		var row: String = _rows[cell.y]
		if cell.x < 0 or cell.x >= row.length() or row[cell.x] not in [".", "+"]:
			return false
	return true


func _check_door() -> void:
	var door := ""
	for exit_id: String in _available:
		if player.position.distance_squared_to(_tile_center(_doors[exit_id])) < 36.0:
			door = exit_id
			break
	if door != _last_door and not door.is_empty():
		_pending = true
		_last_door = door
		sprite.play(&"idle")
		move_requested.emit({"type": "move", "exit_id": door})
	else:
		_last_door = door


func _update_camera() -> void:
	camera.position = player.position.round()


func _update_light() -> void:
	var floor_light := 0.36 if _dark else 0.52
	ambient.color = Color(floor_light, floor_light, minf(1.0, floor_light + 0.06)) * Color(_brightness, _brightness, _brightness, 1.0)
	lantern.energy = (0.72 if _dark else 0.52) * _brightness


func _tile_center(cell: Array) -> Vector2:
	return Vector2(cell[0], cell[1]) * TILE + Vector2(TILE / 2.0, TILE / 2.0)


func _build_tiles() -> TileSet:
	var image := Image.create_empty(TILE * 4, TILE, false, Image.FORMAT_RGBA8)
	image.fill_rect(Rect2i(0, 0, 16, 16), Color("#3E3D49"))
	image.fill_rect(Rect2i(1, 0, 1, 16), Color("#34333F"))
	image.fill_rect(Rect2i(8, 8, 8, 1), Color("#494650"))
	image.fill_rect(Rect2i(16, 0, 16, 16), Color("#242431"))
	image.fill_rect(Rect2i(16, 0, 16, 3), Color("#5D5461"))
	image.fill_rect(Rect2i(16, 10, 16, 1), Color("#443F4D"))
	image.fill_rect(Rect2i(32, 0, 16, 16), Color("#3E3D49"))
	image.fill_rect(Rect2i(34, 1, 12, 14), Color("#292736"))
	image.fill_rect(Rect2i(35, 1, 10, 3), Color("#78707B"))
	image.fill_rect(Rect2i(48, 0, 16, 16), Color("#2C3744"))
	image.fill_rect(Rect2i(51, 7, 10, 2), Color("#729293"))
	image.fill_rect(Rect2i(48, 3, 2, 10), Color("#567078"))
	image.fill_rect(Rect2i(62, 3, 2, 10), Color("#567078"))

	var atlas := TileSetAtlasSource.new()
	atlas.texture = ImageTexture.create_from_image(image)
	atlas.texture_region_size = Vector2i(TILE, TILE)
	for column in range(4):
		atlas.create_tile(Vector2i(column, 0))
	var set := TileSet.new()
	set.tile_size = Vector2i(TILE, TILE)
	set.add_source(atlas, 0)
	return set
