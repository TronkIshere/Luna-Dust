## E-03 combat-flow state machine (disposable prototype, #18). Not production code.
## Engine-light on purpose: no Node, signal, timer, scene or await. Only Dictionary, Array, String
## and JSON, so the same table and handlers could live in Godot or in Java (ADR-01 stays open).
extends RefCounted

# The whole flow, one transition per line: "STATE|event" -> next STATE.
# Nothing else may change state.phase.
const TRANSITIONS: Dictionary = {
	"SETUP|start": "ROUND_START",
	"ROUND_START|order_ready": "SELECT_ACTOR",
	"SELECT_ACTOR|actor_selected": "AWAIT_COMMAND",
	"SELECT_ACTOR|round_complete": "ROUND_END",
	"AWAIT_COMMAND|act": "RESOLVING",
	"AWAIT_COMMAND|retreat": "ENDED",
	"RESOLVING|resolved": "TURN_END",
	"TURN_END|next_turn": "SELECT_ACTOR",
	"TURN_END|side_wiped": "ENDED",
	"ROUND_END|next_round": "ROUND_START",
	"SELECT_ACTOR|apply_round_effects": "ROUND_EFFECTS",
	"ROUND_EFFECTS|effects_done": "SELECT_ACTOR",
	"ROUND_EFFECTS|round_effects_wiped": "ENDED",
}

# States the machine leaves on its own. It rests (waits for a command) only in the others.
const AUTO_STATES: Array[String] = [
	"ROUND_START",
	"SELECT_ACTOR",
	"RESOLVING",
	"TURN_END",
	"ROUND_END",
	"ROUND_EFFECTS",
]

# The 2 actions every unit has. "reckless" hurts the user too, so a unit can die in its own action.
const ACTIONS: Dictionary = {
	"strike": {"bonus": 0, "recoil": 0},
	"reckless": {"bonus": 3, "recoil": 4},
}

# More automatic steps than one command can need (a whole round is about 15).
const MAX_AUTO_STEPS := 100

var state: Dictionary


## units: {id: {"side": "party"|"enemy", "hp": int, "atk": int, "spd": int}}
func _init(units: Dictionary = {}) -> void:
	state = {
		"phase": "SETUP", "round": 0, "units": units.duplicate(true), "acted": [],
		"actor": "", "pending": {}, "outcome": "", "seq": 0, "transitions": [], "events": [],
	}


## The only entry point for commands. Returns false, and changes nothing, when the event has no
## transition from the current state or its payload is invalid.
func fire(event: String, payload: Dictionary = {}) -> bool:
	if not TRANSITIONS.has("%s|%s" % [state["phase"], event]) or not _guard(event, payload):
		return false
	_take(event, payload)
	var steps := 0
	while state["phase"] in AUTO_STATES:
		steps += 1
		if steps > MAX_AUTO_STEPS:
			state["phase"] = "STUCK"  # a flow bug that never comes to rest stops here, it never hangs
			break
		_take(_auto_event(), {})
	return true


func to_json() -> String:
	return JSON.stringify(state, "\t")


## Replaces the state with a saved one. JSON numbers come back as floats, so they are made ints again.
func load_json(text: String) -> bool:
	var parsed: Variant = JSON.parse_string(text)
	if not parsed is Dictionary:
		return false
	state = _ints(parsed)
	return true


func state_hash() -> String:
	return JSON.stringify(state, "", true).sha256_text()


func living(side: String) -> Array[String]:
	var ids: Array[String] = []
	for id: String in state["units"]:
		if state["units"][id]["side"] == side and state["units"][id]["hp"] > 0:
			ids.append(id)
	return ids


# Turn order is recomputed from living units each time (R-3 REC-6): speed desc, then id asc.
func _next_actor() -> String:
	var ready: Array[String] = []
	for id: String in state["units"]:
		if state["units"][id]["hp"] > 0 and not id in state["acted"]:
			ready.append(id)
	ready.sort_custom(func(a: String, b: String) -> bool:
		var sa: int = state["units"][a]["spd"]
		var sb: int = state["units"][b]["spd"]
		return sa > sb or (sa == sb and a < b))
	return ready[0] if not ready.is_empty() else ""


func _guard(event: String, payload: Dictionary) -> bool:
	match event:
		"act":
			var target: String = payload.get("target", "")
			return (payload.get("actor", "") == state["actor"]
				and ACTIONS.has(payload.get("action", ""))
				and state["units"].has(target)
				and state["units"][target]["hp"] > 0
				and state["units"][target]["side"] != state["units"][state["actor"]]["side"])
		"retreat":
			return state["units"][state["actor"]]["side"] == "party"
	return true


# Which event an automatic state fires next. Every answer must be a key in TRANSITIONS.
func _auto_event() -> String:
	match state["phase"]:
		"ROUND_START":
			return "order_ready"
		"SELECT_ACTOR":
			if state.get("effects_round", 0) != state["round"]:
				return "apply_round_effects"
			return "actor_selected" if _next_actor() != "" else "round_complete"
		"RESOLVING":
			return "resolved"
		"TURN_END":
			return "side_wiped" if living("party").is_empty() or living("enemy").is_empty() else "next_turn"
		"ROUND_END":
			return "next_round"
		"ROUND_EFFECTS":
			return "round_effects_wiped" if living("party").is_empty() or living("enemy").is_empty() else "effects_done"
	return ""


func _take(event: String, payload: Dictionary) -> void:
	var from: String = state["phase"]
	# An off-table step is never silently taken: the phase becomes OFF_TABLE and the run stops.
	var to: String = TRANSITIONS.get("%s|%s" % [from, event], "OFF_TABLE")
	match event:
		"order_ready":
			state["round"] += 1
			state["acted"] = []
			_emit({"type": "round_started", "round": state["round"]})
		"actor_selected":
			state["actor"] = _next_actor()
			_emit({"type": "turn_started", "unit": state["actor"]})
		"round_complete":
			_emit({"type": "round_ended", "round": state["round"]})
		"act":
			state["pending"] = payload.duplicate(true)
		"retreat":
			_end_turn()
			_end_combat("retreat")
		"resolved":
			_resolve()
		"next_turn":
			_end_turn()
		"side_wiped":
			_end_turn()
			# Prototype rule: a mutual wipe is a defeat (the party has no living unit).
			_end_combat("defeat" if living("party").is_empty() else "victory")
		"apply_round_effects":
			# Start-of-round effects: each living unit with "burn" takes that much damage, in id order.
			state["effects_round"] = state["round"]
			var ids: Array = state["units"].keys()
			ids.sort()
			for id: String in ids:
				if state["units"][id]["hp"] > 0 and state["units"][id].get("burn", 0) > 0:
					_damage(id, state["units"][id]["burn"], "round_start")
		"round_effects_wiped":
			_end_combat("defeat" if living("party").is_empty() else "victory")
	state["phase"] = to
	state["transitions"].append("%s|%s|%s" % [from, event, to])


func _resolve() -> void:
	var p: Dictionary = state["pending"]
	var action: Dictionary = ACTIONS[p["action"]]
	var attacker: Dictionary = state["units"][p["actor"]]
	_damage(p["target"], attacker["atk"] + action["bonus"], p["actor"])
	if action["recoil"] > 0:
		_damage(p["actor"], action["recoil"], p["actor"])
	state["pending"] = {}


func _damage(id: String, amount: int, source: String) -> void:
	var unit: Dictionary = state["units"][id]
	unit["hp"] = maxi(unit["hp"] - amount, 0)
	_emit({"type": "hit", "unit": id, "amount": amount, "source": source, "hp": unit["hp"]})
	if unit["hp"] == 0:
		_emit({"type": "unit_died", "unit": id})


func _end_turn() -> void:
	_emit({"type": "turn_ended", "unit": state["actor"]})
	state["acted"].append(state["actor"])
	state["actor"] = ""


func _end_combat(outcome: String) -> void:
	state["outcome"] = outcome
	_emit({"type": "combat_ended", "outcome": outcome})


func _emit(event: Dictionary) -> void:
	state["seq"] += 1
	event["seq"] = state["seq"]
	state["events"].append(event)


# shortcut: every number in this model is an int, so any whole float becomes an int; upgrade if a
# real-valued field is added.
static func _ints(v: Variant) -> Variant:
	if v is float and v == floorf(v):
		return int(v)
	if v is Dictionary:
		var d: Dictionary = {}
		for k: Variant in v:
			d[k] = _ints(v[k])
		return d
	if v is Array:
		var a: Array = []
		for x: Variant in v:
			a.append(_ints(x))
		return a
	return v
