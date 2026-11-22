## E-01 spec tests, identical for both variants. They use only the battle API both variants expose:
## units(), hp_of(name), find(name).is_alive(), hero_attack(name), enemy_phase().
## Run: godot --headless --path prototypes/e01/godot --script res://tests/e01_tests.gd -- comp|inh
extends SceneTree

var _variant := ""
var _checks := 0
var _failures := 0
var _battles: Array[Node] = []


func _initialize() -> void:
	var args := OS.get_cmdline_user_args()
	_variant = args[0] if args.size() > 0 else ""
	if _variant not in ["comp", "inh"]:
		printerr("usage: -- comp|inh")
		quit(2)
		return
	# Nodes get _ready() only once the main loop runs, so the tests start on the first frame.
	process_frame.connect(_run, CONNECT_ONE_SHOT)


func _run() -> void:
	for m in get_method_list():
		var test_name: String = m["name"]
		if not test_name.begins_with("test_"):
			continue
		var before := _failures
		# A script error aborts the test and returns null instead of true: count it as a failure.
		if call(test_name) != true:
			_failures += 1
			printerr("E01 %s ABORTED %s" % [_variant, test_name])
		for b in _battles:
			b.free()
		_battles.clear()
		print("E01 %s %s %s" % [_variant, "PASS" if _failures == before else "FAIL", test_name])
	print("E01 %s SUMMARY checks=%d failures=%d" % [_variant, _checks, _failures])
	quit(1 if _failures > 0 else 0)


func _battle(extra: Array[String] = []) -> Node:
	var b: Node = (load("res://%s/battle.tscn" % _variant) as PackedScene).instantiate()
	for unit_name in extra:
		b.add_child((load("res://%s/units/%s.tscn" % [_variant, unit_name]) as PackedScene).instantiate())
	root.add_child(b)
	_battles.append(b)
	return b


func _check(label: String, actual: Variant, expected: Variant) -> void:
	_checks += 1
	if actual != expected:
		_failures += 1
		printerr("E01 %s CHECK FAILED %s: got %s, expected %s" % [_variant, label, actual, expected])


func _hps(b: Node) -> Array:
	var out := []
	for u in b.units():
		out.append(b.hp_of(u.name))
	return out


# Change 2 (new character stat): the Warden has armor 2; every hit it takes deals max(1, damage - armor).
# Enemies have no armor (test_hero_attack still deals the full 6). Expected HP values below include it.
func test_shows_three_units() -> bool:
	var b := _battle()
	var names := []
	var sides := []
	for u in b.units():
		names.append(String(u.name))
		sides.append(String(u.side))
	_check("names", names, ["Warden", "Ghoul", "Wisp"])
	_check("sides", sides, ["party", "enemy", "enemy"])
	_check("hp", _hps(b), [30, 12, 8])
	return true


func test_hero_attack() -> bool:
	var b := _battle()
	b.hero_attack("Ghoul")
	_check("ghoul hp", b.hp_of("Ghoul"), 6)
	return true


func test_enemy_phase_nobody_hurt() -> bool:
	var b := _battle()
	b.enemy_phase()
	_check("hp", _hps(b), [27, 12, 8])
	return true


func test_wisp_heals_most_damaged_ally() -> bool:
	var b := _battle()
	b.hero_attack("Ghoul")
	b.enemy_phase()
	_check("hp", _hps(b), [26, 9, 8])  # change 3: Ghoul at 6/12 is enraged, hits twice
	return true


# Rubric change (E-01 criterion c): the Wisp never heals itself; nobody else is hurt, so it attacks.
func test_wisp_does_not_heal_itself() -> bool:
	var b := _battle()
	b.hero_attack("Wisp")
	b.enemy_phase()
	_check("hp", _hps(b), [27, 12, 2])
	return true


func test_dead_unit_does_not_act() -> bool:
	var b := _battle()
	b.hero_attack("Wisp")
	b.hero_attack("Wisp")
	_check("wisp dead", b.find("Wisp").is_alive(), false)
	b.hero_attack("Wisp")
	b.enemy_phase()
	_check("hp", _hps(b), [28, 12, 0])
	return true


# Change 1: third enemy "Husk" (HP 10, power 3): attacks the weakest hostile;
# new behaviour: when it dies, it deals 4 damage once to every living hostile.
func test_husk_attacks() -> bool:
	var b := _battle(["husk"])
	b.enemy_phase()
	_check("hp", _hps(b), [26, 12, 8, 10])
	return true


func test_husk_death_burst() -> bool:
	var b := _battle(["husk"])
	b.hero_attack("Husk")
	b.hero_attack("Husk")
	_check("husk dead", b.find("Husk").is_alive(), false)
	_check("hp after burst", _hps(b), [28, 12, 8, 0])
	b.hero_attack("Husk")
	_check("burst only once", _hps(b), [28, 12, 8, 0])
	return true


# Change 3 (existing behaviour changed): a Ghoul at or below half its max HP attacks twice per turn.
# Only the Ghoul: the Husk keeps attacking once. (test_wisp_heals_most_damaged_ally covers the Ghoul.)
func test_ghoul_not_enraged_above_half() -> bool:
	var b := _battle()
	b.hero_attack("Wisp")
	b.hero_attack("Wisp")
	b.enemy_phase()
	_check("hp", _hps(b), [28, 12, 0])
	return true


func test_husk_not_enraged() -> bool:
	var b := _battle(["husk"])
	b.hero_attack("Wisp")
	b.hero_attack("Wisp")
	b.hero_attack("Husk")
	b.enemy_phase()
	_check("hp", _hps(b), [27, 12, 0, 4])
	return true
