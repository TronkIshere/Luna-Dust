# E-02 diff probe: change one int field the way a Godot tool would (load, set, save) and let the engine serialize.
# Run: godot --headless --path prototypes/e02/godot --script res://e02_resave.gd -- --file=<abs path .tres|.json> --field=<name> --value=<int>
extends SceneTree


func _init() -> void:
	var a := {}
	for s in OS.get_cmdline_user_args():
		var kv := s.trim_prefix("--").split("=", true, 1)
		a[kv[0]] = kv[1]
	var v := int(a.value)
	var e := OK
	if a.file.ends_with(".tres"):
		var r := ResourceLoader.load(a.file, "", ResourceLoader.CACHE_MODE_IGNORE)
		r.set(a.field, v)
		e = ResourceSaver.save(r, a.file)
	else:
		var d: Dictionary = JSON.parse_string(FileAccess.get_file_as_string(a.file))
		d[a.field] = v
		FileAccess.open(a.file, FileAccess.WRITE).store_string(JSON.stringify(d, "  ", false) + "\n")
	print("E02 RESAVE %s %s=%d (%s)" % [a.file, a.field, v, error_string(e)])
	quit(0 if e == OK else 1)
