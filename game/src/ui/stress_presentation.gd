class_name StressPresentation
extends Control

const PROJECTION := preload("res://src/exploration/exploration_projection.gd")
const DESATURATION := preload("res://src/ui/stress_desaturation.gdshader")
const EVENTS := ["stress_break", "stress_tic", "stress_collapse"]
const TIERS := ["Calm", "Uneasy", "Distressed", "Fraying", "Breaking Point"]
const TINTS := [Color("#b9d6cd"), Color("#b8bcc8"), Color("#dfbb81"), Color("#dda0c1"), Color("#ff9d9b")]
const AFFLICTIONS := ["wrathful", "paranoid", "haunted", "devoted"]
const CLARITIES := ["lucid", "kindled"]
const BARKS := {
	"clenched_fist": "Keep your grip.",
	"looks_for_exit": "Where's the way out?",
	"freezes": "Just… give me a moment.",
	"seeks_reassurance": "You're still with me, right?",
}

@onready var tier: Label = %Tier
@onready var warning: Label = %Warning
@onready var plain: CheckButton = %Plain
@onready var banner: Label = %Banner
@onready var bark: Label = %Bark
@onready var _message_timer: Timer = %MessageTimer
@onready var _banner_timer: Timer = %BannerTimer

var _fractured := false
var _tier_index := 0
var _sprite: AnimatedSprite2D
var _material := ShaderMaterial.new()
var _banners: Array[Dictionary] = []


func _ready() -> void:
	plain.toggled.connect(_refresh_frame.unbind(1))
	_message_timer.timeout.connect(bark.hide)
	_banner_timer.timeout.connect(_show_next_banner)
	_material.shader = DESATURATION
	resized.connect(queue_redraw)


static func tier_index(value: int) -> int:
	if value >= 100:
		return 4
	return mini(floori(value / 25.0), 3)


func present(view: Dictionary, selected: String = "") -> Error:
	var mode: Variant = view.get("type")
	if mode != "combat" and mode != "exploration":
		return ERR_INVALID_DATA
	var frame: Variant = view.get("frame", "normal")
	var expedition: Variant = view.get("expedition")
	if mode == "exploration" and not expedition is Dictionary:
		return ERR_INVALID_DATA
	var party: Variant = view.get("combatants") if mode == "combat" else expedition.get("party")
	if frame not in ["normal", "fractured"] or not party is Array:
		return ERR_INVALID_DATA
	var subject := {}
	if mode == "combat":
		selected = str(view.get("active_actor_id", ""))
	for member: Variant in party:
		if not member is Dictionary:
			return ERR_INVALID_DATA
		if mode == "combat" and member.get("side") != "party":
			continue
		if not PROJECTION.is_integer(member.get("stress"), 0, 100) or not member.get("id") is String:
			return ERR_INVALID_DATA
		if member["id"] == selected or (mode == "exploration" and selected.is_empty() and subject.is_empty()):
			subject = member
	tier.visible = not subject.is_empty()
	_tier_index = 0
	if tier.visible:
		var value := int(subject["stress"])
		_tier_index = tier_index(value)
		tier.text = "%s  ·  %s %d" % [RankedArena.short_name(subject["id"]), TIERS[_tier_index], value]
		tier.add_theme_color_override("font_color", TINTS[_tier_index])
	plain.visible = mode == "combat"
	tier.position.y = 28 if mode == "combat" else 60
	banner.position.y = 49 if mode == "combat" else 83
	bark.position.y = 79 if mode == "combat" else 107
	_fractured = mode == "combat" and frame == "fractured"
	if mode == "exploration":
		set_combat_sprite(null)
	_refresh_frame()
	return OK


static func valid_event(event: Dictionary) -> bool:
	if not event.get("member_id") is String or event["member_id"].is_empty():
		return false
	match event.get("type"):
		"stress_tic":
			return event.get("tic") in BARKS
		"stress_break":
			return event.get("source") is String and ((event.get("affliction") in AFFLICTIONS
				and not event.has("clarity")) or (event.get("clarity") in CLARITIES and not event.has("affliction")))
		"stress_collapse":
			return event.get("source") is String
	return false


func present_event(event: Dictionary) -> Error:
	if not valid_event(event):
		return ERR_INVALID_DATA
	var name := RankedArena.short_name(event["member_id"])
	match event["type"]:
		"stress_tic":
			bark.text = "%s  ·  “%s”" % [name, BARKS[event["tic"]]]
			bark.show()
			_message_timer.start()
		"stress_break":
			var kind := "Affliction" if event.has("affliction") else "Clarity"
			var result: String = event.get("affliction", event.get("clarity"))
			_queue_banner("%s  ·  %s  ·  %s" % [kind, result.capitalize(), name],
				Color("#f1b0bc") if kind == "Affliction" else Color("#b9e3d2"))
		"stress_collapse":
			_queue_banner("Collapse  ·  %s" % name, Color("#ffaaa9"))
	return OK


func set_combat_sprite(sprite: AnimatedSprite2D) -> void:
	if _sprite == sprite:
		return
	if is_instance_valid(_sprite) and _sprite.material == _material:
		_sprite.material = null
	_sprite = sprite
	_refresh_frame()


func reset() -> void:
	_fractured = false
	_tier_index = 0
	set_combat_sprite(null)
	_message_timer.stop()
	_banner_timer.stop()
	_banners.clear()
	banner.hide()
	bark.hide()
	_refresh_frame()
	hide()


func _queue_banner(message: String, tint: Color) -> void:
	_banners.append({"message": message, "tint": tint})
	if _banner_timer.is_stopped():
		_show_next_banner()


func _show_next_banner() -> void:
	if _banners.is_empty():
		banner.hide()
		return
	var next: Dictionary = _banners.pop_front()
	banner.text = next["message"]
	banner.add_theme_color_override("font_color", next["tint"])
	banner.show()
	_banner_timer.start()


func _refresh_frame() -> void:
	warning.visible = _fractured and plain.button_pressed
	if is_instance_valid(_sprite):
		if _tier_index == 0 or plain.button_pressed:
			if _sprite.material == _material:
				_sprite.material = null
		else:
			_material.set_shader_parameter("strength", [0.0, 0.16, 0.33, 0.50, 0.66][_tier_index])
			_sprite.material = _material
	queue_redraw()


func shows_fracture() -> bool:
	return _fractured and not plain.button_pressed


func _draw() -> void:
	if not shows_fracture():
		return
	var tint := Color("#b77aab")
	var corners := [Vector2(3, 3), Vector2(size.x - 3, 3), size - Vector2(3, 3), Vector2(3, size.y - 3)]
	for i in range(4):
		var origin: Vector2 = corners[i]
		var sx := 1.0 if i == 0 or i == 3 else -1.0
		var sy := 1.0 if i < 2 else -1.0
		draw_polyline(PackedVector2Array([origin + Vector2(78 * sx, 0), origin + Vector2(30 * sx, 0),
			origin + Vector2(19 * sx, 8 * sy), origin + Vector2(13 * sx, 3 * sy), origin,
			origin + Vector2(0, 28 * sy), origin + Vector2(7 * sx, 39 * sy), origin + Vector2(0, 65 * sy)]), tint, 2)
