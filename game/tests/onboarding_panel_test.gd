extends SceneTree


func _initialize() -> void:
	_run.call_deferred()


func _run() -> void:
	var path := "user://onboarding_test.cfg"
	DirAccess.remove_absolute(ProjectSettings.globalize_path(path))
	var good := OnboardingPanel.should_show(path)
	var center := OnboardingPanel.overlay(path)
	root.add_child(center)
	var panel := center.get_child(0) as OnboardingPanel
	var done := [false]
	panel.finished.connect(func() -> void: done[0] = true)
	good = panel.page() == 0 and panel.back.disabled and panel.next.atr(panel.next.text) == "Next" and good
	await process_frame
	var screen := Rect2(Vector2.ZERO, Vector2(640, 360))
	good = screen.encloses(panel.get_global_rect()) and good
	panel.back.pressed.emit()
	good = panel.page() == 0 and good
	for step in range(OnboardingPanel.PAGES.size() - 1):
		panel.next.pressed.emit()
	good = panel.page() == OnboardingPanel.PAGES.size() - 1 and panel.next.atr(panel.next.text) == "Begin" and not done[0] and good
	panel.back.pressed.emit()
	good = panel.page() == OnboardingPanel.PAGES.size() - 2 and good
	panel.next.pressed.emit()
	panel.next.pressed.emit()
	good = done[0] and not OnboardingPanel.should_show(path) and good
	await process_frame
	good = not is_instance_valid(center) and good

	# Skipping also counts as seen; a corrupt file shows onboarding again rather than failing.
	DirAccess.remove_absolute(ProjectSettings.globalize_path(path))
	var skipped := OnboardingPanel.new(path)
	root.add_child(skipped)
	skipped.skip.pressed.emit()
	good = not OnboardingPanel.should_show(path) and good
	var file := FileAccess.open(path, FileAccess.WRITE)
	file.store_string("not a config [")
	file.close()
	good = OnboardingPanel.should_show(path) and good
	DirAccess.remove_absolute(ProjectSettings.globalize_path(path))
	print("Godot onboarding panel: ", "PASS" if good else "FAIL")
	quit(0 if good else 1)
