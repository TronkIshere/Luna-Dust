class_name CombatHud
extends PanelContainer

signal preview_requested(query: Dictionary)
signal command_requested(command: Dictionary)

@onready var initiative: Label = %Initiative
@onready var intents: VBoxContainer = %Intents
@onready var skills: HBoxContainer = %Skills
@onready var targets: HBoxContainer = %Targets
@onready var preview: Label = %Preview

var _selected_skill := ""
var _preview_target := ""


func present(view: Dictionary) -> Error:
	if view.get("type") != "combat":
		return ERR_INVALID_DATA
	if not view.get("turn_order") is Array or not view.get("intents") is Array or not view.get("actions") is Array:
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
		if intent.has("target_id"):
			label.text += " → " + str(intent["target_id"])
		intents.add_child(label)

	for action: Dictionary in view["actions"]:
		var button := _button(str(action["skill_id"]), skills)
		button.disabled = action["target_ids"].is_empty()
		button.pressed.connect(_select_skill.bind(action["skill_id"], action["target_ids"]))
	return OK


func show_preview(data: Dictionary) -> Error:
	if data.get("skill_id") != _selected_skill or data.get("target_id") != _preview_target:
		return ERR_SKIP
	if data.has("hit_percent"):
		preview.text = "Hit %d%%" % int(data["hit_percent"])
	else:
		preview.text = "Hit chance hidden"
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
