extends SceneTree
## #293: every Canto I character sheet in spec §5.1 is imported with the agreed layout. Headless.

const FULL := ["awakened", "julian", "alice", "knight", "knight_r1", "knight_r2", "rogue", "rogue_r1", "rogue_r2", "barber", "barber_r1",
	"barber_r2", "dustreader", "dustreader_r1", "dustreader_r2", "priestess", "priestess_r1", "priestess_r2"]

var failures: Array[String] = []


func _initialize() -> void:
	_run.call_deferred()


func _run() -> void:
	for id in FULL:
		var d54: bool = id == "awakened" or id.begins_with("knight")
		_check_walk(CharacterArt.frames(id, false), id, Vector2(64, 64) if d54 else Vector2(32, 48), 4 if d54 else 2)
		var combat := CharacterArt.frames(id, true)
		_check(combat != null and combat.get_animation_names().size() >= 9 and combat.has_animation(&"death")
			and combat.get_frame_texture(&"idle", 0).get_size() == (Vector2(256, 256) if d54 else Vector2(128, 160)),
			"%s has its own combat clips at the agreed density" % id)
	for id in ["merchant", "old_woman", "child"]:
		_check_walk(PhaseArt.frames(id, "town", false), id, Vector2(32, 48), 2)
	for id in ["corwin", "marta", "ines", "odo", "pell"]:
		var idle := PhaseArt.texture("npcs", id)
		_check(idle != null and idle.get_size() == Vector2(32, 48), "keeper %s: idle" % id)
	var wake := PhaseArt.frames("awakened_wake", "story", false)
	_check(wake != null and wake.get_frame_count(&"wake") == 6 and wake.get_frame_texture(&"wake", 0).get_size() == Vector2(32, 48),
		"the Awakened's wake-up resource has six grounded frames")
	var moods := ["steady", "strained", "afraid", "dying"]
	for id in ["awakened", "julian", "alice"]:
		_check_portraits(id, moods + ["surprised", "doubtful"])
	for id in FULL.slice(3):
		_check_portraits(id, moods)
	_check_portraits("merchant", ["steady", "surprised", "doubtful"])
	if failures.is_empty():
		print("characters_test: PASS")
		quit(0)
	else:
		for failure in failures:
			push_error("characters_test: FAIL " + failure)
		quit(1)


func _check_walk(walk: SpriteFrames, id: String, size: Vector2, frames: int) -> void:
	var valid := walk != null
	if valid:
		var directions := CharacterArt.MAP_DIRECTIONS if frames == 4 else ["S", "E", "N", "W"]
		for direction: String in directions:
			var clip := StringName("walk_" + direction)
			valid = valid and walk.has_animation(clip) and walk.get_frame_count(clip) == frames \
				and walk.get_frame_texture(clip, 0).get_size() == size
	_check(valid, "%s exploration contacts and dimensions" % id)


func _check_portraits(id: String, moods: Array) -> void:
	for mood: String in moods:
		var texture := PhaseArt.texture("expressions", id + "/" + mood)
		_check(texture != null and texture.get_size() == Vector2(132, 132), "%s %s portrait" % [id, mood])


func _check(ok: bool, what: String) -> void:
	if not ok:
		failures.append(what)
