extends SceneTree

const LocalAdapter = preload("res://src/session/local_session.gd")
const BOOT := "res://scenes/boot.tscn"
const TITLE := "res://scenes/title.tscn"

var failures := 0


func _initialize() -> void:
	_run.call_deferred()


func _run() -> void:
	var router := root.get_node("SceneRouter")
	check(router.go_to(BOOT) == OK, "Boot loads")
	await scene_changed
	check(current_scene.scene_file_path == BOOT, "Boot is active")
	check(router.go_to("res://scenes/missing.tscn") == ERR_FILE_NOT_FOUND, "Missing scene returns an error")
	check(current_scene.scene_file_path == BOOT, "Rejected route preserves the current scene")

	var button := current_scene.get_node_or_null("Dev/Navigate") as Button  # the legacy slice entry, moved under Dev by #299
	if button == null:
		push_error("Boot is missing its original navigation button.")
		CantoAudio.for_tree(self).request_quit(1)
		return
	button.pressed.emit()
	await scene_changed
	check(current_scene.scene_file_path == TITLE, "Boot button navigates to Title")
	check(router.go_to(BOOT) == OK, "Router accepts a return to Boot")
	await scene_changed
	check(current_scene.scene_file_path == BOOT, "Boot is active after returning")

	var invalid: GameSession = LocalAdapter.new(0, "/command")
	check(await invalid.exchange({}) == {"transport_error": "invalid_endpoint"}, "Invalid port is explicit")
	invalid.free()
	var unattached: GameSession = LocalAdapter.new(12345, "/command")
	check(await unattached.exchange({}) == {"transport_error": "session_not_attached"}, "Unattached session is explicit")
	unattached.free()

	print("Godot foundation: ", "PASS" if failures == 0 else "FAIL")
	CantoAudio.for_tree(self).request_quit(0 if failures == 0 else 1)


func check(passed: bool, description: String) -> void:
	print("PASS " if passed else "FAIL ", description)
	if not passed:
		failures += 1
