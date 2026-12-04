extends SceneTree
## #299 front-end screens. Headless; settings go to a scratch file, never the player's.
##   AC 1  every title and pause menu path works by keyboard, mouse and controller
##   AC 2  the loading screen shows real progress only and finishes with no added delay
##   AC 3  every setting persists and applies without a restart
##   AC 4  no switch, checkbox or toggle exists outside the Settings screen (scene and code scan)

const SCRATCH := "user://frontend_test_settings.cfg"

var failures := 0


func _initialize() -> void:
	_run.call_deferred()


func _run() -> void:
	root.size = Vector2i(640, 360)
	if root.get_node_or_null("Loc") == null:
		var loc: Node = load("res://src/i18n/loc.gd").new()
		loc.name = "Loc"
		root.add_child(loc)
	DirAccess.remove_absolute(ProjectSettings.globalize_path(SCRATCH))
	GameSettings.use_file(SCRATCH)
	Localization.set_language("en", false)
	await test_title_menu()
	await test_pause_menu()
	await test_loading()
	await test_settings()
	test_scan()
	Localization.set_language("en", false)
	DirAccess.remove_absolute(ProjectSettings.globalize_path(SCRATCH))
	print("Godot front end: ", "PASS" if failures == 0 else "FAIL")
	CantoAudio.for_tree(self).request_quit(0 if failures == 0 else 1)


# ---- AC 1 ----------------------------------------------------------------------------------------------------------

func test_title_menu() -> void:
	var boot: Control = load("res://scenes/boot.tscn").instantiate()
	boot.navigation_enabled = false
	root.add_child(boot)
	await frames(3)
	var detail := boot.get_node("Detail") as Node2D
	check(Vector2(TitleBackdrop.SIZE) * detail.scale == Vector2(640, 360), "Detail title art fits the 640×360 world canvas")
	for name in ["Continue", "NewGame"]:
		(boot.get_node("Menu/Choices/" + name) as Button).disabled = false   # enabled by the rules runtime in a real start
	var chosen: Array[String] = []
	boot.menu_chosen.connect(func(id: String) -> void: chosen.append(id))
	var buttons := {}
	for name in ["Continue", "NewGame", "Online", "Settings", "Credits", "Quit"]:
		buttons[name] = boot.get_node("Menu/Choices/" + name)
	check(root.gui_get_focus_owner() == buttons["Online"], "The title menu starts with focus on a menu entry")
	# keyboard: arrows move the focus, Enter chooses; Esc goes back from Settings
	await key(KEY_DOWN)
	check(root.gui_get_focus_owner() == buttons["Settings"], "Keyboard: Down moves to the next entry")
	await key(KEY_ENTER)
	check(chosen.back() == "settings" and boot.find_children("*", "SettingsScreen", true, false).size() == 1, "Keyboard: Enter opens Settings")
	await key(KEY_ESCAPE)
	check(boot.find_children("*", "SettingsScreen", true, false).is_empty() and root.gui_get_focus_owner() == buttons["Settings"],
		"Keyboard: Esc closes Settings and returns focus to its entry")
	# controller: the D-pad moves, A chooses, B goes back
	await pad(JOY_BUTTON_DPAD_DOWN)
	check(root.gui_get_focus_owner() == buttons["Credits"], "Controller: D-pad down moves to the next entry")
	await pad(JOY_BUTTON_A)
	check(chosen.back() == "credits" and boot.find_children("*", "CreditsScreen", true, false).size() == 1, "Controller: A opens Credits")
	await pad(JOY_BUTTON_B)
	check(boot.find_children("*", "CreditsScreen", true, false).is_empty(), "Controller: B closes Credits")
	await pad(JOY_BUTTON_DPAD_DOWN)
	await pad(JOY_BUTTON_DPAD_DOWN)
	check(root.gui_get_focus_owner() == buttons["Continue"], "The menu wraps from Quit to Continue")
	# mouse: a click on each entry chooses it
	for name in ["Continue", "NewGame", "Online", "Quit"]:
		await click(buttons[name])
	check(chosen.slice(chosen.size() - 4) == ["continue", "new_game", "online", "quit"], "Mouse: clicking Continue, New Game, Online and Quit chooses them")
	await click(buttons["Settings"])
	var settings: SettingsScreen = boot.find_children("*", "SettingsScreen", true, false).front()
	await click(settings._back)
	check(boot.find_children("*", "SettingsScreen", true, false).is_empty(), "Mouse: Back closes Settings")
	boot.queue_free()
	await frames(2)


func test_pause_menu() -> void:
	var menu := PauseMenu.new("expedition")
	var quit_count := [0]
	menu.quit_confirmed.connect(func() -> void: quit_count[0] += 1)
	root.add_child(menu)
	await frames(2)
	check(root.gui_get_focus_owner() == menu.buttons["resume"], "Pause opens with focus on Resume")
	await key(KEY_DOWN)
	await key(KEY_ENTER)
	check(menu.find_children("*", "SettingsScreen", true, false).size() == 1, "Pause: Settings opens from the pause menu")
	await pad(JOY_BUTTON_B)
	check(menu.find_children("*", "SettingsScreen", true, false).is_empty() and is_instance_valid(menu), "Pause: B closes Settings and stays paused")
	await click(menu.buttons["journal"])
	check(menu.find_child("Journal", true, false) != null, "Pause: the Journal opens")
	check(menu.find_child("Journal", true, false) != null and (menu.find_child("Journal", true, false) as Control).find_children("*", "Label", true, false).any(
		func(l: Label) -> bool: return l.text == "ui.journal.empty"), "The Journal shows its empty state")
	await key(KEY_ESCAPE)
	await click(menu.buttons["quit"])
	var confirm: Array = menu.find_children("*", "ConfirmPanel", true, false)
	check(confirm.size() == 1 and quit_count[0] == 0, "Leaving an expedition first shows the Desperate Retreat consequence")
	check(confirm.size() == 1 and root.gui_get_focus_owner() == confirm[0].no, "The warning starts on Stay, so a stray press never leaves")
	if confirm.size() == 1:
		await click(confirm[0].yes)
	check(quit_count[0] == 1, "Confirming leaves (the owner sends the Desperate Retreat)")
	await frames(1)
	var combat := PauseMenu.new("combat")
	root.add_child(combat)
	await frames(2)
	check(combat.buttons["quit"].disabled, "Quit is not offered during combat (GDD §9)")
	combat.update_context("expedition", true)
	check(combat.buttons["quit"].disabled, "An in-flight command keeps Quit unavailable")
	combat.update_context("combat")
	check(combat.buttons["quit"].disabled and combat.state == "combat", "An open menu follows the combat transition")
	var resumed := [false]
	combat.resumed.connect(func() -> void: resumed[0] = true)
	await key(KEY_ESCAPE)
	check(resumed[0] and not is_instance_valid(combat), "Esc resumes from the pause menu")


# ---- AC 2 ----------------------------------------------------------------------------------------------------------

func test_loading() -> void:
	var screen := LoadingScreen.new()
	root.add_child(screen)
	var done := [false]
	screen.finished.connect(func(_r: Resource) -> void: done[0] = true)
	await frames(1)
	var illustration := screen.find_children("*", "Sprite2D", false, false).front() as Sprite2D
	check(illustration.texture.get_size() * illustration.scale == Vector2(640, 288),
		"Detail loading art fits the 640×288 world illustration area")
	for fraction: float in [0.25, 0.1, 0.6]:
		screen.report(fraction)
	check(screen.bar.value == 0.6 and screen.history == [0.25, 0.25, 0.6], "Reported progress is shown as reported, never backwards")
	var level: float = screen._dust_material.get_shader_parameter("fill_y")
	check(level == UiArt.table("vial")["levels"][60] and level < UiArt.table("vial")["levels"][25],
		"The settled surface rises in the angled vial when real progress advances")
	var reduced: bool = GameSettings.value("flicker_reduction")
	GameSettings.set_value("flicker_reduction", true, false)
	screen._process(0.01)
	check(screen._dust_material.get_shader_parameter("stream_on") == 0.0
		and screen._dust_material.get_shader_parameter("fill_y") == level, "Reduced flicker stops grains and keeps the visible fill")
	GameSettings.set_value("flicker_reduction", reduced, false)
	screen.report(1.0)
	check(done[0], "A finished download closes the loading screen at once, with no added delay")
	await frames(1)
	var load_screen := LoadingScreen.new()
	load_screen.path = "res://scenes/exploration_room.tscn"
	var loaded: Array = []
	var shown: Array[float] = []
	load_screen.finished.connect(func(r: Resource) -> void:
		loaded.append(r)
		shown.assign(load_screen.history))
	root.add_child(load_screen)
	var frames_waited := 0
	while loaded.is_empty() and frames_waited < 600:
		await process_frame
		frames_waited += 1
	check(loaded.size() == 1 and loaded[0] is PackedScene, "A threaded scene load finishes the loading screen with the loaded scene")
	var monotonic := true
	for i in range(1, shown.size()):
		monotonic = monotonic and shown[i] >= shown[i - 1]
	check(monotonic and not shown.is_empty() and shown.back() == 1.0, "The vial follows the real load up to 100 %")
	check(not (load("res://src/ui/loading_screen.gd") as GDScript).source_code.contains("Timer") and not (load("res://src/ui/loading_screen.gd") as GDScript).source_code.contains("create_timer"),
		"The loading screen has no timer that could hold it open")


# ---- AC 3 ----------------------------------------------------------------------------------------------------------

func test_settings() -> void:
	var screen := SettingsScreen.new()
	root.add_child(screen)
	await frames(2)
	var c: Dictionary = screen.controls
	check(GameSettings.value("scale") == 3 and root.content_scale_size * 3 == Vector2i(1920, 1080),
		"The default window targets 1920 × 1080")
	# every option through its own control on the Settings screen
	(c["brightness"] as HSlider).value = 1.3
	for key in ["master", "music", "sfx", "ambience"]:
		(c[key] as HSlider).value = 0.4
	for key in ["hints", "closeups", "shake", "fast_combat", "reduced_combat_motion", "distortion_off", "flicker_reduction", "colorblind_icons", "plain_warning", "playtest_consent"]:
		var box := c[key] as CheckBox
		box.button_pressed = not box.button_pressed
	for key in ["window_mode", "scale", "cinematic_intensity", "text_size", "language"]:
		(c[key] as KitSelector).step(1)
	var expected := {
		"brightness": 1.3, "master": 0.4, "music": 0.4, "sfx": 0.4, "ambience": 0.4, "hints": false, "closeups": false, "shake": false,
		"fast_combat": true, "reduced_combat_motion": true, "cinematic_intensity": "reduced",
		"distortion_off": true, "flicker_reduction": true, "colorblind_icons": true, "plain_warning": true, "playtest_consent": true,
		"window_mode": "fullscreen", "scale": 4, "text_size": "large", "language": "vi",
	}
	for key: String in expected:
		check(is_equal_approx_value(GameSettings.value(key), expected[key]), "Setting %s changes through its control" % key)
	# applies without a restart
	check(is_equal_approx(db_to_linear(AudioServer.get_bus_volume_db(AudioServer.get_bus_index("Music"))), 0.4), "Music volume applies to its bus at once")
	check(is_equal_approx(db_to_linear(AudioServer.get_bus_volume_db(AudioServer.get_bus_index("Master"))), 0.4), "Master volume applies at once")
	check(TranslationServer.get_locale() == "vi", "Language applies at once")
	check(ThemeDB.get_project_theme().default_font_size == 16, "Large text applies to the theme at once")
	var feedback := CombatFeedback.new()
	root.add_child(feedback)
	var queue := PresentationQueue.new()
	root.add_child(queue)
	feedback.attach(queue, {} as Dictionary[String, AnimatedSprite2D], null)
	check(not feedback._shake_enabled and not feedback._flicker_enabled and not feedback._closeups_enabled,
		"Combat effects follow shake, flicker reduction and close-ups")
	check(feedback._reduced_motion and feedback._lighter_cinematics, "Combat presentation follows both accessibility controls")
	GameSettings.set_value("shake", true)
	check(feedback._shake_enabled, "A change reaches combat effects that are already running")
	check(not OnboardingPanel.should_show("user://frontend_test_never_seen.cfg"), "Tutorial hints off hides the onboarding")
	var hud: Node = load("res://scenes/ui/combat_hud.tscn").instantiate()
	root.add_child(hud)
	await frames(1)
	hud.call("_sync_status", [{"side": "party", "id": "knight_1", "last_breath": false, "dead": false,
		"statuses": [{"status_id": "bleed", "remaining": 2}]}])
	var badge: Label = hud.get("party_status").get_child(0).get_node("Text")
	check(badge.get_theme_color("font_color") == CombatHud.STATUS_COLOR_CB["bleed"], "Colour-blind status colours apply at once")
	var room: Node = load("res://scenes/expedition.tscn").instantiate()
	root.add_child(room)
	await frames(2)
	GameSettings.set_value("brightness", 0.7)
	check(is_equal_approx(room.get("_room")._brightness, 0.7), "Brightness reaches the play scene at once")
	room.queue_free()
	hud.queue_free()
	feedback.queue_free()
	queue.queue_free()
	# controls: rebinding takes the next key, saves it and survives a restart
	screen.rebind_buttons["walk_up:key"].pressed.emit()
	await key(KEY_I)
	check(InputMap.action_get_events("walk_up").any(func(e: InputEvent) -> bool: return e is InputEventKey and e.physical_keycode == KEY_I),
		"A rebound key replaces the old one at once")
	screen.rebind_buttons["walk_up:pad"].pressed.emit()
	await pad(JOY_BUTTON_Y)
	check(InputMap.action_get_events("walk_up").any(func(e: InputEvent) -> bool: return e is InputEventJoypadButton and e.button_index == JOY_BUTTON_Y),
		"A rebound controller button replaces the old one at once")
	screen.close()
	await frames(1)
	# persists: a fresh read of the file gives every value back
	GameSettings.reload()
	for key: String in expected:
		if key != "brightness" and key != "shake":
			check(is_equal_approx_value(GameSettings.value(key), expected[key]), "Setting %s persists" % key)
	check(is_equal_approx(GameSettings.value("brightness"), 0.7) and GameSettings.value("shake") == true, "Later changes persist too")
	InputMap.load_from_project_settings()
	GameSettings.apply_all()
	check(InputMap.action_get_events("walk_up").any(func(e: InputEvent) -> bool: return e is InputEventKey and e.physical_keycode == KEY_I),
		"Rebound controls are restored on the next start")
	InputMap.load_from_project_settings()
	# the playtest log runs only with consent
	var boot: Control = load("res://scenes/boot.tscn").instantiate()
	boot.navigation_enabled = false
	root.add_child(boot)
	await frames(1)
	GameSettings.set_value("playtest_consent", false)
	boot.call("_try_local_log")
	check(root.get_node_or_null("LocalPlaytestLog") == null, "Without consent no playtest log starts")
	boot.queue_free()
	GameSettings.set_value("text_size", "normal")
	GameSettings.set_value("language", "en")


# ---- AC 4 ----------------------------------------------------------------------------------------------------------

func test_scan() -> void:
	var offenders: Array[String] = []
	for file: String in files("res://scenes", ".tscn"):
		var text := FileAccess.get_file_as_string(file)
		if text.contains("type=\"CheckButton\"") or text.contains("type=\"CheckBox\"") or text.contains("toggle_mode = true"):
			offenders.append(file)
	for file: String in files("res://src", ".gd"):
		if file.ends_with("settings_screen.gd"):
			continue
		var text := FileAccess.get_file_as_string(file)
		if text.contains("CheckButton.new()") or text.contains("CheckBox.new()") or text.contains("toggle_mode = true"):
			offenders.append(file)
	check(offenders.is_empty(), "No switch, checkbox or toggle outside Settings %s" % [offenders])


# ---- helpers -------------------------------------------------------------------------------------------------------

func key(code: Key) -> void:
	for pressed in [true, false]:
		var event := InputEventKey.new()
		event.keycode = code
		event.physical_keycode = code
		event.pressed = pressed
		root.push_input(event)
	await frames(2)


func pad(button: JoyButton) -> void:
	for pressed in [true, false]:
		var event := InputEventJoypadButton.new()
		event.button_index = button
		event.pressed = pressed
		root.push_input(event)
	await frames(2)


func click(control: Control) -> void:
	var at := control.get_global_rect().get_center()
	for pressed in [true, false]:
		var event := InputEventMouseButton.new()
		event.button_index = MOUSE_BUTTON_LEFT
		event.pressed = pressed
		event.position = at
		event.global_position = at
		root.push_input(event)
	await frames(2)


func frames(count: int) -> void:
	for i in count:
		await process_frame


func files(dir: String, ext: String) -> Array[String]:
	var out: Array[String] = []
	for f in DirAccess.get_files_at(dir):
		if f.ends_with(ext):
			out.append(dir.path_join(f))
	for d in DirAccess.get_directories_at(dir):
		out += files(dir.path_join(d), ext)
	return out


func is_equal_approx_value(a: Variant, b: Variant) -> bool:
	return is_equal_approx(float(a), float(b)) if b is float else a == b


func check(passed: bool, description: String) -> void:
	print("PASS " if passed else "FAIL ", description)
	if not passed:
		failures += 1
