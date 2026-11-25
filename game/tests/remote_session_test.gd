extends SceneTree
## RemoteSession against a running backend (local staging). Needs LUNA_BACKEND_URL; run by scripts/ci/validate_local.py.

var failures := 0
var url := OS.get_environment("LUNA_BACKEND_URL")


func _initialize() -> void:
	_run.call_deferred()


func _run() -> void:
	if url.is_empty():
		push_error("LUNA_BACKEND_URL is not set.")
		quit(1)
		return

	var offline := RemoteSession.new(url, "/test/commands")
	check(await offline.exchange({}) == {"transport_error": "session_not_attached"}, "Unattached session is explicit")
	root.add_child(offline)
	check(await offline.exchange({}) == {"transport_error": "not_logged_in"}, "A call before login is explicit")
	var bad_path := RemoteSession.new(url, "no-slash")
	root.add_child(bad_path)
	check(await bad_path.exchange({}) == {"transport_error": "invalid_endpoint"}, "Invalid path is explicit")

	# Sign up and sign in through the login screen.
	var session := RemoteSession.new(url, "/test/commands")
	root.add_child(session)
	var screen := LoginScreen.new(session)
	root.add_child(screen)
	var email := "%s@example.test" % Crypto.new().generate_random_bytes(8).hex_encode()
	screen.email.text = email
	screen.password.text = "correct horse battery"
	await screen.submit(true)
	check(session.is_logged_in(), "Sign-up and sign-in through the login screen")
	screen.password.text = "wrong password!!"
	await screen.submit(false)
	check(screen.status.text == LoginScreen.MESSAGES["invalid_credentials"], "Wrong password shows the documented message")
	screen.password.text = "short"
	await screen.submit(true)
	check(screen.status.text == LoginScreen.MESSAGES["invalid_request"], "Invalid sign-up shows the documented message")

	var first := await session.exchange({"seq": 1})
	check(first.get("status") == 200 and first["response"].get("seq") == "1", "Command 1 is applied")

	# Expired access token: refreshed once, transparently, and the call succeeds.
	session._access = "expired.or.tampered"
	var second := await session.exchange({"seq": 2})
	check(second.get("status") == 200 and second["response"].get("seq") == "2", "Transparent refresh on 401")

	# Response lost after commit: the client times out and retries with the same seq; one effect only.
	session.timeout_seconds = 1.0
	var lost := await session.call_api(HTTPClient.METHOD_POST, "/test/commands", {"seq": 3}, "X-Test-Drop-Response: 1")
	session.timeout_seconds = 5.0
	check(lost.get("status") == 200 and lost["response"].get("seq") == "3", "Lost response is recovered by retrying")
	var state := await session.call_api(HTTPClient.METHOD_GET, "/test/commands/state")
	check(state["response"].get("last_seq") == "3", "Retries applied the command once")

	# Forced disconnect: a new session (client restart) logs in, reads the committed state and resumes.
	var resumed := RemoteSession.new(url, "/test/commands")
	root.add_child(resumed)
	check(await resumed.login(email, "correct horse battery") == "", "Log in again after a disconnect")
	var committed := await resumed.call_api(HTTPClient.METHOD_GET, "/test/commands/state")
	var next := int(committed["response"]["last_seq"]) + 1
	check(next == 4, "Resume reads the last committed sequence")
	check((await resumed.exchange({"seq": next})).get("status") == 200, "Resume continues at last_seq + 1")
	var replay := await resumed.exchange({"seq": 2})
	check(replay.get("status") == 200 and replay["response"].get("seq") == "2", "A replayed seq returns its stored reply")
	var gap := await resumed.exchange({"seq": 9})
	check(gap.get("status") == 409 and gap["response"].get("code") == "seq_gap" and gap["response"].get("last_seq") == "4",
		"A sequence gap returns seq_gap with last_seq")

	# Both tokens unusable: the session ends explicitly.
	resumed._access = "bad"
	resumed._refresh = "bad"
	check(await resumed.exchange({"seq": 5}) == {"transport_error": "session_expired"}, "Failed refresh ends the session")

	# Server unreachable: retries, then an explicit error.
	var down := RemoteSession.new("http://127.0.0.1:1", "/test/commands")
	root.add_child(down)
	down._access = "x"
	check(await down.exchange({"seq": 1}) == {"transport_error": "unavailable"}, "Unreachable server is explicit after retries")

	print("Remote session: ", "PASS" if failures == 0 else "FAIL")
	quit(0 if failures == 0 else 1)


func check(passed: bool, description: String) -> void:
	print("PASS " if passed else "FAIL ", description)
	if not passed:
		failures += 1
