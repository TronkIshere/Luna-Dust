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

@onready var tabs: TabContainer = $Tabs
@onready var recruits: VBoxContainer = %Recruits
@onready var recovery: VBoxContainer = %Recovery
@onready var shop: VBoxContainer = %Shop
@onready var ranks: VBoxContainer = %Ranks
@onready var supplies: VBoxContainer = %Supplies
@onready var deaths: VBoxContainer = %Deaths
@onready var burns: VBoxContainer = %Burns
@onready var secured: VBoxContainer = %Secured
@onready var memorial: VBoxContainer = %Memorial
@onready var embark: Button = %Embark
@onready var notice: Label = %Notice
@onready var summary: Label = %Summary
@onready var company: VBoxContainer = %Company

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
	_refresh_tab_titles()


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
	_service_rows(recruits, view.get("dismiss", []), "dismiss", false)
	_service_rows(recovery, view["recovery"], "recover")
	_service_rows(shop, view["shop"], "buy")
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
	return OK


func present_memorial(records: Array) -> Error:
	if not _valid_rows(records, MEMORIAL):
		return ERR_INVALID_DATA
	_memorial_rows(memorial, records)
	return OK


## Lists every living company member, including those who cannot embark now.
func present_company(heading: String, members: PackedStringArray) -> void:
	summary.text = heading
	summary.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	_clear(company)
	for member in members:
		_label(company, member)
		# Long rows (level, stress, tiers) wrap instead of running off the panel (#74 UX).
		(company.get_child(company.get_child_count() - 1) as Label).autowrap_mode = TextServer.AUTOWRAP_WORD_SMART


func present_mineral_stash(items: Array) -> Error:
	if not _valid_rows(items, LOOT):
		return ERR_INVALID_DATA
	var stash: VBoxContainer = %MineralStash
	_clear(stash)
	if not items.is_empty():
		_label(stash, "ui.sanctuary.mineral_stash")
		for item: Dictionary in items:
			var caption := "%s × %d" % [Localization.display(str(item["id"])), int(item["quantity"])]
			if item.has("expires_in_runs"):
				caption += " (%s)" % (tr("ui.sanctuary.mineral_expires") % int(item["expires_in_runs"]))
			_label(stash, caption)
	stash.visible = not items.is_empty()
	return OK


func set_embark_pending(value: bool) -> void:
	_embarking = value
	embark.disabled = _embarking or _rank_options.is_empty()


func _service_rows(parent: VBoxContainer, options: Array, action_kind: String, replace := true) -> void:
	if replace:
		_clear(parent)
	for option: Dictionary in options:
		var button := Button.new()
		button.text = option["label"]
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
			return true
	return false


func selected_route() -> String:
	return "expedition" if _route == null else String(_route.get_item_metadata(_route.selected))


func _setup_party(roster: Array, tiers: Array, routes: Array) -> void:
	var previous := selected_tier()
	var previous_route := selected_route()
	_clear(ranks)
	_rank_options.clear()
	_route = null
	if not routes.is_empty():
		var route_row := HBoxContainer.new()
		ranks.add_child(route_row)
		_label(route_row, "ui.sanctuary.route")
		_route = OptionButton.new()
		_route.name = "ExpeditionRoute"
		_route.size_flags_horizontal = Control.SIZE_EXPAND_FILL
		_route.text_overrun_behavior = TextServer.OVERRUN_TRIM_ELLIPSIS
		for route: Dictionary in routes:
			_route.add_item(route["label"])
			_route.set_item_metadata(_route.item_count - 1, route["id"])
		select_route(previous_route)
		route_row.add_child(_route)
	_tier = null
	_tier_risk = null
	if not tiers.is_empty():
		var row := HBoxContainer.new()
		ranks.add_child(row)
		_label(row, "ui.sanctuary.difficulty")
		_tier = OptionButton.new()
		_tier.name = "Tier"
		_tier.size_flags_horizontal = Control.SIZE_EXPAND_FILL
		for tier: Dictionary in tiers:
			_tier.add_item(tier["label"])
			if int(tier.get("death_risk_target_percent", -1)) >= 0:
				_tier_targets[tier["id"]] = int(tier["death_risk_target_percent"])
			_tier.set_item_metadata(_tier.item_count - 1, tier["id"])
			_tier.get_popup().set_item_tooltip(_tier.item_count - 1, tr("ui.explore.map_rule." + str(tier["id"])))
			if tier["id"] == previous:
				_tier.select(_tier.item_count - 1)
		row.add_child(_tier)
		if not _tier_targets.is_empty():
			_tier_risk = Label.new()
			_tier_risk.name = "DeathRiskTarget"
			_tier_risk.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
			ranks.add_child(_tier_risk)
			_tier.item_selected.connect(func(_index: int) -> void: _update_tier_risk())
			_update_tier_risk()
	for index in PARTY_RANKS:
		var row := HBoxContainer.new()
		ranks.add_child(row)
		_label(row, tr("ui.sanctuary.rank") % (index + 1))
		var options := OptionButton.new()
		options.size_flags_horizontal = Control.SIZE_EXPAND_FILL
		options.add_item(tr("ui.sanctuary.empty"))
		options.set_item_metadata(0, "")
		for character: Dictionary in roster:
			options.add_item(character["label"])
			options.set_item_metadata(options.item_count - 1, character["id"])
		options.select(0)
		row.add_child(options)
		_rank_options.append(options)


func _update_tier_risk() -> void:
	if not is_instance_valid(_tier_risk):
		return
	var target: int = _tier_targets.get(selected_tier(), -1)
	_tier_risk.visible = target >= 0
	if _tier_risk.visible:
		_tier_risk.text = tr("ui.sanctuary.death_target") % target


## The risk preview line, below the party ranks: the World Director modifier the next Embark pins (#111).
func _setup_risk(text: String) -> void:
	if text.is_empty():
		return
	var label := Label.new()
	label.name = "Risk"
	label.text = text
	label.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	ranks.add_child(label)


func _setup_supplies(available: Array) -> void:
	_clear(supplies)
	_supply_amounts.clear()
	for supply: Dictionary in available:
		var row := HBoxContainer.new()
		supplies.add_child(row)
		_label(row, supply["label"])
		var amount := SpinBox.new()
		amount.min_value = 0
		amount.max_value = int(supply["available"])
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


func _memorial_rows(parent: VBoxContainer, records: Array) -> void:
	_clear(parent)
	for record: Dictionary in records:
		_label(parent, "%s  ·  %s  ·  %s" % [Localization.display(str(record["character"])), Localization.display(str(record["cause"])),
			Localization.display(str(record["place"]))])


func _item_rows(parent: VBoxContainer, items: Array) -> void:
	_clear(parent)
	for item: Dictionary in items:
		_label(parent, "%s  ×  %d" % [Localization.display(str(item["id"])), int(item["quantity"])])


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


func _label(parent: Control, title: String) -> void:
	var label := Label.new()
	label.text = title
	parent.add_child(label)


func _clear(parent: Control) -> void:
	for child in parent.get_children():
		parent.remove_child(child)
		child.queue_free()
