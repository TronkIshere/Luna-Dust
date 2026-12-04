class_name GameSettings
extends RefCounted
## Every player option (#299, spec §4.4 item 1 and §5.5). The Settings screen is the only place that changes them.
## Values persist in user://settings.cfg (the keys the slice already used are kept) and apply at once: global ones
## here (window, scale, audio, language, text size, controls), local ones by listeners on `GameSettings.bus.changed`.
## Static, like Localization, so test scripts that compile scenes before autoloads can use it.

const DEFAULT_PATH := "user://settings.cfg"
## key: [section, config key, default, allowed values (Array) or [min, max] range for floats, or null for bools]
const DEFS := {
	"window_mode": ["display", "window_mode", "windowed", ["windowed", "fullscreen"]],
	"scale": ["display", "scale", 3, [1, 2, 3, 4]],
	"brightness": ["display", "brightness", 1.0, [0.5, 1.5]],
	"master": ["audio", "master", 1.0, [0.0, 1.0]],
	"music": ["audio", "music", 0.8, [0.0, 1.0]],
	"sfx": ["audio", "sfx", 0.8, [0.0, 1.0]],
	"ambience": ["audio", "ambience", 0.7, [0.0, 1.0]],
	"language": ["general", "language", "en", ["en", "vi"]],
	"hints": ["gameplay", "hints", true, null],
	"closeups": ["motion", "closeups", true, null],
	"cinematic_intensity": ["motion", "cinematic_intensity", "full", ["full", "reduced"]],
	"shake": ["motion", "shake", true, null],
	"fast_combat": ["gameplay", "fast_combat", false, null],
	"reduced_combat_motion": ["accessibility", "reduced_combat_motion", false, null],
	"distortion_off": ["accessibility", "distortion_off", false, null],
	"flicker_reduction": ["accessibility", "flicker_reduction", false, null],
	"colorblind_icons": ["accessibility", "colorblind_icons", false, null],
	"text_size": ["accessibility", "text_size", "normal", ["normal", "large"]],
	"plain_warning": ["display", "plain_warning", false, null],
	"playtest_consent": ["privacy", "playtest_consent", false, null],
	"consent_asked": ["privacy", "consent_asked", false, null],
}
const BUSES := {"master": "Master", "music": "Music", "sfx": "SFX", "ambience": "Ambience"}
## Actions the player can rebind (Controls tab); ui_* also carry the default controller buttons.
const ACTIONS := ["walk_up", "walk_down", "walk_left", "walk_right", "walk_run", "strike", "ui_accept", "ui_cancel"]


## Shared state lives in Engine metadata, not static vars: Godot can unload and reload a script that nothing holds,
## which re-runs static initializers, and the change bus, the loaded values and the file must outlive that.
static var bus: SettingsBus:
	get: return _shared("luna_settings_bus", func() -> Variant: return SettingsBus.new())
static var _state: Dictionary:
	get: return _shared("luna_settings_state", func() -> Variant: return {"path": DEFAULT_PATH, "values": {}, "loaded": false, "defaults": {}})


static func _shared(key: String, make: Callable) -> Variant:
	if not Engine.has_meta(key):
		Engine.set_meta(key, make.call())
		# released when the tree shuts down, before scripts are torn down (an object left in Engine metadata past
		# that point crashes the exit)
		var tree := Engine.get_main_loop() as SceneTree
		if tree != null and not tree.root.tree_exiting.is_connected(_release):
			tree.root.tree_exiting.connect(_release, CONNECT_ONE_SHOT)
	return Engine.get_meta(key)


static func _release() -> void:
	for key in ["luna_settings_bus", "luna_settings_state"]:
		if Engine.has_meta(key):
			Engine.remove_meta(key)


## Where options are saved; tests point it at a scratch file so they never touch the player's settings.
static func file_path() -> String:
	return _state["path"]


static func value(key: String) -> Variant:
	_load()
	if key == "language":
		return Localization.language()
	return _state["values"].get(key, DEFS[key][2])


## Sets, validates, saves (unless persist is false: a command-line override for one session) and applies at once.
static func set_value(key: String, new_value: Variant, persist := true) -> void:
	_load()
	if not DEFS.has(key):
		push_error("Unknown setting " + key)
		return
	new_value = _valid(key, new_value)
	if key == "language":
		Localization.set_language(new_value, persist)
	_state["values"][key] = new_value
	if persist:
		_save()
	_apply(key)
	bus.changed.emit(key, new_value)


## Applies every global setting (called once at boot, after the window exists).
static func apply_all() -> void:
	_load()
	for key: String in DEFS:
		_apply(key)
	_apply_controls()


static func _valid(key: String, raw: Variant) -> Variant:
	var def: Array = DEFS[key]
	var allowed: Variant = def[3]
	if allowed == null:
		return bool(raw)
	if def[2] is float:
		return clampf(float(raw), allowed[0], allowed[1])
	if def[2] is int:
		return int(raw) if int(raw) in allowed else def[2]
	return raw if raw in allowed else def[2]


static func _load() -> void:
	if _state["loaded"]:
		return
	_state["loaded"] = true
	var file := ConfigFile.new()
	if file.load(file_path()) != OK:
		return
	for key: String in DEFS:
		var def: Array = DEFS[key]
		if key != "language" and file.has_section_key(def[0], def[1]):
			_state["values"][key] = _valid(key, file.get_value(def[0], def[1]))
	# the slice stored "impact flicker on"; the option is now "flicker reduction"
	if not file.has_section_key("accessibility", "flicker_reduction") and file.has_section_key("motion", "flicker"):
		_state["values"]["flicker_reduction"] = not bool(file.get_value("motion", "flicker"))


static func _save() -> void:
	var file := ConfigFile.new()
	file.load(file_path())  # keep keys owned elsewhere, such as [general] language and [controls]
	for key: String in _state["values"]:
		if key != "language":
			file.set_value(DEFS[key][0], DEFS[key][1], _state["values"][key])
	if file.save(file_path()) != OK:
		push_warning("Could not save settings to " + file_path())


## Forget the loaded values (tests use a fresh file; also lets a reset re-read the file).
static func reload() -> void:
	_state["loaded"] = false
	_state["values"].clear()


## Points the settings at another file and re-reads it (tests use a scratch file, never the player's).
static func use_file(file: String) -> void:
	_state["path"] = file
	reload()


static func _apply(key: String) -> void:
	var v: Variant = value(key)
	match key:
		"window_mode", "scale":
			var tree := Engine.get_main_loop() as SceneTree
			if tree == null or DisplayServer.get_name() == "headless":
				return
			var window := tree.root
			window.mode = Window.MODE_FULLSCREEN if value("window_mode") == "fullscreen" else Window.MODE_WINDOWED
			if window.mode == Window.MODE_WINDOWED:
				var available := Vector2(DisplayServer.screen_get_usable_rect(window.current_screen).size) - Vector2(24, 64)
				var layout := Vector2(window.content_scale_size)
				var fit := minf(available.x / layout.x, available.y / layout.y)
				window.size = Vector2i(layout * minf(float(value("scale")), maxf(fit, 1.0)))
		"master", "music", "sfx", "ambience":
			var index := AudioServer.get_bus_index(BUSES[key])
			if index >= 0:
				AudioServer.set_bus_volume_db(index, linear_to_db(maxf(float(v), 0.0001)))
				AudioServer.set_bus_mute(index, float(v) <= 0.0)
		"text_size":
			var theme := ThemeDB.get_project_theme()
			if theme != null:
				theme.default_font_size = 16 if v == "large" else 13


# ---- controls: rebinding stores one keyboard key and one controller button per action ------------------------------

static func binding(action: String) -> Dictionary:
	var out := {"key": null, "pad": null}
	if not InputMap.has_action(action):
		return out
	for event: InputEvent in InputMap.action_get_events(action):
		if event is InputEventKey and out["key"] == null:
			out["key"] = event
		elif event is InputEventJoypadButton and out["pad"] == null:
			out["pad"] = event
	return out


## Replaces the keyboard key (an InputEventKey) or the controller button (an InputEventJoypadButton) of an action.
static func rebind(action: String, event: InputEvent, persist := true) -> void:
	if not InputMap.has_action(action) or not (event is InputEventKey or event is InputEventJoypadButton):
		return
	_remember_defaults()
	for old: InputEvent in InputMap.action_get_events(action):
		if old.get_class() == event.get_class():
			InputMap.action_erase_event(action, old)
	var clean: InputEvent
	if event is InputEventKey:
		clean = InputEventKey.new()
		clean.physical_keycode = event.physical_keycode if event.physical_keycode != KEY_NONE else event.keycode
	else:
		clean = InputEventJoypadButton.new()
		clean.button_index = event.button_index
	InputMap.action_add_event(action, clean)
	if persist:
		var file := ConfigFile.new()
		file.load(file_path())
		var b := binding(action)
		file.set_value("controls", action + "_key", int(b["key"].physical_keycode) if b["key"] else -1)
		file.set_value("controls", action + "_pad", int(b["pad"].button_index) if b["pad"] else -1)
		file.save(file_path())
	bus.changed.emit("controls", action)


static func _remember_defaults() -> void:
	if _state["defaults"].is_empty():
		for action: String in ACTIONS:
			if InputMap.has_action(action):
				_state["defaults"][action] = InputMap.action_get_events(action).duplicate()


static func _apply_controls() -> void:
	var file := ConfigFile.new()
	if file.load(file_path()) != OK or not file.has_section("controls"):
		return
	for action: String in ACTIONS:
		var key := int(file.get_value("controls", action + "_key", -1))
		var pad := int(file.get_value("controls", action + "_pad", -1))
		if key >= 0:
			var k := InputEventKey.new()
			k.physical_keycode = key as Key
			rebind(action, k, false)
		if pad >= 0:
			var j := InputEventJoypadButton.new()
			j.button_index = pad as JoyButton
			rebind(action, j, false)


## A readable name for a binding: the key's label, or the controller button number.
static func event_name(event: InputEvent) -> String:
	if event is InputEventKey:
		return OS.get_keycode_string(event.physical_keycode if event.physical_keycode != KEY_NONE else event.keycode)
	if event is InputEventJoypadButton:
		return TranslationServer.translate("ui.settings.pad_button") % event.button_index
	return "—"
