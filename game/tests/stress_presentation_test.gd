extends SceneTree

const VALUES := [0, 25, 50, 75, 100]
var failures := 0


func _initialize() -> void:
	run.call_deferred()


func run() -> void:
	root.content_scale_size = Vector2i(640, 360)
	root.size = Vector2i(640, 360)
	var app := (load("res://scenes/expedition.tscn") as PackedScene).instantiate()
	root.add_child(app)
	await process_frame
	app.get_node("UI/Status").hide()
	var stress := app.get_node("UI/StressPresentation") as StressPresentation
	var arena := app.get_node("Arena") as RankedArena
	var hud := app.get_node("UI/CombatHud") as CombatHud
	var capture := not OS.get_cmdline_user_args().is_empty() and DisplayServer.get_name() != "headless"
	var tiers := Image.create_empty(1280, 1080, false, Image.FORMAT_RGB8) if capture else null
	var breaks := Image.create_empty(1280, 1440, false, Image.FORMAT_RGB8) if capture else null

	check(StressPresentation.tier_index(24) == 0 and StressPresentation.tier_index(49) == 1
		and StressPresentation.tier_index(74) == 2 and StressPresentation.tier_index(99) == 3, "Stress tier boundaries")
	for index in range(VALUES.size()):
		var fractured := index == 3
		var view := snapshot(VALUES[index], "fractured" if fractured else "normal")
		check(bool(app.call("_prepare_arena", view)), "Prepare production arena")
		check(hud.present(view) == OK, "Present combat HUD")
		var tier_name := TranslationServer.translate(StressPresentation.TIERS[index])
		check(stress.tier.text.contains(tier_name), "Tier " + tier_name)
		check(stress.shows_fracture() == fractured and not stress.warning.visible, "Frame follows authority")
		check((arena.sprites()["knight_1"].material != null) == (index != 0), "Selected character tier shading")
		check(arena.sprites()["foe_watchman"].material == null, "Enemy art stays legible")
		if capture:
			await record(tiers, index)
	if capture:
		await _measure_stage(app, arena, hud)

	var affected := snapshot(80, "fractured")
	var before := affected.duplicate(true)
	app.call("_present_stress", affected)
	hud.present(affected)
	await process_frame
	check(app.find_children("*", "CheckButton", true, false).is_empty() and app.find_children("*", "CheckBox", true, false).is_empty(),
		"No accessibility or motion switch sits in the play screen (they live in Settings, #299)")
	GameSettings.set_value("plain_warning", true, false)
	check(stress.warning.visible and stress.warning.atr(stress.warning.text) == "UNRELIABLE" and not stress.shows_fracture(),
		"Accessible label replaces the fractured border")
	check(arena.sprites()["knight_1"].material == null and affected == before, "Accessibility changes presentation only")
	if capture:
		await record(tiers, 5)
	app.call("_present_stress", snapshot(80, "normal"))
	check(not stress.warning.visible and not stress.shows_fracture(), "Fraying alone cannot activate an unreliable warning")
	GameSettings.set_value("plain_warning", false, false)
	GameSettings.set_value("distortion_off", true, false)
	app.call("_present_stress", snapshot(80, "normal"))
	check(arena.sprites()["knight_1"].material == null, "Distortion off removes the stress shading at once")
	GameSettings.set_value("distortion_off", false, false)
	app.call("_present_stress", snapshot(35, "fractured"))
	check(stress.shows_fracture(), "Distortion stays flagged below Fraying")
	check(stress.present(snapshot(40, "unknown")) == ERR_INVALID_DATA and stress.shows_fracture(),
		"Invalid distortion frame is rejected with no display mutation")
	check(stress.present(snapshot(101, "normal")) == ERR_INVALID_DATA and stress.shows_fracture(),
		"Invalid stress score is rejected with no display mutation")
	check(stress.present({"type": "exploration", "expedition": {"party": [
		{"id": "knight_1", "stress": 20}, {"id": "rogue_2", "stress": 55},
	]}}, "rogue_2") == OK and stress.tier.text.contains("Distressed 55") and not stress.shows_fracture(),
		"Exploration follows the selected member and clears combat distortion")

	var kinds: Array[Dictionary] = []
	for key: String in StressPresentation.AFFLICTIONS:
		kinds.append({"type": "stress_break", "member_id": "knight_1", "source": "darkness", "affliction": key})
	for key: String in StressPresentation.CLARITIES:
		kinds.append({"type": "stress_break", "member_id": "knight_1", "source": "darkness", "clarity": key})
	kinds.append({"type": "stress_collapse", "member_id": "knight_1", "source": "darkness"})
	kinds.append({"type": "stress_tic", "member_id": "knight_1", "tic": "clenched_fist"})
	var queue := app.get_node("Arena/Queue") as PresentationQueue
	for index in range(kinds.size()):
		stress.reset()
		var event := kinds[index]
		var value := 40 if event.has("clarity") else (100 if event["type"] == "stress_collapse" else 70)
		var view := snapshot(value, "normal")
		if event["type"] == "stress_collapse":
			view["combatants"][0]["hp"] = 0
			view["combatants"][0]["last_breath"] = true
		app.call("_prepare_arena", view)
		hud.present(view)
		var routed: Array = app.call("_expedition_events", [event], false)
		check(routed == [event] and queue.enqueue(routed) == OK, "Stress event is routed from the real expedition")
		if index % 2 == 1:
			queue.skip()
		await queue.drained
		var label := stress.bark if event["type"] == "stress_tic" else stress.banner
		var expected := str(event.get("affliction", event.get("clarity",
			"Collapse" if event["type"] == "stress_collapse" else "Keep your grip")))
		check(label.visible and label.text.contains(expected.capitalize() if index < 7 else expected),
			"Visible cue for " + expected)
		if capture:
			await record(breaks, index)

	var old_bark := stress.bark.text
	check(stress.present_event({"type": "stress_tic", "member_id": "knight_1", "tic": "unknown"}) == ERR_INVALID_DATA
		and stress.bark.text == old_bark, "Unknown Tic is rejected")
	var invalid := {"type": "stress_break", "member_id": "knight_1", "source": "darkness",
		"affliction": "haunted", "clarity": "lucid"}
	check(stress.present_event(invalid) == ERR_INVALID_DATA and not stress.banner.visible, "Ambiguous break is rejected")
	stress.present_event(kinds[0])
	stress.present_event(kinds[4])
	check(stress.banner.text.contains("Wrathful"), "Multiple breaks keep their presentation order")
	(stress.get_node("%BannerTimer") as Timer).timeout.emit()
	check(stress.banner.text.contains("Lucid"), "The next break is shown after the first")
	stress.reset()
	check(not stress.visible and not stress.banner.visible and not stress.bark.visible and not stress.shows_fracture(),
		"Leaving the expedition clears all stress visuals")
	if capture:
		var destination: String = OS.get_cmdline_user_args()[0]
		check(tiers.save_png(destination.path_join("P3_65_STRESS_TIERS.png")) == OK, "Save visual tier evidence")
		check(breaks.save_png(destination.path_join("P3_65_STRESS_BREAKS.png")) == OK, "Save visual break evidence")
	quit(1 if failures else 0)


func snapshot(value: int, frame: String) -> Dictionary:
	return {"type": "combat", "frame": frame, "active_actor_id": "knight_1", "round": 1, "light": 57,
		"turn_order": ["knight_1", "foe_watchman"], "combatants": [
			fighter("knight_1", "party", value), fighter("foe_watchman", "enemy", 0),
		], "intents": [{"enemy_id": "foe_watchman", "intent_type": "other" if frame == "fractured" else "attack"}],
		"actions": [], "items": [], "move_target_ids": [], "retreat": {"available": false}}


func _measure_stage(app: Node, arena: RankedArena, hud: CombatHud) -> void:
	var frame := snapshot(86, "fractured")
	var party := ["knight_1", "rogue_2", "dustreader_3", "priestess_4"]
	var opponents := ["lamp_keeper", "tide_eye", "crystal_sentinel", "tide_caller"]
	var members: Array[Dictionary] = []
	for rank in 4:
		var ally := fighter(party[rank], "party", 86 if rank == 0 else 0)
		ally["rank"] = rank + 1
		members.append(ally)
		var enemy := fighter("foe_" + str(rank), "enemy", 0)
		enemy["rank"] = rank + 1
		enemy["type_id"] = "canto1:" + opponents[rank]
		members.append(enemy)
	frame["combatants"] = members
	frame["turn_order"] = members.map(func(unit: Dictionary) -> String: return unit["id"])
	frame["intents"] = []
	check(app.call("_prepare_arena", frame) and hud.present(frame) == OK, "Prepare full formation stress fixture")
	arena.set_ruins_stage("tidecaves_pool")
	var vsync := DisplayServer.window_get_vsync_mode()
	DisplayServer.window_set_vsync_mode(DisplayServer.VSYNC_DISABLED)
	var samples: Array[float] = []
	for index in 153:
		var began := Time.get_ticks_usec()
		await process_frame
		await RenderingServer.frame_post_draw
		if index >= 33:
			samples.append((Time.get_ticks_usec() - began) / 1000.0)
	samples.sort()
	print("STRESS FRAME MS frame_count=%d p50=%.2f p95=%.2f max=%.2f" % [samples.size(), samples[59], samples[113], samples.back()])
	DisplayServer.window_set_vsync_mode(vsync)
	arena.set_ruins_stage("")


func fighter(id: String, side: String, value: int) -> Dictionary:
	return {"id": id, "side": side, "rank": 1, "rank_size": 1, "hp": 10, "max_hp": 12,
		"last_breath": false, "dead": false, "stress": value, "statuses": []}


func record(sheet: Image, index: int) -> void:
	await RenderingServer.frame_post_draw
	var image := root.get_texture().get_image()
	image.convert(Image.FORMAT_RGB8)
	image.resize(640, 360, Image.INTERPOLATE_NEAREST)
	sheet.blit_rect(image, Rect2i(0, 0, 640, 360), Vector2i((index % 2) * 640, floori(index / 2.0) * 360))


func check(ok: bool, description: String) -> void:
	print("PASS " if ok else "FAIL ", description)
	if not ok:
		failures += 1
