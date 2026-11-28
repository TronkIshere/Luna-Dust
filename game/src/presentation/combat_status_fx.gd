class_name CombatStatusFx
extends Node2D
## A fighter keeps the steady cue until the rules remove its status.

const GUARD := preload("res://assets/art/phase65/vfx/guard_ring.tres")
const BLEED := preload("res://assets/art/phase65/vfx/bleed.tres")

var guard := AnimatedSprite2D.new()
var bleed := AnimatedSprite2D.new()
var _guard_rim := PointLight2D.new()
var _active := {}


func _ready() -> void:
	var readable := CanvasItemMaterial.new()
	readable.light_mode = CanvasItemMaterial.LIGHT_MODE_UNSHADED
	for effect: AnimatedSprite2D in [guard, bleed]:
		effect.name = "Guard" if effect == guard else "Bleed"
		effect.sprite_frames = GUARD if effect == guard else BLEED
		effect.material = readable
		effect.texture_filter = CanvasItem.TEXTURE_FILTER_NEAREST
		effect.hide()
		add_child(effect)
		effect.animation_finished.connect(_hold.bind(effect))
	SceneLighting.configure_point(_guard_rim, Vector2.ZERO, 32.0, false)
	_guard_rim.color = Color("#B8862B")
	_guard_rim.energy = 0.35
	_guard_rim.enabled = false
	add_child(_guard_rim)
	GameSettings.bus.changed.connect(_setting_changed)


func place(sprite: AnimatedSprite2D, side: String) -> void:
	var rest := sprite.sprite_frames.get_frame_texture(&"idle", 0)
	var box := CharacterArt.silhouette(rest)
	var center := sprite.offset + Vector2(box.get_center().x - rest.get_width() * 0.5, box.end.y - rest.get_height() * 0.5)
	if sprite.flip_h:
		center.x = sprite.offset.x * 2.0 - center.x
	var foot := center * sprite.scale
	var width := float(box.size.x) * sprite.scale.x
	var height := float(box.size.y) * sprite.scale.y
	guard.position = foot + Vector2(0.0, 1.0)
	guard.scale = Vector2(clampf((width + 12.0) / 22.0, 1.4, 4.1), 0.68)
	_guard_rim.position = foot + Vector2(0.0, -7.0)
	var forward := 1.0 if side == "party" else -1.0
	bleed.position = foot + Vector2(forward * width * 0.13, -clampf(height * 0.30, 13.0, 52.0))
	bleed.scale = Vector2.ONE * clampf(height / 64.0, 0.9, 1.45)


func sync(statuses: Array) -> void:
	_active.clear()
	for status: Dictionary in statuses:
		if int(status.get("remaining", 0)) > 0:
			_active[status.get("status_id")] = true
	_set_status("guard", _active.has("guard"))
	_set_status("bleed", _active.has("bleed"))


func has_status(id: String) -> bool:
	return _active.has(id)


func apply_event(event: Dictionary) -> void:
	match event["type"]:
		"status_applied":
			var status: Dictionary = event["status"]
			_active[status["status_id"]] = true
			_set_status(status["status_id"], true, true)
		"status_tick":
			if event["status_id"] == "bleed" and bleed.visible and bleed.animation == &"tick":
				_hold(bleed)
		"status_expired":
			_active.erase(event["status_id"])
			_set_status(event["status_id"], false)


func show_bleed_tick() -> Tween:
	if not bleed.visible or _steady_cues():
		return null
	bleed.stop()
	bleed.animation = &"tick"
	var count := BLEED.get_frame_count(&"tick")
	var timeline := create_tween()
	var show_frame := func(frame: float) -> void:
		if bleed.visible and bleed.animation == &"tick":
			bleed.frame = mini(int(frame), count - 1)
	timeline.tween_method(show_frame, 0.0, float(count), count / BLEED.get_animation_speed(&"tick"))
	return timeline


func _set_status(id: String, active: bool, animate := false) -> void:
	var effect := guard if id == "guard" else bleed if id == "bleed" else null
	if effect == null:
		return
	if not active:
		effect.hide()
		effect.stop()
		if effect == guard:
			_guard_rim.enabled = false
	elif animate and not _steady_cues():
		effect.show()
		effect.stop()
		effect.modulate.a = 0.9
		effect.play(&"apply")
		if effect == guard:
			_guard_rim.enabled = SceneLighting.enabled
	elif not effect.visible:
		effect.show()
		_hold(effect)


func _hold(effect: AnimatedSprite2D) -> void:
	effect.stop()
	effect.animation = &"hold"
	effect.modulate.a = 0.72 if effect == guard else 0.95
	if effect == guard:
		_guard_rim.enabled = false


func _setting_changed(key: String, value: Variant) -> void:
	if key in ["flicker_reduction", "reduced_combat_motion"] and value:
		for effect: AnimatedSprite2D in [guard, bleed]:
			if effect.visible:
				_hold(effect)


func _steady_cues() -> bool:
	return GameSettings.value("flicker_reduction") or GameSettings.value("reduced_combat_motion")
