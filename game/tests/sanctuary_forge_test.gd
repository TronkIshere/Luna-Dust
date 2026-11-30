extends SceneTree


class ForgeSession extends RemoteSession:
	var requests := 0
	var gold := 12
	var stock := {"canto1:mineral_iron_ore": 6, "canto1:mineral_coal": 2, "S01": 1}
	var wear := {"recipe": "V01", "durability": 10, "maximum": 30, "patches": 3, "patch_limit": 3,
		"overhauls": -1, "kit": "S01", "broken": false}

	func _init() -> void:
		super("http://127.0.0.1", "/fixture")

	func call_api(method: int, path: String, body: Variant = null, _extra_header: String = "") -> Dictionary:
		if path == SanctuaryForge.API + "/maintenance":
			assert(body == {"operation": "patch", "item": "fixture-sword"})
			wear["durability"] = 25
			wear["patches"] = 2
			stock.erase("S01")
			return {"status": 200, "response": {}}
		assert(path == SanctuaryForge.API)
		if method == HTTPClient.METHOD_POST:
			assert(body == {"recipe": "L01", "batches": 2})
			requests += 1
			gold -= 8
			stock = {"L01": 4, "S01": 1}
			return {"status": 200, "response": {}}
		return {"status": 200, "response": {"recipes": [
			{"code": "L01", "availability": "available", "name_en": "Steel blank", "name_vi": "Phôi thép",
				"quantity": 2, "gold": 4, "unlock": "basic", "ingredients": {"canto1:mineral_iron_ore": 3, "canto1:mineral_coal": 1}},
			{"code": "V01", "availability": "forge_in_preparation", "name_en": "Knight longsword", "name_vi": "Trường kiếm Knight",
				"quantity": 1, "gold": 12, "unlock": "basic", "ingredients": {"L01": 1}},
		], "stock": stock, "gold": gold, "equipment": [
			{"id": "fixture-sword", "template": "canto1:knight_longsword", "member": "knight_1", "wear": wear},
		], "roster": [{"id": "knight_1", "role": "knight"}]}}


func _initialize() -> void:
	_run.call_deferred()


func _run() -> void:
	Localization.set_language("vi", false)
	var remote := ForgeSession.new()
	root.add_child(remote)
	var town := SharedSanctuary.new()
	root.add_child(town)
	town.remote = remote
	town.present({"you": "7", "area": {"width": 384, "height": 224}, "invitations": [],
		"players": [{"account": "7", "x": 32, "y": 112, "seq": "0"}]})
	town.opened = true
	assert(town._world.get_children().any(func(node: Node) -> bool:
		return node is Sprite2D and node.texture == UiArt.texture("smithy", "blacksmith")))
	town._show_forge()
	assert(not is_instance_valid(town._forge), "The far end of town is outside forge range.")
	town._me.position = SharedSanctuary.FORGE_APPROACH
	assert(town._at_forge(), "Approaching the outdoor blacksmith enables the forge.")
	assert(town._smithy_step(Vector2(265, 108), Vector2(0, -4)) == Vector2(265, 108),
		"The forge's footprint blocks walking through it.")
	town._show_forge()
	await process_frame
	var panel: SanctuaryForge = town._forge
	assert(panel.visible and town._overlay_visible(), "The shared town opens the authenticated Forge screen.")
	assert(panel._material_rows.get_child_count() == 2)
	var first_icon: TextureRect = panel._material_rows.get_child(0).get_child(0)
	assert(first_icon.texture == UiArt.item_icon("canto1:mineral_iron_ore"))
	var weapons := {}
	for number in range(1, 21):
		var icon := UiArt.item_icon("forge_v%02d" % number)
		assert(icon != null and icon.get_size() == Vector2(64, 64))
		weapons[icon.resource_path] = true
	assert(weapons.size() == 20, "Every weapon recipe has its own resolved icon.")
	panel._batch.value = 2
	var ok := panel._choice.get_item_text(0).contains("Phôi thép") and panel._summary.text.contains("8 Vàng")
	ok = ok and not panel._craft.disabled
	await panel._confirm()
	ok = ok and remote.requests == 1 and panel._craft.disabled and int(panel._stock.get("L01", 0)) == 4
	panel._group.select(3)
	panel._filter()
	ok = ok and panel._craft.disabled and panel._choice.get_item_text(0).contains("Trường kiếm Knight")
	ok = ok and panel._item_preview.texture == UiArt.item_icon("canto1:knight_longsword")
	panel._mode.button_pressed = true
	ok = ok and panel._summary.text.contains("10/30") and not panel._gear_buttons["patch"].disabled
	await panel._maintain("patch")
	ok = ok and panel._summary.text.contains("25/30") and panel._gear_buttons["patch"].disabled
	print("Godot Sanctuary Forge: ", "PASS" if ok else "FAIL")
	quit(0 if ok else 1)
