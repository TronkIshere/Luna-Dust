extends Control

@onready var _navigate: Button = $Center/Navigate
@onready var _status: Label = $Status
@onready var _playtest_opt_in: CheckButton = $PlaytestOptIn


func _ready() -> void:
	_navigate.pressed.connect(_try_local_log)
	if not OS.has_feature("editor"):
		_navigate.disabled = true
		_status.text = "Starting rules…"
		_start.call_deferred()


func _start() -> void:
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
		if OS.get_cmdline_user_args().has("--runtime-smoke"):
			print("RUNTIME ERROR ", error)
			get_tree().quit(2)
		return

	_status.text = ""
	_navigate.disabled = false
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
