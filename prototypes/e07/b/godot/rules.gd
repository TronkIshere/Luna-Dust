extends RefCounted
# Option B: E-07 rules in GDScript per shared/SPEC.md. Pure: no I/O, no clock. Must agree with b/java/E07Rules.java
# on every shared vector (conformance). Disposable prototype.

const M := 0xFFFFFFFF

var weapons: Dictionary
var skills: Dictionary
var statuses: Dictionary
var rx := 0  # PRNG state of the current command

func _init(content: Dictionary) -> void:
	weapons = content["weapons"]
	skills = content["skills"]
	statuses = content["statuses"]

func rng_init(seed: int, seq: int) -> void:
	var x := (seed ^ (seq * 0x9E3779B1)) & M
	x ^= x >> 16
	x = (x * 0x045D9F3B) & M
	x ^= x >> 16
	rx = x if x != 0 else 0x6D2B79F5

func next() -> int:
	rx ^= (rx << 13) & M
	rx ^= rx >> 17
	rx ^= (rx << 5) & M
	return rx

func d100() -> int:
	return next() % 100 + 1

func below(n: int) -> int:
	return next() % n

static func mod(x: int) -> int:
	return x - 10

# Truncating division toward zero, as in Java (GDScript int "/" already truncates; kept explicit for the spec).
static func tdiv(a: int, b: int) -> int:
	return a / b

func create(setup: Dictionary) -> Dictionary:
	var units := []
	for m in setup["units"]:
		var u := {"id": m["id"], "weapon": m["weapon"], "side": int(m["side"]), "max_hp": int(m["hp"]),
			"hp": int(m.get("cur_hp", m["hp"])), "str": int(m["str"]), "dex": int(m["dex"]), "lck": int(m["lck"]),
			"vit": int(m["vit"]), "prot": int(m["prot"]), "dodge": int(m["dodge"]), "resist": int(m["resist"]),
			"dead": false, "statuses": []}
		u["lb"] = u["hp"] == 0
		for s in m.get("statuses", []):
			u["statuses"].append({"id": s["id"], "stacks": int(s["stacks"]), "turns": int(s["turns"])})
		units.append(u)
	return {"units": units, "seed": int(setup["seed"]), "light": int(setup.get("light", 0)), "turn": 0, "seq": 0, "over": false}

func kind(sid: String) -> String:
	return statuses[sid]["kind"]

func apply(s: Dictionary, skill_id: String, target: int) -> Array:
	var ev := []
	var a: Dictionary = s["units"][s["turn"]]
	if s["over"]:
		return ["reject:over"]
	if not skills.has(skill_id):
		return ["reject:skill"]
	if target < 0 or target >= s["units"].size():
		return ["reject:target"]
	var t: Dictionary = s["units"][target]
	if t["dead"]:
		return ["reject:dead"]
	if t["side"] == a["side"]:
		return ["reject:side"]
	var skill: Dictionary = skills[skill_id]
	s["seq"] += 1
	rng_init(s["seed"], s["seq"])
	for st in a["statuses"].duplicate():
		if kind(st["id"]) != "dot":
			continue
		ev.append("tick:%s:%d" % [a["id"], st["stacks"]])
		var pend := damage(a, st["stacks"], ev)
		st["turns"] -= 1
		if st["turns"] <= 0:
			a["statuses"].erase(st)
			ev.append("expire:%s:%s" % [a["id"], st["id"]])
		if pend:
			death_check(a, ev)
		if a["dead"]:
			advance(s, ev)
			return ev
	for st in a["statuses"].duplicate():
		if kind(st["id"]) != "skip":
			continue
		ev.append("skip:" + a["id"])
		a["statuses"].erase(st)
		ev.append("expire:%s:%s" % [a["id"], st["id"]])
		advance(s, ev)
		return ev
	var w: Dictionary = weapons[a["weapon"]]
	var hit := clampi(int(skill["acc"]) + int(w["acc"]) + mod(a["dex"]) + s["light"] - t["dodge"], 5, 95)
	if d100() > hit:
		ev.append("miss:%s:%s" % [a["id"], t["id"]])
		advance(s, ev)
		return ev
	var crit_pct := clampi(int(w["crit"]) + int(skill["crit"]) + tdiv(mod(a["lck"]), 2) + s["light"], 0, 40)
	var crit := d100() <= crit_pct
	var roll := int(w["min"]) + below(int(w["max"]) - int(w["min"]) + 1)
	var dmg := maxi(1, tdiv(roll * int(skill["pct"]) * (100 + 3 * mod(a["str"])), 10000))
	if crit:
		dmg = tdiv(dmg * 3, 2)
	var wk_expired := false
	for wk in a["statuses"]:  # Weaken: -25 % per stack after crit, before PROT; one turn per hit
		if wk["id"] == "weaken":
			dmg = maxi(1, tdiv(dmg * (100 - 25 * wk["stacks"]), 100))
			wk["turns"] -= 1
			if wk["turns"] <= 0:
				a["statuses"].erase(wk)
				wk_expired = true
			break
	var p := clampi(t["prot"], 0, 60)
	dmg = tdiv(dmg * (100 - p) + 99, 100)
	ev.append("hit:%s:%s:%d:%d" % [a["id"], t["id"], dmg, 1 if crit else 0])
	if wk_expired:
		ev.append("expire:%s:weaken" % a["id"])
	var pending := damage(t, dmg, ev)
	for e in skill["effects"]:
		if t["dead"]:
			break
		var sid: String = e["status"]
		var land := clampi(int(e["chance"]) - t["resist"], 5, 95)
		if d100() <= land:
			var def: Dictionary = statuses[sid]
			var st: Variant = null
			for x in t["statuses"]:
				if x["id"] == sid:
					st = x
			if st == null:
				st = {"id": sid, "stacks": 1, "turns": int(def["turns"])}
				t["statuses"].append(st)
			else:
				st["stacks"] = mini(int(def["max_stacks"]), st["stacks"] + 1)
				st["turns"] = int(def["turns"])
			ev.append("status:%s:%s:%d" % [t["id"], sid, st["stacks"]])
	if pending:
		death_check(t, ev)
	advance(s, ev)
	return ev

func damage(u: Dictionary, dmg: int, ev: Array) -> bool:
	if u["lb"]:
		return true
	u["hp"] = maxi(0, u["hp"] - dmg)
	if u["hp"] == 0:
		u["lb"] = true
		ev.append("lastbreath:" + u["id"])
	return false

func death_check(u: Dictionary, ev: Array) -> void:
	var resist := clampi(30 + 2 * mod(u["vit"]), 10, 60)
	if d100() <= resist:
		ev.append("survive:" + u["id"])
	else:
		u["dead"] = true
		u["statuses"].clear()
		ev.append("death:" + u["id"])

func advance(s: Dictionary, ev: Array) -> void:
	var alive := [false, false]
	for u in s["units"]:
		if not u["dead"]:
			alive[u["side"]] = true
	if not alive[0] or not alive[1]:
		s["over"] = true
		ev.append("over:%d" % (0 if alive[0] else 1))
		return
	var n: int = s["units"].size()
	for k in range(1, n + 1):
		var j: int = (s["turn"] + k) % n
		if not s["units"][j]["dead"]:
			s["turn"] = j
			return

static func canonical(s: Dictionary) -> String:
	var b := PackedStringArray()
	for u in s["units"]:
		var sts := ""
		for st in u["statuses"]:
			sts += "%s:%d:%d;" % [st["id"], st["stacks"], st["turns"]]
		b.append("%s,%d,%d,%d,[%s]" % [u["id"], u["hp"], 1 if u["lb"] else 0, 1 if u["dead"] else 0, sts])
	return "|".join(b) + "|t%d|s%d|o%d" % [s["turn"], s["seq"], 1 if s["over"] else 0]

static func hash_state(s: Dictionary) -> String:
	var h := 2166136261
	for c in canonical(s).to_ascii_buffer():
		h ^= c
		h = (h * 16777619) & M
	return "%08x" % h
