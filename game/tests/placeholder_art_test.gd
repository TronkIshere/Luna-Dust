extends SceneTree
## D-50 shared placeholders (#294, #295, #297): every mapped content ID resolves to its shared asset and shows in combat.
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
	_enemies()
	await _items()
	print("placeholder_art_test: ", "PASS" if failures == 0 else "FAIL")
	quit(0 if failures == 0 else 1)


func _enemies() -> void:
	var ids := PlaceholderArt.enemy_ids()
	check(ids.size() > 0, "the enemy mapping lists enemies")
	# the pack path (ContentPresentation) resolves every mapped ID to the shared placeholder in combat and on the map
	var pack := {"format": "luna-content-v1", "characters": {}, "skills": {}, "statuses": {}, "rooms": {}, "enemies": {}}
	for id: String in ids:
		pack["enemies"][id] = {}
	var file := FileAccess.open("user://placeholder_pack.json", FileAccess.WRITE)
	file.store_string(JSON.stringify(pack))
	file.close()
	var content := ContentPresentation.load_from("user://placeholder_pack.json")
	var arena := RankedArena.new()
	root.add_child(arena)
	for id: String in ids:
		var boss := PlaceholderArt.is_boss(id)
		var combat := PlaceholderArt.enemy_frames(id, true)
		var map := PlaceholderArt.enemy_frames(id, false)
		var cell := Vector2(160, 208) if boss else Vector2(80, 160)
		var fighter := {"id": id, "side": "enemy", "rank": 1, "rank_size": 2 if boss else 1, "hp": 10, "max_hp": 20}
		var view := {"combatants": [{"id": "hero", "side": "party", "rank": 1, "rank_size": 1, "hp": 9, "max_hp": 9}, fighter], "intents": []}
		var shown := arena.present(view) == OK and arena.sprites()[id].sprite_frames == combat and not arena.sprites()[id].flip_h
		var tint := arena.sprites()[id].modulate if shown else Color.BLACK
		var ok: bool = shown and combat != null and map != null 			and content.sprite_frames(id, "enemy", true) == combat and content.sprite_frames(id, "enemy", false) == map 			and ["idle", "attack", "hit", "death", "stress"].all(func(a: String) -> bool: return combat.has_animation(a)) 			and combat.get_frame_texture(&"idle", 0).get_size() == cell 			and ["idle", "walk_left", "walk_right", "attack"].all(func(a: String) -> bool: return map.has_animation(a)) 			and map.get_frame_texture(&"idle", 0).get_size() == Vector2(32, 48) 			and (tint != Color.WHITE) == boss and PlaceholderArt.enemy_tint(id, 11, 20) == Color.WHITE
		check(ok, "%s: shared %s placeholder in combat (facing left, phase tint at half HP for bosses) and on the map" % [id, "boss" if boss else "enemy"])
		if ok:
			print("PASS %s combat=%s map=enemy_map phase2_tint=%s" % [id, "boss_combat" if boss else "enemy_combat", tint.to_html(false) if boss else "-"])
		arena.reset()
	check(PlaceholderArt.enemy_frames("canto1:missing", true) == null, "an unmapped enemy keeps the slice frames")
	arena.queue_free()


func _items() -> void:
	var ids := PlaceholderArt.item_ids()
	check(ids.size() > 0, "the item mapping lists items")
	var slots: Array = ["weapon", "armour", "trinket", "consumable", "story", "material"]
	var queue := PresentationQueue.new()
	var hud := preload("res://scenes/ui/ranked_combat_hud.tscn").instantiate() as CombatHud
	root.add_child(queue)
	root.add_child(hud)
	await process_frame
	var hero := {"id": "hero", "side": "party", "rank": 1, "rank_size": 1, "hp": 9, "max_hp": 9, "stress": 0, "last_breath": false, "dead": false, "statuses": []}
	var foe := {"id": "foe", "side": "enemy", "rank": 1, "rank_size": 1, "hp": 9, "max_hp": 9, "stress": 0, "last_breath": false, "dead": false, "statuses": []}
	var view := {"type": "combat", "frame": "normal", "round": 1, "active_actor_id": "hero", "light": 58, "turn_order": ["hero", "foe"],
		"combatants": [hero, foe], "intents": [], "actions": [], "move_target_ids": [], "retreat": {"available": true, "chance_percent": 50},
		"items": ids.map(func(id: String) -> Dictionary: return {"item_id": id, "target_ids": ["hero"], "remaining": 1})}
	check(hud.attach(queue, false) == OK and hud.present(view) == OK, "the combat HUD accepts every mapped item")
	for i in ids.size():
		var id: String = ids[i]
		var icon := PlaceholderArt.item_icon(id) as AtlasTexture
		var shown := hud.items.get_item_icon(i + 1) as AtlasTexture  # index 0 is the "Items" header
		var ok: bool = icon != null and icon.get_size() == Vector2(32, 32) and shown != null and shown.region == icon.region
		check(ok, "%s: slot icon loads and shows in the combat item list" % id)
		if ok:
			print("PASS %s slot=%s" % [id, slots[int(icon.region.position.x) / 32]])
	check(PlaceholderArt.item_icon("canto1:missing") == null, "an unmapped item has no icon (text only)")
	hud.queue_free()
	queue.queue_free()


func check(passed: bool, description: String) -> void:
	if not passed:
		print("FAIL ", description)
		failures += 1
