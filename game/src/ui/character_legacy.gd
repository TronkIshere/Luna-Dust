extends PopupPanel
## Online, read-only snapshots of settled expeditions. Visibility is a separate, explicit write.
const STYLE := preload("res://src/ui/combat_hud_style.gd")
const PATH := "/coop/v1/legacy"
var remote: RemoteSession
var _selected := ""
var _rows := VBoxContainer.new()
var _nav := VBoxContainer.new()
var _serial := 0
var _saving := false


static func words(english: String, vietnamese: String) -> String:
	return vietnamese if TranslationServer.get_locale().begins_with("vi") else english


func _ready() -> void:
	add_theme_stylebox_override("panel", STYLE.plate(STYLE.INK, STYLE.EDGE))
	var page := VBoxContainer.new()
	add_child(page)
	var top := HBoxContainer.new()
	page.add_child(top)
	_line(top, words("Memories & Memorial", "Ký ức và Tưởng niệm"), true)
	_button(top, words("Close", "Đóng"), hide)
	var columns := HBoxContainer.new()
	columns.size_flags_vertical = Control.SIZE_EXPAND_FILL
	page.add_child(columns)
	for box in [_nav, _rows]:
		var scroll := ScrollContainer.new()
		scroll.horizontal_scroll_mode = ScrollContainer.SCROLL_MODE_DISABLED
		scroll.custom_minimum_size.x = 160 if box == _nav else 370
		columns.add_child(scroll)
		scroll.add_child(box)
		box.size_flags_horizontal = Control.SIZE_EXPAND_FILL


func _line(parent: Control, value: String, heading := false) -> void:
	var label := Label.new()
	label.text = value
	label.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	label.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	label.add_theme_font_override("font", STYLE.BODY_FONT)
	label.add_theme_font_size_override("font_size", 16)
	label.add_theme_color_override("font_color", STYLE.GOLD_TEXT if heading else STYLE.TEXT)
	parent.add_child(label)


func _button(parent: Control, value: String, action: Callable) -> void:
	var button := Button.new()
	button.text = value
	button.pressed.connect(action)
	parent.add_child(button)


func _clear() -> void:
	for box in [_nav, _rows]:
		for node in box.get_children():
			box.remove_child(node)
			node.queue_free()
		box.get_parent().scroll_vertical = 0


func open(member := "", owner := "") -> void:
	if remote == null or visible:
		return
	_serial += 1
	var serial := _serial
	_selected = member.get_slice(":", 1) if member.contains(":") else member
	_clear()
	_line(_rows, "…")
	popup_centered(Vector2i(560, 310))
	var result := await remote.call_api(HTTPClient.METHOD_GET, PATH if owner.is_empty() else PATH + "/" + owner)
	if visible and serial == _serial:
		_show_result(result)


func _show_result(result: Dictionary) -> void:
	_clear()
	if result.get("status") != 200:
		_line(_rows, words("Ledger unavailable", "Không thể mở sổ"))
		return
	var data: Dictionary = result["response"]
	if data.has("published"):
		_line(_nav, words("Shared pages", "Trang công khai"), true)
		if data["published"].is_empty():
			_line(_rows, words("No shared pages.", "Chưa có trang công khai."))
		for row: Dictionary in data["published"]:
			_line(_rows, Localization.display(row["role"]), true)
			_memory(row["kind"], row["entry"])
		return
	_draw_lives(data["characters"], _selected)


func _draw_lives(lives: Array, member: String) -> void:
	_clear()
	_selected = member
	var current: Dictionary = {}
	_line(_nav, words("Private ledger", "Sổ riêng"), true)
	for fallen in [false, true]:
		var first := true
		for life: Dictionary in lives:
			if life["milestones"].has("memorial") != fallen:
				continue
			if fallen and first:
				_line(_nav, words("Memorial", "Tưởng niệm"), true)
			first = false
			var id: String = life["member"]
			if _selected.is_empty():
				_selected = id
			if _selected == id:
				current = life
			_button(_nav, _name_of(id), _draw_lives.bind(lives, id))
	if not _selected.is_empty():
		_line(_rows, _name_of(_selected), true)
	if current.is_empty():
		_line(_rows, words("No completed journeys.", "Chưa có chuyến nào kết thúc."))
		return
	var stats: Dictionary = current["stats"]
	_line(_rows, words("Trips %d   Wins %d   Bosses %d   Rescues %d   Escapes %d",
			"Chuyến %d   Thắng %d   Boss %d   Cứu người %d   Thoát chết %d") % [
			stats["trips"], stats["victories"], stats["bosses"], stats["rescues"], stats["escapes"]])
	for kind: String in current["milestones"]:
		_memory(kind, current["milestones"][kind])
		var shared: bool = kind in current["shared"]
		_button(_rows, words("Make private", "Ngừng chia sẻ") if shared else words("Share this page", "Chia sẻ trang này"),
				_share.bind(kind, not shared))
	if not current["companions"].is_empty():
		_line(_rows, words("Fellow travellers", "Người từng đồng hành"), true)
		for peer: Dictionary in current["companions"]:
			var label := _name_of(peer["member"]) if peer.has("member") else words("Unnamed Wayfarer", "Lữ khách ẩn danh")
			_line(_rows, label + words("    Trips with a shared win  %d", "    Chuyến cùng thắng trận  %d") % peer["together"])
	_line(_rows, words("Recent expeditions", "Chuyến gần đây"), true)
	for trip: Dictionary in current["recent"]:
		var ending := words("Fallen", "Hy sinh") if trip["fallen"] else Localization.display(trip["ending"])
		_line(_rows, "%s   %s   %s" % [trip["at"].left(10), Localization.display(trip["route"]), ending])


func _name_of(id: String) -> String:
	return RankedArena.short_name(id) + "  #" + id.get_slice("_", id.count("_"))


func _memory(kind: String, entry: Dictionary) -> void:
	var titles := {"boss": words("First boss slain", "Lần đầu hạ thủ lĩnh"), "rescue": words("A life saved", "Cứu đồng đội"),
		"escape": words("A breath returned", "Thoát chết"), "memorial": words("Last resting place", "Nơi nằm lại")}
	if entry.get("stilled", false):
		titles["boss"] = words("First boss stilled", "Lần đầu xoa dịu thủ lĩnh")
	_line(_rows, titles[kind] + "    " + entry["at"].left(10), true)
	var facts := PackedStringArray()
	for key in ["route", "place", "cause"]:
		if not entry.get(key, "").is_empty():
			facts.append(Localization.display(entry[key]))
	_line(_rows, "   /   ".join(facts))


func _share(kind: String, show_page: bool) -> void:
	if _saving:
		return
	_saving = true
	var serial := _serial
	var result := await remote.call_api(HTTPClient.METHOD_POST, PATH + "/share",
			{"member": _selected, "kind": kind, "visible": show_page})
	_saving = false
	if visible and serial == _serial:
		_show_result(result)
