class_name LocalRuntime
extends Node
## Owns the packaged Java child process and its private loopback session.

const READY_DEADLINE_MS := 6000

var port := 0
var content_hash := ""
var _token := ""
var _pid := -1
var _ready_file := ""


func start(package_dir: String) -> String:
	if _pid >= 0:
		return "runtime_already_started"
	var java_name := "java.exe" if OS.get_name() == "Windows" else "java"
	var executable := package_dir.path_join("runtime/bin").path_join(java_name)
	var jar := package_dir.path_join("rules.jar")
	if not FileAccess.file_exists(executable) or not FileAccess.file_exists(jar):
		return "runtime_missing"

	_token = Crypto.new().generate_random_bytes(16).hex_encode()
	_ready_file = ProjectSettings.globalize_path("user://ready-%s.json" % _token)
	var arguments := PackedStringArray(["-XX:-UsePerfData"])
	if FileAccess.file_exists(package_dir.path_join("content/cantos/canto_01/manifest.json")):
		if not OS.get_environment("JDK_JAVA_OPTIONS").contains("lunadust.review.cantoLayout="):
			arguments.append("-Dlunadust.review.cantoLayout=12")
	arguments.append_array(["-jar", jar, package_dir, _ready_file, _token])
	_pid = OS.create_process(executable, arguments)
	if _pid < 0:
		return "process_start_failed"

	var deadline := Time.get_ticks_msec() + READY_DEADLINE_MS
	while not FileAccess.file_exists(_ready_file):
		if not OS.is_process_running(_pid):
			_pid = -1
			stop()
			return "runtime_exited"
		if Time.get_ticks_msec() >= deadline:
			stop()
			return "runtime_timeout"
		await get_tree().create_timer(0.025).timeout

	var data: Variant = JSON.parse_string(FileAccess.get_file_as_string(_ready_file))
	if not data is Dictionary or not data.has("port") or not data.get("content_hash") is String:
		stop()
		return "invalid_readiness"
	port = int(data["port"])
	content_hash = data["content_hash"]
	if port < 1 or port > 65535 or content_hash.length() != 64 or not await _verify_health():
		stop()
		return "runtime_unreachable"

	DirAccess.remove_absolute(_ready_file)
	_ready_file = ""
	return ""


func command_path(version: String = "v1") -> String:
	return "/%s/%s" % [_token, "ranked" if version == "v2" else "command"]


func expedition_path() -> String:
	return "/%s/expedition" % _token


func stop() -> void:
	if _pid >= 0 and OS.is_process_running(_pid):
		OS.kill(_pid)
	_pid = -1
	if not _ready_file.is_empty():
		DirAccess.remove_absolute(_ready_file)
		DirAccess.remove_absolute(_ready_file + ".tmp")
		_ready_file = ""
	port = 0


func _verify_health() -> bool:
	var http := HTTPRequest.new()
	http.timeout = 1.0
	http.max_redirects = 0
	add_child(http)
	if http.request("http://127.0.0.1:%d/%s/health" % [port, _token]) != OK:
		http.queue_free()
		return false
	var response: Array = await http.request_completed
	http.queue_free()
	var bytes: PackedByteArray = response[3]
	return response[0] == HTTPRequest.RESULT_SUCCESS and response[1] == 200 and bytes.get_string_from_ascii() == content_hash


func _exit_tree() -> void:
	stop()
