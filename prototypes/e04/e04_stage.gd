## E-04 presentation (disposable, #19). Animates events; never computes or changes an outcome.
## One presentation clock (R-3 REC-4): every tween and particle uses `speed`; Engine.time_scale is never touched.
## Its randomness comes only from `vfx`, its own RNG (R-3 REC-5). Placeholder art is drawn in code.
extends Node2D

signal cue(name: String)  # used by the capture mode of e04_main.gd

var speed := 1.0     # presentation speed: 1.0 or 4.0
var effects := true  # hit-stop, camera shake, flash, damage numbers, particles
var skip := false    # end pose at once, no awaits
var vfx := RandomNumberGenerator.new()

var _cam: Camera2D
var _fx: Node2D  # fire-and-forget feedback nodes (numbers, particles); each frees itself
var _units := {}
var _bars := {}
var _home := {}
var _max_hp := {}
var _banner: Label
var _active: Tween


class Puppet extends Node2D:
	var color: Color
	var size: Vector2

	func _draw() -> void:
		draw_rect(Rect2(-size.x / 2, -size.y, size.x, size.y), color)
		draw_rect(Rect2(size.x / 2 - 9, -size.y + 7, 4, 4), Color.BLACK)
		draw_rect(Rect2(-size.x / 2 - 2, -2, size.x + 4, 3), Color(0, 0, 0, 0.5))


class Bar extends Node2D:
	var ratio := 1.0:
		set(v):
			ratio = v
			queue_redraw()

	func _draw() -> void:
		draw_rect(Rect2(-20, 0, 40, 5), Color(0.15, 0.05, 0.05))
		draw_rect(Rect2(-20, 0, 40 * ratio, 5), Color(0.8, 0.15, 0.15))


func _ready() -> void:
	var floor_ := Polygon2D.new()
	floor_.polygon = PackedVector2Array([Vector2(0, 220), Vector2(640, 220), Vector2(640, 360), Vector2(0, 360)])
	floor_.color = Color(0.12, 0.11, 0.16)
	add_child(floor_)
	_cam = Camera2D.new()
	_cam.position = Vector2(320, 180)
	add_child(_cam)
	_fx = Node2D.new()
	_fx.z_index = 10
	add_child(_fx)
	_banner = Label.new()
	_banner.position = Vector2(250, 90)
	_banner.add_theme_font_size_override("font_size", 32)
	_banner.add_theme_constant_override("outline_size", 6)
	_banner.visible = false
	add_child(_banner)


## Initial snapshot (a copy of the rules' units): positions and max HP for the bars.
func setup(units: Dictionary) -> void:
	var looks := {"hero": [Vector2(200, 220), Color(0.55, 0.7, 0.9), Vector2(22, 34)],
		"wraith": [Vector2(440, 220), Color(0.6, 0.45, 0.75), Vector2(34, 48)]}
	for id: String in units:
		var p := Puppet.new()
		p.position = looks[id][0]
		p.color = looks[id][1]
		p.size = looks[id][2]
		add_child(p)
		var b := Bar.new()
		b.position = Vector2(0, -p.size.y - 12)
		p.add_child(b)
		_units[id] = p
		_bars[id] = b
		_home[id] = p.position
		_max_hp[id] = units[id].hp


func fx_count() -> int:
	return _fx.get_child_count()


func present(e: Dictionary) -> void:
	match e.type:
		"attack_started":
			await _attack(e)
		"hit_resolved":
			await _hit(e)
		"unit_died":
			await _death(e)
		"combat_ended":
			await _ended(e)


## Skip from the middle of a replay: finish the running tween, clear feedback, end-pose the rest.
func skip_now() -> void:
	skip = true
	for n in _fx.get_children():
		n.queue_free()
	_cam.offset = Vector2.ZERO
	if _active and _active.is_valid() and _active.is_running():
		_active.custom_step(1e6)


func _tween() -> Tween:
	_active = create_tween().set_speed_scale(speed)
	return _active


func _attack(e: Dictionary) -> void:
	if skip:
		return
	var a: Node2D = _units[e.actor]
	var t := _tween()
	t.tween_property(a, "position", _home[e.actor] + Vector2(-14, 0), 0.18).set_trans(Tween.TRANS_QUAD)
	t.tween_property(a, "position", _home[e.target] + Vector2(-36, 0), 0.09) \
		.set_trans(Tween.TRANS_EXPO).set_ease(Tween.EASE_IN)
	await t.finished


func _hit(e: Dictionary) -> void:
	var a: Node2D = _units[e.actor]
	var tg: Node2D = _units[e.target]
	var ratio := float(e.hp_after) / float(_max_hp[e.target])
	if skip:
		a.position = _home[e.actor]
		tg.position = _home[e.target]
		tg.modulate = Color.WHITE
		_bars[e.target].ratio = ratio
		return
	var landed: bool = effects and not e.miss
	if effects:
		_number(tg.position, e)
	if landed:
		_burst(tg.position + Vector2(0, -24), 26 if e.crit else 12, Color(1, 0.8, 0.5))
		tg.modulate = Color(1, 0.35, 0.35)
	cue.emit("hit")
	var t := _tween()
	if landed:
		t.tween_interval(0.16 if e.crit else 0.08)  # hit-stop: everything holds on the impact pose
		var amp := 7.0 if e.crit else 3.5
		for i in 6:
			t.tween_property(_cam, "offset", Vector2(vfx.randf_range(-amp, amp), vfx.randf_range(-amp, amp)), 0.03)
		t.tween_property(_cam, "offset", Vector2.ZERO, 0.03)
	if not e.miss:
		t.tween_property(tg, "position", _home[e.target] + Vector2(8, 0), 0.06)
	t.tween_property(_bars[e.target], "ratio", ratio, 0.25)
	t.parallel().tween_property(a, "position", _home[e.actor], 0.2)
	t.parallel().tween_property(tg, "position", _home[e.target], 0.2)
	t.parallel().tween_property(tg, "modulate", Color.WHITE, 0.15)
	await t.finished


func _death(e: Dictionary) -> void:
	var u: Node2D = _units[e.unit]
	if skip:
		u.visible = false
		return
	cue.emit("death")
	if effects:
		_burst(u.position + Vector2(0, -20), 40, Color(0.7, 0.5, 1.0))
	var t := _tween()
	t.tween_property(u, "modulate", Color(0.6, 0.4, 1.0, 0.0), 0.7)
	t.parallel().tween_property(u, "scale", Vector2(1.5, 0.1), 0.7).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_IN)
	t.tween_callback(u.hide)
	await t.finished


func _ended(_e: Dictionary) -> void:
	_banner.text = "VICTORY"
	_banner.visible = true
	if skip:
		_banner.modulate.a = 1.0
		return
	cue.emit("victory")
	_banner.modulate.a = 0.0
	var t := _tween()
	t.tween_property(_banner, "modulate:a", 1.0, 0.4)
	await t.finished


func _number(at: Vector2, e: Dictionary) -> void:
	var l := Label.new()
	l.text = "MISS" if e.miss else str(e.amount) + ("!" if e.crit else "")
	l.add_theme_font_size_override("font_size", 22 if e.crit else 16)
	l.add_theme_color_override("font_color", Color(1, 0.85, 0.2) if e.crit else Color.WHITE)
	l.add_theme_constant_override("outline_size", 4)
	l.position = at + Vector2(-10, -78)
	_fx.add_child(l)
	var t := l.create_tween().set_speed_scale(speed)
	t.tween_property(l, "position", l.position + Vector2(vfx.randf_range(-14, 14), -26), 0.45) \
		.set_trans(Tween.TRANS_QUAD).set_ease(Tween.EASE_OUT)
	t.tween_property(l, "modulate:a", 0.0, 0.25)
	t.tween_callback(l.queue_free)


func _burst(at: Vector2, amount: int, color: Color) -> void:
	var p := CPUParticles2D.new()
	p.position = at
	p.one_shot = true
	p.explosiveness = 1.0
	p.amount = amount
	p.lifetime = 0.5
	p.spread = 180.0
	p.initial_velocity_min = 60.0
	p.initial_velocity_max = 150.0
	p.gravity = Vector2(0, 320)
	p.scale_amount_min = 2.0
	p.scale_amount_max = 4.0
	p.color = color
	p.speed_scale = speed
	p.use_fixed_seed = true
	p.seed = vfx.randi()  # particle randomness also comes from the presentation RNG
	_fx.add_child(p)
	p.emitting = true
	var t := p.create_tween().set_speed_scale(speed)
	t.tween_interval(p.lifetime + 0.1)
	t.tween_callback(p.queue_free)
