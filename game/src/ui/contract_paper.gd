extends MarginContainer
## The same server-issued terms as the browser. All text remains selectable by keyboard scroll.
const PAPER := preload("res://assets/art/ui/controls/expedition_parchment.png")
const STYLE := preload("res://src/ui/combat_hud_style.gd")
const INK := Color("#332219")
const RUBRIC := Color("#732318")
const WALLS := {
	"canto1:root_mother": "ruins/boss_ossuary_well", "canto1:moonwatch_beast": "ruins/boss_moonwatch",
	"canto1:tide_eye_matriarch": "stages/boss_tide_matriarch", "canto1:tidewarden": "stages/boss_tidewarden_grotto"
}
const SWORD := preload("res://assets/art/items/individual/rusted_sword.png")
const TAG := preload("res://assets/art/items/individual/clean_bandage.png")
var _vi := false


func _draw() -> void:
	var frame := Rect2(Vector2.ZERO, size)
	draw_texture_rect_region(PAPER, frame, Rect2(Vector2(0, 145), Vector2(PAPER.get_width(), 563)))
	draw_line(Vector2(30, 52), Vector2(size.x - 30, 52), Color("#846442"))


func _line(parent: Control, value: String, ink := INK, px := 15) -> Label:
	var label := Label.new()
	label.auto_translate_mode = Node.AUTO_TRANSLATE_MODE_DISABLED
	label.text = value
	label.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	label.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	label.add_theme_color_override("font_color", ink)
	label.add_theme_font_override("font", STYLE.BODY_FONT)
	label.add_theme_font_size_override("font_size", px)
	parent.add_child(label)
	return label


func present(post: Dictionary) -> void:
	var terms: Dictionary = post["writ"]
	var rescue: bool = terms["type"] == "rescue"
	_vi = Localization.language() == "vi"
	for edge in ["left", "right", "top", "bottom"]:
		add_theme_constant_override("margin_" + edge, 36 if edge in ["left", "right"] else 13)
	var page := VBoxContainer.new()
	add_child(page)
	var header := HBoxContainer.new()
	header.custom_minimum_size.y = 39
	page.add_child(header)
	var seal := TextureRect.new()
	seal.custom_minimum_size = Vector2(32, 32)
	seal.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	seal.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_CENTERED
	seal.texture = TAG if rescue else SWORD
	seal.draw.connect(func() -> void:
		seal.draw_circle(seal.size / 2, 16, Color("#7f5229") if rescue else RUBRIC)
		seal.draw_arc(seal.size / 2, 13, 0, TAU, 18, Color("#c38656"))
		seal.draw_texture_rect(seal.texture, Rect2(seal.size / 2 - Vector2(12,12), Vector2(24,24)), false))
	header.add_child(seal)
	var titles := VBoxContainer.new()
	titles.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	header.add_child(titles)
	_line(titles, terms["publisher"] + "   /   " + terms["location"], RUBRIC, 14)
	_line(titles, post["title"], INK, 17)
	var deadline := str(terms["deadline"]).left(16).replace("T"," ") + " UTC"
	var expiry := _line(header, tr("ui.quest_board." + post["status"]) + "\n" + deadline, RUBRIC, 13)
	expiry.size_flags_horizontal = Control.SIZE_SHRINK_END
	expiry.custom_minimum_size.x = 138
	expiry.horizontal_alignment = HORIZONTAL_ALIGNMENT_RIGHT
	var body := HBoxContainer.new()
	body.add_theme_constant_override("separation", 18)
	page.add_child(body)
	var notes := VBoxContainer.new()
	notes.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	notes.add_theme_constant_override("separation",1)
	body.add_child(notes)
	var wall := TextureRect.new()
	wall.texture = load("res://assets/art/environment/" + str(WALLS[post["subject_id"]]) + "/combat/far_wall.png")
	wall.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	wall.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_COVERED
	wall.custom_minimum_size.y = 35
	notes.add_child(wall)
	_line(notes, post["body"], INK, 14)
	_line(notes, ("Bắt buộc   " if _vi else "Required   ") + terms["required"], RUBRIC, 14)
	_line(notes, ("Tùy chọn   " if _vi else "Optional   ") + terms["optional"], INK, 14)
	var facts := VBoxContainer.new()
	facts.custom_minimum_size.x = 202
	facts.add_theme_constant_override("separation",1)
	body.add_child(facts)
	_line(facts, ("Độ khó   " if _vi else "Difficulty   ") + terms["difficulty"], INK, 14)
	_line(facts, "Thời lượng   Chưa đo" if _vi else "Duration   Unmeasured", INK, 14)
	_line(facts, "Tối thiểu  1 người" if _vi else "Min.  1 player", INK, 14)
	_line(facts, "4 nhân vật sẵn sàng mỗi người" if _vi else "4 ready heroes per player", INK, 14)
	_line(facts, "Sống sót   Chưa đủ dữ liệu" if _vi else "Survival   Not enough data", INK, 14)
	_line(facts, ("Thưởng   %d vàng" if _vi else "Reward   %d gold") % terms["reward"], RUBRIC, 17)
	_line(facts,"◆  " + terms["hazard"], RUBRIC, 14)
	if post.has("previous"):
		var old: Dictionary = post["previous"]
		_line(page, ("%s  %d    →    %s  %d" % [old["hazard"],old["reward"],terms["hazard"],terms["reward"]]), RUBRIC)
