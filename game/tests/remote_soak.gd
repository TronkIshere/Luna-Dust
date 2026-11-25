extends SceneTree
## One online session for LUNA_SOAK_MINUTES (default 60): a command every 30 s with the real 15-minute access tokens.
## Records every transparent refresh. Needs LUNA_BACKEND_URL with luna.test-endpoints enabled (#92 AC 1).

func _initialize() -> void:
	_run.call_deferred()


func _run() -> void:
	var url := OS.get_environment("LUNA_BACKEND_URL")
	var minutes := float(OS.get_environment("LUNA_SOAK_MINUTES")) if OS.has_environment("LUNA_SOAK_MINUTES") else 60.0
	var session := RemoteSession.new(url, "/test/commands")
	root.add_child(session)
	var email := "soak-%s@example.test" % Crypto.new().generate_random_bytes(6).hex_encode()
	await session.register(email, "correct horse battery")
	if await session.login(email, "correct horse battery") != "":
		print("SOAK FAIL login")
		quit(1)
		return
	var started := Time.get_ticks_msec()
	var seq := 0
	var refreshes := 0
	var errors := 0
	while Time.get_ticks_msec() - started < minutes * 60_000.0:
		var before := session._access
		seq += 1
		var result := await session.exchange({"seq": seq})
		if result.get("status") != 200:
			errors += 1
			print("SOAK error at seq %d: %s" % [seq, result])
		if session._access != before:
			refreshes += 1
			print("SOAK %s refresh %d at %.1f min (seq %d)" % [Time.get_datetime_string_from_system(), refreshes,
				(Time.get_ticks_msec() - started) / 60000.0, seq])
		await create_timer(30.0).timeout
	var elapsed := (Time.get_ticks_msec() - started) / 60000.0
	print("SOAK RESULT %.1f min, %d commands, %d transparent refreshes, %d errors, logged in throughout: %s" % [
		elapsed, seq, refreshes, errors, session.is_logged_in()])
	quit(0 if errors == 0 and session.is_logged_in() else 1)
