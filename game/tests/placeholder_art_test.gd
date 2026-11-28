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
		var ok: bool = icon != null and icon.get_size() == Vector2(32, 32) and pose != null and pose.get_size() == Vector2(256, 256) \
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
	# the pack path (ContentPresentation) resolves every mapped ID to the approved sprites in combat and on the map
	var pack := {"format": "luna-content-v1", "characters": {}, "skills": {}, "statuses": {}, "rooms": {}, "enemies": {}}
	for id: String in ids:
		pack["enemies"][id] = {}
	var file := FileAccess.open("user://placeholder_pack.json", FileAccess.WRITE)
	file.store_string(JSON.stringify(pack))
	file.close()
	var content := ContentPresentation.load_from("user://placeholder_pack.json")
	var arena := RankedArena.new()
	root.add_child(arena)
	var atlases := {}
	var combat_atlases := {}
	for id: String in ids:
		var boss := PlaceholderArt.is_boss(id)
		var combat := PlaceholderArt.enemy_frames(id, true)
		var map := PlaceholderArt.enemy_frames(id, false)
		var cell := Vector2(160, 208) if boss else Vector2(128, 160)
		# #288: the arena looks art up by the wire type_id, not the combat ID
		var combat_id := "foe_%s_2" % id
		var fighter := {"id": combat_id, "type_id": id, "side": "enemy", "rank": 1, "rank_size": 2 if boss else 1, "hp": 10, "max_hp": 20}
		var view := {"combatants": [{"id": "knight_1", "side": "party", "rank": 1, "rank_size": 1, "hp": 9, "max_hp": 9}, fighter], "intents": []}
		var shown := arena.present(view) == OK
		var sprite := arena.sprites().get(combat_id) as AnimatedSprite2D
		var ok := shown and sprite != null and sprite.sprite_frames == combat and not sprite.flip_h and combat != null and map != null
		if ok:
			var pose := combat.get_frame_texture(&"idle", 0) as AtlasTexture
			var material := pose.atlas as CanvasTexture
			var knight := arena.sprites()["knight_1"]
			var scale_ok := is_equal_approx(CharacterArt.rendered_extent(sprite),
				CharacterArt.rendered_extent(knight) * (2.0 if boss else 1.0))
			ok = (scale_ok and material != null and material.normal_texture != null and pose.get_size() == cell
				and sprite.modulate == Color.WHITE and sprite.animation == (&"idle_phase_2" if boss else &"idle")
				and ["idle", "ready", "attack", "hit", "death"].all(func(a: String) -> bool: return combat.has_animation(a))
				and content.sprite_frames(id, "enemy", true) == combat and content.sprite_frames(id, "enemy", false) == map
				and map.has_animation(&"idle") and map.get_frame_texture(&"idle", 0).get_size() == Vector2(32, 48))
			if material != null:
				combat_atlases[material.diffuse_texture] = true
		var clips := [&"shudder"] if id == "canto1:dust_root" else [&"walk_S", &"walk_E", &"walk_N", &"walk_W"]
		var walk_ok := map != null and map.get_animation_names().size() == clips.size() + 1
		for clip: StringName in clips:
			walk_ok = walk_ok and map.has_animation(clip) and map.get_frame_count(clip) == 4
			if walk_ok:
				var speed := map.get_animation_speed(clip)
				walk_ok = map.get_animation_loop(clip) and (is_equal_approx(speed, 5.0) if boss else speed > 0.0)
				var distinct := {}
				for frame in range(4):
					var texture := map.get_frame_texture(clip, frame)
					walk_ok = walk_ok and texture.get_size() == Vector2(32, 48)
					distinct[texture.get_image().get_data().hex_encode()] = true
				walk_ok = walk_ok and distinct.size() == 4
		if map != null and map.has_animation(&"idle"):
			atlases[(map.get_frame_texture(&"idle", 0) as AtlasTexture).atlas] = true
		check(ok and walk_ok, "%s: approved 32x48 map frames and individual combat atlas at its expected scale" % id)
		arena.reset()
	check(atlases.size() == 14 and combat_atlases.size() == 14, "Each Canto I foe uses its own atlas in both views")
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
	await _pack_grid()


## #289: every item of the canto1 pack resolves through PlaceholderArt and shows in the exploration pack grid.
func _pack_grid() -> void:
	var pack_file := ProjectSettings.globalize_path("res://").path_join("../content/cantos/canto_01/items.json")
	var parsed: Variant = JSON.parse_string(FileAccess.get_file_as_string(pack_file))
	var ids: Array = [] if not parsed is Dictionary else parsed["items"].map(func(item: Dictionary) -> String: return item["id"])
	check(ids.size() >= 20 and ids.all(func(id: String) -> bool: return id.begins_with("canto1:")), "the canto1 pack lists its items")
	var hud := preload("res://scenes/ui/exploration_hud.tscn").instantiate() as ExplorationHud
	root.add_child(hud)
	await process_frame
	var slots := hud.get_node("%PackSlots") as GridContainer
	var actions: Array[Dictionary] = []
	hud.action_requested.connect(func(action: Dictionary) -> void: actions.append(action))
	var language := Localization.language()
	for start in range(0, ids.size(), 16):  # the pack holds 16 slots, so show the items in pages
		var page := ids.slice(start, start + 16)
		var view := {"type": "exploration", "room_id": "room_1", "light": 86, "exits": [], "expedition": {
			"room_template": "hall", "feature": "none", "light_band": "bright", "actions": [],
			"hunger": {"rooms_until_meal": 3, "rations_required": 1},
			"party": [{"id": "knight_1", "max_hp": 9, "hp": 6, "stress": 31}],
			"pack": page.map(func(id: String) -> Dictionary: return {"id": id, "kind": "found_loot"}),
			"map": [{"room_id": "room_1", "visited": true, "x": 0, "y": 0}]}}
		check(hud.present(view) == OK, "the exploration HUD accepts a pack of canto1 items from %d" % start)
		for i in page.size():
			var icon := PlaceholderArt.item_icon(page[i]) as AtlasTexture
			var shown := (slots.get_child(i) as Button).icon as AtlasTexture
			var ok: bool = icon != null and icon.get_size() == Vector2(32, 32) and shown != null and shown.region == icon.region
			check(ok, "%s: pack item resolves to its slot icon in the exploration pack grid" % page[i])
			if ok:
				print("PASS %s pack_grid frame=%d" % [page[i], int(icon.region.position.x) / 32])
		if start == 0 and not page.is_empty():
			var initial := view.duplicate(true)
			var party := hud.get_node("%PartyStatus") as HBoxContainer
			var card := party.get_child(0) as VBoxContainer
			var portrait := (card.get_child(0) as TextureRect).texture as AtlasTexture
			check(portrait != null and portrait.atlas.resource_path.ends_with("/knight.png")
				and (card.get_child(1) as Label).text == "6/9\n◆ 31", "Exploration shows the current portrait, HP and stress")
			var hints: bool = GameSettings.value("hints")
			var prompt := hud.get_node("%Prompt") as Label
			GameSettings.set_value("hints", false, false)
			check(not prompt.visible, "Turning off hints hides the exploration prompt")
			GameSettings.set_value("hints", true, false)
			check(prompt.visible, "Turning on hints restores the exploration prompt")
			GameSettings.set_value("hints", hints, false)
			var slot := slots.get_child(0) as Button
			var title := hud.get_node("%ItemName") as Label
			var lore := hud.get_node("%ItemLore") as Label
			var stats := hud.get_node("%ItemStats") as Label
			var inspect := hud.get_node("%ItemInspect") as PanelContainer
			Localization.set_language("en", false)
			await process_frame
			slot.pressed.emit()
			await process_frame
			check(inspect.visible and title.text == "● Knight longsword" and stats.text.contains("6–11")
				and lore.text.begins_with("A temple longsword"), "Inspect opens the Canto item with its rarity glyph, stats and English lore")
			Localization.set_language("vi", false)
			await process_frame
			check(inspect.visible and title.text == "● Trường kiếm hiệp sĩ" and slot.tooltip_text.begins_with("Trường kiếm hiệp sĩ")
				and lore.text.begins_with("Trường kiếm của dòng đền"), "Open item details and its pack tooltip follow the locale")
			check(inspect.get_rect().end.x <= 616 and inspect.get_rect().end.y <= 257,
				"The Vietnamese inspect layout stays inside the available HUD area")
			check(hud.close_item_inspect() and not inspect.visible and slot.has_focus(),
				"Close restores focus to the selected pack slot")
			slot.pressed.emit()
			hud.reset_expedition()
			check(not inspect.visible and actions.is_empty() and view == initial,
				"Inspect, language change, close and reset emit no gameplay commands and preserve the projection")
			Localization.set_language(language, false)
			check(hud.present(view) == OK, "The inventory can reopen after reset")
			_check_rarity_glyphs(hud, slots, title, page)
		if "canto1:remembering_armour_shard" in page:
			await _check_equipment_and_lore(hud, slots, view, page, actions)
	hud.queue_free()


func _check_equipment_and_lore(hud: ExplorationHud, slots: GridContainer, view: Dictionary, page: Array, actions: Array) -> void:
	var before := failures
	var equipped := view.duplicate(true)
	var equipment: Dictionary = {
		"weapon": {"id": "12:blade", "template_id": "canto1:knight_longsword"},
		"trinket_2": {"id": "12:charm", "template_id": "canto1:tide_eye_tooth_charm"},
	}
	equipped["expedition"]["party"][0]["equipment"] = equipment
	var panel := hud.get_node("%Equipment") as PanelContainer
	var equipment_slots := hud.get_node("%EquipmentSlots") as GridContainer
	check(not panel.visible, "An older projection does not show guessed equipment")
	check(hud.present(equipped) == OK and panel.visible and equipment_slots.get_child_count() == 4,
		"Authoritative equipment renders all four slots separately from the pack")
	var weapon := equipment_slots.get_child(0) as Button
	var empty_armour := equipment_slots.get_child(1) as Button
	var first_trinket := equipment_slots.get_child(2) as Button
	var second_trinket := equipment_slots.get_child(3) as Button
	check(weapon.icon != null and empty_armour.disabled and first_trinket.disabled and second_trinket.icon != null,
		"Weapon, armour and the two trinkets preserve the provided slot positions")
	weapon.pressed.emit()
	var title := hud.get_node("%ItemName") as Label
	check(title.text.begins_with("● ") and hud.close_item_inspect() and weapon.has_focus(),
		"An equipment slot opens the same item inspect, and Back restores equipment focus")
	var shard_index := page.find("canto1:remembering_armour_shard")
	(slots.get_child(shard_index) as Button).pressed.emit()
	var lore := hud.get_node("%ItemLore") as Label
	var language := Localization.language()
	for locale: String in ["en", "vi"]:
		Localization.set_language(locale, false)
		await process_frame
		equipped["expedition"]["world_flags"] = []
		check(hud.present(equipped) == OK and lore.text == TranslationServer.translate("canto1:item.remembering_armour_shard.lore"),
			"The shard uses its original lore without the world flag in " + locale)
		equipped["expedition"]["world_flags"] = ["canto1:moonwatch_beast_defeated"]
		check(hud.present(equipped) == OK and lore.text == TranslationServer.translate("canto1:item.remembering_armour_shard.lore_dimmed"),
			"The canonical Moonwatch flag changes the selected shard lore in " + locale)
	Localization.set_language(language, false)
	await process_frame
	var expected_projection := equipped.duplicate(true)
	check(equipped == expected_projection and actions.is_empty(), "Equipment and conditional lore leave the authority untouched")
	hud.close_item_inspect()
	equipment["weapon"] = {"id": "12:knight_1:weapon", "template_id": "knight_sword"}
	equipment["armour"] = {"id": "12:knight_1:armour", "template_id": "core:knight_mail"}
	check(hud.present(equipped) == OK and not weapon.disabled and not empty_armour.disabled,
		"Hosted legacy and core-prefixed starter templates can both be inspected")
	weapon.pressed.emit()
	check(title.text.ends_with(TranslationServer.translate("canto1:item.knight_longsword.name"))
		and (hud.get_node("%ItemIcon") as TextureRect).texture != null and hud.close_item_inspect(),
		"The emitted sword template resolves to authored name and art")
	empty_armour.pressed.emit()
	check(title.text.ends_with(TranslationServer.translate("canto1:item.temple_plate.name")) and hud.close_item_inspect()
		and equipment["armour"]["template_id"] == "core:knight_mail" and actions.is_empty(),
		"The emitted armour template resolves without rewriting the equipped instance")
	if failures == before:
		print("PASS four equipment slots, inspect focus, Moonwatch lore variant and unchanged projection")


func _check_rarity_glyphs(hud: ExplorationHud, slots: GridContainer, title: Label, ids: Array) -> void:
	var examples := {
		"canto1:knight_longsword": "●",
		"canto1:tide_eye_tooth_charm": "◆",
		"canto1:broken_rosary": "✦",
	}
	for id: String in examples:
		var index := ids.find(id)
		check(index >= 0, "Pack contains the rarity example " + id)
		if index >= 0:
			(slots.get_child(index) as Button).pressed.emit()
			_check_rarity_glyph(title, examples[id], id)
			hud.close_item_inspect()
	# The first Canto pack has no rare item. Use existing metadata with a test-only rarity.
	var first: Dictionary = hud._item_catalog[ids[0]]
	var rare := first.duplicate()
	rare["rarity"] = "rare"
	hud._item_catalog[ids[0]] = rare
	(slots.get_child(0) as Button).pressed.emit()
	_check_rarity_glyph(title, "★", "rare fixture")
	hud.close_item_inspect()
	hud._item_catalog[ids[0]] = first


func _check_rarity_glyph(title: Label, glyph: String, item: String) -> void:
	var visible_glyph := title.is_visible_in_tree() and title.text.begins_with(glyph + " ") \
		and title.get_theme_font("font").has_char(glyph.unicode_at(0))
	check(visible_glyph, "Inspect shows a supported rarity glyph for " + item)
	if visible_glyph:
		print("PASS %s inspect_rarity=%s" % [item, glyph])


func check(passed: bool, description: String) -> void:
	if not passed:
		print("FAIL ", description)
		failures += 1
