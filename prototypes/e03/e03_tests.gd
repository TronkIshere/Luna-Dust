## E-03 test cases (RESEARCH_AND_REFERENCE_PLAN §5.1 E-03 (a) 1-8, plus (b) and (c)).
## Run: godot --headless --path prototypes/e03 --script res://e03_tests.gd
extends SceneTree

const Flow := preload("res://e03_flow.gd")

var _checks := 0
var _failed: Array[String] = []
var _test := ""
var _covered: Dictionary = {}


func _init() -> void:
	# Every method named test_* (the agreed cases) or probe_* (extra checks) runs, in name order.
	var tests: Array[String] = []
	for m: Dictionary in get_script().get_script_method_list():
		if m["name"].begins_with("test_") or m["name"].begins_with("probe_"):
			tests.append(m["name"])
	tests.sort()
	var passed := 0
	for t: String in tests:
		_test = t
		var before := _failed.size()
		var checks_before := _checks
		call(t)
		var ok := _failed.size() == before
		passed += 1 if ok else 0
		print("E03 %s %s (%d checks)" % ["PASS" if ok else "FAIL", t, _checks - checks_before])
	for f: String in _failed:
		print("E03 FAILED CHECK ", f)
	var unused: Array = Flow.TRANSITIONS.keys().filter(func(k: String) -> bool: return not _covered.has(k))
	print("E03 table: %d transitions, %d exercised, unused: %s" % [Flow.TRANSITIONS.size(), Flow.TRANSITIONS.size() - unused.size(), unused])
	print("E03 SUMMARY %d/%d tests PASS, %d checks, %d failed" % [passed, tests.size(), _checks, _failed.size()])
	quit(0 if _failed.is_empty() else 1)


func expect(cond: bool, what: String) -> void:
	_checks += 1
	if not cond:
		_failed.append("%s: %s" % [_test, what])


# --- fixtures -------------------------------------------------------------------------------

# Order by speed, then id: p1 (5), e1 (4), e2 (3, "e2" < "p2"), p2 (3).
func units(overrides: Dictionary = {}) -> Dictionary:
	var u := {
		"p1": {"side": "party", "hp": 10, "atk": 3, "spd": 5},
		"p2": {"side": "party", "hp": 10, "atk": 2, "spd": 3},
		"e1": {"side": "enemy", "hp": 6, "atk": 2, "spd": 4},
		"e2": {"side": "enemy", "hp": 8, "atk": 2, "spd": 3},
	}
	for id: String in overrides:
		u[id].merge(overrides[id], true)
	return u


func started(u: Dictionary = {}) -> Flow:
	var f := Flow.new(u if not u.is_empty() else units())
	expect(f.fire("start"), "start accepted")
	return f


func act(f: Flow, actor: String, action: String, target: String) -> void:
	expect(f.fire("act", {"actor": actor, "action": action, "target": target}),
		"act %s %s %s accepted" % [actor, action, target])
	check_invariants(f)


func of_type(f: Flow, type: String) -> Array:
	return f.state["events"].filter(func(e: Dictionary) -> bool: return e["type"] == type)


func turns(f: Flow) -> Array:
	return of_type(f, "turn_started").map(func(e: Dictionary) -> String: return e["unit"])


func round_turns(f: Flow, r: int) -> Array:
	var out: Array = []
	var cur := 0
	for e: Dictionary in f.state["events"]:
		if e["type"] == "round_started":
			cur = e["round"]
		elif e["type"] == "turn_started" and cur == r:
			out.append(e["unit"])
	return out


## Criterion (b): every step taken is in the table. Plus: no orphan turns and no dead unit's turn.
func check_invariants(f: Flow) -> void:
	expect(table_violations(f.state["transitions"]).is_empty(), "every transition is in the table")
	for t: String in f.state["transitions"]:
		_covered[t.get_slice("|", 0) + "|" + t.get_slice("|", 1)] = true
	var open := ""
	var dead: Dictionary = {}
	for e: Dictionary in f.state["events"]:
		match e["type"]:
			"turn_started":
				expect(open == "", "turn %s opened while %s still open" % [e["unit"], open])
				expect(not dead.has(e["unit"]), "no turn for dead unit %s" % e["unit"])
				open = e["unit"]
			"turn_ended":
				expect(open == e["unit"], "turn_ended %s closes the open turn %s" % [e["unit"], open])
				open = ""
			"unit_died":
				dead[e["unit"]] = true
			"combat_ended":
				expect(open == "", "no open turn at combat end")
	if f.state["phase"] == "ENDED":
		expect(open == "" and f.state["actor"] == "" and f.state["pending"].is_empty(), "nothing queued after combat end")
		var h := f.state_hash()
		for ev: String in ["start", "act", "retreat", "next_turn", "next_round"]:
			expect(not f.fire(ev, {"actor": "p1", "action": "strike", "target": "e1"}), "ENDED rejects " + ev)
		expect(f.state_hash() == h, "ENDED state unchanged by rejected events")
	elif f.state["phase"] != "SETUP":
		expect(f.state["phase"] == "AWAIT_COMMAND" and open == f.state["actor"], "at rest, exactly the actor's turn is open")


func table_violations(transitions: Array) -> Array:
	return transitions.filter(func(t: String) -> bool:
		var parts := t.split("|")
		return Flow.TRANSITIONS.get(parts[0] + "|" + parts[1], "") != parts[2])


# --- (a) required cases -----------------------------------------------------------------------

func test_1_normal_round() -> void:
	var f := started()
	act(f, "p1", "strike", "e2")
	act(f, "e1", "strike", "p1")
	act(f, "e2", "strike", "p2")
	act(f, "p2", "strike", "e2")
	expect(round_turns(f, 1) == ["p1", "e1", "e2", "p2"], "round 1 order p1,e1,e2,p2 (tie e2/p2 by id): %s" % [round_turns(f, 1)])
	expect(of_type(f, "round_ended").size() == 1 and of_type(f, "round_ended")[0]["round"] == 1, "round 1 ended once")
	expect(f.state["round"] == 2 and f.state["actor"] == "p1", "round 2 starts with p1")
	expect(of_type(f, "unit_died").is_empty(), "nobody died")


func test_2_killed_before_turn_is_skipped() -> void:
	var f := started()
	act(f, "p1", "reckless", "e1")  # 3 + 3 = 6 = e1 hp
	expect(f.state["units"]["e1"]["hp"] == 0, "e1 killed before its turn")
	act(f, "e2", "strike", "p1")
	act(f, "p2", "strike", "e2")
	expect(round_turns(f, 1) == ["p1", "e2", "p2"], "round 1 has no e1 turn: %s" % [round_turns(f, 1)])
	expect(not "e1" in turns(f), "no turn was ever created for e1")
	expect(f.state["round"] == 2 and f.state["actor"] == "p1", "round 2 starts")


func test_3_dies_during_own_action() -> void:
	var f := started(units({"p1": {"hp": 4}}))
	act(f, "p1", "reckless", "e2")  # e2 8 -> 2, recoil 4 kills p1
	expect(f.state["units"]["e2"]["hp"] == 2, "the action resolved fully (e2 took 6)")
	expect(f.state["units"]["p1"]["hp"] == 0, "p1 died from its own recoil")
	var ev: Array = f.state["events"]
	var died := ev.find(of_type(f, "unit_died")[0])
	expect(ev[died + 1]["type"] == "turn_ended" and ev[died + 1]["unit"] == "p1", "p1's turn ends right after its death")
	expect(ev[died + 2]["type"] == "turn_started" and ev[died + 2]["unit"] == "e1", "next is e1's turn")
	act(f, "e1", "strike", "p2")
	act(f, "e2", "strike", "p2")
	act(f, "p2", "strike", "e1")
	var after: Array = f.state["events"].slice(died + 2).filter(func(e: Dictionary) -> bool: return e.get("unit", "") == "p1" or e.get("source", "") == "p1")
	expect(after.is_empty(), "nothing further runs for p1: %s" % [after])
	expect(round_turns(f, 2) == ["e1"] and f.state["actor"] == "e1", "round 2 starts without p1")


func test_4_last_enemy_dies_mid_round() -> void:
	var f := started(units({"e2": {"hp": 5}}))
	act(f, "p1", "reckless", "e1")  # e1 dead
	act(f, "e2", "strike", "p1")
	act(f, "p2", "strike", "e2")    # e2 5 -> 3
	act(f, "p1", "strike", "e2")    # round 2: e2 3 -> 0, p2 still queued
	expect(f.state["phase"] == "ENDED" and f.state["outcome"] == "victory", "victory at once")
	expect(round_turns(f, 2) == ["p1"], "p2's queued turn never started: %s" % [round_turns(f, 2)])
	expect(f.state["transitions"][-1] == "TURN_END|side_wiped|ENDED", "ended from TURN_END")
	expect(f.state["events"][-1]["type"] == "combat_ended", "combat_ended is the last event")


func test_5_last_ally_dies_defeat() -> void:
	var f := started(units({"p1": {"hp": 2}, "p2": {"hp": 2}}))
	act(f, "p1", "strike", "e1")
	act(f, "e1", "strike", "p1")    # p1 dead
	act(f, "e2", "strike", "p2")    # p2 dead, last ally
	expect(f.state["phase"] == "ENDED" and f.state["outcome"] == "defeat", "defeat")
	expect(turns(f) == ["p1", "e1", "e2"], "no turn after the last ally died: %s" % [turns(f)])


func test_6_retreat_on_party_turn() -> void:
	var f := started()
	expect(f.fire("retreat"), "p1 retreats on its turn")
	check_invariants(f)
	expect(f.state["phase"] == "ENDED" and f.state["outcome"] == "retreat", "retreat outcome")
	expect(turns(f) == ["p1"], "no further turns: %s" % [turns(f)])
	var g := started()
	act(g, "p1", "strike", "e1")
	var h := g.state_hash()
	expect(not g.fire("retreat"), "retreat rejected on an enemy turn (e1)")
	expect(g.state_hash() == h, "state unchanged after the rejected retreat")


func test_7_invalid_event_rejected() -> void:
	var s := Flow.new(units())
	var h := s.state_hash()
	expect(not s.fire("act", {"actor": "p1", "action": "strike", "target": "e1"}), "SETUP rejects act")
	expect(s.state_hash() == h, "SETUP unchanged")
	var f := started()
	act(f, "p1", "reckless", "e1")  # e1 dead, e2 to act
	var dump := f.to_json()
	h = f.state_hash()
	var bad: Array = [
		["start", {}], ["resolved", {}], ["next_round", {}], ["side_wiped", {}], ["bogus", {}],
		["act", {"actor": "p1", "action": "strike", "target": "p2"}],   # not the actor
		["act", {"actor": "e2", "action": "strike", "target": "e1"}],   # own side
		["act", {"actor": "e2", "action": "strike", "target": "p9"}],   # unknown target
		["act", {"actor": "e2", "action": "fireball", "target": "p1"}], # unknown action
		["act", {"actor": "e2", "action": "strike", "target": "e1"}],   # dead target
		["act", {}],
	]
	for b: Array in bad:
		expect(not f.fire(b[0], b[1]), "rejected: %s %s" % [b[0], b[1]])
	expect(f.state_hash() == h and f.to_json() == dump, "state unchanged after %d rejected events" % bad.size())
	act(f, "e2", "strike", "p1")
	expect(f.state["actor"] == "p2", "the flow continues normally afterwards")


# Long scenario to victory over 3 rounds, with deaths, used for the save/restore case.
const SCRIPT: Array = [
	["p1", "strike", "e1"], ["e1", "strike", "p1"], ["e2", "strike", "p2"], ["p2", "strike", "e1"],
	["p1", "strike", "e1"], ["e2", "strike", "p1"], ["p2", "reckless", "e2"],
	["p1", "strike", "e2"],
]


func test_8_save_restore_mid_round() -> void:
	var full := started()
	for c: Array in SCRIPT:
		act(full, c[0], c[1], c[2])
	expect(full.state["outcome"] == "victory", "uninterrupted run ends in victory")
	var final_hash := full.state_hash()
	var mid_round := 0
	for k: int in range(SCRIPT.size() + 1):
		var a := started()
		for c: Array in SCRIPT.slice(0, k):
			act(a, c[0], c[1], c[2])
		if not a.state["acted"].is_empty() and a.state["phase"] == "AWAIT_COMMAND":
			mid_round += 1
		var saved := a.to_json()
		var b := Flow.new()
		expect(b.load_json(saved), "restore at step %d" % k)
		expect(b.state_hash() == a.state_hash(), "restored state equals saved state at step %d" % k)
		for c: Array in SCRIPT.slice(k):
			act(b, c[0], c[1], c[2])
		expect(b.state_hash() == final_hash, "continuation from step %d gives the uninterrupted final hash" % k)
	expect(mid_round >= 5, "at least 5 of the save points are mid-round (got %d)" % mid_round)
	print("E03 case 8: final hash %s, %d save points, %d mid-round" % [final_hash, SCRIPT.size() + 1, mid_round])


# --- probes (not among the 8 required cases) ----------------------------------------------------

func probe_mutual_wipe() -> void:
	var f := started(units({"p1": {"hp": 4}, "p2": {"hp": 1}, "e2": {"hp": 3}}))
	act(f, "p1", "strike", "e2")    # e2 dead
	act(f, "e1", "strike", "p2")    # p2 dead
	act(f, "p1", "reckless", "e1")  # round 2: kills e1 and itself
	expect(living("party", f).is_empty() and living("enemy", f).is_empty(), "both sides wiped")
	expect(f.state["outcome"] == "defeat", "mutual wipe is a defeat (prototype rule)")


func living(side: String, f: Flow) -> Array[String]:
	return f.living(side)


func probe_off_table_check_bites() -> void:
	var f := started()
	act(f, "p1", "strike", "e1")
	var forged: Array = f.state["transitions"].duplicate()
	forged.append("AWAIT_COMMAND|next_round|ROUND_START")
	expect(table_violations(forged) == ["AWAIT_COMMAND|next_round|ROUND_START"], "the (b) check flags a forged off-table transition")
	expect(table_violations(f.state["transitions"]).is_empty(), "and accepts the real log")


func probe_dump_is_json() -> void:
	var f := started()
	act(f, "p1", "reckless", "e1")
	var text := f.to_json()
	expect(JSON.parse_string(text) is Dictionary, "the dump is JSON")
	var file := FileAccess.open("res://results/e03_dump_mid_round.json", FileAccess.WRITE)
	expect(file != null, "dump written")
	if file:
		file.store_string(text + "\n")


# --- (d) added with the start-of-round phase ---------------------------------------------------

func test_9_round_start_phase() -> void:
	var f := started(units({"e1": {"burn": 2}}))
	var ev: Array = f.state["events"]
	expect(ev[1]["type"] == "hit" and ev[1]["unit"] == "e1" and ev[1]["source"] == "round_start", "burn applied after round_started, before the first turn: %s" % [ev.slice(0, 3)])
	expect(f.state["units"]["e1"]["hp"] == 4 and f.state["actor"] == "p1", "e1 6 -> 4, then p1's turn")
	act(f, "p1", "strike", "e2")
	act(f, "e1", "strike", "p1")
	act(f, "e2", "strike", "p2")
	act(f, "p2", "strike", "e2")
	expect(f.state["units"]["e1"]["hp"] == 2 and of_type(f, "hit").filter(func(e: Dictionary) -> bool: return e["source"] == "round_start").size() == 2, "burn applied once per round")
	var g := started(units({"e1": {"hp": 2, "burn": 2}}))
	expect(round_turns(g, 1) == ["p1"] and not "e1" in turns(g), "a unit burned to death at round start gets no turn")
	var w := started(units({"e1": {"hp": 1, "burn": 1}, "e2": {"hp": 2, "burn": 2}}))
	check_invariants(w)
	expect(w.state["outcome"] == "victory" and turns(w).is_empty(), "burn kills the last enemy at round start: victory, no turn")
	expect(w.state["transitions"][-1] == "ROUND_EFFECTS|round_effects_wiped|ENDED", "ended from ROUND_EFFECTS")
