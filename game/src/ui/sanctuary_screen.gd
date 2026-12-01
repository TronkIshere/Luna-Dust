class_name SanctuaryScreen
extends PanelContainer
## Presents a local hub projection. The session owns acceptance and outcomes.

signal hub_action_requested(action: Dictionary)
signal embark_requested(action: Dictionary)

const PARTY_RANKS := 4
const TAB_TITLES := {
	"Sanctuary": "ui.sanctuary.tab.sanctuary",
	"Prep": "ui.sanctuary.tab.prep",
	"Settlement": "ui.sanctuary.tab.settlement",
	"Memorial": "ui.sanctuary.tab.memorial",
}
const STATUS := {
	"recruits": {"id": TYPE_STRING, "label": TYPE_STRING},
	"recovery": {"id": TYPE_STRING, "label": TYPE_STRING},
	"shop": {"id": TYPE_STRING, "label": TYPE_STRING},
	"roster": {"id": TYPE_STRING, "label": TYPE_STRING},
	"supplies": {"id": TYPE_STRING, "label": TYPE_STRING, "available": TYPE_INT},
}
const TIER := {"id": TYPE_STRING, "label": TYPE_STRING}
const MEMORIAL := {"character": TYPE_STRING, "cause": TYPE_STRING, "place": TYPE_STRING}
const LOOT := {"id": TYPE_STRING, "quantity": TYPE_INT}
const TEXT_SIZES := {"LedgerHeading": 14, "LedgerStrong": 12, "LedgerMuted": 11,
	"LedgerCaption": 11, "LedgerSegment": 11, "LedgerWarning": 12,
	"LedgerInkHeading": 14, "LedgerInkCaption": 11, "LedgerInkWarning": 12, "LedgerInkMuted": 11}

@onready var tabs: TabContainer = %Tabs
@onready var recruits: VBoxContainer = %Recruits
@onready var dismiss: VBoxContainer = %Dismiss
@onready var recovery: VBoxContainer = %Recovery
@onready var shop: VBoxContainer = %Shop
@onready var mission: VBoxContainer = %Mission
@onready var ranks: VBoxContainer = %Ranks
@onready var supplies: VBoxContainer = %Supplies
@onready var deaths: VBoxContainer = %Deaths
@onready var burns: VBoxContainer = %Burns
@onready var secured: VBoxContainer = %Secured
@onready var memorial: GridContainer = %Memorial
@onready var embark: Button = %Embark
@onready var notice: Label = %Notice
@onready var company: GridContainer = %Company

var _selected_member := ""
var _rank_options: Array[OptionButton] = []
var _tier: OptionButton
var _tier_risk: Label
var _tier_targets: Dictionary = {}
var _route: OptionButton
var _supply_amounts: Array[SpinBox] = []
var _embarking := false


func _ready() -> void:
	embark.pressed.connect(_submit_embark)
	embark.disabled = true
	%GoldValue.get_parent().hide()
	for index in %ServiceTabs.get_child_count():
		var button: Button = %ServiceTabs.get_child(index)
		button.pressed.connect(_show_service.bind(index))
	_show_service(0)
	GameSettings.bus.changed.connect(_on_setting)
	theme = theme.duplicate()
	theme.set_icon("arrow", "OptionButton", ThemeDB.get_default_theme().get_icon("arrow", "OptionButton"))
	for pane: ScrollContainer in find_children("*", "ScrollContainer"):
		pane.follow_focus = true
	_on_setting("text_size", GameSettings.value("text_size"))
	_refresh_tab_titles()


func _on_setting(key: String, value: Variant) -> void:
	if key != "text_size":
		return
	# Keep the fixed viewport and let each content pane scroll at the larger size.
	var delta := 2 if value == "large" else 0
	theme.default_font_size = 12 + delta
	for variation: String in TEXT_SIZES:
		theme.set_font_size("font_size", variation, int(TEXT_SIZES[variation]) + delta)
	for card: Button in company.get_children():
		card.custom_minimum_size.y = 41 + 4 * delta


func _show_service(index: int) -> void:
	for service in [%Recruitment, %RecoveryService, %InventoryService]:
		service.visible = service.get_index() == index
	for button: Button in %ServiceTabs.get_children():
		_mark_active(button, button.get_index() == index)
	%ServiceScroll.set_deferred("scroll_vertical", 0)


func _mark_active(button: Button, active: bool) -> void:
	if active:
		button.add_theme_stylebox_override("normal", button.get_theme_stylebox("pressed"))
	else:
		button.remove_theme_stylebox_override("normal")


func _notification(what: int) -> void:
	if what == NOTIFICATION_TRANSLATION_CHANGED and is_node_ready():
		_refresh_tab_titles()


## Only the four built-in tabs belong here; online Town manages its own localized title.
func _refresh_tab_titles() -> void:
	for index in tabs.get_tab_count():
		var id: String = TAB_TITLES.get(String(tabs.get_tab_control(index).name), "")
		if not id.is_empty():
			tabs.set_tab_title(index, tr(id))


func present_hub(view: Dictionary) -> Error:
	for category: String in STATUS:
		if not _valid_rows(view.get(category), STATUS[category]):
			return ERR_INVALID_DATA

	if not _valid_rows(view.get("dismiss", []), STATUS["recruits"]) or not _valid_rows(view.get("tiers", []), TIER) \
		or not _valid_rows(view.get("routes", []), TIER):
		return ERR_INVALID_DATA
	_service_rows(recruits, view["recruits"], "recruit")
	_service_rows(dismiss, view.get("dismiss", []), "dismiss")
	%DismissTitle.visible = dismiss.get_child_count() > 0
	_service_rows(recovery, view["recovery"], "recover")
	_service_rows(shop, view["shop"], "buy")
	%NoRecruits.visible = view["recruits"].is_empty() and dismiss.get_child_count() == 0
	%NoRecovery.visible = view["recovery"].is_empty()
	_update_inventory_state()
	_setup_party(view["roster"], view.get("tiers", []), view.get("routes", []))
	_setup_risk(str(view.get("risk", "")))
	_setup_supplies(view["supplies"])
	set_embark_pending(_embarking)
	return OK


func present_settlement(view: Dictionary) -> Error:
	if not _valid_rows(view.get("deaths"), MEMORIAL) or not _valid_rows(view.get("burns"), LOOT) or not _valid_rows(view.get("secured_loot"), LOOT):
		return ERR_INVALID_DATA
	_memorial_rows(deaths, view["deaths"])
	_item_rows(burns, view["burns"])
	_item_rows(secured, view["secured_loot"])
	%NoRuns.hide()
	%Receipt.show()
	return OK


func present_memorial(records: Array) -> Error:
	if not _valid_rows(records, MEMORIAL):
		return ERR_INVALID_DATA
	_memorial_rows(memorial, records)
	%MemorialTitle.text = tr("ui.sanctuary.remembered") % records.size()
	%MemorialEmpty.visible = records.is_empty()
	return OK


## Lists every living company member, including those who cannot embark now.
func present_company(view: Dictionary, gold := -1) -> void:
	var members: Array = view["roster"]
	%WeekValue.text = str(int(view["week"]))
	%DustValue.text = str(int(view["dust"]))
	%RosterSizeValue.text = "%d / %d" % [members.size(), int(view.get("roster_limit", members.size()))]
	%GoldValue.get_parent().visible = gold >= 0
	%GoldValue.text = str(gold)
	_clear(company)
	var selection := 0
	for member: Dictionary in members:
		if member["id"] == _selected_member:
			selection = company.get_child_count()
		_roster_card(member)
	%SelectedFacts.text = "ui.sanctuary.no_members"
	%SelectedTravel.text = ""
	%SelectedTravel.hide()
	if not members.is_empty():
		_show_member(members[selection])
	else:
		_selected_member = ""


static func member_option(id: String) -> String:
	var serial := _member_serial(id)
	var title := RankedArena.short_name(id)
	return title if serial.is_empty() else "%s  %s" % [serial, title]


static func _member_serial(id: String) -> String:
	var suffix := id.get_slice("_", id.get_slice_count("_") - 1)
	return "#%02d" % int(suffix) if suffix.is_valid_int() else ""


func _roster_card(member: Dictionary) -> void:
	var id: String = member["id"]
	var stress := int(member["stress"])
	var status := tr("ui.member_status." + str(member["status"]))
	var button := Button.new()
	button.name = "Member_" + id.validate_node_name()
	button.custom_minimum_size.y = 49 if GameSettings.value("text_size") == "large" else 41
	button.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	button.theme_type_variation = &"LedgerCard"
	button.set_meta("member_id", id)
	button.tooltip_text = "%s\n%s   %s" % [member_option(id), status, tr("ui.sanctuary.stress_value") % stress]
	button.accessibility_name = button.tooltip_text
	button.pressed.connect(_show_member.bind(member))
	company.add_child(button)
	var row := HBoxContainer.new()
	row.mouse_filter = Control.MOUSE_FILTER_IGNORE
	row.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	row.offset_left = 5
	row.offset_right = -6
	row.offset_top = 3
	row.offset_bottom = -3
	button.add_child(row)
	_add_icon(row, CharacterArt.decision_portrait(id, 0), 34)
	var text := VBoxContainer.new()
	text.mouse_filter = Control.MOUSE_FILTER_IGNORE
	text.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	text.size_flags_vertical = Control.SIZE_SHRINK_CENTER
	text.add_theme_constant_override("separation", 0)
	row.add_child(text)
	var title := _label(text, RankedArena.short_name(id), "LedgerStrong")
	title.text_overrun_behavior = TextServer.OVERRUN_TRIM_ELLIPSIS
	var info := HBoxContainer.new()
	info.mouse_filter = Control.MOUSE_FILTER_IGNORE
	info.add_theme_constant_override("separation", 4)
	text.add_child(info)
	var caption := tr("ui.sanctuary.level") % int(member["level"]) if member["status"] == "ready" else status
	_label(info, caption, "LedgerCaption")
	var bar := ProgressBar.new()
	bar.show_percentage = false
	bar.value = stress
	bar.mouse_filter = Control.MOUSE_FILTER_IGNORE
	bar.custom_minimum_size.y = 4
	bar.size_flags_vertical = Control.SIZE_SHRINK_CENTER
	bar.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	info.add_child(bar)
	if stress >= 50:
		var fill := bar.get_theme_stylebox("fill", "ProgressBar").duplicate() as StyleBoxFlat
		fill.bg_color = Color("#b5483a") if stress >= 80 else Color("#b8862b")
		bar.add_theme_stylebox_override("fill", fill)
	_label(info, str(stress), "LedgerMuted")
	_label(info, _member_serial(id), "LedgerCaption")


func _show_member(member: Dictionary) -> void:
	_selected_member = member["id"]
	for button: Button in company.get_children():
		_mark_active(button, button.get_meta("member_id") == _selected_member)
	var status := tr("ui.member_status." + str(member["status"]))
	var level := tr("ui.sanctuary.level") % int(member["level"])
	if int(member["xp_next"]) > 0:
		level += " " + tr("ui.sanctuary.xp_progress") % [int(member["xp"]), int(member["xp_next"])]
	var facts := PackedStringArray([status, level, tr("ui.sanctuary.stress_value") % int(member["stress"])])
	if member["mind"] != "steady":
		facts.append(tr("ui.mind." + str(member["mind"])))
	%SelectedFacts.text = "    ".join(facts)
	var answers := PackedStringArray()
	for tier: String in ["easy", "medium", "hard", "hell"]:
		var answer: String = member["willingness"].get(tier, "refuses")
		if answer != "refuses":
			answers.append(tr("ui.tier." + tier) + (" " + tr("ui.sanctuary.afraid") if answer == "afraid" else ""))
	%SelectedTravel.text = tr("ui.sanctuary.travel_tiers") % ", ".join(answers) if not answers.is_empty() else tr("ui.sanctuary.travel_none")
	%SelectedTravel.show()


func present_mineral_stash(items: Array) -> Error:
	if not _valid_rows(items, LOOT):
		return ERR_INVALID_DATA
	var stash: VBoxContainer = %MineralStash
	_clear(stash)
	if not items.is_empty():
		_label(stash, "ui.sanctuary.mineral_stash", "LedgerHeading")
		for item: Dictionary in items:
			_item_row(stash, item)
			if item.has("expires_in_runs"):
				_label(stash, tr("ui.sanctuary.mineral_expires") % int(item["expires_in_runs"]), "LedgerMuted", true)
	stash.visible = not items.is_empty()
	_update_inventory_state()
	return OK


func _update_inventory_state() -> void:
	%NoInventory.visible = not %MineralStash.visible and shop.get_child_count() == 0


func set_embark_pending(value: bool) -> void:
	_embarking = value
	embark.disabled = _embarking or _rank_options.is_empty()


func _service_rows(parent: VBoxContainer, options: Array, action_kind: String) -> void:
	_clear(parent)
	for option: Dictionary in options:
		var button := Button.new()
		button.text = option["label"]
		button.tooltip_text = button.text
		button.alignment = HORIZONTAL_ALIGNMENT_LEFT
		button.text_overrun_behavior = TextServer.OVERRUN_TRIM_ELLIPSIS
		button.custom_minimum_size.y = 26
		if action_kind == "recover":
			button.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
		if action_kind == "recruit":
			button.icon = CharacterArt.decision_portrait(str(option.get("role", "")), 0)
			button.add_theme_constant_override("icon_max_width", 20)
		button.pressed.connect(hub_action_requested.emit.bind({"type": action_kind, "id": option["id"]}))
		parent.add_child(button)


## The rank selectors, front rank first.
func rank_menus() -> Array[OptionButton]:
	return _rank_options


## Selects a difficulty tier by ID. Returns false when the hub does not offer it.
func select_tier(id: String) -> bool:
	if _tier == null:
		return id == "easy"
	for item in range(_tier.item_count):
		if _tier.get_item_metadata(item) == id:
			_tier.select(item)
			_update_tier_risk()
			return true
	return false


## The selected difficulty tier, or Easy when the hub offers no choice.
func selected_tier() -> String:
	return "easy" if _tier == null or _tier.item_count == 0 else String(_tier.get_item_metadata(_tier.selected))


func lock_route(locked: bool) -> void:
	if _route != null:
		_route.disabled = locked


func select_route(id: String) -> bool:
	if _route == null:
		return id == "expedition"
	for item in range(_route.item_count):
		if _route.get_item_metadata(item) == id:
			_route.select(item)
			_update_menu_caption(_route)
			return true
	return false


func selected_route() -> String:
	return "expedition" if _route == null or _route.selected < 0 else String(_route.get_item_metadata(_route.selected))


func _setup_party(roster: Array, tiers: Array, routes: Array) -> void:
	var previous := selected_tier()
	var previous_route := selected_route()
	var previous_ranks: Array[String] = []
	if visible and not _embarking:
		for option in _rank_options:
			previous_ranks.append(str(option.get_item_metadata(option.selected)))
	_clear(ranks)
	_clear(mission)
	_rank_options.clear()
	_route = null
	if not routes.is_empty():
		var route_row := VBoxContainer.new()
		mission.add_child(route_row)
		_label(route_row, "ui.sanctuary.route", "LedgerInkCaption")
		_route = _menu(route_row)
		_route.name = "ExpeditionRoute"
		_route.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
		_route.text_overrun_behavior = TextServer.OVERRUN_NO_TRIMMING
		_route.custom_minimum_size.y = 37
		for route: Dictionary in routes:
			_route.add_item(route["label"])
			_route.set_item_metadata(_route.item_count - 1, route["id"])
		select_route(previous_route)
		_route.item_selected.connect(func(_index: int) -> void: _update_menu_caption(_route))
		_update_menu_caption(_route)
	_tier = null
	_tier_risk = null
	_tier_targets.clear()
	if not tiers.is_empty():
		var row := VBoxContainer.new()
		mission.add_child(row)
		_label(row, "ui.sanctuary.difficulty", "LedgerInkCaption")
		_tier = _menu(row)
		_tier.name = "Tier"
		for tier: Dictionary in tiers:
			_tier.add_item(tier["label"])
			if int(tier.get("death_risk_target_percent", -1)) >= 0:
				_tier_targets[tier["id"]] = int(tier["death_risk_target_percent"])
			_tier.set_item_metadata(_tier.item_count - 1, tier["id"])
			_tier.get_popup().set_item_tooltip(_tier.item_count - 1, tr("ui.explore.map_rule." + str(tier["id"])))
			if tier["id"] == previous:
				_tier.select(_tier.item_count - 1)
		if not _tier_targets.is_empty():
			_tier_risk = _label(mission, "", "LedgerInkWarning", true)
			_tier_risk.name = "DeathRiskTarget"
		_tier.item_selected.connect(func(_index: int) -> void: _update_tier_risk())
		_update_tier_risk()
	for index in PARTY_RANKS:
		var row := HBoxContainer.new()
		ranks.add_child(row)
		var caption := tr("ui.sanctuary.rank") % (index + 1)
		_label(row, caption, "LedgerCaption")
		var options := _menu(row)
		options.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
		options.text_overrun_behavior = TextServer.OVERRUN_NO_TRIMMING
		options.accessibility_name = caption
		options.add_item(tr("ui.sanctuary.empty"))
		options.set_item_metadata(0, "")
		options.select(0)
		for character: Dictionary in roster:
			options.add_item(character["label"])
			var item := options.item_count - 1
			options.set_item_metadata(item, character["id"])
			options.get_popup().set_item_tooltip(item, str(character.get("detail", "")))
			if index < previous_ranks.size() and previous_ranks[index] == character["id"]:
				options.select(item)
		options.item_selected.connect(func(_item: int) -> void:
			_update_menu_caption(options)
			notice.text = "")
		_update_menu_caption(options)
		_rank_options.append(options)


func _menu(row: BoxContainer) -> OptionButton:
	var option := OptionButton.new()
	option.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	option.custom_minimum_size.y = 28
	option.fit_to_longest_item = false
	option.text_overrun_behavior = TextServer.OVERRUN_TRIM_ELLIPSIS
	row.add_child(option)
	return option


func _update_menu_caption(option: OptionButton) -> void:
	option.tooltip_text = option.get_item_text(option.selected) if option.selected >= 0 else ""


func _update_tier_risk() -> void:
	_update_menu_caption(_tier)
	if not is_instance_valid(_tier_risk):
		return
	var target: int = _tier_targets.get(selected_tier(), -1)
	_tier_risk.visible = target >= 0
	if _tier_risk.visible:
		_tier_risk.text = tr("ui.sanctuary.death_target") % target


## The World Director modifier that the next Embark pins (#111).
func _setup_risk(text: String) -> void:
	if text.is_empty():
		return
	var label := _label(mission, text, "LedgerInkMuted", true)
	label.name = "Risk"


func _setup_supplies(available: Array) -> void:
	var previously_packed := {}
	if visible and not _embarking:
		for amount in _supply_amounts:
			previously_packed[amount.get_meta("supply_id")] = amount.value
	_clear(supplies)
	_supply_amounts.clear()
	if available.is_empty():
		_label(supplies, "ui.sanctuary.no_supplies", "LedgerMuted", true)
	for supply: Dictionary in available:
		var row := HBoxContainer.new()
		supplies.add_child(row)
		var label := _label(row, supply["label"], "", true)
		label.size_flags_horizontal = Control.SIZE_EXPAND_FILL
		var amount := SpinBox.new()
		amount.get_line_edit().add_theme_constant_override("minimum_character_width", 2)
		amount.min_value = 0
		amount.max_value = int(supply["available"])
		amount.value = previously_packed.get(supply["id"], 0)
		amount.accessibility_name = supply["label"]
		amount.tooltip_text = tr("ui.sanctuary.in_stock") % int(supply["available"])
		amount.set_meta("supply_id", supply["id"])
		row.add_child(amount)
		_supply_amounts.append(amount)


func _submit_embark() -> void:
	if _embarking:
		return
	var party: Array[Dictionary] = []
	var used: Dictionary = {}
	for index in _rank_options.size():
		var option := _rank_options[index]
		var id: String = option.get_item_metadata(option.selected)
		if id.is_empty():
			continue
		if used.has(id):
			notice.text = "ui.sanctuary.one_rank_each"
			return
		used[id] = true
		party.append({"rank": index + 1, "character_id": id})
	if party.is_empty():
		notice.text = "ui.sanctuary.choose_character"
		return

	var loadout: Array[Dictionary] = []
	for amount in _supply_amounts:
		if amount.value > 0:
			loadout.append({"id": amount.get_meta("supply_id"), "quantity": int(amount.value)})
	notice.text = ""
	set_embark_pending(true)
	var action := {"type": "embark", "party": party, "supplies": loadout, "tier": selected_tier()}
	if _route != null:
		action["scenario_id"] = selected_route()
	embark_requested.emit(action)


func _memorial_rows(parent: Container, records: Array) -> void:
	_clear(parent)
	if records.is_empty() and parent != memorial:
		_label(parent, "ui.sanctuary.none", "LedgerMuted", true)
	for record: Dictionary in records:
		var frame := PanelContainer.new()
		frame.size_flags_horizontal = Control.SIZE_EXPAND_FILL
		frame.theme_type_variation = &"LedgerInset"
		parent.add_child(frame)
		var row := HBoxContainer.new()
		frame.add_child(row)
		if parent == memorial:
			_add_icon(row, CharacterArt.decision_portrait(record["character"], 0), 46)
		var details := VBoxContainer.new()
		details.size_flags_horizontal = Control.SIZE_EXPAND_FILL
		details.add_theme_constant_override("separation", 1)
		row.add_child(details)
		_label(details, member_option(record["character"]), "LedgerStrong", true)
		_label(details, Localization.display(str(record["cause"])), "", true)
		_label(details, Localization.display(str(record["place"])), "LedgerMuted", true)


func _item_rows(parent: VBoxContainer, items: Array) -> void:
	_clear(parent)
	if items.is_empty():
		_label(parent, "ui.sanctuary.none", "LedgerMuted", true)
	for item: Dictionary in items:
		_item_row(parent, item, true)


func _item_row(parent: VBoxContainer, item: Dictionary, full_width := false) -> void:
	var row := HBoxContainer.new()
	parent.add_child(row)
	var id: String = item["id"]
	_add_icon(row, UiArt.item_icon(id), 19)
	var label := _label(row, Localization.display(id), "", true)
	label.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	_label(row, "×%d" % int(item["quantity"]), "LedgerStrong")
	if full_width:
		row.custom_minimum_size.y = 26


func _add_icon(row: Control, texture: Texture2D, width: float) -> void:
	if texture == null:
		return
	var icon := TextureRect.new()
	icon.texture = texture
	icon.custom_minimum_size = Vector2(width, width)
	icon.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	icon.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_CENTERED
	icon.texture_filter = CanvasItem.TEXTURE_FILTER_NEAREST
	icon.mouse_filter = Control.MOUSE_FILTER_IGNORE
	row.add_child(icon)


func _valid_rows(value: Variant, shape: Dictionary) -> bool:
	if not value is Array:
		return false
	for row: Variant in value:
		if not row is Dictionary:
			return false
		for key: String in shape:
			var field: Variant = row.get(key)
			if shape[key] == TYPE_STRING:
				if not field is String or field.is_empty():
					return false
			elif not (field is int or field is float) or not is_finite(float(field)) or field < 0 or floorf(float(field)) != float(field):
				return false
	return true


func _label(parent: Control, title: String, variation := "", wrap := false) -> Label:
	var label := Label.new()
	label.text = title
	label.theme_type_variation = variation
	label.mouse_filter = Control.MOUSE_FILTER_IGNORE
	if wrap:
		label.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	parent.add_child(label)
	return label


func _clear(parent: Control) -> void:
	for child in parent.get_children():
		parent.remove_child(child)
		child.queue_free()
