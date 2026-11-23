class_name PlaytestLog
extends Node
## Local observer for playtest metrics. It never participates in rules resolution.

const FIELDS := {
	"session_started": {},
	"session_ended": {},
	"expedition_started": {"run": TYPE_STRING},
	"expedition_outcome": {"run": TYPE_STRING, "outcome": TYPE_STRING},
	"last_breath": {"run": TYPE_STRING, "character": TYPE_STRING},
	"death": {"run": TYPE_STRING, "character": TYPE_STRING, "cause": TYPE_STRING,
		"telegraph": TYPE_STRING, "choice": TYPE_STRING},
	"retreat": {"run": TYPE_STRING, "kind": TYPE_STRING},
	"extraction_prompted": {"run": TYPE_STRING, "decision": TYPE_STRING},
	"extraction_decided": {"run": TYPE_STRING, "decision": TYPE_STRING,
		"elapsed_ms": TYPE_INT, "choice": TYPE_STRING},
	"response": {"wants_to_continue": TYPE_BOOL, "recalled_character": TYPE_STRING,
		"unfair_death": TYPE_BOOL},
}

var _file: FileAccess
var _id := ""
var _started_at := 0
var _failed := false


func start(directory: String = "user://playtest") -> Error:
	if _file != null:
		return ERR_ALREADY_IN_USE
	var path := ProjectSettings.globalize_path(directory)
	if FileAccess.file_exists(path) or DirAccess.make_dir_recursive_absolute(path) != OK:
		return ERR_CANT_CREATE
	_id = Crypto.new().generate_random_bytes(12).hex_encode()
	_started_at = Time.get_ticks_msec()
	_file = FileAccess.open(path.path_join(_id + ".jsonl"), FileAccess.WRITE)
	if _file == null:
		return FileAccess.get_open_error()
	return record("session_started", {})


func record(kind: String, data: Dictionary) -> Error:
	if _file == null or _failed:
		return ERR_UNAVAILABLE
	if not _matches(kind, data):
		return ERR_INVALID_DATA
	var row := {"version": 1, "event": kind, "session": _id,
		"at_ms": Time.get_ticks_msec() - _started_at, "data": data}
	if not _file.store_line(JSON.stringify(row)):
		_failed = true
		return ERR_FILE_CANT_WRITE
	_file.flush()
	return OK


func _matches(kind: String, data: Dictionary) -> bool:
	if not FIELDS.has(kind):
		return false
	var shape: Dictionary = FIELDS[kind]
	if data.size() != shape.size():
		return false
	for field: String in shape:
		if not data.has(field) or typeof(data[field]) != shape[field]:
			return false
		if data[field] is String and not _stable_id(data[field]):
			return false
		if data[field] is int and data[field] < 0:
			return false
	return true


func _stable_id(value: String) -> bool:
	if value.is_empty() or value.length() > 128:
		return false
	if not "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789".contains(value[0]):
		return false
	for letter in value:
		if not ("abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789_.:/-".contains(letter)):
			return false
	return true


func _exit_tree() -> void:
	if _file != null:
		record("session_ended", {})
		_file.close()
		_file = null
