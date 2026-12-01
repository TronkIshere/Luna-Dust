extends SceneTree


func _initialize() -> void:
	_run.call_deferred()


func _run() -> void:
	var screen := preload("res://scenes/ui/sanctuary_screen.tscn").instantiate() as SanctuaryScreen
	root.add_child(screen)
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
	good = screen.ranks.get_child_count() == 5 and screen.rank_menus().size() == 4 and good
	good = screen.recruits.get_child_count() == 2 and good
	actions.clear()
	(screen.recruits.get_child(1) as Button).pressed.emit()
	good = actions == [{"type": "dismiss", "id": "scout"}] and good
	good = screen.select_tier("hard") and not screen.select_tier("hell") and screen.selected_tier() == "hard" and good
	commands.clear()
	screen.rank_menus()[0].select(1)
	screen.set_embark_pending(false)
	screen.embark.pressed.emit()
	good = commands.size() == 1 and commands[0]["tier"] == "hard" and good
	good = screen.present_hub(hub.merged({"tiers": tiers})) == OK and screen.selected_tier() == "hard" and good
	# #111: the risk preview shows the modifier the next Embark pins, below the ranks; no line without one.
	good = screen.present_hub(hub.merged({"tiers": tiers, "risk": "Risk: the light fades by 9 with each move"})) == OK and good
	var risk := screen.ranks.get_node_or_null("Risk") as Label
	good = risk != null and risk.text.contains("9") and screen.ranks.get_child(-1) == risk and screen.rank_menus().size() == 4 and good
	good = screen.present_hub(hub.merged({"tiers": tiers})) == OK and screen.ranks.get_node_or_null("Risk") == null and good

	var targets := [{"id":"easy","label":"Easy","death_risk_target_percent":15},
		{"id":"hell","label":"Hell","death_risk_target_percent":80}]
	good = screen.present_hub(hub.merged({"tiers": targets})) == OK and good
	var target := screen.ranks.get_node("DeathRiskTarget") as Label
	good = target.text.contains("15%") and screen.select_tier("hell") and target.text.contains("80%") and good

	var record := {"character": "Scout", "cause": "Claw", "place": "Crypt"}
	var settlement := {"deaths": [record], "burns": [{"id": "lantern", "quantity": 1}],
		"secured_loot": [{"id": "silver", "quantity": 2}]}
	good = screen.present_settlement(settlement) == OK and good
	good = (screen.deaths.get_child(0) as Label).text == "Scout  ·  Claw  ·  Crypt" and good
	good = (screen.burns.get_child(0) as Label).text == "Lantern  ×  1" and good
	good = (screen.secured.get_child(0) as Label).text == "Silver  ×  2" and good
	good = screen.present_memorial([record]) == OK and good
	good = screen.present_memorial([{"character": "Scout"}]) == ERR_INVALID_DATA and good
	good = (screen.memorial.get_child(0) as Label).text == "Scout  ·  Claw  ·  Crypt" and good
	screen.present_company("Week 3  ·  24 Luna Dust  ·  1 fallen", PackedStringArray(["Rogue 2  ·  stress 93  ·  Wrathful  ·  ready",
		"Knight 1  ·  stress 0  ·  resting"]))
	good = screen.summary.text.begins_with("Week 3") and screen.company.get_child_count() == 2 and good
	screen.present_company("Week 4  ·  24 Luna Dust  ·  2 fallen", PackedStringArray(["Knight 1  ·  stress 0  ·  ready"]))
	good = screen.company.get_child_count() == 1 and (screen.company.get_child(0) as Label).text.begins_with("Knight 1") and good
	print("Godot sanctuary screen: ", "PASS" if good else "FAIL")
	quit(0 if good else 1)
