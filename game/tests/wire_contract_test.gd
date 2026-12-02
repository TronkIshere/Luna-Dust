extends SceneTree


func _initialize() -> void:
	_run.call_deferred()


func _run() -> void:
	var files := OS.get_cmdline_user_args()
	if files.size() != 2:
		push_error("Expected the wire fixture and the v2 schema path")
		quit(1)
		return
	var cases: Array = JSON.parse_string(FileAccess.get_file_as_string(files[0]))
	var v2 := WireContract.load_from(files[1])
	if v2 == null:
		push_error("Could not read contract schema")
		quit(1)
		return
	var count := 0
	for fixture: Dictionary in cases:
		var payload: Dictionary = fixture["value"]
		var request := str(payload["type"]).ends_with("_request")
		var accepted := v2.valid_request(payload) if request else v2.valid_response(payload)
		if accepted != fixture["v2"]:
			push_error("%s @ v2: expected %s, got %s" % [fixture["name"], fixture["v2"], accepted])
			quit(1)
			return
		count += 1
	print("PASS Godot contracts: %d fixture checks" % count)
	var session := LocalSession.new(9, "/ranked", v2)
	root.add_child(session)
	var result: Dictionary = await session.exchange({})
	if result.get("transport_error") != "invalid_contract_request":
		push_error("Local session failed to reject an invalid request before transport")
		quit(1)
		return
	print("PASS Godot validates wire contract before transport")
	quit()
