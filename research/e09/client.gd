extends SceneTree

func _initialize() -> void:
	var args := OS.get_cmdline_user_args()
	if args[0] == "emit":
		var action := {"type": "act", "action": "wait"}
		if args[1] == "command":
			action["turn"] = "turn-1"
		var output := FileAccess.open(args[2], FileAccess.WRITE)
		if output == null:
			quit(1)
			return
		output.store_string(JSON.stringify([
			{"type": "embark", "route": "ruin"}, action, {"type": "extract", "exit": "gate"}
		]))
		output.close()
		quit(0)
		return

	var events: Variant = JSON.parse_string(FileAccess.get_file_as_string(args[2]))
	var required := {
		"embarked": "route",
		"acted": "action",
		"hurt": "target" if args[1] == "event" else "actor",
		"extracted": "exit",
		"settled": "receipt",
	}
	if not events is Array or events.size() != required.size():
		printerr("Missing event examples")
		quit(1)
		return
	for event: Dictionary in events:
		var type: String = event.get("type", "")
		if not required.has(type) or not event.get(required[type]) is String:
			printerr("Missing or invalid event field for %s: %s" % [type, required.get(type)])
			quit(1)
			return
		required.erase(type)
	quit(0)
