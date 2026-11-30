class_name SanctuaryForge
extends Control

const GROUPS := ["L", "K", "S", "V", "T", "D"]
const API := "/sanctuary/forge"

var _remote: RemoteSession
var _catalogue: Array = []
var _stock: Dictionary = {}
var _recipes: Array = []
var _names: Dictionary = {}
var _gold := 0
var _equipment: Array = []
var _roster: Array = []
var _maintenance := false
var _busy := false

var _group := OptionButton.new()
var _choice := OptionButton.new()
var _batch := SpinBox.new()
var _title := Label.new()
var _summary := Label.new()
var _ingredients := Label.new()
var _notice := Label.new()
var _craft := Button.new()
var _mode := CheckButton.new()
var _maintenance_actions := HBoxContainer.new()
var _recipient := OptionButton.new()
var _gear_buttons: Dictionary = {}

func _ready() -> void:
	size = Vector2(640, 360)
	var shade := ColorRect.new()
	shade.color = Color("#100c0bd9")
	add_child(shade)
	shade.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	var frame := PanelContainer.new()
	frame.position = Vector2(56, 18)
	frame.size = Vector2(528, 324)
	add_child(frame)
	var margins := MarginContainer.new()
	for edge in ["left", "right", "top", "bottom"]:
		margins.add_theme_constant_override("margin_" + edge, 12)
	frame.add_child(margins)
	var page := VBoxContainer.new()
	margins.add_child(page)

	var heading := HBoxContainer.new()
	page.add_child(heading)
	_title.text = "ui.forge.title"
	_title.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	heading.add_child(_title)
	_mode.text = "ui.forge.maintenance"
	_mode.toggled.connect(func(enabled: bool) -> void:
		_maintenance = enabled
		_filter()
	)
	heading.add_child(_mode)
	var back := Button.new()
	back.text = "ui.forge.close"
	back.pressed.connect(hide)
	heading.add_child(back)

	var selectors := HBoxContainer.new()
	page.add_child(selectors)
	for group: String in GROUPS:
		_group.add_item(tr("ui.forge.group." + group.to_lower()))
	selectors.add_child(_group)
	_choice.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	selectors.add_child(_choice)
	_group.item_selected.connect(func(_index: int) -> void: _filter())
	_choice.item_selected.connect(func(_index: int) -> void: _render())
	page.add_child(_summary)

	var scroller := ScrollContainer.new()
	scroller.size_flags_vertical = Control.SIZE_EXPAND_FILL
	scroller.horizontal_scroll_mode = ScrollContainer.SCROLL_MODE_DISABLED
	page.add_child(scroller)
	_ingredients.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	_ingredients.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	scroller.add_child(_ingredients)

	var actions := HBoxContainer.new()
	page.add_child(actions)
	_batch.min_value = 1
	_batch.max_value = 10
	_batch.value_changed.connect(func(_count: float) -> void: _render())
	actions.add_child(_batch)
	_craft.text = "ui.forge.craft"
	_craft.pressed.connect(_confirm)
	actions.add_child(_craft)
	_notice.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	page.add_child(_maintenance_actions)
	_maintenance_actions.add_child(_recipient)
	_recipient.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	for operation: String in ["equip", "unequip", "patch", "overhaul", "salvage"]:
		var button := Button.new()
		button.text = "ui.forge." + operation
		button.pressed.connect(_maintain.bind(operation))
		_maintenance_actions.add_child(button)
		_gear_buttons[operation] = button
	_recipient.item_selected.connect(func(_index: int) -> void: _render_gear())
	page.add_child(_notice)
	hide()


func open_forge(remote: RemoteSession) -> void:
	_remote = remote
	show()
	_notice.text = "ui.forge.loading"
	await _refresh()
	if visible:
		_notice.text = "" if not _catalogue.is_empty() else "ui.forge.unavailable"


func _unhandled_input(event: InputEvent) -> void:
	if visible and event.is_action_pressed("ui_cancel"):
		hide()
		get_viewport().set_input_as_handled()


func _refresh() -> void:
	var response := await _remote.call_api(HTTPClient.METHOD_GET, API)
	if response.get("status") != 200:
		_catalogue.clear()
		_filter()
		return
	var data: Dictionary = response["response"]
	_catalogue = data["recipes"]
	_stock = data["stock"]
	_gold = int(data["gold"])
	_equipment = data.get("equipment", [])
	_roster = data.get("roster", [])
	_names.clear()
	for recipe: Dictionary in _catalogue:
		_names[recipe["code"]] = recipe["name_vi"] if TranslationServer.get_locale().begins_with("vi") else recipe.get("name_en", recipe["name_vi"])
	_filter()


func _filter() -> void:
	_group.visible = not _maintenance
	_craft.get_parent().visible = not _maintenance
	_maintenance_actions.visible = _maintenance
	if _maintenance:
		_filter_gear()
		return
	var previous := str(_recipes[_choice.selected]["code"]) if _choice.selected in range(_recipes.size()) else ""
	_recipes.clear()
	_choice.clear()
	for recipe: Dictionary in _catalogue:
		var code: String = recipe["code"]
		if not code.begins_with(GROUPS[_group.selected]):
			continue
		_recipes.append(recipe)
		_choice.add_item("%s  %s" % [code, _names[code]])
		if code == previous:
			_choice.select(_choice.item_count - 1)
	_render()


func _render() -> void:
	if _maintenance:
		_render_gear()
		return
	var recipe := _selected()
	_craft.disabled = true
	_summary.remove_theme_color_override("font_color")
	if recipe.is_empty():
		_summary.text = ""
		_ingredients.text = ""
		return
	var count := int(_batch.value)
	var cost := count * int(recipe["gold"])
	_summary.text = tr("ui.forge.quote") % [count * int(recipe["quantity"]), cost, _gold]
	var gate := tr("ui.forge.unlock." + str(recipe["unlock"]))
	var availability: String = recipe["availability"]
	var lines: PackedStringArray = [gate]
	if availability != "available":
		lines.append(tr("ui.forge." + availability))
	if recipe.has("rarity"):
		lines.append(Localization.display(str(recipe["rarity"])))
	if TranslationServer.get_locale().begins_with("vi") and recipe.has("description_vi"):
		lines.append(recipe["description_vi"])
	var enough := _gold >= cost
	for ingredient: String in recipe["ingredients"]:
		var needed := count * int(recipe["ingredients"][ingredient])
		var owned := int(_stock.get(ingredient, 0))
		enough = enough and owned >= needed
		var label: String = _names.get(ingredient, Localization.display(ingredient))
		lines.append(tr("ui.forge.stock") % [label, owned, needed])
	_ingredients.text = "\n".join(lines)
	_craft.disabled = _busy or availability != "available" or not enough


func _filter_gear() -> void:
	var previous := "" if _choice.selected < 0 else str(_choice.get_item_metadata(_choice.selected))
	_choice.clear()
	for row: Dictionary in _equipment:
		var code: String = row["wear"]["recipe"]
		var holder := str(row["member"])
		var shown := _names.get(code, Localization.display(row["template"])) as String
		_choice.add_item("%s    %s" % [shown, Localization.display(holder)] if not holder.is_empty() else shown)
		_choice.set_item_metadata(_choice.item_count - 1, row["id"])
		if row["id"] == previous:
			_choice.select(_choice.item_count - 1)
	_recipient.clear()
	for member: Dictionary in _roster:
		_recipient.add_item(Localization.display(member["id"]))
		_recipient.set_item_metadata(_recipient.item_count - 1, member)
	_render_gear()


func _render_gear() -> void:
	for button: Button in _gear_buttons.values():
		button.disabled = true
	_summary.text = ""
	_ingredients.text = ""
	if not _maintenance or _choice.selected < 0 or _choice.selected >= _equipment.size():
		return
	var gear: Dictionary = _equipment[_choice.selected]
	var wear: Dictionary = gear["wear"]
	var durability := int(wear["durability"])
	var maximum := int(wear["maximum"])
	var patches := int(wear["patches"])
	var overhauls := int(wear["overhauls"])
	var broken := bool(wear["broken"])
	_summary.text = tr("ui.forge.wear") % [durability, maximum, patches, "∞" if overhauls < 0 else str(overhauls)]
	_summary.add_theme_color_override("font_color", Color("#dc716d") if durability == 0 else Color("#e4bd65") if durability * 10 <= maximum * 3 else Color.WHITE)
	var recipe: Dictionary = {}
	for row: Dictionary in _catalogue:
		if row["code"] == wear["recipe"]:
			recipe = row
			break
	var parts: PackedStringArray = []
	if broken:
		parts.append(tr("ui.forge.broken"))
	elif durability == 0:
		parts.append(tr("ui.forge.chipped"))
	var projected := maxi(0, durability - (12 if str(wear["recipe"]).begins_with("V") else 1 if int(wear["maximum"]) <= 12 else 10))
	parts.append(tr("ui.forge.projected") % projected)
	var kit: String = wear["kit"]
	parts.append(tr("ui.forge.stock") % [_names.get(kit, kit), int(_stock.get(kit, 0)), 1])
	var profile: Dictionary = recipe.get("maintenance", {})
	var fee := int(profile.get("overhaul_gold", 0))
	var can_overhaul: bool = _gold >= fee and recipe.get("availability") == "available"
	parts.append(tr("ui.forge.overhaul_cost") % fee)
	for material: String in profile.get("overhaul_ingredients", {}):
		var qty := int(profile["overhaul_ingredients"][material])
		var owned := int(_stock.get(material, 0))
		var label: String = _names.get(material, Localization.display(material))
		parts.append(tr("ui.forge.stock") % [label, owned, qty])
		can_overhaul = can_overhaul and owned >= qty
	_ingredients.text = "
".join(parts)
	var member: Dictionary = _recipient.get_item_metadata(_recipient.selected) if _recipient.selected >= 0 else {}
	var role: String = member.get("role", "")
	var allowed: Array = recipe.get("classes", [])
	_gear_buttons["equip"].disabled = _busy or broken or member.is_empty() or gear["member"] == member.get("id") \
		or not (role in allowed or "all" in allowed or "frontline" in allowed and role in ["knight", "barber_surgeon"])
	_gear_buttons["unequip"].disabled = _busy or str(gear["member"]).is_empty()
	_gear_buttons["patch"].disabled = _busy or broken or patches == 0 or durability == maximum or int(_stock.get(kit, 0)) == 0
	_gear_buttons["overhaul"].disabled = _busy or broken or overhauls == 0 or not can_overhaul \
		or durability == maximum and patches == int(wear["patch_limit"])
	_gear_buttons["salvage"].disabled = _busy or not broken


func _maintain(operation: String) -> void:
	if _busy or _choice.selected < 0 or _gear_buttons[operation].disabled:
		return
	var gear: Dictionary = _equipment[_choice.selected]
	var data := {"operation": operation, "item": gear["id"]}
	if operation == "equip":
		data["member"] = _recipient.get_item_metadata(_recipient.selected)["id"]
	_busy = true
	_render_gear()
	var response := await _remote.call_api(HTTPClient.METHOD_POST, API + "/maintenance", data)
	await _refresh()
	_busy = false
	_render()
	_notice.text = "ui.forge.updated" if response.get("status") == 200 else "ui.forge.failed"


func _selected() -> Dictionary:
	return _recipes[_choice.selected] if _choice.selected in range(_recipes.size()) else {}


func _confirm() -> void:
	var recipe := _selected()
	if _busy or recipe.is_empty() or _craft.disabled:
		return
	_busy = true
	_render()
	var response := await _remote.call_api(HTTPClient.METHOD_POST, API,
		{"recipe": recipe["code"], "batches": int(_batch.value)})
	await _refresh()
	_busy = false
	_render()
	_notice.text = "ui.forge.done" if response.get("status") == 200 else "ui.forge.failed"
