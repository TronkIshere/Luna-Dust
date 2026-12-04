class_name ExplorationHud
extends Control

signal stress_subject_changed
signal overlay_changed
## Draws the expedition projection and emits intent. This HUD never changes authoritative state.

signal action_requested(action: Dictionary)

const FIELD_ITEMS := ["canto1:mineral_moondew_stone", "canto1:forge_d01", "canto1:forge_d03", "canto1:forge_d04", "canto1:forge_d05", "canto1:forge_d07", "canto1:forge_d09", "canto1:forge_d10"]
const FIELD_LIGHT := ["canto1:forge_d01", "canto1:forge_d07"]
const FIELD_PREPARATION := ["canto1:forge_d03", "canto1:forge_d04"]
var _field_use := MenuButton.new()
var _forge_gear: Array = []
const DETAIL_TABS := ["company", "pack", "expedition"]
const PROJECTION := preload("res://src/exploration/exploration_projection.gd")
const MAP_VIEW := preload("res://src/ui/exploration_minimap.gd")
const NOTEBOOK := preload("res://src/ui/expedition_notebook.gd")
const NOTEBOOK_PAGES := preload("res://src/ui/expedition_notebook_pages.gd")
const ITEM_DETAILS := preload("res://src/ui/combat_action_details.gd")
const ACTION_LABELS := {
	"interact": "ui.explore.action_interact", "approach": "ui.explore.action_approach", "avoid": "ui.explore.action_avoid",
	"camp": "ui.explore.action_camp", "discard": "ui.explore.action_discard", "use_oil": "ui.explore.action_use_oil",
	"extract": "ui.explore.action_extract", "desperate_retreat": "ui.explore.action_retreat", "recover_gear": "ui.explore.action_recover",
}
const PROMPTS := {
	"none": "ui.explore.prompt_none", "curio": "ui.explore.prompt_curio", "trap": "ui.explore.prompt_trap",
	"encounter": "ui.explore.prompt_encounter", "treasure": "ui.explore.prompt_treasure", "camp": "ui.explore.prompt_camp",
	"authored_event": "ui.explore.prompt_event", "objective": "ui.explore.prompt_objective",
}
const ITEM_COLORS := {
	"supply": Color("#a3c2be"), "found_loot": Color("#edc482"), "recovered_gear": Color("#c7addd"), "mineral": Color("#83bdb3"),
}
const RARITY_STYLE := {
	"common": ["●", Color("#AEAEA2")],
	"uncommon": ["◆", Color("#B9B07A")],
	"rare": ["★", Color("#6F7FB8")],
	"story": ["✦", Color("#D9A441")],
}
const ITEM_STATS := {
	"accuracy": "ui.inspect.accuracy", "crit": "ui.inspect.crit", "speed": "ui.inspect.speed",
	"protection": "ui.inspect.protection", "dodge": "ui.inspect.dodge", "stress_percent": "ui.inspect.stress",
	"deathblow": "ui.inspect.deathblow",
}
const ITEM_USE_STATS := {"heal": "ui.inspect.heal", "light": "ui.inspect.light", "stress": "ui.inspect.stress_change"}
const EQUIPMENT_SLOTS := {
	"weapon": "ui.inspect.equipment_weapon", "armour": "ui.inspect.equipment_armour",
	"trinket_1": "ui.inspect.equipment_trinket_1", "trinket_2": "ui.inspect.equipment_trinket_2",
}
# Placeholder fear barks for a member sent on a tier they fear (#235). The writing team owns the final voice.
const FEAR_LINES := {
	"fear_1": "ui.fear.fear_1", "fear_2": "ui.fear.fear_2", "fear_3": "ui.fear.fear_3",
}
# Required fields and their shapes for the exploration events shared by the projectors.
const EVENT_TYPES := {
	"gear_recovered": {"member_id": "id", "item_id": "id"},
	"room_entered": {"room_id": "id"},
	"light_changed": {"light": "light", "delta": "integer", "band": "band"},
	"stress_changed": {"member_id": "id", "stress": "light", "delta": "integer", "source": "id"},
	"meal": {"required": "ration", "eaten": "ration"},
	"hp_changed": {"unit_id": "id", "hp": "nonnegative"},
	"last_breath": {"unit_id": "id"},
	"last_breath_ended": {"unit_id": "id"},
	"deathblow": {"member_id": "id", "survived": "bool", "source": "id"},
	"unit_died": {"unit_id": "id"},
	"fear_spoken": {"member_id": "id", "line_id": "id"},
	"hidden_exit_found": {"room_id": "id", "destination": "id"},
	"pack_changed": {"used_slots": "slots", "capacity": "capacity"},
	"curio_resolved": {"room_id": "id", "member_id": "id", "success": "bool", "used_supply": "bool"},
	"trap_resolved": {"room_id": "id", "member_id": "id", "success": "bool"},
	"encounter_avoided": {"encounter_id": "id", "member_id": "id"},
	"battle_started": {"encounter_id": "id"},
	"encounter_resolved": {"encounter_id": "id", "outcome": "battle_outcome"},
	"camped": {"room_id": "id", "member_id": "id", "skill": "camp_skill"},
	"night_event": {"room_id": "id", "event_id": "id"},
	"authored_event": {"room_id": "id", "event_id": "id"},
	"objective_completed": {"room_id": "id"},
	"expedition_ended": {"ending": "ending", "reward": "reward", "secures_loot": "bool"},
}

@onready var _minimap: MAP_VIEW = %Minimap
@onready var _slots: GridContainer = %PackSlots
var _rarity := TextureRect.new()
@onready var _members: OptionButton = %Member
@onready var _options: OptionButton = %Option
@onready var _recent: Label = %Recent
@onready var _inspect: PanelContainer = %ItemInspect
@onready var _party_status: GridContainer = %PartyStatus
@onready var _equipment: PanelContainer = %Equipment
@onready var _equipment_member: OptionButton = %EquipmentMember
@onready var _equipment_portrait: TextureRect = %EquipmentPortrait
@onready var _notebook: NOTEBOOK = %Notebook
var _notebook_pages := NOTEBOOK_PAGES.new()
var _notebook_menu := PopupMenu.new()

var _actions: Array = []
var _party: Array = []
var _pack: Array = []
var _fallen_gear: Array = []
var _peer_corpse: Array = []
var _loot_menu := MenuButton.new()
var _feature := ""
var _station: Dictionary = {}
var _station_room := ""
var _station_deadline := 0
var _station_window := 0
var _station_near := false
var _mine_in_reach: Dictionary = {}
var _station_second := -1
var _ossuary_seals := -1
var _tidewarden_anchors := -1
var _selected_slot := -1
var _selected_equipment_slot := ""
var _equipment_slots: Dictionary[String, Button] = {}
var _world_flags: Array = []
var _input_locked := false
var _history: Array = []  # recent events, formatted when shown so they follow the language
var _last_view: Dictionary = {}
var _buttons: Dictionary[String, Button] = {}
var _item_catalog: Dictionary = {}
var _compact := false
var _overlay := ""
var _chart_mode := "sketch"
var _detail_tab := "company"
var _chart_rooms := {}
var _chart_passages := {}
var _chart_last_mark := ""
var _chart_room := ""
var _chart_previous := ""


func _ready() -> void:
	GameSettings.bus.changed.connect(_on_setting)
	(%Prompt as Label).visible = GameSettings.value("hints")
	set_process(false)
	_members.item_selected.connect(stress_subject_changed.emit.unbind(1))
	_rarity.name = "Rarity"
	_rarity.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	_rarity.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_CENTERED
	_rarity.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_rarity.position = Vector2(0, 2)
	_rarity.size = Vector2(8, 8)
	%Selected.add_child(_rarity)
	var items: Variant = CantoMap.pack_file("items.json")
	if items is Dictionary and items.get("format") == "canto1-items-v1" and items.get("items") is Array:
		for item: Dictionary in items["items"]:
			_item_catalog[item["id"]] = item
			for legacy: String in item.get("replaces", []):
				_item_catalog[legacy] = item
				_item_catalog["core:" + legacy] = item
	(%CloseInspect as Button).pressed.connect(close_item_inspect)
	(%ChartRecord as Button).pressed.connect(record_chart_room)
	(%ChartClose as Button).pressed.connect(_set_overlay.bind(""))
	(%OpenChart as Button).pressed.connect(_set_overlay.bind("chart"))
	_notebook.close_requested.connect(_set_overlay.bind(""))
	_notebook.tab_requested.connect(_set_detail_tab)
	_notebook.member_requested.connect(_inspect_member)
	_notebook.leader_requested.connect(_select_travel_actor)
	_notebook.equipment_requested.connect(_notebook_item)
	_notebook_pages.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_notebook_pages.size = Vector2(640, 360)
	_notebook_pages.hide()
	_notebook.add_child(_notebook_pages)
	_notebook_pages.requested.connect(_notebook_command)
	_notebook_pages.add_child(_notebook_menu)
	_notebook_menu.id_pressed.connect(_notebook_choice)
	_set_detail_tab(0)
	_equipment_member.item_selected.connect(_select_equipment_member)
	for key: String in EQUIPMENT_SLOTS:
		var slot := Button.new()
		slot.size_flags_horizontal = Control.SIZE_EXPAND_FILL
		slot.add_theme_constant_override("icon_max_width", 16)
		slot.add_theme_color_override("font_disabled_color", Color("#b0ae9d"))
		slot.pressed.connect(_select_equipment_slot.bind(key))
		(%EquipmentSlots as GridContainer).add_child(slot)
		_equipment_slots[key] = slot
	for index in range(PROJECTION.PACK_CAPACITY):
		var button := Button.new()
		button.custom_minimum_size = Vector2(36, 24)
		button.add_theme_font_size_override("font_size", 12)
		button.alignment = HORIZONTAL_ALIGNMENT_CENTER
		button.pressed.connect(_select_slot.bind(index))
		_slots.add_child(button)
	for action: String in ACTION_LABELS:
		var button := Button.new()
		button.name = action.capitalize().replace(" ", "")
		button.text = ACTION_LABELS[action]
		button.pressed.connect(request_action.bind(action))
		(%Actions as GridContainer).add_child(button)
		_buttons[action] = button
	_buttons["desperate_retreat"].tooltip_text = "ui.explore.retreat_tip"
	_buttons["discard"].tooltip_text = "ui.explore.discard_tip"
	_field_use.hide()
	_field_use.get_popup().id_pressed.connect(_use_field_item)
	(%Actions as GridContainer).add_child(_field_use)
	_loot_menu.text = "ui.recovery.loot_partner"
	_loot_menu.name = "LootCorpse"
	_loot_menu.hide()
	_loot_menu.get_popup().id_pressed.connect(_loot_partner_item)
	(%Actions as GridContainer).add_child(_loot_menu)


func _on_setting(key: String, _value: Variant) -> void:
	if key == "hints":
		_update_walk_hud()


## Formatted text follows a language switch (#287): the last view is presented again.
func _notification(what: int) -> void:
	if what == NOTIFICATION_TRANSLATION_CHANGED and is_node_ready() and not _last_view.is_empty():
		present(_last_view)


func present(view: Dictionary) -> Error:
	if view.get("type") != "exploration" or not view.get("room_id") is String:
		return ERR_INVALID_DATA
	var fresh := not is_same(view, _last_view)
	_last_view = view
	if not view.has("expedition"):
		_compact = false
		(%Room as Label).text = _display(view["room_id"])
		(%Legacy as PanelContainer).show()
		(%Expedition as Control).hide()
		_selected_slot = -1
		_selected_equipment_slot = ""
		_inspect.hide()
		_actions.clear()
		_history.clear()
		_show_recent()
		return OK
	if not PROJECTION.valid(view):
		return ERR_INVALID_DATA
	var data: Dictionary = view["expedition"]
	_compact = ExplorationRoom.uses_compact_hud(data)
	_chart_mode = data.get("chart_mode", "sketch")
	if _chart_mode == "none" and _overlay == "chart":
		_overlay = ""
	if _compact and _chart_room != view["room_id"]:
		_chart_previous = _chart_room
		_chart_room = view["room_id"]
	var previous_member := _selected_value(_members)
	var previous_option := _selected_value(_options)
	var same_pack: bool = _pack == data["pack"]
	var same_feature: bool = _feature == data["feature"]
	_actions = data["actions"].duplicate()
	_party = data["party"].duplicate(true)
	_pack = data["pack"].duplicate(true)
	_forge_gear = data.get("forge_gear", [])
	_world_flags = data["world_flags"] if data.get("world_flags") is Array else []
	_fallen_gear = data.get("fallen_gear", []).duplicate(true)
	_peer_corpse = data.get("peer_corpse_gear", []).duplicate(true)
	_feature = data["feature"]
	if not same_pack:
		_selected_slot = -1
	(%Legacy as PanelContainer).hide()
	(%Expedition as Control).show()
	var chamber := %Chamber as Label
	chamber.text = _display(data["room_template"])
	chamber.tooltip_text = chamber.text
	(%Light as Label).text = tr("ui.explore.light") % [int(view["light"]), _display(data["light_band"])]
	var station: Dictionary = data.get("ossuary_station", {})
	if fresh or station != _station or _station_room != data["room_template"]:
		var ticks := Time.get_ticks_msec()
		_station_deadline = ticks + int(station.get("remaining_ms", 0))
		_station_window = ticks + int(station.get("window_ms", 0))
	_station = station
	_station_room = data["room_template"]
	_ossuary_seals = int(data.get("ossuary_seals", -1))
	_tidewarden_anchors = int(data.get("tidewarden_anchors", -1))
	set_process(not _station.is_empty() and _station["started"])
	var hunger: Dictionary = data["hunger"]
	var meals := int(hunger["rooms_until_meal"])
	var required := int(hunger["rations_required"])
	(%Meal as Label).text = (tr("ui.explore.meal_one") if meals == 1 else tr("ui.explore.meal_many")) % meals + "\n" \
		+ (tr("ui.explore.rations_one") if required == 1 else tr("ui.explore.rations_many")) % required
	(%Prompt as Label).text = PROMPTS[_feature] if _fallen_gear.is_empty() else "ui.explore.prompt_fallen_gear"
	(%Prompt as Label).visible = GameSettings.value("hints") or not _station.is_empty() or _ossuary_seals >= 0 or _tidewarden_anchors >= 0
	_buttons["interact"].text = ACTION_LABELS["interact"]
	_buttons["interact"].disabled = _input_locked
	_buttons["extract"].text = ACTION_LABELS["extract"]
	if _station_room in ["canto1:ossuary.c1", "canto1:ossuary.c2", "canto1:moonwatch.c1", "canto1:moonwatch.c2",
			"canto1:riptide.c1", "canto1:riptide.c2", "canto1:warden_grotto.c1", "canto1:warden_grotto.c2"]:
		_buttons["extract"].text = "ui.explore.ossuary_early"
	elif _station_room in ["canto1:ossuary.x2", "canto1:moonwatch.r2", "canto1:riptide.r2", "canto1:warden_grotto.r2"]:
		_buttons["extract"].text = "ui.explore.ossuary_surface"
	if _ossuary_seals >= 0:
		(%Prompt as Label).text = tr("ui.explore.ossuary_seals") % _ossuary_seals
	elif _tidewarden_anchors >= 0:
		(%Prompt as Label).text = tr("ui.explore.tidewarden_anchors") % _tidewarden_anchors
	_update_station(true)
	if not _compact:
		_minimap.present(data["map"], view["room_id"])
	_show_recent()
	_show_party_status()
	_show_equipment()
	_show_pack()
	_show_choices(previous_member, previous_option if same_feature else "")
	_show_peer_corpse()
	_update_walk_hud()
	return OK


func uses_compact_hud() -> bool:
	return _compact


func has_overlay() -> bool:
	return _compact and not _overlay.is_empty()


func details_open() -> bool:
	return not _compact or _overlay == "details"


func handle_walk_input(event: InputEvent) -> bool:
	if not _compact or not is_visible_in_tree():
		return false
	if _overlay == "details" and _notebook_pages.handle_key(event):
		return true
	if event.is_action_pressed("expedition_details"):
		_set_overlay("" if _overlay == "details" else "details")
	elif event.is_action_pressed("expedition_pack"):
		var close := _overlay == "details" and _detail_tab == "pack"
		_detail_tab = "pack"
		_set_overlay("" if close else "details")
		if not close:
			_notebook_pages.focus_pack()
	elif _overlay == "details" and event is InputEventKey and event.pressed and not event.echo \
			and event.physical_keycode in [KEY_Q, KEY_E]:
		_set_detail_tab(posmod(DETAIL_TABS.find(_detail_tab) + (-1 if event.physical_keycode == KEY_Q else 1),
			DETAIL_TABS.size()))
	elif event.is_action_pressed("expedition_chart") and _chart_mode != "none":
		_set_overlay("" if _overlay == "chart" else "chart")
	elif event.is_action_pressed("expedition_record") and _overlay == "chart":
		record_chart_room()
	elif event.is_action_pressed("expedition_interact") and not has_overlay():
		if not _mine_in_reach.is_empty() and not _input_locked \
				and _mine_in_reach.get("strikes", 0) < DescentGateArt.DUST_STRIKES:
			action_requested.emit({"type": "mine", "deposit_id": _mine_in_reach["id"]})
		else:
			var action := _walk_action()
			if not action.is_empty():
				request_action(action)
	elif event.is_action_pressed("ui_cancel") and has_overlay():
		if _overlay != "details" or _detail_tab != "pack" or not close_item_inspect():
			_set_overlay("")
	else:
		return false
	return true


func _set_overlay(overlay: String) -> void:
	if overlay == "chart" and _chart_mode == "none":
		return
	_overlay = overlay
	_update_walk_hud()
	overlay_changed.emit()


func _set_detail_tab(index: int) -> void:
	_detail_tab = DETAIL_TABS[index]
	_update_walk_hud()


func _walk_action() -> String:
	if "interact" in _actions:
		return "interact"
	if "extract" in _actions and _feature != "camp":
		return "extract"
	return ""


func _update_walk_hud() -> void:
	var details := details_open()
	var chart := _compact and _overlay == "chart"
	var company := details and (not _compact or _detail_tab == "company")
	var pack := details and not _compact
	var expedition := details and not _compact
	_notebook.visible = _compact and details
	if _notebook.visible:
		_notebook.position = -global_position
		_show_notebook()
	var heading: PanelContainer = $Expedition/Heading
	heading.visible = company and not _compact
	%PartyStatus.visible = heading.visible
	var supplies: PanelContainer = %Supplies
	supplies.visible = expedition and (_compact or not _inspect.visible)
	_equipment.visible = company and not _compact and _equipment_member.item_count > 0
	var sidebar: HBoxContainer = $Expedition/PackAndInspect
	sidebar.visible = pack
	if _compact and details:
		supplies.position = Vector2(12, 34)
		supplies.size = Vector2(592, 0)
		sidebar.position = Vector2(12, 34)
		sidebar.size = Vector2(592, 0)
		sidebar.alignment = BoxContainer.ALIGNMENT_BEGIN
	elif not _compact:
		heading.position = Vector2.ZERO
		heading.size = Vector2(205, 0)
		_equipment.position = Vector2(0, 109)
		_equipment.size = Vector2(198, 146)
		supplies.position = Vector2(208, 0)
		supplies.size = Vector2(222, 0)
		sidebar.position = Vector2(205, 0)
		sidebar.size = Vector2(411, 0)
		sidebar.alignment = BoxContainer.ALIGNMENT_END
	_minimap.visible = not _compact
	%OpenChart.visible = _compact and _chart_mode != "none"
	$Expedition/PackAndInspect/Sidebar/Details/MapLabel.visible = not _compact
	%WalkKeys.visible = _compact and not details
	(%Recent as Label).visible = expedition
	$Expedition/Footer/Rows/Controls.visible = expedition
	(%Actions as GridContainer).columns = 3 if _compact and details else 4
	var meaningful := not _station.is_empty() or _ossuary_seals >= 0 or _tidewarden_anchors >= 0 or _feature != "none" or not _fallen_gear.is_empty()
	%Prompt.visible = (bool(GameSettings.value("hints")) and (expedition or meaningful)) or not _station.is_empty() \
		or _ossuary_seals >= 0 or _tidewarden_anchors >= 0
	var footer: PanelContainer = $Expedition/Footer
	var action_y := supplies.position.y + supplies.get_combined_minimum_size().y + 12.0
	footer.position = Vector2(12, action_y) if _compact and details else Vector2(0, 294 if _compact else 257)
	footer.visible = not chart and (expedition or not details)
	footer.size = Vector2(548 if _compact and details else 616, 0)
	# The panel's minimum height settles after its controls have changed visibility.
	footer.set_deferred("size", Vector2(548 if _compact and details else 616, 0))
	$Expedition/Chart.visible = chart
	if chart:
		_update_chart()
	else:
		_update_walk_keys()


func set_mineral_in_reach(deposit: Dictionary) -> void:
	_mine_in_reach = deposit
	_update_walk_keys()


func _update_walk_keys() -> void:
	if not _compact:
		return
	var action := _walk_action()
	var key_text := tr("ui.explore.walk_no_chart" if _chart_mode == "none" else "ui.explore.walk_keys")
	if not _mine_in_reach.is_empty() and not _input_locked:
		if _mine_in_reach.has("strikes"):
			var strikes: int = _mine_in_reach["strikes"]
			key_text += "     " + (tr("ui.explore.dust_vein_mined") if strikes == DescentGateArt.DUST_STRIKES
				else tr("ui.explore.walk_interact") % (tr("ui.explore.dust_vein") % [
					strikes, DescentGateArt.DUST_STRIKES, int(_last_view.get("light", 0))]))
			var expedition: Dictionary = _last_view.get("expedition", {})
			if expedition.has("dust_carried"):
				key_text += "     " + tr("ui.explore.dust_carried") % int(expedition["dust_carried"])
		else:
			var deposit := tr("ui.explore.mine_deposit") % [_display(_mine_in_reach["mineral"]), int(_mine_in_reach["quantity"])]
			key_text += "     " + tr("ui.explore.walk_interact") % deposit
	elif not action.is_empty() and not _buttons[action].disabled:
		key_text += "     " + tr("ui.explore.walk_interact") % tr(_buttons[action].text)
	(%WalkKeys as Label).text = key_text


func _can_record_chart() -> bool:
	if _chart_mode != "sketch" or _chart_room.is_empty():
		return false
	return not _chart_rooms.has(_chart_room) or (_chart_rooms.has(_chart_previous)
			and not _chart_passages.has(_passage_key()))


func record_chart_room() -> void:
	var paper_open := _overlay == "chart" or (_overlay == "details" and _detail_tab == "expedition"
		and _notebook_pages.map_open)
	if not paper_open or _input_locked or not _can_record_chart():
		return
	var data: Dictionary = _last_view["expedition"]
	for room: Dictionary in data["map"]:
		if room["room_id"] != _chart_room or not room["visited"]:
			continue
		_chart_rooms[_chart_room] = _chart_mark(room, data["room_template"])
		_chart_last_mark = _chart_room
		if _chart_rooms.has(_chart_previous):
			_chart_passages[_passage_key()] = [_chart_previous, _chart_room]
		_update_chart()
		_show_notebook()
		return


func _passage_key() -> String:
	var endpoints := [_chart_previous, _chart_room]
	endpoints.sort()
	return "/".join(endpoints)


func _chart_mark(room: Dictionary, template: String) -> Dictionary:
	var id: String = room["room_id"]
	return {"template": template, "point": Vector2(float(room["x"]), float(room["y"])),
		"label": "H1+" if id == "h1_flood" else id.trim_prefix("room-").to_upper()}


func _chart_content() -> Dictionary:
	var data: Dictionary = _last_view.get("expedition", {})
	var provided := _chart_mode == "provided"
	var chart: Dictionary = _chart_rooms
	if provided:
		chart = {}
		for cell: Dictionary in data["map"]:
			chart[cell["room_id"]] = _chart_mark(cell, cell.get("template", cell["room_id"]))
	return {"rooms": chart, "links": data.get("chart_links", []) if provided else _chart_passages.values(),
		"mark": _chart_room if provided else _chart_last_mark}


func _update_chart() -> void:
	var provided := _chart_mode == "provided"
	var chart := _chart_content()
	%ChartPaper.present(chart["rooms"], chart["links"], chart["mark"])
	%ChartRecord.visible = not provided
	%ChartRecord.disabled = _input_locked or not _can_record_chart()
	%ChartHint.text = "ui.explore.chart_provided" if provided else ("ui.explore.chart_blank" if chart["rooms"].is_empty() else "ui.explore.chart_hint")


func set_station_proximity(near: bool) -> void:
	_station_near = near
	_update_station(true)


func _process(_delta: float) -> void:
	_update_station(false)


func _update_station(force: bool) -> void:
	if _station.is_empty():
		return
	var started: bool = _station["started"]
	if _station.has("input"):
		_update_live_station(force, started)
		return
	var seconds := maxi(0, ceili((_station_deadline - Time.get_ticks_msec()) / 1000.0)) if started else 0
	if not force and seconds == _station_second:
		return
	_station_second = seconds
	var label := tr("%s.step_%d" % [_station_room, int(_station["step"])])
	var prompt := %Prompt as Label
	if seconds > 0:
		prompt.text = tr("ui.explore.ossuary_timer") % [label, floori(seconds / 60.0), seconds % 60]
	elif not _station_near:
		prompt.text = tr("ui.explore.ossuary_walk") % label
	else:
		prompt.text = tr("ui.explore.ossuary_ready") % label
	_buttons["interact"].text = "ui.explore.ossuary_finish" if started else "ui.explore.ossuary_start"
	_buttons["interact"].disabled = _input_locked or not _station_near or seconds > 0
	_update_walk_keys()
	if started and seconds == 0:
		set_process(false)


func _update_live_station(force: bool, started: bool) -> void:
	var ticks := Time.get_ticks_msec()
	var until_open := ceili((_station_deadline - ticks) / 1000.0)
	var until_close := ceili((_station_window - ticks) / 1000.0)
	var phase := until_open if until_open > 0 else -maxi(0, until_close)
	if not force and phase == _station_second:
		return
	_station_second = phase
	var label := tr("%s.step_%d" % [_station_room, int(_station["step"])])
	var button := _buttons["interact"]
	var ready := started and until_open <= 0
	var prompt := label
	var mechanism: String = _station.get("mechanism", "water")
	if started:
		if until_open > 0:
			prompt = tr("ui.explore.ossuary_wait_" + mechanism) % [label, until_open]
		elif until_close > 0:
			prompt = tr("ui.explore.ossuary_flow_open") % [label, int(_station["beats"]) + 1, int(_station["total"]), until_close]
		else:
			prompt = tr("ui.explore.ossuary_flow_missed") % label
	elif not _station_near:
		prompt = tr("ui.explore.ossuary_walk") % label
	(%Prompt as Label).text = prompt
	var hauling := _station_room in ["canto1:ossuary.x1", "canto1:ossuary.x2", "canto1:riptide.r1", "canto1:warden_grotto.r1"]
	if ready and until_close <= 0:
		button.text = "ui.explore.ossuary_flow_retry"
	elif mechanism != "water":
		var target := ExplorationRoom.station_target(_station)
		var suffix := "_resonator" if target == "resonators" else ("_relay" if target == "relays" else "")
		button.text = "ui.explore.ossuary_act_" + mechanism + suffix
	elif hauling:
		button.text = "ui.explore.ossuary_haul" if int(_station["beats"]) % 2 == 0 else "ui.explore.ossuary_tie"
	else:
		button.text = "ui.explore.ossuary_valve" if not started or int(_station["beats"]) % 2 == 1 else "ui.explore.ossuary_latch"
	button.disabled = _input_locked or not _station_near or (started and not ready)
	_update_walk_keys()


func _show_party_status() -> void:
	for card: Control in _party_status.get_children():
		_party_status.remove_child(card)
		card.queue_free()
	for member: Dictionary in _party:
		var card := VBoxContainer.new()
		card.custom_minimum_size.x = 44
		card.size_flags_horizontal = Control.SIZE_EXPAND_FILL
		var name_text := RankedArena.short_name(member["id"])
		var hp := int(member["hp"])
		var max_hp := int(member["max_hp"])
		var stress := int(member["stress"])
		var portrait := TextureRect.new()
		portrait.texture = CharacterArt.decision_portrait(RankedArena.character_id(member["id"]), 0)
		portrait.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
		portrait.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_CENTERED
		portrait.custom_minimum_size.y = 26
		portrait.mouse_filter = Control.MOUSE_FILTER_PASS
		portrait.tooltip_text = name_text
		card.add_child(portrait)
		var values := Label.new()
		values.text = "%d/%d\n◆ %d" % [hp, max_hp, stress]
		if portrait.texture == null:
			portrait.hide()
			values.text = name_text + "\n" + values.text
		values.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
		values.text_overrun_behavior = TextServer.OVERRUN_TRIM_ELLIPSIS
		values.mouse_filter = Control.MOUSE_FILTER_PASS
		values.tooltip_text = name_text + "\n" + tr("ui.explore.member_tip") % [hp, max_hp, stress]
		values.accessibility_name = values.tooltip_text
		card.add_child(values)
		var inspect := Button.new()
		inspect.text = name_text
		inspect.tooltip_text = name_text + "\n" + tr("ui.explore.inspect_member")
		inspect.add_theme_font_size_override("font_size", 12)
		inspect.text_overrun_behavior = TextServer.OVERRUN_TRIM_ELLIPSIS
		inspect.custom_minimum_size.x = 50
		inspect.pressed.connect(_inspect_member.bind(member["id"]))
		card.add_child(inspect)
		_party_status.add_child(card)


func _inspect_member(id: String) -> void:
	_choose(_equipment_member, id)
	_select_equipment_member(_equipment_member.selected)
	_show_notebook()


func _show_notebook() -> void:
	if not _notebook.visible or not _last_view.has("expedition"):
		return
	var member := _inspected_member()
	var stats: Dictionary = member.get("dossier", {}).get("stats", {})
	var gear := {}
	for key: String in EQUIPMENT_SLOTS:
		var id := _equipment_item(key)
		var label := tr(EQUIPMENT_SLOTS[key]) if not key.begins_with("trinket") else tr("ui.explore.notebook_trinket")
		var measure := ""
		if not id.is_empty() and not stats.is_empty():
			if key == "weapon":
				measure = "%s %d–%d" % [tr("ui.combat.damage_short"), int(stats["damage_min"]), int(stats["damage_max"])]
			elif key == "armour":
				measure = "%s %d%%" % [tr("ui.combat.protection_short"), int(stats["protection"])]
		gear[key] = {"label": label, "name": _item_name(id) if not id.is_empty() else "", "measure": measure,
			"icon": _item_icon(id) if not id.is_empty() else null, "inspectable": _item_catalog.has(id)}
	var tab := DETAIL_TABS.find(_detail_tab)
	_notebook.present(tab, (%Chamber as Label).text, _party, member, gear, selected_member_id(), _input_locked)
	if tab > 0:
		_notebook_pages.present(tab, _party, _notebook_projection())
	else:
		_notebook_pages.hide()


func _notebook_projection() -> Dictionary:
	var data: Dictionary = _last_view["expedition"]
	var entries: Array[Dictionary] = []
	var oils := 0
	var rations := 0
	for item: Dictionary in _pack:
		var id: String = item.get("template_id", item["id"])
		var count := int(item.get("quantity", 1))
		var name_text := _item_name(id)
		var tip := _equipment_comparison(id)
		entries.append({"id": id, "group": _pack_group(id), "name": name_text, "icon": _item_icon(id),
			"quantity": count, "tip": name_text if tip.is_empty() else name_text + "\n" + tip})
		if id == "lantern_oil":
			oils += count
		elif id == "ration":
			rations += count
	var inspected := _notebook_item_details(entries)
	var selected_name: String = inspected.get("name", "")
	var objective := (%Prompt as Label).text
	return {"entries": entries, "item": inspected, "slot": _selected_slot, "locked": _input_locked,
		"actor": RankedArena.short_name(selected_member_id()), "objective": tr(objective),
		"light": int(_last_view["light"]), "light_band": tr("ui.combat.light." + data["light_band"]),
		"band_id": data["light_band"], "oil": oils, "meal": data["hunger"]["rooms_until_meal"],
		"rations": data["hunger"]["rations_required"], "ration_stock": rations,
		"can_oil": "use_oil" in _actions, "can_retreat": "desperate_retreat" in _actions,
		"can_discard": "discard" in _actions and _selected_slot >= 0,
		"drop_hint": selected_name if _selected_slot >= 0 else tr("ui.notebook.pick_to_discard"),
		"chart_mode": _chart_mode, "chart": _chart_content(), "can_record": _can_record_chart(),
		"context": _has_room_actions()}


func _pack_group(id: String) -> String:
	match id:
		"ration", "canto1:hard_bread": return "food"
		"bandage", "canto1:clean_bandage": return "medicine"
		"lantern_oil": return "light"
		"tool", "key": return "tools"
	var definition: Dictionary = _item_catalog.get(id, {})
	var use: Dictionary = definition.get("use", {})
	if use.has("heal") or use.has("clears"):
		return "medicine"
	return "tools" if definition.get("slot", "") == "tool" else "loot"


func _notebook_item_details(entries: Array[Dictionary]) -> Dictionary:
	var selected := _selected_slot >= 0 and _selected_slot < entries.size()
	var id := str(entries[_selected_slot]["id"]) if selected else _equipment_item(_selected_equipment_slot)
	if id.is_empty():
		return {}
	var group := _pack_group(id)
	var count := 0
	for entry: Dictionary in entries:
		if entry["id"] == id:
			count += int(entry["quantity"])
	var definition: Dictionary = _item_catalog.get(id, {})
	var use: Dictionary = definition.get("use", {})
	var lore: Dictionary = definition.get("lore_variant", {})
	var description := str(lore["lore"]) if lore.get("flag") in _world_flags else str(definition.get("lore", ""))
	var effects := PackedStringArray()
	if definition.has("damage"):
		effects.append(tr("ui.inspect.damage") % [int(definition["damage"][0]), int(definition["damage"][1])])
	for stat: String in ITEM_STATS:
		if definition.has(stat):
			effects.append(tr(ITEM_STATS[stat]) % int(definition[stat]))
	for stat: String in ITEM_USE_STATS:
		if use.has(stat):
			effects.append(tr(ITEM_USE_STATS[stat]) % int(use[stat]))
	var removes := Array(use.get("clears", [])).duplicate()
	if id == "bandage":
		description = "ui.notebook.bandage"
		removes.append("bleed")
		var hp := ITEM_DETAILS.bandage_health()
		if hp > 0:
			effects.append(tr("ui.inspect.heal") % hp)
	elif id in ["ration", "lantern_oil", "key", "tool"]:
		description = "ui.notebook.item_" + id
	if not removes.is_empty():
		effects.append(tr("ui.inspect.clears") % ", ".join(PackedStringArray(removes.map(CombatHud.COMBAT_STYLE.status_name))))
	var field_item := selected and id in FIELD_ITEMS
	var can_field := selected and _field_use.visible
	var can_oil := selected and id == "lantern_oil" and "use_oil" in _actions
	var combat_only: bool = id == "bandage" or (use.get("in_combat", false) and id not in FIELD_ITEMS)
	var recipients := field_item and id not in FIELD_LIGHT
	var eligible: Array[String] = []
	if recipients:
		var choices := _field_use.get_popup()
		for index in choices.item_count:
			eligible.append(str(choices.get_item_metadata(index)["member_id"]))
	var detail := {"name": _item_name(id), "icon": _item_icon(id), "effects": effects,
		"description": tr(description) if not description.is_empty() else "",
		"summary": "%s  ·  %s" % [tr("ui.notebook." + group),
			tr("ui.notebook.in_pack") % count if selected else tr("ui.notebook.equipped")],
		"slot_note": tr("ui.notebook.slot") % (_selected_slot + 1) if selected else "",
		"recipients": recipients, "eligible": eligible, "can_use": can_field or can_oil}
	if id == "lantern_oil" or field_item and id in FIELD_LIGHT:
		detail["use_label"] = tr("ui.notebook.refuel")
		if selected and int(_last_view["light"]) >= 100:
			detail["use_hint"] = tr("ui.notebook.light_full")
	elif can_field:
		detail["use_label"] = tr(_field_use.text)
	elif field_item and id not in FIELD_PREPARATION:
		detail["use_hint"] = tr("ui.notebook.need_wounds")
		detail["use_label"] = tr("ui.forge.inhale" if id == FIELD_ITEMS[0] else "ui.notebook.use_item")
	elif combat_only:
		detail["use_hint"] = tr("ui.notebook.combat_only")
		detail["use_label"] = tr("ui.notebook.use_item")
	return detail


func _has_room_actions() -> bool:
	return not _peer_corpse.is_empty() or _actions.any(func(action: String) -> bool:
		return action in ["interact", "camp", "avoid", "extract", "recover_gear"])


func _notebook_command(action: String, value: Variant) -> void:
	if _input_locked:
		return
	match action:
		"select_item": _select_slot(int(value))
		"paper": _set_overlay("chart")
		"record": record_chart_room()
		"actor", "context": _open_notebook_menu(action)
		"use":
			if _selected_slot < 0 or _selected_slot >= _pack.size():
				return
			if _pack[_selected_slot]["id"] == "lantern_oil":
				request_action("use_oil")
			elif _field_use.visible:
				var choices := _field_use.get_popup()
				for index in choices.item_count:
					var choice: Dictionary = choices.get_item_metadata(index)
					if choice.get("member_id") == value:
						_use_field_item(index)
						return
				if choices.item_count == 1:
					_use_field_item(0)
				else:
					_open_notebook_menu("field")
		_:
			request_action(action)


func _open_notebook_menu(kind: String) -> void:
	_notebook_menu.clear()
	if kind == "actor":
		for member: Dictionary in _party:
			_add_notebook_option(RankedArena.short_name(member["id"]), {"actor": member["id"]})
	elif kind == "field":
		var popup := _field_use.get_popup()
		for index in popup.item_count:
			_add_notebook_option(popup.get_item_text(index), {"field": index})
	else:
		for action: String in ["interact", "avoid", "camp", "extract", "recover_gear"]:
			if action not in _actions or _buttons[action].disabled:
				continue
			var text := tr(_buttons[action].text)
			if _options.visible and action in ["camp", "recover_gear", "interact"]:
				for index in _options.item_count:
					_add_notebook_option("%s  ·  %s" % [text, _options.get_item_text(index)],
						{"action": action, "option": index})
			else:
				_add_notebook_option(text, {"action": action})
		for item: Dictionary in _peer_corpse:
			_add_notebook_option(_item_name(item["template_id"]), {"corpse": item["id"]})
	if _notebook_menu.item_count > 0:
		_notebook_menu.position = _notebook_pages.menu_position(kind)
		_notebook_menu.popup()


func _add_notebook_option(text: String, metadata: Dictionary) -> void:
	_notebook_menu.add_item(text)
	_notebook_menu.set_item_metadata(_notebook_menu.item_count - 1, metadata)


func _notebook_choice(id: int) -> void:
	if _input_locked:
		return
	var choice: Dictionary = _notebook_menu.get_item_metadata(_notebook_menu.get_item_index(id))
	if choice.has("actor"):
		_select_travel_actor(choice["actor"])
	elif choice.has("corpse"):
		action_requested.emit({"type": "loot_corpse", "item_id": choice["corpse"]})
	elif choice.has("field"):
		_use_field_item(int(choice["field"]))
	else:
		if choice.has("option"):
			_options.select(int(choice["option"]))
		request_action(choice["action"])


func _select_travel_actor(id: String) -> void:
	if not _input_locked and id != selected_member_id() and _party.any(func(member: Dictionary) -> bool:
		return member["id"] == id):
		_choose(_members, id)
		stress_subject_changed.emit()
		_show_notebook()


func _notebook_item(key: String) -> void:
	if not _input_locked:
		_select_equipment_slot(key)
		_set_detail_tab(1)


func _show_equipment() -> void:
	var previous_member := _selected_value(_equipment_member)
	_equipment_member.clear()
	for member: Dictionary in _party:
		if _compact or member.get("equipment") is Dictionary:
			_add_choice(_equipment_member, RankedArena.short_name(member["id"]), member["id"])
	_equipment.visible = _equipment_member.item_count > 0
	if not _equipment.visible:
		_selected_equipment_slot = ""
		return
	_choose(_equipment_member, previous_member)
	if previous_member != _selected_value(_equipment_member):
		_selected_equipment_slot = ""
	if not _item_catalog.has(_equipment_item(_selected_equipment_slot)):
		_selected_equipment_slot = ""
	_refresh_equipment_slots()


func _inspected_member() -> Dictionary:
	var member_id := _selected_value(_equipment_member)
	for member: Dictionary in _party:
		if member["id"] == member_id:
			return member
	return {}


func _current_equipment() -> Dictionary:
	return _inspected_member().get("equipment", {})


func _equipment_item(key: String) -> String:
	if key.is_empty():
		return ""
	var item: Variant = _current_equipment().get(key)
	return item["template_id"] if item is Dictionary and item.get("template_id") is String else ""


func _refresh_equipment_slots() -> void:
	var member := _inspected_member()
	if member.is_empty():
		return
	var portrait_id := RankedArena.character_id(member["id"])
	var hp := int(member["hp"])
	var stress := int(member["stress"])
	var tier := StressPresentation.tier_index(stress)
	var dossier: Dictionary = member.get("dossier", {})
	var stats: Dictionary = dossier.get("stats", {})
	_equipment_portrait.texture = CharacterArt.decision_portrait(portrait_id, 3 if hp == 0 else mini(tier, 2))
	(%MemberVitals as Label).text = tr("ui.explore.member_vitals") % [hp, int(member["max_hp"]), stress, tr(StressPresentation.TIERS[tier])]
	(%MemberStats as Label).text = ""
	if stats.has("level"):
		(%MemberStats as Label).text = "%s   %s %d–%d   %s %d\n%s %d   %s %d%%\n%s" % [
			tr("ui.combat.level_short") % int(stats["level"]), tr("ui.combat.damage_short"),
			int(stats["damage_min"]), int(stats["damage_max"]), tr("ui.combat.speed_short"), int(stats["speed"]),
			tr("ui.combat.dodge_short"), int(stats["dodge"]), tr("ui.combat.protection_short"), int(stats["protection"]),
			tr("ui.explore.member_attributes") % [int(stats["strength"]), int(stats["dexterity"]),
				int(stats["intelligence"]), int(stats["wisdom"])]]
	var statuses := PackedStringArray()
	if hp == 0:
		statuses.append(tr("ui.combat.last_breath"))
	for status: String in dossier.get("statuses", []):
		statuses.append(Localization.display(status) if status in StressPresentation.AFFLICTIONS + StressPresentation.CLARITIES
			else CombatHud.COMBAT_STYLE.status_name(status))
	(%MemberEffects as Label).text = tr("ui.explore.member_effects") % (", ".join(statuses) if not statuses.is_empty() else
		tr("ui.explore.no_effects") if dossier.has("statuses") else "—")
	for key: String in EQUIPMENT_SLOTS:
		var slot := _equipment_slots[key]
		var id := _equipment_item(key)
		var label := tr(EQUIPMENT_SLOTS[key])
		slot.text = _item_name(id) if not id.is_empty() else label
		slot.text_overrun_behavior = TextServer.OVERRUN_TRIM_ELLIPSIS
		slot.icon = _item_icon(id)
		slot.disabled = _input_locked or not _item_catalog.has(id)
		slot.tooltip_text = "%s\n%s" % [label, _item_name(id) if not id.is_empty() else tr("ui.explore.empty_slot")]
		slot.accessibility_name = slot.tooltip_text


func _select_equipment_member(_index: int) -> void:
	_selected_equipment_slot = ""
	_refresh_equipment_slots()
	_show_pack()


func _select_equipment_slot(key: String) -> void:
	if _input_locked or not _item_catalog.has(_equipment_item(key)):
		return
	_selected_slot = -1
	_selected_equipment_slot = key if key != _selected_equipment_slot else ""
	(%InspectScroll as ScrollContainer).scroll_vertical = 0
	_show_pack()


func present_events(events: Array) -> Error:
	var added: Array = []
	for event: Variant in events:
		if not event is Dictionary or not _valid_event(event):
			return ERR_INVALID_DATA
		if _chart_mode != "none" or event["type"] != "room_entered":
			added.append(event)
	_history.append_array(added)
	if _history.size() > 6:
		_history = _history.slice(_history.size() - 6)
	_show_recent()
	return OK


func selected_member_id() -> String:
	return _selected_value(_members)


func recent_events() -> PackedStringArray:
	return PackedStringArray(_history.map(_event_text))


func reset_expedition() -> void:
	_last_view = {}
	_overlay = ""
	_chart_mode = "sketch"
	_mine_in_reach = {}
	_detail_tab = DETAIL_TABS[0]
	_chart_rooms.clear()
	_chart_passages.clear()
	_chart_last_mark = ""
	_chart_previous = ""
	_chart_room = ""
	_notebook_pages.map_open = false
	_notebook_pages.cancel_retreat()
	_compact = false
	_actions.clear()
	_party.clear()
	_pack.clear()
	_fallen_gear.clear()
	_peer_corpse.clear()
	_loot_menu.hide()
	_feature = ""
	_station = {}
	_station_room = ""
	_ossuary_seals = -1
	_tidewarden_anchors = -1
	set_process(false)
	_selected_slot = -1
	_selected_equipment_slot = ""
	_world_flags = []
	_equipment.hide()
	_inspect.hide()
	_history.clear()
	_show_recent()


func set_input_locked(locked: bool) -> void:
	_input_locked = locked
	_loot_menu.disabled = locked
	_members.disabled = locked
	_options.disabled = locked
	_equipment_member.disabled = locked
	if _equipment.visible:
		_refresh_equipment_slots()
	for action: String in _buttons:
		_buttons[action].disabled = locked or (action == "discard" and _selected_slot < 0)
	_update_station(true)
	_update_walk_keys()
	if _overlay == "chart":
		_update_chart()
	for index in _slots.get_child_count():
		var slot := _slots.get_child(index) as Button
		slot.disabled = locked or index >= _pack.size()
	_show_notebook()


func request_action(action: String, initiative := "") -> Error:
	if _input_locked:
		return ERR_BUSY
	if action not in _actions or action not in ACTION_LABELS:
		return ERR_UNAVAILABLE
	var request := {"type": action}
	if action in ["interact", "approach", "avoid", "camp", "recover_gear"]:
		var member := _selected_value(_members)
		if member.is_empty():
			return ERR_UNCONFIGURED
		request["member_id"] = member
	if action == "approach" and not initiative.is_empty():
		request["initiative"] = initiative
	if action == "interact" and not _station.is_empty():
		if _buttons["interact"].disabled:
			return ERR_UNAVAILABLE
		request["supply_id"] = _station.get("input", "ossuary_operation")
	elif action == "interact" and _feature == "curio":
		var supply := _selected_value(_options)
		if not supply.is_empty():
			request["supply_id"] = supply
	if action == "camp":
		var skill := _selected_value(_options)
		if skill.is_empty():
			return ERR_UNCONFIGURED
		request["skill"] = skill
	if action == "recover_gear":
		var gear := _selected_value(_options)
		if gear.is_empty():
			return ERR_UNCONFIGURED
		request["item_id"] = gear
	if action == "discard":
		if _selected_slot < 0 or _selected_slot >= _pack.size():
			return ERR_UNCONFIGURED
		request["slot"] = _selected_slot
	action_requested.emit(request)
	return OK


func _show_pack() -> void:
	var total := tr("ui.explore.pack") % [_pack.size(), PROJECTION.PACK_CAPACITY]
	(%PackSummary as Label).text = total
	(%PackTotal as Label).text = total
	for index in range(PROJECTION.PACK_CAPACITY):
		var button := _slots.get_child(index) as Button
		var empty := index >= _pack.size()
		button.disabled = _input_locked or empty
		if index == _selected_slot:   # selection is a gold frame (spec §4.4 token), not a toggle (#299)
			button.add_theme_stylebox_override("normal", _selected_style())
		else:
			button.remove_theme_stylebox_override("normal")
		button.icon = null if empty else _item_icon(_pack[index].get("template_id", _pack[index]["id"]))
		button.add_theme_constant_override("icon_max_width", 16)  # keep pack slots their current size
		if empty:
			button.text = "–"
			button.tooltip_text = "ui.explore.empty_slot"
			continue
		var item: Dictionary = _pack[index]
		var item_name := _item_name(item.get("template_id", item["id"]))
		button.text = "" if button.icon != null else item_name.left(3)
		if item["kind"] == "mineral":
			button.text = str(int(item["quantity"]))
			button.tooltip_text = tr("ui.explore.mine_deposit") % [item_name, int(item["quantity"])]
		else:
			button.tooltip_text = "%s\n%s" % [item_name, _display(item["kind"])]
			var comparison := _equipment_comparison(item.get("template_id", item["id"]))
			if not comparison.is_empty():
				button.tooltip_text += "\n" + comparison
		button.add_theme_color_override("font_color", ITEM_COLORS[item["kind"]])
	var selected := %Selected as Label
	var selected_id := _equipment_item(_selected_equipment_slot)
	if _selected_slot >= 0:
		var item: Dictionary = _pack[_selected_slot]
		selected_id = item.get("template_id", item["id"])
	selected.text = tr("ui.explore.select_item") if selected_id.is_empty() else _item_name(selected_id)
	selected.tooltip_text = selected.text
	_rarity.texture = null if _selected_slot < 0 else UiArt.rarity(selected_id)
	if _rarity.texture != null:
		selected.text = "   " + selected.text
	_show_item_inspect(selected_id)
	selected.visible = not _inspect.visible
	(%Supplies as PanelContainer).visible = details_open() and not _compact and not _inspect.visible
	(%PackSummary as Label).visible = _inspect.visible
	_buttons["discard"].disabled = _input_locked or _selected_slot < 0
	var popup := _field_use.get_popup()
	popup.clear()
	var can_use := _selected_slot >= 0 and "use_field_item" in _actions and selected_id in FIELD_ITEMS
	_field_use.visible = can_use
	_field_use.disabled = _input_locked
	if can_use:
		_field_use.text = "ui.forge.inhale" if selected_id == FIELD_ITEMS[0] else "ui.forge.use_item"
		for member: Dictionary in _party:
			if member.get("dead", false):
				continue
			if selected_id in FIELD_LIGHT:
				if int(_last_view["light"]) >= 100:
					break
			elif selected_id not in FIELD_PREPARATION and int(member["hp"]) >= int(member["max_hp"]):
				continue
			popup.add_item(_display(member["id"]))
			popup.set_item_metadata(popup.item_count - 1, {"type": "use_field_item", "member_id": member["id"],
				"item_id": selected_id})
			if selected_id in FIELD_LIGHT:
				break
		_field_use.visible = popup.item_count > 0
	elif _selected_slot >= 0 and "patch_in_camp" in _actions:
		_field_use.text = "ui.forge.patch"
		for gear: Dictionary in _forge_gear:
			var wear: Dictionary = gear["wear"]
			if selected_id == "canto1:forge_" + str(wear["kit"]).to_lower() and gear["camp_available"] \
				and not wear["broken"] and int(wear["patches"]) > 0 and int(wear["durability"]) < int(wear["maximum"]):
				popup.add_item("%s  %s  %d/%d" % [_display(gear["member_id"]), wear["recipe"],
					int(wear["durability"]), int(wear["maximum"])])
				popup.set_item_metadata(popup.item_count - 1, {"type": "patch_in_camp", "gear_id": gear["id"]})
		_field_use.visible = popup.item_count > 0
	_show_notebook()


func _use_field_item(index: int) -> void:
	if _input_locked or _selected_slot < 0 or _selected_slot >= _pack.size():
		return
	var popup := _field_use.get_popup()
	action_requested.emit(popup.get_item_metadata(index))


func _item_name(id: String) -> String:
	var item: Dictionary = _item_catalog.get(id, {})
	return _display(id) if item.is_empty() else tr(item["name"])


func _item_icon(id: String) -> Texture2D:
	var item: Dictionary = _item_catalog.get(id, {})
	return PlaceholderArt.item_icon(item.get("id", id))


func _equipment_comparison(id: String) -> String:
	var proposed: Dictionary = _item_catalog.get(id, {})
	var member := _inspected_member()
	var slot: String = proposed.get("slot", "")
	if member.is_empty() or slot not in ["weapon", "armour", "trinket"]:
		return ""
	var allowed: Array = proposed.get("classes", [])
	var role := RankedArena.short_name(member["id"]).to_lower().replace("-", "_")
	if not allowed.is_empty() and "canto1:" + role not in allowed:
		return ""
	var equipped: Dictionary = _item_catalog.get(_equipment_item("trinket_1" if slot == "trinket" else slot), {})
	var lines := PackedStringArray()
	if proposed.has("damage") and equipped.has("damage"):
		lines.append("%s  %d–%d → %d–%d" % [tr("ui.explore.notebook_damage"), int(equipped["damage"][0]),
			int(equipped["damage"][1]), int(proposed["damage"][0]), int(proposed["damage"][1])])
	for stat: String in ["protection", "dodge", "speed"]:
		if equipped.has(stat) or proposed.has(stat):
			lines.append("%s  %d → %d" % [tr("ui.explore.notebook_" + stat),
				int(equipped.get(stat, 0)), int(proposed.get(stat, 0))])
	if lines.is_empty():
		return ""
	return RankedArena.short_name(member["id"]) + "\n" + "\n".join(lines)


func _show_item_inspect(id: String) -> void:
	var item: Dictionary = _item_catalog.get(id, {})
	if item.is_empty():
		_inspect.hide()
		return
	var rarity: Array = RARITY_STYLE[item["rarity"]]
	var title := %ItemName as Label
	title.text = "%s %s" % [rarity[0], tr(item["name"])]
	title.add_theme_color_override("font_color", rarity[1])
	(%ItemIcon as TextureRect).texture = _item_icon(id)
	var lore_variant: Dictionary = item.get("lore_variant", {})
	var lore: String = lore_variant["lore"] if lore_variant.get("flag") in _world_flags else item["lore"]
	(%ItemLore as Label).text = tr(lore)
	var stats := PackedStringArray()
	if item.has("damage"):
		stats.append(tr("ui.inspect.damage") % [int(item["damage"][0]), int(item["damage"][1])])
	for stat: String in ITEM_STATS:
		if item.has(stat):
			stats.append(tr(ITEM_STATS[stat]) % int(item[stat]))
	var usage: Dictionary = item.get("use", {})
	for stat: String in ITEM_USE_STATS:
		if usage.has(stat):
			stats.append(tr(ITEM_USE_STATS[stat]) % int(usage[stat]))
	if usage.has("clears"):
		var statuses := PackedStringArray(usage["clears"].map(Localization.display))
		if not statuses.is_empty():
			stats.append(tr("ui.inspect.clears") % ", ".join(statuses))
	var stat_label := %ItemStats as Label
	stat_label.text = "\n".join(stats)
	stat_label.visible = not stats.is_empty()
	_inspect.show()


func close_item_inspect() -> bool:
	var notebook_item := _compact and _overlay == "details" and _detail_tab == "pack" \
		and (_selected_slot >= 0 or not _selected_equipment_slot.is_empty())
	if not notebook_item and not _inspect.is_visible_in_tree():
		return false
	var slot := _selected_slot
	var equipment_slot := _selected_equipment_slot
	_selected_slot = -1
	_selected_equipment_slot = ""
	_show_pack()
	if not _input_locked and not notebook_item:
		if slot >= 0:
			(_slots.get_child(slot) as Button).grab_focus()
		elif not equipment_slot.is_empty():
			_equipment_slots[equipment_slot].grab_focus()
	return true


func _show_peer_corpse() -> void:
	var popup := _loot_menu.get_popup()
	popup.clear()
	for item: Dictionary in _peer_corpse:
		popup.add_item(_display(item["template_id"]))
		popup.set_item_metadata(popup.item_count - 1, item["id"])
	_loot_menu.visible = popup.item_count > 0


func _loot_partner_item(id: int) -> void:
	var popup := _loot_menu.get_popup()
	var index := popup.get_item_index(id)
	if not _input_locked and index >= 0:
		action_requested.emit({"type": "loot_corpse", "item_id": popup.get_item_metadata(index)})


func _selected_style() -> StyleBox:
	var box := (get_theme_stylebox("normal", "Button") as StyleBox).duplicate()
	if box is StyleBoxFlat:
		(box as StyleBoxFlat).border_color = Color("#B8862B")
		(box as StyleBoxFlat).set_border_width_all(2)
	return box


func _select_slot(index: int) -> void:
	if index < 0 or index >= _pack.size():
		return
	_selected_equipment_slot = ""
	_selected_slot = index if _selected_slot != index else -1
	(%InspectScroll as ScrollContainer).scroll_vertical = 0
	_show_pack()


func _show_choices(member: String, option: String) -> void:
	for action: String in _buttons:
		# #257: the party approaches by walking into the foe in the room, so there is no Approach button.
		_buttons[action].visible = action in _actions and action != "approach"
	_members.visible = _compact or "interact" in _actions or "approach" in _actions or "avoid" in _actions or "camp" in _actions or "recover_gear" in _actions
	_members.clear()
	for value: Dictionary in _party:
		_add_choice(_members, _display(value["id"]), value["id"])
		_members.get_popup().set_item_tooltip(_members.item_count - 1,
			tr("ui.explore.member_tip") % [int(value["hp"]), int(value["max_hp"]), int(value["stress"])])
	_choose(_members, member)
	_options.clear()
	_options.visible = false
	if _feature == "curio" and "interact" in _actions:
		_options.visible = true
		_options.tooltip_text = "ui.explore.supply_tip"
		_add_choice(_options, tr("ui.explore.no_supply"), "")
		var seen := {}
		for item: Dictionary in _pack:
			if item["kind"] == "supply" and not seen.has(item["id"]):
				_add_choice(_options, _display(item["id"]), item["id"])
				seen[item["id"]] = true
	elif "camp" in _actions:
		_options.visible = true
		_options.tooltip_text = "ui.explore.camp_tip"
		_add_choice(_options, _display("tend"), "tend")
		_add_choice(_options, _display("comfort"), "comfort")
	elif not _fallen_gear.is_empty():
		_options.visible = true
		_options.tooltip_text = "ui.explore.fallen_gear_tip"
		for gear: Dictionary in _fallen_gear:
			_add_choice(_options, _display(gear["template_id"]), gear["id"])
	_choose(_options, option)


func _show_recent() -> void:
	_recent.text = _event_text(_history[-1]) if not _history.is_empty() else ""
	_recent.tooltip_text = "\n".join(recent_events())
	_recent.visible = not _history.is_empty()


static func _add_choice(control: OptionButton, label: String, value: String) -> void:
	control.add_item(label)
	control.set_item_metadata(control.item_count - 1, value)


static func _choose(control: OptionButton, value: String) -> void:
	for index in range(control.item_count):
		if control.get_item_metadata(index) == value:
			control.select(index)
			return
	if control.item_count > 0:
		control.select(0)


static func _selected_value(control: OptionButton) -> String:
	return control.get_item_metadata(control.selected) if control.selected >= 0 else ""


static func _display(value: String) -> String:
	return Localization.display(value)


static func _valid_event(event: Dictionary) -> bool:
	var type: Variant = event.get("type")
	if not type is String or not EVENT_TYPES.has(type):
		return false
	var shape: Dictionary = EVENT_TYPES[type]
	for field: String in shape:
		if not _valid_field(event.get(field), shape[field]):
			return false
	return type != "meal" or event["eaten"] <= event["required"]


static func _valid_field(value: Variant, shape: String) -> bool:
	match shape:
		"id": return PROJECTION.is_id(value)
		"bool": return value is bool
		"integer": return PROJECTION.is_integer(value, -2147483648, 2147483647)
		"nonnegative": return PROJECTION.is_integer(value, 0, 2147483647)
		"light": return PROJECTION.is_integer(value, 0, 100)
		"ration": return PROJECTION.is_integer(value, 0, 2)
		"slots": return PROJECTION.is_integer(value, 0, PROJECTION.PACK_CAPACITY)
		"capacity": return PROJECTION.is_integer(value, PROJECTION.PACK_CAPACITY, PROJECTION.PACK_CAPACITY)
		"band": return value in PROJECTION.BANDS
		"battle_outcome": return value in ["victory", "retreat", "wipe"]
		"camp_skill": return value in ["tend", "comfort"]
		"ending": return value in ["full_extraction", "partial_extraction", "desperate_retreat", "party_wipe"]
		"reward": return value in ["full", "partial", "none"]
	return false


static func _event_text(event: Dictionary) -> String:
	match event["type"]:
		"gear_recovered": return TranslationServer.translate("ui.event.gear_recovered") % [_display(event["member_id"]), _display(event["item_id"])]
		"room_entered": return TranslationServer.translate("ui.event.room_entered") % _display(event["room_id"])
		"light_changed": return TranslationServer.translate("ui.event.light_changed") % [int(event["light"]), _display(event["band"])]
		"stress_changed": return TranslationServer.translate("ui.event.stress_changed") % [_display(event["member_id"]), int(event["stress"]), _display(event["source"])]
		"meal": return TranslationServer.translate("ui.event.meal") % [int(event["eaten"]), int(event["required"])]
		"hp_changed": return TranslationServer.translate("ui.event.hp_changed") % [_display(event["unit_id"]), int(event["hp"])]
		"last_breath": return TranslationServer.translate("ui.event.last_breath") % _display(event["unit_id"])
		"last_breath_ended": return TranslationServer.translate("ui.event.last_breath_ended") % _display(event["unit_id"])
		"deathblow": return TranslationServer.translate("ui.event.deathblow_survived" if event["survived"] else "ui.event.deathblow_suffered") % _display(event["member_id"])
		"unit_died": return TranslationServer.translate("ui.event.unit_died") % _display(event["unit_id"])
		"fear_spoken": return "%s: \"%s\"" % [_display(event["member_id"]), TranslationServer.translate(FEAR_LINES.get(event["line_id"], "..."))]
		"hidden_exit_found": return TranslationServer.translate("ui.event.hidden_exit")
		"pack_changed": return TranslationServer.translate("ui.event.pack_changed") % [int(event["used_slots"]), int(event["capacity"])]
		"curio_resolved": return TranslationServer.translate("ui.event.curio_success" if event["success"] else "ui.event.curio_failure")
		"trap_resolved": return TranslationServer.translate("ui.event.trap_disarmed") if event["success"] else TranslationServer.translate("ui.event.trap_struck") % _display(event["member_id"])
		"encounter_avoided": return TranslationServer.translate("ui.event.encounter_avoided") % _display(event["encounter_id"])
		"battle_started": return TranslationServer.translate("ui.event.battle_started") % _display(event["encounter_id"])
		"encounter_resolved": return TranslationServer.translate("ui.event.encounter_resolved") % _display(event["outcome"])
		"camped": return TranslationServer.translate("ui.event.camped") % [_display(event["member_id"]), _display(event["skill"])]
		"night_event", "authored_event": return "%s." % _display(event["event_id"])
		"objective_completed": return TranslationServer.translate("ui.event.objective_completed")
		"expedition_ended": return TranslationServer.translate("ui.event.expedition_ended") % [_display(event["ending"]), _display(event["reward"])]
	return ""
