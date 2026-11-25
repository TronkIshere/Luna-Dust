extends Control

@onready var _navigate: Button = $Center/Choices/Navigate
@onready var _ranked: Button = $Center/Choices/Ranked
@onready var _expedition: Button = $Center/Choices/Expedition
@onready var _status: Label = $Status
@onready var _playtest_opt_in: CheckButton = $PlaytestOptIn


func _ready() -> void:
	_navigate.pressed.connect(_try_local_log)
	_ranked.pressed.connect(_open_ranked)
	_expedition.pressed.connect(_open_expedition)
	if not OS.has_feature("editor"):
		_navigate.disabled = true
		_status.text = "Starting rules…"
		_start.call_deferred()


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
		_status.text = "Could not start the local rules engine (%s)." % error
		if _expedition_auto_requested():
			print("P3 EXPEDITION FAIL runtime ", error)
			get_tree().quit(2)
		if _ranked_auto_requested():
			print("P3 COMBAT FAIL runtime ", error)
			get_tree().quit(2)
		if OS.get_cmdline_user_args().has("--runtime-smoke"):
			print("RUNTIME ERROR ", error)
			get_tree().quit(2)
		return

	_status.text = ""
	_navigate.disabled = false
	_ranked.disabled = not FileAccess.file_exists(OS.get_executable_path().get_base_dir().path_join("contracts/v2/schema.json"))
	_expedition.disabled = _ranked.disabled
	for option: String in OS.get_cmdline_user_args():
		if option.begins_with("--p3-playtest-log="):
			_start_local_log(option.trim_prefix("--p3-playtest-log="))
	if _expedition_auto_requested():
		if _expedition.disabled:
			print("P3 EXPEDITION FAIL missing v2 schema")
			get_tree().quit(2)
		else:
			_open_expedition()
		return
	if _ranked_auto_requested():
		if _ranked.disabled:
			print("P3 COMBAT FAIL missing v2 schema")
			get_tree().quit(2)
		else:
			_open_ranked()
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
		get_tree().quit()


## Online (OQ-40): the backend is the authority, so no local rules process is started.
func _start_online() -> void:
	_status.text = ""
	_navigate.disabled = false
	_ranked.disabled = true
	_expedition.disabled = false
	for option: String in OS.get_cmdline_user_args():
		if option.begins_with("--p3-playtest-log="):
			_start_local_log(option.trim_prefix("--p3-playtest-log="))
	if _expedition_auto_requested():
		_open_expedition()


func _expedition_auto_requested() -> bool:
	for flag: String in OS.get_cmdline_user_args():
		if flag == "--p3-expedition" or flag.begins_with("--p3-expedition-test=") or flag.begins_with("--p3-loop-test="):
			return true
	return false


func _open_expedition() -> void:
	_try_local_log()
	if SceneRouter.go_to("res://scenes/expedition.tscn") != OK:
		_status.text = "Could not open the expedition."
		if _expedition_auto_requested():
			print("P3 EXPEDITION FAIL could not open Expedition")
			get_tree().quit(2)


func _ranked_auto_requested() -> bool:
	for flag: String in OS.get_cmdline_user_args():
		if flag.begins_with("--p3-combat="):
			return true
	return false


func _open_ranked() -> void:
	if SceneRouter.go_to("res://scenes/ranked_combat.tscn") != OK:
		_status.text = "Could not open Ranked Combat."
		if _ranked_auto_requested():
			print("P3 COMBAT FAIL could not open Ranked Combat")
			get_tree().quit(2)


func _try_local_log() -> void:
	if _playtest_opt_in.button_pressed:
		_start_local_log("user://playtest")


func _start_local_log(directory: String) -> void:
	if get_tree().root.has_node("LocalPlaytestLog"):
		return
	var logger := PlaytestLog.new()
	logger.name = "LocalPlaytestLog"
	get_tree().root.add_child(logger)
	var result := logger.start(directory)
	if result != OK:
		logger.queue_free()
		push_warning("Could not open the local playtest log: %s" % error_string(result))
