extends Control

@onready var _navigate: Button = $Center/Navigate
@onready var _status: Label = $Status


func _ready() -> void:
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
			SceneRouter.go_to("res://scenes/slice_app.tscn")
			return
	if OS.get_cmdline_user_args().has("--runtime-smoke"):
		print("RUNTIME READY ", runtime.content_hash)
		print("RUNTIME STARTUP MS ", Time.get_ticks_msec() - started_at)
		get_tree().quit()
