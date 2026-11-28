extends Node2D
## Stage dressing reacts to existing combat results. No interactable slots or commands are added.

const ART := "res://assets/art/environment/canto_reconstruction/"
const STAGES := {
	"boss_ossuary_well": ["root_bed", Vector2(169, 177), 143.0, Color("#a077bb")],
	"boss_moonwatch": ["oculus", Vector2(108, 140), 73.0, Color("#97c3d4")],
	"boss_tide_matriarch": ["tide_gauge", Vector2(522, 175), 71.0, Color("#77c8bc")],
	"boss_tidewarden_grotto": ["wreck_iron", Vector2(511, 170), 128.0, Color("#8ba9cf")],
}
const TRANSITIONS := {
	"boss_ossuary_well": "canto1:root_mother_uproot",
	"boss_moonwatch": "canto1:moonwatch_beast_break_chain",
	"boss_tide_matriarch": "canto1:tide_eye_matriarch_wake_eyes",
	"boss_tidewarden_grotto": "canto1:tidewarden_shudder",
}

var stage: String
var phase_two := false
var resting := false
var _stress := {}
var _high_tide: Tween
var _surge := 0.0
var _accent: PointLight2D
var _object: Sprite2D


func build(id: String) -> bool:
	if not STAGES.has(id):
		return false
	var card: Array = STAGES[id]
	var texture := load(ART + "arena_" + str(card[0]) + ".png") as Texture2D
	if texture == null:
		return false
	stage = id
	_object = Sprite2D.new()
	_object.texture = texture
	_object.position = card[1]
	_object.scale = Vector2.ONE * (float(card[2]) / texture.get_width())
	_object.offset.y = -texture.get_height() / 2.0
	_object.texture_filter = CanvasItem.TEXTURE_FILTER_NEAREST
	add_child(_object)
	_accent = PointLight2D.new()
	SceneLighting.configure_point(_accent, _object.position - Vector2(0, 24), 146.0, false)
	_accent.range_z_min = -1
	_accent.range_z_max = -1
	_accent.color = card[3]
	add_child(_accent)
	_refresh()
	return true


func sync(fighters: Array) -> void:
	_stress.clear()
	for fighter: Dictionary in fighters:
		if fighter["side"] == "party" and not fighter.get("dead", false):
			_stress[fighter["id"]] = int(fighter.get("stress", 0))
	_refresh()


func reset() -> void:
	phase_two = false
	resting = false
	_stress.clear()
	_surge = 0.0
	if _high_tide != null:
		_high_tide.kill()
	_refresh()


func apply(event: Dictionary) -> void:
	match event["type"]:
		"action_resolved":
			var skill: String = event["skill_id"]
			if skill == TRANSITIONS[stage]:
				phase_two = true
			if stage == "boss_tide_matriarch" and skill in [
					"canto1:tide_eye_matriarch_high_tide", "canto1:tide_eye_matriarch_spring_tide"]:
				if _high_tide != null:
					_high_tide.kill()
				_surge = 0.5
				_high_tide = create_tween()
				_high_tide.tween_method(_fade_tide, _surge, 0.0, 1.4)
		"stress_changed":
			if _stress.has(event["member_id"]):
				_stress[event["member_id"]] = int(event["stress"])
		"battle_ended":
			resting = event["outcome"] == "victory"
		_:
			return
	_refresh()


func _fade_tide(value: float) -> void:
	_surge = value
	_refresh()


func _refresh() -> void:
	var energy := 0.20
	if phase_two:
		energy += 0.34
	if stage == "boss_tidewarden_grotto" and not _stress.is_empty():
		var highest: int = _stress.values().max()
		energy += 0.18 * mini(3, highest / 25)
	_object.self_modulate = Color("#9a9e99") if resting else Color.WHITE
	_accent.enabled = SceneLighting.enabled
	_accent.energy = 0.08 if resting else energy + _surge
