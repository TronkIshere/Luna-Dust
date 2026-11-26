extends Node2D

const SKY_MASK := preload("res://assets/art/environment/ruins_hall/effects/sky_mask.png")
const CLOUD_BANK := preload("res://assets/art/environment/ruins_hall/effects/cloud_bank.png")
const CLOUD_SHADER := preload("res://src/presentation/ruins_hall_clouds.gdshader")
const SWARMS := [
	Vector2(92, 184), Vector2(136, 209), Vector2(164, 169),
	Vector2(272, 182), Vector2(314, 206), Vector2(346, 178),
	Vector2(379, 208), Vector2(491, 176), Vector2(527, 211),
]

var elapsed := 0.0
var _clouds: ShaderMaterial
var _stars: Array[Vector3] = []
@onready var _near: Node2D = $"../Fireflies"


func _ready() -> void:
	var mask := SKY_MASK.get_image()
	var random := RandomNumberGenerator.new()
	random.seed = 6605
	for i in range(160):
		var position_in_sky := Vector2i(random.randi_range(8, 632), random.randi_range(3, 65))
		if mask.get_pixelv(position_in_sky).a > 0.5 and _stars.size() < 43:
			_stars.append(Vector3(position_in_sky.x, position_in_sky.y, random.randf_range(0.0, TAU)))
	var clouds := Sprite2D.new()
	clouds.centered = false
	clouds.texture = SKY_MASK
	_clouds = ShaderMaterial.new()
	_clouds.shader = CLOUD_SHADER
	_clouds.set_shader_parameter("bank", CLOUD_BANK)
	clouds.material = _clouds
	add_child(clouds)
	_near.draw.connect(_draw_fireflies)
	GameSettings.bus.changed.connect(_on_setting)
	_on_setting("flicker_reduction", GameSettings.value("flicker_reduction"))


func _on_setting(key: String, enabled: Variant) -> void:
	if key == "flicker_reduction":
		set_process(not bool(enabled))


func _process(delta: float) -> void:
	if not is_visible_in_tree():
		return
	elapsed += delta
	_clouds.set_shader_parameter("elapsed", elapsed)
	queue_redraw()
	_near.queue_redraw()


func _draw() -> void:
	for i in range(_stars.size()):
		var star := _stars[i]
		var sparkle := 0.46 + 0.22 * sin(elapsed * (0.8 + float(i % 6) * 0.18) + star.z)
		var point := Vector2(star.x, star.y)
		if i % 11 == 0:
			draw_rect(Rect2(point - Vector2(1, 0), Vector2(3, 1)), Color(0.57, 0.65, 0.69, sparkle * 0.52))
			draw_rect(Rect2(point - Vector2(0, 1), Vector2(1, 3)), Color(0.57, 0.65, 0.69, sparkle * 0.52))
		draw_rect(Rect2(point, Vector2.ONE), Color(0.71, 0.77, 0.77, sparkle))


func _draw_fireflies() -> void:
	for i in range(SWARMS.size()):
		var phase := i * 2.13
		var speed := 0.37 + i * 0.029
		var position_in_air: Vector2 = SWARMS[i] + Vector2(
			sin(phase + elapsed * speed) * (9.0 + 3.0 * float(i % 3)),
			cos(phase + elapsed * speed * 1.35) * (6.0 + 2.0 * float(i % 2))
		)
		var blink := pow(0.5 + 0.5 * sin(phase + elapsed * (1.10 + float(i % 4) * 0.19)), 2.4)
		var point := position_in_air.round()
		if blink > 0.35:
			_near.draw_rect(Rect2(point - Vector2(1, 0), Vector2(3, 1)), Color(0.76, 0.64, 0.32, blink * 0.25))
			_near.draw_rect(Rect2(point - Vector2(0, 1), Vector2(1, 3)), Color(0.76, 0.64, 0.32, blink * 0.25))
		var size := Vector2(2, 2) if blink > 0.72 and i % 3 == 0 else Vector2.ONE
		_near.draw_rect(Rect2(point, size), Color(0.94, 0.84, 0.52, 0.12 + blink * 0.79))
