class_name CantoAudio
extends Node
## Presentation-only Canto I mix. Only accepted public views and events drive it.

signal layer_changed(slot: String, cue: String)
signal cue_played(cue: String)

const ROOT := "res://assets/audio/canto1/"
const QUIET := -72.0
const FADE := 0.32
const PUBLIC_INTENTS := ["attack", "debuff", "other"]
const BOSS_TRACKS := {
	"canto1:root_mother": "m08-root-mother.mp3",
	"canto1:moonwatch_beast": "m09-moonwatch.mp3",
	"canto1:tide_eye_matriarch": "m10-matriarch.mp3",
	"canto1:tidewarden": "m11-tidewarden.ogg",
}
const PHASE_TELLS := {
	"canto1:root_mother_uproot": "canto1:root_mother",
	"canto1:moonwatch_beast_break_chain": "canto1:moonwatch_beast",
	"canto1:tide_eye_matriarch_wake_eyes": "canto1:tide_eye_matriarch",
	"canto1:tidewarden_shudder": "canto1:tidewarden",
}
const SCENES := {
	"title": ["m01-title.mp3", ""],
	"prologue": ["m02-whispers-in-the-fog.ogg", "a02-wind-loop.ogg"],
	"sanctuary": ["m03-sanctuary.mp3", "a06-restaurant-chatter.ogg"],
	"guild": ["m04-guild-hall.wav", "a07-wood-creak.ogg"],
	"memorial": ["m16-memorial.ogg", ""],
	"bounty": ["m17-bounty.mp3", ""],
	"credits": ["m18-credits.ogg", ""],
	"ending": ["m19-niche.mp3", ""],
	"epilogue": ["m19-epilogue.ogg", ""],
}
const EVENT_CUES := {
	"deathblow": "combat/c16-deathblow-check.wav",
	"rank_changed": "combat/c10-move-swap.wav",
	"room_entered": "exploration/e01-stone-walk.wav",
	"gear_recovered": "exploration/e18-corpse-looting.wav",
	"curio_resolved": "exploration/e09-curio-search.wav",
	"camped": "exploration/e14-camp-setup.wav",
	"stress_collapse": "special/s02-break-sting.wav",
}
const ITEM_CUES := {
	"canto1:murky_water": "combat/c12-drink.wav",
	"canto1:clean_bandage": "combat/c13-bandage.wav",
	"canto1:hard_bread": "combat/c14-eat.wav",
}
const HIT_CUES := {
	"hit": "c02-light-hit.wav", "critical": "c04-critical.wav", "miss": "c05-miss.wav",
	"dodge": "c06-dodge.wav", "guard": "c07-guard-spark.wav",
}
const STATUS_CUES := ["bleed", "blight", "stun", "mark", "weaken", "blind", "guard", "taunt"]

var _layers: Dictionary = {}
var _intents: Dictionary = {}
var _intent_round := -1
var _intent_player: AudioStreamPlayer
var _pending_intents: Dictionary = {}
var _boss := ""
var _boss_phase := 1
var _light := "bright"
var _mode := ""
var _skill_files: Dictionary = {}
var _stress := 0
var _high_tide := false
var _closing := false


static func for_tree(tree: SceneTree) -> CantoAudio:
	return tree.root.get_node("AudioMix") as CantoAudio


func _ready() -> void:
	get_tree().auto_accept_quit = false
	get_tree().root.close_requested.connect(request_quit)
	_intent_player = AudioStreamPlayer.new()
	_intent_player.bus = &"SFX"
	_intent_player.volume_db = -12.0
	add_child(_intent_player)
	_intent_player.finished.connect(_play_next_intent)
	var manifest = JSON.parse_string(FileAccess.get_file_as_string(ROOT + "remaining-sfx-qa.json"))
	if manifest is Dictionary:
		for entry: Dictionary in manifest.get("assets", []):
			if entry.get("path", "").begins_with("skills/"):
				_skill_files[entry["subject"]] = entry["path"]


func _exit_tree() -> void:
	_stop_players()


func request_quit(exit_code := 0) -> void:
	if _closing:
		return
	_closing = true
	var tree := get_tree()
	_stop_players()
	for player: AudioStreamPlayer in get_children():
		player.queue_free()
	# AudioServer releases stopped playback on a subsequent mix update.
	await tree.create_timer(0.25).timeout
	tree.quit(exit_code)


func _stop_players() -> void:
	_pending_intents.clear()
	for layer: Dictionary in _layers.values():
		var fade: Tween = layer["tween"]
		fade.kill()
	_layers.clear()
	for player: AudioStreamPlayer in get_children():
		player.stop()
		player.stream = null


func place(id: String) -> void:
	if not SCENES.has(id):
		return
	var sources: Array = SCENES[id]
	_reset_encounter()
	_heartbeat(false)
	_mode = id
	_bed("Music", sources[0], -12.0)
	_bed("Ambience", sources[1], -22.0)
	_bed("Tide", "", QUIET)
	var detail := "a01-shore-wave.wav" if id == "prologue" else "a08-dust-fire-hum.ogg" if id == "guild" else ""
	_bed("Detail", detail, -29.0)
	_light = "bright"
	_high_tide = false


func exploration(region: String, light: String, safe: bool, high_tide: bool, stress: int, last_breath := false) -> void:
	_reset_encounter()
	_heartbeat(last_breath)
	_mode = "exploration"
	_light = light
	var tidecaves := region == "tidecaves"
	var music := "m06-tidecaves.wav" if tidecaves else "m05-bright.ogg" if light == "bright" else "m05-dark.ogg"
	var ambience := "a05-low-water.mp3" if tidecaves else "a03-dungeon-ambience.ogg"
	if safe:
		ambience = "a04-fireplace.wav"
	elif light == "pitch":
		music = ""
		ambience = "a10-pitch-bed.ogg"
	_bed("Music", music, -17.0 if safe else _music_level(stress))
	_bed("Ambience", ambience, -21.0 if safe else -26.0)
	_bed("Tide", "m06-tide-pad.ogg" if tidecaves and high_tide and not safe and light != "pitch" else "", -24.0)
	_bed("Detail", "", QUIET)
	if tidecaves and high_tide and not _high_tide:
		play("library/a05-surge.wav", -21.0)
	_high_tide = tidecaves and high_tide


func combat(view: Dictionary, accepted_events: Array = []) -> void:
	if _closing:
		return
	for event: Dictionary in accepted_events:
		if event.get("type") == "light_changed":
			_light = str(event.get("band", _light))
	var next_boss := ""
	var stress := 0
	var last_breath := false
	for fighter: Dictionary in view.get("combatants", []):
		var type_id := str(fighter.get("type_id", ""))
		if BOSS_TRACKS.has(type_id):
			next_boss = type_id
		if fighter.get("side") == "party" and not fighter.get("dead", false):
			stress = maxi(stress, int(fighter.get("stress", 0)))
			last_breath = last_breath or bool(fighter.get("last_breath", false))
	if _mode != "combat" or _boss != next_boss:
		_boss_phase = 1
		_intents.clear()
		_intent_round = -1
		_pending_intents.clear()
		_intent_player.stop()
	_mode = "combat"
	_boss = next_boss
	_stress = stress
	_combat_music()
	_bed("Ambience", "a10-pitch-bed.ogg" if _light == "pitch" else "", -31.0)
	_bed("Tide", "", QUIET)
	_bed("Detail", "", QUIET)
	_heartbeat(last_breath)
	_observe_intents(view)


func result(view: Dictionary) -> void:
	_reset_encounter()
	_heartbeat(false)
	_mode = "result"
	_bed("Music", "m15-settlement.ogg", -23.0)
	_bed("Ambience", "", QUIET)
	_bed("Tide", "", QUIET)
	_bed("Detail", "", QUIET)
	var wipe: bool = view.get("ending") == "party_wipe" or view.get("outcome") == "defeat"
	var retreat: bool = view.get("ending") == "desperate_retreat" or view.get("outcome") == "retreat"
	if retreat:
		play("special/s11-retreat.wav")
	else:
		play("library/m13-party-wipe.ogg" if wipe else "library/m12-victory.wav")
	var settlement: Dictionary = view.get("settlement", {})
	if not wipe and not settlement.get("deaths", []).is_empty():
		play("library/m14-permanent-death.ogg", -15.0)


func observe_event(event: Dictionary) -> void:
	var kind := str(event.get("type", ""))
	if EVENT_CUES.has(kind):
		play(EVENT_CUES[kind])
	match kind:
		"unit_died":
			play({"fled": "enemies/maddened-merfolk-retreat.wav", "stilled": "special/s14-heart-stilled.wav"}
					.get(event.get("source"), "combat/c15-death-fall.wav"))
		"turn_started":
			play("ui/u17-turn-start.wav", -22.0)
		"trap_resolved":
			if not event.get("success", false):
				play("exploration/e10-trap-trigger.wav")
		"light_changed":
			_light = str(event.get("band", _light))
			if _mode == "combat":
				_bed("Ambience", "a10-pitch-bed.ogg" if _light == "pitch" else "", -31.0)
			var delta := int(event.get("delta", 0))
			if delta != 0:
				play("exploration/e11-lantern-refuel.wav" if delta > 0 else "exploration/e12-light-drop.wav", -18.0)
		"item_used":
			var item := str(event.get("item_id", ""))
			if ITEM_CUES.has(item):
				play(ITEM_CUES[item], -18.0)
		"meal":
			if int(event.get("eaten", 0)) > 0:
				play("combat/c14-eat.wav", -18.0)
		"stress_break":
			play("special/s03-clarity-sting.wav" if event.has("clarity") else "special/s02-break-sting.wav")
		"boss_cue":
			match event.get("cue", ""):
				"closed": play("special/s15-oculus-dark.wav", -17.0)
				"burn": play("special/s15-root-bed-oil.wav", -17.0)
				"drain":
					if event.get("skill_id") == "canto1:open_sluice":
						play("special/s15-sluice-drain.wav", -17.0)
		"action_resolved":
			var skill_id := str(event.get("skill_id", ""))
			var phase := CantoBossArt.phase_clip(skill_id, _boss) if not _boss.is_empty() else {}
			var next := int(phase.get("phase", 2 if PHASE_TELLS.get(skill_id) == _boss else 1))
			if next > _boss_phase:
				_boss_phase = next
				play("special/s07-boss-phase-change.wav")
				_combat_music()
			if _skill_files.has(skill_id):
				play(_skill_files[skill_id], -18.0)
			var hp_delta := int(event.get("hp_delta", 0))
			if hp_delta > 0 and not _skill_files.has(skill_id):
				play("skills/alice-healing.wav", -21.0)
			var outcome := str(event.get("result", ""))
			if HIT_CUES.has(outcome) and (hp_delta < 0 or outcome in ["miss", "dodge", "guard"]):
				play("combat/" + HIT_CUES[outcome])
		"status_applied", "status_tick":
			var status_data: Dictionary = event.get("status", {})
			var status := str(event.get("status_id", status_data.get("status_id", "")))
			if status in STATUS_CUES:
				var action := "apply" if kind == "status_applied" else "tick"
				play("combat/c09-%s-%s.wav" % [status, action], -18.0)


func observe_exploration(view: Dictionary) -> void:
	var data: Dictionary = view.get("expedition", {})
	var room := str(data.get("room_template", ""))
	var region := str(data.get("region", "tidecaves" if "tide" in room else "ruins"))
	var stress := 0
	var last_breath := false
	for member: Dictionary in data.get("party", []):
		stress = maxi(stress, int(member.get("stress", 0)))
		last_breath = last_breath or int(member.get("hp", 1)) == 0
	var safe := bool(data.get("safe", room in ["camp", "gate", "entry", "safe_room"]))
	var tide := str(data.get("tide", ""))
	exploration(region, str(data.get("light_band", "bright")), safe, tide in ["high", "rising"], stress, last_breath)


func play(cue: String, level := -12.0) -> void:
	if _closing:
		return
	var stream := _stream(cue, false)
	if stream == null:
		return
	var player := AudioStreamPlayer.new()
	player.bus = &"SFX"
	player.stream = stream
	player.volume_db = level
	add_child(player)
	player.finished.connect(player.queue_free)
	player.play()
	cue_played.emit(cue)


func _observe_intents(view: Dictionary) -> void:
	var round_number := int(view.get("round", 0))
	if round_number != _intent_round:
		_intents.clear()
		_pending_intents.clear()
		_intent_round = round_number
	var current := {}
	for intent: Dictionary in view.get("intents", []):
		var enemy := str(intent.get("enemy_id", ""))
		var category := str(intent.get("intent_type", "other"))
		if category not in PUBLIC_INTENTS:
			continue
		current[enemy] = category
	for enemy: String in _pending_intents.keys():
		if _pending_intents[enemy] != current.get(enemy):
			_pending_intents.erase(enemy)
	for enemy: String in current:
		if current[enemy] != _intents.get(enemy):
			_pending_intents[enemy] = current[enemy]
	_intents = current
	if not _intent_player.playing:
		_play_next_intent()


func _play_next_intent() -> void:
	if _closing:
		return
	while not _pending_intents.is_empty():
		var enemy: String = _pending_intents.keys().front()
		var cue := "intent/%s.wav" % _pending_intents[enemy]
		_pending_intents.erase(enemy)
		var stream := _stream(cue, false)
		if stream != null:
			_intent_player.stream = stream
			_intent_player.play()
			cue_played.emit(cue)
			return


func _combat_music() -> void:
	var source := str(BOSS_TRACKS.get(_boss, "m07-combat.ogg"))
	if _boss == "canto1:root_mother" and _boss_phase > 1:
		source = "m08-root-mother-variant.ogg"
	_bed("Music", source, _music_level(_stress) + (2.0 if _boss_phase > 1 else 0.0))


func _music_level(stress: int) -> float:
	return -13.0 - 1.5 * floorf(clampf(float(stress), 0.0, 100.0) / 25.0)


func _reset_encounter() -> void:
	_intents.clear()
	_intent_round = -1
	_pending_intents.clear()
	if is_instance_valid(_intent_player):
		_intent_player.stop()
	_boss = ""
	_boss_phase = 1


func _heartbeat(active: bool) -> void:
	_set_layer("Heartbeat", "combat/s01-last-breath-heartbeat.wav" if active else "", &"SFX", -18.0)


func _bed(slot: String, source: String, level: float) -> void:
	var bus: StringName = &"Music" if slot in ["Music", "Tide"] else &"Ambience"
	_set_layer(slot, "library/" + source if not source.is_empty() else "", bus, level)


func _set_layer(slot: String, cue: String, bus: StringName, level: float) -> void:
	if _closing:
		return
	var previous: Dictionary = _layers.get(slot, {})
	if cue == previous.get("cue", ""):
		if previous.has("player") and not is_equal_approx(float(previous["level"]), level):
			var old_fade: Tween = previous["tween"]
			old_fade.kill()
			previous["tween"] = _fade(previous["player"], level)
			previous["level"] = level
		return
	var stream := _stream(cue, true) if not cue.is_empty() else null
	if not cue.is_empty() and stream == null:
		return
	if previous.has("player"):
		var player: AudioStreamPlayer = previous["player"]
		var old_fade: Tween = previous["tween"]
		old_fade.kill()
		_fade(player, QUIET).tween_callback(player.queue_free)
	_layers.erase(slot)
	if stream != null:
		var player := AudioStreamPlayer.new()
		player.stream = stream
		player.bus = bus
		player.volume_db = QUIET
		add_child(player)
		player.play()
		_layers[slot] = {"cue": cue, "level": level, "player": player, "tween": _fade(player, level)}
	layer_changed.emit(slot, cue)


func _fade(player: AudioStreamPlayer, volume: float) -> Tween:
	var tween := player.create_tween()
	tween.tween_property(player, "volume_db", volume, FADE)
	return tween


func _stream(cue: String, loop: bool) -> AudioStream:
	var path := ROOT + cue
	if not ResourceLoader.exists(path):
		push_warning("Canto I audio resource missing: " + cue)
		return null
	var stream := load(path) as AudioStream
	if not loop or stream == null:
		return stream
	stream = stream.duplicate() as AudioStream
	if stream is AudioStreamOggVorbis or stream is AudioStreamMP3:
		stream.loop = true
	elif stream is AudioStreamWAV:
		stream.loop_mode = AudioStreamWAV.LOOP_FORWARD
		stream.loop_end = roundi(stream.get_length() * stream.mix_rate)
	return stream
