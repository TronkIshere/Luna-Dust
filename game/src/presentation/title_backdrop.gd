class_name TitleBackdrop
extends Node2D
## Title key art (#298, spec §5.5): parallax layers, the 4-frame sea, falling dust and the logo.
## Detail tier: drawn in 2x-density art pixels (1280x720 = the 640x360 world screen). The screen that hosts it (#299)
## shows it on the native-resolution detail layer (D-43; sharp-bilinear at 1080p, D-49). No menu logic here.

const ART_DENSITY := 2
const SIZE := Vector2i(1280, 720)
const HORIZON := 440
const SHARD_DRIFT := Vector2(-3, 0)            # art px per second; the shard layer wraps every 1280 px
const LOGO_POSITION := Vector2(40, 24)
const SEA_FPS := 4.0

var sea: AnimatedSprite2D
var dust: CPUParticles2D
var shards: Parallax2D


func _ready() -> void:
	_sprite("plate", "Backdrop", self)
	shards = Parallax2D.new()
	shards.name = "Shards"
	shards.repeat_size = Vector2(SIZE.x, 0)
	shards.autoscroll = SHARD_DRIFT
	shards.ignore_camera_scroll = true
	add_child(shards)
	_sprite("shards", "DistantShards", shards, Vector2(180, 28))
	sea = AnimatedSprite2D.new()
	sea.name = "Sea"
	sea.centered = false
	sea.position = Vector2(0, HORIZON)
	sea.sprite_frames = _sea_frames()
	add_child(sea)
	sea.play(&"default")
	var traveler := Sprite2D.new()
	traveler.name = "Awakened"
	traveler.centered = false
	traveler.texture = CharacterArt.AWAKENED_MAP.get_frame_texture(&"walk_NW", 0)
	traveler.position = Vector2(1120, 478)
	add_child(traveler)
	dust = _dust()
	add_child(dust)
	var logo := Node2D.new()
	logo.name = "Logo"
	logo.position = LOGO_POSITION
	add_child(logo)
	_sprite("glow", "Glow", logo, Vector2(40, 2))
	_sprite("emblem", "Emblem", logo, Vector2(57, 0))
	_sprite("wordmark", "Title", logo, Vector2(-4, 137))
	_sprite("logo_dust", "Dust", logo, Vector2(22, 4))


func _sprite(asset: String, layer_name: String, parent: Node, at := Vector2.ZERO) -> void:
	var sprite := Sprite2D.new()
	sprite.name = layer_name
	sprite.centered = false
	sprite.texture = UiArt.texture("title", asset)
	sprite.position = at
	parent.add_child(sprite)


func _sea_frames() -> SpriteFrames:
	var sheet := UiArt.texture("title", "sea")
	var frames := SpriteFrames.new()
	frames.set_animation_speed(&"default", SEA_FPS)
	frames.set_animation_loop(&"default", true)
	var height := sheet.get_height()
	for index in sheet.get_width() / SIZE.x:
		var frame := AtlasTexture.new()
		frame.atlas = sheet
		frame.region = Rect2(index * SIZE.x, 0, SIZE.x, height)
		frames.add_frame(&"default", frame)
	return frames


## Slow moon dust over the whole sky. Each particle keeps one random frame of the dust sheet (bright pixel, dim pixel,
## 2x2 cluster or streak); no colour ramp or fade, so every pixel stays in the Luna Dust palette.
func _dust() -> CPUParticles2D:
	var particles := CPUParticles2D.new()
	particles.name = "Dust"
	particles.texture = UiArt.texture("title", "particles")
	var material := CanvasItemMaterial.new()
	material.particles_animation = true
	material.particles_anim_h_frames = 4
	material.particles_anim_v_frames = 1
	particles.material = material
	particles.amount = 90
	particles.lifetime = 40.0
	particles.preprocess = 40.0
	particles.position = Vector2(SIZE.x / 2.0, -8)
	particles.emission_shape = CPUParticles2D.EMISSION_SHAPE_RECTANGLE
	particles.emission_rect_extents = Vector2(SIZE.x / 2.0, 4)
	particles.direction = Vector2(0, 1)
	particles.spread = 12.0
	particles.gravity = Vector2(0, 2)
	particles.initial_velocity_min = 6.0
	particles.initial_velocity_max = 16.0
	particles.anim_offset_min = 0.0
	particles.anim_offset_max = 1.0
	return particles
