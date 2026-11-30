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
var _busy := false

var _group := OptionButton.new()
var _choice := OptionButton.new()
var _batch := SpinBox.new()
var _title := Label.new()
var _summary := Label.new()
var _ingredients := Label.new()
var _notice := Label.new()
var _craft := Button.new()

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
	_names.clear()
	for recipe: Dictionary in _catalogue:
		_names[recipe["code"]] = recipe["name_vi"] if TranslationServer.get_locale().begins_with("vi") else recipe.get("name_en", recipe["name_vi"])
	_filter()


func _filter() -> void:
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
	var recipe := _selected()
	_craft.disabled = true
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
