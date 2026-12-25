class_name QuestBoard
extends Control

const FIXTURE := preload("res://src/ui/quest_board_fixture.gd")
const KINDS := ["all", "expedition", "recruitment", "event", "bounty", "notice"]
const PAPER := Color("#dfc59a")
const INK := Color("#39271c")

signal preparation_requested(selection: Dictionary)

var source: Variant = FIXTURE.new()
var remote: RemoteSession
var _view: Dictionary = {}
var _kind := "all"
var _paper_id := ""
var _detail_open := false
var _busy := false
var _generation := 0
var _elapsed := 0.0
var _checking := false
var _update_available := false
var _slide: Tween
var _filter := OptionButton.new()
var _status := Label.new()
var _page := Label.new()
var _grid := GridContainer.new()
var _list := VBoxContainer.new()
var _detail := ScrollContainer.new()
var _facts := VBoxContainer.new()
var _back: Button
var _prev: Button
var _next: Button
var _refresh: Button
var _cards: Dictionary = {}


func _ready() -> void:
	if is_instance_valid(remote):
		source = HostedQuestBoard.new(remote)
	size = Vector2(640, 360)
	var shade := ColorRect.new()
	shade.color = Color(0.08, 0.05, 0.04, 0.82)
	add_child(shade)
	shade.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	var frame := PanelContainer.new()
	frame.position = Vector2(24, 16)
	frame.size = Vector2(592, 328)
	frame.add_theme_stylebox_override("panel", _style(Color("#33251e"), Color("#896442"), 10))
	add_child(frame)
	frame.draw.connect(func() -> void:
		for y in range(42, int(frame.size.y) - 2, 28):
			frame.draw_line(Vector2(2, y), Vector2(frame.size.x - 2, y), Color("#503b2c")))
	var content := VBoxContainer.new()
	content.add_theme_constant_override("separation", 7)
	frame.add_child(content)
	var header := HBoxContainer.new()
	content.add_child(header)
	var heading := _label("ui.quest_board.title", true)
	heading.theme_type_variation = &"HeadingLabel"
	heading.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	header.add_child(heading)
	if source is FIXTURE:
		header.add_child(_label("ui.quest_board.preview", true))
	if source is HostedQuestBoard:
		header.add_child(_button("ui.quest_board.activity", _open_activity))
	header.add_child(_button("ui.quest_board.close", close_board))
	content.add_child(_status)
	content.add_child(_list)
	_list.size_flags_vertical = Control.SIZE_EXPAND_FILL
	var filters := HBoxContainer.new()
	_list.add_child(filters)
	filters.add_child(_label("ui.quest_board.filter", true))
	for kind: String in KINDS:
		_filter.add_item(tr("ui.quest_board." + kind))
	_filter.item_selected.connect(_set_filter)
	filters.add_child(_filter)
	_refresh = _button("ui.quest_board.refresh", _refresh_list)
	filters.add_child(_refresh)
	var slide_window := Control.new()
	slide_window.clip_contents = true
	slide_window.size_flags_vertical = Control.SIZE_EXPAND_FILL
	_list.add_child(slide_window)
	_grid.columns = 3
	_grid.add_theme_constant_override("h_separation", 8)
	_grid.add_theme_constant_override("v_separation", 8)
	slide_window.add_child(_grid)
	_grid.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	var navigation := HBoxContainer.new()
	_list.add_child(navigation)
	_prev = _button("ui.quest_board.previous", _turn.bind(-1))
	_next = _button("ui.quest_board.next", _turn.bind(1))
	navigation.add_child(_prev)
	navigation.add_child(_page)
	_page.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	_page.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	navigation.add_child(_next)
	content.add_child(_detail)
	_detail.size_flags_vertical = Control.SIZE_EXPAND_FILL
	_detail.horizontal_scroll_mode = ScrollContainer.SCROLL_MODE_DISABLED
	_detail.add_child(_facts)
	_facts.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	_back = _button("ui.common.back", _return_to_list)
	content.add_child(_back)
	hide()


func open_board() -> void:
	show()
	_kind = "all"
	for index in KINDS.size():
		_filter.set_item_text(index, tr("ui.quest_board." + KINDS[index]))
	_filter.select(0)
	_view = {}
	_paper_id = ""
	_elapsed = 0.0
	_return_to_list()
	_load_page()


func close_board() -> void:
	_generation += 1
	_busy = false
	hide()


func _input(event: InputEvent) -> void:
	if not is_visible_in_tree() or _filter.get_popup().visible:
		return
	if event.is_action_pressed("ui_cancel"):
		get_viewport().set_input_as_handled()
		if _detail_open:
			_return_to_list()
		else:
			close_board()
	elif not _detail_open and event is InputEventKey and event.pressed and not event.echo:
		match event.physical_keycode:
			KEY_LEFT, KEY_RIGHT:
				get_viewport().set_input_as_handled()
				_turn(-1 if event.physical_keycode == KEY_LEFT else 1)


func _process(delta: float) -> void:
	if not visible or _view.is_empty() or _busy or _checking:
		return
	_elapsed += delta
	if _elapsed >= 15.0:
		_elapsed = 0.0
		check_update()


func check_update() -> void:
	if _view.is_empty() or _checking:
		return
	_checking = true
	var generation := _generation
	var latest: Dictionary = await source.page(_kind, Localization.language(), "")
	_checking = false
	if visible and generation == _generation and latest.has("revision") and latest["revision"] != _view.get("revision"):
		_update_available = true
		_refresh.text = "ui.quest_board.new_posts"
		_refresh.show()


func _set_filter(index: int) -> void:
	_kind = KINDS[index]
	_paper_id = ""
	_load_page()


func _refresh_list() -> void:
	_paper_id = ""
	_load_page()


func _turn(direction: int) -> void:
	var cursor: Variant = _view.get("previous_cursor" if direction < 0 else "next_cursor")
	if not _busy and cursor is String:
		_paper_id = ""
		_load_page(cursor, direction)


func _load_page(cursor := "", direction := 0) -> void:
	_generation += 1
	var generation := _generation
	_busy = true
	if cursor.is_empty():
		_update_available = false
	_status.text = "ui.quest_board.loading"
	_status.show()
	_refresh.hide()
	_filter.disabled = true
	_prev.disabled = true
	_next.disabled = true
	for card: Button in _cards.values():
		card.disabled = true
	await get_tree().process_frame
	var response: Dictionary = await source.page(_kind, Localization.language(), cursor)
	if not visible or generation != _generation:
		return
	_busy = false
	_filter.disabled = false
	_view = response if response.get("posts") is Array else {}
	_render_page(direction)


func _render_page(direction: int) -> void:
	for child: Node in _grid.get_children():
		_grid.remove_child(child)
		child.queue_free()
	_cards.clear()
	var posts: Array = _view.get("posts", [])
	var total := int(_view.get("total", 0))
	_status.text = "ui.quest_board.unavailable" if _view.is_empty() else ("ui.quest_board.empty" if total == 0 else "")
	_status.visible = not _status.text.is_empty()
	_page.text = tr("ui.quest_board.page") % [int(_view.get("page", 1)), maxi(1, ceili(total / 6.0)), total]
	_refresh.text = "ui.quest_board.new_posts" if _update_available else "ui.quest_board.refresh"
	_refresh.visible = _view.is_empty() or _update_available
	_prev.disabled = _view.get("previous_cursor") == null
	_next.disabled = _view.get("next_cursor") == null
	for post: Dictionary in posts:
		var card := Button.new()
		var paper := PAPER
		if post["kind"] == "bounty":
			paper = Color("#d8ab8b")
		elif post["kind"] == "event":
			paper = Color("#cbd0a8")
		card.add_theme_stylebox_override("normal", _style(paper, Color("#896442"), 4))
		card.add_theme_stylebox_override("hover", _style(paper.lightened(0.16), Color("#896442"), 4))
		card.add_theme_stylebox_override("pressed", _style(paper.darkened(0.16), Color("#896442"), 4))
		for state: String in ["", "_hover", "_focus", "_pressed"]:
			card.add_theme_color_override("font" + state + "_color", INK)
		card.size_flags_horizontal = Control.SIZE_EXPAND_FILL
		card.custom_minimum_size = Vector2(0, 79)
		card.text_overrun_behavior = TextServer.OVERRUN_TRIM_ELLIPSIS
		card.alignment = HORIZONTAL_ALIGNMENT_LEFT
		card.auto_translate_mode = Node.AUTO_TRANSLATE_MODE_DISABLED
		var kind := tr("ui.quest_board." + str(post["kind"]))
		var summary := str(post["summary"]) if post["status"] == "open" else tr("ui.quest_board." + str(post["status"]))
		card.text = "%s\n%s\n%s" % [kind, post["title"], summary]
		card.tooltip_text = str(post["title"])
		card.pressed.connect(_read.bind(str(post["id"])))
		card.draw.connect(func() -> void:
			card.draw_rect(Rect2(floorf(card.size.x / 2.0) - 2.0, 6, 4, 4), Color("#74382f")))
		_grid.add_child(card)
		_cards[post["id"]] = card
	if is_instance_valid(_slide):
		_slide.kill()
	_grid.position.x = float(direction * 18)
	if direction != 0:
		_slide = create_tween()
		_slide.tween_property(_grid, "position:x", 0.0, 0.17)
	_focus_list()


func _read(id: String) -> void:
	if _busy:
		return
	_generation += 1
	var generation := _generation
	_paper_id = id
	_detail_open = true
	_detail.show()
	_list.hide()
	_back.show()
	_status.text = "ui.quest_board.loading"
	_status.show()
	UiFocus.later(_back)
	for child: Node in _facts.get_children():
		_facts.remove_child(child)
		child.queue_free()
	await get_tree().process_frame
	var post: Dictionary = await source.post(id, Localization.language())
	if not visible or generation != _generation:
		return
	if post.is_empty():
		_status.text = "ui.quest_board.unavailable"
		return
	_status.hide()
	if post.has("writ"):
		var sheet := preload("res://src/ui/contract_paper.gd").new()
		_facts.add_child(sheet)
		sheet.present(post)
	else:
		var heading := _label(str(post["title"]))
		heading.theme_type_variation = &"HeadingLabel"
		_facts.add_child(heading)
		_facts.add_child(_label(tr("ui.quest_board." + str(post["kind"])) + " · " + tr("ui.quest_board." + str(post["status"]))))
		_facts.add_child(_label(str(post["body"])))
		for fact: Dictionary in post["facts"]:
			_facts.add_child(_label("%s · %s" % [fact["label"], fact["value"]]))
	if source is HostedQuestBoard and post.get("kind") in ["event", "recruitment"]:
		var actions := QuestBoardActions.new()
		_facts.add_child(actions)
		actions.show_paper(source, post)
	if post.get("own_request", false):
		_facts.add_child(_label("Một đội khác sẽ đi tìm thẻ đồng." if Localization.language() == "vi" else "Another party must recover the tag."))
	elif source is HostedQuestBoard and post.get("kind") in ["expedition", "recruitment"] and post.get("status") in ["open", "full"]:
		var caption := "ui.quest_board.prepare"
		if post.has("previous"):
			caption = "Xác nhận lại" if Localization.language() == "vi" else "Reconfirm"
		_facts.add_child(_button(caption, _prepare_paper.bind(str(post["id"]), post.has("writ"))))
	_detail.scroll_vertical = 0


func _prepare_paper(id: String, issued := false) -> void:
	var generation := _generation
	if issued:
		var fresh: Dictionary = await source.post(id, Localization.language())
		if generation != _generation or not visible:
			return
		if fresh.get("id") != id or fresh.get("status") != "open":
			await _read(id)
			return
	var result: Dictionary = await source.request("/posts/" + id.uri_encode() + "/preparation")
	if not is_inside_tree() or not visible or generation != _generation:
		return
	if result.get("status") == 200:
		preparation_requested.emit(result["response"])
	else:
		var code: String = result.get("response", {}).get("code", "")
		_status.text = "ui.quest_board.party_required" if code == "board_party_required" else "ui.quest_board.paper_unavailable"
		_status.show()


func _open_activity() -> void:
	if _busy:
		return
	_generation += 1
	_detail_open = true
	_list.hide()
	_detail.show()
	_back.show()
	_status.hide()
	for child: Node in _facts.get_children():
		_facts.remove_child(child)
		child.queue_free()
	var actions := QuestBoardActions.new()
	_facts.add_child(actions)
	actions.show_activity(source)
	_detail.scroll_vertical = 0
	UiFocus.later(_back)

func _return_to_list() -> void:
	_generation += 1
	_detail_open = false
	_list.show()
	_detail.hide()
	_back.hide()
	_status.text = "ui.quest_board.unavailable" if _view.is_empty() else ("ui.quest_board.empty" if int(_view.get("total")) == 0 else "")
	_status.visible = not _status.text.is_empty()
	_focus_list()


func _focus_list() -> void:
	var target: Control = _cards.get(_paper_id, _filter)
	UiFocus.later(target)


func _button(label: String, action: Callable) -> Button:
	var button := Button.new()
	button.text = label
	button.pressed.connect(action)
	return button


func _label(value: String, localize := false) -> Label:
	var label := Label.new()
	label.text = value
	if not localize:
		label.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
		label.auto_translate_mode = Node.AUTO_TRANSLATE_MODE_DISABLED
	return label


func _style(fill: Color, border: Color, margin: float) -> StyleBoxFlat:
	var style := StyleBoxFlat.new()
	style.bg_color = fill
	style.border_color = border
	style.set_border_width_all(2)
	for side: int in [SIDE_LEFT, SIDE_TOP, SIDE_RIGHT, SIDE_BOTTOM]:
		style.set_content_margin(side, margin)
	return style
