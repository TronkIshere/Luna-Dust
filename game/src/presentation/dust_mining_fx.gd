extends Node2D
## One confirmed strike. Animate the leader's directional frames on a planted foot pivot.
## The picked point is the leading steel tooth, not the centre of the pick head.
const PICK := preload("res://assets/art/environment/descent_gate/moon_pick.png")
const DUST := preload("res://assets/art/vfx/stone_dust.png")
const SHARDS := preload("res://assets/art/vfx/dust_grains.png")
const SPARKS := preload("res://assets/art/vfx/impact_sparks.png")
const GAUNTLET := preload("res://assets/art/characters/heroes/knight/knight_map-atlas-00.png")
const GRIP := Vector2(24, 50)
const TOOTH := Vector2(46, 18) - GRIP

var _pick := Sprite2D.new()
var _dust := Sprite2D.new()
var _shards := Sprite2D.new()
var _sparks := Sprite2D.new()
var _side: float
var _overhead: bool
var _rest: Vector2
var _target: Vector2
var _final: bool


func _ready() -> void:
	texture_filter = CanvasItem.TEXTURE_FILTER_NEAREST
	z_index = 2
	_pick.texture = PICK
	_pick.centered = false
	_pick.offset = -GRIP
	add_child(_pick)
	var glove := Sprite2D.new()
	glove.texture = GAUNTLET
	glove.region_enabled = true
	glove.region_rect = Rect2(19, 33, 8, 7)
	glove.scale = Vector2.ONE * 1.6
	_pick.add_child(glove)
	for effect: Sprite2D in [_dust, _shards, _sparks]:
		effect.texture = DUST if effect == _dust else (SHARDS if effect == _shards else SPARKS)
		effect.hframes = 4
		add_child(effect)
	hide()


func swing(actor: AnimatedSprite2D, at: Vector2, impact: Callable, moved: Callable, last: bool) -> void:
	_rest = actor.position
	_target = at
	_side = -1.0 if at.x < actor.global_position.x else 1.0
	_overhead = at.y < actor.global_position.y - 23.0
	_final = last
	var playing := actor.is_playing()
	var frame := actor.frame
	actor.pause()
	_dust.hide()
	_shards.hide()
	_sparks.hide()
	show()
	var pose := _pose.bind(actor, moved)
	pose.call(0.0)
	var motion := create_tween()
	motion.tween_method(pose, 0.0, 1.0, 0.15).set_trans(Tween.TRANS_SINE).set_ease(Tween.EASE_OUT)
	motion.tween_interval(0.065)
	motion.tween_method(pose, 1.0, 2.0, 0.115).set_trans(Tween.TRANS_QUAD).set_ease(Tween.EASE_IN)
	motion.tween_callback(_impact.bind(impact))
	motion.tween_method(_debris, 0.0, 1.0, 0.27)
	motion.parallel().tween_method(pose, 2.0, 3.0, 0.19).set_delay(0.08).set_trans(Tween.TRANS_SINE)
	await motion.finished
	actor.rotation = 0.0
	actor.position = _rest
	actor.frame = frame
	if playing:
		actor.play()
	moved.call()
	hide()


func _pose(phase: float, actor: AnimatedSprite2D, moved: Callable) -> void:
	var wind := maxf(0.0, 1.0 - absf(phase - 1.0))
	var hit := maxf(0.0, 1.0 - absf(phase - 2.0))
	if actor.sprite_frames.get_frame_count(actor.animation) >= 4:
		actor.frame = [0, 3, 2, 1, 0][clampi(roundi(phase * 1.4), 0, 4)]
	actor.rotation = _side * (0.19 * hit - 0.12 * wind)
	actor.position = _rest + Vector2(0, roundf(3.0 * hit - wind))
	moved.call()
	var hand := actor.to_global(Vector2(_side * (8.0 - 2.0 * wind), -20.0 - 10.0 * wind - 4.0 * hit))
	var delta := _target - hand
	# Slide the grip down the haft for distant strikes. Keep a full silhouette even at point blank.
	var reach := clampf(delta.length(), 16.0, 23.0)
	var direction := delta.normalized() if delta.length_squared() > 0.01 else Vector2(_side, 0)
	var contact := _target - direction * reach
	_pick.global_position = hand.lerp(contact, hit)
	var tooth := Vector2(TOOTH.x * _side, TOOTH.y)
	var strike := tooth.angle_to(direction)
	var lift := _side * (0.25 - 1.08 * wind)
	if _overhead:
		lift = _side * (0.85 + 0.56 * wind)
	_pick.rotation = lerp_angle(lift, strike, hit)
	_pick.scale = Vector2(_side, 1.0) * lerpf(0.51, reach / TOOTH.length(), hit)


func _impact(impact: Callable) -> void:
	for effect: Sprite2D in [_dust, _shards, _sparks]:
		effect.show()
		effect.scale = Vector2.ONE * (1.25 if _final else 0.9)
	_sparks.visible = not GameSettings.value("flicker_reduction")
	_debris(0.0)
	impact.call()


func _debris(progress: float) -> void:
	_sparks.global_position = _target
	_dust.global_position = _target + Vector2(0, 5.0 - progress * 5.0)
	_shards.global_position = _target + Vector2(_side * progress * 7.0, -sin(progress * PI) * 9.0)
	for effect: Sprite2D in [_dust, _shards, _sparks]:
		effect.frame = 1 if GameSettings.value("flicker_reduction") else mini(3, int(progress * 4))
		effect.modulate.a = 1.0 - progress * progress
