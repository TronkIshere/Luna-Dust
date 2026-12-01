class_name SanctuaryForge
extends Control

const GROUPS := ["L", "K", "S", "V", "T", "D"]
const API := "/sanctuary/forge"
const MAINTENANCE_LABELS := {
	"equip": "ui.forge.equip",
	"unequip": "ui.forge.unequip",
	"patch": "ui.forge.patch",
	"overhaul": "ui.forge.overhaul",
	"salvage": "ui.forge.salvage",
}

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
var _material_rows := VBoxContainer.new()
var _item_panel := PanelContainer.new()
var _item_preview: TextureRect
var _notice := Label.new()
var _craft := Button.new()
var _mode := TabBar.new()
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
	_mode.add_tab("ui.forge.craft")
	_mode.add_tab("ui.forge.maintenance")
	_mode.tab_changed.connect(func(tab: int) -> void:
		_maintenance = tab == 1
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

	var details := HBoxContainer.new()
	details.add_theme_constant_override("separation", 12)
	details.size_flags_vertical = Control.SIZE_EXPAND_FILL
	page.add_child(details)
	var scroller := ScrollContainer.new()
	scroller.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	scroller.horizontal_scroll_mode = ScrollContainer.SCROLL_MODE_DISABLED
	details.add_child(scroller)
	var information := VBoxContainer.new()
	information.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	scroller.add_child(information)
	_ingredients.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	information.add_child(_ingredients)
	_material_rows.add_theme_constant_override("separation", 2)
	information.add_child(_material_rows)
	var inset := StyleBoxFlat.new()
	inset.bg_color = Color("#151c19")
	inset.border_color = Color("#6b604a")
	inset.set_border_width_all(1)
	_item_panel.add_theme_stylebox_override("panel", inset)
	_item_panel.size_flags_vertical = Control.SIZE_SHRINK_BEGIN
	details.add_child(_item_panel)
	_item_preview = _icon(null, 96)
	_item_panel.add_child(_item_preview)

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
	for operation: String in MAINTENANCE_LABELS:
		var button := Button.new()
		button.text = MAINTENANCE_LABELS[operation]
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
		_choice.add_item(_names[code] if code.begins_with("V") else "%s  %s" % [code, _names[code]])
		if code == previous:
			_choice.select(_choice.item_count - 1)
	_render()


func _render() -> void:
	if _maintenance:
		_render_gear()
		return
	_clear_materials()
	var recipe := _selected()
	_set_preview(_item_icon(str(recipe.get("template", recipe.get("id", recipe.get("code", ""))))))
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
		_add_material(ingredient, owned, needed)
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
	_clear_materials()
	_set_preview(null)
	for button: Button in _gear_buttons.values():
		button.disabled = true
	_summary.text = ""
	_ingredients.text = ""
	if not _maintenance or _choice.selected < 0 or _choice.selected >= _equipment.size():
		return
	var gear: Dictionary = _equipment[_choice.selected]
	_set_preview(_item_icon(gear["template"]))
	var wear: Dictionary = gear["wear"]
	var durability := int(wear["durability"])
	var maximum := int(wear["maximum"])
	var patches := int(wear["patches"])
	var overhauls := int(wear["overhauls"])
	var broken := bool(wear["broken"])
	_summary.text = tr("ui.forge.wear") % [durability, maximum, patches, tr("ui.forge.unlimited") if overhauls < 0 else str(overhauls)]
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
	_add_material(kit, int(_stock.get(kit, 0)), 1, tr("ui.forge.patch"))
	var profile: Dictionary = recipe.get("maintenance", {})
	var fee := int(profile.get("overhaul_gold", 0))
	var can_overhaul: bool = _gold >= fee and recipe.get("availability") == "available"
	parts.append(tr("ui.forge.overhaul_cost") % fee)
	for material: String in profile.get("overhaul_ingredients", {}):
		var qty := int(profile["overhaul_ingredients"][material])
		var owned := int(_stock.get(material, 0))
		_add_material(material, owned, qty, tr("ui.forge.overhaul"))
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


func _set_preview(texture: Texture2D) -> void:
	_item_preview.texture = texture
	_item_panel.visible = texture != null


func _clear_materials() -> void:
	for row: Node in _material_rows.get_children():
		_material_rows.remove_child(row)
		row.queue_free()


func _add_material(id: String, owned: int, needed: int, operation := "") -> void:
	var row := HBoxContainer.new()
	row.add_theme_constant_override("separation", 8)
	_material_rows.add_child(row)
	row.add_child(_icon(_item_icon(id), 20))
	var label := Label.new()
	label.text = _names.get(id, Localization.display(id))
	if not operation.is_empty():
		label.text = "%s  /  %s" % [operation, label.text]
	label.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	label.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	row.add_child(label)
	var quantity := Label.new()
	quantity.text = tr("ui.forge.material_count") % [owned, needed]
	quantity.add_theme_color_override("font_color", Color("#dfab80") if owned < needed else Color("#c9dab6"))
	row.add_child(quantity)


func _item_icon(id: String) -> Texture2D:
	return UiArt.item_icon(id if id.contains(":") else "forge_" + id.to_lower())


func _icon(texture: Texture2D, width: int) -> TextureRect:
	var icon := TextureRect.new()
	icon.custom_minimum_size = Vector2(width, width)
	icon.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	icon.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_CENTERED
	icon.texture_filter = CanvasItem.TEXTURE_FILTER_NEAREST
	icon.texture = texture
	icon.mouse_filter = Control.MOUSE_FILTER_IGNORE
	return icon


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
