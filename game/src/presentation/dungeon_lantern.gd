extends Sprite2D
## Grip positions in the original 64×64 walk cells, ordered S, SE, E, NE, N, NW, W, SW.

const DIRECTIONS := ["S", "SE", "E", "NE", "N", "NW", "W", "SW"]
const LEGACY_DIRECTIONS := {"up": "N", "right": "E", "left": "W", "down": "S"}
const GRIPS := {
	"scout": [Vector2(41, 36), Vector2(41, 36), Vector2(41, 36), Vector2(41, 36),
		Vector2(41, 36), Vector2(23, 36), Vector2(23, 36), Vector2(23, 36)],
	"knight": [Vector2(21, 35), Vector2(26, 41), Vector2(30, 40), Vector2(39, 38),
		Vector2(42, 38), Vector2(44, 35), Vector2(24, 35), Vector2(20, 36)],
	"rogue": [Vector2(44, 39), Vector2(43, 35), Vector2(45, 37), Vector2(42, 33),
		Vector2(44, 39), Vector2(21, 38), Vector2(19, 36), Vector2(21, 36)],
	"barber": [Vector2(21, 39), Vector2(45, 36), Vector2(29, 43), Vector2(38, 42),
		Vector2(44, 41), Vector2(22, 39), Vector2(28, 40), Vector2(22, 36)],
	"dustreader": [Vector2(26, 41), Vector2(30, 42), Vector2(31, 44), Vector2(38, 42),
		Vector2(43, 39), Vector2(22, 37), Vector2(30, 41), Vector2(35, 42)],
	"priestess": [Vector2(24, 40), Vector2(29, 41), Vector2(29, 41), Vector2(28, 41),
		Vector2(42, 40), Vector2(40, 40), Vector2(37, 37), Vector2(36, 38)],
	"awakened": [Vector2(24, 31), Vector2(26, 32), Vector2(27, 33), Vector2(35, 33),
		Vector2(41, 30), Vector2(38, 30), Vector2(32, 31), Vector2(26, 32)],
	"rogue_recruit": [Vector2(44, 39), Vector2(39, 40), Vector2(41, 40), Vector2(43, 40),
		Vector2(42, 39), Vector2(20, 33), Vector2(21, 40), Vector2(20, 40)],
	"dustreader_recruit": [Vector2(23, 36), Vector2(38, 38), Vector2(38, 36), Vector2(40, 37),
		Vector2(41, 37), Vector2(25, 38), Vector2(25, 37), Vector2(23, 36)],
	"priestess_recruit": [Vector2(39, 37), Vector2(37, 40), Vector2(29, 40), Vector2(30, 38),
		Vector2(26, 37), Vector2(38, 40), Vector2(37, 38), Vector2(40, 38)],
}
const SWAY := [0.0, -0.075, 0.0, 0.075]
const STEP := [Vector2.ZERO, Vector2(1, -1), Vector2(0, 1), Vector2(-1, 0)]
const FLAME_SHADER := preload("res://src/presentation/dungeon_lantern_flame.gdshader")


func _ready() -> void:
	var surface := ShaderMaterial.new()
	surface.shader = FLAME_SHADER
	material = surface


func set_fuel(level: float) -> void:
	(material as ShaderMaterial).set_shader_parameter("flame", pow(level / 100.0, 0.85))


func follow_pose(body: AnimatedSprite2D) -> void:
	var sheet := body.sprite_frames.resource_path.get_file().get_basename()
	var role := sheet.get_slice("_", 0)
	var recruit := role + "_recruit"
	if sheet.get_slice("_", 1) in ["r1", "r2"] and GRIPS.has(recruit):
		role = recruit
	var facing := str(body.animation).get_slice("_", 1)
	facing = LEGACY_DIRECTIONS.get(facing, facing)
	var index := maxi(0, DIRECTIONS.find(facing))
	var step := body.frame % STEP.size()
	position = body.offset + GRIPS.get(role, GRIPS["scout"])[index] - Vector2(32, 32) + STEP[step]
	rotation = SWAY[step]
