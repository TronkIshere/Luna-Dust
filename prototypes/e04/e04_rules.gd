## E-04 rules (disposable prototype, #19). Resolves the one attack into ordered, sequence-numbered events.
## Engine-light: no Node, signal, timer or await; its own seeded RNG. Presentation never sees this object.
extends RefCounted

const HERO := "hero"
const FOE := "wraith"

var state: Dictionary
var _rng := RandomNumberGenerator.new()


func _init(battle_seed: int) -> void:
	_rng.seed = battle_seed
	state = {"seed": battle_seed, "ended": false, "attacks": 0, "log": [],
		"units": {HERO: {"hp": 30, "atk": 6}, FOE: {"hp": 40, "atk": 0}}}


## HERO strikes FOE once. Returns copies of only the events this call produced.
func attack() -> Array:
	assert(not state.ended)
	var first: int = state.log.size()
	state.attacks += 1
	_emit({"type": "attack_started", "actor": HERO, "target": FOE})
	var foe: Dictionary = state.units[FOE]
	var roll := _rng.randi_range(1, 100)
	var amount := 0
	if roll > 10:
		amount = state.units[HERO].atk + _rng.randi_range(0, 4)
		if roll > 85:
			amount *= 2
	foe.hp = maxi(0, foe.hp - amount)
	_emit({"type": "hit_resolved", "actor": HERO, "target": FOE, "amount": amount,
		"miss": roll <= 10, "crit": roll > 85, "hp_after": foe.hp})
	if foe.hp == 0:
		_emit({"type": "unit_died", "unit": FOE})
		_emit({"type": "combat_ended", "winner": "party"})
		state.ended = true
	# Copies: a presenter that edits an event must not be able to edit the rules' log.
	return state.log.slice(first).duplicate(true)


func _emit(e: Dictionary) -> void:
	e["seq"] = state.log.size()
	state.log.append(e)


## SHA-256 of the whole state (log included) plus the rules RNG position.
func state_hash() -> String:
	return JSON.stringify({"state": state, "rng": str(_rng.state)}, "", true).sha256_text()
