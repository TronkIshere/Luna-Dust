extends SceneTree
## #287 AC 1 evidence: the boot menu in English, then switched to Vietnamese at runtime (no restart).
## Run with the renderer (not --headless) and pass an existing output directory after --.


func _initialize() -> void:
	_capture.call_deferred()


func _capture() -> void:
	var arguments := OS.get_cmdline_user_args()
	if arguments.size() != 1 or not DirAccess.dir_exists_absolute(arguments[0]):
		push_error("Pass one existing capture directory after --.")
		quit(1)
		return
	root.size = Vector2i(640, 360)
	if root.get_node_or_null("Loc") == null:
		var loc: Node = load("res://src/i18n/loc.gd").new()
		loc.name = "Loc"
		root.add_child(loc)
	var boot: Node = load("res://scenes/boot.tscn").instantiate()
	root.add_child(boot)
	for code: String in ["en", "vi"]:
		Localization.set_language(code, false)
		await process_frame
		await process_frame
		await RenderingServer.frame_post_draw
		root.get_texture().get_image().save_png(arguments[0].path_join("language-%s.png" % code))
	Localization.set_language("en", false)
	quit(0)
