extends SceneTree

var base_url: String
var session_id: String
var access: String
var refresh: String
var errors := 0

func _initialize() -> void:
	base_url = "http://127.0.0.1:" + OS.get_cmdline_user_args()[0]
	call_deferred("run")

func http(path: String, headers: PackedStringArray = [], timeout := 2.0) -> Array:
	var request := HTTPRequest.new()
	root.add_child(request)
	request.timeout = timeout
	var all_headers: PackedStringArray = headers.duplicate()
	all_headers.append("X-Session: " + session_id)
	all_headers.append("Authorization: Bearer " + access)
	var started := request.request(base_url + path, all_headers, HTTPClient.METHOD_POST, "")
	if started != OK:
		request.queue_free()
		return [started, 0, {}]
	var result: Array = await request.request_completed
	request.queue_free()
	var json: Variant = JSON.parse_string(result[3].get_string_from_utf8()) if not result[3].is_empty() else {}
	return [result[0], result[1], json]

func check(condition: bool, message: String) -> bool:
	if not condition:
		printerr(message)
		quit(1)
	return condition

func validate_error(response: Array, code: String, retryable: bool) -> bool:
	var body: Variant = response[2]
	if not check(body is Dictionary and body.size() == 2 and body.get("code") is String
			and body.get("retryable") is bool and body.code == code and body.retryable == retryable,
			"Invalid error envelope: " + str(response)):
		return false
	errors += 1
	return true

func login() -> bool:
	var result := await http("/login")
	if not check(result[1] == 200, "Login failed: " + str(result)):
		return false
	session_id = result[2].session
	access = result[2].access
	refresh = result[2].refresh
	return true

func run() -> void:
	for trial in 100:
		if not await login():
			return
		var headers := PackedStringArray(["Idempotency-Key: action-1", "X-Drop: 1"])
		var timeout := await http("/apply", headers, 0.2)
		if not check(timeout[0] == HTTPRequest.RESULT_TIMEOUT, "Expected timeout: " + str(timeout)):
			return
		var retry := await http("/apply", headers)
		if not check(retry[1] == 200 and retry[2].steps == 1, "Retry changed effect count"):
			return
	print("response lost after apply: 100/100 retries, one effect per session")

	for trial in 20:
		if not await login():
			return
		var expiry := await http("/expire")
		if not check(expiry[1] == 200, "Could not expire token"):
			return
		if trial == 0:
			print("refresh trace: login 200, forced expiry 200")
		var headers := PackedStringArray(["Idempotency-Key: after-expiry"])
		var expired := await http("/apply", headers)
		if not check(expired[1] == 401, "Expected expiry: " + str(expired)):
			return
		if not validate_error(expired, "expired_access", true):
			return
		var token := await http("/refresh", ["X-Refresh: " + refresh])
		if not check(token[1] == 200, "Refresh failed"):
			return
		access = token[2].access
		var applied := await http("/apply", headers)
		if not check(applied[1] == 200 and applied[2].steps == 1, "Action failed after refresh"):
			return
		if trial == 0:
			print("refresh trace: action 401 expired_access, refresh 200, retried action 200, steps=1")
	print("access expiry: 20/20 transparent refreshes, no terminal client errors")

	var rng := RandomNumberGenerator.new()
	rng.seed = 11026
	for trial in 100:
		if not await login():
			return
		var steps := rng.randi_range(1, 4)
		for step in steps:
			var applied := await http("/apply", ["Idempotency-Key: step-" + str(step)])
			if not check(applied[1] == 200 and applied[2].steps == step + 1, "Steps do not match"):
				return
		var disconnected := await http("/resume", ["X-Drop: 1"])
		if not check(disconnected[0] != HTTPRequest.RESULT_SUCCESS and disconnected[1] == 0,
				"Expected socket disconnect"):
			return
		var resumed := await http("/resume")
		if not check(resumed[1] == 200 and resumed[2].steps == steps
				and resumed[2].hash == ("steps=" + str(steps)).sha256_text(), "Resume hash mismatch"):
			return
	print("forced disconnect: 100/100 resumed state hashes match, seed 11026")
	print("error schema: %d/%d HTTP errors match" % [errors, errors])
	quit(0)
