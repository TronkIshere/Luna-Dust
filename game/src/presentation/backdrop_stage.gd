class_name BackdropStage
extends Node2D
## A side-view combat backdrop (#107, spec §4.3, D-46): far wall, mid props and floor strip behind the units, and the
## foreground frame in front of them. The four light tones are an overlay on the neutral art, using the arena's light
## bands (bright, dim, dark, pitch), so the 11 drawings x 4 tones need no redrawn art.

const IDS := ["prologue_ruin", "ruins_hall", "ruins_corridor", "ruins_shrine", "tidecaves_tunnel", "tidecaves_pool",
	"tidecaves_grotto", "boss_ossuary_well", "boss_moonwatch", "boss_tide_matriarch", "boss_tidewarden_grotto"]
const HALL_NODES := ["FarWall", "MidProps", "Floor", "ForegroundLeft"]

var id := ""
var tone := "bright"
var layers: Dictionary = {}   # layer name -> Sprite2D


func show_backdrop(backdrop_id: String) -> Error:
	if backdrop_id not in IDS:
		return ERR_INVALID_PARAMETER
	for child in get_children():
		remove_child(child)
		child.queue_free()
	layers.clear()
	id = backdrop_id
	var stage := RuinsArt.make_combat_stage(id)
	add_child(stage)
	for i in RuinsArt.COMBAT_LAYERS.size():
		var layer: String = RuinsArt.COMBAT_LAYERS[i]
		var node_name: String = HALL_NODES[i] if id == "ruins_hall" else layer
		layers[layer] = stage.get_node(node_name)
	set_tone(tone)
	return OK


## The light tone as an overlay (the arena's band tint), applied to every layer.
func set_tone(band: String) -> void:
	tone = band if RankedArena.LIGHT_BANDS.has(band) else "bright"
	modulate = RankedArena.LIGHT_BANDS[tone][0]


func set_light(light: int) -> void:
	set_tone(RankedArena.light_band(light))
