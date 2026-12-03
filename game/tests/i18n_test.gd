extends SceneTree
## #287 P6-LOC-01: Vietnamese and Latin-1 glyph coverage of the body and heading fonts, no string overflowing its box
## in either language, a runtime language switch that changes the visible text without a restart, and the title
## "Luna Dust" shown in English in both languages.

const VI := "aàảãáạăằẳẵắặâầẩẫấậeèẻẽéẹêềểễếệiìỉĩíịoòỏõóọôồổỗốộơờởỡớợuùủũúụưừửữứựyỳỷỹýỵđ"
const FONTS := {
	"body": ["res://assets/fonts/body_readable.tres", 13],
	"combat": ["res://assets/fonts/body_readable.tres", 14],
	"heading": ["res://assets/fonts/heading_16.tres", 16],
	"title": ["res://assets/fonts/heading_16.tres", 24],
}
const GLYPH_FONTS := {"body": "res://assets/fonts/body_readable.tres", "heading": "res://assets/fonts/heading_16.tres"}
const SCENES := ["res://scenes/boot.tscn", "res://scenes/ui/combat_hud.tscn",
	"res://scenes/ui/exploration_hud.tscn", "res://scenes/ui/ranked_combat_hud.tscn", "res://scenes/ui/sanctuary_screen.tscn",
	"res://scenes/ui/stress_presentation.tscn"]

var _loc: Node


func _initialize() -> void:
	_run.call_deferred()


func _run() -> void:
	_loc = root.get_node_or_null("Loc")
	if _loc == null:
		_loc = load("res://src/i18n/loc.gd").new()
		_loc.name = "Loc"
		root.add_child(_loc)
	var good := _coverage()
	good = _overflow() and good
	good = _enemy_names() and good
	good = await _switch() and good
	good = await _sanctuary_tabs() and good
	_loc.set_language("en", false)
	print("Godot i18n: ", "PASS" if good else "FAIL")
	CantoAudio.for_tree(self).request_quit(0 if good else 1)


func _enemy_names() -> bool:
	var good := true
	var count := 0
	_loc.set_language("vi", false)
	for key: String in _loc.ids("en"):
		if not key.begins_with("canto1:enemy.") or not key.ends_with(".name"):
			continue
		var id := key.substr("canto1:enemy.".length()).trim_suffix(".name")
		var expected: String = _loc.text(key, "en")
		var actual := RankedArena.short_name("foe_canto1:" + id + "_2")
		if actual != expected + " 2":
			print("FAIL enemy name in VI ", actual, " should match ", expected)
			good = false
		count += 1
	print("Enemy names in Vietnamese UI: ", count, " checked against English")
	return count > 0 and good


func _letters() -> String:
	var letters := VI + VI.to_upper()
	for c in range(0x21, 0x7f):
		letters += char(c)
	for c in range(0xa1, 0x100):
		if c != 0xad:  # soft hyphen has no glyph by design
			letters += char(c)
	return letters


## Every Vietnamese precomposed letter (134) and printable Latin-1 has a glyph in both fonts.
func _coverage() -> bool:
	var good := true
	var letters := _letters()
	for key: String in GLYPH_FONTS:
		var font: Font = load(GLYPH_FONTS[key])
		var missing := ""
		for i in letters.length():
			if not font.has_char(letters.unicode_at(i)):
				missing += letters[i]
		if not missing.is_empty():
			print("FAIL %s font lacks glyphs: %s" % [key, missing])
			good = false
	print("glyph coverage: %d letters checked in %d fonts" % [letters.length(), GLYPH_FONTS.size()])
	return good


func _sample(text: String, box: Dictionary) -> String:
	var args: Array = box.get("args", [])
	var sample := text
	var i := 0
	var rx := RegEx.create_from_string("%[-0-9.]*[sdif]")
	var m := rx.search(sample)
	while m != null:
		var value: String = str(args[i]) if i < args.size() else ("888" if m.get_string().ends_with("d") else "Wwwwwwww")
		sample = sample.substr(0, m.get_start()) + value + sample.substr(m.get_end())
		i += 1
		m = rx.search(sample, m.get_start() + value.length())
	return sample


## Every string, in both languages, wraps inside its box (width and line count) at its font size; no word overflows.
func _overflow() -> bool:
	var boxes: Dictionary = JSON.parse_string(FileAccess.get_file_as_string("res://i18n/ui.boxes.json"))["boxes"]
	var good := true
	var checked := 0
	for locale: String in ["en", "vi"]:
		for id: String in _loc.ids(locale):
			if not id.begins_with("ui."):
				continue  # content names are measured inside the ui strings that show them (box "args")
			if not boxes.has(id):
				print("FAIL no box for ", id)
				good = false
				continue
			var box: Dictionary = boxes[id]
			var font_spec: Array = FONTS[box.get("font", "body")]
			var para := TextParagraph.new()
			para.break_flags = TextServer.BREAK_MANDATORY | TextServer.BREAK_WORD_BOUND
			para.width = float(box["w"])
			para.add_string(_sample(_loc.text(id, locale), box), load(font_spec[0]), font_spec[1])
			var widest := 0.0
			for line in para.get_line_count():
				widest = maxf(widest, para.get_line_width(line))
			checked += 1
			if para.get_line_count() > int(box["lines"]) or widest > float(box["w"]):
				print("FAIL overflow %s [%s]: %d lines (max %d), %d px wide (box %d): %s" % [id, locale,
					para.get_line_count(), int(box["lines"]), int(widest), int(box["w"]), _loc.text(id, locale)])
				good = false
	print("overflow: %d strings checked" % checked)
	return good


func _visible_texts(node: Node, out: Array) -> void:
	if node is CanvasItem and not node.is_visible_in_tree():
		return
	if node is Label or node is Button or node is RichTextLabel:
		var shown: String = node.text if node is RichTextLabel else node.atr(node.text)
		if not shown.strip_edges().is_empty():
			out.append([node.get_path(), shown])
	for child in node.get_children():
		_visible_texts(child, out)


## Switching to Vietnamese at runtime changes every visible text that has a Vietnamese form; nothing English remains.
func _shows_logo(scene: Node) -> bool:
	var logo := scene.find_child("Logo", true, false) as Node2D
	return logo != null and logo.is_visible_in_tree() and logo.get_node_or_null("Title") is Sprite2D


func _switch() -> bool:
	var english_only := {}
	for id: String in _loc.ids("en"):
		if _loc.text(id, "en") != _loc.text(id, "vi"):
			english_only[_loc.text(id, "en")] = id
	var good := true
	var title_seen := 0
	var title_seen_en := 0
	for path: String in SCENES:
		_loc.set_language("en", false)
		var scene: Node = load(path).instantiate()
		root.add_child(scene)
		await process_frame
		var before: Array = []
		_visible_texts(scene, before)
		_loc.set_language("vi", false)
		await process_frame
		var after: Array = []
		_visible_texts(scene, after)
		var changed := 0
		for entry: Array in before:
			if entry[1] == "Luna Dust":
				title_seen_en += 1
		if _shows_logo(scene):   # the title screen shows "Luna Dust" as the logo (#298/#299): an image, never translated
			title_seen_en += 1
			title_seen += 1
		for entry: Array in after:
			if english_only.has(entry[1]):
				print("FAIL still English after the switch: %s %s (%s)" % [entry[0], entry[1], english_only[entry[1]]])
				good = false
			if entry[1] == "Luna Dust":
				title_seen += 1
		for i in mini(before.size(), after.size()):
			if before[i][1] != after[i][1]:
				changed += 1
		print("%s: %d visible texts, %d changed to Vietnamese" % [path.get_file(), after.size(), changed])
		scene.queue_free()
		await process_frame
	if title_seen == 0 or title_seen_en == 0:
		print("FAIL the title Luna Dust is not shown in both languages (en %d, vi %d)" % [title_seen_en, title_seen])
		good = false
	return good


## #343: real tab titles, not only Label/Button text, must follow the locale in both directions.
func _sanctuary_tabs() -> bool:
	var good := true
	var cases := [
		["en", ["Sanctuary", "Prep", "Results", "Memorial"]],
		["vi", ["Thánh Địa", "Chuẩn bị", "Kết quả", "Tưởng niệm"]],
		["en", ["Sanctuary", "Prep", "Results", "Memorial"]],
	]
	_loc.set_language("en", false)
	var scene: Node = load("res://scenes/ui/sanctuary_screen.tscn").instantiate()
	root.add_child(scene)
	var tabs: TabContainer = scene.get_node("%Tabs")
	await process_frame
	tabs.current_tab = 2
	for entry: Array in cases:
		_loc.set_language(entry[0], false)
		await process_frame
		if tabs.get_tab_count() != 4 or tabs.current_tab != 2:
			print("FAIL Sanctuary tab count or selection changed during localization")
			good = false
		for index in mini(tabs.get_tab_count(), 4):
			if tabs.get_tab_title(index) != entry[1][index]:
				print("FAIL Sanctuary tab %d [%s]: %s" % [index, entry[0], tabs.get_tab_title(index)])
				good = false
	scene.queue_free()
	await process_frame
	_loc.set_language("vi", false)
	var initial: Node = load("res://scenes/ui/sanctuary_screen.tscn").instantiate()
	root.add_child(initial)
	await process_frame
	var initial_tabs: TabContainer = initial.get_node("%Tabs")
	if initial_tabs.get_tab_count() != 4:
		good = false
	for index in mini(initial_tabs.get_tab_count(), 4):
		if initial_tabs.get_tab_title(index) != cases[1][1][index]:
			print("FAIL Sanctuary initial Vietnamese tab ", index)
			good = false
	initial.queue_free()
	await process_frame
	_loc.set_language("en", false)
	return good
