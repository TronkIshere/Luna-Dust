extends SceneTree
## #293: every Canto I character sheet in spec §5.1 is imported with the agreed layout. Headless.

const ART := "res://assets/art/characters/"
const FULL := ["awakened", "julian", "alice", "knight", "knight_r1", "knight_r2", "rogue", "rogue_r1", "rogue_r2", "barber", "barber_r1",
	"barber_r2", "dustreader", "dustreader_r1", "dustreader_r2", "priestess", "priestess_r1", "priestess_r2"]

var failures: Array[String] = []


func _initialize() -> void:
	_run.call_deferred()


func _run() -> void:
	for id in FULL:
		_sheet(id + "_map.png", Vector2(32 * 7, 48 * 4), "%s exploration: 4 directions x (idle, walk 4, interact 2)" % id)
		_sheet(id + "_rig.png", Vector2(80 * 10, 160), "%s combat rig: 10 key frames" % id)
		_check(FileAccess.file_exists(ART + id + "_map.json"), "%s exploration sheet has its frame JSON" % id)
	for id in ["merchant", "old_woman", "child"]:
		_sheet(id + "_map.png", Vector2(32 * 5, 48 * 4), "%s: 4 directions x (idle, walk 4)" % id)
	for id in ["corwin", "marta", "ines", "odo", "pell"]:
		_sheet(id + "_map.png", Vector2(32, 48), "keeper %s: idle" % id)
	_sheet("awakened_wake.png", Vector2(32 * 6, 48), "the Awakened's wake-up: 6 frames")
	# expression portraits (#296, D-47): 96x96 detail tier
	for id in ["awakened", "julian", "alice"]:
		_portrait(id, 6, "%s: steady, strained, afraid, dying, surprised, doubtful" % id)
	for id in FULL.slice(3):
		_portrait(id, 4, "%s: steady, strained, afraid, dying" % id)
	_portrait("merchant", 3, "merchant: steady, surprised, doubtful")
	if failures.is_empty():
		print("characters_test: PASS")
		quit(0)
	else:
		for failure in failures:
			push_error("characters_test: FAIL " + failure)
		quit(1)


func _sheet(file: String, size: Vector2, what: String) -> void:
	var texture: Texture2D = load(ART + file)
	_check(texture != null and texture.get_size() == size, what)


func _portrait(id: String, frames: int, what: String) -> void:
	var texture: Texture2D = load("res://assets/art/portraits/%s.png" % id)
	_check(texture != null and texture.get_size() == Vector2(96 * frames, 96), "portraits " + what)


func _check(ok: bool, what: String) -> void:
	if not ok:
		failures.append(what)
