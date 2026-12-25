extends SceneTree

const TRACES := preload("res://src/ui/canto_traces.gd")
var failures := 0


func _initialize() -> void:
	_run.call_deferred()


func verify(ok: bool, note: String) -> void:
	if not ok:
		push_error(note)
		failures += 1


func _run() -> void:
	var notes := TRACES.new()
	root.add_child(notes)
	notes.town()
	verify(notes.get_child_count() == 4, "Three optional conversations and a reader")
	for key: String in TRACES.DATA.data.town:
		verify(not notes._full_text(key).is_empty(), "Read " + key)
		notes._open(key)
		verify(notes.reader.visible, key)
		notes.reader.hide()
	var data := {"room_template": "canto1:riptide.a1", "feature": "none", "ossuary_shift": 0}
	var view := {"room_id": "a1", "expedition": data}
	notes.present(view, "a", null)
	verify(not notes.reader.visible and notes.get_child_count() == 3, "Optional claw marks")
	data.ossuary_shift = 1
	notes.present(view, "a", null)
	verify(not notes._warning.is_empty(), "A shift is visible when muted")
	view.room_id = "g1"
	data.room_template = "canto1:riptide.g1"
	notes.present(view, "a", null)
	verify(not notes.reader.visible and notes.get_child_count() == 3, "Optional charm")
	for family in ["ossuary", "moonwatch", "riptide", "warden_grotto"]:
		view.room_id = "b1"
		data.room_template = "canto1:" + family + ".b1"
		data.feature = "encounter"
		notes.present(view, "a", null)
		verify(notes.reader.visible, "First sighting " + family)
		notes.reader.hide()
		notes.present(view, "a", null)
		verify(not notes.reader.visible, "The same sighting is not forced twice")
		verify(notes.get_child(-1) is MenuButton, "Replay from notes")
		notes.present(view, "b", null)
		verify(notes.reader.visible, "The other player keeps their own sighting")
		notes.reader.hide()
		data.feature = "none"
		notes.present(view, "b", null)
		verify(notes._risk == -1, "Cleared boss produces no new warning")
	notes.queue_free()
	await process_frame
	if not failures:
		print("CANTO TRACES PASS town, both clues, silent shift, four boss scenes and independent skip")
	quit(1 if failures else 0)
