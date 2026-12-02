extends PanelContainer
## A T15 form driven by the authenticated expedition session. Only a persisted response completes naming.

signal named(profile: Dictionary)

const PATH := "/sanctuary/guild"
const EMBLEMS := {
	"royal": [Color("#580808"), Color("#8C7A4A")],
	"aeloria": [Color("#C6C6BA"), Color("#8FA3A8")],
	"church": [Color("#121212"), Color("#D2D2C6")],
	"adventurers": [Color("#584838"), Color("#8A5A2B")],
	"earthfolk": [Color("#424242"), Color("#B5651D")],
	"ancients": [Color("#3E4A32"), Color("#B9B07A")],
	"fishfolk": [Color("#182828"), Color("#3FA9A0")],
	"blood_basin": [Color("#780808"), Color("#AEAEA2")],
	"mine_brothers": [Color("#4E4E42"), Color("#34352F")],
}
const ERRORS := {
	"guild_name_length": "ui.guild.invalid_length",
	"guild_name_characters": "ui.guild.invalid_characters",
	"guild_name_filtered": "ui.guild.filtered",
	"guild_name_taken": "ui.guild.taken",
	"guild_rename_cooldown": "ui.guild.cooldown",
	"guild_emblem_invalid": "ui.guild.invalid_emblem",
}

var _remote: RemoteSession
var _name := LineEdit.new()
var _emblem := OptionButton.new()
var _notice := Label.new()
var _save := Button.new()
var _busy := false


func _ready() -> void:
	theme = preload("res://assets/ui/panel_theme.tres")
	var fields := VBoxContainer.new()
	add_child(fields)
	var name_label := Label.new()
	name_label.text = "ui.guild.name"
	fields.add_child(name_label)
	_name.placeholder_text = "ui.guild.name_hint"
	_name.accessibility_name = tr("ui.guild.name")
	fields.add_child(_name)
	var emblem_label := Label.new()
	emblem_label.text = "ui.guild.emblem"
	fields.add_child(emblem_label)
	_emblem.accessibility_name = tr("ui.guild.emblem")
	fields.add_child(_emblem)
	for id: String in EMBLEMS:
		var colors: Array = EMBLEMS[id]
		var swatch := Image.create_empty(18, 12, false, Image.FORMAT_RGB8)
		swatch.fill(colors[0])
		swatch.fill_rect(Rect2i(11, 0, 7, 12), colors[1])
		_emblem.add_icon_item(ImageTexture.create_from_image(swatch), "ui.guild.emblem_" + id)
		_emblem.set_item_metadata(_emblem.item_count - 1, id)
	_emblem.select(0)
	_notice.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	fields.add_child(_notice)
	_save.text = "ui.guild.save"
	_save.pressed.connect(_save_profile)
	_name.text_submitted.connect(func(_entered: String) -> void: _save_profile())
	fields.add_child(_save)


func open(remote: RemoteSession) -> void:
	_remote = remote
	_save.disabled = remote == null or not remote.is_logged_in()
	if _save.disabled:
		_notice.text = "ui.guild.sign_in"
		return
	_busy = true
	_save.disabled = true
	var response := await _remote.call_api(HTTPClient.METHOD_GET, PATH)
	_busy = false
	_save.disabled = false
	if _accept(response):
		return
	if response.get("status") != 200:
		_notice.text = "ui.guild.unavailable"
	else:
		_notice.text = ""
	_name.grab_focus()


func _save_profile() -> void:
	if _busy or _save.disabled or _remote == null:
		return
	_busy = true
	_save.disabled = true
	var response := await _remote.call_api(HTTPClient.METHOD_PUT, PATH,
		{"name": _name.text, "emblem": _emblem.get_selected_metadata()})
	_busy = false
	_save.disabled = false
	if _accept(response):
		return
	var problem: Dictionary = response.get("response", {})
	_notice.text = ERRORS.get(problem.get("code", ""), "ui.guild.unavailable")
	_name.grab_focus()


func _accept(response: Dictionary) -> bool:
	var data: Dictionary = response.get("response", {})
	if response.get("status") != 200 or not data.get("named", false):
		return false
	if not data.get("name") is String or not EMBLEMS.has(data.get("emblem")):
		return false
	named.emit(data)
	return true
