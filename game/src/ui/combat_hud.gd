class_name CombatHud
extends PanelContainer

signal preview_requested(query: Dictionary)
signal command_requested(command: Dictionary)
signal retreat_requested
signal targets_changed(ids: Array)

# The queue handles action_resolved and unit_died through CombatFeedback.
const CUE_TYPES := [
	"battle_started", "round_started", "turn_started", "turn_skipped", "hp_changed",
	"last_breath", "status_applied", "status_tick", "status_expired", "round_ended", "battle_ended",
]
const RANKED_CUES := ["rank_changed", "last_breath_ended", "retreat_resolved", "item_used", "intent_changed"]
const STATUS_TEXT := {
	"bleed": "ui.status.bleed", "blight": "ui.status.blight", "stun": "ui.status.stun", "mark": "ui.status.mark",
	"weaken": "ui.status.weaken", "blind": "ui.status.blind", "guard": "ui.status.guard", "taunt": "ui.status.taunt",
	"empower": "ui.status.empower", "ward": "ui.status.ward",
}
## The #298 status sheets use this frame order in both palettes.
const STATUS_ICONS := preload("res://assets/art/frontend/ui/status_icons.png")
const STATUS_ICONS_CB := preload("res://assets/art/frontend/ui/status_icons_cb.png")
const STATUS_ICON_ORDER := ["bleed", "blight", "stun", "mark", "weaken", "blind", "guard", "taunt"]
const STATUS_GLYPHS := {"empower": "↑", "ward": "□"}
const STATUS_ICON_SIZE := 12
const STATUS_COLOR_CB := {
	"bleed": Color("#D9A441"), "blight": Color("#6F7FB8"), "stun": Color("#F0D58A"), "mark": Color("#B5651D"),
	"weaken": Color("#AEAEA2"), "blind": Color("#9A6FB5"), "guard": Color("#8FC7C4"), "taunt": Color("#C9B26A"),
}
const STATUS_COLOR := {
	"bleed": Color(1.0, 0.66, 0.66), "blight": Color(0.70, 0.87, 0.57),
	"stun": Color(1.0, 0.88, 0.53), "mark": Color(1.0, 0.76, 0.56),
	"weaken": Color(0.88, 0.70, 0.96), "blind": Color(0.81, 0.76, 0.93),
	"guard": Color(0.64, 0.85, 0.99), "taunt": Color(0.97, 0.76, 0.81),
}
const CRESCENT := [
	Vector2(16, 1), Vector2(11, 2), Vector2(7, 5), Vector2(5, 9), Vector2(5, 14), Vector2(8, 18),
	Vector2(12, 21), Vector2(17, 21), Vector2(21, 18), Vector2(23, 15), Vector2(18, 16),
	Vector2(14, 14), Vector2(12, 11), Vector2(11, 7), Vector2(13, 3),
]
const CRESCENT_CRACKS := [
	[Vector2(11, 21), Vector2(10, 17), Vector2(12, 15), Vector2(12, 12)],
	[Vector2(4, 10), Vector2(8, 11), Vector2(9, 9), Vector2(12, 8)],
	[Vector2(9, 3), Vector2(10, 5), Vector2(8, 7)],
	[Vector2(18, 21), Vector2(19, 19), Vector2(17, 17), Vector2(17, 15)],
]
const CRESCENT_TINTS := [
	Color("#5E8F8C"), Color("#C9B26A"), Color("#B5651D"), Color("#B5483A"), Color("#9A6FB5"),
]

@onready var initiative: Label = %Initiative
@onready var intents: Container = %Intents
@onready var skills: HBoxContainer = %Skills
@onready var targets: HBoxContainer = %Targets
@onready var preview: Label = %Preview
@onready var retreat: Button = %Retreat
@onready var cue: Label = %Cue
@onready var party_status: HFlowContainer = %PartyStatus
@onready var enemy_status: HFlowContainer = %EnemyStatus
@onready var _last_breath_audio: AudioStreamPlayer = %LastBreathAudio
@onready var move: Button = get_node_or_null("%Move")
@onready var items: OptionButton = get_node_or_null("%Items")
@onready var _decision_readout: HBoxContainer = get_node_or_null("%DecisionReadout")
@onready var _decision_portrait: TextureRect = get_node_or_null("%DecisionPortrait")
@onready var _decision_actor: Label = get_node_or_null("%DecisionActor")
@onready var _decision_crescent: Control = get_node_or_null("%DecisionCrescent")
@onready var _decision_cracks: Node2D = get_node_or_null("%DecisionCrescent/Cracks")
@onready var _decision_stress_value: Label = get_node_or_null("%DecisionStressValue")

var _selected_skill := ""
var _preview_target := ""
var _queue: PresentationQueue
var _cue_audio_enabled := true
var _cue_priority := 0
var _retreat_available := false
var _input_locked := false
var _choice: Dictionary = {}
var _move_targets: Array = []
var _item_choices: Array = []
var _ranked := false
var _last_view: Dictionary = {}
var _decision_stress_tier := 0
var _skill_ranks: Dictionary = {}


func _ready() -> void:
	GameSettings.bus.changed.connect(_on_setting)
	GameSettings.bus.changed.connect(_on_ranked_text_size)
	retreat.pressed.connect(_request_retreat)
	if move != null and items != null:
		_ranked = true
		move.pressed.connect(_select_move)
		items.item_selected.connect(_select_item)
		_decision_crescent.draw.connect(_draw_decision_crescent)
		for points: Array in CRESCENT_CRACKS:
			var crack := Line2D.new()
			crack.points = PackedVector2Array(points)
			crack.default_color = Color("#1a1822")
			crack.width = 1.5
			crack.hide()
			_decision_cracks.add_child(crack)


func attach(queue: PresentationQueue, cue_audio_enabled: bool = true, status_tick: Callable = Callable()) -> Error:
	if _queue != queue:
		if is_instance_valid(_queue):
			return ERR_ALREADY_IN_USE
		var cue_types := CUE_TYPES + RANKED_CUES if _ranked else CUE_TYPES
		for event_type: String in cue_types:
			if queue.has_presenter(event_type):
				return ERR_ALREADY_EXISTS
		for event_type: String in cue_types:
			var presenter := status_tick if event_type == "status_tick" and status_tick.is_valid() else _present_cue
			queue.register(event_type, presenter)
		queue.event_applied.connect(_apply_cue)
		queue.drained.connect(func() -> void: _cue_priority = 0)
		_queue = queue
	_cue_audio_enabled = cue_audio_enabled
	return OK


func _request_retreat() -> void:
	if not retreat.disabled:
		retreat_requested.emit()


func set_retreat_available(available: bool, hint: String) -> void:
	_retreat_available = available
	retreat.disabled = not available or _input_locked
	retreat.tooltip_text = hint


func set_input_locked(locked: bool) -> void:
	_input_locked = locked
	for btn: Button in skills.get_children():
		btn.disabled = locked or btn.get_meta("unavailable", false)
	for btn: Button in targets.get_children():
		btn.disabled = locked
	retreat.disabled = locked or not _retreat_available
	if _ranked:
		move.disabled = locked or _move_targets.is_empty()
		items.disabled = locked or _item_choices.is_empty()



## Formatted text follows a language switch (#287): the last view is presented again.
func _on_setting(key: String, _value: Variant) -> void:
	if key == "colorblind_icons" and not _last_view.is_empty():
		_sync_status(_last_view["combatants"])


func _notification(what: int) -> void:
	if what == NOTIFICATION_TRANSLATION_CHANGED and is_node_ready() and not _last_view.is_empty() and not _input_locked:
		present(_last_view)


## A unit or content ID as the player reads it.
func _name(id: String) -> String:
	return RankedArena.short_name(id) if _ranked else Localization.display(id)


## The bundled runtime and HUD read the same packaged skill definitions.
func load_local_skill_ranks(content_root: String) -> void:
	_skill_ranks.clear()
	for path: String in ["p3/characters.json", "cantos/canto_01/classes.json"]:
		var file := content_root.path_join(path)
		if not FileAccess.file_exists(file):
			continue
		var catalog: Variant = JSON.parse_string(FileAccess.get_file_as_string(file))
		if not catalog is Dictionary or not catalog.get("classes") is Array:
			continue
		for class_data: Dictionary in catalog["classes"]:
			for skill: Dictionary in class_data.get("skills", []):
				if skill.get("id") is String and skill.get("actor_ranks") is Array and skill.get("target_ranks") is Array:
					_skill_ranks[skill["id"]] = [skill["actor_ranks"], skill["target_ranks"]]


func _rank_strip(ranks: Array) -> String:
	var cells := ""
	for rank in range(1, 5):
		cells += str(rank) if rank in ranks or float(rank) in ranks else "·"
	return cells


func present(view: Dictionary) -> Error:
	if view.get("type") != "combat":
		return ERR_INVALID_DATA
	for field: String in ["turn_order", "intents", "actions", "combatants"]:
		if not view.get(field) is Array:
			return ERR_INVALID_DATA
	_last_view = view

	_clear(intents)
	_clear(skills)
	_clear(targets)
	_selected_skill = ""
	_preview_target = ""
	_choice.clear()
	targets_changed.emit([])
	preview.text = ""
	var order: Array[String] = []
	for actor: String in view["turn_order"]:
		order.append("▶ " + _name(actor) if actor == view.get("active_actor_id") else _name(actor))
	initiative.text = tr("ui.combat.round_order") % [int(view.get("round", 0)), "  →  ".join(order)]
	initiative.tooltip_text = initiative.text

	for intent: Dictionary in view["intents"]:
		var label := Label.new()
		label.set_meta("enemy_id", intent["enemy_id"])
		var kind: String = intent["intent_type"]
		var marker: String = {"attack": "⚔", "debuff": "↓", "other": "·"}.get(kind, "·")
		label.text = "%s %s: %s" % [marker, _name(intent["enemy_id"]), Localization.display(kind)]
		if intent.has("skill_id"):
			label.tooltip_text = Localization.display(str(intent["skill_id"]))
			label.mouse_filter = Control.MOUSE_FILTER_STOP
		if intent.has("target_id"):
			label.text += " → " + _name(str(intent["target_id"]))
		if _ranked:
			label.custom_minimum_size.x = 111
			label.text_overrun_behavior = TextServer.OVERRUN_TRIM_ELLIPSIS
			label.tooltip_text = label.text + (" · " + label.tooltip_text if not label.tooltip_text.is_empty() else "")
		intents.add_child(label)

	_sync_status(view["combatants"])
	for action: Dictionary in view["actions"]:
		var id: String = action["skill_id"]
		var button := _button(_short_skill(id) if _ranked else id, skills)
		button.icon = PlaceholderArt.skill_icon(id)  # null for skills without art: text only
		if _ranked:
			button.add_theme_constant_override("icon_max_width", 16)
			var ranks: Array = _skill_ranks.get(id, [])
			if action.get("actor_ranks") is Array and action.get("target_ranks") is Array:
				ranks = [action["actor_ranks"], action["target_ranks"]]
			if not ranks.is_empty():
				var actor := _rank_strip(ranks[0])
				var target := _rank_strip(ranks[1])
				button.text += "\n%s→%s" % [actor, target]
				button.tooltip_text = tr("ui.combat.skill_rank_tooltip") % [
					", ".join(actor.replace("·", "").split("")), ", ".join(target.replace("·", "").split("")),
				]
				button.accessibility_name = "%s. %s" % [_short_skill(id), button.tooltip_text]
		button.set_meta("skill_id", id)
		button.set_meta("target_ids", action["target_ids"])
		button.set_meta("unavailable", action["target_ids"].is_empty())
		button.pressed.connect(_select_skill.bind(id, action["target_ids"]))
	if _ranked:
		_present_ranked(view)
	set_input_locked(_input_locked)
	return OK


func show_preview(data: Dictionary) -> Error:
	if data.get("skill_id") != _selected_skill or data.get("target_id") != _preview_target:
		return ERR_SKIP
	if data.has("hit_percent"):
		if not (data["hit_percent"] is float or data["hit_percent"] is int):
			return ERR_INVALID_DATA
		preview.text = tr("ui.combat.hit_percent") % int(data["hit_percent"])
		if data.get("crit_percent") is float or data.get("crit_percent") is int:
			preview.text += " · " + tr("ui.combat.crit_percent") % int(data["crit_percent"])
	else:
		preview.text = tr("ui.combat.hit_hidden")
	for target: Button in targets.get_children():
		if target.get_meta("target_id", "") == _preview_target:
			target.tooltip_text = preview.text
			break
	return OK


func select_target(target_id: String) -> Error:
	if _input_locked:
		return ERR_BUSY
	for node: Node in targets.get_children():
		if node.get_meta("target_id", "") == target_id:
			var command := _choice.duplicate()
			command["target_id"] = target_id
			command_requested.emit(command)
			return OK
	return ERR_INVALID_PARAMETER


func _select_skill(skill_id: String, target_ids: Array) -> void:
	_set_targets({"type": "use_skill", "skill_id": skill_id}, target_ids)


func _select_move() -> void:
	_set_targets({"type": "move_rank"}, _move_targets)


func _select_item(index: int) -> void:
	if index <= 0 or index > _item_choices.size():
		return
	var item: Dictionary = _item_choices[index - 1]
	_set_targets({"type": "use_item", "item_id": item["item_id"]}, item["target_ids"])


func _set_targets(command: Dictionary, target_ids: Array) -> void:
	if _input_locked:
		return
	_choice = command
	_selected_skill = command.get("skill_id", "")
	_preview_target = ""
	preview.text = tr({"move_rank": "ui.combat.choose_ally", "use_item": "ui.combat.choose_recipient"}.get(command["type"], "")) if command["type"] in ["move_rank", "use_item"] else ""
	_clear(targets)
	for target_id: String in target_ids:
		var button := _button(_name(target_id), targets)
		button.set_meta("target_id", target_id)
		button.pressed.connect(select_target.bind(target_id))
		if not _selected_skill.is_empty():
			button.mouse_entered.connect(_request_preview.bind(target_id))
			button.focus_entered.connect(_request_preview.bind(target_id))
	targets_changed.emit(target_ids)
	if targets.get_child_count() > 0:
		(targets.get_child(0) as Button).grab_focus()


func _present_ranked(view: Dictionary) -> void:
	_present_decision_readout(view)
	_move_targets = view.get("move_target_ids", [])
	_item_choices = view.get("items", [])
	items.clear()
	items.add_item(tr("ui.combat.items"))
	for item: Dictionary in _item_choices:
		items.add_item("%s  ×%d" % [Localization.display(item["item_id"]), int(item["remaining"])])
		items.set_item_icon(items.item_count - 1, PlaceholderArt.item_icon(item["item_id"]))  # null: text only
	items.select(0)
	var retreat_data: Dictionary = view.get("retreat", {})
	var available: bool = retreat_data.get("available", false)
	var hint := tr("ui.combat.retreat_unavailable")
	if available:
		hint = tr("ui.combat.retreat_chance") % int(retreat_data["chance_percent"]) if retreat_data.has("chance_percent") else tr("ui.combat.retreat_leave")
	set_retreat_available(available, hint)


func _present_decision_readout(view: Dictionary) -> void:
	_decision_readout.hide()
	_decision_portrait.texture = null
	for fighter: Dictionary in view["combatants"]:
		if fighter["id"] != view.get("active_actor_id") or fighter["side"] != "party" or fighter["dead"]:
			continue
		var stress := int(fighter["stress"])
		_decision_stress_tier = StressPresentation.tier_index(stress)
		var expression := 0
		if fighter["last_breath"]:
			expression = 3
		elif _decision_stress_tier >= 3 or fighter.get("affliction") in StressPresentation.AFFLICTIONS:
			expression = 2
		elif _decision_stress_tier > 0:
			expression = 1
		var portrait_id := str(fighter.get("portrait_id", RankedArena.character_id(fighter["id"])))
		_decision_portrait.texture = CharacterArt.decision_portrait(portrait_id, expression)
		_decision_portrait.visible = _decision_portrait.texture != null
		var name_text := str(fighter.get("display_name", _name(fighter["id"])))
		_decision_actor.text = name_text
		_decision_actor.tooltip_text = name_text
		var readout := "%s · %s %d" % [name_text, tr(StressPresentation.TIERS[_decision_stress_tier]), stress]
		_decision_portrait.tooltip_text = readout
		_decision_crescent.tooltip_text = readout
		_decision_stress_value.tooltip_text = readout
		_decision_stress_value.text = str(stress)
		_decision_stress_value.accessibility_name = readout
		for index in _decision_cracks.get_child_count():
			(_decision_cracks.get_child(index) as Line2D).visible = index < _decision_stress_tier
		_decision_readout.show()
		_decision_crescent.queue_redraw()
		return


func _draw_decision_crescent() -> void:
	_decision_crescent.draw_colored_polygon(PackedVector2Array(CRESCENT), CRESCENT_TINTS[_decision_stress_tier])


func _short_skill(id: String) -> String:
	return Localization.display(id)


func _request_preview(target_id: String) -> void:
	if target_id == _preview_target:
		return
	_preview_target = target_id
	preview.text = ""
	preview_requested.emit({"type": "preview", "skill_id": _selected_skill, "target_id": target_id})


func _sync_status(combatants: Array) -> void:
	_clear(party_status)
	_clear(enemy_status)
	var colorblind: bool = GameSettings.value("colorblind_icons")
	var icons := STATUS_ICONS_CB if colorblind else STATUS_ICONS
	var colors := STATUS_COLOR_CB if colorblind else STATUS_COLOR
	for fighter: Dictionary in combatants:
		var row := party_status if fighter["side"] == "party" else enemy_status
		var unit_id: String = fighter["id"]
		if fighter["last_breath"] and not fighter["dead"]:
			_badge(row, unit_id, tr("ui.combat.last_breath"), Color(1.0, 0.61, 0.61), tr("ui.combat.last_breath_tip"))
		for status: Dictionary in fighter["statuses"]:
			var id: String = status["status_id"]
			var detail := tr("ui.combat.turns_left") % int(status["remaining"])
			if status.has("stacks"):
				detail += " · " + tr("ui.combat.stacks") % int(status["stacks"])
			var icon: AtlasTexture
			var frame := STATUS_ICON_ORDER.find(id)
			if frame >= 0:
				icon = AtlasTexture.new()
				icon.atlas = icons
				icon.region = Rect2(frame * STATUS_ICON_SIZE, 0, STATUS_ICON_SIZE, STATUS_ICON_SIZE)
				icon.filter_clip = true
			var title := _status_name(id)
			if STATUS_GLYPHS.has(id):
				title = str(STATUS_GLYPHS[id]) + " " + title
			_badge(row, unit_id, title, colors.get(id, Color.WHITE), detail, icon)


func _badge(row: HFlowContainer, unit_id: String, title: String, tint: Color, detail: String, icon: Texture2D = null) -> void:
	var badge := HBoxContainer.new()
	badge.tooltip_text = detail
	badge.mouse_filter = Control.MOUSE_FILTER_STOP
	if icon != null:
		var glyph := TextureRect.new()
		glyph.name = "Icon"
		glyph.texture = icon
		glyph.texture_filter = CanvasItem.TEXTURE_FILTER_NEAREST
		glyph.stretch_mode = TextureRect.STRETCH_KEEP_CENTERED
		glyph.mouse_filter = Control.MOUSE_FILTER_IGNORE
		badge.add_child(glyph)
	var label := Label.new()
	label.name = "Text"
	label.text = "%s · %s" % [_name(unit_id), title]
	label.add_theme_color_override("font_color", tint)
	badge.add_child(label)
	row.add_child(badge)


func _status_name(id: String) -> String:
	return tr(STATUS_TEXT[id]) if STATUS_TEXT.has(id) else Localization.display(id)


func _present_cue(event: Dictionary) -> Tween:
	if event["type"] == "intent_changed":
		_cue(tr("ui.cue.target_changed") % [_name(event["enemy_id"]), _name(event["target_id"])], 2)
		var timeline := create_tween()
		timeline.tween_interval(0.18)
		return timeline
	if not _cue_audio_enabled or event["type"] != "last_breath":
		return null
	if _last_breath_audio.stream == null:
		_last_breath_audio.stream = _make_last_breath_audio()
	_last_breath_audio.play()
	return null


func _apply_cue(event: Dictionary) -> void:
	match event["type"]:
		"battle_started":
			_cue(tr("ui.cue.encounter") % Localization.display(event["encounter_id"]))
		"round_started":
			_cue(tr("ui.cue.round_begins") % int(event["round"]))
		"turn_started":
			_cue(tr("ui.cue.turn") % _name(event["actor_id"]))
		"turn_skipped":
			_cue(tr("ui.cue.passes") % _name(event["actor_id"]), 1)
		"action_resolved":
			_cue("%s · %s" % [Localization.display(event["skill_id"]), Localization.display(str(event["result"]))], 1)
		"hp_changed":
			_cue(tr("ui.cue.hp") % [_name(event["unit_id"]), int(event["hp"])])
		"last_breath":
			_cue(tr("ui.cue.last_breath") % _name(event["unit_id"]), 3)
		"unit_died":
			_cue(tr("ui.cue.fallen") % _name(event["unit_id"]), 4)
		"status_applied":
			_cue(tr("ui.cue.status_gained") % [_name(event["unit_id"]), _status_name(event["status"]["status_id"])], 2)
		"status_tick":
			_cue(tr("ui.cue.status_tick") % [_name(event["unit_id"]), _status_name(event["status_id"])], 2)
		"status_expired":
			_cue(tr("ui.cue.status_expired") % [_status_name(event["status_id"]), _name(event["unit_id"])], 2)
		"rank_changed":
			_cue(tr("ui.cue.rank_changed") % [_name(event["unit_id"]), int(event["to_rank"])], 1)
		"last_breath_ended":
			_cue(tr("ui.cue.last_breath_ended") % _name(event["unit_id"]), 3)
		"retreat_resolved":
			_cue(tr("ui.cue.retreat_succeeded") if event["result"] == "escaped" else tr("ui.cue.retreat_failed"), 3)
		"item_used":
			_cue(tr("ui.cue.item_used") % [_name(event["actor_id"]), Localization.display(event["item_id"])], 2)
		"intent_changed":
			for label: Label in intents.get_children():
				if label.get_meta("enemy_id", "") == event["enemy_id"]:
					label.text = "%s → %s" % [_name(event["enemy_id"]), _name(event["target_id"])]
					label.tooltip_text = "%s · %s" % [label.text, Localization.display(event["skill_id"])]
					break  # #240: the first label is this round's intent; a second one is next round's plan
			if _cue_priority == 2:
				_cue_priority = 0
		"round_ended":
			_cue(tr("ui.cue.round_ends") % int(event["round"]))
		"battle_ended":
			_cue(Localization.display(str(event["outcome"])), 5)


func _cue(message: String, priority: int = 0) -> void:
	if priority < _cue_priority:
		return
	_cue_priority = priority
	cue.text = message
	cue.modulate = Color(1.0, 0.68, 0.68) if priority in [3, 4] else Color.WHITE


func _make_last_breath_audio() -> AudioStreamWAV:
	var stream := AudioStreamWAV.new()
	stream.format = AudioStreamWAV.FORMAT_16_BITS
	stream.mix_rate = 22050
	var sample_count := int(stream.mix_rate * 0.26)
	var samples := PackedByteArray()
	samples.resize(sample_count * 2)
	for i in sample_count:
		var progress := float(i) / sample_count
		var envelope := minf(progress * 26.0, 1.0) * (1.0 - progress)
		var phase := TAU * (190.0 * progress - 42.0 * progress * progress) * 0.26
		samples.encode_s16(i * 2, int(sin(phase) * envelope * 8500.0))
	stream.data = samples
	return stream


func _button(text_value: String, parent: Control) -> Button:
	var button := Button.new()
	button.text = text_value
	if _ranked:
		button.add_theme_font_size_override("font_size", _ranked_button_font_size())
	button.focus_mode = Control.FOCUS_ALL
	parent.add_child(button)
	return button


func _ranked_button_font_size() -> int:
	return 15 if GameSettings.value("text_size") == "large" else 11


func _on_ranked_text_size(key: String, _value: Variant) -> void:
	if key != "text_size" or not _ranked:
		return
	var font_size := _ranked_button_font_size()
	for row: Container in [skills, targets]:
		for button: Button in row.get_children():
			button.add_theme_font_size_override("font_size", font_size)


func _clear(parent: Control) -> void:
	for child in parent.get_children():
		parent.remove_child(child)
		child.queue_free()
