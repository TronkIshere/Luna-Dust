extends Node2D
## Rank placement and choices display the Java v2 response. The client submits intent only.

const VERSIONS := {"contract": "v2", "rules": "p3", "content": "p3"}
const ROLES := {
	"knight": "ui.role.knight", "knight_heavy": "ui.role.knight_heavy", "rogue": "ui.role.rogue",
	"barber_surgeon": "ui.role.barber_surgeon", "dustreader": "ui.role.dustreader",
}
## Expedition difficulty tiers in authority order (#235).
const TIER_NAMES := {"easy": "ui.tier.easy", "medium": "ui.tier.medium", "hard": "ui.tier.hard", "hell": "ui.tier.hell"}
## Used by the local Canto review to present authoritative battles without a second combat UI.
signal campaign_returned(result: Dictionary)

var campaign_contract := ""
var campaign_session: RemoteSession
var campaign_room_cue := Callable()
@onready var _traces := preload("res://src/ui/canto_traces.gd").new()

const SCENARIOS := ["watch_post", "sealed_watch"]
const EXPEDITION_ENDINGS := {
	"full_extraction": "ui.ending.full_extraction", "partial_extraction": "ui.ending.partial_extraction",
	"desperate_retreat": "ui.ending.desperate_retreat", "party_wipe": "ui.ending.party_wipe",
}
const EXPEDITION_DRIVER := "res://src/qa/expedition_package_driver.gd"
const LOOP_DRIVER := "res://src/qa/core_loop_driver.gd"
const PAIR_DRIVER := "res://src/qa/sanctuary_pair_driver.gd"

var _status_message: Array = []
var _notice_message: Array = []
var _result_view: Dictionary = {}

@export var expedition_mode := false

@onready var _arena: RankedArena = $Arena
@onready var _camera: Camera2D = $Arena/Camera
@onready var _queue: PresentationQueue = $Arena/Queue
@onready var _audio := CantoAudio.for_tree(get_tree())
@onready var _feedback: CombatFeedback = $Arena/Feedback
@onready var _hud: CombatHud = $UI/CombatHud
@onready var _status: Label = $UI/Status
@onready var _scenario: OptionButton = %Scenario
@onready var _roles: VBoxContainer = %Roles
@onready var _roster: VBoxContainer = %Roster
@onready var _start_button: Button = %Start
@onready var _pass: Button = $UI/Pass
@onready var _room: ExplorationRoom = get_node_or_null("ExplorationRoom")
@onready var _explore: ExplorationHud = get_node_or_null("UI/ExplorationHud")
@onready var _stress: StressPresentation = get_node_or_null("UI/StressPresentation")
@onready var _sanctuary: SanctuaryScreen = get_node_or_null("UI/SanctuaryScreen")

var _session: GameSession
var _session_id := ""
var _revision := 0
var _request_sequence := 0
var _party: Array[String] = ["knight", "rogue", "barber_surgeon", "dustreader"]
var _view: Dictionary = {}
var _busy := false
var _coop_id := ""
var _coop: Dictionary = {}
var _coop_timer: Label
var _bounty_assistance: HBoxContainer
var _coop_until := 0
var _coop_next_poll := 0
var _coop_polling := false
var _ossuary_next_poll := 0
var _ossuary_polling := false
var _ossuary_notice := ""
var _ossuary_notice_until := 0
var _test_requested := false
var _test_failed := false
var _test_file := ""
var _capture_directory := ""
var _expedition_fixture := ""
var _expedition_test := false
var _loop_fixture := ""
var _hub_revision := 0
var _hub_view: Dictionary = {}
var _coop_routes: Array = []
var _coop_routes_party := ""
var _cancel_board_prep: Button
var _embarked: Array = []
var _playtest_log: PlaytestLog
var _extraction_prompt: Dictionary = {}
## Events of the last accepted command, for QA drivers that observe outcomes they cannot see on screen.
var last_events: Array = []
var _pause: PauseMenu
## The shared town tab, online only (#307).
var _provisions := {}
var _shared: SharedSanctuary
var _pair_fixture := ""


func _ready() -> void:
	_build_menu_button()
	$UI.add_child(_traces)
	_traces.position = Vector2(100, 38)
	_traces.size = Vector2(440, 24)
	_traces.hide()
	_traces.reader.popup_hide.connect(_sync_walk_input)
	_traces.reader.about_to_popup.connect(func() -> void:
		if is_instance_valid(_room):
			_room.set_process(false))
	_hud.command_requested.connect(_command)
	_hud.preview_requested.connect(_preview)
	_hud.retreat_requested.connect(_command.bind({"type": "retreat"}))
	_hud.targets_changed.connect(_arena.set_targets)
	_hud.target_focused.connect(_arena.set_focused_target)
	_arena.fighter_selected.connect(_hud.aim_target)
	_arena.fighter_focused.connect(_hud._focus_target)
	_pass.reparent(_hud.get_node("%Actions"), false)
	_pass.theme = _hud.theme
	_pass.custom_minimum_size = Vector2(42, 18)
	_hud.get_node("%Actions").move_child(_pass, 1)
	_pass.text = "ui.combat.pass"
	preload("res://src/ui/combat_hud_style.gd").style_button(_pass)
	preload("res://src/ui/combat_hud_style.gd").action_key(_pass, "↵", "ui.combat.pass")
	_pass.pressed.connect(_command.bind({"type": "pass_turn"}))
	GameSettings.bus.changed.connect(_on_setting)
	_start_button.pressed.connect(_enter)
	$UI/Result/Again.pressed.connect(_show_setup)
	$UI/Result/Title.pressed.connect(_go_to_title)
	%Leave.pressed.connect(_go_to_title)
	_queue.event_applied.connect(_arena.apply_event)
	_queue.event_applied.connect(_test_event)
	_queue.event_applied.connect(_audio.observe_event)
	if expedition_mode and _room != null and _explore != null:
		_room.move_requested.connect(_command)
		_room.station_proximity_changed.connect(_explore.set_station_proximity)
		_room.mineral_in_reach_changed.connect(_explore.set_mineral_in_reach)
		_room.encounter_requested.connect(func(initiative: String) -> void:
			if _explore.request_action("approach", initiative) != OK:
				_room.reject_move())
		_explore.action_requested.connect(_command)
		_explore.stress_subject_changed.connect(_refresh_exploration_stress)
		_explore.overlay_changed.connect(_refresh_walk_ui)
		_queue.event_applied.connect(_present_stress_event)
		_hide_exploration()
		_camera.enabled = false
		$UI/Header.text = "ui.ranked.header_expedition"
		$UI/Setup/Rows/ScenarioRow.hide()
		_start_button.text = "ui.ranked.embark"
		$UI/Result/Again.text = "ui.ranked.return_sanctuary"
		_sanctuary.hub_action_requested.connect(_hub_action)
		_sanctuary.embark_requested.connect(_embark)
		_sanctuary.tabs.tab_changed.connect(_sanctuary_tab_audio)
	for flag in OS.get_cmdline_user_args():
		if expedition_mode and flag.begins_with("--p3-expedition-test="):
			_expedition_test = true
			_expedition_fixture = flag.trim_prefix("--p3-expedition-test=")
		if expedition_mode and flag.begins_with("--p3-loop-test="):
			_expedition_test = true
			_loop_fixture = flag.trim_prefix("--p3-loop-test=")
		if expedition_mode and flag.begins_with("--sanctuary-pair-test="):
			_expedition_test = true
			_pair_fixture = flag.trim_prefix("--sanctuary-pair-test=")
		if not expedition_mode and flag.begins_with("--p3-combat="):
			_test_requested = true
			_test_file = flag.trim_prefix("--p3-combat=")
		if flag.begins_with("--p3-capture="):
			_capture_directory = flag.trim_prefix("--p3-capture=")
		if flag == "--no-combat-shake":
			GameSettings.set_value("shake", false, false)
		if flag == "--no-combat-flicker":
			GameSettings.set_value("flicker_reduction", true, false)
	_update_combat_speed()
	if _room != null:
		_room.chase_enabled = not _expedition_test
	_start.call_deferred()


func _start() -> void:
	var runtime := get_tree().root.get_node_or_null("LocalRulesRuntime") as LocalRuntime
	var schema := OS.get_executable_path().get_base_dir().path_join("contracts/wire/schema.json")
	var wire := WireContract.load_from(schema)
	var online := _option("--online=")
	if (runtime == null and online.is_empty()) or wire == null or expedition_mode and (_room == null or _explore == null):
		_startup_failure("ui.error.no_bundled_rules")
		return
	if expedition_mode and not online.is_empty():
		if not await _sign_in(online, wire):
			return
	else:
		var endpoint := runtime.expedition_path() if expedition_mode else runtime.ranked_path()
		_session = LocalSession.new(runtime.port, endpoint, wire)
		add_child(_session)
		_hud.load_local_skill_ranks(OS.get_executable_path().get_base_dir().path_join("content"))
	if _hud.attach(_queue, true, _arena.show_status_tick) != OK:
		_startup_failure("ui.error.battle_controls")
		return
	_setup_roster()
	_playtest_log = get_tree().root.get_node_or_null("LocalPlaytestLog") as PlaytestLog
	if expedition_mode:
		$UI/Setup.hide()
		if not await _resume_coop() and not await _open_sanctuary():
			_startup_failure("ui.error.open_sanctuary")
			return
	if _expedition_test:
		var path := PAIR_DRIVER if not _pair_fixture.is_empty() else LOOP_DRIVER if not _loop_fixture.is_empty() else EXPEDITION_DRIVER
		var fixture := _pair_fixture if not _pair_fixture.is_empty() else _expedition_fixture if _loop_fixture.is_empty() else _loop_fixture
		var script := load(path) as Script if ResourceLoader.exists(path) else null
		if script == null or fixture.is_empty():
			_startup_failure("ui.error.test_driver")
			return
		var driver := script.new() as Node
		add_child(driver)
		driver.call_deferred("run", self, fixture)
	if _test_requested:
		await _drive_test()


func _setup_roster() -> void:
	_scenario.add_item("ui.scenario.watch_post")
	_scenario.add_item("ui.scenario.sealed_watch")
	_scenario.select(0)
	for role: String in ROLES:
		var button := Button.new()
		button.set_meta("role_id", role)
		button.pressed.connect(_add_role.bind(role))
		_roles.add_child(button)
	_label_roles()
	_update_roster()


func _label_roles() -> void:
	for button: Button in _roles.get_children():
		var role: String = button.get_meta("role_id")
		button.auto_translate_mode = Node.AUTO_TRANSLATE_MODE_DISABLED
		button.text = "+  " + tr(ROLES[role]) + (" (%s)" % tr("ui.ranked.two_ranks") if _size_of(role) == 2 else "")


## Text built from formats follows a language switch (#287); plain IDs are translated by Godot itself.
func _notification(what: int) -> void:
	if what != NOTIFICATION_TRANSLATION_CHANGED or not is_node_ready() or _roles == null:
		return
	_label_roles()
	_update_roster()
	if not _status_message.is_empty():
		_status.text = _message(_status_message)
	if not _result_view.is_empty():
		$UI/Result/Outcome.text = _result_message(_result_view)
	if not _hub_view.is_empty() and _sanctuary != null and _sanctuary.visible:
		_present_sanctuary({"view": _hub_view, "revision": _hub_revision})
	if not _notice_message.is_empty() and _sanctuary != null:
		_sanctuary.notice.text = _message(_notice_message)


func _go_to_title() -> void:
	get_tree().change_scene_to_file("res://scenes/boot.tscn")


func _show_setup() -> void:
	if not _result_view.is_empty() and (not campaign_contract.is_empty()):
		campaign_returned.emit(_result_view.duplicate(true))
		return
	_hide_exploration()
	if expedition_mode:
		_room.reset_room()
		_explore.reset_expedition()
		_stress.reset()
		$UI/Header.text = "ui.ranked.header_expedition"
	$UI/Header.show()
	_arena.reset()
	_arena.hide()
	_hud.hide()
	_style_menu_button(false)
	_pass.hide()
	$UI/Result.hide()
	_status.text = ""
	_view.clear()
	if expedition_mode:
		if not await _open_sanctuary():
			_fail("ui.error.open_sanctuary")
		return
	$UI/Setup.show()
	_update_roster()


func _add_role(role: String) -> void:
	if not _busy and _occupied_ranks() + _size_of(role) <= 4:
		_party.append(role)
		_update_roster()


func _remove_role(index: int) -> void:
	if not _busy and index >= 0 and index < _party.size():
		_party.remove_at(index)
		_update_roster()


func _update_roster() -> void:
	for node: Node in _roster.get_children():
		_roster.remove_child(node)
		node.queue_free()
	var rank := 1
	for index in _party.size():
		var role := _party[index]
		var width := _size_of(role)
		var positions := str(rank) if width == 1 else "%d–%d" % [rank, rank + 1]
		var remove := Button.new()
		remove.auto_translate_mode = Node.AUTO_TRANSLATE_MODE_DISABLED
		remove.text = "%s   %s   ×" % [positions, tr(ROLES[role])]
		remove.tooltip_text = tr("ui.ranked.remove_recruit")
		remove.pressed.connect(_remove_role.bind(index))
		_roster.add_child(remove)
		rank += width
	if _party.is_empty():
		var prompt := Label.new()
		prompt.text = "ui.ranked.choose_recruit"
		_roster.add_child(prompt)
	for button: Button in _roles.get_children():
		button.disabled = _busy or rank + _size_of(button.get_meta("role_id")) > 5
	_start_button.disabled = _busy or _party.is_empty()


func _occupied_ranks() -> int:
	var occupied := 0
	for role: String in _party:
		occupied += _size_of(role)
	return occupied


func _size_of(role: String) -> int:
	return 2 if role == "knight_heavy" else 1


func _enter() -> void:
	if _party.is_empty() or _busy or _session == null:
		return
	_session_id = ("expedition-" if expedition_mode else "ranked-") + Crypto.new().generate_random_bytes(12).hex_encode()
	_revision = 0
	_view.clear()
	var scenario: String = "expedition" if expedition_mode else SCENARIOS[_scenario.selected]
	_command({"type": "start_run", "scenario_id": scenario, "party_roles": _party.duplicate()})


func _request(kind: String) -> Dictionary:
	_request_sequence += 1
	return {"type": kind, "request_id": "r-%d" % _request_sequence, "session_id": _session_id, "versions": VERSIONS}


func _command(command: Dictionary) -> void:
	if _busy or _session == null or _traces.reader.visible:
		return
	var data: Dictionary = _view.get("expedition", {})
	if command.get("type") == "move" and data.has("ossuary_shift"):
		command = command.duplicate()
		command["ossuary_shift"] = int(data["ossuary_shift"])
	if not _coop_id.is_empty():
		await _coop_command(command)
		return
	_set_busy(true)
	var request := _request("command_request")
	request.merge({"expected_revision": _revision, "idempotency_key": "cmd-%d" % _revision, "command": command})
	var result: Dictionary = await _session.exchange(request)
	var response: Dictionary = result.get("response", {})
	if response.get("request_id") != request["request_id"] or response.get("type") != "command_result":
		var error: Dictionary = response.get("error", {})
		if _room != null:
			_room.reject_move()
		_set_busy(false)
		var code: String = error.get("reason", error.get("code", result.get("transport_error", "invalid_response")))
		if command.get("type") == "mine" and code == "pack_full":
			_fail("ui.explore.mineral_pack_full")
		elif code in ["ossuary_passage_shifted", "room_blocked"] and data.has("ossuary_reinforcements"):
			_ossuary_next_poll = 0
		elif code == "update_required":
			_fail("ui.error.update_required")
		elif code in ["board_paper_unavailable", "board_party_changed", "board_party_required"]:
			_fail("ui.quest_board." + code.trim_prefix("board_"))
		else:
			_fail("ui.error.rules_request", [code])
		return
	if int(response["revision"]) != _revision + 1:
		if _room != null:
			_room.reject_move()
		_set_busy(false)
		_fail("ui.error.rules_revision")
		return
	_revision += 1
	await _present_accepted(response, command)


func _present_accepted(response: Dictionary, command: Dictionary) -> void:
	var next: Dictionary = response["view"]
	var events: Array = response["events"]
	last_events = events
	if expedition_mode and not command.is_empty():
		_log_accepted(command, events, next)
	if command.get("type") == "mine" and DescentGateArt.is_dust_vein(str(command.get("deposit_id", ""))) \
			and _room != null and _room.is_visible_in_tree():
		await _room.play_dust_strike(command["deposit_id"], int(next["light"]))
	if next["type"] in ["combat", "exploration"]:
		var metadata := await _presentation_metadata()
		next = _decorate_presentation(next, metadata)
	if _test_requested and not command.is_empty():
		print("P3 COMBAT ACCEPT ", command["type"], " revision=", _revision)
	if next["type"] == "combat" and _view.get("type") != "combat":
		if not _prepare_arena(next):
			_set_busy(false)
			_fail("ui.error.place_formation")
			return
		if _test_requested:
			_print_roster(next)
		_audio.combat(next, events)
	_status.text = ""
	var combat_events := events
	if expedition_mode:
		for event: Dictionary in events:
			if event["type"] in StressPresentation.EVENTS and not StressPresentation.valid_event(event):
				_set_busy(false)
				_fail("ui.error.stress_event")
				return
		combat_events = _expedition_events(events, next["type"] == "combat")
	if (_arena.visible or expedition_mode) and not combat_events.is_empty():
		if _queue.enqueue(combat_events) != OK:
			_set_busy(false)
			_fail("ui.error.presentation_events")
			return
		await _queue.drained
	_view = next
	match next["type"]:
		"combat":
			if not _prepare_arena(next) or _hud.present(next) != OK:
				_fail("ui.error.refresh_formation")
			_audio.combat(next)
			_update_light()
		"exploration":
			if not expedition_mode or not _present_exploration(next):
				_fail("ui.error.display_room")
			elif campaign_room_cue.is_valid():
				await campaign_room_cue.call(next)
		"complete":
			if not _coop_id.is_empty():
				_coop_id = ""
				_coop = {}
				_coop_timer.hide()
				_bounty_assistance.hide()
			_audio.result(next)
			_show_result(next)
		_:
			_fail("ui.error.unexpected_screen")
	_set_busy(false)


func _expedition_events(events: Array, enters_combat: bool) -> Array:
	var combat: Array = []
	var exploration: Array = []
	var in_combat: bool = _view.get("type") == "combat"
	for event: Dictionary in events:
		var kind: String = event["type"]
		if kind in StressPresentation.EVENTS:
			combat.append(event)
			continue
		if kind == "battle_started" and enters_combat:
			in_combat = true
		if in_combat and (_queue.has_presenter(kind) or kind in ["stress_changed", "battle_ended", "hp_changed", "rank_changed", "intent_changed", "turn_started", "status_applied", "status_expired"]):
			combat.append(event)
		if ExplorationHud.EVENT_TYPES.has(kind) and (not in_combat or kind == "battle_started"
				or not _queue.has_presenter(kind)):
			exploration.append(event)
		if kind == "battle_ended":
			in_combat = false
	if not exploration.is_empty() and _explore.present_events(exploration) != OK:
		_fail("ui.error.expedition_events")
	for event: Dictionary in exploration:
		_audio.observe_event(event)
	return combat


func _present_stress_event(event: Dictionary) -> void:
	if event["type"] in StressPresentation.EVENTS:
		_stress.present_event(event)


func _refresh_exploration_stress() -> void:
	if _view.get("type") == "exploration":
		if _explore.uses_compact_hud():
			_room.set_map_character(_explore.selected_member_id())
		_present_stress(_view)


func _refresh_walk_ui() -> void:
	if _view.get("type") == "exploration":
		$UI/MenuButton.visible = not (_explore.uses_compact_hud() and _explore.details_open())
		if _explore.has_overlay() or is_instance_valid(_pause):
			_room._idle_player()
		_sync_walk_input()
		_refresh_exploration_stress()


func _sync_walk_input() -> void:
	if _room != null:
		_room.set_process(not _busy and not _traces.reader.visible and _view.get("type") == "exploration" and _room.visible
			and not _explore.has_overlay() and not is_instance_valid(_pause))


func _present_stress(view: Dictionary) -> void:
	if _stress.present(view, _explore.selected_member_id()) == OK:
		if view["type"] == "combat":
			_stress.set_combat_sprite(_arena.sprites().get(view["active_actor_id"]))
			_stress.tier.hide()
		elif _explore.uses_compact_hud():
			_stress.tier.hide()
		_stress.show()
	else:
		_fail("ui.error.stress_view")


func _present_exploration(next: Dictionary) -> bool:
	if not next.has("expedition") or _room.present(next) != OK or _explore.present(next) != OK:
		return false
	_audio.observe_exploration(next)
	_traces.present(next, str(_coop.get("account", "local")), _audio)
	_sanctuary.hide()
	if is_instance_valid(_shared):
		_shared.hide()
	$UI/Setup.hide()
	$UI/Header.hide()
	$UI/Result.hide()
	_arena.hide()
	_arena.reset()
	_camera.enabled = false
	_hud.hide()
	_style_menu_button(false)
	_pass.hide()
	_room.show()
	_room.camera.enabled = true
	_room.camera.make_current()
	_explore.show()
	if _explore.uses_compact_hud():
		_room.set_map_character(_explore.selected_member_id())
	_status.position = Vector2(224, 32)
	_status.size = Vector2(214, 30)
	if is_instance_valid(_coop_timer):
		_coop_timer.position = Vector2(12, 8)
	_present_stress(next)
	_update_light()
	return true


func _hide_exploration() -> void:
	if is_instance_valid(_shared):
		_shared.ledger.hide()
	_traces.reader.hide()
	_traces.hide()
	if _room != null:
		_room.hide()
		_room.camera.enabled = false
		_room.set_process(false)
		if _explore != null:
			_explore.hide()
	_status.position = Vector2(12, 324)
	_status.size = Vector2(616, 31)


func _prepare_arena(next: Dictionary) -> bool:
	if _view.get("type") != "combat":
		var fighters: Array = next.get("combatants", [])
		var stage := _room.combat_stage_id(fighters) if _view.get("type") == "exploration" and _room != null else RuinsArt.combat_id("", fighters)
		if stage.is_empty() and not expedition_mode:
			stage = "ruins_hall"
		_arena.set_ruins_stage(stage)
		_hud.set_combat_scene(_combat_scene_title(stage),
			int(next.get("light", 100)))
	if _arena.present(next) != OK or _feedback.attach(_queue, _arena.sprites(), _camera) != OK:
		return false
	_hide_exploration()
	$UI/Setup.hide()
	$UI/Header.hide()
	_status.position = Vector2(12, 68)
	_status.size = Vector2(616, 31)
	if is_instance_valid(_coop_timer):
		_coop_timer.position = Vector2(12, 37)
	if expedition_mode:
		_sanctuary.hide()
		if is_instance_valid(_shared):
			_shared.hide()
	_arena.show()
	_camera.enabled = true
	_camera.make_current()
	_hud.show()
	_style_menu_button(true)
	_pass.show()
	if expedition_mode:
		_present_stress(next)
	return true


func _show_result(view: Dictionary) -> void:
	_hide_exploration()
	_hud.hide()
	_style_menu_button(false)
	_pass.hide()
	_arena.set_targets([])
	$UI/Setup.hide()
	if expedition_mode:
		_stress.reset()
		$UI/Header.text = "ui.ranked.header_expedition"
		$UI/Header.show()
	_result_view = view
	$UI/Result/Outcome.auto_translate_mode = Node.AUTO_TRANSLATE_MODE_DISABLED
	$UI/Result/Outcome.text = _result_message(view)
	$UI/Result.show()
	$UI/Result/Again.grab_focus()


func _result_message(view: Dictionary) -> String:
	var outcome: String = view["outcome"]
	var id: String = {"victory": "ui.outcome.victory", "defeat": "ui.outcome.defeat", "retreat": "ui.outcome.retreat"}.get(outcome, "ui.outcome.ended")
	if expedition_mode:
		id = EXPEDITION_ENDINGS.get(view.get("ending", ""), id)
	var message := tr(id)
	if expedition_mode and view.has("settlement"):
		var receipt: Dictionary = view["settlement"]
		if int(receipt.get("gold_awarded", 0)) > 0:
			message += "\n" + tr("ui.shop.gold") % int(receipt["gold_awarded"])
		if int(receipt["dust_awarded"]) > 0:
			message += "\n" + tr("ui.ranked.dust_awarded") % int(receipt["dust_awarded"])
		if not receipt["deaths"].is_empty() or not receipt["burns"].is_empty():
			message += "\n" + tr("ui.ranked.memorials_burns") % [receipt["deaths"].size(), receipt["burns"].size()]
	return message


## Options live in Settings only (#299, spec §4.4 item 1). Esc, B or the Menu button opens the pause menu.
func _build_menu_button() -> void:
	var button := Button.new()
	button.name = "MenuButton"
	button.tooltip_text = tr("ui.pause.menu")
	button.accessibility_name = button.tooltip_text
	button.theme = load("res://assets/ui/ui_kit_theme.tres")
	button.focus_mode = Control.FOCUS_NONE
	button.pressed.connect(open_pause)
	$UI.add_child(button)
	_style_menu_button(false)


func _style_menu_button(combat: bool) -> void:
	var button := $UI/MenuButton as Button
	button.visible = combat or _explore == null or not (_explore.visible and _explore.uses_compact_hud() and _explore.details_open())
	button.text = "☰" if combat else tr("ui.pause.menu")
	button.flat = combat
	button.position = Vector2(625,3) if combat else Vector2(572,4)
	button.size = Vector2(14,15) if combat else Vector2(62,18)


func _input(event: InputEvent) -> void:
	if _traces.reader.visible:
		return
	if event.is_action_pressed("expedition_details") and is_instance_valid(_shared) and _shared.visible \
			and not is_instance_valid(_pause) and not _shared._overlay_visible():
		get_viewport().set_input_as_handled()
		_toggle_town_notebook()
		return
	if _explore != null and not is_instance_valid(_pause) and _explore.handle_walk_input(event):
		get_viewport().set_input_as_handled()


func _unhandled_input(event: InputEvent) -> void:
	if event.is_action_pressed("ui_cancel") and not is_instance_valid(_pause):
		get_viewport().set_input_as_handled()
		if is_instance_valid(_shared) and _shared.visible and _sanctuary.visible:
			_show_town()
			return
		if _explore == null or not _explore.close_item_inspect():
			open_pause()


## combat: Quit is not offered; expedition: Quit is a Desperate Retreat after a warning (GDD §9); free: to title.
func pause_state() -> String:
	if _view.get("type") == "combat" and _result_view.is_empty():
		return "combat"
	if expedition_mode and _view.get("type") == "exploration" and _result_view.is_empty():
		return "expedition"
	return "free"


func open_pause() -> PauseMenu:
	if is_instance_valid(_pause):
		return _pause
	_pause = PauseMenu.new(pause_state())
	if is_instance_valid(_shared):
		_shared.paused = true
	_pause.quit_confirmed.connect(_quit_from_pause)
	_pause.tree_exited.connect(_on_pause_closed)
	$UI.add_child(_pause)
	_hud.set_process_shortcut_input(false)
	_pause.update_context(pause_state(), _busy)
	_refresh_walk_ui()
	return _pause


func _on_pause_closed() -> void:
	_pause = null
	if is_instance_valid(_shared):
		_shared.paused = false
	if is_inside_tree() and not is_queued_for_deletion():
		_hud.set_process_shortcut_input(true)
		_sync_walk_input()


func _quit_from_pause() -> void:
	var state := pause_state()
	if _busy or state == "combat":
		return
	if state == "expedition":
		_command({"type": "desperate_retreat"})
	else:
		_go_to_title()


func _on_setting(key: String, _value: Variant) -> void:
	if key == "brightness":
		_update_light()
	elif key == "fast_combat":
		_update_combat_speed()


func _update_combat_speed() -> void:
	_queue.set_fast_forward(bool(GameSettings.value("fast_combat")) \
		or ((_expedition_test or _test_requested) and _capture_directory.is_empty()))


func _update_light() -> void:
	if _room != null:
		_room.set_display_brightness(float(GameSettings.value("brightness")))
	var light := int(_view.get("light", 100))
	if _view.get("bosses", []).any(func(boss: Dictionary) -> bool: return boss.get("shutter", false)):
		light = mini(25, light)
	_arena.set_lighting(light, float(GameSettings.value("brightness")))
	if _view.get("type") == "combat":
		var stage := _arena.combat_stage()
		_hud.set_combat_scene(_combat_scene_title(stage), light)


func _combat_scene_title(stage: String) -> String:
	if stage == "boss_ossuary_well":
		return tr("canto1:ossuary.b1")
	return Localization.display(stage) if not stage.is_empty() else tr("ui.combat.encounter")


func _set_busy(busy: bool) -> void:
	_busy = busy
	var awaiting_peer: bool = _coop.has("decision_id") and _coop.get("turn_owner") != _coop.get("account")
	_pass.disabled = busy or awaiting_peer
	_start_button.disabled = busy or _party.is_empty()
	_hud.set_input_locked(busy or awaiting_peer)
	if is_instance_valid(_pause):
		_pause.update_context(pause_state(), busy)
	if _room != null:
		_sync_walk_input()
		_explore.set_input_locked(busy)
	if busy:
		_arena.set_targets([])


func _presentation_metadata(skill := "", target := "") -> Dictionary:
	var coop := not _coop_id.is_empty()
	var id := _coop_id if coop else _session_id
	var revision := _revision
	var data: Dictionary = {}
	if _shared != null:
		var prefix := "/coop/v1/expeditions/" if coop else "/expeditions/"
		var route := prefix + id.uri_encode() + "/presentation/v1?revision=" + str(revision)
		if not skill.is_empty() and not target.is_empty():
			route += "&skill=" + skill.uri_encode() + "&target=" + target.uri_encode()
		var response := await _shared.remote.call_api(HTTPClient.METHOD_GET, route)
		if response.get("status") != 200:
			return {}
		data = response.get("response", {})
	elif _session is LocalSession:
		var response := await (_session as LocalSession).presentation({"expedition": id, "revision": revision,
			"skill": skill, "target": target})
		data = response.get("response", {})
	if _revision != revision or id != (_coop_id if coop else _session_id):
		return {}
	if data.get("version") != 1 or data.get("expedition") != id or data.get("revision") != revision:
		return {}
	if coop and data.get("account") != _coop.get("account"):
		return {}
	var metadata: Variant = data.get("metadata")
	return metadata if metadata is Dictionary else {}


func _decorate_presentation(view: Dictionary, metadata: Dictionary) -> Dictionary:
	if metadata.is_empty():
		return view
	var displayed := view.duplicate(true)
	if displayed["type"] == "combat":
		var fighters: Dictionary = metadata.get("combatants", {})
		for fighter: Dictionary in displayed["combatants"]:
			var extra: Dictionary = fighters.get(fighter["id"], {})
			for field: String in ["portrait_id", "display_name", "affliction", "weapon"]:
				if extra.get(field) is String:
					fighter[field] = extra[field]
			if extra.get("stats") is Dictionary:
				fighter["stats"] = extra["stats"]
		var ranks: Dictionary = metadata.get("ranks", {})
		for action: Dictionary in displayed["actions"]:
			var extra: Dictionary = ranks.get(action["skill_id"], {})
			if extra.get("actor_ranks") is Array and extra.get("target_ranks") is Array:
				action["actor_ranks"] = extra["actor_ranks"]
				action["target_ranks"] = extra["target_ranks"]
	else:
		var expedition: Dictionary = displayed["expedition"]
		expedition["world_flags"] = metadata.get("world_flags", [])
		var equipment: Dictionary = metadata.get("equipment", {})
		var dossiers: Dictionary = metadata.get("dossiers", {})
		for member: Dictionary in expedition["party"]:
			if equipment.get(member["id"]) is Dictionary:
				member["equipment"] = equipment[member["id"]]
			if dossiers.get(member["id"]) is Dictionary:
				member["dossier"] = dossiers[member["id"]]
	return displayed


func _preview(query: Dictionary) -> void:
	if _session == null or _busy:
		return
	var skill: String = query.get("skill_id", "")
	var target: String = query.get("target_id", "")
	if not _coop_id.is_empty():
		var revision := _revision
		var metadata := await _presentation_metadata(skill, target)
		if not _busy and revision == _revision:
			if metadata.has("preview"):
				_hud.show_preview(metadata["preview"])
			else:
				_hud.show_preview_unavailable(query)
		return
	var revision := _revision
	var request := _request("query_request")
	request["query"] = query
	var result: Dictionary = await _session.exchange(request)
	var response: Dictionary = result.get("response", {})
	if response.get("request_id") == request["request_id"] and response.get("type") == "preview_result":
		if not _busy and int(response["revision"]) == _revision:
			var preview: Dictionary = response["preview"]
			if preview.has("hit_percent"):
				var metadata := await _presentation_metadata(skill, target)
				var supplemental: Dictionary = metadata.get("preview", {})
				preview = preview.duplicate()
				for field: String in ["crit_percent", "heal_range"]:
					if supplemental.has(field):
						preview[field] = supplemental[field]
			if not _busy and int(response["revision"]) == _revision:
				_hud.show_preview(preview)
	elif not _busy and revision == _revision:
		_hud.show_preview_unavailable(query)


## Online play (#93, OQ-40): sign in, then send the same envelopes to the backend through ExpeditionRemote.
## --online-email/--online-password sign in directly (QA); otherwise the login screen is shown.
func _sign_in(url: String, wire: WireContract) -> bool:
	var remote := campaign_session
	if remote == null:
		remote = RemoteSession.new(url, "")
		add_child(remote)
	var email := _option("--online-email=")
	if not remote.is_logged_in() and email.is_empty():
		var screen := LoginScreen.new(remote)
		$UI.add_child(screen)
		await screen.logged_in
		screen.queue_free()
	elif not remote.is_logged_in():
		var error := await remote.login(email, _option("--online-password="))
		if not error.is_empty():
			_startup_failure("ui.error.sign_in", [error])
			return false
	_session = ExpeditionRemote.new(remote, wire)
	add_child(_session)
	var pair_mode: Variant = JSON.parse_string(FileAccess.get_file_as_string(_pair_fixture)) if not _pair_fixture.is_empty() else {}
	_mount_town(remote)
	_shared.cooperative = _pair_fixture.is_empty() or pair_mode is Dictionary and pair_mode.get("mode") in ["coop", "quest-board", "quest-solo"]
	_shared.party_embarked.connect(_resume_coop if _shared.cooperative else _sanctuary.embark.pressed.emit)
	_cancel_board_prep = Button.new()
	_cancel_board_prep.text = "ui.quest_board.cancel_preparation"
	_cancel_board_prep.hide()
	_cancel_board_prep.pressed.connect(func() -> void:
		_clear_board_preparation()
		_present_sanctuary({"view": _hub_view, "revision": _hub_revision}))
	_sanctuary.embark.get_parent().add_child(_cancel_board_prep)
	_sanctuary.embark.get_parent().move_child(_cancel_board_prep, _sanctuary.embark.get_index())
	_coop_timer = Label.new()
	_coop_timer.position = Vector2(12, 8)
	_coop_timer.hide()
	_coop_timer.mouse_filter = Control.MOUSE_FILTER_IGNORE
	$UI.add_child(_coop_timer)
	_bounty_assistance = HBoxContainer.new()
	_bounty_assistance.position = Vector2(12, 29)
	_bounty_assistance.hide()
	for kind: String in ["request", "withdraw", "agree"]:
		var button := Button.new()
		button.text = "ui.bounty.assist_" + kind
		button.pressed.connect(_signal_bounty_assistance.bind(kind))
		_bounty_assistance.add_child(button)
	$UI.add_child(_bounty_assistance)
	return true


func _mount_town(remote: RemoteSession) -> void:
	_shared = SharedSanctuary.new()
	_shared.remote = remote
	_shared.hide()
	$UI.add_child(_shared)
	$UI.move_child(_shared, _sanctuary.get_index())
	_shared.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	_shared.notebook_requested.connect(_toggle_town_notebook)
	if remote != null:
		_explore._notebook.legacy_requested.connect(_shared.ledger.open)
	_shared.coop_choose_roster.connect(_open_coop_roster.bind(_sanctuary.tabs))
	_shared.quest_preparation_requested.connect(_open_board_prep)
	_shared.guild_hall_closed.connect(_refresh_after_forge)
	_sanctuary.visibility_changed.connect(func() -> void: _shared.notebook_open = _sanctuary.visible)
	var close_book := Button.new()
	close_book.text = "ui.town.close_book"
	close_book.position = Vector2(443, 4)
	close_book.pressed.connect(_toggle_town_notebook)
	$UI.add_child(close_book)
	_sanctuary.visibility_changed.connect(func() -> void: close_book.visible = _shared.visible and _sanctuary.visible)
	close_book.hide()


func _show_town() -> void:
	_shared.show()
	_sanctuary.hide()


func _toggle_town_notebook() -> void:
	if not _shared.visible or _shared._overlay_visible() or is_instance_valid(_pause):
		return
	if _sanctuary.visible:
		_show_town()
	else:
		_sanctuary.show()


func _open_coop_roster(tabs: TabContainer) -> void:
	var result := await _shared.remote.call_api(HTTPClient.METHOD_GET, "/coop/v1/current")
	var data: Dictionary = result.get("response", {})
	var party: Variant = _shared.snapshot.get("party")
	if result.get("status") == 200 and party is Dictionary and data.get("party_id") == party.get("id"):
		_coop_routes_party = data["party_id"]
		_coop_routes = data.get("routes", [])
		_present_sanctuary({"view": _hub_view, "revision": _hub_revision})
	_sanctuary.show()
	tabs.current_tab = 1


func _open_board_prep(selection: Dictionary) -> void:
	var fresh := await _shared.remote.call_api(HTTPClient.METHOD_GET, "/sanctuary")
	if fresh.get("status") == 200:
		_shared.present(fresh["response"])
	_shared.quest_preparation = selection
	_shared._close_guild_hall()
	_present_sanctuary({"view": _hub_view, "revision": _hub_revision})
	_sanctuary.show()
	_sanctuary.tabs.current_tab = 1
	if not _sanctuary.select_route(selection["route"]):
		_clear_board_preparation()
		_present_sanctuary({"view": _hub_view, "revision": _hub_revision})
		_sanctuary.notice.text = "ui.quest_board.paper_unavailable"
		return
	_sanctuary.notice.text = "ui.quest_board.prep_party" if not selection["party_id"].is_empty() else "ui.quest_board.prep_solo"


func _clear_board_preparation() -> void:
	_shared.quest_preparation = {}
	_shared.coop_scenario = "expedition"
	_sanctuary.lock_route(false)
	_sanctuary.notice.text = ""
	_cancel_board_prep.hide()


func _option(prefix: String) -> String:
	return LaunchOptions.option(prefix)


func _resume_coop() -> bool:
	if _shared == null or not _shared.cooperative or not _coop_id.is_empty():
		return false
	var result := await _shared.remote.call_api(HTTPClient.METHOD_GET, "/coop/v1/current")
	var data: Dictionary = result.get("response", {})
	if result.get("status") != 200 or data.get("status") != "expedition":
		return false
	if not _shared.quest_preparation.is_empty():
		_clear_board_preparation()
	_coop_id = str(data["expedition_id"])
	_session_id = "coop-" + _coop_id
	_revision = -1
	_view.clear()
	_shared.close()
	await _accept_coop(data, {})
	return true


func _coop_command(command: Dictionary) -> void:
	if _coop.has("decision_id") and _coop.get("turn_owner") != _coop.get("account"):
		return
	_set_busy(true)
	var endpoint := "/coop/v1/expeditions/" + _coop_id
	var body := {"revision": _revision, "action": command}
	if _coop.has("decision_id"):
		endpoint += "/decide"
		body = {"encounter_id": int(_coop["encounter_id"]), "decision_id": int(_coop["decision_id"]), "action": command}
	else:
		endpoint += "/explore"
	var result := await _shared.remote.call_api(HTTPClient.METHOD_POST, endpoint, body)
	if result.get("status") == 200:
		var response: Dictionary = result["response"]
		if response.has("bounty_warning"):
			_set_busy(false)
			var prompt := ConfirmPanel.make($UI, "ui.bounty.warning_title", "ui.bounty.warning", "ui.bounty.confirm_exit", "ui.common.back")
			var confirmed := command.duplicate()
			confirmed["bounty_confirmation"] = response["bounty_warning"]["confirmation"]
			prompt.confirmed.connect(_command.bind(confirmed))
			return
		await _accept_coop(response, command)
	else:
		_set_busy(false)
		if _room != null:
			_room.reject_move()
		var code: String = result.get("response", {}).get("code", result.get("transport_error", "invalid_response"))
		if command.get("type") == "mine" and code == "coop_pack_full":
			_fail("ui.explore.mineral_pack_full")
		elif command.get("type") == "mine" and code in ["coop_invalid_command", "coop_stale_revision"]:
			_coop_next_poll = 0
		elif code in ["coop_ossuary_passage_shifted", "coop_room_blocked"] and _view.get("expedition", {}).has("ossuary_reinforcements"):
			_coop_next_poll = 0
		else:
			_fail("ui.error.rules_request", [code])


func _signal_bounty_assistance(kind: String) -> void:
	if _busy or _coop_id.is_empty() or not _coop.get("assistance_available", false):
		return
	var message := {"kind": kind}
	if kind == "agree":
		if not _coop.has("extraction_offer"):
			return
		message["confirmation"] = _coop["extraction_offer"]
	var result := await _shared.remote.call_api(HTTPClient.METHOD_POST,
		"/bounties/v1/expeditions/" + _coop_id + "/assistance", message)
	if result.get("status") != 200:
		_fail("ui.bounty.unavailable")


func _accept_coop(data: Dictionary, command: Dictionary) -> void:
	var revision := int(data["revision"])
	if revision < _revision:
		_set_busy(false)
		return
	_coop = data
	_coop_until = Time.get_ticks_msec() + int(data.get("remaining_ms", 0))
	if revision == _revision:
		_refresh_ossuary(data["view"])
		_set_busy(false)
		return
	_set_busy(true)
	_revision = revision
	await _present_accepted(data, command)


func _process(_delta: float) -> void:
	var at := Time.get_ticks_msec()
	if not _ossuary_notice.is_empty() and at >= _ossuary_notice_until:
		if _status.text == _ossuary_notice:
			_status.text = ""
		_ossuary_notice = ""
	if _coop_id.is_empty():
		if not _busy and not _ossuary_polling and at >= _ossuary_next_poll \
				and _view.get("expedition", {}).has("ossuary_reinforcements"):
			_ossuary_next_poll = at + 900
			_poll_ossuary()
		return
	_coop_timer.visible = _coop.has("decision_id")
	_bounty_assistance.visible = _coop.get("assistance_available", false)
	_bounty_assistance.get_child(2).visible = _coop.has("extraction_offer")
	if _coop_timer.visible:
		var turn := tr("ui.coop.your_turn" if _coop.get("turn_owner") == _coop.get("account") else "ui.coop.peer_turn")
		_coop_timer.text = tr("ui.coop.timer") % [turn, ceili(maxi(0, _coop_until - at) / 1000.0)]
	if not _coop_polling and not _busy and at >= _coop_next_poll:
		_coop_next_poll = at + 600
		_poll_coop()


func _poll_ossuary() -> void:
	_ossuary_polling = true
	var request := _request("query_request")
	request["query"] = {"type": "get_view"}
	var result: Dictionary = await _session.exchange(request)
	_ossuary_polling = false
	var response: Dictionary = result.get("response", {})
	if not _busy and request["session_id"] == _session_id and response.get("request_id") == request["request_id"] \
			and response.get("type") == "view_result" and int(response["revision"]) == _revision:
		_refresh_ossuary(response["view"])


func _refresh_ossuary(next: Dictionary) -> void:
	var before: Dictionary = _view.get("expedition", {})
	var after: Dictionary = next.get("expedition", {})
	if not before.has("ossuary_reinforcements") or not after.has("ossuary_reinforcements") \
			or next.get("room_id") != _view.get("room_id"):
		return
	var shifted: bool = before.get("ossuary_shift") != after.get("ossuary_shift")
	var reinforced: bool = before["ossuary_reinforcements"] != after["ossuary_reinforcements"]
	if not shifted and not reinforced:
		return
	if not _present_exploration(next):
		_fail("ui.error.display_room")
		return
	_view = next
	_ossuary_notice = tr("ui.explore.ossuary_reinforced" if reinforced and after["ossuary_reinforcements"] else "ui.explore.ossuary_shifted")
	_ossuary_notice_until = Time.get_ticks_msec() + 3600
	_status.text = _ossuary_notice


func _poll_coop() -> void:
	_coop_polling = true
	var id := _coop_id
	var result := await _shared.remote.call_api(HTTPClient.METHOD_GET, "/coop/v1/expeditions/" + id)
	_coop_polling = false
	if not _busy and _coop_id == id and result.get("status") == 200:
		await _accept_coop(result["response"], {})


func _startup_failure(id: String, args: Array = []) -> void:
	_start_button.disabled = true
	if _expedition_test:
		print("P3 EXPEDITION FAIL ", _message([id, args]))
		get_tree().quit(2)
	_fail(id, args)


## A message is [string ID, format arguments]; it is kept so it can be shown again in another language.
func _message(message: Array) -> String:
	return tr(message[0]) % message[1] if not message[1].is_empty() else tr(message[0])


func _fail(id: String, args: Array = []) -> void:
	var message := _message([id, args])
	_status_message = [id, args]
	_status.auto_translate_mode = Node.AUTO_TRANSLATE_MODE_DISABLED
	_status.text = message
	if _expedition_test:
		print("P3 EXPEDITION NOTICE ", message)
	if _test_requested:
		_test_failed = true
		print("P3 COMBAT FAIL ", message)
		get_tree().quit(2)


func _print_roster(view: Dictionary) -> void:
	var groups := {"party": PackedStringArray(), "enemy": PackedStringArray()}
	for fighter: Dictionary in view["combatants"]:
		var members: PackedStringArray = groups[fighter["side"]]
		members.append("%s:%d:%d" % [fighter["id"], int(fighter["rank"]), int(fighter["rank_size"])])
		groups[fighter["side"]] = members
	print("P3 COMBAT ROSTER party=", ",".join(groups["party"]), " enemy=", ",".join(groups["enemy"]))


func _test_event(event: Dictionary) -> void:
	if _test_requested and event["type"] == "action_resolved":
		print("P3 COMBAT ACTION ", event["actor_id"], " ", event["skill_id"], " ", event["target_id"], " ", event["result"])


func _drive_test() -> void:
	var test: Variant = JSON.parse_string(FileAccess.get_file_as_string(_test_file))
	if not test is Dictionary or test.get("scenario") not in SCENARIOS or not test.get("party_roles") is Array 			or test.get("policy") not in ["attack", "pass", "retreat"] or not test.get("exercise", []) is Array:
		_fail("ui.error.test_input")
		return
	if test.has("accessibility") and not _apply_test_accessibility(test["accessibility"]):
		_fail("ui.error.test_input")
		return
	var occupied := 0
	for role: Variant in test["party_roles"]:
		if not role is String or not ROLES.has(role):
			_fail("ui.error.test_role")
			return
		occupied += _size_of(role)
	if occupied < 1 or occupied > 4:
		_fail("ui.error.test_party")
		return
	_party.clear()
	_update_roster()
	_scenario.select(SCENARIOS.find(test["scenario"]))
	for role: String in test["party_roles"]:
		for button: Button in _roles.get_children():
			if button.get_meta("role_id") == role:
				button.pressed.emit()
				break
	_start_button.pressed.emit()
	if not await _wait_for_revision(1):
		return
	await _capture("ranked-combat")
	var exercises: Array = test.get("exercise", []).duplicate()
	var saw_preview := false
	for turn in range(180):
		if _view.get("type") == "complete":
			break
		var wanted := _revision + 1
		if _try_exercise(exercises):
			pass
		elif test["policy"] == "retreat" and not _hud.retreat.disabled:
			_hud.retreat.pressed.emit()
			_hud._retreat_dialog.yes.pressed.emit()
		elif test["policy"] == "attack" and _select_attack():
			if not saw_preview:
				if not await _wait_until(func() -> bool: return not _hud.preview.text.is_empty(), 4000):
					_fail("ui.error.test_preview")
					return
				saw_preview = true
				print("P3 COMBAT PREVIEW ", _hud.preview.text)
			(_hud.get_node("%Confirm") as Button).pressed.emit()
		else:
			_pass.pressed.emit()
		if not await _wait_for_revision(wanted):
			return
	if _view.get("type") != "complete" or not exercises.is_empty():
		_fail("ui.error.test_incomplete")
		return
	var outcome: String = _view["outcome"]
	if test.has("expected_outcome") and outcome != test["expected_outcome"]:
		_fail("ui.error.test_outcome", [test["expected_outcome"], outcome])
		return
	await _capture("ranked-result")
	if not _test_failed:
		print("P3 COMBAT PASS ", outcome)
		get_tree().quit()


## The packaged replay test compares one non-persistent option at a time against a controlled baseline.
func _apply_test_accessibility(option: Variant) -> bool:
	var toggles := ["distortion_off", "flicker_reduction", "colorblind_icons"]
	if option not in toggles and option not in ["baseline", "text_size", "remap"]:
		return false
	for setting: String in toggles:
		GameSettings.set_value(setting, option == setting, false)
	GameSettings.set_value("text_size", "large" if option == "text_size" else "normal", false)
	if option == "remap":
		var event := InputEventKey.new()
		event.physical_keycode = KEY_F8
		GameSettings.rebind("ui_accept", event, false)
	print("P3 COMBAT ACCESSIBILITY ", option)
	return true


func _try_exercise(pending: Array) -> bool:
	for kind: String in pending:
		if kind == "move_rank" and not _hud.move.disabled:
			_hud.move.pressed.emit()
		elif kind == "use_item" and not _hud.items.disabled:
			_hud.items.select(1)
			_hud.items.item_selected.emit(1)
		else:
			continue
		if _hud.targets.get_child_count() > 0:
			pending.erase(kind)
			(_hud.targets.get_child(0) as Button).pressed.emit()
			return true
	return false


func _select_attack() -> bool:
	var enemies: Array = []
	for fighter: Dictionary in _view.get("combatants", []):
		if fighter["side"] == "enemy" and not fighter["dead"]:
			enemies.append(fighter["id"])
	for skill: Button in _hud.skills.get_children():
		if skill.disabled:
			continue
		var targets: Array = skill.get_meta("target_ids", [])
		if targets.is_empty() or targets[0] not in enemies:
			continue
		skill.pressed.emit()
		return _hud.targets.get_child_count() > 0
	return false


func _wait_for_revision(wanted: int) -> bool:
	if not await _wait_until(func() -> bool: return _revision >= wanted and not _busy, 12000):
		if not _test_failed:
			_fail("ui.error.test_command")
		return false
	return not _test_failed


func _wait_until(condition: Callable, milliseconds: int) -> bool:
	var deadline := Time.get_ticks_msec() + milliseconds
	while not condition.call():
		if _test_failed or Time.get_ticks_msec() > deadline:
			return false
		await get_tree().process_frame
	return true


func _capture(name: String) -> void:
	if _capture_directory.is_empty() or DisplayServer.get_name() == "headless":
		return
	await RenderingServer.frame_post_draw
	var result := get_viewport().get_texture().get_image().save_png(_capture_directory.path_join(name + ".png"))
	if result != OK:
		_fail("ui.error.test_capture")


func _hub_request(kind: String) -> Dictionary:
	_request_sequence += 1
	return {"type": kind, "request_id": "r-%d" % _request_sequence, "session_id": "sanctuary", "versions": VERSIONS}


func _open_sanctuary() -> bool:
	$UI/Setup.hide()
	var already_in_town := is_instance_valid(_shared) and _shared.visible
	var request := _hub_request("query_request")
	request["query"] = {"type": "get_sanctuary"}
	var result: Dictionary = await _session.exchange(request)
	var response: Dictionary = result.get("response", {})
	if response.get("request_id") != request["request_id"] or response.get("type") != "view_result":
		return false
	await _refresh_provisions()
	if not _present_sanctuary(response):
		return false
	if _shared != null:
		await _shared.open()
		if not _shared.opened or not campaign_contract.is_empty():
			_sanctuary.show()
		elif not already_in_town:
			_show_town()
	return true


func _refresh_provisions() -> void:
	if _shared != null:
		var catalog := await _shared.remote.call_api(HTTPClient.METHOD_GET, "/sanctuary/provisions/v1")
		_provisions = catalog.get("response", {}) if catalog.get("status") == 200 else {}


func _refresh_after_forge() -> void:
	if _shared.visible and not _busy and _shared.opened:
		await _open_sanctuary()


func _sanctuary_tab_audio(index: int) -> void:
	if not _sanctuary.visible or index < 0 or index >= _sanctuary.tabs.get_tab_count():
		return
	var tab := _sanctuary.tabs.get_tab_control(index)
	if tab != null:
		_audio.place("memorial" if tab.name == &"Memorial" else "sanctuary")
		_audio.play("ui/u04-tab-switch.wav", -18.0)


## Formats the authoritative company for the presentational Sanctuary screen.
func _present_sanctuary(response: Dictionary) -> bool:
	var view: Dictionary = response["view"]
	if view.get("type") != "sanctuary" or not view.has("roster"):
		return false
	var selected := _sanctuary.tabs.get_tab_control(_sanctuary.tabs.current_tab)
	_audio.place("memorial" if selected != null and selected.name == &"Memorial" else "sanctuary")
	_hub_revision = int(response["revision"])
	_hub_view = view
	var ready: Array[Dictionary] = []
	var recovery: Array[Dictionary] = []
	for member: Dictionary in view["roster"]:
		var name := SanctuaryScreen.member_option(member["id"])
		var mind: String = member["mind"]
		var shown := "" if mind == "steady" else " (%s)" % tr("ui.mind." + mind)
		var level := tr("ui.sanctuary.level") % int(member["level"])
		if int(member["xp_next"]) > 0:
			level += " " + tr("ui.sanctuary.xp_progress") % [int(member["xp"]), int(member["xp_next"])]
		if member["status"] == "ready":
			var stress := tr("ui.sanctuary.stress_value") % int(member["stress"])
			ready.append({"id": member["id"], "label": name, "detail": "%s\n%s%s" % [level, stress, shown]})
			if int(member["stress"]) > 0 or mind != "steady":
				recovery.append({"id": member["id"], "label": tr("ui.shop.rest" if view.get("rest_currency") == "gold" else "ui.sanctuary.rest") % [name, int(view["rest_cost"])]})
	var recruits: Array[Dictionary] = []
	if is_instance_valid(_shared):
		_shared.hunt_roster.assign(ready.map(func(member: Dictionary) -> String: return member["id"]))
	var dismiss: Array[Dictionary] = []
	for offer: Dictionary in view["recruits"]:
		var role := Localization.display(str(offer["role"]))
		recruits.append({"id": offer["id"], "label": role, "role": offer["role"]})
		dismiss.append({"id": offer["id"], "label": tr("ui.sanctuary.dismiss") % role})
	var tiers: Array[Dictionary] = []
	for tier: Dictionary in view.get("tiers", []):
		tiers.append({"id": tier["id"], "label": tr("ui.sanctuary.tier_xp") % [tr(TIER_NAMES[tier["id"]]), int(tier["xp"])],
			"death_risk_target_percent": tier.get("death_risk_target_percent", -1)})
	var memorials: Array[Dictionary] = []
	for receipt: Dictionary in view["settlements"]:
		for death: Dictionary in receipt["deaths"]:
			memorials.append(death)
	_sanctuary.present_company(view, int(_provisions.get("gold", view.get("gold", -1))))
	if _sanctuary.present_mineral_stash(view.get("mineral_stash", [])) != OK:
		return false
	var routes: Array[Dictionary] = []
	var offered: Array = view.get("routes", [])
	var board_route := ""
	if is_instance_valid(_shared):
		board_route = _shared.quest_preparation.get("route", "")
		var forming: Variant = _shared.snapshot.get("party")
		if forming is Dictionary and forming.get("status") == "forming" and forming.get("id") == _coop_routes_party:
			offered = _coop_routes
	for id: String in offered:
		var story_route := id in ["canto1:quest_ruins", "canto1:quest_ruins_well"]
		if (story_route or not campaign_contract.is_empty()) and id != campaign_contract and id != board_route:
			continue
		var name_key := "canto1:enemy." + id.trim_prefix("canto1:") + ".name"
		if story_route:
			name_key = "canto1:quest.ruins.title" if id == "canto1:quest_ruins" else "canto1:quest.ruins.well"
		var title := tr("ui.sanctuary.route_prototype") if id == "expedition" else tr("ui.sanctuary.route_canto") % tr(name_key)
		routes.append({"id": id, "label": title})
	var hub := {"recruits": recruits, "dismiss": dismiss, "recovery": recovery, "shop": [], "roster": ready,
		"supplies": [], "tiers": tiers, "routes": routes}
	var stock: Dictionary = _provisions.get("stock", {})
	var packables := stock.keys()
	packables.sort()
	for item: String in packables:
		var count := int(stock[item])
		if count > 0:
			hub.supplies.append({"id": item, "label": Localization.display(item), "available": mini(16, count)})
	if view.get("modifier") is Dictionary:  # the modifier the next Embark pins (#111)
		hub["risk"] = tr("ui.sanctuary.world_modifier") % int(view["modifier"]["light_decay_per_move"])
	if _sanctuary.present_hub(hub) != OK or _sanctuary.present_memorial(memorials) != OK:
		return false
	if not view["settlements"].is_empty():
		var last: Dictionary = view["settlements"][-1]
		var burns: Array[Dictionary] = []
		for burn: Dictionary in last["burns"]:
			burns.append({"id": burn["item"], "quantity": int(burn["quantity"])})
		var counts: Dictionary = {}
		for item: String in last["secured_loot"]:
			counts[item] = int(counts.get(item, 0)) + 1
		for stack: Dictionary in last.get("returned_pack", []):
			if stack["kind"] == "mineral":
				counts[stack["id"]] = int(counts.get(stack["id"], 0)) + int(stack["quantity"])
		var secured: Array[Dictionary] = []
		for item: String in counts:
			secured.append({"id": item, "quantity": counts[item]})
		if _sanctuary.present_settlement({"deaths": last["deaths"], "burns": burns, "secured_loot": secured}) != OK:
			return false
	if not campaign_contract.is_empty() and not _sanctuary.select_route(campaign_contract):
		return false
	if is_instance_valid(_shared):
		if not board_route.is_empty():
			_sanctuary.select_route(board_route)
		_sanctuary.lock_route(not board_route.is_empty())
		_cancel_board_prep.visible = not board_route.is_empty()
	_sanctuary.set_embark_pending(false)
	$UI/Header.hide()
	$UI/Result.hide()
	if not is_instance_valid(_shared):
		_sanctuary.show()
	# First-run onboarding (#74) for a new company, until the player finishes or skips it once.
	# It lives inside the Sanctuary screen, so it hides with it and never covers exploration or combat.
	if view["settlements"].is_empty() and not _sanctuary.has_node("Onboarding") and OnboardingPanel.should_show():
		_sanctuary.add_child(OnboardingPanel.overlay())
	return true


func _hub_action(action: Dictionary) -> void:
	if _busy or _session == null:
		return
	var command := {"type": "rest", "member_id": action["id"]}
	if action["type"] in ["recruit", "dismiss"]:
		command = {"type": action["type"], "recruit_id": action["id"]}
	_set_busy(true)
	var request := _hub_request("command_request")
	request.merge({"expected_revision": _hub_revision, "idempotency_key": "hub-%d" % _hub_revision, "command": command})
	var result: Dictionary = await _session.exchange(request)
	var response: Dictionary = result.get("response", {})
	if action["type"] == "recover" and response.get("type") == "command_result":
		await _refresh_provisions()
	_set_busy(false)
	var accepted: bool = response.get("request_id") == request["request_id"] and response.get("type") == "command_result"
	if accepted and _session is ExpeditionRemote and response.get("view") is Dictionary:
		# The last queried stash includes Forge debits. The saved command reply is replay-compatible.
		response["view"]["mineral_stash"] = _hub_view.get("mineral_stash", [])
	if not accepted or not _present_sanctuary(response):
		var error: Dictionary = response.get("error", {})
		var reason: String = error.get("reason", error.get("code", result.get("transport_error", "invalid_response")))
		await _open_sanctuary()
		_notice_message = ["ui.sanctuary.refused", [reason]]
		_sanctuary.notice.text = _message(_notice_message)


func _embark(action: Dictionary) -> void:
	if _busy or _session == null:
		_sanctuary.set_embark_pending(false)
		return
	if _shared != null and _shared.cooperative:
		var party_info: Variant = _shared.snapshot.get("party")
		var party_id: String = str(party_info.get("id", "")) if party_info is Dictionary and party_info.get("status") == "forming" else ""
		var selection := _shared.quest_preparation
		if not selection.is_empty() and selection["party_id"] != party_id:
			_clear_board_preparation()
			_present_sanctuary({"view": _hub_view, "revision": _hub_revision})
			_sanctuary.notice.text = "ui.quest_board.party_changed"
			return
		if not party_id.is_empty():
			await _ready_coop(party_info, action)
			return
	var ids: Array = []
	for slot: Dictionary in action["party"]:
		ids.append(slot["character_id"])
	_embarked = ids
	_extraction_prompt = {}
	if _shared != null:
		_shared.close()  # not awaited: the driver and the player see Embark start at once
	_session_id = "expedition-" + Crypto.new().generate_random_bytes(12).hex_encode()
	_revision = 0
	_view.clear()
	var command := {"type": "start_run", "scenario_id": action.get("scenario_id", "expedition"), "party_ids": ids,
		"tier": action.get("tier", "easy")}
	if _shared != null and _hub_view.get("rest_currency") == "gold":
		command["supplies"] = action.get("supplies", [])
	if _session is ExpeditionRemote:
		_session.quest_paper_id = _shared.quest_preparation.get("paper_id", "")
	await _command(command)
	if _session is ExpeditionRemote:
		_session.quest_paper_id = ""
		if not _view.is_empty() and not _shared.quest_preparation.is_empty():
			_clear_board_preparation()
	if _view.is_empty():
		if _shared != null:
			_shared.open()
		_sanctuary.notice.text = _status.text
		_status.text = ""
		_sanctuary.set_embark_pending(false)


func _ready_coop(party_info: Dictionary, action: Dictionary) -> void:
	_sanctuary.set_embark_pending(false)
	if action["party"].size() not in [2, 4]:
		_sanctuary.notice.text = "ui.coop.two_members"
		return
	var roster: Array = action["party"].map(func(slot: Dictionary) -> String: return slot["character_id"])
	var vote := {"roster": roster, "supplies": action.get("supplies", [])}
	var base := "/coop/v1/parties/%s" % party_info["id"]
	if roster.size() == 4:
		var selection := _shared.quest_preparation
		var current := await _shared.remote.call_api(HTTPClient.METHOD_GET, "/coop/v1/current")
		if current.get("response", {}).get("leader", false):
			var plan := {"scenario_id": action["scenario_id"], "tier": action.get("tier", "easy")}
			if not selection.is_empty():
				plan.merge({"quest_paper_id": selection["paper_id"], "party_revision": selection["party_revision"]})
			current = await _shared.remote.call_api(HTTPClient.METHOD_POST,base + "/plan",plan)
		var agreed: Dictionary = current.get("response", {}).get("plan", {})
		if not agreed.get("available",false) or agreed.get("scenario") != action["scenario_id"] or agreed.get("tier") != action.get("tier","easy"):
			_sanctuary.notice.text = "ui.quest_board.paper_unavailable"
			return
		vote["preferred"] = roster.slice(0,2)
		vote["plan_revision"] = agreed["revision"]
	var result := await _shared.remote.call_api(HTTPClient.METHOD_POST, base + "/ready", vote)
	if result.get("status") != 200:
		_sanctuary.notice.text = tr("ui.shared.refused") % result.get("response", {}).get("code", "invalid_response")
		return
	_shared.coop_scenario = action.get("scenario_id", "expedition")
	_shared.coop_tier = action.get("tier", "easy")
	_show_town()
	_shared._services.show()
	if _shared.quest_preparation.is_empty():
		_shared.notice.text = "ui.coop.ready"
	else:
		_shared.notice.text = tr("ui.quest_board.ready_count") % result["response"]["ready_accounts"].size()


## Local G1 observations (docs/planning/phases/evidence/P3_PLAYTEST_LOG.md). Logging never affects play.
func _log_accepted(command: Dictionary, events: Array, view: Dictionary) -> void:
	if _playtest_log == null:
		return
	var run := _session_id
	if command["type"] == "start_run":
		_record("expedition_started", {"run": run})
	elif not _extraction_prompt.is_empty():
		_record("extraction_decided", {"run": run, "decision": _extraction_prompt["room"],
			"elapsed_ms": Time.get_ticks_msec() - int(_extraction_prompt["at"]), "choice": command["type"]})
		_extraction_prompt = {}
	if command["type"] == "desperate_retreat":
		_record("retreat", {"run": run, "kind": "desperate"})
	var causes: Dictionary = {}
	var killers: Dictionary = {}
	var shown: Dictionary = {}
	var obscured: Array = []
	for intent: Dictionary in _view.get("intents", []):
		if intent.has("target_id") and intent.has("skill_id"):
			shown[intent["target_id"]] = intent["skill_id"]
		else:
			obscured.append(intent["enemy_id"])
	for event: Dictionary in events:
		match event["type"]:
			"action_resolved":
				if event["result"] != "miss":
					causes[event["target_id"]] = event["skill_id"]
					killers[event["target_id"]] = event["actor_id"]
			"last_breath":
				if event["unit_id"] in _embarked:
					_record("last_breath", {"run": run, "character": event["unit_id"]})
			"unit_died":
				var unit: String = event["unit_id"]
				if unit in _embarked:
					_record("death", {"run": run, "character": unit,
						"cause": causes.get(unit, event.get("source", "unreported")),
						"telegraph": shown.get(unit, "obscured" if killers.get(unit, "") in obscured else "unreported"),
						"choice": command["type"]})
			"battle_ended":
				if event.get("outcome") == "retreat":
					_record("retreat", {"run": run, "kind": "combat"})
	match view["type"]:
		"complete":
			_record("expedition_outcome", {"run": run, "outcome": view["ending"]})
		"exploration":
			if "extract" in view["expedition"]["actions"]:
				_extraction_prompt = {"room": view["room_id"], "at": Time.get_ticks_msec()}
				_record("extraction_prompted", {"run": run, "decision": view["room_id"]})


func _record(kind: String, data: Dictionary) -> void:
	if _playtest_log == null:
		return
	var result := _playtest_log.record(kind, data)
	if result != OK:
		push_warning("Local playtest log stopped: %s" % error_string(result))
		_playtest_log = null
