extends SceneTree
## #329: verify the registered character resources used by the Canto client.

const NPCS := "res://assets/art/characters/canto_npcs/"
const FULL := ["awakened", "julian", "alice", "knight", "knight_r1", "knight_r2", "rogue", "rogue_r1", "rogue_r2", "barber", "barber_r1",
	"barber_r2", "dustreader", "dustreader_r1", "dustreader_r2", "priestess", "priestess_r1", "priestess_r2"]

var failures: Array[String] = []


func _initialize() -> void:
	_run.call_deferred()


func _run() -> void:
	for id: String in FULL:
		var combat := CharacterArt.frames(id, true)
		_check(combat != null and combat.has_animation(&"idle")
			and combat.get_frame_texture(&"idle", 0).get_size() == Vector2(256, 256), id + " combat SpriteFrames")
		var guest := id in ["julian", "alice"]
		var walk := load(NPCS + id + ".tres") as SpriteFrames if guest else CharacterArt.frames(id, false)
		var headings := ["S", "E", "N", "W"] if guest else CharacterArt.MAP_DIRECTIONS
		var size := Vector2(64, 96) if guest else Vector2(64, 64)
		for direction: String in headings:
			var clip := StringName("walk_" + direction)
			_check(walk != null and walk.has_animation(clip) and walk.get_frame_count(clip) == 4
				and walk.get_frame_texture(clip, 0).get_size() == size, id + " authored " + str(clip))
	for id: String in ["dust_merchant", "old_woman", "child", "corwin", "marta", "ines", "odo", "pell"]:
		var npc := load(NPCS + id + ".tres") as SpriteFrames
		_check(npc != null and npc.get_frame_count(&"idle") == 2, id + " has its own idle and gesture")
	var wake := CharacterArt.AWAKENED_WAKE
	_check(wake.get_frame_count(&"wake") == 6 and not wake.get_animation_loop(&"wake"), "Awakened has six wake poses")
	for index in wake.get_frame_count(&"wake"):
		var pose := wake.get_frame_texture(&"wake", index)
		_check(pose.get_size() == Vector2(32, 48) and CharacterArt.silhouette(pose).end.y == 45, "Wake frame %d is registered" % index)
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


func _portrait(id: String, frames: int, what: String) -> void:
	var texture: Texture2D = load("res://assets/art/portraits/%s.png" % id)
	_check(texture != null and texture.get_size() == Vector2(96 * frames, 96), "portraits " + what)


func _check(ok: bool, what: String) -> void:
	if not ok:
		failures.append(what)
