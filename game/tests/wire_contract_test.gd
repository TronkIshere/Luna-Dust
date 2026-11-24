extends SceneTree


func _initialize() -> void:
	_run.call_deferred()


func _run() -> void:
	var files := OS.get_cmdline_user_args()
	if files.size() != 4:
		push_error("Expected wire fixture and schema paths for v0, v1, and v2")
		quit(1)
		return
	var cases: Array = JSON.parse_string(FileAccess.get_file_as_string(files[0]))
	var v0 := WireContract.load_from(files[1])
	var v1 := WireContract.load_from(files[2])
	var v2 := WireContract.load_from(files[3])
	if v0 == null or v1 == null or v2 == null:
		push_error("Could not read contract schema")
		quit(1)
		return
	var opts := {"v0": v0, "v1": v1, "v2": v2}
	var count := 0
	for fixture: Dictionary in cases:
		var payload: Dictionary = fixture["value"]
		var request := str(payload["type"]).ends_with("_request")
		for version: String in opts:
			var validator: WireContract = opts[version]
			var accepted := validator.valid_request(payload) if request else validator.valid_response(payload)
			if accepted != fixture[version]:
				push_error("%s @ %s: expected %s, got %s" % [fixture["name"], version, fixture[version], accepted])
				quit(1)
				return
			count += 1
	print("PASS Godot contracts: %d version/fixture checks" % count)
	var session := LocalSession.new(9, "/command", v1)
	root.add_child(session)
	var result: Dictionary = await session.exchange({})
	if result.get("transport_error") != "invalid_contract_request":
		push_error("Local session failed to reject an invalid request before transport")
		quit(1)
		return
	print("PASS Godot validates wire contract before transport")
	quit()
