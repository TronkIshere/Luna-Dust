extends SceneTree


func _initialize() -> void:
	_run.call_deferred()


func _run() -> void:
	var path := OS.get_cmdline_user_args()[0]
	var present := PlaytestLog.new()
	root.add_child(present)

	var marker := FileAccess.open(path.path_join("blocked"), FileAccess.WRITE)
	marker.store_line("A file cannot be a log directory")
	marker.close()
	var acceptable := present.start(path.path_join("blocked")) == ERR_CANT_CREATE

	var directory := path.path_join("active")
	acceptable = present.start(directory) == OK and acceptable
	acceptable = acceptable and present.start(directory) == ERR_ALREADY_IN_USE
	acceptable = acceptable and present.record("invalid_event", {}) == ERR_INVALID_DATA
	acceptable = acceptable and present.record("session_started", {"email": "private"}) == ERR_INVALID_DATA
	acceptable = acceptable and present.record("extraction_prompted", {"run": "run", "decision": "stairs"}) == OK
	acceptable = acceptable and present.record("extraction_decided",
		{"run": "run", "decision": "stairs", "elapsed_ms": -1, "choice": "extract"}) == ERR_INVALID_DATA
	acceptable = acceptable and present.record("extraction_decided",
		{"run": "run", "decision": "stairs", "elapsed_ms": 2800, "choice": "extract"}) == OK
	acceptable = acceptable and present.record("retreat", {"run": "run", "kind": "combat"}) == OK
	acceptable = acceptable and present.record("response",
		{"wants_to_continue": true, "recalled_character": "scout", "unfair_death": false}) == OK
	present.free()

	var files := DirAccess.get_files_at(directory)
	if files.size() != 1:
		quit(1)
		return
	var text := FileAccess.get_file_as_string(directory.path_join(files[0]))
	var lines := text.split("\n", false)
	var observed: Array[String] = []
	for line: String in lines:
		var row: Dictionary = JSON.parse_string(line)
		observed.append(row["event"])
	acceptable = acceptable and observed == [
		"session_started", "extraction_prompted", "extraction_decided", "retreat", "response", "session_ended"]
	print("Godot local playtest log: ", "PASS" if acceptable else "FAIL")
	quit(0 if acceptable else 1)
