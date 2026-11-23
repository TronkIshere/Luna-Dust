extends SceneTree


func _initialize() -> void:
	_run.call_deferred()


func _run() -> void:
	var inputs := OS.get_cmdline_user_args()
	if inputs.size() != 4:
		push_error("Expected baseline, extension, baseline hash and extension hash")
		quit(1)
		return

	var baseline := ContentPresentation.load_from(inputs[0])
	var extension := ContentPresentation.load_from(inputs[1])
	var valid := baseline != null and extension != null
	if valid:
		valid = baseline.content_hash == inputs[2] and extension.content_hash == inputs[3]
		valid = valid and baseline.has_id("rooms", "gate") and not baseline.has_id("skills", "data_strike")
		valid = valid and extension.has_id("skills", "data_strike") and extension.has_id("enemies", "data_foe")
		valid = valid and extension.sprite_frames("data_foe", "enemy", true) != null
		valid = valid and extension.sprite_frames("unknown", "enemy", true) == null
	var default_pack := ContentPresentation.load_default()
	valid = valid and default_pack != null and default_pack.content_hash == inputs[2]
	if valid:
		print("PASS Godot content hash ", baseline.content_hash)
		print("PASS Godot data-only extension and asset fallback ", extension.content_hash)
	else:
		push_error("Content hash, data-only IDs or presentation lookups failed")
	quit(0 if valid else 1)
