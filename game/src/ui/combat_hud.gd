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
}
## Colour-blind hues (Settings › Accessibility): the status names still carry the meaning (spec §4.4 item 9).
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


func _ready() -> void:
	GameSettings.bus.changed.connect(_on_setting)
	retreat.pressed.connect(_request_retreat)
	if move != null and items != null:
		_ranked = true
		move.pressed.connect(_select_move)
		items.item_selected.connect(_select_item)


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
## A settings change re-presents the last view (a method, so the link ends when the HUD is freed).
func _on_setting(key: String, _value: Variant) -> void:
	if key == "colorblind_icons" and not _last_view.is_empty() and not _input_locked:
		present(_last_view)


func _notification(what: int) -> void:
	if what == NOTIFICATION_TRANSLATION_CHANGED and is_node_ready() and not _last_view.is_empty() and not _input_locked:
		present(_last_view)


## A unit or content ID as the player reads it.
func _name(id: String) -> String:
	return RankedArena.short_name(id) if _ranked else Localization.display(id)


func present(view: Dictionary) -> Error:
	if view.get("type") != "combat":
		return ERR_INVALID_DATA
	_last_view = view
	for field: String in ["turn_order", "intents", "actions", "combatants"]:
		if not view.get(field) is Array:
			return ERR_INVALID_DATA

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
		button.add_theme_constant_override("icon_max_width", 16)
		if _ranked:
			button.size_flags_horizontal = Control.SIZE_EXPAND_FILL
			button.tooltip_text = button.text
		button.set_meta("skill_id", id)
		button.set_meta("target_ids", action["target_ids"])
		button.set_meta("unavailable", action["target_ids"].is_empty())
		button.pressed.connect(_select_skill.bind(id, action["target_ids"]))
	if _ranked:
		_fit_skill_row()
		_present_ranked(view)
	set_input_locked(_input_locked)
	return OK


func _fit_skill_row() -> void:
	var row_width := get_theme_stylebox("panel").get_minimum_size().x
	row_width += maxi(skills.get_child_count() - 1, 0) * skills.get_theme_constant("separation")
	for button: Button in skills.get_children():
		row_width += button.get_combined_minimum_size().x
	if row_width <= size.x:
		return
	for button: Button in skills.get_children():
		button.clip_text = true
		button.text_overrun_behavior = TextServer.OVERRUN_TRIM_ELLIPSIS


func show_preview(data: Dictionary) -> Error:
	if data.get("skill_id") != _selected_skill or data.get("target_id") != _preview_target:
		return ERR_SKIP
	if data.has("hit_percent"):
		if not (data["hit_percent"] is float or data["hit_percent"] is int):
			return ERR_INVALID_DATA
		preview.text = tr("ui.combat.hit_percent") % int(data["hit_percent"])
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
	_move_targets = view.get("move_target_ids", [])
	_item_choices = view.get("items", [])
	items.clear()
	items.add_item(tr("ui.combat.items"))
	for item: Dictionary in _item_choices:
		items.add_item("%s  ×%d" % [Localization.display(item["item_id"]), int(item["remaining"])])
		var index := items.item_count - 1
		items.set_item_icon(index, PlaceholderArt.item_icon(item["item_id"]))
		items.get_popup().set_item_icon_max_width(index, 16)
	items.select(0)
	var retreat_data: Dictionary = view.get("retreat", {})
	var available: bool = retreat_data.get("available", false)
	var hint := tr("ui.combat.retreat_unavailable")
	if available:
		hint = tr("ui.combat.retreat_chance") % int(retreat_data["chance_percent"]) if retreat_data.has("chance_percent") else tr("ui.combat.retreat_leave")
	set_retreat_available(available, hint)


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
	for fighter: Dictionary in combatants:
		var row := party_status if fighter["side"] == "party" else enemy_status
		var unit_id: String = fighter["id"]
		if fighter["last_breath"] and not fighter["dead"]:
			_badge(row, unit_id, tr("ui.combat.last_breath"), Color(1.0, 0.61, 0.61), tr("ui.combat.last_breath_tip"), "last_breath")
		for status: Dictionary in fighter["statuses"]:
			var id: String = status["status_id"]
			var detail := tr("ui.combat.turns_left") % int(status["remaining"])
			if status.has("stacks"):
				detail += " · " + tr("ui.combat.stacks") % int(status["stacks"])
			_badge(row, unit_id, _status_name(id), (STATUS_COLOR_CB if GameSettings.value("colorblind_icons") else STATUS_COLOR).get(id, Color.WHITE), detail, id)


func _badge(row: HFlowContainer, unit_id: String, title: String, tint: Color, detail: String, id: String) -> void:
	var label := Label.new()
	label.text = "%s · %s" % [_name(unit_id), title]
	label.tooltip_text = detail
	label.mouse_filter = Control.MOUSE_FILTER_STOP
	label.add_theme_color_override("font_color", tint)
	row.add_child(label)
	var art := UiArt.texture("status_cb", id) if GameSettings.value("colorblind_icons") else null
	if art == null:
		art = UiArt.texture("status", id)
	if art != null:
		var icon := TextureRect.new()
		icon.texture = art
		icon.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
		icon.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_CENTERED
		icon.size = Vector2(12, 12)
		icon.mouse_filter = Control.MOUSE_FILTER_IGNORE
		label.add_child(icon)
		var inset := StyleBoxEmpty.new()
		inset.content_margin_left = 14.0
		label.add_theme_stylebox_override("normal", inset)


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
		button.add_theme_font_size_override("font_size", 11)
	button.focus_mode = Control.FOCUS_ALL
	parent.add_child(button)
	return button


func _clear(parent: Control) -> void:
	for child in parent.get_children():
		parent.remove_child(child)
		child.queue_free()
