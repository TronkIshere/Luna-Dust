class_name RemoteSession
extends GameSession
## Online adapter for the Java backend (ADR-09, ADR-11, R-4 REC-6). Tokens live in memory only.
## exchange() returns {"response": body, "status": code} for 2xx/4xx JSON, where 4xx bodies are problem+json with
## "code" and "retryable"; or {"transport_error": reason} once retries are exhausted. Reasons: invalid_endpoint,
## session_not_attached, not_logged_in, session_expired, unavailable, invalid_response.

const MAX_ATTEMPTS := 4
const BACKOFF_SECONDS := 0.25
const HOSTED_AUTH_TIMEOUT_SECONDS := 90.0

var base_url: String
var command_path: String
var timeout_seconds := 5.0
var _access := ""
var _refresh := ""
var _busy := false
var _pack_header := ""


func _init(url: String, path: String) -> void:
	base_url = url.trim_suffix("/")
	command_path = path
	_pack_header = installed_pack_header(OS.get_executable_path().get_base_dir())


static func installed_pack_header(package_dir: String) -> String:
	var root := package_dir.path_join("content")
	var manifests := PackedStringArray([root.path_join("manifest.json")])
	var cantos := root.path_join("cantos")
	if DirAccess.dir_exists_absolute(cantos):
		for directory: String in DirAccess.get_directories_at(cantos):
			manifests.append(cantos.path_join(directory).path_join("manifest.json"))
	var versions := PackedStringArray()
	for path: String in manifests:
		if not FileAccess.file_exists(path):
			continue
		var manifest: Variant = JSON.parse_string(FileAccess.get_file_as_string(path))
		if manifest is Dictionary and manifest.get("pack") is String and manifest.get("version") is float:
			versions.append("%s=%d" % [manifest["pack"], int(manifest["version"])])
	return "" if versions.is_empty() else "X-Content-Packs: " + ",".join(versions)


func is_logged_in() -> bool:
	return not _access.is_empty()


## Returns "" on success, otherwise the server's error code (for example "invalid_credentials" or "locked_out").
func login(email: String, password: String) -> String:
	var result := await _request(HTTPClient.METHOD_POST, "/auth/login", {"email": email, "password": password}, "", "")
	if result.has("transport_error"):
		return "unavailable"
	if result["status"] != 200:
		return str(result["response"].get("code", "invalid_response"))
	_store_tokens(result["response"])
	return ""


func register(email: String, password: String) -> String:
	var result := await _request(HTTPClient.METHOD_POST, "/auth/register", {"email": email, "password": password}, "", "")
	if result.has("transport_error"):
		return "unavailable"
	return "" if result["status"] == 201 else str(result["response"].get("code", "invalid_response"))


func exchange(envelope: Dictionary) -> Dictionary:
	return await call_api(HTTPClient.METHOD_POST, command_path, envelope)


## Authenticated call with transparent refresh and retries. The Idempotency-Key is fixed for all retries of one call.
func call_api(method: int, path: String, body: Variant = null, extra_header: String = "") -> Dictionary:
	if not path.begins_with("/") or not (base_url.begins_with("http://") or base_url.begins_with("https://")):
		return {"transport_error": "invalid_endpoint"}
	if not is_inside_tree():
		return {"transport_error": "session_not_attached"}
	if _access.is_empty():
		return {"transport_error": "not_logged_in"}
	while _busy:  # single-flight: one request at a time per session (R-4 REC-6)
		await get_tree().process_frame
	_busy = true
	var key := Crypto.new().generate_random_bytes(16).hex_encode()
	var refreshed := false
	var result := {}
	for attempt in MAX_ATTEMPTS:
		result = await _request(method, path, body, key, extra_header)
		if result.has("transport_error") or result["status"] >= 500:
			await get_tree().create_timer(BACKOFF_SECONDS * pow(2, attempt)).timeout
			continue
		if result["status"] == 401 and not refreshed:
			refreshed = true
			if await _refresh_tokens():
				continue
			result = {"transport_error": "session_expired"}
		break
	_busy = false
	if result.has("status") and result["status"] >= 500:
		return {"transport_error": "unavailable"}
	if result.get("transport_error") == "request_failed":
		return {"transport_error": "unavailable"}
	return result


func _refresh_tokens() -> bool:
	var result := await _request(HTTPClient.METHOD_POST, "/auth/refresh", {"refreshToken": _refresh}, "", "")
	if result.has("transport_error") or result["status"] != 200:
		_access = ""
		_refresh = ""
		return false
	_store_tokens(result["response"])
	return true


func _store_tokens(body: Dictionary) -> void:
	_access = str(body.get("accessToken", ""))
	_refresh = str(body.get("refreshToken", ""))


func _request(method: int, path: String, body: Variant, key: String, extra_header: String) -> Dictionary:
	var headers := PackedStringArray(["Content-Type: application/json", "Accept: application/json, application/problem+json"])
	if not key.is_empty():
		headers.append("Authorization: Bearer " + _access)
		headers.append("Idempotency-Key: " + key)
		if not _pack_header.is_empty() and not extra_header.begins_with("X-Content-Packs:"):
			headers.append(_pack_header)
	if not extra_header.is_empty():
		headers.append(extra_header)
	var http := HTTPRequest.new()
	http.timeout = timeout_seconds
	# Render Free can take about a minute to wake on the first sign-in or sign-up.
	if path in ["/auth/login", "/auth/register"] and base_url == ProjectSettings.get_setting(LaunchOptions.ONLINE_URL_SETTING):
		http.timeout = maxf(timeout_seconds, HOSTED_AUTH_TIMEOUT_SECONDS)
	http.max_redirects = 0
	add_child(http)
	if http.request(base_url + path, headers, method, "" if body == null else JSON.stringify(body)) != OK:
		http.queue_free()
		return {"transport_error": "request_failed"}
	var result: Array = await http.request_completed
	http.queue_free()
	if result[0] != HTTPRequest.RESULT_SUCCESS:
		return {"transport_error": "request_failed"}
	var status: int = result[1]
	var parsed: Variant = JSON.parse_string((result[3] as PackedByteArray).get_string_from_utf8())
	if status < 500 and not parsed is Dictionary:
		return {"transport_error": "invalid_response"}
	return {"response": parsed if parsed is Dictionary else {}, "status": status}
