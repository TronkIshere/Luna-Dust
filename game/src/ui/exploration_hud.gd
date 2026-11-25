class_name ExplorationHud
extends Control

signal stress_subject_changed
## Draws the expedition projection and emits intent. This HUD never changes authoritative state.

signal action_requested(action: Dictionary)

const PROJECTION := preload("res://src/exploration/exploration_projection.gd")
const MAP_VIEW := preload("res://src/ui/exploration_minimap.gd")
const ACTION_LABELS := {
	"interact": "Interact", "approach": "Approach", "avoid": "Avoid", "camp": "Camp",
	"discard": "Discard", "use_oil": "Use oil", "extract": "Extract", "desperate_retreat": "Retreat",
	"recover_gear": "Recover",
}
const PROMPTS := {
	"none": "Walk or run to a doorway.", "curio": "Choose a member to search the curio. A suitable supply guarantees success.",
	"trap": "Choose a member to handle the trap.", "encounter": "Walk up and press Space to strike first. If the foe catches you, it strikes first. Avoid tries to sneak past.",
	"treasure": "Claim the treasure if you have space in the pack.", "camp": "Spend a ration to rest and use a camp skill.",
	"authored_event": "Choose a member to investigate.", "objective": "Interact to complete the objective.",
}
const ITEM_COLORS := {
	"supply": Color("#a3c2be"), "found_loot": Color("#edc482"), "recovered_gear": Color("#c7addd"),
}
# Placeholder fear barks for a member sent on a tier they fear (#235). The writing team owns the final voice.
const FEAR_LINES := {
	"fear_1": "This is beyond me. I'll go, but I won't like it.",
	"fear_2": "My hands won't stop shaking.",
	"fear_3": "If I don't come back, remember my name.",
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
@onready var _members: OptionButton = %Member
@onready var _options: OptionButton = %Option
@onready var _recent: Label = %Recent

var _actions: Array = []
var _party: Array = []
var _pack: Array = []
var _fallen_gear: Array = []
var _feature := ""
var _selected_slot := -1
var _input_locked := false
var _history := PackedStringArray()
var _buttons: Dictionary[String, Button] = {}


func _ready() -> void:
	_members.item_selected.connect(stress_subject_changed.emit.unbind(1))
	for index in range(PROJECTION.PACK_CAPACITY):
		var button := Button.new()
		button.custom_minimum_size = Vector2(36, 24)
		button.add_theme_font_size_override("font_size", 12)
		button.alignment = HORIZONTAL_ALIGNMENT_CENTER
		button.toggle_mode = true
		button.pressed.connect(_select_slot.bind(index))
		_slots.add_child(button)
	for action: String in ACTION_LABELS:
		var button := Button.new()
		button.name = action.capitalize().replace(" ", "")
		button.text = ACTION_LABELS[action]
		button.add_theme_font_size_override("font_size", 12)
		button.pressed.connect(request_action.bind(action))
		(%Actions as GridContainer).add_child(button)
		_buttons[action] = button
	_buttons["desperate_retreat"].tooltip_text = "Leave the expedition immediately. Found loot is lost and survivors gain stress."
	_buttons["discard"].tooltip_text = "Discard the selected pack item."


func present(view: Dictionary) -> Error:
	if view.get("type") != "exploration" or not view.get("room_id") is String:
		return ERR_INVALID_DATA
	if not view.has("expedition"):
		(%Room as Label).text = view["room_id"]
		(%Legacy as PanelContainer).show()
		(%Expedition as Control).hide()
		_actions.clear()
		_history.clear()
		_show_recent()
		return OK
	if not PROJECTION.valid(view):
		return ERR_INVALID_DATA
	var data: Dictionary = view["expedition"]
	var previous_member := _selected_value(_members)
	var previous_option := _selected_value(_options)
	var same_pack: bool = _pack == data["pack"]
	var same_feature: bool = _feature == data["feature"]
	_actions = data["actions"].duplicate()
	_party = data["party"].duplicate(true)
	_pack = data["pack"].duplicate(true)
	_fallen_gear = data.get("fallen_gear", []).duplicate(true)
	_feature = data["feature"]
	if not same_pack:
		_selected_slot = -1
	(%Legacy as PanelContainer).hide()
	(%Expedition as Control).show()
	var chamber := %Chamber as Label
	chamber.text = _display(data["room_template"])
	chamber.tooltip_text = chamber.text
	(%Light as Label).text = "%s  ·  Light %d / 100" % [_display(data["light_band"]), int(view["light"])]
	var hunger: Dictionary = data["hunger"]
	var meals := int(hunger["rooms_until_meal"])
	var required := int(hunger["rations_required"])
	(%Meal as Label).text = "Meal in %d room%s  ·  %d ration%s" % [meals, "" if meals == 1 else "s", required, "" if required == 1 else "s"]
	(%Prompt as Label).text = PROMPTS[_feature] if _fallen_gear.is_empty() else "Recover Fallen gear using one pack slot and gaining stress."
	_minimap.present(data["map"], view["room_id"])
	_show_recent()
	_show_pack()
	_show_choices(previous_member, previous_option if same_feature else "")
	return OK


func present_events(events: Array) -> Error:
	var added := PackedStringArray()
	for event: Variant in events:
		if not event is Dictionary or not _valid_event(event):
			return ERR_INVALID_DATA
		added.append(_event_text(event))
	_history.append_array(added)
	if _history.size() > 6:
		_history = _history.slice(_history.size() - 6)
	_show_recent()
	return OK


func selected_member_id() -> String:
	return _selected_value(_members)


func recent_events() -> PackedStringArray:
	return _history.duplicate()


func reset_expedition() -> void:
	_actions.clear()
	_party.clear()
	_pack.clear()
	_fallen_gear.clear()
	_feature = ""
	_selected_slot = -1
	_history.clear()
	_show_recent()


func set_input_locked(locked: bool) -> void:
	_input_locked = locked
	_members.disabled = locked
	_options.disabled = locked
	for action: String in _buttons:
		_buttons[action].disabled = locked or (action == "discard" and _selected_slot < 0)
	for index in _slots.get_child_count():
		var slot := _slots.get_child(index) as Button
		slot.disabled = locked or index >= _pack.size()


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
	if action == "interact" and _feature == "curio":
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
	(%PackSummary as Label).text = "Pack  %d / %d" % [_pack.size(), PROJECTION.PACK_CAPACITY]
	for index in range(PROJECTION.PACK_CAPACITY):
		var button := _slots.get_child(index) as Button
		var empty := index >= _pack.size()
		button.disabled = _input_locked or empty
		button.set_pressed_no_signal(index == _selected_slot)
		if empty:
			button.text = "–"
			button.tooltip_text = "Empty slot"
			continue
		var item: Dictionary = _pack[index]
		var item_name := _display(item["id"])
		button.text = item_name.left(3)
		button.tooltip_text = "%s  ·  %s" % [item_name, _display(item["kind"])]
		button.add_theme_color_override("font_color", ITEM_COLORS[item["kind"]])
	var selected := %Selected as Label
	selected.text = "Select an item" if _selected_slot < 0 else _display(_pack[_selected_slot]["id"])
	selected.tooltip_text = selected.text
	_buttons["discard"].disabled = _input_locked or _selected_slot < 0


func _select_slot(index: int) -> void:
	if index < 0 or index >= _pack.size():
		return
	_selected_slot = index if _selected_slot != index else -1
	_show_pack()


func _show_choices(member: String, option: String) -> void:
	for action: String in _buttons:
		# #257: the party approaches by walking into the foe in the room, so there is no Approach button.
		_buttons[action].visible = action in _actions and action != "approach"
	_members.visible = "interact" in _actions or "approach" in _actions or "avoid" in _actions or "camp" in _actions or "recover_gear" in _actions
	_members.clear()
	for value: Dictionary in _party:
		_add_choice(_members, _display(value["id"]), value["id"])
		_members.get_popup().set_item_tooltip(_members.item_count - 1,
			"HP %d/%d · Stress %d" % [int(value["hp"]), int(value["max_hp"]), int(value["stress"])])
	_choose(_members, member)
	_options.clear()
	_options.visible = false
	if _feature == "curio" and "interact" in _actions:
		_options.visible = true
		_options.tooltip_text = "Choose a supply or attempt the curio check directly."
		_add_choice(_options, "No supply", "")
		var seen := {}
		for item: Dictionary in _pack:
			if item["kind"] == "supply" and not seen.has(item["id"]):
				_add_choice(_options, _display(item["id"]), item["id"])
				seen[item["id"]] = true
	elif "camp" in _actions:
		_options.visible = true
		_options.tooltip_text = "Tend adds healing. Comfort reduces more stress."
		_add_choice(_options, "Tend", "tend")
		_add_choice(_options, "Comfort", "comfort")
	elif not _fallen_gear.is_empty():
		_options.visible = true
		_options.tooltip_text = "Choose the Fallen gear to take back."
		for gear: Dictionary in _fallen_gear:
			_add_choice(_options, _display(gear["template_id"]), gear["id"])
	_choose(_options, option)


func _show_recent() -> void:
	_recent.text = _history[-1] if not _history.is_empty() else ""
	_recent.tooltip_text = "\n".join(_history)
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
	return value.replace("_", " ").replace("-", " ").capitalize()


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
		"gear_recovered": return "%s recovers %s." % [_display(event["member_id"]), _display(event["item_id"])]
		"room_entered": return "Entered %s." % _display(event["room_id"])
		"light_changed": return "Lantern light %d / 100 · %s." % [int(event["light"]), _display(event["band"])]
		"stress_changed": return "%s · Stress %d (%s)." % [_display(event["member_id"]), int(event["stress"]), _display(event["source"])]
		"meal": return "Meal · %d of %d rations eaten." % [int(event["eaten"]), int(event["required"])]
		"hp_changed": return "%s · %d HP." % [_display(event["unit_id"]), int(event["hp"])]
		"last_breath": return "%s is at Last Breath." % _display(event["unit_id"])
		"last_breath_ended": return "%s pulled back from Last Breath." % _display(event["unit_id"])
		"deathblow": return "%s %s a deathblow." % [_display(event["member_id"]), "survived" if event["survived"] else "suffered"]
		"unit_died": return "%s died." % _display(event["unit_id"])
		"fear_spoken": return "%s: \"%s\"" % [_display(event["member_id"]), FEAR_LINES.get(event["line_id"], "...")]
		"hidden_exit_found": return "Discovered a hidden exit."
		"pack_changed": return "Pack · %d / %d slots used." % [int(event["used_slots"]), int(event["capacity"])]
		"curio_resolved": return "Searched the curio %s." % ("successfully" if event["success"] else "without success")
		"trap_resolved": return "Trap disarmed." if event["success"] else "The trap struck %s." % _display(event["member_id"])
		"encounter_avoided": return "Slipped past %s." % _display(event["encounter_id"])
		"battle_started": return "Encountered %s." % _display(event["encounter_id"])
		"encounter_resolved": return "Encounter ended · %s." % _display(event["outcome"])
		"camped": return "%s used %s at camp." % [_display(event["member_id"]), _display(event["skill"])]
		"night_event", "authored_event": return "%s." % _display(event["event_id"])
		"objective_completed": return "Objective complete. Reach extraction."
		"expedition_ended": return "%s · %s reward." % [_display(event["ending"]), _display(event["reward"])]
	return ""
