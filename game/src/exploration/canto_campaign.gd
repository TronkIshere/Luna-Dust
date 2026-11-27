extends Node2D
## The local Canto review campaign uses the authored maps and the packaged Java
## runtime. F6 renders the freely traversable map review without the runtime.

const FIRST_ZONE := "z0_cliff_outcrop"
const OPENING_BEATS := [
	"Tới kiếm và giáp dưới dấu chỉ đường, rồi nhấn E.",
	"Tới vũng nước dưới dấu chỉ đường, rồi nhấn E.",
	"Đi tới mỏm nhìn biển phía nam.",
	"Cổng đã mở. Theo lối đá phía đông sang sân phế tích.",
]
const CONTRACTS := [
	["canto1:root_mother", ["canto1:dlg_first_morning", "canto1:dlg_ruins_entry", "canto1:dlg_lamp_keepers"]],
	["canto1:moonwatch_beast", ["canto1:dlg_moonwatch_temple"]],
	["canto1:tide_eye_matriarch", ["canto1:dlg_julian_inn", "canto1:dlg_alice_chapel", "canto1:dlg_town_talk",
		"canto1:dlg_tidecaves_entry", "canto1:dlg_tidecaves_deep"]],
	["canto1:tidewarden", ["canto1:dlg_grotto_approach"]],
]
const STORY_FONT := preload("res://assets/fonts/body_12.tres")
const SPEED := 100.0
const INTERACT_RANGE := 34.0
const VIEW := Vector2(640, 360)
const FOOTPRINT := [Vector2(-6, 0), Vector2(6, 0), Vector2(0, -4), Vector2(0, 4)]

@onready var avatar: AnimatedSprite2D = $Avatar
@onready var camera: Camera2D = $Camera2D
@onready var caption: Label = $HUD/Caption

var map: CantoMap
var facing := Vector2.DOWN
var opening: PrologueTriggers
var gear: Node2D
var objective: Label
var guild_sign: Label
var encounter_rows := {}

signal story_next

var campaign := false
var story_busy := false
var dialogues := {}
var pickups := {}
var collected := {}
var inventory := {}
var active_play: Node2D
var retry_fight := ""
var contract_index := 0
var guild_name := ""
var message_panel: PanelContainer
var message_text: Label
var story_button: Button
var name_input: LineEdit


func _ready() -> void:
	avatar.sprite_frames = CharacterArt.frames("awakened", false)
	var script_data: Variant = CantoMap.pack_file("triggers.json")
	if not script_data is Dictionary:
		push_error("Could not load Canto I opening triggers")
		return
	opening = PrologueTriggers.new(script_data)
	campaign = "--canto-campaign" in LaunchOptions.args()
	if campaign:
		_load_story(script_data)
		_build_story_panel()
	_show_zone(FIRST_ZONE)
	if is_instance_valid(map):
		_handle_opening("start", "")

	if campaign and "--canto-campaign-test" in LaunchOptions.args():
		var driver := preload("res://src/qa/canto_campaign_driver.gd").new()
		add_child(driver)
		driver.run.call_deferred(self, LaunchOptions.option("--canto-captures="))


func _physics_process(delta: float) -> void:
	if not is_instance_valid(map) or story_busy:
		return
	var direction := Input.get_vector("walk_left", "walk_right", "walk_up", "walk_down")
	if campaign and not retry_fight.is_empty():
		var encounter: Dictionary = encounter_rows[retry_fight]
		if map.data["id"] == encounter["zone"] \
				and avatar.position.distance_to(map.anchor_position(encounter["anchor"])) <= 25.0:
			_retry_encounter.call_deferred()
			story_busy = true
			return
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


func _unhandled_key_input(event: InputEvent) -> void:
	if not is_instance_valid(map) or not event is InputEventKey:
		return
	if event.physical_keycode != KEY_E or not event.pressed or event.echo:
		return
	if story_busy:
		if is_instance_valid(message_panel) and message_panel.visible and not name_input.visible:
			story_next.emit()
		return
	if not campaign and map.data["zone"] != "Z0":
		return
	for target: String in map.data["anchors"]:
		if avatar.position.distance_to(map.anchor_position(target)) <= INTERACT_RANGE:
			if campaign:
				_collect(target)
			if _handle_opening("interact", target):
				break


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
		objective.text = "E" if target in ["sword", "puddle"] else "▼"
	_caption()


func _load_story(data: Dictionary) -> void:
	for file in ["dialogue_prologue", "dialogue_regions", "dialogue_sanctuary"]:
		var document: Variant = CantoMap.pack_file("narrative/" + file + ".json")
		if document is Dictionary:
			for row: Dictionary in document.get("dialogues", []):
				dialogues[row["id"]] = row
	for row: Dictionary in data["encounters"]:
		encounter_rows[row["id"]] = row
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
				await _dialogue(action["scene"])
			"dialogue":
				await _dialogue(action["dialogue"])
				var next := _event("dialogue_end", action["dialogue"])
				if not next.is_empty():
					await _present_trigger(next)
			"battle":
				await _tutorial(action["encounter"])
			"grant":
				_grant(action["items"])
			"open":
				if action["ui"] == "guild_naming":
					await _name_guild()
				elif action["ui"] == "pack":
					await _dialogue("canto1:prologue_gear")
	_update_story_map()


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
			_grant([item["item"]])
			var label := "canto1:item." + (item["item"] as String).trim_prefix("canto1:") + ".name"
			caption.text += "\n" + tr(label)


func _retry_encounter() -> void:
	await _tutorial(retry_fight)
	_update_story_map()
	story_busy = false


func _tutorial(encounter: String) -> void:
	var result := await _play("res://scenes/ranked_combat.tscn", encounter, "")
	if result.get("outcome") == "victory":
		retry_fight = ""
		_grant(encounter_rows[encounter]["rewards"])
		var next := _event("battle_won", encounter)
		if not next.is_empty():
			await _present_trigger(next)
	else:
		retry_fight = encounter
		_show_zone("z1a_ruin_court")
		avatar.position = map.anchor_position("embers")
		_follow_avatar()


func _start_contract() -> void:
	if contract_index >= CONTRACTS.size():
		await _message("Canto I · " + guild_name)
		story_busy = false
		return
	var row: Array = CONTRACTS[contract_index]
	for id: String in row[1]:
		await _dialogue(id)
	var result := await _play("res://scenes/expedition.tscn", "", row[0])
	if result.get("ending") == "full_extraction":
		contract_index += 1
		match contract_index:
			1: await _dialogue("canto1:dlg_merchant_settle")
			2:
				opening.flags["FLAG_MOONWATCH_DOWN"] = true
				await _dialogue("canto1:dlg_moonwatch_after")
			4:
				opening.flags["FLAG_TIDEWARDEN_DOWN"] = true
				await _aftermath()
				await _dialogue("canto1:dlg_epilogue")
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
	map.hide()
	avatar.hide()
	caption.hide()
	add_child(grotto)
	await _dialogue("canto1:dlg_ending")
	await _dialogue("canto1:dlg_hook")
	grotto.queue_free()
	map.show()
	avatar.show()
	caption.show()


func _play(path: String, scenario: String, contract: String) -> Dictionary:
	var scene := load(path) as PackedScene
	active_play = scene.instantiate()
	active_play.set("campaign_scenario", scenario)
	active_play.set("campaign_contract", contract)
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


func _build_story_panel() -> void:
	message_panel = PanelContainer.new()
	message_panel.name = "Story"
	message_panel.theme = preload("res://assets/ui/slice_theme.tres")
	message_panel.position = Vector2(12, 238)
	message_panel.size = Vector2(616, 105)
	var body := VBoxContainer.new()
	message_panel.add_child(body)
	message_text = Label.new()
	message_text.add_theme_font_override("font", STORY_FONT)
	message_text.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	message_text.custom_minimum_size = Vector2(595, 44)
	body.add_child(message_text)
	name_input = LineEdit.new()
	name_input.max_length = 24
	name_input.hide()
	body.add_child(name_input)
	story_button = Button.new()
	story_button.text = tr("ui.title.continue")
	story_button.pressed.connect(func() -> void: story_next.emit())
	body.add_child(story_button)
	$HUD.add_child(message_panel)
	message_panel.hide()


func _message(line: String) -> void:
	message_text.text = line
	story_button.text = tr("ui.title.continue") + ("" if name_input.visible else " · E")
	message_panel.show()
	story_button.grab_focus()
	await story_next
	message_panel.hide()


func _dialogue(id: String) -> void:
	for row: Dictionary in dialogues.get(id, {}).get("lines", []):
		if row.has("text"):
			await _message(tr(row["text"]))



func _name_guild() -> void:
	name_input.show()
	name_input.grab_focus()
	while guild_name.is_empty():
		await _message("Canto I · 3–24")
		var proposed := name_input.text.strip_edges()
		if proposed.length() >= 3 and proposed.is_valid_filename():
			guild_name = proposed
	name_input.hide()
	opening.flags["FLAG_GUILD_NAMED"] = true
	await _dialogue("canto1:prologue_named")


func _try_step(step: Vector2) -> void:
	var at := avatar.position + step
	# On edge doors, visuals can extend outside the map but the foot origin must
	# still enter the actual authored arrival cell.
	if not map.can_walk(at):
		return
	if map.exit_at(at).is_empty() and not FOOTPRINT.all(
		func(offset: Vector2) -> bool: return map.can_walk(at + offset)
	):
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
	y_sort_enabled = map.y_sort_enabled
	avatar.z_index = 0 if y_sort_enabled else 2
	add_child(map)
	move_child(map, 0)
	avatar.position = at
	_follow_avatar()
	camera.reset_smoothing()
	_pose_avatar(true)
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
		if map.data["zone"] == "Z3" and not opening.flags.has("FLAG_MERCHANT"):
			instruction += " · E"
		elif map.data["zone"] == "Z5" and not opening.flags.has("FLAG_GUILD_NAMED"):
			instruction += " · E"
		elif map.data["zone"] == "Z4" and not guild_name.is_empty():
			instruction += " · " + guild_name + "  %d/4" % contract_index
	caption.text = "%s · %s\n%s" % [
		map.data["zone"], (map.data["id"] as String).substr((map.data["id"] as String).find("_") + 1)
			.replace("_", " ").capitalize(), instruction,
	]


func _follow_avatar() -> void:
	var extent := map.world_size()
	var half := VIEW / 2.0
	camera.position = Vector2(
		clampf(avatar.position.x, half.x, extent.x - half.x) if extent.x >= VIEW.x else extent.x / 2.0,
		clampf(avatar.position.y, half.y, extent.y - half.y) if extent.y >= VIEW.y else extent.y / 2.0,
	).round()


func _pose_avatar(still: bool) -> void:
	var clip := CharacterArt.walk_clip(facing, avatar.sprite_frames)
	avatar.play(clip)
	if still:
		avatar.set_frame_and_progress(0, 0.0)
		avatar.pause()
	CharacterArt.place_sprite(avatar, avatar.sprite_frames.get_frame_texture(clip, avatar.frame),
		CharacterArt.map_extent(), 0.0)
