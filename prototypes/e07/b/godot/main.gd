extends Node
# Option B client: the rules run here (rules.gd); no network hop in the play path. The Java side
# (b/java/E07Validator) re-executes the command log at settlement. Modes (user args after "--"):
#   (none)                 playable: create and run the golden combat, show it  [--ready-file=F] [--quit]
#   --cases=F --out=O      run the shared named cases
#   --vectors=F --out=O    run vectors; O gets "id|events|hash", O.lat per-command apply time (usec)
#   --replay=F --n=N --out=O
#   --claim=F --out=O      run F and write the settlement claim {setup, commands, claimed_hash} for the validator
#   --watch=F --out=O      dev loop: every 100 ms reload content.json / rules.gd when changed, re-run probe F

var opts := {}
var rules_script: GDScript = preload("res://rules.gd")
var content: Dictionary
var rules

func _ready() -> void:
	for a in OS.get_cmdline_user_args():
		var kv: PackedStringArray = a.trim_prefix("--").split("=", true, 1)
		opts[kv[0]] = kv[1] if kv.size() > 1 else true
	content = load_json("res://content.json")
	rules = rules_script.new(content)
	if opts.has("cases"):
		run_cases()
	elif opts.has("vectors"):
		run_vectors()
	elif opts.has("replay"):
		var g: Dictionary = load_json(str(opts["replay"]))
		var lines := PackedStringArray()
		for k in int(opts.get("n", 10)):
			lines.append("B replay %d %s" % [k + 1, run_combat(g)[1]])
		write_out("\n".join(lines) + "\n")
	elif opts.has("claim"):
		var g: Dictionary = load_json(str(opts["claim"]))
		write_out(JSON.stringify({"setup": g["setup"], "commands": g["commands"], "claimed_hash": run_combat(g)[1]}))
	elif opts.has("watch"):
		run_watch()
		return
	else:
		var r := run_combat(load_json("res://golden.json"))
		$Label.text = "Option B ready\n%d events\nhash %s" % [r[0].size(), r[1]]
		if opts.has("ready-file"):
			var f := FileAccess.open(str(opts["ready-file"]), FileAccess.WRITE)
			f.store_string(str(Time.get_ticks_msec()))
			f.close()
		if not opts.has("quit"):
			return
	get_tree().quit()

# Godot parses JSON numbers as floats; the rules use ints.
func ints(v: Variant) -> Variant:
	if v is float:
		return int(v)
	if v is Dictionary:
		var d := {}
		for k in v:
			d[k] = ints(v[k])
		return d
	if v is Array:
		return v.map(ints)
	return v

func load_json(path: String) -> Variant:
	return ints(JSON.parse_string(FileAccess.get_file_as_string(path)))

# Returns [events, hash, per-command latencies in usec].
func run_combat(vec: Dictionary) -> Array:
	var s: Dictionary = rules.create(vec["setup"].duplicate(true))
	var events := []
	var lat := []
	for cmd in vec["commands"]:
		var t0 := Time.get_ticks_usec()
		events.append_array(rules.apply(s, cmd["skill"], cmd["target"]))
		lat.append(Time.get_ticks_usec() - t0)
	return [events, rules.hash_state(s), lat]

func run_cases() -> void:
	var fails := 0
	var lines := PackedStringArray()
	for c in load_json(str(opts["cases"]))["cases"]:
		var got: String = ";".join(PackedStringArray(run_combat(c)[0]))
		var ok: bool = got == ";".join(PackedStringArray(c["expect_events"]))
		if not ok:
			fails += 1
		lines.append(("PASS " if ok else "FAIL ") + str(c["name"]) + ("" if ok else "  got=" + got))
	lines.append("option B (GDScript rules) cases: %d failed" % fails)
	write_out("\n".join(lines) + "\n")
	print("\n".join(lines))

func run_vectors() -> void:
	var out := PackedStringArray()
	var lat := PackedStringArray()
	for v in load_json(str(opts["vectors"]))["vectors"]:
		var r := run_combat(v)
		out.append("%s|%s|%s" % [v["id"], ";".join(PackedStringArray(r[0])), r[1]])
		for x in r[2]:
			lat.append(str(x))
	write_out("\n".join(out) + "\n")
	var f := FileAccess.open(str(opts["out"]) + ".lat", FileAccess.WRITE)
	f.store_string("\n".join(lat) + "\n")
	f.close()

func write_out(text: String) -> void:
	if opts.has("out"):
		var f := FileAccess.open(str(opts["out"]), FileAccess.WRITE)
		f.store_string(text)
		f.close()

var last_seen := ""
func run_watch() -> void:
	var probe: Dictionary = load_json(str(opts["watch"]))
	var seen_c := ""
	var seen_r := ""
	while true:
		# compare text, not mtime: FileAccess.get_modified_time has 1 s resolution
		var c := FileAccess.get_file_as_string("res://content.json")
		var r := FileAccess.get_file_as_string("res://rules.gd")
		if c != seen_c or r != seen_r:
			seen_c = c
			seen_r = r
			content = load_json("res://content.json")
			rules_script = ResourceLoader.load("res://rules.gd", "", ResourceLoader.CACHE_MODE_IGNORE)
			rules = rules_script.new(content)
		var s := ";".join(PackedStringArray(run_combat(probe)[0]))
		if s != last_seen:
			last_seen = s
			write_out(s + "\n")
		await get_tree().create_timer(0.1).timeout
