extends SceneTree

var failures := 0


func _initialize() -> void:
	_run.call_deferred()


func _run() -> void:
	Localization.set_language("en", false)
	var fixture: Dictionary = JSON.parse_string(FileAccess.get_file_as_string("res://tests/fixtures/combat_hud_view.json"))
	var hud := preload("res://scenes/ui/combat_hud.tscn").instantiate() as CombatHud
	var room := preload("res://scenes/ui/exploration_hud.tscn").instantiate() as ExplorationHud
	var stack := ScreenStack.new()
	root.add_child(stack)
	check(stack.push(room) == OK, "Exploration screen is shown")
	check(room.present({"type": "exploration", "room_id": "crypt"}) == OK, "Room ID comes from the exploration view")
	check(stack.push(hud) == OK and not room.visible, "Combat covers the exploration screen")
	check(hud.present({"type": "complete"}) == ERR_INVALID_DATA, "HUD explicitly rejects a noncombat view")
	check(hud.present({"type": "combat", "turn_order": [], "intents": [], "actions": []}) == ERR_INVALID_DATA,
		"Combat view requires combatants")
	check(hud.present(fixture["view"]) == OK, "HUD accepts the combat fixture")
	check(hud.initiative.text.contains("Scout") and hud.initiative.text.contains("Foe"), "Initiative uses the server turn order")
	check((hud.intents.get_child(0) as Label).text.contains("Attack → Scout"), "Intent uses the projected enemy target")
	var queries: Array[Dictionary] = []
	var commands: Array[Dictionary] = []
	hud.preview_requested.connect(func(query: Dictionary) -> void: queries.append(query))
	hud.command_requested.connect(func(command: Dictionary) -> void: commands.append(command))
	await process_frame

	var strike := hud.skills.get_child(0) as Button
	var guard := hud.skills.get_child(1) as Button
	strike.grab_focus()
	await process_frame
	var next := InputEventKey.new()
	next.keycode = KEY_TAB
	next.pressed = true
	root.push_input(next)
	await process_frame
	check(root.gui_get_focus_owner() == guard, "Tab moves between skill buttons")
	strike.pressed.emit()
	check(commands.is_empty() and queries == [{"type": "preview", "skill_id": "strike", "target_id": "foe"}],
		"Selecting a skill requests a preview and sends no command")
	var invalid_preview: Dictionary = fixture["preview"].duplicate()
	invalid_preview["hit_percent"] = "bad"
	check(hud.show_preview(invalid_preview) == ERR_INVALID_DATA, "HUD rejects a non-numeric matching hit preview")
	check(hud.show_preview(fixture["preview"]) == OK and hud.preview.text == "Hit 73%"
		and (hud.targets.get_child(0) as Button).tooltip_text == "Hit 73%",
		"Hit preview is the exact server value")
	var critical: Dictionary = fixture["preview"].duplicate()
	critical["crit_percent"] = 17
	check(hud.show_preview(critical) == OK and hud.preview.text == "Hit 73% / Crit 17%",
		"Hit and critical preview show both server percentages when supplied")
	hud.show_preview(fixture["preview"])
	check(hud.show_preview({"skill_id": "guard", "target_id": "foe", "hit_percent": 0}) == ERR_SKIP
		and hud.preview.text == "Hit 73%", "An unrelated preview does not overwrite the selected skill")
	check(hud.select_target("scout") == ERR_INVALID_PARAMETER and commands.is_empty(), "Invalid target emits no command")
	(hud.targets.get_child(0) as Button).pressed.emit()
	check(commands == [{"type": "use_skill", "skill_id": "strike", "target_id": "foe"}],
		"Target click sends the selected skill and target exactly once")
	await _test_combat_readout(hud, fixture["view"])
	check(stack.pop() == OK and room.visible and not hud.retreat.is_visible_in_tree(),
		"Returning to exploration hides the combat overlay")
	await _test_ranked_decision_readout(fixture["view"])
	print("Godot combat HUD: ", "PASS" if failures == 0 else "FAIL")
	quit(0 if failures == 0 else 1)


func _test_combat_readout(hud: CombatHud, view: Dictionary) -> void:
	var retreat_signals: Array[bool] = []
	hud.retreat_requested.connect(func() -> void: retreat_signals.append(true))
	hud.retreat.pressed.emit()
	check(hud.retreat.disabled and retreat_signals.is_empty(), "Unavailable retreat cannot emit intent")
	hud.set_retreat_available(true, "Leave combat and return to the last room")
	hud.retreat.pressed.emit()
	check(retreat_signals == [true] and hud.retreat.tooltip_text.begins_with("Leave combat"),
		"Available retreat emits one intent and shows the caller's hint")

	var combatant: Dictionary = view["combatants"][0]
	combatant["hp"] = 0
	combatant["last_breath"] = true
	combatant["statuses"] = [{"status_id": "bleed", "remaining": 2, "stacks": 3}]
	hud.present(view)
	var last_breath_badge := hud.party_status.get_child(0)
	var bleed_badge := hud.party_status.get_child(1)
	var last_breath_text := last_breath_badge.get_node_or_null("Text") as Label
	var bleed_text := bleed_badge.get_node_or_null("Text") as Label
	check(hud.party_status.get_child_count() == 2
		and last_breath_text != null and last_breath_text.text.contains("Last Breath")
		and bleed_text != null and bleed_text.text.contains("Bleed")
		and bleed_badge.tooltip_text.contains("3 stacks"),
		"Status and Last Breath badges use visible combatant fields")
	_test_status_icons(hud, view)

	var queue := PresentationQueue.new()
	var feedback := CombatFeedback.new()
	root.add_child(queue)
	root.add_child(feedback)
	check(feedback.attach(queue, {}, null) == OK and hud.attach(queue) == OK,
		"HUD and feedback register presenters on the same queue")
	check(hud.attach(queue) == OK and feedback.attach(queue, {}, null) == OK,
		"A second encounter with the same queue can attach without double-registering")
	for event_type: String in ["battle_started", "round_started", "turn_started", "turn_skipped", "action_resolved",
			"hp_changed", "last_breath", "unit_died", "status_applied", "status_tick", "status_expired", "round_ended",
			"battle_ended"]:
		check(queue.has_presenter(event_type), "presenter for " + event_type)
	queue.enqueue([{"type": "last_breath", "unit_id": "scout"},
		{"type": "turn_started", "actor_id": "foe"}])
	await queue.drained
	check(hud.cue.text == "Scout is at Last Breath"
		and (hud.get_node("LastBreathAudio") as AudioStreamPlayer).stream != null,
		"Last Breath remains visible through the next turn cue and has a local audio cue")
	queue.enqueue([{"type": "status_tick", "unit_id": "scout", "status_id": "bleed"}])
	queue.skip()
	await queue.drained
	check(hud.cue.text == "Scout suffers Bleed", "Skip still applies the status cue")
	queue.queue_free()
	feedback.queue_free()


func _test_status_icons(hud: CombatHud, fixture: Dictionary) -> void:
	var view := fixture.duplicate(true)
	var fighter: Dictionary = view["combatants"][0]
	fighter["last_breath"] = false
	fighter["hp"] = fighter["max_hp"]
	fighter["statuses"] = []
	var icons := ["bleed", "blight", "stun", "mark", "weaken", "blind", "guard", "taunt"]
	for status: String in icons + ["empower", "ward"]:
		fighter["statuses"].append({"status_id": status, "remaining": 1})
	var previous: bool = GameSettings.value("colorblind_icons")
	GameSettings.set_value("colorblind_icons", false, false)
	check(hud.present(view) == OK, "Combat view accepts the standard status roster")
	var target_changes: Array = []
	var record := func(ids: Array) -> void: target_changes.append(ids)
	hud.targets_changed.connect(record)
	hud.set_input_locked(true)
	for colorblind: bool in [false, true]:
		GameSettings.set_value("colorblind_icons", colorblind, false)
		var sheet := "status_cb" if colorblind else "status"
		for i in range(8):
			var badge := hud.party_status.get_child(i)
			var icon := badge.get_node_or_null("Icon") as TextureRect
			var shape := icon.texture if icon != null else null
			check(shape != null and shape == UiArt.texture(sheet, icons[i]),
				"Status has its approved silhouette in %s at slot %d" % [sheet, i])
		for i in range(2):
			var text := hud.party_status.get_child(8 + i).get_node("Text") as Label
			var glyph: String = ["↑", "□"][i]
			check(text.text.contains(glyph) and text.get_theme_font("font").has_char(glyph.unicode_at(0)),
				"Empower and Ward retain distinct supported glyphs with either palette selected")
	check(target_changes.is_empty(), "Switching the status palette during input lock leaves target selection alone")
	hud.targets_changed.disconnect(record)
	hud.set_input_locked(false)
	GameSettings.set_value("colorblind_icons", previous, false)
	hud.present(fixture)


func _test_ranked_decision_readout(fixture: Dictionary) -> void:
	var hud := preload("res://scenes/ui/ranked_combat_hud.tscn").instantiate() as CombatHud
	root.add_child(hud)
	hud.load_local_skill_ranks(ProjectSettings.globalize_path("res://../content"))
	var portrait := hud.get_node_or_null("%DecisionPortrait") as TextureRect
	var value := hud.get_node_or_null("%DecisionStressValue") as Label
	var crescent := hud.get_node_or_null("%DecisionCrescent") as Control
	var cracks := crescent.get_node_or_null("Cracks") as Node2D if crescent != null else null
	check(portrait != null and value != null, "Ranked decision bar has an expression portrait and stress readout")
	check(cracks != null, "Ranked stress crescent has separate crack geometry")
	if portrait == null or value == null:
		hud.queue_free()
		return
	var view := fixture.duplicate(true)
	var actor: Dictionary = view["combatants"][0]
	actor["id"] = "knight_heavy_1"
	actor["hp"] = actor["max_hp"]
	actor["last_breath"] = false
	actor["statuses"] = []
	view["turn_order"][0] = actor["id"]
	view["active_actor_id"] = actor["id"]
	view["actions"] = [
		{"skill_id": "knight_strike", "target_ids": ["foe"]},
		{"skill_id": "knight_interpose", "target_ids": [actor["id"]]},
		{"skill_id": "knight_bash", "target_ids": ["foe"]},
		{"skill_id": "knight_oathblade", "target_ids": ["foe"]},
	]
	for entry: Array in [[0, 0, 0], [24, 0, 0], [25, 1, 1], [50, 1, 2], [74, 1, 2], [75, 2, 3], [100, 2, 4]]:
		actor["stress"] = entry[0]
		hud.present(view)
		var frame := portrait.texture as AtlasTexture
		check(portrait.is_visible_in_tree() and value.text == "%d/100" % entry[0] and frame != null and
			frame.atlas.resource_path.ends_with("/knight.png") and frame.region == Rect2(96 * entry[1], 0, 96, 96),
			"The real ranked HUD uses the Knight expression and exact stress for %d" % entry[0])
		if cracks != null:
			var visible_cracks := 0
			for crack: Line2D in cracks.get_children():
				if crack.is_visible_in_tree() and crack.points.size() >= 3:
					visible_cracks += 1
			check(visible_cracks == entry[2], "Stress %d shows exactly %d crescent cracks" % [entry[0], entry[2]])
	actor["weapon"] = "canto1:knight_longsword"
	actor["statuses"] = [{"status_id":"guard","remaining":2}, {"status_id":"bleed","remaining":2}]
	hud.present(view)
	var effects := hud.get_node("%Effects") as HBoxContainer
	check(effects.get_child_count() == 2 and hud.get_node("%WeaponName").text.contains("longsword"),
		"Weapon name and current effects use the live actor projection")
	var displayed_name := hud.active_unit.text
	hud._mark_turn_actor("foe")
	check(hud.active_unit.text == displayed_name and effects.get_child_count() == 2,
		"Enemy turn highlights never relabel another character's weapon and effects")
	hud._apply_cue({"type":"status_expired","unit_id":actor["id"],"status_id":"guard"})
	check(effects.get_child_count() == 1 and effects.get_child(0).tooltip_text.contains("Bleed"),
		"Expiring an effect removes only that icon beside the equipped weapon")
	actor["statuses"] = []
	hud.present(view)
	check(effects.get_child_count() == 0, "A fresh authoritative view clears all expired icons")
	actor["hp"] = 0
	actor["last_breath"] = true
	actor["stress"] = 25
	hud.present(view)
	var dying := portrait.texture as AtlasTexture
	check(dying != null and dying.region.position.x == 288 and value.text == "25/100",
		"Last Breath takes precedence over stress for the portrait")
	for index in range(4):
		var skill: Button = hud.skills.get_child(index)
		check((skill.get_node("Caption") as Label).text.get_slice("\n", 1) == ["12 → 123", "123 → 1234", "12 → 12", "12 → 123"][index],
			"Slot %d shows the authored actor and target ranks" % index)
		check(not skill.tooltip_text.is_empty() and skill.accessibility_name.contains(skill.tooltip_text),
			"Slot %d exposes the meaning of its ranks to assistive technology" % index)
	for locale: String in ["en", "vi"]:
		TranslationServer.set_locale(locale)
		await process_frame
		var bounds := hud.get_global_rect()
		check(value.tooltip_text.contains(TranslationServer.translate("ui.stress.uneasy"))
			and portrait.get_global_rect().position.x < hud.skills.get_global_rect().position.x
			and bounds.end.x <= 640.0 and bounds.end.y <= 360.0,
			"Portrait, translated stress and skills fit the decision bar in %s (%s)" % [locale, str(bounds)])
	TranslationServer.set_locale("en")
	view["actions"].append({"skill_id": "unknown_skill", "target_ids": []})
	hud.present(view)
	var unknown: Button = hud.skills.get_child(4)
	check(unknown.get_meta("unavailable") and not (unknown.get_node("Caption") as Label).text.contains("\n"),
		"Unknown metadata keeps the authoritative availability and adds no guessed ranks")
	view["actions"].pop_back()
	actor["id"] = "12:rogue_2"
	view["active_actor_id"] = actor["id"]
	view["turn_order"][0] = actor["id"]
	hud.present(view)
	var peer_portrait := portrait.texture as AtlasTexture
	check(peer_portrait != null and peer_portrait.atlas.resource_path.ends_with("/rogue.png")
		and peer_portrait.region.position.x == 288,
		"The hosted co-op actor uses their own class and Last Breath expression")
	actor["last_breath"] = false
	actor["affliction"] = "haunted"
	actor["portrait_id"] = "rogue_r2"
	actor["display_name"] = "Linh"
	view["actions"][0].merge({"actor_ranks": [2, 3], "target_ranks": [4]})
	hud.present(view)
	var afflicted := portrait.texture as AtlasTexture
	check(afflicted != null and afflicted.atlas.resource_path.ends_with("/rogue_r2.png")
		and afflicted.region.position.x == 192 and hud.active_unit.text == "Linh",
		"An approved portrait variant and affliction override the calm fallback for the named fighter")
	check((hud.skills.get_child(0).get_node("Caption") as Label).text.get_slice("\n", 1) == "23 → 4",
		"Projected ranks take precedence over local catalog ranks")
	check(hud.initiative.get_global_rect().position.y < 40.0 and hud.position.y == 262.0,
		"The initiative ribbon stays at the stage top and the decision bar starts at y=262")
	check(not hud.items.get_global_rect().intersects(hud.retreat.get_global_rect())
		and hud.get_global_rect().encloses(hud.items.get_global_rect())
		and hud.get_global_rect().encloses(hud.retreat.get_global_rect()) and hud.get_global_rect().end.y <= 360,
		"Item and Retreat fit in the command panel without overlapping")
	var enemy: Dictionary = view["combatants"][-1]
	enemy["display_name"] = "Dust-Drowned Miner"
	hud.present(view)
	await process_frame
	check(not hud.journal_button.get_global_rect().intersects(hud.aim_name.get_global_rect()),
		"Long target names have a separate row below Journal")
	actor.erase("affliction")
	actor.erase("portrait_id")
	actor.erase("display_name")
	actor["portrait_id"] = "rogue"
	for hire: Array in [["rogue_5", "rogue_r1"], ["12:rogue_6", "rogue_r2"]]:
		actor["id"] = hire[0]
		view["active_actor_id"] = hire[0]
		view["turn_order"][0] = hire[0]
		hud.present(view)
		var hired := portrait.texture as AtlasTexture
		check(hired != null and hired.atlas.resource_path.ends_with("/%s.png" % hire[1])
			and hired.region.position.x == 96,
			"The hired wayfarer %s keeps their variant and live stress expression" % hire[0])
	actor.erase("portrait_id")
	actor["id"] = "unknown_party_1"
	view["active_actor_id"] = actor["id"]
	hud.present(view)
	check(not portrait.is_visible_in_tree() and portrait.texture == null and value.is_visible_in_tree(),
		"An unknown party identity keeps the numeric stress without reusing another face")
	view["active_actor_id"] = "foe"
	hud.present(view)
	check(not portrait.is_visible_in_tree() and not value.is_visible_in_tree(),
		"The party decision readout clears on the enemy turn")
	hud.queue_free()


func check(passed: bool, description: String) -> void:
	print("PASS " if passed else "FAIL ", description)
	if not passed:
		failures += 1
