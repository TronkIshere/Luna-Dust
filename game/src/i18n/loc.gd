class_name Localization
extends Node
## EN/VI text (#287, D-42). Every player-facing string comes from a `luna-strings-v1` table keyed by a stable ID:
## client UI `ui.<screen>.<name>`, content packs `<pack>:<area>.<name>` (ADR-04 part 2). Tables load into Godot
## Translations, so a Control whose text is an ID shows it translated and follows a language switch at once;
## code that formats text uses `tr(id) % args` and re-renders on NOTIFICATION_TRANSLATION_CHANGED.
## English is the default; the choice persists in user://settings.cfg [general] language. "Luna Dust" is never translated.

const LANGUAGES := {"en": "English", "vi": "Tiếng Việt"}
const DEFAULT := "en"
const TITLE := "Luna Dust"
const FORMAT := "luna-strings-v1"
const TABLES_DIR := "res://i18n"
const CLASS_NAMES := {
	"knight": "Knight", "knight_heavy": "Heavy Knight", "rogue": "Rogue",
	"barber": "Barber-Surgeon", "barber_surgeon": "Barber-Surgeon",
	"dustreader": "Dustreader", "priestess": "Priestess", "awakened": "Awakened",
}
const SETTINGS_PATH := "user://settings.cfg"   # the default of GameSettings.file_path(), which tests redirect

var _translations: Dictionary = {}  # locale -> Translation
var _strings: Dictionary = {}        # locale -> {id: text}


func _ready() -> void:
	for file: String in DirAccess.get_files_at(TABLES_DIR):
		if file.ends_with(".json") and not file.ends_with(".boxes.json"):  # <pack>.<locale>.json
			var error := load_table(TABLES_DIR.path_join(file))
			if error != OK:
				push_error("Could not load string table %s (%s)" % [file, error_string(error)])
	set_language(saved_language(), false)


## Adds one table (client or content pack) to the translations. Rejects a wrong format, an unknown locale or a bad ID.
func load_table(path: String) -> Error:
	var parsed: Variant = JSON.parse_string(FileAccess.get_file_as_string(path))
	if not parsed is Dictionary or parsed.get("format") != FORMAT or not parsed.get("strings") is Dictionary:
		return ERR_PARSE_ERROR
	var locale := str(parsed.get("locale", ""))
	if not LANGUAGES.has(locale):
		return ERR_INVALID_DATA
	if not _translations.has(locale):
		var translation := Translation.new()
		translation.locale = locale
		TranslationServer.add_translation(translation)
		_translations[locale] = translation
		_strings[locale] = {}
	for id: String in parsed["strings"]:
		if not is_valid_id(id):
			return ERR_INVALID_DATA
		_translations[locale].add_message(id, str(parsed["strings"][id]))
		_strings[locale][id] = str(parsed["strings"][id])
	return OK


static func is_valid_id(id: String) -> bool:
	var rx := RegEx.create_from_string("^(ui|[a-z][a-z0-9_]*:)[a-z0-9_.]*[a-z0-9_]$")
	return rx.search(id) != null and (id.begins_with("ui.") or id.contains(":"))


## Static, so scenes do not depend on the autoload being registered (tests run scenes with --script).
static func set_language(code: String, persist := true) -> void:
	if not LANGUAGES.has(code):
		code = DEFAULT
	TranslationServer.set_locale(code)
	if persist:
		var saved := ConfigFile.new()
		saved.load(GameSettings.file_path())  # keep the other settings
		saved.set_value("general", "language", code)
		if saved.save(GameSettings.file_path()) != OK:
			push_warning("Could not save the language to " + GameSettings.file_path())


static func language() -> String:
	return TranslationServer.get_locale().substr(0, 2)


static func saved_language() -> String:
	var saved := ConfigFile.new()
	if saved.load(GameSettings.file_path()) != OK:
		return DEFAULT
	return str(saved.get_value("general", "language", DEFAULT))


## A content ID shown to the player: its core-pack name (`core:<id>`), a numbered ID as name + number
## ("knight_2" -> "Knight 2"), or, for an ID no table names yet, the ID made readable.
static func class_title(id: String) -> String:
	var colon := id.find(":")
	var local := id.substr(colon + 1) if colon > 0 and id.left(colon).is_valid_int() else id
	local = local.trim_prefix("core:").trim_prefix("canto1:")
	var suffix := local.get_slice("_", local.get_slice_count("_") - 1)
	var role := local.trim_suffix("_" + suffix) if suffix.is_valid_int() or suffix in ["r1", "r2"] else local
	return CLASS_NAMES.get(role, "")


static func display(id: String) -> String:
	var class_name_text := class_title(id)
	if not class_name_text.is_empty():
		return class_name_text
	var key := id.trim_prefix("core:")
	var named := _content_name(key)
	if not named.is_empty():
		return named
	var numbered := RegEx.create_from_string("^(.+)_([0-9]+)$").search(key)
	if numbered != null:
		var base := _content_name(numbered.get_string(1))
		if not base.is_empty():
			return base + " " + numbered.get_string(2)
	return key.trim_prefix("canto1:").replace("_", " ").replace("-", " ").capitalize()


static func _content_name(id: String) -> String:
	if ":" in id:
		var exact := TranslationServer.translate(id)
		if exact != id:
			return exact
	var bare := id.trim_prefix("canto1:")
	if bare != id:
		for key: String in ["canto1:item." + bare + ".name", "canto1:enemy." + bare + ".name"]:
			var translated := TranslationServer.translate(key)
			if translated != key:
				return translated
	var key := "core:" + bare
	var translated := TranslationServer.translate(key)
	return translated if translated != key else ""


## The text of an ID in a locale, or "" when the table lacks it (tests and tools).
func text(id: String, locale: String) -> String:
	return _strings.get(locale, {}).get(id, "")


func ids(locale: String) -> Array:
	return _strings.get(locale, {}).keys()
