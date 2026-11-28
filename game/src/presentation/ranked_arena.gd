class_name RankedArena
extends Node2D
## Fixed spatial coordinates for the four authoritative rank slots on each side.

signal fighter_selected(id: String)

const SLOT_WIDTH := 62
const ROW_Y := 135
const RUINS_ROW_OFFSET := 22.0
const RUINS_COMBAT_SCALE := 1.2
const HALL_BACKDROP := preload("res://scenes/ruins_hall_combat.tscn")
const PARTY_FRAMES := preload("res://assets/slice/scout_combat.tres")
const ENEMY_FRAMES := preload("res://assets/slice/foe_combat.tres")
const THEME := preload("res://assets/ui/ui_kit_theme.tres")
const GROUND_SHADOW := preload("res://src/presentation/combat_ground_shadow.gdshader")
const KEY_LIGHT_X := 278.0
const SHADOW_DEPTH := 0.30
const PARTY_COLORS := {
	"knight": Color(0.87, 0.91, 1.0), "rogue": Color(0.69, 0.95, 0.72),
	"barber_surgeon": Color(1.0, 0.79, 0.62), "dustreader": Color(0.81, 0.74, 1.0),
}

## GDD light bands: one light for the whole area sets its mood. Ambient tint, area light color, energy, flicker.
## Bright and dim burn warm like torchlight in a cold dungeon; dark and pitch turn ghost blue.
const LIGHT_BANDS := {
	"bright": [Color(0.8, 0.84, 0.96), "lamp", 0.85, 0.07],
	"dim": [Color(0.56, 0.62, 0.8), "lamp", 1.15, 0.08],
	"dark": [Color(0.34, 0.41, 0.63), "moon", 1.30, 0.04],
	"pitch": [Color(0.2, 0.25, 0.45), "moon", 1.50, 0.03],
}

var _entries: Dictionary = {}
var _target_ids: Array = []
var _active := ""
var _last_view: Dictionary = {}
var _ruins_backdrop: Node2D
var _ruins_stage := ""


var _ambient: CanvasModulate
var _area: PointLight2D
var _crystal: PointLight2D
var _area_energy := 0.0
var _flicker := 0.0
var _clock := 0.0


static func light_band(light: int) -> String:
	if light >= 76:
		return "bright"
	if light >= 51:
		return "dim"
	return "dark" if light >= 26 else "pitch"


## Applies the band of the authoritative light value. Brightness is the player's display setting.
func set_lighting(light: int, brightness: float) -> void:
	if _ambient == null:
		_ambient = CanvasModulate.new()
		add_child(_ambient)
		_area = _make_light(Vector2(KEY_LIGHT_X, ROW_Y - 71.0), 380.0, self, true)
		_crystal = _make_light(Vector2(482, ROW_Y - 28.0), 240.0, self, true)
		_crystal.color = SceneLighting.source_colour("crystal")
	var band: Array = LIGHT_BANDS[light_band(light)]
	var region := SceneLighting.region(_ruins_stage)
	_ambient.color = SceneLighting.ambient(band[0], region, brightness)
	_area.color = SceneLighting.source_colour(band[1])
	_area.enabled = SceneLighting.enabled
	_area_energy = float(band[2]) * brightness
	_flicker = band[3]
	_area.energy = _area_energy
	_area.position.y = ROW_Y - 71.0 + (RUINS_ROW_OFFSET if not _ruins_stage.is_empty() else 0.0)
	_crystal.visible = region == "tidecaves"
	_crystal.enabled = SceneLighting.enabled
	_crystal.energy = 0.55 * brightness
	for entry: Dictionary in _entries.values():
		var shadow: Sprite2D = entry["shadow"]
		if shadow != null:
			shadow.visible = SceneLighting.enabled


func set_ruins_stage(id: String) -> void:
	if _ruins_stage == id:
		return
	if _ruins_backdrop != null:
		remove_child(_ruins_backdrop)
		_ruins_backdrop.queue_free()
		_ruins_backdrop = null
	_ruins_stage = id
	if not id.is_empty():
		_ruins_backdrop = HALL_BACKDROP.instantiate() if id == "ruins_hall" else RuinsArt.make_layers(id, true)
		_ruins_backdrop.position.y = -10.0
		add_child(_ruins_backdrop)
	for entry: Dictionary in _entries.values():
		_update_entry(entry)
	queue_redraw()


func ambient_color() -> Color:
	return _ambient.color if _ambient != null else Color.WHITE


func area_light_color() -> Color:
	return _area.color if _area != null else Color.WHITE


func _process(delta: float) -> void:
	if _area == null:
		return
	_clock += delta
	_area.energy = SceneLighting.energy(_area_energy, _flicker, _clock)


func _make_light(at: Vector2, diameter: float, parent: Node2D, casts_shadows := false) -> PointLight2D:
	var light := PointLight2D.new()
	SceneLighting.configure_point(light, at, diameter, casts_shadows)
	parent.add_child(light)
	return light


static func rank_x(side: String, rank: int) -> float:
	return 279.0 - (rank - 1) * 68.0 if side == "party" else 361.0 + (rank - 1) * 68.0


static func footprint_center(side: String, rank: int, size: int) -> Vector2:
	return Vector2((rank_x(side, rank) + rank_x(side, rank + size - 1)) * 0.5, ROW_Y)


## Labels follow a language switch (#287): the last view is presented again.
func _notification(what: int) -> void:
	if what == NOTIFICATION_TRANSLATION_CHANGED and is_node_ready() and not _last_view.is_empty():
		present(_last_view)


func present(view: Dictionary) -> Error:
	if not view.get("combatants") is Array or not view.get("intents") is Array:
		return ERR_INVALID_DATA
	var occupied := {"party": {}, "enemy": {}}
	var live: Dictionary = {}
	for fighter: Dictionary in view["combatants"]:
		if fighter.get("dead", false):
			continue
		var id: String = fighter.get("id", "")
		var side: String = fighter.get("side", "")
		var rank := int(fighter.get("rank", 0))
		var size := int(fighter.get("rank_size", 0))
		if id.is_empty() or live.has(id) or not occupied.has(side) or size < 1 or size > 2 or rank < 1 or rank + size > 5:
			return ERR_INVALID_DATA
		for slot in range(rank, rank + size):
			if occupied[side].has(slot):
				return ERR_INVALID_DATA
			occupied[side][slot] = id
		live[id] = fighter

	_active = view.get("active_actor_id", "")
	for id: String in _entries.keys():
		if id not in live:
			_entries[id]["root"].queue_free()
			_entries.erase(id)
	for id: String in live:
		var fighter: Dictionary = live[id]
		if not _entries.has(id):
			_entries[id] = _make_entry(fighter)
		var entry: Dictionary = _entries[id]
		entry["data"] = fighter.duplicate(true)
		entry["intent"].text = ""
		_update_entry(entry)
		entry["status_fx"].sync(fighter.get("statuses", []))
	var listed: Dictionary = {}
	for intent: Dictionary in view["intents"]:
		# #240: an enemy acting last this round and first next round has two intents; show both in order.
		var id: String = intent.get("enemy_id", "")
		var before: String = _entries[id]["intent"].text if listed.has(id) and _entries.has(id) else ""
		_update_intent(intent)
		if not before.is_empty():
			_entries[id]["intent"].text = tr("ui.arena.then") % [before, _entries[id]["intent"].text]
		listed[id] = true
	set_targets(_target_ids)
	_last_view = view
	return OK


func reset() -> void:
	for entry: Dictionary in _entries.values():
		entry["root"].queue_free()
	_entries.clear()
	_target_ids.clear()
	_active = ""
	_last_view = {}


func sprites() -> Dictionary[String, AnimatedSprite2D]:
	var result: Dictionary[String, AnimatedSprite2D] = {}
	for id: String in _entries:
		result[id] = _entries[id]["sprite"]
	return result


func unit_position(id: String) -> Vector2:
	return _entries[id]["root"].position if _entries.has(id) else Vector2.ZERO


func set_targets(ids: Array) -> void:
	_target_ids = ids.duplicate()
	for id: String in _entries:
		_entries[id]["target"].visible = id in _target_ids


func show_status_tick(event: Dictionary) -> Tween:
	var entry: Dictionary = _entries.get(event["unit_id"], {})
	if event["status_id"] != "bleed" or entry.is_empty() or entry["data"].get("dead", false):
		return null
	return entry["status_fx"].show_bleed_tick()


func apply_event(event: Dictionary) -> void:
	if event["type"] == "intent_changed":
		_update_intent(event)
		return
	if event["type"] == "battle_ended":
		for actor: Dictionary in _entries.values():
			actor["status_fx"].sync([])
		_last_view = {}
		return
	var id: String = event.get("unit_id", "")
	if not _entries.has(id):
		return
	var entry: Dictionary = _entries[id]
	var fighter: Dictionary = entry["data"]
	match event["type"]:
		"status_applied", "status_tick", "status_expired":
			if not fighter.get("dead", false):
				entry["status_fx"].apply_event(event)
			return
		"hp_changed":
			fighter["hp"] = event["hp"]
		"last_breath":
			fighter["last_breath"] = true
		"last_breath_ended":
			fighter["last_breath"] = false
		"unit_died":
			fighter["last_breath"] = false
			fighter["dead"] = true
			entry["status_fx"].sync([])
			entry["intent"].text = ""
		"rank_changed":
			fighter["rank"] = event["to_rank"]
		_:
			return
	_update_entry(entry)


## The content ID art is looked up by: the enemy's type (#288), else its combat ID.
static func art_id(fighter: Dictionary) -> String:
	return str(fighter.get("type_id", fighter["id"]))


func _make_entry(fighter: Dictionary) -> Dictionary:
	var anchor := Node2D.new()
	add_child(anchor)
	var sprite := AnimatedSprite2D.new()
	sprite.set_meta(&"combat_side", fighter["side"])
	# Approved Canto I enemies already face left.
	var local_id := character_id(fighter["id"])
	if fighter["side"] == "enemy":
		if PlaceholderArt.is_boss(art_id(fighter)):
			sprite.set_meta(&"recoil_mass", 2.4)
		elif PlaceholderArt.enemy_id(art_id(fighter)) in ["canto1:shellback", "canto1:crystal_sentinel"]:
			sprite.set_meta(&"recoil_mass", 1.4)
	elif local_id.trim_prefix("canto1:").get_slice("_", 0) in ["knight", "julian"]:
		sprite.set_meta(&"recoil_mass", 1.4)
	var art := CharacterArt.frames(local_id, true) if fighter["side"] == "party" else PlaceholderArt.enemy_frames(art_id(fighter), true)
	var fallback := PARTY_FRAMES if fighter["side"] == "party" else ENEMY_FRAMES
	sprite.sprite_frames = art if art != null else fallback
	if fighter["side"] == "party" and art != null:
		sprite.set_meta(&"class_combat", true)
	sprite.flip_h = fighter["side"] == "enemy" and art == null
	if fighter["side"] == "party" and art == null:
		for role: String in PARTY_COLORS:
			if local_id.begins_with(role):
				sprite.modulate = PARTY_COLORS[role]
				break
	anchor.add_child(sprite)
	sprite.play(&"idle")
	var shadow := null if local_id.trim_prefix("canto1:").begins_with("awakened") else _make_ground_shadow(sprite)
	var status_fx := CombatStatusFx.new()
	status_fx.name = "StatusFx"
	anchor.add_child(status_fx)
	if fighter["side"] == "enemy" and art != null:
		var emission := PlaceholderArt.enemy_emission(art_id(fighter))
		if not emission.is_empty():
			var light := _make_light(Vector2(0, -9), 64.0, anchor)
			light.color = Color(emission)
			light.energy = 0.32
	var name_tag := _label(anchor, 10)
	var health := _label(anchor, 9)
	var intent := _label(anchor, 9)
	intent.add_theme_color_override("font_color", Color(1.0, 0.77, 0.45))
	var target := Button.new()
	target.flat = true
	target.theme = THEME
	target.focus_mode = Control.FOCUS_NONE
	target.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
	var outline := StyleBoxFlat.new()
	outline.bg_color = Color(0.18, 0.13, 0.08, 0.13)
	outline.set_border_width_all(1)
	outline.border_color = Color(0.85, 0.71, 0.4)
	target.add_theme_stylebox_override("normal", outline)
	target.add_theme_stylebox_override("hover", outline)
	target.add_theme_stylebox_override("pressed", outline)
	target.pressed.connect(fighter_selected.emit.bind(fighter["id"]))
	anchor.add_child(target)
	return {"root": anchor, "sprite": sprite, "shadow": shadow, "status_fx": status_fx, "name": name_tag, "health": health,
		"intent": intent, "target": target}


func _make_ground_shadow(sprite: AnimatedSprite2D) -> Sprite2D:
	if sprite.sprite_frames == CharacterArt.AWAKENED_COMBAT:
		return null
	var shadow := Sprite2D.new()
	shadow.name = "GroundShadow"
	shadow.show_behind_parent = true
	shadow.texture_filter = CanvasItem.TEXTURE_FILTER_LINEAR
	shadow.visible = SceneLighting.enabled
	var material := ShaderMaterial.new()
	material.shader = GROUND_SHADOW
	shadow.material = material
	sprite.add_child(shadow)
	var sync_frame := func() -> void:
		shadow.texture = sprite.sprite_frames.get_frame_texture(sprite.animation, sprite.frame)
		shadow.flip_h = sprite.flip_h
	sprite.frame_changed.connect(sync_frame)
	sprite.animation_changed.connect(sync_frame)
	sync_frame.call()
	return shadow


func _place_ground_shadow(shadow: Sprite2D, sprite: AnimatedSprite2D, actor_x: float) -> void:
	if shadow == null:
		return
	var rest := sprite.sprite_frames.get_frame_texture(&"idle", 0)
	var silhouette := CharacterArt.silhouette(rest)
	var feet := Vector2(0.0, sprite.offset.y + silhouette.end.y - rest.get_height() * 0.5)
	var slant := clampf((actor_x - KEY_LIGHT_X) / 500.0, -0.26, 0.26)
	var vertical := Vector2(-slant, -SHADOW_DEPTH)
	# Pin the projection to the resting foot line while the animation frame changes.
	shadow.transform = Transform2D(Vector2.RIGHT, vertical, feet - vertical * feet.y)
	shadow.offset = sprite.offset
	shadow.flip_h = sprite.flip_h
	(shadow.material as ShaderMaterial).set_shader_parameter("silhouette_height",
		Vector2(feet.y, maxf(silhouette.size.y, 1.0)))


func _update_entry(entry: Dictionary) -> void:
	var fighter: Dictionary = entry["data"]
	var width := float(SLOT_WIDTH) + (int(fighter["rank_size"]) - 1) * 68.0
	entry["root"].position = footprint_center(fighter["side"], int(fighter["rank"]), int(fighter["rank_size"]))
	if not _ruins_stage.is_empty():
		entry["root"].position.y += RUINS_ROW_OFFSET
	var sprite: AnimatedSprite2D = entry["sprite"]
	var slot_scale := 0.68 if int(fighter["rank_size"]) == 1 else 1.02
	var stage_scale := RUINS_COMBAT_SCALE if not _ruins_stage.is_empty() else 1.0
	if CharacterArt.is_combat_art(sprite):
		CharacterArt.place_combat(sprite, 90.0 * slot_scale * stage_scale, 34.0)
		sprite.set_meta(&"arena_silhouette", true)
	elif fighter["side"] == "enemy" and sprite.sprite_frames != ENEMY_FRAMES:
		var reference := CharacterArt.KNIGHT_COMBAT.get_frame_texture(&"idle", 0)
		var class_extent := CharacterArt.silhouette_extent(reference) * 90.0 * 0.68 * stage_scale / CharacterArt.COMBAT_BODY_HEIGHT
		var multiplier := CharacterArt.COMBAT_BOSS_SCALE if PlaceholderArt.is_boss(art_id(fighter)) else 1.0
		CharacterArt.place_sprite(sprite, sprite.sprite_frames.get_frame_texture(&"idle", 0),
			class_extent * multiplier, 34.0)
		sprite.set_meta(&"arena_silhouette", true)
	else:
		sprite.scale = Vector2.ONE * slot_scale
	_place_ground_shadow(entry["shadow"], sprite, entry["root"].position.x)
	entry["status_fx"].place(sprite, fighter["side"])
	if fighter["side"] == "enemy":
		if sprite.sprite_frames.has_animation(&"idle_phase_2"):
			var lower_phase := int(fighter["hp"]) * 2 <= int(fighter["max_hp"])
			var idle := &"idle_phase_2" if lower_phase else &"idle"
			sprite.set_meta(&"phase_idle", idle)
			if not fighter.get("dead", false) and sprite.animation in [&"idle", &"idle_phase_2"]:
				sprite.play(idle)
		else:
			sprite.modulate = PlaceholderArt.enemy_tint(art_id(fighter), int(fighter["hp"]), int(fighter["max_hp"]))
	var name_tag: Label = entry["name"]
	name_tag.text = short_name(fighter["id"])
	name_tag.add_theme_color_override("font_color", Color(1.0, 0.84, 0.48) if fighter["id"] == _active else Color(0.87, 0.86, 0.91))
	name_tag.tooltip_text = str(fighter["id"])
	var health: Label = entry["health"]
	health.text = tr("ui.arena.hp") % [int(fighter["hp"]), int(fighter["max_hp"])]
	if fighter.get("dead", false):
		health.text = tr("ui.arena.fallen")
	elif fighter.get("last_breath", false):
		health.text = tr("ui.combat.last_breath")
	health.modulate = Color(1.0, 0.58, 0.52) if fighter.get("last_breath", false) else Color(0.82, 0.80, 0.85)
	_place_label(name_tag, width, 38)
	_place_label(health, width, 51)
	_place_label(entry["intent"], width, -63)
	var target: Button = entry["target"]
	target.position = Vector2(-width * 0.5, -45)
	target.size = Vector2(width, 81)
	target.tooltip_text = str(fighter["id"])


func _update_intent(intent: Dictionary) -> void:
	var id: String = intent.get("enemy_id", "")
	if _entries.has(id):
		var label: Label = _entries[id]["intent"]
		var target_id: String = intent.get("target_id", "")
		label.text = "→ " + short_name(target_id) if not target_id.is_empty() else Localization.display(str(intent.get("intent_type", "other")))
		label.tooltip_text = "%s · %s" % [Localization.display(str(intent.get("skill_id", intent.get("intent_type", "other")))), short_name(target_id)]


static func character_id(id: String) -> String:
	var colon := id.find(":")
	return id.substr(colon + 1) if colon > 0 and id.left(colon).is_valid_int() else id


static func short_name(id: String) -> String:
	return Localization.display(character_id(id).trim_prefix("foe_").replace("barber_surgeon", "barber"))


func _label(parent: Node2D, size: int) -> Label:
	var label := Label.new()
	label.theme = THEME
	label.set_meta("design_size", size)  # the 12 px pixel font is the minimum (#287); sizes below it are not used
	label.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	label.text_overrun_behavior = TextServer.OVERRUN_TRIM_ELLIPSIS
	label.mouse_filter = Control.MOUSE_FILTER_PASS
	parent.add_child(label)
	return label


func _place_label(label: Label, width: float, y: float) -> void:
	label.position = Vector2(-width * 0.5, y)
	label.size = Vector2(width, 12)


func _draw() -> void:
	if not _ruins_stage.is_empty():
		draw_rect(Rect2(-14, 262, 668, 112), Color("#191622"))
		return
	draw_rect(Rect2(-14, -14, 668, 388), Color("#191622"))
	draw_rect(Rect2(-14, 148, 668, 230), Color("#24212b"))
	for side: String in ["party", "enemy"]:
		var tint := Color("#5d5267") if side == "party" else Color("#714d50")
		for rank in range(1, 5):
			var x := rank_x(side, rank)
			draw_rect(Rect2(x - 30, 98, 60, 73), Color(0.14, 0.125, 0.16, 0.16))
			draw_line(Vector2(x - 29, 169), Vector2(x + 29, 169), tint, 2)
			draw_string(ThemeDB.fallback_font, Vector2(x - 3, 214), str(rank), HORIZONTAL_ALIGNMENT_LEFT, -1, 9, tint.lightened(0.26))
