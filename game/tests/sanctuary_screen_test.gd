extends SceneTree


func _initialize() -> void:
	_run.call_deferred()


func _run() -> void:
	var screen := preload("res://scenes/ui/sanctuary_screen.tscn").instantiate() as SanctuaryScreen
	root.add_child(screen)
	screen.size = Vector2(620, 338)
	var roster: Array[Dictionary] = []
	for id in ["scout", "medic", "guard", "tinker", "spare"]:
		roster.append({"id": id, "label": id.capitalize()})
	var hub := {
		"recruits": [{"id": "scout", "label": "Recruit scout"}],
		"recovery": [{"id": "rest", "label": "Rest at the sanctuary"}],
		"shop": [{"id": "rations", "label": "Buy rations"}],
		"roster": roster,
		"supplies": [{"id": "rations", "label": "Rations", "available": 5}],
	}
	var good := screen.present_hub(hub) == OK
	good = screen.present_hub({"roster": []}) == ERR_INVALID_DATA and good
	good = screen.ranks.get_child_count() == 4 and good

	var actions: Array[Dictionary] = []
	screen.hub_action_requested.connect(func(action: Dictionary) -> void: actions.append(action))
	(screen.recruits.get_child(0) as Button).pressed.emit()
	(screen.recovery.get_child(0) as Button).pressed.emit()
	(screen.shop.get_child(0) as Button).pressed.emit()
	good = actions == [{"type": "recruit", "id": "scout"}, {"type": "recover", "id": "rest"},
		{"type": "buy", "id": "rations"}] and good

	var commands: Array[Dictionary] = []
	screen.embark_requested.connect(func(action: Dictionary) -> void: commands.append(action))
	screen.embark.pressed.emit()
	good = commands.is_empty() and screen.notice.atr(screen.notice.text) == screen.notice.atr("ui.sanctuary.choose_character") and good
	for index in range(4):
		var menu := screen.ranks.get_child(index).get_child(1) as OptionButton
		menu.select(1)
	screen.embark.pressed.emit()
	good = commands.is_empty() and screen.notice.atr(screen.notice.text) == screen.notice.atr("ui.sanctuary.one_rank_each") and good
	for index in range(4):
		var menu := screen.ranks.get_child(index).get_child(1) as OptionButton
		menu.select(index + 1)
	(screen.supplies.get_child(0).get_child(1) as SpinBox).value = 3
	screen.embark.pressed.emit()
	screen.embark.pressed.emit()
	good = commands.size() == 1 and good
	if commands.size() == 1:
		good = commands[0] == {"type": "embark",
			"party": [{"rank": 1, "character_id": "scout"}, {"rank": 2, "character_id": "medic"},
				{"rank": 3, "character_id": "guard"}, {"rank": 4, "character_id": "tinker"}],
			"supplies": [{"id": "rations", "quantity": 3}], "tier": "easy"} and good

	# #235: a difficulty choice, and sending a recruit away.
	var tiers := [{"id": "easy", "label": "Easy"}, {"id": "hard", "label": "Hard"}]
	good = screen.present_hub(hub.merged({"tiers": [{"id": "easy"}]})) == ERR_INVALID_DATA and good
	good = screen.present_hub(hub.merged({"dismiss": [{"id": ""}]})) == ERR_INVALID_DATA and good
	good = screen.present_hub(hub.merged({"tiers": tiers, "dismiss": [{"id": "scout", "label": "Send away scout"}]})) == OK and good
	good = screen.mission.get_child_count() == 1 and screen.rank_menus().size() == 4 and good
	good = screen.recruits.get_child_count() == 1 and screen.dismiss.get_child_count() == 1 and good
	actions.clear()
	(screen.dismiss.get_child(0) as Button).pressed.emit()
	good = actions == [{"type": "dismiss", "id": "scout"}] and good
	good = screen.select_tier("hard") and not screen.select_tier("hell") and screen.selected_tier() == "hard" and good
	commands.clear()
	screen.rank_menus()[0].select(1)
	screen.set_embark_pending(false)
	screen.embark.pressed.emit()
	good = commands.size() == 1 and commands[0]["tier"] == "hard" and good
	good = screen.present_hub(hub.merged({"tiers": tiers})) == OK and screen.selected_tier() == "hard" and good
	# #111: the risk preview appears beside the mission controls and only when a modifier is present.
	good = screen.present_hub(hub.merged({"tiers": tiers, "risk": "Risk: the light fades by 9 with each move"})) == OK and good
	var risk := screen.mission.get_node_or_null("Risk") as Label
	good = risk != null and risk.text.contains("9") and screen.rank_menus().size() == 4 and good
	good = screen.present_hub(hub.merged({"tiers": tiers})) == OK and screen.mission.get_node_or_null("Risk") == null and good

	var targets := [{"id":"easy","label":"Easy","death_risk_target_percent":15},
		{"id":"hell","label":"Hell","death_risk_target_percent":80}]
	good = screen.present_hub(hub.merged({"tiers": targets})) == OK and good
	var target := screen.mission.get_node("DeathRiskTarget") as Label
	good = target.text.contains("15%") and screen.select_tier("hell") and target.text.contains("80%") and good
	good = screen.present_hub(hub.merged({"tiers": tiers})) == OK and screen.mission.get_node_or_null("DeathRiskTarget") == null and good

	var record := {"character": "Scout", "cause": "Claw", "place": "Crypt"}
	var settlement := {"deaths": [record], "burns": [{"id": "lantern", "quantity": 1}],
		"secured_loot": [{"id": "silver", "quantity": 2}]}
	good = screen.present_settlement(settlement) == OK and good
	good = _labels(screen.deaths) == ["Scout", "Claw", "Crypt"] and good
	good = _labels(screen.burns) == ["Lantern", "×1"] and good
	good = _labels(screen.secured) == ["Silver", "×2"] and good
	good = screen.present_memorial([record]) == OK and good
	good = screen.present_memorial([{"character": "Scout"}]) == ERR_INVALID_DATA and good
	good = _labels(screen.memorial) == ["Scout", "Claw", "Crypt"] and good
	good = screen.present_memorial([]) == OK and screen.memorial.get_child_count() == 0 and good
	good = screen.get_node("%MemorialEmpty").visible and good
	good = screen.present_memorial([record]) == OK and not screen.get_node("%MemorialEmpty").visible and good
	var rogue := {"id": "rogue_2", "level": 3, "xp": 1, "xp_next": 6, "stress": 93, "mind": "wrathful",
		"status": "ready", "willingness": {"easy": "willing"}}
	var knight := rogue.merged({"id": "knight_1", "level": 1, "stress": 0, "mind": "steady", "status": "resting"}, true)
	var company := {"week": 3, "dust": 24, "roster_limit": 8, "roster": [rogue, knight]}
	screen.present_company(company)
	good = screen.get_node("%WeekValue").text == "3" and screen.get_node("%RosterSizeValue").text == "2 / 8" and good
	good = screen.company.get_child_count() == 2 and _labels(screen.company.get_child(0))[0] == "Rogue" and good
	(screen.company.get_child(1) as Button).pressed.emit()
	good = screen.get_node("%SelectedFacts").text.contains(tr("ui.member_status.resting")) and good
	screen.present_company(company.merged({"roster": [knight, rogue]}, true))
	good = (screen.company.get_child(0) as Button).has_theme_stylebox_override("normal") and good
	(screen.get_node("%ServiceTabs").get_child(1) as Button).pressed.emit()
	good = screen.recovery.is_visible_in_tree() and not screen.recruits.is_visible_in_tree() and good
	(screen.get_node("%ServiceTabs").get_child(2) as Button).pressed.emit()
	good = not screen.get_node("%NoInventory").is_visible_in_tree() and good
	good = screen.present_mineral_stash([{"id": "silver", "quantity": 2, "expires_in_runs": 3}]) == OK and good
	good = screen.get_node("%MineralStash").is_visible_in_tree() and good
	for language in ["vi", "en"]:
		Localization.set_language(language, false)
		screen._on_setting("text_size", "large")
		for tab in range(4):
			screen.tabs.current_tab = tab
			await process_frame
			good = screen.size.is_equal_approx(Vector2(620, 338)) and good
	print("Godot sanctuary screen: ", "PASS" if good else "FAIL")
	quit(0 if good else 1)


func _labels(parent: Node) -> Array[String]:
	var words: Array[String] = []
	for child in parent.find_children("*", "Label", true, false):
		words.append(child.text)
	return words
