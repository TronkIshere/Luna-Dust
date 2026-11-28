class_name ExplorationHud
extends Control

signal stress_subject_changed
## Draws the expedition projection and emits intent. This HUD never changes authoritative state.

signal action_requested(action: Dictionary)

const PROJECTION := preload("res://src/exploration/exploration_projection.gd")
const MAP_VIEW := preload("res://src/ui/exploration_minimap.gd")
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
	"supply": Color("#a3c2be"), "found_loot": Color("#edc482"), "recovered_gear": Color("#c7addd"),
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
@onready var _party_status: HBoxContainer = %PartyStatus
@onready var _equipment: PanelContainer = %Equipment
@onready var _equipment_member: OptionButton = %EquipmentMember
@onready var _equipment_portrait: TextureRect = %EquipmentPortrait

var _actions: Array = []
var _party: Array = []
var _pack: Array = []
var _fallen_gear: Array = []
var _peer_corpse: Array = []
var _loot_menu := MenuButton.new()
var _feature := ""
var _selected_slot := -1
var _selected_equipment_slot := ""
var _equipment_slots: Dictionary[String, Button] = {}
var _world_flags: Array = []
var _input_locked := false
var _history: Array = []  # recent events, formatted when shown so they follow the language
var _last_view: Dictionary = {}
var _buttons: Dictionary[String, Button] = {}
var _item_catalog: Dictionary = {}


func _ready() -> void:
	GameSettings.bus.changed.connect(_on_setting)
	(%Prompt as Label).visible = GameSettings.value("hints")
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
	_equipment_member.item_selected.connect(_select_equipment_member)
	for key: String in EQUIPMENT_SLOTS:
		var slot := Button.new()
		slot.size_flags_horizontal = Control.SIZE_EXPAND_FILL
		slot.add_theme_constant_override("icon_max_width", 16)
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
	_loot_menu.text = "ui.recovery.loot_partner"
	_loot_menu.name = "LootCorpse"
	_loot_menu.hide()
	_loot_menu.get_popup().id_pressed.connect(_loot_partner_item)
	(%Actions as GridContainer).add_child(_loot_menu)


func _on_setting(key: String, value: Variant) -> void:
	if key == "hints":
		(%Prompt as Label).visible = value


## Formatted text follows a language switch (#287): the last view is presented again.
func _notification(what: int) -> void:
	if what == NOTIFICATION_TRANSLATION_CHANGED and is_node_ready() and not _last_view.is_empty():
		present(_last_view)


func present(view: Dictionary) -> Error:
	if view.get("type") != "exploration" or not view.get("room_id") is String:
		return ERR_INVALID_DATA
	_last_view = view
	if not view.has("expedition"):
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
	var previous_member := _selected_value(_members)
	var previous_option := _selected_value(_options)
	var same_pack: bool = _pack == data["pack"]
	var same_feature: bool = _feature == data["feature"]
	_actions = data["actions"].duplicate()
	_party = data["party"].duplicate(true)
	_pack = data["pack"].duplicate(true)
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
	(%Light as Label).text = tr("ui.explore.light") % [_display(data["light_band"]), int(view["light"])]
	var hunger: Dictionary = data["hunger"]
	var meals := int(hunger["rooms_until_meal"])
	var required := int(hunger["rations_required"])
	(%Meal as Label).text = (tr("ui.explore.meal_one") if meals == 1 else tr("ui.explore.meal_many")) % meals + "  ·  " \
		+ (tr("ui.explore.rations_one") if required == 1 else tr("ui.explore.rations_many")) % required
	(%Prompt as Label).text = PROMPTS[_feature] if _fallen_gear.is_empty() else "ui.explore.prompt_fallen_gear"
	_minimap.present(data["map"], view["room_id"])
	_show_recent()
	_show_party_status()
	_show_equipment()
	_show_pack()
	_show_choices(previous_member, previous_option if same_feature else "")
	_show_peer_corpse()
	return OK


func _show_party_status() -> void:
	for card: Control in _party_status.get_children():
		_party_status.remove_child(card)
		card.queue_free()
	for member: Dictionary in _party:
		var card := VBoxContainer.new()
		card.custom_minimum_size.x = 44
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
		values.tooltip_text = name_text + " · " + tr("ui.explore.member_tip") % [hp, max_hp, stress]
		values.accessibility_name = values.tooltip_text
		card.add_child(values)
		_party_status.add_child(card)


func _show_equipment() -> void:
	var previous_member := _selected_value(_equipment_member)
	_equipment_member.clear()
	for member: Dictionary in _party:
		if member.get("equipment") is Dictionary:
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


func _current_equipment() -> Dictionary:
	var member_id := _selected_value(_equipment_member)
	for member: Dictionary in _party:
		if member["id"] == member_id and member.get("equipment") is Dictionary:
			return member["equipment"]
	return {}


func _equipment_item(key: String) -> String:
	if key.is_empty():
		return ""
	var item: Variant = _current_equipment().get(key)
	return item["template_id"] if item is Dictionary and item.get("template_id") is String else ""


func _refresh_equipment_slots() -> void:
	var member := RankedArena.character_id(_selected_value(_equipment_member))
	_equipment_portrait.texture = CharacterArt.decision_portrait(member, 0)
	for key: String in EQUIPMENT_SLOTS:
		var slot := _equipment_slots[key]
		var id := _equipment_item(key)
		var label := tr(EQUIPMENT_SLOTS[key])
		slot.text = label
		slot.icon = _item_icon(id)
		slot.disabled = _input_locked or not _item_catalog.has(id)
		slot.tooltip_text = "%s · %s" % [label, _item_name(id) if not id.is_empty() else tr("ui.explore.empty_slot")]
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
	_actions.clear()
	_party.clear()
	_pack.clear()
	_fallen_gear.clear()
	_peer_corpse.clear()
	_loot_menu.hide()
	_feature = ""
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
		button.tooltip_text = "%s  ·  %s" % [item_name, _display(item["kind"])]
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
	(%Supplies as PanelContainer).visible = not _inspect.visible
	(%PackSummary as Label).visible = _inspect.visible
	_buttons["discard"].disabled = _input_locked or _selected_slot < 0


func _item_name(id: String) -> String:
	var item: Dictionary = _item_catalog.get(id, {})
	return _display(id) if item.is_empty() else tr(item["name"])


func _item_icon(id: String) -> Texture2D:
	var item: Dictionary = _item_catalog.get(id, {})
	return PlaceholderArt.item_icon(item.get("id", id))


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
	if not _inspect.is_visible_in_tree():
		return false
	var slot := _selected_slot
	var equipment_slot := _selected_equipment_slot
	_selected_slot = -1
	_selected_equipment_slot = ""
	_show_pack()
	if not _input_locked:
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
	_members.visible = "interact" in _actions or "approach" in _actions or "avoid" in _actions or "camp" in _actions or "recover_gear" in _actions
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
