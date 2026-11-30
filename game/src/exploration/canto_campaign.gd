extends Node2D
## The local Canto review campaign uses the authored maps and the packaged Java
## runtime. F6 renders the freely traversable map review without the runtime.

const GUILD_FORM := preload("res://src/ui/guild_profile_form.gd")
const FIRST_ZONE := "z0_cliff_outcrop"
const OPENING_BEATS := [
	"Tới kiếm và giáp dưới dấu chỉ đường, rồi nhấn E.",
	"Tới vũng nước dưới dấu chỉ đường, rồi nhấn E.",
	"Đi tới mỏm nhìn biển phía nam.",
	"Cổng đã mở. Theo lối đá phía đông sang sân phế tích.",
]
const CONTRACTS := [
	["canto1:quest_ruins", ["canto1:dlg_first_morning", "canto1:dlg_ruins_entry"]],
	["canto1:quest_ruins_well", ["canto1:dlg_lamp_keepers"]],
	["canto1:moonwatch_beast", ["canto1:dlg_moonwatch_temple"]],
	["canto1:tide_eye_matriarch", ["canto1:dlg_julian_inn", "canto1:dlg_alice_chapel", "canto1:dlg_town_talk",
		"canto1:dlg_tidecaves_entry", "canto1:dlg_tidecaves_deep"]],
	["canto1:tidewarden", ["canto1:dlg_grotto_approach"]],
]
const ROOM_DIALOGUE := {
	"canto1:quest_ruins": {"room-6": "canto1:dlg_first_camp"},
	"canto1:quest_ruins_well": {"room-1": "canto1:dlg_ossuary_well", "b1": "canto1:dlg_ossuary_well"},
	"canto1:tide_eye_matriarch": {"room-1": "canto1:dlg_tide_pool", "b1": "canto1:dlg_tide_pool"},
}
const STORY_FONT := preload("res://assets/fonts/body_12.tres")
const SPEED := 100.0
const INTERACT_RANGE := 34.0
const VIEW := Vector2(640, 360)
const QUEST_BOARD := preload("res://src/ui/quest_board.gd")


@onready var avatar: AnimatedSprite2D = $Avatar
@onready var camera: Camera2D = $Camera2D
@onready var caption: Label = $HUD/Caption

var map: CantoMap
var facing := Vector2.DOWN
var opening: PrologueTriggers
var gear: Node2D
var objective: Label
var guild_sign: Label

signal story_next
signal story_choice_selected(index: int)
signal guild_hall_exited
signal quest_preparation_requested(selection: Dictionary)

var campaign := false
var story_busy := false
var dialogues := {}
var pickups := {}
var collected := {}
var inventory := {}
var active_play: Node2D
var contract_index := 0
var guild_name := ""
var message_panel: PanelContainer
var message_line: HBoxContainer
var message_portrait: TextureRect
var message_text: Label
var story_button: Button
var choice_buttons: VBoxContainer
var guild_session: RemoteSession
var guild_form: PanelContainer
var pause_menu: PauseMenu
var journal: Array = []
var finished_room_dialogue: Dictionary = {}
var guild_hall_only := false
var guild_board_session: RemoteSession
var quest_board: QuestBoard
var _board_prompt: Button
var _forge_prompt: Button
var _forge: SanctuaryForge


func _ready() -> void:
	avatar.sprite_frames = CharacterArt.frames("awakened", false)
	var script_data: Variant = CantoMap.pack_file("triggers.json")
	if not script_data is Dictionary:
		push_error("Could not load Canto I opening triggers")
		return
	opening = PrologueTriggers.new(script_data)
	_board_prompt = Button.new()
	_board_prompt.text = "ui.quest_board.interact"
	_board_prompt.position = Vector2(18, 318)
	_board_prompt.pressed.connect(_open_quest_board)
	_board_prompt.hide()
	$HUD.add_child(_board_prompt)
	if guild_hall_only:
		_forge_prompt = Button.new()
		_forge_prompt.text = "ui.forge.interact"
		_forge_prompt.position = Vector2(18, 318)
		_forge_prompt.pressed.connect(_open_forge)
		_forge_prompt.hide()
		$HUD.add_child(_forge_prompt)
		opening.flags["FLAG_FIRE_LIT"] = true
		_show_zone("z5_guild_hall", "south")
		return
	campaign = "--canto-campaign" in LaunchOptions.args()
	if campaign:
		_load_story(script_data)
		_build_story_panel()
		GameSettings.bus.changed.connect(_on_setting)
	_show_zone(FIRST_ZONE)
	if is_instance_valid(map):
		_handle_opening("start", "")

	if campaign and "--canto-campaign-test" in LaunchOptions.args():
		var driver := preload("res://src/qa/canto_campaign_driver.gd").new()
		add_child(driver)
		driver.run.call_deferred(self, LaunchOptions.option("--canto-captures="))


func _physics_process(delta: float) -> void:
	if not is_instance_valid(map) or story_busy or is_instance_valid(pause_menu) or _quest_board_visible() or _forge_visible():
		return
	_board_prompt.visible = _at_quest_board()
	if is_instance_valid(_forge_prompt):
		_forge_prompt.visible = not _board_prompt.visible and _at_forge()
	var direction := Input.get_vector("walk_left", "walk_right", "walk_up", "walk_down")
	if campaign or map.data["zone"] == "Z0" and not opening.flags.has("FLAG_SEA_SEEN"):
		for area: String in map.areas_at(avatar.position):
			_handle_opening("enter", area)
			if story_busy:
				return
	if direction.is_zero_approx():
		avatar.pause()
		return
	var step := direction * SPEED * delta
	_try_step(Vector2(step.x, 0))
	_try_step(Vector2(0, step.y))
	_follow_avatar()
	facing = direction
	_pose_avatar(false)
	var exit_name := map.exit_at(avatar.position)
	if exit_name.is_empty():
		return
	if guild_hall_only:
		guild_hall_exited.emit()
		return
	if (campaign or map.data["zone"] == "Z0") and not map.exit_open(exit_name, opening.flags):
		if map.data["zone"] == "Z0":
			_caption()
			caption.text += "\nCổng đang khóa. Hãy làm bước được đánh dấu."
		return
	var door: Dictionary = map.data["exits"][exit_name]
	var destination: String = door["to"]
	if destination.begins_with("canto1:"):
		_show_zone(destination.trim_prefix("canto1:"), door["entry"])
	elif campaign and destination == "expedition":
		story_busy = true
		_start_contract.call_deferred()


func _unhandled_input(event: InputEvent) -> void:
	if story_busy or is_instance_valid(pause_menu) or _quest_board_visible() or _forge_visible():
		return
	if event is InputEventMouseButton and event.button_index == MOUSE_BUTTON_LEFT and event.pressed and _at_quest_board():
		var at := _nearby_quest_board()
		var clicked: Vector2 = get_global_transform_with_canvas().affine_inverse() * event.position
		if Rect2(at + Vector2(-47, -110), Vector2(94, 91)).has_point(clicked):
			get_viewport().set_input_as_handled()
			_open_quest_board()
			return
	if not event.is_action_pressed("ui_cancel"):
		return
	if guild_hall_only:
		get_viewport().set_input_as_handled()
		guild_hall_exited.emit()
		return
	if not campaign:
		return
	get_viewport().set_input_as_handled()
	pause_menu = PauseMenu.new()
	if opening.flags.has("FLAG_JOURNAL"):
		for entry: Dictionary in journal:
			if opening.flags.has(entry.get("requires", "")):
				pause_menu.journal_entries.append(entry)
	$HUD.add_child(pause_menu)
	pause_menu.quit_confirmed.connect(func() -> void: SceneRouter.go_to("res://scenes/boot.tscn"))


func _on_setting(key: String, _value: Variant) -> void:
	if key == "hints" and is_instance_valid(map):
		_update_story_map()


func _unhandled_key_input(event: InputEvent) -> void:
	if not is_instance_valid(map) or is_instance_valid(pause_menu) or _quest_board_visible() or _forge_visible() or not event is InputEventKey:
		return
	if event.physical_keycode != KEY_E or not event.pressed or event.echo:
		return
	if story_busy:
		if is_instance_valid(message_panel) and message_panel.visible and not choice_buttons.visible:
			story_next.emit()
		return
	if _at_quest_board():
		get_viewport().set_input_as_handled()
		_open_quest_board()
		return
	if _at_forge():
		get_viewport().set_input_as_handled()
		_open_forge()
		return
	if not campaign and map.data["zone"] != "Z0":
		return
	if campaign and map.data["zone"] == "Z5" and map.nearby_service(avatar.position) == "recovery":
		story_busy = true
		await _buy_provisions()
		story_busy = false
		return
	for target: String in map.data["anchors"]:
		if avatar.position.distance_to(map.anchor_position(target)) <= INTERACT_RANGE:
			if campaign:
				_collect(target)
			if _handle_opening("interact", target):
				break


func _at_forge() -> bool:
	return guild_hall_only and is_instance_valid(guild_board_session) and map.data["anchors"].has("fireplace") \
		and avatar.position.distance_to(map.anchor_position("fireplace")) <= INTERACT_RANGE


func _forge_visible() -> bool:
	return is_instance_valid(_forge) and _forge.visible


func _open_forge() -> void:
	if not _at_forge() or _forge_visible():
		return
	if not is_instance_valid(_forge):
		_forge = SanctuaryForge.new()
		$HUD.add_child(_forge)
	avatar.pause()
	_forge_prompt.hide()
	_forge.open_forge(guild_board_session)


func _at_quest_board() -> bool:
	return _nearby_quest_board() != Vector2.INF


func _nearby_quest_board() -> Vector2:
	if not is_instance_valid(map):
		return Vector2.INF
	var nearest := Vector2.INF
	var best := INTERACT_RANGE
	for name: String in map.data["anchors"]:
		if name.begins_with("quest_board"):
			var at := map.anchor_position(name)
			var distance := avatar.position.distance_to(at)
			if distance <= best:
				nearest = at
				best = distance
	return nearest


func _quest_board_visible() -> bool:
	return is_instance_valid(quest_board) and quest_board.visible


func _open_quest_board() -> void:
	if not _at_quest_board() or story_busy or is_instance_valid(pause_menu) or _quest_board_visible() or _forge_visible():
		return
	if not is_instance_valid(quest_board):
		quest_board = QUEST_BOARD.new()
		quest_board.remote = guild_board_session
		quest_board.preparation_requested.connect(quest_preparation_requested.emit)
		$HUD.add_child(quest_board)
	avatar.pause()
	_board_prompt.hide()
	quest_board.open_board()


func _handle_opening(kind: String, target: String) -> bool:
	if story_busy:
		return false
	var trigger := _event(kind, target)
	if trigger.is_empty():
		return false
	_update_story_map()
	if campaign:
		story_busy = true
		_run_trigger.call_deferred(trigger)
	return true


func _event(kind: String, target: String) -> Dictionary:
	return opening.handle({"on": kind, "zone": map.data["id"], "target": target})


func _update_story_map() -> void:
	map.apply_flags(opening.flags)
	if is_instance_valid(gear):
		gear.visible = not opening.flags.has("FLAG_GEAR")
	if is_instance_valid(guild_sign):
		guild_sign.text = guild_name
	if is_instance_valid(objective):
		var target := _opening_target()
		var at := map.anchor_position(target) if target != "east" else map.arrival_position("east")
		objective.position = at + Vector2(-7, -34)
		objective.visible = bool(GameSettings.value("hints"))
		objective.text = "E" if target in ["sword", "puddle"] else "▼"
	_caption()


func _load_story(data: Dictionary) -> void:
	var pages: Variant = CantoMap.pack_file("narrative/journal.json")
	if pages is Dictionary:
		journal = pages.get("journal", [])
	for file in ["dialogue_prologue", "dialogue_regions", "dialogue_sanctuary"]:
		var document: Variant = CantoMap.pack_file("narrative/" + file + ".json")
		if document is Dictionary:
			for row: Dictionary in document.get("dialogues", []):
				dialogues[row["id"]] = row
	for row: Dictionary in data["pickups"]:
		pickups[row["zone"] + "/" + row["anchor"]] = row


func _run_trigger(trigger: Dictionary) -> void:
	await _present_trigger(trigger)
	_update_story_map()
	story_busy = false


func _present_trigger(trigger: Dictionary) -> void:
	for action: Dictionary in trigger["actions"]:
		match action["do"]:
			"scene":
				var opening_wake: bool = action["scene"] == "canto1:prologue_wake"
				if opening_wake:
					await _play_wake()
				await _dialogue(action["scene"])
				if opening_wake:
					avatar.sprite_frames = CharacterArt.AWAKENED_MAP
					_pose_avatar(true)
			"dialogue":
				await _dialogue(action["dialogue"])
				var next := _event("dialogue_end", action["dialogue"])
				if not next.is_empty():
					await _present_trigger(next)
			"grant":
				_grant(action["items"])
			"open":
				if action["ui"] == "guild_naming":
					await _name_guild()
				elif action["ui"] == "pack":
					await _dialogue("canto1:prologue_gear")
	_update_story_map()


func _play_wake() -> void:
	avatar.sprite_frames = CharacterArt.AWAKENED_WAKE
	var last := avatar.sprite_frames.get_frame_texture(&"wake", 5)
	CharacterArt.place_sprite(avatar, last, CharacterArt.map_extent(), 0.0)
	avatar.play(&"wake")
	await avatar.animation_finished


func _grant(items: Array) -> void:
	for id: String in items:
		inventory[id] = int(inventory.get(id, 0)) + 1


func _collect(target: String) -> void:
	var key: String = map.data["id"] + "/" + target
	if pickups.has(key) and not collected.has(key):
		var item: Dictionary = pickups[key]
		# Scripted grants are run by their trigger and must never be awarded twice.
		if target in ["shard_1", "shard_2", "shard_3", "broken_rosary", "chest"] and item.has("item"):
			collected[key] = true
			map.hide_pickup(target)
			_grant([item["item"]])
			var label := "canto1:item." + (item["item"] as String).trim_prefix("canto1:") + ".name"
			caption.text += "\n" + tr(label)


func _start_contract() -> void:
	if contract_index >= CONTRACTS.size():
		await _message("Canto I · " + guild_name)
		story_busy = false
		return
	var row: Array = CONTRACTS[contract_index]
	for id: String in row[1]:
		await _dialogue(id)
	var result := await _play(row[0])
	if result.get("ending") == "full_extraction":
		contract_index += 1
		match row[0]:
			"canto1:quest_ruins": await _dialogue("canto1:dlg_merchant_settle")
			"canto1:quest_ruins_well":
				opening.flags["FLAG_ROOT_MOTHER_DOWN"] = true
			"canto1:moonwatch_beast":
				opening.flags["FLAG_MOONWATCH_DOWN"] = true
				await _dialogue("canto1:dlg_moonwatch_after")
			"canto1:tidewarden":
				opening.flags["FLAG_TIDEWARDEN_DOWN"] = true
				await _aftermath()
	avatar.position = map.anchor_position("hunt_gate")
	_follow_avatar()
	_update_story_map()
	story_busy = false


func _aftermath() -> void:
	var grotto := RuinsArt.make_layers("boss_tidewarden_grotto", false)
	grotto.scale *= 2.0
	grotto.position = camera.position - Vector2(288, 176)
	var dust := preload("res://src/exploration/rising_dust.gd").new()
	dust.position = Vector2(140, 90) / grotto.scale * 2.0
	dust.set("settled", true)
	grotto.add_child(dust)
	add_child(grotto)
	_show_grotto(grotto, true)
	await _dialogue("canto1:dlg_ending")
	_show_grotto(grotto, false)
	await _dialogue("canto1:dlg_epilogue")
	_show_grotto(grotto, true)
	await _dialogue("canto1:dlg_hook")
	_show_grotto(grotto, false)
	grotto.queue_free()


func _show_grotto(grotto: Node2D, show_grotto: bool) -> void:
	grotto.visible = show_grotto
	map.visible = not show_grotto
	avatar.visible = not show_grotto
	caption.visible = not show_grotto


func _play(contract: String) -> Dictionary:
	var scene := load("res://scenes/expedition.tscn") as PackedScene
	active_play = scene.instantiate()
	active_play.set("campaign_contract", contract)
	if not LaunchOptions.option("--online=").is_empty():
		await _guild_login()
		active_play.set("campaign_session", guild_session)
	active_play.set("campaign_room_cue", _route_dialogue.bind(contract))
	camera.enabled = false
	map.hide()
	avatar.hide()
	$HUD.hide()
	add_child(active_play)
	var result: Dictionary = await Signal(active_play, "campaign_returned")
	remove_child(active_play)
	active_play.queue_free()
	active_play = null
	map.show()
	avatar.show()
	$HUD.show()
	camera.enabled = true
	camera.make_current()
	return result


func _route_dialogue(view: Dictionary, contract: String) -> void:
	var key: String = ROOM_DIALOGUE.get(contract, {}).get(view.get("room_id"), "")
	if key.is_empty() or finished_room_dialogue.has(key):
		return
	finished_room_dialogue[key] = true
	caption.hide()
	$HUD.layer = 3
	$HUD.show()
	await _dialogue(key)
	$HUD.hide()
	$HUD.layer = 1
	caption.show()


func _build_story_panel() -> void:
	message_panel = PanelContainer.new()
	message_panel.name = "Story"
	message_panel.theme = preload("res://assets/ui/slice_theme.tres")
	message_panel.position = Vector2(12, 238)
	message_panel.size = Vector2(616, 105)
	var body := VBoxContainer.new()
	message_panel.add_child(body)
	message_line = HBoxContainer.new()
	body.add_child(message_line)
	message_portrait = TextureRect.new()
	message_portrait.custom_minimum_size = Vector2(48, 48)
	message_portrait.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	message_portrait.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_CENTERED
	message_portrait.texture_filter = CanvasItem.TEXTURE_FILTER_NEAREST
	message_portrait.hide()
	message_line.add_child(message_portrait)
	message_text = Label.new()
	message_text.add_theme_font_override("font", STORY_FONT)
	message_text.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	message_text.custom_minimum_size.y = 44
	message_text.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	message_line.add_child(message_text)
	story_button = Button.new()
	story_button.text = tr("ui.title.continue")
	story_button.pressed.connect(func() -> void: story_next.emit())
	body.add_child(story_button)
	choice_buttons = VBoxContainer.new()
	choice_buttons.hide()
	body.add_child(choice_buttons)
	$HUD.add_child(message_panel)
	message_panel.hide()


func _message(line: String, portrait: Texture2D = null) -> void:
	message_portrait.texture = portrait
	message_portrait.visible = portrait != null
	message_text.text = line
	story_button.text = "%s [E]" % tr("ui.title.continue")
	message_panel.show()
	story_button.grab_focus()
	await story_next
	message_panel.hide()


func _dialogue(id: String) -> void:
	var lines: Array = dialogues.get(id, {}).get("lines", [])
	for row: Dictionary in lines:
		if row.has("text"):
			await _message(tr(row["text"]), CharacterArt.dialogue_portrait(row.get("speaker", ""), row.get("expression", "")))
			if id == "canto1:prologue_quarter" and row.get("speaker") == "canto1:spk_child":
				await _child_runs()
		elif row.has("choices"):
			var choices: Array = row["choices"]
			var chosen := await _choose_story_line(choices)
			if chosen >= 0:
				for reply: Dictionary in choices[chosen].get("then", []):
					await _message(tr(reply["text"]),
						CharacterArt.dialogue_portrait(reply.get("speaker", ""), reply.get("expression", "")))
	if not lines.is_empty() and "--canto-campaign-test" in LaunchOptions.args():
		print("CANTO STORY ", id)


func _child_runs() -> void:
	if not is_instance_valid(map) or map.data["zone"] != "Z4":
		return
	var destination := map.anchor_position("child_run_to")
	var travel := map.walk_npc("child", destination, 112.0)
	if travel == null:
		return
	var focus: bool = GameSettings.value("closeups") and not GameSettings.value("flicker_reduction")
	if focus:
		_follow_position(map.anchor_position("child").lerp(destination, 0.5))
		camera.reset_smoothing()
	await travel.finished
	if focus:
		_follow_avatar()
		camera.reset_smoothing()


func _choose_story_line(options: Array, show_heading := false) -> int:
	if options.is_empty():
		return -1
	message_line.visible = show_heading
	message_portrait.hide()
	story_button.hide()
	for index in options.size():
		var button := Button.new()
		button.text = options[index]["text"]
		button.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
		button.pressed.connect(func() -> void: story_choice_selected.emit(index), CONNECT_ONE_SHOT)
		choice_buttons.add_child(button)
	choice_buttons.show()
	message_panel.show()
	choice_buttons.get_child(0).grab_focus()
	var selected: int = await story_choice_selected
	message_panel.hide()
	choice_buttons.hide()
	for button: Node in choice_buttons.get_children():
		choice_buttons.remove_child(button)
		button.queue_free()
	message_line.show()
	story_button.show()
	return selected



func _guild_login() -> void:
	if not is_instance_valid(guild_session):
		var url := LaunchOptions.option("--online=")
		if url.is_empty():
			url = LaunchOptions.option("--guild-online=")
		guild_session = RemoteSession.new(LaunchOptions.online_url() if url.is_empty() else url, "")
		add_child(guild_session)
	if not guild_session.is_logged_in():
		var login := LoginScreen.new(guild_session)
		login.position = Vector2(156, 65)
		login.size = Vector2(328, 160)
		login.theme = message_panel.theme
		$HUD.add_child(login)
		var email := LaunchOptions.option("--online-email=")
		if not email.is_empty():
			login.email.text = email
			login.password.text = LaunchOptions.option("--online-password=")
			login.submit.call_deferred(false)
		else:
			login.email.grab_focus()
		await login.logged_in
		login.queue_free()

func _buy_provisions() -> void:
	await _guild_login()
	var catalog := await guild_session.call_api(HTTPClient.METHOD_GET, "/sanctuary/provisions/v1")
	if catalog.get("status") != 200:
		await _message(tr("ui.shop.unavailable"))
		return
	var view: Dictionary = catalog.response
	var items: Array = view.prices.keys()
	items.sort()
	var options := []
	for item: String in items:
		options.append({"text": tr("ui.shop.offer") % [tr("core:" + item), int(view.prices[item]), int(view.stock.get(item, 0))]})
	options.append({"text": tr("ui.shop.leave")})
	var previous_position := message_panel.position
	message_panel.position.y = 132
	message_text.text = tr("ui.shop.gold") % int(view.gold)
	var selected := await _choose_story_line(options, true)
	message_panel.position = previous_position
	if selected < 0 or selected >= items.size():
		return
	var presence := await guild_session.call_api(HTTPClient.METHOD_POST, "/sanctuary/enter")
	if presence.get("status") != 200:
		await _message(tr("ui.shop.unavailable"))
		return
	var item: String = items[selected]
	var purchase := await guild_session.call_api(HTTPClient.METHOD_POST, "/sanctuary/provisions/v1", {"item": item, "quantity": 1})
	await guild_session.call_api(HTTPClient.METHOD_POST, "/sanctuary/leave")
	if purchase.get("status") == 200:
		await _message(tr("ui.shop.purchased") % tr("core:" + item))
	else:
		await _message(tr("ui.sanctuary.refused") % purchase.get("response", {}).get("code", tr("ui.shop.unavailable")))


func _name_guild() -> void:
	await _guild_login()
	var form := GUILD_FORM.new()
	guild_form = form
	form.position = Vector2(94, 68)
	form.size = Vector2(452, 224)
	$HUD.add_child(form)
	form.open.call_deferred(guild_session)
	var profile: Dictionary = await form.named
	form.queue_free()
	guild_form = null
	guild_name = profile["name"]
	opening.flags["FLAG_GUILD_NAMED"] = true
	await _dialogue("canto1:prologue_named")



func _try_step(step: Vector2) -> void:
	var at := avatar.position + step
	# On edge doors, visuals can extend outside the map but the foot origin must
	# still enter the actual authored arrival cell.
	if not map.can_walk(at):
		return
	if map.exit_at(at).is_empty() and not map.can_stand(at):
		return
	avatar.position = at


func _show_zone(zone: String, entry := "") -> void:
	var next := CantoMap.new()
	var legend: Variant = CantoMap.pack_file("maps/legend.json")
	if next.build(CantoMap.pack_file("maps/%s.json" % zone), legend) != OK:
		next.free()
		push_error("Could not load authored review zone %s" % zone)
		return
	var at := next.arrival_position(entry)
	if at == Vector2.INF:
		next.free()
		push_error("No walkable arrival for %s via %s" % [zone, entry])
		return
	if is_instance_valid(map):
		remove_child(map)
		map.queue_free()
	map = next
	_board_prompt.hide()
	y_sort_enabled = map.y_sort_enabled
	avatar.z_index = 0 if y_sort_enabled else 2
	add_child(map)
	move_child(map, 0)
	avatar.position = at
	_follow_avatar()
	camera.reset_smoothing()
	_pose_avatar(true)
	for target: String in map.data["anchors"]:
		if collected.has(map.data["id"] + "/" + target):
			map.hide_pickup(target)
	gear = null
	objective = null
	guild_sign = null
	if zone == "z4_poor_quarter" and campaign:
		guild_sign = Label.new()
		guild_sign.add_theme_font_override("font", STORY_FONT)
		guild_sign.add_theme_color_override("font_outline_color", Color("#060707"))
		guild_sign.add_theme_constant_override("outline_size", 3)
		guild_sign.position = map.anchor_position("guild_sign") + Vector2(-95, -10)
		map.add_child(guild_sign)
	if zone == FIRST_ZONE:
		gear = Node2D.new()
		gear.position = map.anchor_position("sword")
		for item: String in ["rusted_sword", "holed_plate"]:
			var icon := Sprite2D.new()
			icon.texture = CantoMap.module_texture("items", item)
			if icon.texture == null:
				icon.texture = PlaceholderArt.item_icon("canto1:" + item)
			icon.position.x = -13 if gear.get_child_count() == 0 else 13
			gear.add_child(icon)
		objective = Label.new()
		objective.add_theme_font_override("font", STORY_FONT)
		objective.add_theme_color_override("font_color", Color("#c6e6e2"))
		objective.add_theme_color_override("font_outline_color", Color("#060707"))
		objective.add_theme_constant_override("outline_size", 4)
		objective.add_theme_font_size_override("font_size", 16)
		objective.mouse_filter = Control.MOUSE_FILTER_IGNORE
		objective.z_index = 3
		map.add_child(objective)
		gear.visible = not opening.flags.has("FLAG_GEAR")
		map.add_child(gear)
	_update_story_map()


func _opening_target() -> String:
	if not opening.flags.has("FLAG_GEAR"):
		return "sword"
	if not opening.flags.has("FLAG_JOURNAL"):
		return "puddle"
	return "east" if opening.flags.has("FLAG_SEA_SEEN") else "sea_edge"


func _caption() -> void:
	var instruction := "WASD / phím mũi tên"
	if map.data["zone"] == "Z0" and not opening.fired.is_empty():
		instruction += " · " + OPENING_BEATS[mini(opening.fired.size(), OPENING_BEATS.size()) - 1]
	if campaign:
		if map.data["zone"] == "Z1a" and not opening.flags.has("FLAG_COURT_CHECKED"):
			instruction += " · Kiểm tra đống than ở giữa sân (E)"
		elif map.data["zone"] == "Z1b" and not opening.flags.has("FLAG_SHARD"):
			instruction += " · Kiểm tra mảnh giáp ở điện thờ (E)"
		elif map.data["zone"] == "Z1c" and not opening.flags.has("FLAG_PASSAGE_CHECKED"):
			instruction += " · Kiểm tra lối cuối hành lang (E)"
		elif map.data["zone"] == "Z3" and not opening.flags.has("FLAG_MERCHANT"):
			instruction += " · E"
		elif map.data["zone"] == "Z5" and not opening.flags.has("FLAG_GUILD_NAMED"):
			instruction += " · E"
		elif map.data["zone"] == "Z4" and not guild_name.is_empty():
			instruction += " · " + guild_name + "  %d/%d" % [contract_index, CONTRACTS.size()]
	if campaign and not GameSettings.value("hints"):
		instruction = ""
	caption.text = "%s · %s\n%s" % [
		map.data["zone"], (map.data["id"] as String).substr((map.data["id"] as String).find("_") + 1)
			.replace("_", " ").capitalize(), instruction,
	]


func _follow_avatar() -> void:
	_follow_position(avatar.position)


func _follow_position(at: Vector2) -> void:
	var extent := map.world_size()
	var half := VIEW / 2.0
	camera.position = Vector2(
		clampf(at.x, half.x, extent.x - half.x) if extent.x >= VIEW.x else extent.x / 2.0,
		clampf(at.y, half.y, extent.y - half.y) if extent.y >= VIEW.y else extent.y / 2.0,
	).round()


func _pose_avatar(still: bool) -> void:
	var clip := CharacterArt.walk_clip(facing, avatar.sprite_frames)
	avatar.play(clip)
	if still:
		avatar.set_frame_and_progress(0, 0.0)
		avatar.pause()
	var actor_size: Array = map.data.get("actor_size", [0, 0])
	CharacterArt.place_sprite(avatar, avatar.sprite_frames.get_frame_texture(clip, avatar.frame),
		CharacterArt.map_extent(), 0.0, Vector2(actor_size[0], actor_size[1]))
