class_name RankedArena
extends Node2D
## Fixed spatial coordinates for the four authoritative rank slots on each side.

signal fighter_selected(id: String)
signal fighter_focused(id: String)

const SLOT_WIDTH := 62
const ROW_Y := 135
const RUINS_ROW_OFFSET := 22.0
const RUINS_COMBAT_SCALE := 1.2
const PARTY_FRAMES := preload("res://assets/art/placeholder/scout_combat.tres")
const ENEMY_FRAMES := preload("res://assets/art/placeholder/foe_combat.tres")
const THEME := preload("res://assets/ui/ui_kit_theme.tres")
const GROUND_SHADOW := preload("res://src/presentation/combat_ground_shadow.gdshader")
const READOUT := preload("res://src/ui/combat_unit_readout.gd")
const COMBAT_STYLE := preload("res://src/ui/combat_hud_style.gd")
const BOSS_ENVIRONMENT := preload("res://src/presentation/canto_boss_environment.gd")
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
var _detail_active := false
var _target_ids: Array = []
var _focused_target := ""
var _active := ""
var _duel_scale := 1.0
var _ruins_backdrop: Node2D
var _ruins_stage := ""
var _boss_environment: Node2D
var _boss_hints: Dictionary = {}


var _ambient: CanvasModulate
var _area: PointLight2D
var _crystal: PointLight2D
var _area_energy := 0.0
var _flicker := 0.0
var _clock := 0.0


func _ready() -> void:
	visibility_changed.connect(_sync_detail_rendering)
	GameSettings.bus.changed.connect(_on_setting)
	_on_setting("flicker_reduction", GameSettings.value("flicker_reduction"))


func _exit_tree() -> void:
	if _detail_active:
		DetailLayer.exit(get_tree())
		_detail_active = false


func _sync_detail_rendering() -> void:
	var active := is_visible_in_tree() and not _entries.is_empty()
	if active == _detail_active:
		return
	_detail_active = active
	if active:
		DetailLayer.enter(get_tree())
	else:
		DetailLayer.exit(get_tree())


func _on_setting(key: String, value: Variant) -> void:
	if key != "flicker_reduction":
		return
	var reduced := bool(value)
	set_process(not reduced)
	if reduced and _area != null:
		_area.energy = _area_energy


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
		_boss_environment = null
	_ruins_stage = id
	if not id.is_empty():
		_ruins_backdrop = RuinsArt.make_combat_stage(id)
		_ruins_backdrop.position.y = -10.0
		_ruins_backdrop.modulate = Color(0.89, 0.90, 0.90)
		add_child(_ruins_backdrop)
		var environment := BOSS_ENVIRONMENT.new()
		if environment.build(id):
			environment.name = "BossEnvironment"
			_boss_environment = environment
			_ruins_backdrop.add_child(environment)
		else:
			environment.free()
	for entry: Dictionary in _entries.values():
		_update_entry(entry)
	queue_redraw()


func combat_stage() -> String:
	return _ruins_stage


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


func _notification(what: int) -> void:
	if what == NOTIFICATION_TRANSLATION_CHANGED and is_node_ready():
		for entry: Dictionary in _entries.values():
			_update_readout(entry)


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
	_duel_scale = 1.12 if occupied["party"].size() == 1 and occupied["enemy"].size() == 1 else 1.0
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
		entry["tells"].clear()
		_update_entry(entry)
		var statuses: Array = fighter.get("statuses", [])
		entry["status_fx"].sync(statuses)
		entry["sprite"].set_meta(&"party_blight", statuses.any(func(status: Dictionary) -> bool:
			return status.get("status_id") == "blight"))
	# An enemy may act last this round and first next round. Keep both tells in wire order.
	for intent: Dictionary in view["intents"]:
		_update_intent(intent)
	_boss_hints.clear()
	for boss: Dictionary in view.get("bosses", []):
		_boss_hints[boss["boss_id"]] = boss.duplicate(true)
	queue_redraw()
	if _boss_environment != null:
		_boss_environment.sync(view["combatants"])
	set_targets(_target_ids)
	_sync_detail_rendering()
	return OK


func reset() -> void:
	_boss_hints.clear()
	queue_redraw()
	for entry: Dictionary in _entries.values():
		entry["root"].queue_free()
	_entries.clear()
	_sync_detail_rendering()
	_target_ids.clear()
	_focused_target = ""
	_active = ""
	_duel_scale = 1.0
	if _boss_environment != null:
		_boss_environment.reset()


func sprites() -> Dictionary[String, AnimatedSprite2D]:
	var result: Dictionary[String, AnimatedSprite2D] = {}
	for id: String in _entries:
		result[id] = _entries[id]["sprite"]
	return result


func unit_position(id: String) -> Vector2:
	return _entries[id]["root"].position if _entries.has(id) else Vector2.ZERO


func set_targets(ids: Array) -> void:
	_target_ids = ids.duplicate()
	if _focused_target not in _target_ids:
		_focused_target = ""
	for id: String in _entries:
		var entry: Dictionary = _entries[id]
		entry["target"].visible = id in _target_ids
		entry["readout"].target_state(id in _target_ids, id == _focused_target)


func set_focused_target(id: String) -> void:
	_focused_target = id if id in _target_ids else ""
	for unit_id: String in _entries:
		_entries[unit_id]["readout"].target_state(unit_id in _target_ids, unit_id == _focused_target)


func show_status_tick(event: Dictionary) -> Tween:
	var entry: Dictionary = _entries.get(event["unit_id"], {})
	if event["status_id"] != "bleed" or entry.is_empty() or entry["data"].get("dead", false):
		return null
	return entry["status_fx"].show_bleed_tick()


func apply_event(event: Dictionary) -> void:
	if event["type"] == "boss_cue":
		var hint: Dictionary = _boss_hints.get_or_add(event["actor_id"], {})
		if event["cue"] == "prepare":
			hint["skill_id"] = event["skill_id"]
			hint["ranks"] = event["ranks"]
			hint["targets"] = event["targets"]
		elif hint.get("skill_id") == event["skill_id"]:
			hint.erase("skill_id")
		queue_redraw()
	if event["type"] == "action_resolved" and _entries.has(event["actor_id"]):
		var boss: Dictionary = _entries[event["actor_id"]]
		var sprite: AnimatedSprite2D = boss["sprite"]
		if sprite.has_meta(&"boss_type"):
			var pose := CantoBossArt.phase_clip(event["skill_id"], sprite.get_meta(&"boss_type"))
			if not pose.is_empty():
				boss["data"]["boss_phase"] = pose["phase"]
				_update_entry(boss)
		if _boss_hints.get(event["actor_id"], {}).get("skill_id") == event["skill_id"]:
			_boss_hints[event["actor_id"]].erase("skill_id")
			queue_redraw()
	if _boss_environment != null:
		_boss_environment.apply(event)
	if event["type"] == "intent_changed":
		_update_intent(event)
		return
	if event["type"] == "turn_started":
		_active = event["actor_id"]
		for entry: Dictionary in _entries.values():
			_update_readout(entry)
		return
	if event["type"] == "battle_ended":
		for actor: Dictionary in _entries.values():
			actor["status_fx"].sync([])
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
				var statuses: Array = fighter.get("statuses", [])
				if event["type"] != "status_tick":
					var id_to_replace: String = event["status"]["status_id"] if event["type"] == "status_applied" else event["status_id"]
					statuses = statuses.filter(func(s: Dictionary) -> bool: return s["status_id"] != id_to_replace)
					if event["type"] == "status_applied":
						statuses.append(event["status"])
					fighter["statuses"] = statuses
					_update_readout(entry)
			entry["sprite"].set_meta(&"party_blight", fighter.get("statuses", []).any(func(status: Dictionary) -> bool:
				return status.get("status_id") == "blight"))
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
			entry["tells"].clear()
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
	if fighter.has("boss_phase"):
		sprite.set_meta(&"boss_type", PlaceholderArt.enemy_id(art_id(fighter)))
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
	var readout := READOUT.new()
	anchor.add_child(readout)
	var target := Button.new()
	target.flat = true
	target.theme = THEME
	target.focus_mode = Control.FOCUS_NONE
	target.mouse_default_cursor_shape = Control.CURSOR_POINTING_HAND
	var outline := StyleBoxFlat.new()
	outline.set_border_width_all(1)
	outline.border_color = COMBAT_STYLE.ALLY if fighter["side"] == "party" else COMBAT_STYLE.ENEMY
	outline.draw_center = false
	target.add_theme_stylebox_override("normal", StyleBoxEmpty.new())
	target.add_theme_stylebox_override("hover", outline)
	target.add_theme_stylebox_override("pressed", outline)
	target.pressed.connect(fighter_selected.emit.bind(fighter["id"]))
	target.mouse_entered.connect(fighter_focused.emit.bind(fighter["id"]))
	anchor.add_child(target)
	return {"root": anchor, "sprite": sprite, "shadow": shadow, "status_fx": status_fx,
		"readout": readout, "tells": [] as Array[Dictionary], "target": target}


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
	if sprite.has_meta(&"boss_type"):
		# Preserve the front-line gap as the full boss silhouette grows.
		entry["root"].position.x += 18.0
	var slot_scale := (0.68 if int(fighter["rank_size"]) == 1 else 1.02) * _duel_scale
	var stage_scale := RUINS_COMBAT_SCALE if not _ruins_stage.is_empty() else 1.0
	if CharacterArt.is_combat_art(sprite):
		CharacterArt.place_combat(sprite, 90.0 * slot_scale * stage_scale * CharacterArt.COMBAT_SCALE, 34.0)
		sprite.set_meta(&"arena_silhouette", true)
	elif fighter["side"] == "enemy" and sprite.sprite_frames != ENEMY_FRAMES:
		var reference := CharacterArt.KNIGHT_COMBAT.get_frame_texture(&"idle", 0)
		var class_extent := CharacterArt.silhouette_extent(reference) * 90.0 * 0.68 * stage_scale * _duel_scale / CharacterArt.COMBAT_BODY_HEIGHT
		var multiplier := CharacterArt.COMBAT_BOSS_SCALE if PlaceholderArt.is_boss(art_id(fighter)) else 1.0
		var reference_pose := CantoBossArt.idle(1) if fighter.has("boss_phase") else &"idle"
		var texture := sprite.sprite_frames.get_frame_texture(reference_pose, 0)
		var extent := class_extent * multiplier
		if fighter.has("boss_phase"):
			var silhouette := CharacterArt.silhouette_extent(texture)
			extent = silhouette * CantoBossArt.limit_boss_scale(sprite, extent / silhouette, CantoBossArt.ARENA_BOSS_BOUNDS)
		CharacterArt.place_sprite(sprite, texture, extent * CharacterArt.COMBAT_SCALE, 34.0)
		sprite.set_meta(&"arena_silhouette", true)
	else:
		sprite.scale = Vector2.ONE * slot_scale * CharacterArt.COMBAT_SCALE
	_place_ground_shadow(entry["shadow"], sprite, entry["root"].position.x)
	entry["status_fx"].place(sprite, fighter["side"])
	if fighter.has("boss_phase"):
		var idle := CantoBossArt.idle(int(fighter["boss_phase"]))
		sprite.set_meta(&"phase_idle", idle)
		if not fighter.get("dead", false) and (sprite.animation == &"idle" or str(sprite.animation).begins_with("boss_idle_")):
			sprite.play(idle)
	elif fighter["side"] == "enemy":
		if sprite.sprite_frames.has_animation(&"idle_phase_2"):
			var lower_phase := int(fighter["hp"]) * 2 <= int(fighter["max_hp"])
			var idle := &"idle_phase_2" if lower_phase else &"idle"
			sprite.set_meta(&"phase_idle", idle)
			if not fighter.get("dead", false) and sprite.animation in [&"idle", &"idle_phase_2"]:
				sprite.play(idle)
		else:
			sprite.modulate = PlaceholderArt.enemy_tint(art_id(fighter), int(fighter["hp"]), int(fighter["max_hp"]))
	var readout: Control = entry["readout"]
	readout.position = Vector2(-width * 0.5, 39.0)
	readout.size = Vector2(width, 37.0)
	_update_readout(entry)
	var target: Button = entry["target"]
	var rest := sprite.sprite_frames.get_frame_texture(sprite.get_meta(&"phase_idle", &"idle"), 0)
	var top := (CharacterArt.silhouette(rest).position.y + sprite.offset.y - rest.get_height() * 0.5) * sprite.scale.y
	readout.set_silhouette(Rect2(0, top - readout.position.y, width, readout.position.y - top))
	target.position = Vector2(-width * 0.5, top)
	target.size = Vector2(width, readout.position.y - top)


func _update_readout(entry: Dictionary) -> void:
	var fighter: Dictionary = entry["data"]
	var tells: Array[String] = []
	for intent: Dictionary in entry["tells"]:
		tells.append(intent_details(intent))
	entry["readout"].update_fighter(fighter, short_name(fighter["id"]), fighter["id"] == _active, tells)
	entry["target"].tooltip_text = entry["readout"].tooltip_text


func _update_intent(intent: Dictionary) -> void:
	var id: String = intent.get("enemy_id", "")
	if _entries.has(id):
		var entry: Dictionary = _entries[id]
		var tells: Array[Dictionary] = entry["tells"]
		if intent.get("type") == "intent_changed" and not tells.is_empty():
			tells[0] = intent
		else:
			tells.append(intent)
		_update_readout(entry)


static func intent_details(intent: Dictionary) -> String:
	var description := Localization.display(str(intent.get("skill_id", intent.get("intent_type", "other"))))
	var target_id: String = intent.get("target_id", "")
	return description if target_id.is_empty() else "%s → %s" % [description, short_name(target_id)]


static func character_id(id: String) -> String:
	var colon := id.find(":")
	return id.substr(colon + 1) if colon > 0 and id.left(colon).is_valid_int() else id


static func short_name(id: String) -> String:
	var local_id := character_id(id).trim_prefix("foe_")
	return Localization.display(local_id)


func _draw() -> void:
	for hint: Dictionary in _boss_hints.values():
		if not hint.has("skill_id"):
			continue
		var slots: Array = hint.get("ranks", []).duplicate()
		for id: String in hint.get("targets", []):
			if _entries.has(id) and not _entries[id]["data"].get("dead", false):
				slots.append(_entries[id]["data"]["rank"])
		for rank: Variant in slots:
			var feet := footprint_center("party", int(rank), 1) + Vector2(0, 34.0 + RUINS_ROW_OFFSET)
			for offset in [-16, -8, 0, 8, 16]:
				draw_line(feet + Vector2(offset - 4, 6), feet + Vector2(offset + 2, 2), Color("#b59365"), 1.0)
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
