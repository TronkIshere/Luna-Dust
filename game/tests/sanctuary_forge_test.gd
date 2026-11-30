extends SceneTree


class ForgeSession extends RemoteSession:
	var requests := 0
	var gold := 12
	var stock := {"canto1:mineral_iron_ore": 6, "canto1:mineral_coal": 2}

	func _init() -> void:
		super("http://127.0.0.1", "/fixture")

	func call_api(method: int, path: String, body: Variant = null, _extra_header: String = "") -> Dictionary:
		assert(path == SanctuaryForge.API)
		if method == HTTPClient.METHOD_POST:
			assert(body == {"recipe": "L01", "batches": 2})
			requests += 1
			gold -= 8
			stock = {"L01": 4}
			return {"status": 200, "response": {}}
		return {"status": 200, "response": {"recipes": [
			{"code": "L01", "availability": "available", "name_en": "Steel blank", "name_vi": "Phôi thép",
				"quantity": 2, "gold": 4, "unlock": "basic", "ingredients": {"canto1:mineral_iron_ore": 3, "canto1:mineral_coal": 1}},
			{"code": "V01", "availability": "forge_in_preparation", "name_en": "Knight longsword", "name_vi": "Trường kiếm Knight",
				"quantity": 1, "gold": 12, "unlock": "basic", "ingredients": {"L01": 1}},
		], "stock": stock, "gold": gold}}


func _initialize() -> void:
	_run.call_deferred()


func _run() -> void:
	Localization.set_language("vi", false)
	var remote := ForgeSession.new()
	root.add_child(remote)
	var hall = (load("res://scenes/canto_campaign.tscn") as PackedScene).instantiate()
	hall.guild_hall_only = true
	hall.guild_board_session = remote
	root.add_child(hall)
	await process_frame
	assert(not hall._at_forge(), "The entrance is outside forge range.")
	hall.avatar.position = hall.map.anchor_position("fireplace")
	assert(hall._at_forge(), "The hearth is the forge interaction.")
	hall._open_forge()
	await process_frame
	var panel: SanctuaryForge = hall._forge
	assert(panel.visible, "The hall opens an authenticated Forge screen.")
	panel._batch.value = 2
	var ok := panel._choice.get_item_text(0).contains("Phôi thép") and panel._summary.text.contains("8 Vàng")
	ok = ok and not panel._craft.disabled
	await panel._confirm()
	ok = ok and remote.requests == 1 and panel._craft.disabled and int(panel._stock.get("L01", 0)) == 4
	panel._group.select(3)
	panel._filter()
	ok = ok and panel._craft.disabled and panel._choice.get_item_text(0).contains("Trường kiếm Knight")
	print("Godot Sanctuary Forge: ", "PASS" if ok else "FAIL")
	quit(0 if ok else 1)
