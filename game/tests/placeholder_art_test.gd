extends SceneTree
## D-50 shared placeholders (#294): every mapped content ID resolves to its shared asset and shows in combat.
## Prints one checklist line per ID (the AC checklist generated from the mapping). Headless.

var failures := 0


func _initialize() -> void:
	_run.call_deferred()


func _run() -> void:
	var ids := PlaceholderArt.skill_ids()
	check(ids.size() > 0, "the skill mapping lists skills")
	var hud := preload("res://scenes/ui/combat_hud.tscn").instantiate() as CombatHud
	root.add_child(hud)
	var view: Dictionary = JSON.parse_string(FileAccess.get_file_as_string("res://tests/fixtures/combat_hud_v0.json"))["view"]
	view["actions"] = ids.map(func(id: String) -> Dictionary: return {"skill_id": id, "target_ids": ["foe"]})
	check(hud.present(view) == OK, "the HUD accepts a view with every mapped skill")
	for i in ids.size():
		var id: String = ids[i]
		var icon := PlaceholderArt.skill_icon(id)
		var pose := PlaceholderArt.skill_pose(id)
		var vfx := PlaceholderArt.skill_vfx(id)
		var button := hud.skills.get_child(i) as Button
		var ok: bool = icon != null and icon.get_size() == Vector2(32, 32) and pose != null and pose.get_size() == Vector2(80, 160) \
			and vfx != null and vfx.get_size() == Vector2(128, 32) and button.get_meta("skill_id") == id \
			and button.icon is AtlasTexture and (button.icon as AtlasTexture).region == (icon as AtlasTexture).region
		check(ok, "%s: type icon, caster pose and VFX load and the combat skill button shows the icon" % id)
		if ok:
			print("PASS %s icon=%s pose=%s vfx=%s" % [id, PlaceholderArt._map(PlaceholderArt.SKILL_MAP)["types"][int((icon as AtlasTexture).region.position.x) / 32], pose.atlas.resource_path.get_file(), vfx.resource_path.get_file()])
	check(PlaceholderArt.skill_icon("canto1:missing") == null, "an unmapped skill has no icon (text only)")
	hud.queue_free()
	print("placeholder_art_test: ", "PASS" if failures == 0 else "FAIL")
	quit(0 if failures == 0 else 1)


func check(passed: bool, description: String) -> void:
	if not passed:
		print("FAIL ", description)
		failures += 1
