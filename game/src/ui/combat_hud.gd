class_name CombatHud
extends PanelContainer

signal preview_requested(query: Dictionary)
signal command_requested(command: Dictionary)
signal retreat_requested

# The queue handles action_resolved and unit_died through CombatFeedback.
const CUE_TYPES := [
	"battle_started", "round_started", "turn_started", "turn_skipped", "hp_changed",
	"last_breath", "status_applied", "status_tick", "status_expired", "round_ended", "battle_ended",
]
const STATUS_TEXT := {
	"bleed": "Bleed", "blight": "Blight", "stun": "Stun", "mark": "Mark",
	"weaken": "Weaken", "blind": "Blind", "guard": "Guard", "taunt": "Taunt",
}
const STATUS_COLOR := {
	"bleed": Color(1.0, 0.66, 0.66), "blight": Color(0.70, 0.87, 0.57),
	"stun": Color(1.0, 0.88, 0.53), "mark": Color(1.0, 0.76, 0.56),
	"weaken": Color(0.88, 0.70, 0.96), "blind": Color(0.81, 0.76, 0.93),
	"guard": Color(0.64, 0.85, 0.99), "taunt": Color(0.97, 0.76, 0.81),
}

@onready var initiative: Label = %Initiative
@onready var intents: VBoxContainer = %Intents
@onready var skills: HBoxContainer = %Skills
@onready var targets: HBoxContainer = %Targets
@onready var preview: Label = %Preview
@onready var shake: CheckButton = %Shake
@onready var flicker: CheckButton = %Flicker
@onready var retreat: Button = %Retreat
@onready var cue: Label = %Cue
@onready var party_status: HFlowContainer = %PartyStatus
@onready var enemy_status: HFlowContainer = %EnemyStatus
@onready var _last_breath_audio: AudioStreamPlayer = %LastBreathAudio

var _selected_skill := ""
var _preview_target := ""
var _queue: PresentationQueue
var _cue_audio_enabled := true
var _cue_priority := 0


func _ready() -> void:
	retreat.pressed.connect(_request_retreat)


func attach(queue: PresentationQueue, cue_audio_enabled: bool = true) -> Error:
	if _queue != queue:
		if is_instance_valid(_queue):
			return ERR_ALREADY_IN_USE
		for event_type: String in CUE_TYPES:
			if queue.has_presenter(event_type):
				return ERR_ALREADY_EXISTS
		for event_type: String in CUE_TYPES:
			queue.register(event_type, _present_cue)
		queue.event_applied.connect(_apply_cue)
		queue.drained.connect(func() -> void: _cue_priority = 0)
		_queue = queue
	_cue_audio_enabled = cue_audio_enabled
	return OK


func _request_retreat() -> void:
	if not retreat.disabled:
		retreat_requested.emit()


func set_retreat_available(available: bool, hint: String) -> void:
	retreat.disabled = not available
	retreat.tooltip_text = hint



func present(view: Dictionary) -> Error:
	if view.get("type") != "combat":
		return ERR_INVALID_DATA
	for field: String in ["turn_order", "intents", "actions", "combatants"]:
		if not view.get(field) is Array:
			return ERR_INVALID_DATA

	_clear(intents)
	_clear(skills)
	_clear(targets)
	_selected_skill = ""
	_preview_target = ""
	preview.text = ""
	var order: Array[String] = []
	for actor: String in view["turn_order"]:
		order.append("▶ " + actor if actor == view.get("active_actor_id") else actor)
	initiative.text = "Round %d   ·   %s" % [int(view.get("round", 0)), "  →  ".join(order)]

	for intent: Dictionary in view["intents"]:
		var label := Label.new()
		var kind: String = intent["intent_type"]
		var marker: String = {"attack": "⚔", "debuff": "↓", "other": "·"}.get(kind, "·")
		label.text = "%s %s: %s" % [marker, intent["enemy_id"], kind.capitalize()]
		if intent.has("skill_id"):
			label.tooltip_text = str(intent["skill_id"])
			label.mouse_filter = Control.MOUSE_FILTER_STOP
		if intent.has("target_id"):
			label.text += " → " + str(intent["target_id"])
		intents.add_child(label)

	_sync_status(view["combatants"])
	for action: Dictionary in view["actions"]:
		var button := _button(str(action["skill_id"]), skills)
		button.disabled = action["target_ids"].is_empty()
		button.pressed.connect(_select_skill.bind(action["skill_id"], action["target_ids"]))
	return OK


func show_preview(data: Dictionary) -> Error:
	if data.get("skill_id") != _selected_skill or data.get("target_id") != _preview_target:
		return ERR_SKIP
	if data.has("hit_percent"):
		if not (data["hit_percent"] is float or data["hit_percent"] is int):
			return ERR_INVALID_DATA
		preview.text = "Hit %d%%" % int(data["hit_percent"])
	else:
		preview.text = "Hit chance hidden"
	for target: Button in targets.get_children():
		if target.get_meta("target_id", "") == _preview_target:
			target.tooltip_text = preview.text
			break
	return OK


func select_target(target_id: String) -> Error:
	for node: Node in targets.get_children():
		if node.get_meta("target_id", "") == target_id:
			command_requested.emit({"type": "use_skill", "skill_id": _selected_skill, "target_id": target_id})
			return OK
	return ERR_INVALID_PARAMETER


func _select_skill(skill_id: String, target_ids: Array) -> void:
	_selected_skill = skill_id
	_preview_target = ""
	preview.text = ""
	_clear(targets)
	for target_id: String in target_ids:
		var button := _button(target_id, targets)
		button.set_meta("target_id", target_id)
		button.pressed.connect(select_target.bind(target_id))
		button.mouse_entered.connect(_request_preview.bind(target_id))
		button.focus_entered.connect(_request_preview.bind(target_id))
	if targets.get_child_count() > 0:
		(targets.get_child(0) as Button).grab_focus()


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
			_badge(row, unit_id, "Last Breath", Color(1.0, 0.61, 0.61), "At 0 HP. Further damage can kill.")
		for status: Dictionary in fighter["statuses"]:
			var id: String = status["status_id"]
			var detail := "%d turns left" % int(status["remaining"])
			if status.has("stacks"):
				detail += " · %d stacks" % int(status["stacks"])
			_badge(row, unit_id, _status_name(id), STATUS_COLOR.get(id, Color.WHITE), detail)


func _badge(row: HFlowContainer, unit_id: String, title: String, tint: Color, detail: String) -> void:
	var label := Label.new()
	label.text = "%s · %s" % [unit_id, title]
	label.tooltip_text = detail
	label.mouse_filter = Control.MOUSE_FILTER_STOP
	label.add_theme_color_override("font_color", tint)
	row.add_child(label)


func _status_name(id: String) -> String:
	return STATUS_TEXT.get(id, id.replace("_", " ").capitalize())


func _present_cue(event: Dictionary) -> Tween:
	if not _cue_audio_enabled or event["type"] != "last_breath":
		return null
	if _last_breath_audio.stream == null:
		_last_breath_audio.stream = _make_last_breath_audio()
	_last_breath_audio.play()
	return null


func _apply_cue(event: Dictionary) -> void:
	match event["type"]:
		"battle_started":
			_cue("Encounter: %s" % event["encounter_id"])
		"round_started":
			_cue("Round %d begins" % int(event["round"]))
		"turn_started":
			_cue("%s's turn" % event["actor_id"])
		"turn_skipped":
			_cue("%s passes the turn" % event["actor_id"], 1)
		"action_resolved":
			_cue("%s · %s" % [event["skill_id"], str(event["result"]).capitalize()], 1)
		"hp_changed":
			_cue("%s · %d HP" % [event["unit_id"], int(event["hp"])])
		"last_breath":
			_cue("%s is at Last Breath" % event["unit_id"], 3)
		"unit_died":
			_cue("%s has fallen" % event["unit_id"], 4)
		"status_applied":
			_cue("%s gains %s" % [event["unit_id"], _status_name(event["status"]["status_id"])], 2)
		"status_tick":
			_cue("%s suffers %s" % [event["unit_id"], _status_name(event["status_id"])], 2)
		"status_expired":
			_cue("%s ends on %s" % [_status_name(event["status_id"]), event["unit_id"]], 2)
		"round_ended":
			_cue("Round %d ends" % int(event["round"]))
		"battle_ended":
			_cue(str(event["outcome"]).capitalize(), 5)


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
	button.focus_mode = Control.FOCUS_ALL
	parent.add_child(button)
	return button


func _clear(parent: Control) -> void:
	for child in parent.get_children():
		parent.remove_child(child)
		child.queue_free()
