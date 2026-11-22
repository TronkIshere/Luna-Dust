## E-04 automated check (#19). For each seed, the battle is resolved once with no presentation (the reference),
## then resolved again while the presentation replays it in every mode. Checks per run:
##   (a) final state hash == reference;  (b) every rules event ID consumed exactly once, in order;
##   FM-8 the battle finishes within MAX_FRAMES;  FM-7 no feedback node left after DRAIN_FRAMES.
## Run: Godot --headless --fixed-fps 60 --path prototypes/e04 --script res://e04_tests.gd [-- --seeds=N]
## Exit 1 on any failure.
extends SceneTree

const Rules := preload("res://e04_rules.gd")
const Stage := preload("res://e04_stage.gd")
const Player := preload("res://e04_player.gd")
## The four agreed modes, then one extra probe (skip pressed 10 frames into every replay).
const MODES := ["on", "off", "x4", "skip", "skip_mid"]
const MAX_FRAMES := 60 * 30
const DRAIN_FRAMES := 60 * 3

const WATCHDOG_FRAMES := 2_000_000  # a script error that kills _main would otherwise leave Godot running

var _done := false


func _initialize() -> void:
	_main.call_deferred()


func _process(_delta: float) -> bool:
	if Engine.get_process_frames() > WATCHDOG_FRAMES:
		print("RESULT: WATCHDOG (the suite did not finish)")
		quit(2)
	return false


func _main() -> void:
	var n := 100
	for a in OS.get_cmdline_user_args():
		if a.begins_with("--seeds="):
			n = int(a.get_slice("=", 1))
	var keys := ["runs", "hash_mismatch", "dropped", "duplicated", "unknown_id", "out_of_order", "timeouts",
		"orphan_nodes", "events", "frames"]
	var stats := {}
	for m in MODES:
		stats[m] = {}
		for k in keys:
			stats[m][k] = 0
	var distinct := {}
	var ref_events := 0
	var sample := ""
	for s in range(1, n + 1):
		var ref := _reference(s)
		distinct[ref.hash] = true
		ref_events += ref.ids.size()
		if s == 1:
			sample = "seed 1: %d attacks, %d events, hash %s" % [ref.attacks, ref.ids.size(), ref.hash]
		for m: String in MODES:
			var r: Dictionary = await _run(s, m)
			var st: Dictionary = stats[m]
			st.runs += 1
			st.events += r.consumed.size()
			st.frames += r.frames
			if r.hash != ref.hash:
				st.hash_mismatch += 1
			var count := {}
			for id: int in r.consumed:
				count[id] = count.get(id, 0) + 1
			for id: int in ref.ids:
				var c: int = count.get(id, 0)
				if c == 0:
					st.dropped += 1
				elif c > 1:
					st.duplicated += c - 1
			for id: int in count:
				if not ref.ids.has(id):
					st.unknown_id += 1
			if r.consumed != ref.ids:
				st.out_of_order += 1  # any difference from the rules' order (also counts runs with a drop or dup)
			if r.timeout:
				st.timeouts += 1
			st.orphan_nodes += r.fx_left
	var bad := 0
	print("E-04 suite: %d seeds x %d modes, reference events %d, distinct reference hashes %d" % [
		n, MODES.size(), ref_events, distinct.size()])
	print(sample)
	print("mode      " + " ".join(keys.map(func(k): return "%12s" % k)))
	for m: String in MODES:
		var st: Dictionary = stats[m]
		print("%-9s " % m + " ".join(keys.map(func(k): return "%12d" % st[k])))
		for k in ["hash_mismatch", "dropped", "duplicated", "unknown_id", "out_of_order", "timeouts", "orphan_nodes"]:
			bad += st[k]
		if st.events != ref_events:
			bad += 1
	if distinct.size() < n / 2:
		print("FAIL: the reference hash barely varies with the seed; the hash check would be vacuous")
		bad += 1
	print("RESULT: %s (%d failure counts)" % ["PASS" if bad == 0 else "FAIL", bad])
	quit(1 if bad else 0)


## The same battle with no presentation at all.
func _reference(s: int) -> Dictionary:
	var rules := Rules.new(s)
	while not rules.state.ended:
		rules.attack()
	var ids: Array[int] = []
	for e: Dictionary in rules.state.log:
		ids.append(e.seq)
	return {"hash": rules.state_hash(), "ids": ids, "attacks": rules.state.attacks}


func _run(s: int, m: String) -> Dictionary:
	var rules := Rules.new(s)
	var stage := Stage.new()
	root.add_child(stage)
	stage.setup(rules.state.units.duplicate(true))
	stage.vfx.seed = s * 7919 + MODES.find(m) + 1  # a different presentation RNG stream per mode, on purpose
	stage.effects = m != "off"
	stage.speed = 4.0 if m == "x4" else 1.0
	stage.skip = m == "skip"
	var player := Player.new(stage)
	var f0 := Engine.get_process_frames()
	var timeout := false
	while not rules.state.ended and not timeout:
		var events := rules.attack()
		_done = false
		_play(player, events)
		var t0 := Engine.get_process_frames()
		while not _done:
			if Engine.get_process_frames() - f0 > MAX_FRAMES:
				timeout = true
				break
			if m == "skip_mid" and Engine.get_process_frames() - t0 == 10:
				stage.skip_now()
			await process_frame
		if m == "skip_mid":
			stage.skip = false
	var frames := Engine.get_process_frames() - f0
	var d := 0
	while stage.fx_count() > 0 and d < DRAIN_FRAMES:
		await process_frame
		d += 1
	var r := {"hash": rules.state_hash(), "consumed": player.consumed.duplicate(), "frames": frames,
		"timeout": timeout, "fx_left": stage.fx_count()}
	stage.free()
	return r


func _play(player: RefCounted, events: Array) -> void:
	await player.play(events)
	_done = true
