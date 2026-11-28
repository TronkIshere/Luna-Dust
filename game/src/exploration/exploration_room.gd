class_name ExplorationRoom
extends Node2D
## Applies the projected room after a session response. Walking is local presentation.

signal move_requested(command: Dictionary)
## The party struck the foe first ("party") or the foe caught the party ("enemy").
signal encounter_requested(initiative: String)

const TILE := 16
const WALK_SPEED := 76.0
const FOE_SPEED := 64.0
const STRIKE_REACH := 28.0
const CAUGHT_REACH := 13.0
const RUN_SPEED := 123.0
const LANTERN_DIAMETER := 192.0
const LAYOUT_PATH := "res://assets/maps/slice_rooms.json"
const SEEDED := preload("res://src/exploration/canto_dungeon_room.gd")
const TERRAIN := preload("res://src/exploration/canto_terrain.gd")
const PROJECTION := preload("res://src/exploration/exploration_projection.gd")
const RISING_DUST := preload("res://src/exploration/rising_dust.gd")
const FOG_SHADER := preload("res://src/exploration/room_fog.gdshader")
const FOE_MAP := preload("res://assets/slice/foe_map.tres")
const RUINS_HALL_MAP := preload("res://scenes/ruins_hall_map.tscn")
const TIDECAVE_TEMPLATES := ["tidecaves_tunnel", "tidecaves_pool", "tidecaves_grotto"]
const RUINS_TEMPLATES := [
	"gate", "hall", "vault", "cistern", "ossuary", "cloister", "cellar", "reliquary", "marker_shrine",
	"rope_lift", "escape_stairs", "sealed_crypt", "locked_warden", "behind_the_wall", "forgotten_niche",
]
# Bounds and ground-level footprints in the existing 288×176 room coordinates.
const HALL_FLOOR := Rect2(12, 40, 264, 129)
const HALL_BLOCKS := [
	Rect2(80, 77, 18, 7), Rect2(187, 117, 19, 12),
	Rect2(12, 155, 52, 14), Rect2(225, 151, 51, 18),
]
const OPPOSITE := {"north": "south", "south": "north", "east": "west", "west": "east"}
const INWARD := {"north": Vector2i(0, 1), "south": Vector2i(0, -1), "east": Vector2i(-1, 0), "west": Vector2i(1, 0)}
# Ambient, local lantern energy, fog radius in pixels, fog opacity.
const LIGHT_PROFILES := {
	"bright": Vector4(0.78, 0.56, 200.0, 0.08),
	"dim": Vector4(0.53, 0.74, 111.0, 0.22),
	"dark": Vector4(0.36, 0.93, 75.0, 0.42),
	"pitch": Vector4(0.23, 1.08, 48.0, 0.63),
}

@onready var tiles: TileMapLayer = $Tiles
@onready var player: Node2D = $Player
@onready var sprite: AnimatedSprite2D = $Player/Sprite
@onready var camera: Camera2D = $Camera
@onready var lantern: PointLight2D = $Player/Lantern
@onready var ambient: CanvasModulate = $Ambient
@onready var fog: ColorRect = $Fog

var _layouts: Dictionary = {}
var _rows: Array = []
var _doors: Dictionary = {}
var _available: Array = []
var _room_id := ""
var _last_door := ""
var _exited := ""
var _foe := AnimatedSprite2D.new()
var _foe_alert := false
## Automated drivers send their own approach commands, so the real-time chase is off for them.
var chase_enabled := true
var _pending := false
var _dark := false
var _brightness := 1.0
var _light_band := ""
var _template := ""
var _fog_material := ShaderMaterial.new()
var _legacy_frames: SpriteFrames
var _approved_map := false
var _walk_clip := &"walk_S"
var _hall_art: Node2D
var _ruins_tiles: TileSet
var _tide_tiles: TileSet
var _tidal_pool: CantoTerrain
var _seeded_spec: Dictionary = {}
var _room_seed := 0
var _fissure := RISING_DUST.new()
var _tide_cells := {}
var _legacy_tiles: TileSet
var _authored_maps: Dictionary[String, Node2D] = {}
var _painted_id := ""
var _geometry: Dictionary = {}
var _occluders := Node2D.new()
var _crystal := PointLight2D.new()


func _ready() -> void:
	_legacy_frames = sprite.sprite_frames
	_occluders.name = "RoomOccluders"
	add_child(_occluders)
	SceneLighting.configure_point(lantern, Vector2(0, -14), LANTERN_DIAMETER, true)
	lantern.color = SceneLighting.source_colour("lamp")
	SceneLighting.configure_point(_crystal, Vector2.ZERO, 176.0, true)
	_crystal.color = SceneLighting.source_colour("crystal")
	_crystal.hide()
	add_child(_crystal)
	SceneLighting.actor_shadow(sprite, _legacy_frames.get_frame_texture(&"idle", 0))
	var parsed: Variant = JSON.parse_string(FileAccess.get_file_as_string(LAYOUT_PATH))
	if parsed is Dictionary:
		_layouts = parsed
	_legacy_tiles = _build_tiles()
	tiles.tile_set = _legacy_tiles
	_hall_art = RUINS_HALL_MAP.instantiate()
	_hall_art.hide()
	add_child(_hall_art)
	move_child(_hall_art, player.get_index())
	_fissure.hide()
	_fissure.position = Vector2(150, 102)
	add_child(_fissure)
	move_child(_fissure, player.get_index())
	_fog_material.shader = FOG_SHADER
	fog.material = _fog_material
	# The room's unresolved encounter, drawn above the fog so "Engage" always has a visible foe.
	_foe.sprite_frames = FOE_MAP
	_foe.offset = Vector2(0, -18)
	_foe.z_index = 2
	_foe.flip_h = true
	_foe.hide()
	add_child(_foe)


func present(view: Dictionary) -> Error:
	if view.get("type") != "exploration" or not view.get("room_id") is String or not view.get("exits") is Array:
		return ERR_INVALID_DATA
	var room_id: String = view["room_id"]
	if view.has("expedition"):
		if not PROJECTION.valid(view):
			return ERR_INVALID_DATA
		return _present_expedition(room_id, view["exits"], view["expedition"])
	if not _layouts.has(room_id):
		return ERR_DOES_NOT_EXIST
	var room: Dictionary = _layouts[room_id]
	for exit_id: Variant in view["exits"]:
		if not room["doors"].has(exit_id):
			return ERR_INVALID_DATA
	_available = view["exits"].duplicate()
	_pending = false
	_clear_tidal_pool()
	_show_room_art(room_id, view["exits"], false)
	if _room_id == room_id and _light_band.is_empty():
		return OK
	_light_band = ""
	_template = ""
	fog.hide()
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


func display_light_band() -> String:
	return _light_band


func is_ruins_hall() -> bool:
	return (_template if not _template.is_empty() else _room_id) == "hall"


func _present_expedition(room_id: String, exits: Array, data: Dictionary) -> Error:
	var seeded: bool = data.has("room_seed")
	var seed := int(data.get("room_seed", 0))
	var entered: bool = _room_id != room_id or _light_band.is_empty() or _template != data["room_template"] \
		or seeded != (not _seeded_spec.is_empty()) or seed != _room_seed
	var room: Dictionary
	if seeded:
		if not SEEDED.supports(data["room_template"]):
			return ERR_INVALID_DATA
		if entered or exits.size() != _doors.size() or not exits.all(func(id: String) -> bool: return _doors.has(id)):
			_seeded_spec = SEEDED.new().build(data["room_template"], seed, exits)
		room = _seeded_spec
	else:
		_seeded_spec = {}
		room = _projected_layout(data["room_template"], exits)
	if room.is_empty():
		return ERR_DOES_NOT_EXIST
	_room_seed = seed
	set_map_character(data["party"][0]["id"])
	var art_changed := _show_room_art(data["room_template"], exits)
	if entered or _doors != room["doors"] or art_changed:
		_clear_tidal_pool()
		_rows = room["rows"]
		_doors = room["doors"]
		if seeded:
			tiles.clear()
			_build_seeded_room(room, data["room_template"])
			_update_occluders()
		else:
			_repaint()
		if not seeded and data["room_template"] == "tidecaves_pool":
			_tidal_pool = TERRAIN.new()
			if _tidal_pool.build_tidal_pool(_rows, _doors, TILE):
				_tidal_pool.name = "TidalPoolTerrain"
				_tidal_pool.z_index = -1
				add_child(_tidal_pool)
				tiles.hide()
			else:
				_clear_tidal_pool()
				tiles.show()
		var width: String = _rows[0]
		fog.size = Vector2(width.length(), _rows.size()) * TILE
		_fog_material.set_shader_parameter("chamber_size", fog.size)
	if seeded:
		tiles.hide()
	if entered:
		_last_door = ""
		player.position = _entry_position(room)
	elif art_changed and not _can_walk(player.position):
		player.position = _spawn_position(room)
	var engaged: bool = data["feature"] == "encounter" and "approach" in data["actions"]
	if not _painted_id.is_empty():
		var cue := _authored_maps[_painted_id].get_node_or_null("BossRoomCue") as PointLight2D
		if cue != null:
			cue.enabled = SceneLighting.enabled
			cue.energy = 0.13 if data["feature"] == "none" else 0.48
	_fissure.set("settled", data["room_template"] == "boss_tidewarden_grotto" and data["feature"] == "none")
	if entered or not _foe.visible or art_changed:
		var spawn := _spawn_position(room)
		var toward_wall := spawn + Vector2(64, 0)
		_foe.position = toward_wall if not _geometry.is_empty() and _can_walk(toward_wall) else spawn
		_foe_alert = false
	_foe.visible = engaged
	var foe_type := str(data.get("foe_type_id", ""))
	var art := PlaceholderArt.enemy_frames(foe_type, false)
	var frames: SpriteFrames = art if art else FOE_MAP
	if _foe.sprite_frames != frames:
		_foe.sprite_frames = frames
		_foe.flip_h = art == null
		if art == null:
			_foe.scale = Vector2.ONE
			_foe.offset = Vector2(0, -18)
	if engaged and art != null:
		var scale_multiplier := CharacterArt.MAP_BOSS_SCALE if PlaceholderArt.is_boss(foe_type) else 1.0
		CharacterArt.place_sprite(_foe, frames.get_frame_texture(&"idle", 0),
			CharacterArt.map_extent() * scale_multiplier, 0.0)
	if engaged and not _foe_alert:
		_foe.play(&"idle")
	if engaged:
		SceneLighting.actor_shadow(_foe, frames.get_frame_texture(&"idle", 0))
	_room_id = room_id
	_template = data["room_template"]
	_light_band = data["light_band"]
	_available = exits.duplicate() if "move" in data["actions"] else []
	_pending = false
	_update_camera()
	_update_light()
	return OK


## Enter beside the door that leads back to the previous room, or at the template spawn on the first room.
func _entry_position(room: Dictionary) -> Vector2:
	var entry: String = OPPOSITE.get(_exited, "")
	_exited = ""
	if not room["doors"].has(entry):
		return _spawn_position(room)
	var inside := _door_position(entry) + Vector2(INWARD[entry]) * TILE
	return inside if _can_walk(inside) else _spawn_position(room)


func _build_seeded_room(room: Dictionary, template: String) -> void:
	_tidal_pool = TERRAIN.new()
	var style := "tide" if room["tide"] else "ruin"
	_tidal_pool.build_tidal_pool(room["pavement"], _doors, TILE, style, room["phase"])
	_tidal_pool.name = "SeededRoom"
	_tidal_pool.z_index = -1
	add_child(_tidal_pool)
	for entry: Dictionary in room["props"]:
		var texture := CantoMap.module_texture("props", entry["asset"])
		if template in ["canto1:moonwatch_dial", "canto1:tide_gauge"] and entry == room["props"][0]:
			texture = preload("res://assets/art/environment/canto_mmo/waymarker.png")
		if texture == null:
			continue
		var prop := Sprite2D.new()
		prop.texture = texture
		prop.texture_filter = CanvasItem.TEXTURE_FILTER_NEAREST
		var footprint: Vector2i = entry["cell"]
		prop.position = Vector2(footprint) * TILE + Vector2(TILE / 2.0, TILE - 2.0)
		prop.scale = Vector2.ONE * minf(0.9, 25.0 / texture.get_width())
		prop.offset.y = -texture.get_height() / 2.0
		_tidal_pool.add_child(prop)
		var contact := Rect2(prop.position - Vector2(6, 3), Vector2(12, 4))
		_tidal_pool.add_child(SceneLighting.occluder(contact))
	var landmarks := {
		"canto1:ossuary_vault": "expedition_3", "canto1:moonwatch_dial": "expedition_2",
		"canto1:tide_gauge": "expedition_1", "canto1:tidewarden_seep": "expedition_4",
	}
	if landmarks.has(template):
		var frontier := TERRAIN.texture_for("world_" + landmarks[template])
		if frontier != null:
			var ledge := Sprite2D.new()
			ledge.texture = frontier
			ledge.name = "RegionalLandmark"
			ledge.texture_filter = CanvasItem.TEXTURE_FILTER_NEAREST
			ledge.scale = Vector2.ONE * (124.0 / frontier.get_width())
			var center := Vector2i((_rows[0] as String).length() / 2, _rows.size() / 2)
			var x := clampi(center.x + 4, 4, (_rows[0] as String).length() - 5)
			var edge_y := 1
			while edge_y < center.y and String(_rows[edge_y])[x] == "#":
				edge_y += 1
			ledge.position = Vector2(x * TILE, edge_y * TILE + 5)
			ledge.offset.y = -frontier.get_height() * 0.5
			_tidal_pool.add_child(ledge)
	var annex: Rect2i = room.get("annex", Rect2i())
	if annex.has_area():
		var divider := TERRAIN.texture_for("world_expedition_1" if room["tide"] else "world_expedition_2")
		var apse := Sprite2D.new()
		apse.name = room["annex_id"]
		apse.texture = divider
		apse.texture_filter = CanvasItem.TEXTURE_FILTER_NEAREST
		apse.scale = Vector2.ONE * (annex.size.x * TILE * 0.75 / divider.get_width())
		apse.position = Vector2(annex.get_center().x * TILE + TILE / 2.0, annex.position.y * TILE + 6)
		apse.offset.y = -divider.get_height() * 0.5
		_tidal_pool.add_child(apse)
	var accents: Dictionary = {"canto1:ruin_refuge": Color("#d9a441"), "canto1:tide_workshop": Color("#8fc7c4"),
		"canto1:moonwatch_dial": Color("#8fa3a8"), "canto1:tide_gauge": Color("#8fc7c4")}
	if accents.has(template):
		var point := PointLight2D.new()
		var accent_position := _tile_center(room["spawn"]) + Vector2(16, -24)
		if not room["props"].is_empty():
			var focus: Vector2i = room["props"][0]["cell"]
			accent_position = Vector2(focus) * TILE + Vector2(8, -2)
		SceneLighting.configure_point(point, accent_position, 112.0, true)
		point.color = accents[template]
		point.energy = 0.45
		_tidal_pool.add_child(point)
		if template in ["canto1:ruin_refuge", "canto1:tide_workshop"]:
			_room_flame(point.position)
	_fissure.visible = template == "canto1:tidewarden_seep"
	_fissure.set_process(_fissure.visible)
	if _fissure.visible:
		_fissure.position = _tile_center(room["spawn"]) + Vector2(32, -16)


func _room_flame(at: Vector2) -> void:
	var frames := SpriteFrames.new()
	frames.add_frame(&"default", preload("res://assets/art/environment/canto_mmo/flame_1.png"))
	frames.add_frame(&"default", preload("res://assets/art/environment/canto_mmo/flame_2.png"))
	frames.add_frame(&"default", preload("res://assets/art/environment/canto_mmo/flame_3.png"))
	frames.set_animation_speed(&"default", 4.0)
	var flame := AnimatedSprite2D.new()
	flame.position = at
	flame.sprite_frames = frames
	_tidal_pool.add_child(flame)
	if not GameSettings.value("flicker_reduction"):
		flame.play()


func _spawn_position(room: Dictionary) -> Vector2:
	return _tile_center(room["spawn"]) if _geometry.is_empty() else _geometry["spawn"]


func _door_position(exit: String) -> Vector2:
	return _tile_center(_doors[exit]) if _geometry.is_empty() else _geometry["doors"][exit]


func combat_stage_id(fighters: Array) -> String:
	var template := _template if not _template.is_empty() else _room_id
	if _painted_id == "prologue_ruin":
		template = _painted_id
	if SEEDED.supports(template):
		match template.trim_prefix("canto1:"):
			"tide_mouth", "tide_channel", "tide_escape":
				template = "tidecaves_tunnel"
			"tide_basin", "tide_gauge", "tide_shelf":
				template = "tidecaves_pool"
			"tide_workshop", "tide_chamber", "tidewarden_seep":
				template = "tidecaves_grotto"
			"ruin_collapse", "ruin_escape":
				template = "ruins_corridor"
			"ruin_reliquary", "moonwatch_dial":
				template = "ruins_shrine"
			_:
				template = "hall"
	return RuinsArt.combat_id(template, fighters)


func _projected_layout(template: String, exits: Array) -> Dictionary:
	var fallback := "crypt" if template in ["vault", "ossuary", "sealed_crypt", "locked_warden", "behind_the_wall", "forgotten_niche"] else "hall"
	var source: Dictionary = _layouts.get(template, _layouts.get(fallback, {}))
	if source.is_empty():
		return {}
	var rows: Array = source["rows"].duplicate()
	for i in range(rows.size()):
		rows[i] = (rows[i] as String).replace("+", ".")
	var first: String = rows[0]
	var center_x := floori(first.length() * 0.5)
	var center_y := floori(rows.size() * 0.5)
	var cells := {
		"north": [center_x, 1], "east": [first.length() - 2, center_y],
		"south": [center_x, rows.size() - 2], "west": [1, center_y],
	}
	var doors := {}
	for exit_id: String in exits:
		var cell: Array = cells[exit_id]
		var row: String = rows[cell[1]]
		rows[cell[1]] = row.substr(0, cell[0]) + "+" + row.substr(cell[0] + 1)
		doors[exit_id] = cell
	return {"rows": rows, "doors": doors, "spawn": source["spawn"]}


func reset_room() -> void:
	_room_id = ""
	_template = ""
	_seeded_spec = {}
	_room_seed = 0
	_light_band = ""
	_last_door = ""
	_exited = ""
	_foe.hide()
	_crystal.hide()
	_clear_occluders()

	_clear_tidal_pool()
	_show_room_art("", [])
	_available.clear()
	_pending = false
	set_map_character("")


func set_map_character(unit_id: String) -> void:
	var frames := CharacterArt.frames(unit_id, false)
	var selected := frames if frames != null else _legacy_frames
	if sprite.sprite_frames == selected:
		return
	sprite.sprite_frames = selected
	_approved_map = frames != null
	_walk_clip = &"walk_S"
	if _approved_map:
		CharacterArt.place_map(sprite)
	else:
		sprite.texture_filter = CanvasItem.TEXTURE_FILTER_PARENT_NODE
		sprite.scale = Vector2.ONE
		sprite.offset = Vector2(0, -18)
	_idle_player()
	var rest := selected.get_frame_texture(&"walk_S" if _approved_map else &"idle", 0)
	SceneLighting.actor_shadow(sprite, null if selected == CharacterArt.AWAKENED_MAP else rest)


func _idle_player() -> void:
	if _approved_map:
		sprite.animation = _walk_clip
		sprite.pause()
		sprite.set_frame_and_progress(0, 0.0)
	else:
		sprite.play(&"idle")


func reject_move() -> void:
	_pending = false
	_exited = ""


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
		_idle_player()
	elif _approved_map:
		_walk_clip = CharacterArt.walk_clip(direction)
		sprite.play(_walk_clip, RUN_SPEED / WALK_SPEED if running else 1.0)
	else:
		var facing: String
		if absf(direction.x) > absf(direction.y):
			facing = "right" if direction.x > 0.0 else "left"
		else:
			facing = "down" if direction.y > 0.0 else "up"
		sprite.play(StringName(("run_" if running else "walk_") + facing))
	_update_camera()
	_update_foe(delta)
	_check_door()


## The foe sees the party inside the party's own light, then chases. Touching decides who strikes first.
func _update_foe(delta: float) -> void:
	if not _foe.visible or _pending or not chase_enabled:
		return
	var distance := player.position.distance_to(_foe.position)
	if Input.is_action_just_pressed("strike") and distance <= STRIKE_REACH:
		_engage("party")
		return
	var sight: float = LIGHT_PROFILES.get(_light_band, Vector4(0, 0, 120.0, 0)).z + 16.0
	_foe_alert = _foe_alert or distance <= sight
	if not _foe_alert:
		return
	if distance <= CAUGHT_REACH:
		_engage("enemy")
		return
	if _foe.sprite_frames.has_animation(&"shudder"):
		_foe.play(&"shudder")
		return
	var step := (player.position - _foe.position).normalized() * FOE_SPEED * delta
	var previous := _foe.position
	for axis: Vector2 in [Vector2(step.x, 0), Vector2(0, step.y)]:
		if _can_walk(_foe.position + axis):
			_foe.position += axis
	_foe.flip_h = false
	if _foe.sprite_frames.has_animation(&"walk_S"):
		var motion := _foe.position - previous
		if motion.is_zero_approx():
			_foe.pause()
		else:
			_foe.play(CharacterArt.walk_clip(motion, _foe.sprite_frames))
		return
	var walk := &"walk_left" if step.x < 0.0 else &"walk_right"
	_foe.play(walk if _foe.sprite_frames.has_animation(walk) else &"idle")


func _engage(initiative: String) -> void:
	_pending = true
	if _foe.sprite_frames.has_animation(&"attack"):
		_foe.play(&"attack")
	else:
		_foe.pause()
	_idle_player()
	encounter_requested.emit(initiative)


func _clear_tidal_pool() -> void:
	if is_instance_valid(_tidal_pool):
		_tidal_pool.free()
		_tidal_pool = null


func _repaint() -> void:
	tiles.clear()
	for row in range(_rows.size()):
		var line: String = _rows[row]
		for column in range(line.length()):
			var key := line[column]
			var coords: Vector2i
			if tiles.tile_set == _legacy_tiles:
				coords = Vector2i({".": 0, "#": 1, "O": 2, "+": 3}[key], 0)
			elif tiles.tile_set == _tide_tiles:
				coords = _tide_cells[key] if key != "." else _tide_cells[str((column * 7 + row * 13) % 4)]
			else:
				var floor_variant := (row * 13 + column * 7 + row * column) % 17
				var floor_tile := floor_variant if floor_variant < 6 else floor_variant % 4
				var index: int = {".": floor_tile, "#": 7, "O": 18, "+": floor_tile}[key]
				coords = RuinsArt.tile_coords(index)
			tiles.set_cell(Vector2i(column, row), 0, coords)
	if _ruins_tiles != null and tiles.tile_set == _ruins_tiles:
		# The trigger stays one cell inside the room. Draw the doorway in the outer wall.
		for exit: String in _doors:
			var cell: Array = _doors[exit]
			var step: Vector2i = INWARD[exit]
			var wall := Vector2i(cell[0], cell[1]) - step
			tiles.set_cell(wall, 0, RuinsArt.tile_coords(11), RuinsArt.door_transform(exit))
	_update_occluders()


func _clear_occluders() -> void:
	for child in _occluders.get_children():
		_occluders.remove_child(child)
		child.queue_free()


func _update_occluders() -> void:
	_clear_occluders()
	if _hall_art.visible or not _geometry.is_empty():
		var blocks: Array = HALL_BLOCKS if _hall_art.visible else _geometry["blocks"]
		for block: Rect2 in blocks:
			_occluders.add_child(SceneLighting.occluder(block))
		return
	var openings: Array[Vector2i] = []
	for exit: String in _doors:
		var cell: Array = _doors[exit]
		openings.append(Vector2i(cell[0], cell[1]) - Vector2i(INWARD[exit]))
	for row in range(_rows.size()):
		var line: String = _rows[row]
		var start := -1
		for column in range(line.length() + 1):
			var tile := line[column] if column < line.length() else "."
			if tile in ["#", "O"] and not Vector2i(column, row) in openings:
				if start < 0:
					start = column
			elif start >= 0:
				_occluders.add_child(SceneLighting.occluder(Rect2(start * TILE, row * TILE, (column - start) * TILE, TILE)))
				start = -1


func _can_walk(at: Vector2) -> bool:
	for corner: Vector2 in [Vector2(-4, -4), Vector2(-4, 4), Vector2(4, -4), Vector2(4, 4)]:
		var position_px := at + corner
		if _hall_art.visible:
			if not HALL_FLOOR.has_point(position_px):
				return false
			for block: Rect2 in HALL_BLOCKS:
				if block.has_point(position_px):
					return false
			continue
		if not _geometry.is_empty():
			if not (_geometry["floor"] as Rect2).has_point(position_px):
				return false
			for block: Rect2 in _geometry["blocks"]:
				if block.has_point(position_px):
					return false
			continue
		var cell := Vector2i(floori(position_px.x / TILE), floori(position_px.y / TILE))
		if cell.y < 0 or cell.y >= _rows.size():
			return false
		var row: String = _rows[cell.y]
		if cell.x < 0 or cell.x >= row.length() or row[cell.x] not in [".", "+"]:
			return false
	return true


func _show_hall_art(template: String, exits: Array) -> void:
	# The approved painting has doors at the west and east only.
	var use_art := template == "hall" and exits.size() == 2 and "east" in exits and "west" in exits
	_hall_art.visible = use_art
	tiles.visible = not use_art


func _show_room_art(template: String, exits: Array, expedition: bool = true) -> bool:
	var old_id := _painted_id
	var old_tiles := tiles.tile_set
	var was_hall := _hall_art.visible
	if not old_id.is_empty():
		_authored_maps[old_id].hide()
	_show_hall_art(template, exits)
	if template == "tidecaves_pool" and is_instance_valid(_tidal_pool):
		tiles.hide()
	_fissure.visible = template in ["tidecaves_grotto", "boss_tidewarden_grotto", "canto1:tidewarden_seep"]
	_fissure.set_process(_fissure.visible)
	if _fissure.visible and not SEEDED.supports(template):
		_fissure.position = Vector2(150, 102)
	_painted_id = RuinsArt.map_id(template, exits)
	_geometry = RuinsArt.room_geometry(_painted_id)
	if not _painted_id.is_empty():
		if not _authored_maps.has(_painted_id):
			var layer := RuinsArt.make_layers(_painted_id, false)
			add_child(layer)
			move_child(layer, player.get_index())
			_authored_maps[_painted_id] = layer
		_authored_maps[_painted_id].show()
		tiles.hide()
	if expedition and template in TIDECAVE_TEMPLATES:
		if _tide_tiles == null:
			_tide_tiles = PlaceholderArt.kit_tiles("tidecaves", Vector2i(TILE, TILE))
			var names := {"#": "wall_top", "~": "edge", "+": "door"}
			for variant in range(4):
				names[str(variant)] = "floor_%d" % variant
			for key: String in names:
				_tide_cells[key] = PlaceholderArt.kit_cell("tidecaves", "tidecaves_" + names[key])
		tiles.tile_set = _tide_tiles
	elif expedition and (template in RUINS_TEMPLATES or RuinsArt.ARENA_BY_TEMPLATE.has(template.trim_prefix("canto1:"))):
		if _ruins_tiles == null:
			_ruins_tiles = RuinsArt.tile_set(TILE)
		tiles.tile_set = _ruins_tiles
	else:
		tiles.tile_set = _legacy_tiles
	tiles.texture_filter = CanvasItem.TEXTURE_FILTER_NEAREST
	return old_id != _painted_id or old_tiles != tiles.tile_set or was_hall != _hall_art.visible


func _check_door() -> void:
	var door := ""
	for exit_id: String in _available:
		if player.position.distance_squared_to(_door_position(exit_id)) < 36.0:
			door = exit_id
			break
	if door != _last_door and not door.is_empty():
		_pending = true
		_last_door = door
		_exited = door
		_idle_player()
		move_requested.emit({"type": "move", "exit_id": door})
	else:
		_last_door = door


func _update_camera() -> void:
	var modular_ruins := _ruins_tiles != null and tiles.tile_set == _ruins_tiles
	if not _seeded_spec.is_empty():
		var extent := fog.size
		var x := clampf(player.position.x, 190.0, maxf(190.0, extent.x - 190.0)) if extent.x > 380.0 else extent.x / 2.0
		var y := clampf(player.position.y, 108.0, maxf(108.0, extent.y - 108.0)) if extent.y > 216.0 else extent.y / 2.0
		camera.position = Vector2(x + 106.0, y + 6.0).round()
	elif _hall_art.visible or not _painted_id.is_empty() or is_instance_valid(_tidal_pool) or modular_ruins:
		# Keep the room and its exits to the left of the Expedition inventory panel.
		camera.position = Vector2(232 if not _light_band.is_empty() else 144, 88)
	else:
		camera.position = player.position.round()
	if not _light_band.is_empty():
		_fog_material.set_shader_parameter("lantern_position", player.position.round())


func _update_light() -> void:
	var region := SceneLighting.region(_template if not _template.is_empty() else _room_id)
	lantern.enabled = SceneLighting.enabled
	_crystal.enabled = SceneLighting.enabled
	_crystal.visible = region == "tidecaves" and not _rows.is_empty()
	if _crystal.visible:
		_crystal.position = Vector2((_rows[0] as String).length() * TILE - 48, 66)
		_crystal.energy = 0.48 * _brightness
	if not _light_band.is_empty():
		var profile: Vector4 = LIGHT_PROFILES[_light_band]
		ambient.color = SceneLighting.ambient(Color(profile.x, profile.x, profile.x + 0.07), region, _brightness)
		lantern.energy = profile.y * _brightness
		lantern.texture_scale = LANTERN_DIAMETER / lantern.texture.get_width() * clampf(profile.z / 96.0, 0.55, 1.45)
		_fog_material.set_shader_parameter("radius", profile.z)
		_fog_material.set_shader_parameter("opacity", profile.w / _brightness)
		fog.visible = SceneLighting.enabled
		return
	var floor_light := 0.36 if _dark else 0.52
	ambient.color = SceneLighting.ambient(Color(floor_light, floor_light, floor_light + 0.06), region, _brightness)
	lantern.energy = (0.72 if _dark else 0.52) * _brightness
	lantern.texture_scale = LANTERN_DIAMETER / lantern.texture.get_width()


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
