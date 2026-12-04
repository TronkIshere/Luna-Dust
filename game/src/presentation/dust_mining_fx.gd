extends Node2D
## A hand-mounted pick swing using the expedition leader's own walking sprite.

const PICK := preload("res://assets/art/environment/descent_gate/miners_pick.png")
const DUST := preload("res://assets/art/vfx/stone_dust.png")
const SHARDS := preload("res://assets/art/vfx/dust_grains.png")
const TIP := Vector2(9, -24)

var _pick := Sprite2D.new()
var _dust := Sprite2D.new()
var _shards := Sprite2D.new()


func _ready() -> void:
	texture_filter = CanvasItem.TEXTURE_FILTER_NEAREST
	z_index = 2
	_pick.texture = PICK
	_pick.centered = false
	_pick.offset = Vector2(-10, -31)
	add_child(_pick)
	for effect: Sprite2D in [_dust, _shards]:
		effect.texture = DUST if effect == _dust else SHARDS
		effect.hframes = 4
		effect.scale = Vector2.ONE * 0.85
		add_child(effect)
	hide()


func swing(actor: AnimatedSprite2D, grip: Vector2, at: Vector2, impact: Callable, moved: Callable) -> void:
	show()
	_dust.hide()
	_shards.hide()
	_pose(0.0, actor, grip, at, moved)
	var motion := create_tween()
	motion.tween_method(_pose.bind(actor, grip, at, moved), 0.0, 0.34, 0.11)
	motion.tween_method(_pose.bind(actor, grip, at, moved), 0.34, 0.60, 0.075)
	motion.tween_callback(_impact.bind(at, impact))
	var release := motion.tween_method(_pose.bind(actor, grip, at, moved), 0.60, 1.0, 0.145)
	release.set_ease(Tween.EASE_OUT).set_trans(Tween.TRANS_QUAD)
	motion.parallel().tween_method(_debris, 0.0, 1.0, 0.145)
	await motion.finished
	actor.rotation = 0
	moved.call()
	hide()


func _pose(progress: float, actor: AnimatedSprite2D, grip: Vector2, at: Vector2, moved: Callable) -> void:
	var side := -1.0 if at.x < actor.global_position.x else 1.0
	var arc: float
	if progress < 0.34:
		arc = lerpf(-0.43, -1.24, progress / 0.34)
	elif progress < 0.60:
		arc = lerpf(-1.24, 0.0, (progress - 0.34) / 0.26)
	else:
		arc = sin((progress - 0.60) / 0.40 * PI) * 0.50
	var reach := clampf(1.0 - absf(progress - 0.60) * 2.2, 0.0, 1.0)
	actor.rotation = (reach * 0.12 - 0.075) * side * sin(progress * PI)
	var toward := (at - grip).normalized()
	_pick.global_position = (grip + toward * reach * 5.0).round()
	var path := at - _pick.global_position
	_pick.rotation = TIP.angle_to(path) + arc * side
	_pick.scale = Vector2.ONE * clampf(path.length() / TIP.length(), 0.58, 1.34)
	moved.call()


func _impact(at: Vector2, impact: Callable) -> void:
	_dust.global_position = at
	_shards.global_position = at - Vector2(0, 3)
	_dust.show()
	_shards.show()
	_debris(0)
	impact.call()


func _debris(progress: float) -> void:
	for effect: Sprite2D in [_dust, _shards]:
		effect.frame = 1 if GameSettings.value("flicker_reduction") else mini(3, int(progress * 4))
		effect.modulate.a = 1.0 - progress
