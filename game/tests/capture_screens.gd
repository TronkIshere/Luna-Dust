extends SceneTree
## #299 AC 5 captures, rendered by Godot at 1280x720 (x2): the title with its key art on the detail layer, the consent
## dialog, Settings in Vietnamese with the focus frame, Controls, the pause warning, a loading screen and Credits.
## It also checks what only a real window can show: window scale applies at once (AC 3).
##   godot --path game --script res://tests/capture_screens.gd -- <existing output directory>

const SCRATCH := "user://capture_screens_settings.cfg"

var out := ""
var failures := 0


func _initialize() -> void:
	_run.call_deferred()


func _run() -> void:
	var arguments := OS.get_cmdline_user_args()
	if arguments.size() != 1 or not DirAccess.dir_exists_absolute(arguments[0]):
		push_error("Pass one existing capture directory after --.")
		quit(1)
		return
	out = arguments[0]
	if root.get_node_or_null("Loc") == null:
		var loc: Node = load("res://src/i18n/loc.gd").new()
		loc.name = "Loc"
		root.add_child(loc)
	DirAccess.remove_absolute(ProjectSettings.globalize_path(SCRATCH))
	GameSettings.use_file(SCRATCH)
	root.size = Vector2i(1280, 720)
	# window scale applies without a restart
	GameSettings.set_value("scale", 1)
	await frames(3)
	var small := root.size
	GameSettings.set_value("scale", 2)
	await frames(3)
	check(small == Vector2i(640, 360) and root.size == Vector2i(1280, 720), "Window scale applies at once (%s then %s)" % [small, root.size])
	GameSettings.set_value("consent_asked", true)   # the consent dialog is captured on its own below
	var boot: Control = load("res://scenes/boot.tscn").instantiate()
	boot.navigation_enabled = false
	root.add_child(boot)
	await frames(6)
	await shot("title_en.png")
	var consent := ConfirmPanel.make(boot, "ui.consent.title", "ui.consent.body", "ui.consent.allow", "ui.consent.decline")
	await frames(3)
	await shot("consent_en.png")
	consent.queue_free()
	Localization.set_language("vi", false)
	await frames(2)
	await shot("title_vi.png")
	(boot.get_node("Menu/Choices/Settings") as Button).pressed.emit()
	await frames(3)
	var settings: SettingsScreen = boot.find_children("*", "SettingsScreen", true, false).front()
	settings.tabs.current_tab = 4
	await frames(2)
	(settings.controls["flicker_reduction"] as Control).grab_focus()
	await frames(2)
	await shot("settings_accessibility_vi.png")
	settings.tabs.current_tab = 5
	await frames(2)
	settings.rebind_buttons["walk_up:key"].grab_focus()
	await frames(2)
	await shot("settings_controls_vi.png")
	settings.tabs.current_tab = 0
	await frames(2)
	(settings.controls["scale"] as Control).grab_focus()
	await frames(2)
	await shot("settings_display_vi.png")
	Localization.set_language("en", false)
	await frames(2)
	await shot("settings_display_en.png")
	Localization.set_language("vi", false)
	settings.close()
	(boot.get_node("Menu/Choices/Credits") as Button).pressed.emit()
	await frames(3)
	await shot("credits_vi.png")
	boot.queue_free()
	await frames(2)
	var pause := PauseMenu.new("expedition")
	root.add_child(pause)
	await frames(2)
	pause.buttons["quit"].pressed.emit()
	await frames(3)
	await shot("pause_leave_vi.png")
	pause.queue_free()
	Localization.set_language("en", false)
	var loading := LoadingScreen.new()
	loading.region = "tidecaves"
	root.add_child(loading)
	await frames(2)
	loading.report(0.62)
	await frames(2)
	await shot("loading_tidecaves_en.png")
	loading.report(1.0)
	await frames(2)
	DirAccess.remove_absolute(ProjectSettings.globalize_path(SCRATCH))
	print("capture_screens: ", "PASS" if failures == 0 else "FAIL")
	quit(0 if failures == 0 else 1)


func shot(file: String) -> void:
	await RenderingServer.frame_post_draw
	root.get_texture().get_image().save_png(out.path_join(file))


func frames(count: int) -> void:
	for i in count:
		await process_frame


func check(passed: bool, description: String) -> void:
	print("PASS " if passed else "FAIL ", description)
	if not passed:
		failures += 1
