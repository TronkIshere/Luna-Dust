class_name BackdropStage
extends Node2D
## A side-view combat backdrop (#107, spec §4.3, D-46): far wall, mid props and floor strip behind the units, and the
## foreground frame in front of them. The four light tones are an overlay on the neutral art, using the arena's light
## bands (bright, dim, dark, pitch), so the 11 drawings x 4 tones need no redrawn art.

const DIR := "res://assets/art/backdrops/"
const IDS := ["prologue_ruin", "ruins_hall", "ruins_corridor", "ruins_shrine", "tidecaves_tunnel", "tidecaves_pool",
	"tidecaves_grotto", "boss_ossuary_well", "boss_moonwatch", "boss_tide_matriarch", "boss_tidewarden_grotto"]
const BACK_LAYERS := ["far_wall", "mid_props", "floor_strip"]
const FRONT_Z := 10   # the foreground frame draws over the units

var id := ""
var tone := "bright"
var layers: Dictionary = {}   # layer name -> Sprite2D


func show_backdrop(backdrop_id: String) -> Error:
	if backdrop_id not in IDS:
		return ERR_INVALID_PARAMETER
	for child in get_children():
		child.queue_free()
	layers.clear()
	id = backdrop_id
	for layer in BACK_LAYERS + ["foreground_frame"]:
		var sprite := Sprite2D.new()
		sprite.name = layer
		sprite.centered = false
		var phase_path := PhaseArt.PATH + "environment/%s/combat/%s.png" % [id, layer]
		sprite.texture = load(phase_path) if PhaseArt.table("stages").has(id) else load(DIR + "%s/%s.png" % [id, layer])
		if layer == "foreground_frame":
			sprite.z_index = FRONT_Z
		add_child(sprite)
		layers[layer] = sprite
	set_tone(tone)
	return OK


## The light tone as an overlay (the arena's band tint), applied to every layer.
func set_tone(band: String) -> void:
	tone = band if RankedArena.LIGHT_BANDS.has(band) else "bright"
	modulate = RankedArena.LIGHT_BANDS[tone][0]


func set_light(light: int) -> void:
	set_tone(RankedArena.light_band(light))
