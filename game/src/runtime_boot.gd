extends Control
## The title screen (#299): key art on the detail layer, the main menu, the one-time playtest consent, Settings and
## Credits. It also starts the bundled rules runtime and keeps the QA command-line flags working.

signal menu_chosen(id: String)   # every menu path reports here first (tests listen)

@onready var _continue: Button = $Menu/Choices/Continue
@onready var _new_game: Button = $Menu/Choices/NewGame
@onready var _online: Button = $Menu/Choices/Online
@onready var _settings: Button = $Menu/Choices/Settings
@onready var _credits: Button = $Menu/Choices/Credits
@onready var _quit: Button = $Menu/Choices/Quit
@onready var _navigate: Button = $Dev/Navigate
@onready var _ranked: Button = $Dev/Ranked
@onready var _status: Label = $Status
@onready var _audio := CantoAudio.for_tree(get_tree())

## Tests set this to choose menu paths without leaving the scene.
var navigation_enabled := true
var _overlay: Control


func _ready() -> void:
	GameSettings.apply_all()
	_audio.place("title")
	DetailLayer.enter(get_tree())
	$Detail.scale = DetailLayer.world_scale(TitleBackdrop.ART_DENSITY)
	$Detail.texture_filter = DetailLayer.filter_for(get_tree())
	_continue.pressed.connect(_choose.bind("continue"))
	_new_game.pressed.connect(_choose.bind("new_game"))
	_online.pressed.connect(_choose.bind("online"))
	_settings.pressed.connect(_choose.bind("settings"))
	_credits.pressed.connect(_choose.bind("credits"))
	_quit.pressed.connect(_choose.bind("quit"))
	_navigate.pressed.connect(_try_local_log)
	_ranked.pressed.connect(_open_ranked)
	_quit.focus_neighbor_bottom = _quit.get_path_to(_continue)      # the menu wraps for keyboard and controller
	_continue.focus_neighbor_top = _continue.get_path_to(_quit)
	UiFocus.later(_online)
	if not OS.has_feature("editor"):
		_navigate.disabled = true
		_status.text = "ui.boot.starting_rules"
		_start.call_deferred()
	if not GameSettings.value("consent_asked") and not _automated():
		_ask_consent.call_deferred()


func _exit_tree() -> void:
	DetailLayer.exit(get_tree())


func _choose(id: String) -> void:
	_audio.play("ui/u02-confirm.wav")
	menu_chosen.emit(id)
	match id:
		"settings":
			_open_overlay(SettingsScreen.new(), _settings)
		"credits":
			_open_overlay(CreditsScreen.new(), _credits)
	if not navigation_enabled:
		return
	match id:
		"new_game":
			LaunchOptions.extra = PackedStringArray(["--canto-campaign"])
			_try_local_log()
			LoadingScreen.change_scene(get_tree(), "res://scenes/canto_campaign.tscn", "sanctuary")
		"continue":
			LaunchOptions.extra = PackedStringArray()
			_try_local_log()
			LoadingScreen.change_scene(get_tree(), "res://scenes/expedition.tscn", "sanctuary")
		"online":
			_try_local_log()
			LaunchOptions.extra = PackedStringArray(["--online=" + LaunchOptions.online_url()])
			LoadingScreen.change_scene(get_tree(), "res://scenes/expedition.tscn", "sanctuary")
		"quit":
			_audio.request_quit()


func _open_overlay(screen: Control, return_focus: Button) -> void:
	_overlay = screen
	screen.closed.connect(func() -> void: UiFocus.later(return_focus))
	add_child(screen)
	if screen is CreditsScreen:
		_audio.place("credits")
		screen.closed.connect(_audio.place.bind("title"))


func _ask_consent() -> void:
	var dialog := ConfirmPanel.make(self, "ui.consent.title", "ui.consent.body", "ui.consent.allow", "ui.consent.decline")
	dialog.confirmed.connect(_set_consent.bind(true))
	dialog.cancelled.connect(_set_consent.bind(false))


func _set_consent(allowed: bool) -> void:
	GameSettings.set_value("playtest_consent", allowed)
	GameSettings.set_value("consent_asked", true)
	UiFocus.later(_online)


func _automated() -> bool:
	for flag: String in OS.get_cmdline_user_args():
		if flag.begins_with("--p3-") or flag.begins_with("--ip1") or flag == "--runtime-smoke" or flag == "--canto-campaign" or flag.begins_with("--online"):
			return true
	return DisplayServer.get_name() == "headless"


func _start() -> void:
	if Array(OS.get_cmdline_user_args()).any(func(flag: String) -> bool: return flag.begins_with("--online=")):
		_start_online()
		return
	var started_at := Time.get_ticks_msec()
	var runtime := get_tree().root.get_node_or_null("LocalRulesRuntime") as LocalRuntime
	var error := ""
	if runtime == null:
		runtime = LocalRuntime.new()
		runtime.name = "LocalRulesRuntime"
		get_tree().root.add_child(runtime)
		error = await runtime.start(OS.get_executable_path().get_base_dir())
	if error.is_empty():
		var content := ContentPresentation.load_default()
		if content == null or content.content_hash != runtime.content_hash:
			error = "runtime_content_mismatch"
	if not error.is_empty():
		runtime.queue_free()
		_status.text = tr("ui.boot.rules_failed") % error
		if _expedition_auto_requested():
			print("P3 EXPEDITION FAIL runtime ", error)
			_audio.request_quit(2)
		if _ranked_auto_requested():
			print("P3 COMBAT FAIL runtime ", error)
			_audio.request_quit(2)
		if OS.get_cmdline_user_args().has("--runtime-smoke"):
			print("RUNTIME ERROR ", error)
			_audio.request_quit(2)
		return

	_status.text = ""
	_navigate.disabled = false
	_ranked.disabled = not FileAccess.file_exists(OS.get_executable_path().get_base_dir().path_join("contracts/v2/schema.json"))
	_continue.disabled = _ranked.disabled
	_new_game.disabled = _ranked.disabled
	if not _continue.disabled:
		_continue.grab_focus()
	for option: String in OS.get_cmdline_user_args():
		if option.begins_with("--p3-playtest-log="):
			_start_local_log(option.trim_prefix("--p3-playtest-log="))
	if _expedition_auto_requested():
		if _continue.disabled:
			print("P3 EXPEDITION FAIL missing v2 schema")
			_audio.request_quit(2)
		else:
			_open_expedition()
		return
	if _ranked_auto_requested():
		if _ranked.disabled:
			print("P3 COMBAT FAIL missing v2 schema")
			_audio.request_quit(2)
		else:
			_open_ranked()
		return
	if "--canto-campaign-test" in OS.get_cmdline_user_args():
		_new_game.pressed.emit()
		return
	if "--canto-campaign" in OS.get_cmdline_user_args():
		if SceneRouter.go_to("res://scenes/canto_campaign.tscn") != OK:
			get_tree().quit(2)
		return
	for flag in OS.get_cmdline_user_args():
		if flag.begins_with("--ip1="):
			for option in OS.get_cmdline_user_args():
				if option.begins_with("--ip1-playtest-log="):
					_start_local_log(option.trim_prefix("--ip1-playtest-log="))
			SceneRouter.go_to("res://scenes/slice_app.tscn")
			return
	if OS.get_cmdline_user_args().has("--runtime-smoke"):
		print("RUNTIME READY ", runtime.content_hash)
		print("RUNTIME STARTUP MS ", Time.get_ticks_msec() - started_at)
		_audio.request_quit()


## Online (OQ-40): the backend is the authority, so no local rules process is started.
func _start_online() -> void:
	_status.text = ""
	_navigate.disabled = false
	_ranked.disabled = true
	_continue.disabled = false
	_new_game.disabled = false
	for option: String in OS.get_cmdline_user_args():
		if option.begins_with("--p3-playtest-log="):
			_start_local_log(option.trim_prefix("--p3-playtest-log="))
	if _expedition_auto_requested():
		_open_expedition()


func _expedition_auto_requested() -> bool:
	for flag: String in OS.get_cmdline_user_args():
		if flag == "--p3-expedition" or flag.begins_with("--p3-expedition-test=") or flag.begins_with("--p3-loop-test=") \
				or flag.begins_with("--sanctuary-pair-test="):
			return true
	return false


## The automated (QA) path opens the play scene directly, without the loading screen.
func _open_expedition() -> void:
	_try_local_log()
	if SceneRouter.go_to("res://scenes/expedition.tscn") != OK:
		_status.text = "ui.boot.open_expedition_failed"
		if _expedition_auto_requested():
			print("P3 EXPEDITION FAIL could not open Expedition")
			_audio.request_quit(2)


func _ranked_auto_requested() -> bool:
	for flag: String in OS.get_cmdline_user_args():
		if flag.begins_with("--p3-combat="):
			return true
	return false


func _open_ranked() -> void:
	if SceneRouter.go_to("res://scenes/ranked_combat.tscn") != OK:
		_status.text = "ui.boot.open_combat_failed"
		if _ranked_auto_requested():
			print("P3 COMBAT FAIL could not open Ranked Combat")
			_audio.request_quit(2)


## The local playtest log runs only with the player's consent (Settings › Privacy) or a QA flag.
func _try_local_log() -> void:
	if GameSettings.value("playtest_consent"):
		_start_local_log("user://playtest")


func _start_local_log(directory: String) -> void:
	if not is_inside_tree():
		return
	var tree := get_tree()
	if tree.root.has_node("LocalPlaytestLog"):
		return
	var logger := PlaytestLog.new()
	logger.name = "LocalPlaytestLog"
	tree.root.add_child(logger)
	var result := logger.start(directory)
	if result != OK:
		logger.queue_free()
		push_warning("Could not open the local playtest log: %s" % error_string(result))
