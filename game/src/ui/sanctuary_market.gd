class_name SanctuaryMarket
extends Control

const API := "/sanctuary/market/v1"
const ORDERS := "/sanctuary/orders/v1"
const MINOR_PER_CENT := 10000
const MINOR_PER_LD := 1000000

var _remote: RemoteSession
var _view: Dictionary = {}
var _orders: Dictionary = {}
var _busy := false
var _tabs := TabContainer.new()
var _search := LineEdit.new()
var _category := OptionButton.new()
var _browse_rows := VBoxContainer.new()
var _history_rows := VBoxContainer.new()
var _order_rows := VBoxContainer.new()
var _balance := Label.new()
var _notice := Label.new()
var _item := OptionButton.new()
var _quantity := SpinBox.new()
var _price := LineEdit.new()
var _sell_quote := Label.new()
var _lot_locks := Label.new()
var _post := Button.new()
var _confirmation := ConfirmationDialog.new()
var _trace_dialog := AcceptDialog.new()
var _trace_rows := VBoxContainer.new()
var _quoted_lot: Dictionary = {}


func _ready() -> void:
	size = Vector2(640, 360)
	var shade := ColorRect.new()
	shade.color = Color("#100c0bd9")
	add_child(shade)
	shade.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	var frame := PanelContainer.new()
	frame.position = Vector2(27, 15)
	frame.size = Vector2(586, 330)
	add_child(frame)
	var margins := MarginContainer.new()
	for edge: String in ["left", "right", "top", "bottom"]:
		margins.add_theme_constant_override("margin_" + edge, 12)
	frame.add_child(margins)
	var page := VBoxContainer.new()
	margins.add_child(page)
	var heading := HBoxContainer.new()
	page.add_child(heading)
	var title := _label("ui.market.title")
	title.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	heading.add_child(title)
	heading.add_child(_balance)
	heading.add_child(_button("ui.market.refresh", _refresh))
	heading.add_child(_button("ui.forge.close", hide))
	_tabs.size_flags_vertical = Control.SIZE_EXPAND_FILL
	page.add_child(_tabs)
	var browse := _tab("ui.market.buy")
	var filters := HBoxContainer.new()
	browse.add_child(filters)
	for key: String in ["ui.market.all", "ui.market.minerals", "ui.market.supplies"]:
		_category.add_item(tr(key))
	filters.add_child(_category)
	_search.placeholder_text = tr("ui.market.search")
	_search.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	filters.add_child(_search)
	_category.item_selected.connect(func(_choice: int) -> void: _render_browse())
	_search.text_changed.connect(func(_value: String) -> void: _render_browse())
	_scroll(browse, _browse_rows)
	var sell := _tab("ui.market.sell")
	sell.add_child(_label("ui.market.from_stock"))
	sell.add_child(_item)
	_lot_locks.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	sell.add_child(_lot_locks)
	var fields := HBoxContainer.new()
	sell.add_child(fields)
	fields.add_child(_label("ui.market.quantity"))
	_quantity.min_value = 1
	_quantity.max_value = 99
	fields.add_child(_quantity)
	fields.add_child(_label("ui.market.price"))
	_price.placeholder_text = "2,00"
	_price.max_length = 12
	_price.custom_minimum_size.x = 100
	fields.add_child(_price)
	_sell_quote.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	sell.add_child(_sell_quote)
	_post.text = "ui.market.post"
	_post.pressed.connect(_submit)
	_post.size_flags_horizontal = Control.SIZE_SHRINK_BEGIN
	sell.add_child(_post)
	_item.item_selected.connect(func(_choice: int) -> void: _render_sell())
	_price.text_changed.connect(func(_value: String) -> void: _render_sell())
	_quantity.value_changed.connect(func(_value: float) -> void: _render_sell())
	_scroll(_tab("ui.market.history"), _history_rows)
	_scroll(_tab("ui.orders.tab"), _order_rows)
	_notice.custom_minimum_size.y = 19
	_notice.text_overrun_behavior = TextServer.OVERRUN_TRIM_ELLIPSIS
	page.add_child(_notice)
	_confirmation.title = tr("ui.market.confirm_title")
	_confirmation.min_size = Vector2i(345, 105)
	_confirmation.confirmed.connect(_buy)
	add_child(_confirmation)
	_trace_dialog.title = tr("ui.market.trace.title")
	_trace_dialog.min_size = Vector2i(502, 236)
	_scroll(_trace_dialog, _trace_rows)
	add_child(_trace_dialog)
	hide()


func open_market(remote: RemoteSession) -> void:
	_remote = remote
	show()
	_notice.text = tr("ui.market.loading")
	_tabs.current_tab = 0
	await _refresh()


func _unhandled_input(event: InputEvent) -> void:
	if visible and event.is_action_pressed("ui_cancel"):
		hide()
		get_viewport().set_input_as_handled()


func _refresh() -> void:
	if _busy or _remote == null:
		return
	_busy = true
	var result := await _remote.call_api(HTTPClient.METHOD_GET, API)
	_busy = false
	if result.get("status") != 200:
		_view.clear()
		_notice.text = tr("ui.market.unavailable")
	else:
		_view = result["response"]
		_notice.text = "" if _view.get("smith", false) else tr("ui.market.smith_required")
	# Guild-funded orders share the board with every account type (P13 #422).
	var orders := await _remote.call_api(HTTPClient.METHOD_GET, ORDERS)
	_orders = orders["response"] if orders.get("status") == 200 else {}
	_render()


func _render() -> void:
	_balance.text = tr("ui.market.balance") % _local_decimal(str(_view.get("balance", "0")))
	_render_browse()
	var previous: String = _stock_item().get("item", "")
	_item.clear()
	for stock: Dictionary in _view.get("stock", []):
		var id: String = stock["item"]
		_item.add_icon_item(_item_icon(id), "%s  ×%d" % [Localization.display(id), int(stock["quantity"])])
		_item.set_item_metadata(_item.item_count - 1, stock)
		_item.get_popup().set_item_icon_max_width(_item.item_count - 1, 18)
		if id == previous:
			_item.select(_item.item_count - 1)
	_render_sell()
	_render_history()
	_render_orders()


func _render_browse() -> void:
	_clear(_browse_rows)
	var search := _search.text.strip_edges().to_lower()
	for lot: Dictionary in _view.get("listings", []):
		var name := Localization.display(str(lot["item"]))
		var mineral := str(lot["item"]).begins_with("canto1:mineral_")
		if not search.is_empty() and not name.to_lower().contains(search):
			continue
		if (_category.selected == 1 and not mineral) or (_category.selected == 2 and mineral):
			continue
		var row := _row(_browse_rows, lot)
		var price := int(lot["price_minor"])
		var each := floori(float(price) / int(lot["quantity"]))
		_row_info(row, name, tr("ui.market.offer_details") % [
			int(lot["quantity"]), _amount(each), _hours_left(lot)])
		row.add_child(_label(tr("ui.market.amount") % _amount(price)))
		row.add_child(_button("ui.market.trace.open", _open_trace.bind(int(lot["id"]))))
		var buy := _button("ui.market.take_lot", _quote.bind(lot))
		buy.disabled = not lot["buyable"]
		if lot["mine"]:
			buy.text = "ui.market.own_lot"
		elif buy.disabled:
			buy.tooltip_text = tr("ui.market.tier_locked")
		row.add_child(buy)
	if _browse_rows.get_child_count() == 0:
		_browse_rows.add_child(_label("ui.market.empty"))


func _render_history() -> void:
	_clear(_history_rows)
	for lot: Dictionary in _view.get("history", []):
		var row := _row(_history_rows, lot)
		var summary := tr("ui.market.receipt") % [int(lot["id"]), int(lot["quantity"]),
			tr("ui.market.status." + str(lot["status"]))]
		if lot["status"] == "sold":
			if lot["mine"]:
				summary += "\n" + tr("ui.market.seller_receipt") % [
					_amount(int(lot["net_minor"])), _amount(int(lot["burn_minor"])), _amount(int(lot["fee_minor"]))]
			else:
				summary += "\n" + tr("ui.market.buyer_receipt") % _amount(int(lot["price_minor"]))
		else:
			summary += "\n" + tr("ui.market.amount") % _amount(int(lot["price_minor"]))
		_row_info(row, Localization.display(str(lot["item"])), summary)
		row.add_child(_button("ui.market.trace.open", _open_trace.bind(int(lot["id"]))))
		if lot["status"] == "open" and lot["mine"]:
			row.add_child(_button("ui.market.cancel_lot", _cancel.bind(int(lot["id"]))))
	if _history_rows.get_child_count() == 0:
		_history_rows.add_child(_label("ui.market.no_receipts"))


func _render_orders() -> void:
	_clear(_order_rows)
	for order: Dictionary in _orders.get("orders", []):
		var row := _row(_order_rows, order)
		var hours := ceili(maxf(0, int(order["expires_at"]) - int(_orders.get("now", 0))) / 3600.0)
		_row_info(row, Localization.display(str(order["item"])), tr("ui.orders.offer") % [
			int(order["quantity"]), _amount(int(order["net_minor"])), hours])
		var id := int(order["id"])
		var button: Button
		if order["mine"]:
			button = _button("ui.orders.cancel", _action.bind("/%d/cancel" % id, null, "ui.orders.cancelled", ORDERS, 3))
			button.disabled = order["claimed"]
		elif order["supplying"]:
			button = _button("ui.orders.deliver", _action.bind("/%d/deliver" % id, null, "ui.orders.delivered", ORDERS, 3))
		else:
			button = _button("ui.orders.accept", _action.bind("/%d/accept" % id, null, "ui.orders.accepted", ORDERS, 3))
			button.disabled = order["claimed"]
		row.add_child(button)
	for order: Dictionary in _orders.get("mine", []):
		if order["status"] != "open":
			_row_info(_row(_order_rows, order), Localization.display(str(order["item"])), tr("ui.orders.closed") % [
				int(order["id"]), tr("ui.orders.status." + str(order["status"]))])
	if _order_rows.get_child_count() == 0:
		_order_rows.add_child(_label("ui.orders.empty"))


func _render_sell() -> void:
	var stock := _stock_item()
	var price := _price_minor()
	var waiting := 0
	var personal := 0
	for lot: Dictionary in _view.get("stock_lots", []):
		if not stock.is_empty() and lot["item"] != stock["item"]:
			continue
		if lot["bound"]:
			personal += int(lot["quantity"])
		elif not lot["sale_allowed"]:
			waiting += int(lot["quantity"])
	_lot_locks.visible = waiting > 0 or personal > 0
	_lot_locks.text = tr("ui.market.trace.stock_locks") % [waiting, personal]
	_quantity.max_value = mini(99, int(stock.get("quantity", 1)))
	var cut := price / 40
	_sell_quote.text = tr("ui.market.sale_terms") if not stock.is_empty() else tr("ui.market.no_stock")
	if price > 0 and not stock.is_empty():
		_sell_quote.text += "\n" + tr("ui.market.sell_quote") % [_amount(price - 2 * cut), _amount(cut), _amount(cut)]
	_post.disabled = _busy or stock.is_empty() or price < MINOR_PER_CENT


func _stock_item() -> Dictionary:
	return _item.get_item_metadata(_item.selected) if _item.selected >= 0 else {}


func _price_minor() -> int:
	var parts := _price.text.strip_edges().replace(",", ".").split(".")
	if parts.size() > 2 or parts[0].length() > 9 or not _digits(parts[0]):
		return 0
	var whole := int(parts[0])
	var cents := 0
	if parts.size() == 2:
		if parts[1].length() > 2 or not _digits(parts[1]):
			return 0
		cents = int(parts[1]) * (10 if parts[1].length() == 1 else 1)
	if whole > 100000000 or whole == 100000000 and cents > 0:
		return 0
	return whole * MINOR_PER_LD + cents * MINOR_PER_CENT


func _digits(value: String) -> bool:
	if value.is_empty():
		return false
	for index in value.length():
		var digit := value.unicode_at(index)
		if digit < 48 or digit > 57:
			return false
	return true


func _quote(lot: Dictionary) -> void:
	if _busy:
		return
	_quoted_lot = lot
	_confirmation.dialog_text = tr("ui.market.confirm_text") % [
		int(lot["quantity"]), Localization.display(str(lot["item"])), _amount(int(lot["price_minor"]))]
	_confirmation.ok_button_text = tr("ui.market.take_lot")
	_confirmation.popup_centered(Vector2i(345, 105))


func _submit() -> void:
	var stock := _stock_item()
	var price := _price_minor()
	if stock.is_empty() or price == 0:
		return
	await _action("/listings", {"item": stock["item"], "quantity": int(_quantity.value), "price_minor": price},
		"ui.market.posted")


func _buy() -> void:
	if _quoted_lot.is_empty():
		return
	await _action("/listings/%d/buy" % int(_quoted_lot["id"]), {"price_minor": int(_quoted_lot["price_minor"])},
		"ui.market.bought")


func _cancel(id: int) -> void:
	await _action("/listings/%d/cancel" % id, null, "ui.market.cancelled")


func _open_trace(id: int) -> void:
	if _busy:
		return
	_busy = true
	var result := await _remote.call_api(HTTPClient.METHOD_GET, "%s/listings/%d/trace" % [API, id])
	_busy = false
	_clear(_trace_rows)
	var traced: Array = result.get("response", {}).get("lots", [])
	if traced.is_empty():
		_trace_rows.add_child(_label("ui.market.trace.unknown"))
	var named := {}
	for lot: Dictionary in traced:
		named[int(lot["lot"])] = Localization.display(str(lot["item"]))
	for lot: Dictionary in traced:
		var origin := str(lot["origin"])
		if lot.get("coop", false):
			origin = "coop"
		var name := tr("ui.market.trace.entry") % [int(lot["lot"]), named[int(lot["lot"])],
			int(lot.get("listed_quantity", lot["quantity"]))]
		var detail := tr("ui.market.trace." + origin)
		if lot.has("deposit"):
			detail += "  /  " + str(lot["deposit"]).get_slice(":canto1:mineral_", 0).trim_prefix("canto1:")
		elif lot.has("source"):
			detail += "  /  " + str(lot["source"])
		var parents := PackedStringArray()
		for parent: Dictionary in lot["inputs"]:
			parents.append("%s ×%d (#%d)" % [named.get(int(parent["lot"]), ""), int(parent["quantity"]), int(parent["lot"])])
		if not parents.is_empty():
			detail += "\n" + tr("ui.market.trace.inputs") % ", ".join(parents)
		var sales := PackedStringArray()
		for sale: Dictionary in lot.get("sales", []):
			sales.append("#%d ×%d" % [int(sale["listing"]), int(sale["quantity"])])
		if not sales.is_empty():
			detail += "\n" + tr("ui.market.trace.sales") % ", ".join(sales)
		_row_info(_row(_trace_rows, lot), name, detail)
	_trace_dialog.popup_centered(Vector2i(502, 236))


func _action(path: String, data: Variant, success: String, base: String = API, tab: int = 2) -> void:
	if _busy:
		return
	_busy = true
	_render_sell()
	var result := await _remote.call_api(HTTPClient.METHOD_POST, base + path, data)
	_busy = false
	await _refresh()
	if result.get("status") in [200, 201]:
		_notice.text = tr(success)
		_tabs.current_tab = tab
	else:
		var code: String = result.get("response", {}).get("code", "")
		var key := "ui.market.error." + code
		_notice.text = tr(key) if tr(key) != key else tr("ui.market.failed")


func _hours_left(lot: Dictionary) -> int:
	var seconds := maxi(0, int(lot["expires_at"]) - int(_view.get("now", 0)))
	return ceili(float(seconds) / 3600)


static func _amount(minor: int) -> String:
	var whole := minor / MINOR_PER_LD
	var rest := "%06d" % (minor % MINOR_PER_LD)
	while rest.length() > 2 and rest.ends_with("0"):
		rest = rest.left(-1)
	return _local_decimal("%d.%s" % [whole, rest])


static func _local_decimal(value: String) -> String:
	var shown := value
	if not shown.contains("."):
		shown += ".00"
	elif shown.get_slice(".", 1).length() == 1:
		shown += "0"
	return shown.replace(".", ",") if TranslationServer.get_locale().begins_with("vi") else shown


func _tab(title: String) -> VBoxContainer:
	var page := VBoxContainer.new()
	_tabs.add_child(page)
	_tabs.set_tab_title(_tabs.get_tab_count() - 1, tr(title))
	return page


func _scroll(page: Node, rows: VBoxContainer) -> void:
	var scroll := ScrollContainer.new()
	scroll.size_flags_vertical = Control.SIZE_EXPAND_FILL
	scroll.horizontal_scroll_mode = ScrollContainer.SCROLL_MODE_DISABLED
	page.add_child(scroll)
	rows.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	scroll.add_child(rows)


func _row(rows: VBoxContainer, lot: Dictionary) -> HBoxContainer:
	var panel := PanelContainer.new()
	rows.add_child(panel)
	var row := HBoxContainer.new()
	row.add_theme_constant_override("separation", 8)
	panel.add_child(row)
	var icon := TextureRect.new()
	icon.custom_minimum_size = Vector2(36, 36)
	icon.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	icon.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_CENTERED
	icon.texture = _item_icon(str(lot["item"]))
	row.add_child(icon)
	return row


func _item_icon(id: String) -> Texture2D:
	var texture := UiArt.item_icon(id)
	return texture if texture != null else UiArt.item_icon("forge_s03")


func _row_info(row: HBoxContainer, title: String, detail: String) -> void:
	var column := VBoxContainer.new()
	column.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	row.add_child(column)
	column.add_child(_label(title))
	var description := _label(detail)
	description.modulate = Color("#c4b9a1")
	description.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	column.add_child(description)


func _clear(parent: Node) -> void:
	for child: Node in parent.get_children():
		parent.remove_child(child)
		child.queue_free()


func _label(value: String) -> Label:
	var label := Label.new()
	label.text = value
	return label


func _button(value: String, action: Callable) -> Button:
	var button := Button.new()
	button.text = value
	button.pressed.connect(action)
	return button
