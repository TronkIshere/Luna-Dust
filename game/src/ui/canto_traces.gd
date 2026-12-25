extends BoxContainer
## A reader belongs to this viewport. Opening or closing it never sends a gameplay command.
const DATA := preload("res://assets/maps/canto_traces.json")
const LABELS := [["Low", "Thấp"], ["Moderate", "Vừa"], ["High", "Cao"], ["Certain", "Chắc chắn"]]
static var recorded := {}
var reader := PopupPanel.new()
var _profile := "local"
var _shift := -1
var _risk := -1
var _room := ""
var _warning := ""
var _band := ""
var _danger := false


func _init() -> void:
	add_child(reader)
	mouse_filter = MOUSE_FILTER_IGNORE
	alignment = BoxContainer.ALIGNMENT_CENTER


func _word(pair: Array) -> String:
	return pair[1 if TranslationServer.get_locale().begins_with("vi") else 0]


func _add(label: String, key: String) -> void:
	var button := Button.new()
	button.text = label
	button.add_theme_font_size_override("font_size", 12)
	button.pressed.connect(_open.bind(key))
	add_child(button)


func town() -> void:
	for key: String in DATA.data.town:
		_add(_word(DATA.data.traces[key].title), key)


func set_profile(account: String) -> void:
	_profile = account


func _archive() -> void:
	var keys: Array[String] = []
	for key: String in DATA.data.traces:
		if recorded.has(_profile + "/" + key):
			keys.append(key)
	if keys.is_empty():
		return
	var menu := MenuButton.new()
	menu.text = _word(["Notes", "Ghi chép"])
	menu.add_theme_font_size_override("font_size", 12)
	for key in keys:
		menu.get_popup().add_item(_word(DATA.data.traces[key].object))
	menu.get_popup().index_pressed.connect(func(index: int) -> void: _open(keys[index]))
	add_child(menu)


func _full_text(key: String) -> String:
	var book := "dialogue_sanctuary" if key in DATA.data.town else "dialogue_regions"
	var doc: Variant = CantoMap.pack_file("narrative/" + book + ".json")
	if doc is Dictionary:
		for page: Dictionary in doc.get("dialogues", []):
			if page.id != "canto1:dlg_" + key:
				continue
			var lines := PackedStringArray()
			for line: Dictionary in page.lines:
				if line.has("text"):
					lines.append(tr(line.text))
			return "\n\n".join(lines)
	return ""


func _open(key: String, first := false) -> void:
	if reader.visible:
		return
	for node in reader.get_children():
		reader.remove_child(node)
		node.queue_free()
	var entry: Dictionary = DATA.data.traces[key]
	recorded[_profile + "/" + key] = true
	var body := VBoxContainer.new()
	reader.add_child(body)
	var heading := Label.new()
	heading.text = _word(entry.title) + "   /   " + _word(entry.object)
	heading.modulate = Color("#d4b578")
	heading.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	body.add_child(heading)
	if entry.has("family"):
		var frames := SpriteFrames.new()
		CantoBossArt.add_poses(frames, "canto1:" + str(entry.art))
		var art := TextureRect.new()
		art.texture = frames.get_frame_texture(CantoBossArt.idle(1), 0)
		art.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
		art.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_CENTERED
		art.custom_minimum_size = Vector2(140, 100)
		body.add_child(art)
	var quote := "canto1:boss.%s.intro" % entry.art if entry.has("family") else "canto1:dlg.%s.%s" % [key, entry.quote]
	var page := Label.new()
	page.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	page.custom_minimum_size.x = 440
	page.add_theme_font_size_override("font_size", 14)
	page.text = _word(entry.inscription) + "\n\n" + tr(quote)
	body.add_child(page)
	var full := _full_text(key)
	if not full.is_empty():
		var read := Button.new()
		read.text = _word(["Read the full account", "Đọc lời kể đầy đủ"])
		read.pressed.connect(func() -> void:
			for part in body.get_children():
				if part is TextureRect or part == page or part == read:
					part.hide()
			var text := RichTextLabel.new()
			text.custom_minimum_size = Vector2(440, 188)
			text.text = full
			body.add_child(text)
			body.move_child(text, 1)
			reader.reset_size()
			reader.popup_centered()
		)
		body.add_child(read)
	var done := Button.new()
	done.text = _word(["Skip   Esc", "Bỏ qua   Esc"] if first else ["Close   Esc", "Đóng   Esc"])
	done.pressed.connect(reader.hide)
	body.add_child(done)
	reader.reset_size()
	reader.popup_centered()
	done.grab_focus()


func present(view: Dictionary, account: String, audio: CantoAudio) -> void:
	_profile = account
	var data: Dictionary = view.get("expedition", {})
	var family := str(data.get("room_template", "")).trim_prefix("canto1:").get_slice(".", 0)
	var room := str(view.get("room_id", ""))
	var boss := ""
	var clue := ""
	for key: String in DATA.data.traces:
		var row: Dictionary = DATA.data.traces[key]
		if row.get("family") == family or row.get("stage") == family:
			boss = key
		if row.get("room") == family + "." + room:
			clue = key
	if boss.is_empty():
		hide()
		return
	var entry: Dictionary = DATA.data.traces[boss]
	var actions: Array = data.get("actions", [])
	var danger: bool = data.get("feature") in ["trap", "encounter"]
	var shift := int(data.get("ossuary_shift", -1))
	var band := str(data.get("light_band", ""))
	var risk := 2 if room in entry.high else 1 if room in entry.medium else 0
	if room == "b1" or entry.stage == family:
		risk = 3 if "approach" in actions or data.get("well", {}).has("boss") or data.get("feature") == "encounter" else -1
	elif room in ["b2", "v1", "x1", "x2", "r1", "r2", "h_return", "h1_flood"]:
		risk = -1
	var changed := shift >= 0 and _shift >= 0 and shift != _shift
	var alert := ""
	if changed:
		alert = _word(["Passages shifted", "Lối đi vừa đổi"])
	elif room == _room and danger and not _danger:
		alert = _word(["Movement nearby", "Có động tĩnh"])
	elif band == "pitch" and _band not in ["pitch", ""]:
		alert = _word(["Lantern nearly out", "Đèn sắp tắt"])
	if audio != null and (not alert.is_empty() or (risk >= 2 and risk != _risk)):
		audio.play("library/a05-surge.wav" if changed else "special/s15-oculus-dark.wav", -16.0)
	if room != _room or band != _band or (_danger and not danger):
		_warning = ""
	if not alert.is_empty():
		_warning = alert
	_band = band
	_shift = shift
	_danger = danger
	_room = room
	_risk = risk
	for child in get_children():
		if child != reader:
			remove_child(child)
			child.queue_free()
	var label := Label.new()
	label.add_theme_font_size_override("font_size", 12)
	label.add_theme_constant_override("outline_size", 4)
	label.modulate = Color("#f5bb80" if risk >= 2 or not _warning.is_empty() else "#d4c8ad")
	label.text = ("Boss   " + _word(LABELS[risk]) if risk >= 0 else "") + "  " + _warning
	if "avoid" in actions:
		label.text += _word(["  Can bypass", "  Có thể đi vòng"])
	add_child(label)
	if risk == 3:
		clue = boss
	if not clue.is_empty():
		_add(_word(DATA.data.traces[clue].object), clue)
	_archive()
	show()
	if risk == 3 and not recorded.has(account + "/" + boss):
		_open(boss, true)
