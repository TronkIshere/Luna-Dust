extends SceneTree
## Exercises the Canto I mix with public view shapes and records the master bus on request.

const Mix := preload("res://src/presentation/audio_mix.gd")

var mix: Node
var layers := {}
var cues: Array[String] = []
var failures := 0
var recorder: AudioEffectRecord


func _initialize() -> void:
	_run.call_deferred()


func _run() -> void:
	mix = root.get_node("AudioMix")
	mix.layer_changed.connect(func(slot: String, source: String) -> void: layers[slot] = source)
	mix.cue_played.connect(func(cue: String) -> void: cues.append(cue))
	_test_assets()
	_test_settings()
	var capture := ""
	for flag: String in OS.get_cmdline_user_args():
		if flag.begins_with("--audio-capture="):
			capture = flag.trim_prefix("--audio-capture=")
	if not capture.is_empty():
		recorder = AudioEffectRecord.new()
		recorder.format = AudioStreamWAV.FORMAT_16_BITS
		AudioServer.add_bus_effect(0, recorder)
		recorder.set_recording_active(true)

	mix.place("title")
	_expect(_layer("Music", "m01-title.mp3"), "Title track")
	await _settle(capture)
	mix.place("prologue")
	_expect(_layer("Music", "m02-whispers-in-the-fog.ogg") and _layer("Detail", "a01-shore-wave.wav"), "Prologue and coast")
	await _settle(capture)
	mix.place("sanctuary")
	_expect(_layer("Music", "m03-sanctuary.mp3") and _layer("Ambience", "a06-restaurant-chatter.ogg"), "Sanctuary bed")
	await _settle(capture)
	mix.place("guild")
	_expect(_layer("Music", "m04-guild-hall.wav") and _layer("Detail", "a08-dust-fire-hum.ogg"), "Guild hall and dust fire")
	await _settle(capture)
	for id in ["bounty", "memorial", "credits", "ending", "epilogue"]:
		_expect(Mix.SCENES.has(id), "Known scene " + id)
		mix.place(id)
		_expect(_layer("Music", Mix.SCENES[id][0]), "Music for " + id)
		await _settle(capture)

	mix.observe_exploration(_exploration_view("ruins_hall", "bright", 10))
	_expect(_layer("Music", "m05-bright.ogg"), "Bright Ruins")
	await _settle(capture)
	mix.observe_exploration(_exploration_view("ruins_hall", "dark", 35))
	_expect(_layer("Music", "m05-dark.ogg"), "Dark Ruins")
	await _settle(capture)
	mix.observe_exploration(_exploration_view("ruins_hall", "pitch", 54))
	_expect(layers.get("Music") == "" and _layer("Ambience", "a10-pitch-bed.ogg"), "Pitch musical dropout")
	await _settle(capture)
	mix.observe_exploration(_exploration_view("camp", "dark", 79))
	_expect(_layer("Ambience", "a04-fireplace.wav"), "Safe-room campfire")
	await _settle(capture)
	var injured := _exploration_view("ruins_hall", "dark", 79)
	injured["expedition"]["party"][0]["hp"] = 0
	mix.observe_exploration(injured)
	_expect(layers.get("Heartbeat") == "combat/s01-last-breath-heartbeat.wav", "Living member on Last Breath outside combat")
	await _settle(capture)
	injured["expedition"]["party"][0]["hp"] = 1
	mix.observe_exploration(injured)
	_expect(layers.get("Heartbeat") == "", "Recovered exploration member clears heartbeat")
	mix.exploration("tidecaves", "bright", false, false, 5)
	_expect(_layer("Ambience", "a05-low-water.mp3") and _layer("Music", "m06-tidecaves.wav"), "Tidecaves low water")
	await _settle(capture)
	mix.exploration("tidecaves", "bright", false, true, 5)
	_expect(_layer("Tide", "m06-tide-pad.ogg") and cues.has("library/a05-surge.wav"), "High-tide swell and surge")
	await _settle(capture)
	mix.exploration("tidecaves", "bright", false, false, 5)
	_expect(layers.get("Tide") == "", "Return to low water")

	var view := {
		"round": 1,
		"combatants": [{"side": "party", "stress": 30, "last_breath": false}],
		"intents": [{"enemy_id": "a", "intent_type": "attack"},
			{"enemy_id": "b", "intent_type": "debuff"}, {"enemy_id": "c", "intent_type": "other"}],
	}
	cues.clear()
	mix.combat(view, [{"type": "light_changed", "delta": -4, "band": "pitch"}])
	_expect(_layer("Music", "m07-combat.ogg"), "Standard combat")
	_expect(_layer("Ambience", "a10-pitch-bed.ogg"), "Same-response Pitch encounter uses the accepted light band")
	_expect(cues == ["intent/attack.wav"], "Intents do not overlap")
	mix.combat(view)
	await create_timer(1.25).timeout
	_expect(cues == ["intent/attack.wav", "intent/debuff.wav", "intent/other.wav"], "Distinct public cues play once on repeated view")
	view["intents"][1]["target_id"] = "knight"
	view["intents"][1]["skill_id"] = "canto1:rogue_mark"
	mix.combat(view)
	_expect(cues.size() == 3, "Changing visible skill metadata does not replay the same cue")
	cues.clear()
	view["round"] = 2
	mix.combat(view)
	view["intents"].remove_at(2)
	view["intents"][1]["intent_type"] = "other"
	mix.combat(view)
	await create_timer(1.0).timeout
	_expect(cues == ["intent/attack.wav", "intent/other.wav"], "Pending intents update when an enemy cue changes or is withdrawn")
	view["combatants"][0]["stress"] = 90
	view["combatants"][0]["last_breath"] = true
	mix.combat(view)
	var active: Dictionary = mix.get("_layers")
	_expect(layers.get("Heartbeat") == "combat/s01-last-breath-heartbeat.wav", "Last Breath heartbeat")
	_expect(active["Music"]["level"] == -17.5 and active["Heartbeat"]["player"].bus == &"SFX", "Stress attenuation and SFX bus")
	await _settle(capture)
	mix.observe_event({"type": "stress_break", "affliction": "haunted"})
	mix.observe_event({"type": "stress_break", "clarity": "lucid"})
	mix.observe_event({"type": "status_applied", "status": {"status_id": "bleed"}})
	mix.observe_event({"type": "status_tick", "status_id": "bleed"})
	mix.observe_event({"type": "light_changed", "delta": -1, "band": "dark"})
	mix.observe_event({"type": "item_used", "item_id": "canto1:clean_bandage"})
	_expect(cues.has("special/s02-break-sting.wav") and cues.has("special/s03-clarity-sting.wav"), "Break and clarity cues")
	_expect(cues.has("combat/c09-bleed-apply.wav") and cues.has("combat/c09-bleed-tick.wav"), "Apply and tick cues")
	_expect(cues.has("exploration/e12-light-drop.wav") and cues.has("combat/c13-bandage.wav"), "Accepted light and item events")
	_expect(layers.get("Ambience") == "", "Combat clears Pitch ambience after the accepted light change")
	cues.clear()
	mix.observe_event({"type": "action_resolved", "skill_id": "canto1:tide_eye_matriarch_high_tide",
		"result": "hit", "hp_delta": 0})
	_expect(not cues.has("combat/c02-light-hit.wav"), "Zero-HP tidal displacement has no generic physical hit sound")
	mix.observe_event({"type": "action_resolved", "skill_id": "watch_mend", "result": "hit", "hp_delta": 4})
	_expect(cues.has("skills/alice-healing.wav") and not cues.has("combat/c02-light-hit.wav"),
		"A confirmed heal without a dedicated cue uses the healing sound")
	cues.clear()
	mix.observe_event({"type": "unit_died", "source": "fled", "unit_id": "merfolk"})
	_expect(cues == ["enemies/maddened-merfolk-retreat.wav"], "Fleeing Merfolk use the retreat cue")
	await _settle(capture)
	view["combatants"][0]["last_breath"] = false
	view["combatants"].append({"side": "enemy", "type_id": "canto1:root_mother"})
	mix.combat(view)
	_expect(_layer("Music", "m08-root-mother.mp3") and layers.get("Heartbeat") == "", "Boss entry and cleared heartbeat")
	await _settle(capture)
	mix.observe_event({"type": "action_resolved", "skill_id": "canto1:root_mother_uproot", "result": "hit"})
	_expect(_layer("Music", "m08-root-mother-variant.ogg") and cues.has("special/s07-boss-phase-change.wav"), "Boss phase transition")
	await _settle(capture)
	for boss: Dictionary in [
		{"type": "canto1:moonwatch_beast", "track": "m09-moonwatch.mp3", "tell": "canto1:moonwatch_beast_break_chain"},
		{"type": "canto1:tide_eye_matriarch", "track": "m10-matriarch.mp3", "tell": "canto1:tide_eye_matriarch_wake_eyes"},
		{"type": "canto1:tidewarden", "track": "m11-tidewarden.ogg", "tell": "canto1:tidewarden_shudder"},
	]:
		view["combatants"][1]["type_id"] = boss["type"]
		mix.combat(view)
		_expect(_layer("Music", boss["track"]), "Boss entry for " + boss["type"])
		var phase_cues := cues.count("special/s07-boss-phase-change.wav")
		mix.observe_event({"type": "action_resolved", "skill_id": boss["tell"], "result": "hit"})
		_expect(_layer("Music", boss["track"]) and cues.count("special/s07-boss-phase-change.wav") == phase_cues + 1,
				"Phase cue for " + boss["type"])
		await _settle(capture)
	cues.clear()
	mix.result({"ending": "party_wipe"})
	_expect(cues == ["library/m13-party-wipe.ogg"], "Wipe sting")
	await _settle(capture, 11.0)
	cues.clear()
	mix.result({"outcome": "retreat", "ending": "desperate_retreat"})
	_expect(cues == ["special/s11-retreat.wav"], "Retreat plays only the retreat sting")
	await _settle(capture, 1.2)
	cues.clear()
	mix.result({"ending": "full_extraction"})
	_expect(cues == ["library/m12-victory.wav"], "Clean victory sting")
	await _settle(capture, 12.15)
	cues.clear()
	mix.result({"ending": "full_extraction", "settlement": {"deaths": [{}]}})
	_expect(_layer("Music", "m15-settlement.ogg") and cues == ["library/m12-victory.wav", "library/m14-permanent-death.ogg"],
			"Victory with permanent loss uses settlement, victory and death cues")
	await _settle(capture, 2.0)
	mix.exploration("ruins", "pitch", false, false, 20)
	mix.place("title")
	mix.combat({"combatants": []})
	_expect(layers.get("Ambience") == "", "Previous expedition darkness clears on title return")
	if recorder != null:
		recorder.set_recording_active(false)
		var clip := recorder.get_recording()
		_expect(clip != null and clip.get_length() > 0.0, "Recorded audio from the master bus")
		if clip != null:
			_expect(clip.save_to_wav(capture) == OK, "Wrote mix capture")
		AudioServer.remove_bus_effect(0, 0)
	mix.queue_free()
	await create_timer(0.25).timeout
	quit(0 if failures == 0 else 1)


func _test_assets() -> void:
	var path: String = Mix.ROOT
	var manifest = JSON.parse_string(FileAccess.get_file_as_string(path + "remaining-sfx-qa.json"))
	var loaded := 0
	if manifest is Dictionary:
		for asset: Dictionary in manifest.get("assets", []):
			if ResourceLoader.exists(path + asset["path"]):
				loaded += 1
	_expect(loaded == 151, "All mapped exploration, skill, enemy and special assets are available")
	var intents := 0
	for cue: String in ["attack", "debuff", "other", "melee", "heavy", "ranged", "stress", "heal_buff", "displacement", "guard_taunt", "summon"]:
		if ResourceLoader.exists(path + "intent/" + cue + ".wav"):
			intents += 1
	_expect(intents == 11, "All public and authored intent assets are available")
	_expect(FileAccess.file_exists(path + "library/ATTRIBUTION.md") and FileAccess.file_exists(path + "library/a01-shore-wave.flac")
			and FileAccess.file_exists(path + "library/a05-surge.flac"), "Exact sources and library credits are available")


func _test_settings() -> void:
	for property: String in ["master", "music", "sfx", "ambience"]:
		var saved = GameSettings.value(property)
		GameSettings.set_value(property, 0.0, false)
		var bus := AudioServer.get_bus_index(GameSettings.BUSES[property])
		_expect(bus >= 0 and AudioServer.is_bus_mute(bus), "Settings mute " + property)
		GameSettings.set_value(property, saved, false)


func _exploration_view(room: String, light: String, stress: int) -> Dictionary:
	return {"type": "exploration", "expedition": {"room_template": room, "light_band": light, "party": [{"stress": stress}]}}


func _layer(slot: String, source: String) -> bool:
	return layers.get(slot) == "library/" + source


func _settle(capture: String, seconds := 0.72) -> void:
	if not capture.is_empty():
		await create_timer(seconds).timeout


func _expect(condition: bool, label: String) -> void:
	if not condition:
		failures += 1
		printerr("FAIL ", label)
	else:
		print("PASS ", label)
