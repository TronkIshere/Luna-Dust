extends Node
# Option A thin client: no rules here. Sends commands to the local Java process over HTTP on 127.0.0.1
# and shows what comes back. Modes (user args after "--"):
#   (none)                 playable: spawn server, create the golden combat, show it  [--ready-file=F] [--quit]
#   --cases=F --out=O      run the shared named cases through the server
#   --vectors=F --out=O    run vectors through the server; O gets "id|events|hash" + per-command latency file O.lat
#   --replay=F --n=N       replay the golden combat N times (fresh combat each time)
#   --watch=F --out=O      dev loop: re-run probe F every 100 ms, write its events to O when they change
# Server: --spawn (bundled runtime next to the exe) or --java=J --cp=C --content=K; --port=P (default 47071).

var http := HTTPClient.new()
var port := 47071
var pid := -1
var opts := {}

func _ready() -> void:
	for a in OS.get_cmdline_user_args():
		var kv: PackedStringArray = a.trim_prefix("--").split("=", true, 1)
		opts[kv[0]] = kv[1] if kv.size() > 1 else true
	port = int(opts.get("port", 47071))
	http.blocking_mode_enabled = true
	spawn_server()
	if not wait_health(15000):
		print("E07A: server not reachable")
		finish(1)
		return
	if opts.has("cases"):
		run_cases()
	elif opts.has("vectors"):
		run_vectors()
	elif opts.has("replay"):
		run_replay()
	elif opts.has("watch"):
		run_watch()
		return
	else:
		var g: Dictionary = load_json(str(opts.get("golden", exe_dir().path_join("server/golden.json") if opts.has("spawn") else "res://golden.json")))
		var r := run_combat(g)
		$Label.text = "Option A ready\n%d events\nhash %s" % [r[0].size(), r[1]]
		if opts.has("ready-file"):
			var f := FileAccess.open(str(opts["ready-file"]), FileAccess.WRITE)
			f.store_string(str(Time.get_ticks_msec()))
			f.close()
		if not opts.has("quit"):
			return
	finish(0)

func exe_dir() -> String:
	return OS.get_executable_path().get_base_dir()

func spawn_server() -> void:
	var java := ""
	var cp := ""
	var content := ""
	if opts.has("spawn"):
		var d := exe_dir()
		java = d.path_join("runtime/bin/java.exe" if OS.get_name() == "Windows" else "runtime/bin/java")
		cp = d.path_join("server/e07server.jar")
		content = d.path_join("server/content.json")
	elif opts.has("java"):
		java = str(opts["java"]); cp = str(opts["cp"]); content = str(opts["content"])
	else:
		return  # server started by someone else (dev loop)
	pid = OS.create_process(java, ["-cp", cp, "E07Server", str(port), content])

func wait_health(timeout_ms: int) -> bool:
	var t0 := Time.get_ticks_msec()
	while Time.get_ticks_msec() - t0 < timeout_ms:
		if request("/health", {}) != null:
			return true
		OS.delay_msec(10)
	return false

func finish(code: int) -> void:
	if pid > 0:
		request("/quit", {})
		OS.delay_msec(50)
		OS.kill(pid)
	get_tree().quit(code)

# Godot parses JSON numbers as floats; the Java reader accepts integers only.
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

func request(path: String, body: Variant) -> Variant:
	if http.get_status() != HTTPClient.STATUS_CONNECTED:
		http.close()
		if http.connect_to_host("127.0.0.1", port) != OK:
			return null
		while http.get_status() in [HTTPClient.STATUS_CONNECTING, HTTPClient.STATUS_RESOLVING]:
			http.poll()
		if http.get_status() != HTTPClient.STATUS_CONNECTED:
			return null
	var err := http.request(HTTPClient.METHOD_POST, path, ["Content-Type: application/json"], JSON.stringify(body))
	if err != OK:
		http.close()
		return null
	while http.get_status() == HTTPClient.STATUS_REQUESTING:
		http.poll()
	if not http.has_response():
		http.close()
		return null
	var buf := PackedByteArray()
	while http.get_status() == HTTPClient.STATUS_BODY:
		http.poll()
		buf.append_array(http.read_response_body_chunk())
	if http.get_response_code() != 200:
		return null
	return JSON.parse_string(buf.get_string_from_utf8())

# Returns [events, hash, per-command latencies in usec].
func run_combat(vec: Dictionary) -> Array:
	var c: Variant = request("/combat", vec["setup"])
	var events: Array = []
	var lat: Array = []
	var h: String = c["hash"]
	for cmd in vec["commands"]:
		var t0 := Time.get_ticks_usec()
		var r: Variant = request("/command", {"combat": c["combat"], "skill": cmd["skill"], "target": cmd["target"]})
		lat.append(Time.get_ticks_usec() - t0)
		events.append_array(r["events"])
		h = r["hash"]
	return [events, h, lat]

func run_cases() -> void:
	var fails := 0
	var lines := PackedStringArray()
	for c in load_json(str(opts["cases"]))["cases"]:
		var got: String = ";".join(PackedStringArray(run_combat(c)[0]))
		var want: String = ";".join(PackedStringArray(c["expect_events"]))
		var ok := got == want
		if not ok:
			fails += 1
		lines.append(("PASS " if ok else "FAIL ") + str(c["name"]) + ("" if ok else "  got=" + got))
	lines.append("option A (Godot client -> Java server) cases: %d failed" % fails)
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

func run_replay() -> void:
	var g: Dictionary = load_json(str(opts["replay"]))
	var lines := PackedStringArray()
	for k in int(opts.get("n", 10)):
		lines.append("A replay %d %s" % [k + 1, run_combat(g)[1]])
	write_out("\n".join(lines) + "\n")
	print("\n".join(lines))

func write_out(text: String) -> void:
	if opts.has("out"):
		var f := FileAccess.open(str(opts["out"]), FileAccess.WRITE)
		f.store_string(text)
		f.close()

var last_seen := ""
func run_watch() -> void:
	var probe: Dictionary = load_json(str(opts["watch"]))
	while true:
		var c: Variant = request("/combat", probe["setup"])
		if c != null:
			var ev := []
			for cmd in probe["commands"]:
				var r: Variant = request("/command", {"combat": c["combat"], "skill": cmd["skill"], "target": cmd["target"]})
				if r == null:
					ev = []
					break
				ev.append_array(r["events"])
			var s := ";".join(PackedStringArray(ev))
			if s != "" and s != last_seen:
				last_seen = s
				write_out(s + "\n")
		await get_tree().create_timer(0.1).timeout
