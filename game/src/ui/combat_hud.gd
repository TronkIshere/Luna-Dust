class_name CombatHud
extends PanelContainer

signal preview_requested(query: Dictionary)
signal command_requested(command: Dictionary)
signal retreat_requested
signal targets_changed(ids: Array)
signal target_focused(id: String)

const COMBAT_STYLE := preload("res://src/ui/combat_hud_style.gd")
const ACTION_DETAILS := preload("res://src/ui/combat_action_details.gd")
const JOURNAL := preload("res://src/ui/combat_journal.gd")
const HOVER_GAP_MS := 140
static var _turn_portraits: Dictionary[Texture2D, Texture2D] = {}

# The queue handles action_resolved and unit_died through CombatFeedback.
const CUE_TYPES := [
	"battle_started", "round_started", "turn_started", "turn_skipped", "hp_changed",
	"last_breath", "status_applied", "status_tick", "status_expired", "round_ended", "battle_ended",
]
const RANKED_CUES := ["rank_changed", "last_breath_ended", "retreat_resolved", "item_used", "intent_changed"]
const STATUS_TEXT := {
	"regen": "ui.status.regen", "dull": "ui.status.dull", "anchored": "ui.status.anchored",
	"shim": "ui.status.shim", "honed": "ui.status.honed",
	"bleed": "ui.status.bleed", "blight": "ui.status.blight", "stun": "ui.status.stun", "mark": "ui.status.mark",
	"weaken": "ui.status.weaken", "blind": "ui.status.blind", "guard": "ui.status.guard", "taunt": "ui.status.taunt",
	"empower": "ui.status.empower", "ward": "ui.status.ward",
}
## The #298 status sheets use this frame order in both palettes.
const STATUS_GLYPHS := {"empower": "↑", "ward": "□"}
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
@onready var skills: Container = %Skills
@onready var targets: Container = %Targets
@onready var preview: Label = %Preview
@onready var retreat: Button = %Retreat
@onready var cue: Label = %Cue
@onready var party_status: HFlowContainer = get_node_or_null("%PartyStatus")
@onready var enemy_status: HFlowContainer = get_node_or_null("%EnemyStatus")
@onready var turn_order: HBoxContainer = get_node_or_null("%Order")
@onready var active_unit: Label = get_node_or_null("%ActiveUnit")
@onready var inspect_turn: Label = get_node_or_null("%InspectTurn")
@onready var inspect_health: Label = get_node_or_null("%InspectHealth")
@onready var aim_name: Label = get_node_or_null("%AimName")
@onready var turn_detail: PanelContainer = get_node_or_null("%TurnDetail")
@onready var detail_text: Label = get_node_or_null("%DetailText")
@onready var journal_panel: PanelContainer = get_node_or_null("%Journal")
@onready var journal_button: Button = get_node_or_null("%JournalButton")
@onready var journal_text: RichTextLabel = get_node_or_null("%JournalText")
@onready var _last_breath_audio: AudioStreamPlayer = %LastBreathAudio
@onready var move: Button = get_node_or_null("%Move")
@onready var items: OptionButton = get_node_or_null("%Items")
@onready var _decision_readout: HBoxContainer = get_node_or_null("%DecisionReadout")
@onready var _decision_portrait: TextureRect = get_node_or_null("%DecisionPortrait")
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
var _journal := JOURNAL.new()
var _retreat_dialog: ConfirmPanel
var _action_details := ""
var _boss_status: Label
var _boss_interaction: Button
var _journal_pending := false
var _turn_glint: Tween
var _turn_chip: Button
var _last_hover_ms := -HOVER_GAP_MS
var _decision_stress_tier := 0
var _skill_ranks: Dictionary = {}


func _ready() -> void:
	GameSettings.bus.changed.connect(_on_setting)
	GameSettings.bus.changed.connect(_on_ranked_text_size)
	retreat.pressed.connect(_request_retreat)
	if move != null and items != null:
		_ranked = true
		position.y = COMBAT_STYLE.FOOTER_TOP
		move.pressed.connect(_select_move)
		items.item_selected.connect(_select_item)
		COMBAT_STYLE.style_button(move)
		COMBAT_STYLE.style_button(items)
		COMBAT_STYLE.style_button(retreat, COMBAT_STYLE.ENEMY.darkened(0.35))
		COMBAT_STYLE.style_button(journal_button)
		journal_button.pressed.connect(func() -> void: _toggle_journal(not journal_panel.visible))
		visibility_changed.connect(_close_hidden_overlays)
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
	if retreat.disabled or is_instance_valid(_retreat_dialog):
		return
	if not _ranked:
		retreat_requested.emit()
		return
	_retreat_dialog = ConfirmPanel.make($Overlay, "ui.combat.retreat", retreat.tooltip_text,
		"ui.combat.retreat", "ui.combat.cancel")
	_retreat_dialog.z_index = 20
	_retreat_dialog.yes.focus_next = _retreat_dialog.yes.get_path_to(_retreat_dialog.no)
	_retreat_dialog.no.focus_next = _retreat_dialog.no.get_path_to(_retreat_dialog.yes)
	_retreat_dialog.yes.focus_previous = _retreat_dialog.yes.focus_next
	_retreat_dialog.no.focus_previous = _retreat_dialog.no.focus_next
	for button: Button in [_retreat_dialog.yes, _retreat_dialog.no]:
		button.focus_neighbor_left = button.focus_next
		button.focus_neighbor_right = button.focus_next
		button.focus_neighbor_top = button.focus_next
		button.focus_neighbor_bottom = button.focus_next
		button.custom_minimum_size = Vector2(88, 24)
		COMBAT_STYLE.style_button(button, COMBAT_STYLE.ENEMY.darkened(0.35) if button == _retreat_dialog.yes else COMBAT_STYLE.EDGE)
	_retreat_dialog.confirmed.connect(func() -> void:
		_retreat_dialog = null
		if not retreat.disabled and is_visible_in_tree():
			_ui_cue("u02-confirm.wav")
			retreat_requested.emit())
	_retreat_dialog.cancelled.connect(func() -> void:
		_retreat_dialog = null
		_ui_cue("u03-cancel.wav")
		retreat.grab_focus())


func _close_retreat() -> void:
	if is_instance_valid(_retreat_dialog):
		_retreat_dialog.queue_free()
		_retreat_dialog = null


func _close_hidden_overlays() -> void:
	if not is_visible_in_tree():
		_close_retreat()
		_toggle_journal(false)


func set_retreat_available(available: bool, hint: String) -> void:
	_retreat_available = available
	retreat.disabled = not available or _input_locked
	retreat.tooltip_text = hint


func set_input_locked(locked: bool) -> void:
	_input_locked = locked
	if is_instance_valid(_boss_interaction):
		_boss_interaction.disabled = locked
	if _ranked and locked:
		turn_detail.hide()
		_close_retreat()
	for btn: Button in skills.get_children():
		var unavailable: bool = btn.get_meta("unavailable", false)
		btn.disabled = locked or (unavailable and not _ranked)
		if _ranked:
			(btn.get_node("Caption") as Label).modulate = Color("#a7b0a5") if locked or unavailable else Color.WHITE
	for btn: Button in targets.get_children():
		btn.disabled = locked
	retreat.disabled = locked or not _retreat_available
	if _ranked:
		move.disabled = locked or _move_targets.is_empty()
		items.disabled = locked or _item_choices.is_empty()



## Formatted text follows a language switch (#287): the last view is presented again.
func _on_setting(key: String, _value: Variant) -> void:
	if key == "colorblind_icons" and not _last_view.is_empty():
		if _ranked and not _input_locked:
			present(_last_view)
		elif not _ranked:
			_sync_status(_last_view["combatants"])
	elif key in ["reduced_combat_motion", "fast_combat", "flicker_reduction"]:
		if not COMBAT_STYLE.motion_enabled() or GameSettings.value("flicker_reduction"):
			_clear_turn_glint()


func _notification(what: int) -> void:
	if what == NOTIFICATION_TRANSLATION_CHANGED and is_node_ready() and not _last_view.is_empty() and not _input_locked:
		present(_last_view)


## A unit or content ID as the player reads it.
func _name(id: String) -> String:
	return RankedArena.short_name(id) if _ranked else Localization.display(id)


## The bundled runtime and HUD read the same packaged skill definitions.
func load_local_skill_ranks(content_root: String) -> void:
	_skill_ranks.clear()
	for path: String in ["core/characters.json", "cantos/canto_01/classes.json"]:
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
	return "".join(PackedStringArray(ranks.map(func(rank: Variant) -> String: return str(int(rank)))))


func _present_boss(view: Dictionary) -> void:
	if not is_instance_valid(_boss_status):
		_boss_status = Label.new()
		_boss_status.position = Vector2(13, 47)
		_boss_status.size = Vector2(609, 17)
		_boss_status.add_theme_font_size_override("font_size", 10)
		_boss_status.add_theme_color_override("font_color", Color("#d1bc92"))
		_boss_status.mouse_filter = Control.MOUSE_FILTER_IGNORE
		$Overlay.add_child(_boss_status)
	if is_instance_valid(_boss_interaction):
		_boss_interaction.hide()
		_boss_interaction.queue_free()
	var notes := PackedStringArray()
	for boss: Dictionary in view.get("bosses", []):
		if str(boss.get("boss_id")).contains("matriarch"):
			notes.append(tr("ui.combat.boss.tide") % int(boss.get("tide", 0)))
		if boss.get("shutter", false):
			notes.append(tr("ui.combat.boss.shutter"))
		if boss.get("burned", false):
			notes.append(tr("ui.combat.boss.burned"))
		if int(boss.get("calm", 0)) > 0:
			notes.append(tr("ui.combat.boss.calm") % int(boss["calm"]))
		if int(boss.get("vulnerable", 0)) > 0:
			notes.append(tr("ui.combat.boss.open") % int(boss["vulnerable"]))
		if boss.has("skill_id"):
			notes.append(Localization.display(boss["skill_id"]))
			if not boss.get("ranks", []).is_empty():
				notes.append(tr("ui.combat.boss.rank") % " / ".join(boss["ranks"].map(func(rank: Variant) -> String: return str(int(rank)))))
			for id: String in boss.get("targets", []):
				notes.append(_name(id))
			if int(boss.get("threshold", 0)) > 0:
				notes.append(tr("ui.combat.boss.counter") % [int(boss["damage"]), int(boss["threshold"])])
		if boss.has("mark_skill"):
			notes.append("%s → %s" % [Localization.display(boss["mark_skill"]), _name(boss["mark_target"])])
	_boss_status.text = "  ·  ".join(notes)
	_boss_status.visible = not notes.is_empty()


func present(view: Dictionary) -> Error:
	if view.get("type") != "combat":
		return ERR_INVALID_DATA
	for field: String in ["turn_order", "intents", "actions", "combatants"]:
		if not view.get(field) is Array:
			return ERR_INVALID_DATA
	_last_view = view
	if _ranked:
		_present_boss(view)

	_clear(intents)
	_clear(skills)
	_clear(targets)
	_selected_skill = ""
	_preview_target = ""
	_choice.clear()
	targets_changed.emit([])
	target_focused.emit("")
	_set_preview_text("")
	if _ranked:
		aim_name.text = ""
		_action_details = ""
		turn_detail.hide()
		_close_retreat()
		if journal_panel.visible:
			_journal.show_in(journal_text)
	var order: Array[String] = []
	for actor: String in view["turn_order"]:
		order.append("▶ " + _name(actor) if actor == view.get("active_actor_id") else _name(actor))
	initiative.text = tr("ui.combat.round_order") % [int(view.get("round", 0)), "  →  ".join(order)]
	initiative.tooltip_text = initiative.text
	if _ranked:
		_present_turn_order(view)

	for intent: Dictionary in view["intents"]:
		var label := Label.new()
		label.set_meta("enemy_id", intent["enemy_id"])
		var kind: String = intent["intent_type"]
		var marker: String = {"attack": "⚔ ", "debuff": "↓ "}.get(kind, "")
		label.text = "%s%s: %s" % [marker, _name(intent["enemy_id"]), Localization.display(kind)]
		if intent.has("skill_id"):
			label.tooltip_text = Localization.display(str(intent["skill_id"]))
			label.mouse_filter = Control.MOUSE_FILTER_STOP
		if intent.has("target_id"):
			label.text += " → " + _name(str(intent["target_id"]))
		if _ranked:
			label.custom_minimum_size.x = 111
			label.text_overrun_behavior = TextServer.OVERRUN_TRIM_ELLIPSIS
			label.tooltip_text = label.text + ("\n" + label.tooltip_text if not label.tooltip_text.is_empty() else "")
		intents.add_child(label)

	if not _ranked:
		_sync_status(view["combatants"])
	for action: Dictionary in view["actions"]:
		var id: String = action["skill_id"]
		if _ranked and id in ["canto1:close_shutter", "canto1:open_sluice", "canto1:burn_root_bed"]:
			if action["target_ids"].is_empty():
				continue
			var control := Button.new()
			control.text = Localization.display(id)
			control.custom_minimum_size.y = 18.0
			control.theme = theme
			COMBAT_STYLE.style_button(control)
			get_node("%Actions").add_child(control)
			get_node("%Actions").move_child(control, 0)
			_boss_interaction = control
			var target: String = action["target_ids"][0]
			control.pressed.connect(func() -> void:
				if not _input_locked:
					command_requested.emit({"type": "use_skill", "skill_id": id, "target_id": target}))
			continue
		var icon := PlaceholderArt.skill_icon(id)
		var button := _combat_slot(Localization.display(id), skills, icon) if _ranked else _button(id, skills)
		if not _ranked:
			button.icon = icon
			button.add_theme_constant_override("icon_max_width", 16)
		button.set_meta("skill_id", id)
		button.set_meta("target_ids", action["target_ids"])
		button.set_meta("unavailable", action["target_ids"].is_empty())
		if _ranked:
			var ranks: Array = _skill_ranks.get(id, [])
			if action.get("actor_ranks") is Array and action.get("target_ranks") is Array:
				ranks = [action["actor_ranks"], action["target_ranks"]]
			button.tooltip_text = ACTION_DETAILS.skill(id, action["target_ids"], ranks)
			if not ranks.is_empty():
				(button.get_node("Caption") as Label).text += "\n%s → %s" % [_rank_strip(ranks[0]), _rank_strip(ranks[1])]
			button.accessibility_name = button.tooltip_text
			button.mouse_entered.connect(_hover_action.bind(button.tooltip_text))
			button.focus_entered.connect(_inspect_action.bind(button.tooltip_text))
			button.mouse_exited.connect(_restore_action_details)
			button.focus_exited.connect(_restore_action_details)
		button.pressed.connect(_select_skill.bind(id, action["target_ids"]))
	if _ranked:
		_present_ranked(view)
	set_input_locked(_input_locked)
	return OK


func _present_turn_order(view: Dictionary) -> void:
	_clear_turn_glint()
	_clear(turn_order)
	initiative.text = tr("ui.combat.round") % int(view.get("round", 0))
	var fighters := {}
	for fighter: Dictionary in view["combatants"]:
		fighters[fighter["id"]] = fighter
	var active_id := str(view.get("active_actor_id", ""))
	var active: Dictionary = fighters.get(active_id, {})
	active_unit.text = _name(active_id) if not active.is_empty() else ""
	active_unit.tooltip_text = COMBAT_STYLE.inspection(active, active_unit.text) if not active.is_empty() else ""
	_inspect_turn(active_unit.tooltip_text)
	for id: String in view["turn_order"]:
		var fighter: Dictionary = fighters.get(id, {})
		if fighter.is_empty():
			continue
		var chip := Button.new()
		chip.custom_minimum_size = Vector2(26, 24)
		chip.icon = _turn_icon(fighter)
		chip.icon_alignment = HORIZONTAL_ALIGNMENT_CENTER
		chip.expand_icon = true
		chip.add_theme_constant_override("icon_max_width", 21)
		chip.tooltip_text = COMBAT_STYLE.inspection(fighter, _name(id))
		for intent: Dictionary in view["intents"]:
			if intent["enemy_id"] == id:
				chip.tooltip_text += "\n" + RankedArena.intent_details(intent)
		chip.accessibility_name = _name(id)
		var accent: Color = COMBAT_STYLE.ALLY if fighter["side"] == "party" else COMBAT_STYLE.ENEMY
		chip.set_meta("actor_id", id)
		chip.set_meta("side_accent", accent.darkened(0.35))
		chip.mouse_entered.connect(_inspect_turn.bind(chip.tooltip_text))
		chip.focus_entered.connect(_inspect_turn.bind(chip.tooltip_text))
		chip.pressed.connect(_toggle_turn_detail.bind(chip))
		turn_order.add_child(chip)
	_mark_turn_actor(active_id)


func _mark_turn_actor(id: String) -> void:
	var marked := false
	for chip: Button in turn_order.get_children():
		var active: bool = not marked and chip.get_meta("actor_id") == id
		var had_mark := chip.has_meta("turn_active")
		if not had_mark or active != chip.get_meta("turn_active"):
			chip.set_meta("turn_active", active)
			COMBAT_STYLE.style_button(chip, COMBAT_STYLE.GOLD if active else chip.get_meta("side_accent"), active)
			if had_mark and active and COMBAT_STYLE.motion_enabled() and not GameSettings.value("flicker_reduction"):
				_clear_turn_glint()
				_turn_chip = chip
				chip.self_modulate = Color(1.14, 1.10, 1.04)
				_turn_glint = create_tween()
				_turn_glint.tween_property(chip, "self_modulate", Color.WHITE, COMBAT_STYLE.TURN_SECONDS)
		if active:
			marked = true
			active_unit.text = chip.accessibility_name
			active_unit.tooltip_text = chip.tooltip_text
			_inspect_turn(chip.tooltip_text)


func _clear_turn_glint() -> void:
	if _turn_glint != null:
		_turn_glint.kill()
	if is_instance_valid(_turn_chip):
		_turn_chip.self_modulate = Color.WHITE
	_turn_chip = null
	_turn_glint = null


func _inspect_turn(details: String) -> void:
	var lines := details.split("\n", false, 2)
	inspect_turn.text = lines[0] if lines.size() > 0 else ""
	inspect_health.text = lines[1] if lines.size() > 1 else ""
	inspect_turn.get_parent().tooltip_text = details


func _toggle_turn_detail(chip: Button) -> void:
	if _input_locked:
		return
	if turn_detail.visible and detail_text.text == chip.tooltip_text:
		turn_detail.hide()
		return
	_toggle_journal(false)
	detail_text.text = chip.tooltip_text
	turn_detail.show()


func _inspect_action(details: String) -> void:
	if _input_locked or journal_panel.visible or is_instance_valid(_retreat_dialog):
		return
	detail_text.text = details
	turn_detail.visible = not details.is_empty()


func _hover_action(details: String) -> void:
	_inspect_action(details)
	if _input_locked or journal_panel.visible or is_instance_valid(_retreat_dialog):
		return
	var at := Time.get_ticks_msec()
	if at - _last_hover_ms >= HOVER_GAP_MS:
		_last_hover_ms = at
		_ui_cue("u01-hover.wav", -27.0)


func _ui_cue(file: String, level := -20.0) -> void:
	if _ranked and _cue_audio_enabled and is_visible_in_tree():
		CantoAudio.for_tree(get_tree()).play("ui/" + file, level)


func _restore_action_details() -> void:
	_inspect_action(_action_details)


func _toggle_journal(opened: bool) -> void:
	COMBAT_STYLE.style_button(journal_button, COMBAT_STYLE.GOLD if opened else COMBAT_STYLE.EDGE, opened)
	journal_panel.visible = opened
	if opened:
		_ui_cue("u12-journal-page.wav")
		turn_detail.hide()
		_journal.show_in(journal_text)
		journal_text.grab_focus()


func _shortcut_input(event: InputEvent) -> void:
	if not _ranked or not is_visible_in_tree() or not event.is_action_pressed("ui_cancel"):
		return
	if is_instance_valid(_retreat_dialog):
		_retreat_dialog.no.pressed.emit()
		get_viewport().set_input_as_handled()
		return
	if journal_panel.visible:
		_toggle_journal(false)
		journal_button.grab_focus()
	elif not _input_locked and not _choice.is_empty():
		var mode: String = _choice["type"]
		var focused: Button = move if mode == "move_rank" else items
		if mode == "use_item":
			items.select(0)
		for slot: Button in skills.get_children():
			if slot.get_meta("skill_id") == _selected_skill:
				focused = slot
		_set_targets({}, [])
		focused.grab_focus()
	elif turn_detail.visible:
		turn_detail.hide()
	else:
		return
	_ui_cue("u03-cancel.wav")
	get_viewport().set_input_as_handled()


func _turn_icon(fighter: Dictionary) -> Texture2D:
	var party: bool = fighter["side"] == "party"
	var frames := CharacterArt.frames(RankedArena.character_id(fighter["id"]), true) if party \
		else PlaceholderArt.enemy_frames(RankedArena.art_id(fighter), true)
	if frames == null:
		frames = RankedArena.PARTY_FRAMES if party else RankedArena.ENEMY_FRAMES
	var atlas := frames.get_frame_texture(&"idle", 0) as AtlasTexture
	if atlas == null:
		return frames.get_frame_texture(&"idle", 0)
	if _turn_portraits.has(atlas):
		return _turn_portraits[atlas]
	var silhouette := CharacterArt.silhouette(atlas)
	var face_size := maxi(10, int(silhouette.size.y * 0.55))
	var portrait := AtlasTexture.new()
	portrait.atlas = atlas.atlas.diffuse_texture if atlas.atlas is CanvasTexture else atlas.atlas
	portrait.region = Rect2(atlas.region.position + Vector2(silhouette.get_center().x - face_size * 0.5, silhouette.position.y),
		Vector2(face_size, face_size)).intersection(atlas.region)
	portrait.filter_clip = true
	_turn_portraits[atlas] = portrait
	return portrait


func show_preview(data: Dictionary) -> Error:
	if data.get("skill_id") != _selected_skill or data.get("target_id") != _preview_target:
		return ERR_SKIP
	if data.has("hit_percent"):
		if not (data["hit_percent"] is float or data["hit_percent"] is int):
			return ERR_INVALID_DATA
		var odds := tr("ui.combat.hit_percent") % int(data["hit_percent"])
		if data.get("crit_percent") is float or data.get("crit_percent") is int:
			odds += " / " + tr("ui.combat.crit_percent") % int(data["crit_percent"])
		_set_preview_text(odds)
	else:
		_set_preview_text(tr("ui.combat.hit_hidden"))
	for target: Button in targets.get_children():
		if target.get_meta("target_id", "") == _preview_target:
			target.tooltip_text = "%s\n%s" % [target.accessibility_name, preview.text] if _ranked else preview.text
			break
	return OK


func show_preview_unavailable(query: Dictionary) -> void:
	if not _input_locked and query.get("skill_id") == _selected_skill and query.get("target_id") == _preview_target:
		_set_preview_text(tr("ui.combat.preview_unavailable"))


func _set_preview_text(value: String) -> void:
	preview.text = value
	if _ranked:
		preview.visible = not value.is_empty()


func select_target(target_id: String) -> Error:
	if _input_locked:
		return ERR_BUSY
	for node: Node in targets.get_children():
		if node.get_meta("target_id", "") == target_id:
			var command := _choice.duplicate()
			command["target_id"] = target_id
			_ui_cue("u02-confirm.wav")
			command_requested.emit(command)
			return OK
	return ERR_INVALID_PARAMETER


func _select_skill(skill_id: String, target_ids: Array) -> void:
	if _input_locked:
		return
	if _ranked and target_ids.is_empty():
		_set_targets({}, [])
		_inspect_action(ACTION_DETAILS.skill(skill_id, target_ids))
		_ui_cue("u07-error.wav", -24.0)
		return
	_ui_cue("u04-tab-switch.wav")
	_set_targets({"type": "use_skill", "skill_id": skill_id}, target_ids)


func _select_move() -> void:
	if _input_locked or _move_targets.is_empty():
		return
	_ui_cue("u04-tab-switch.wav")
	_set_targets({"type": "move_rank"}, _move_targets)


func _select_item(index: int) -> void:
	if _input_locked or index <= 0 or index > _item_choices.size():
		return
	var item: Dictionary = _item_choices[index - 1]
	var details := ACTION_DETAILS.item(item["item_id"], int(item["remaining"]), item["target_ids"])
	if item["target_ids"].is_empty():
		_set_targets({}, [])
		_inspect_action(details)
		items.select(0)
		_ui_cue("u07-error.wav", -24.0)
		return
	_ui_cue("u11-item-inspect.wav")
	_set_targets({"type": "use_item", "item_id": item["item_id"]}, item["target_ids"])
	_action_details = details
	_inspect_action(_action_details)


func _set_targets(command: Dictionary, target_ids: Array) -> void:
	if _input_locked:
		return
	_choice = command
	_selected_skill = command.get("skill_id", "")
	_preview_target = ""
	var mode: String = command.get("type", "")
	var prompt: String = {"move_rank": "ui.combat.choose_ally", "use_item": "ui.combat.choose_recipient"}.get(mode, "")
	_set_preview_text(tr(prompt) if not prompt.is_empty() else "")
	_clear(targets)
	if _ranked:
		turn_detail.hide()
		aim_name.text = ""
		_action_details = ACTION_DETAILS.skill(_selected_skill, target_ids) if not _selected_skill.is_empty() else ""
		if mode == "move_rank":
			_action_details = "%s\n%s" % [tr("ui.combat.move_rank"), ACTION_DETAILS.legal_text(target_ids)]
		for slot: Button in skills.get_children():
			COMBAT_STYLE.style_button(slot, COMBAT_STYLE.GOLD if slot.get_meta("skill_id") == _selected_skill else COMBAT_STYLE.EDGE,
				slot.get_meta("skill_id") == _selected_skill)
	target_focused.emit("")
	for target_id: String in target_ids:
		var button := _combat_slot(_name(target_id), targets) if _ranked else _button(_name(target_id), targets)
		button.set_meta("target_id", target_id)
		button.pressed.connect(select_target.bind(target_id))
		button.mouse_entered.connect(_focus_target.bind(target_id))
		button.focus_entered.connect(_focus_target.bind(target_id))
	targets_changed.emit(target_ids)
	if targets.get_child_count() > 0:
		(targets.get_child(0) as Button).grab_focus()
	if _ranked:
		_restore_action_details()


func _present_ranked(view: Dictionary) -> void:
	_present_decision_readout(view)
	_move_targets = view.get("move_target_ids", [])
	_item_choices = view.get("items", [])
	items.clear()
	items.add_item(tr("ui.combat.items"))
	items.tooltip_text = tr("ui.combat.no_items") if _item_choices.is_empty() else tr("ui.combat.items")
	move.tooltip_text = tr("ui.combat.no_legal_target") if _move_targets.is_empty() else ACTION_DETAILS.legal_text(_move_targets)
	for item: Dictionary in _item_choices:
		items.add_item("%s  ×%d" % [Localization.display(item["item_id"]), int(item["remaining"])])
		var index := items.item_count - 1
		items.set_item_icon(index, PlaceholderArt.item_icon(item["item_id"]))
		items.get_popup().set_item_icon_max_width(index, 16)
		items.get_popup().set_item_tooltip(index, ACTION_DETAILS.item(item["item_id"], int(item["remaining"]), item["target_ids"]))
	items.select(0)
	var retreat_data: Dictionary = view.get("retreat", {})
	var available: bool = retreat_data.get("available", false)
	var hint := tr("ui.combat.retreat_unavailable")
	if available:
		hint = tr("ui.combat.retreat_chance") % int(retreat_data["chance_percent"]) if retreat_data.has("chance_percent") else tr("ui.combat.retreat_leave")
	set_retreat_available(available, hint)


func _focus_target(id: String) -> void:
	if _input_locked or _choice.is_empty():
		return
	target_focused.emit(id)
	if _ranked:
		aim_name.text = _name(id)
		aim_name.tooltip_text = aim_name.text
	if not _selected_skill.is_empty():
		_request_preview(id)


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
		var unit_id := RankedArena.character_id(fighter["id"])
		_decision_portrait.texture = CharacterArt.decision_portrait(unit_id, expression, str(fighter.get("portrait_id", "")))
		_decision_portrait.visible = _decision_portrait.texture != null
		var name_text := str(fighter.get("display_name", _name(fighter["id"])))
		var readout := "%s\n%s %d" % [name_text, tr(StressPresentation.TIERS[_decision_stress_tier]), stress]
		active_unit.text = name_text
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


func _request_preview(target_id: String) -> void:
	if target_id == _preview_target:
		return
	_preview_target = target_id
	_set_preview_text("")
	preview_requested.emit({"type": "preview", "skill_id": _selected_skill, "target_id": target_id})


func _sync_status(combatants: Array) -> void:
	_clear(party_status)
	_clear(enemy_status)
	var colorblind: bool = GameSettings.value("colorblind_icons")
	var colors := STATUS_COLOR_CB if colorblind else STATUS_COLOR
	for fighter: Dictionary in combatants:
		var row := party_status if fighter["side"] == "party" else enemy_status
		var unit_id: String = fighter["id"]
		if fighter["last_breath"] and not fighter["dead"]:
			_badge(row, unit_id, tr("ui.combat.last_breath"), Color(1.0, 0.61, 0.61), tr("ui.combat.last_breath_tip"), "last_breath")
		for status: Dictionary in fighter["statuses"]:
			var id: String = status["status_id"]
			var detail := tr("ui.combat.turns_left") % int(status["remaining"])
			if status.has("stacks"):
				detail += "\n" + tr("ui.combat.stacks") % int(status["stacks"])
			var title := _status_name(id)
			if STATUS_GLYPHS.has(id):
				title = str(STATUS_GLYPHS[id]) + " " + title
			_badge(row, unit_id, title, colors.get(id, Color.WHITE), detail, id)


func _badge(row: HFlowContainer, unit_id: String, title: String, tint: Color, detail: String, id: String) -> void:
	var badge := HBoxContainer.new()
	badge.tooltip_text = detail
	badge.mouse_filter = Control.MOUSE_FILTER_STOP
	var icon := UiArt.texture("status_cb", id) if GameSettings.value("colorblind_icons") else null
	if icon == null:
		icon = UiArt.texture("status", id)
	if icon != null:
		var glyph := TextureRect.new()
		glyph.name = "Icon"
		glyph.texture = icon
		glyph.custom_minimum_size = Vector2(12, 12)
		glyph.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
		glyph.texture_filter = CanvasItem.TEXTURE_FILTER_NEAREST
		glyph.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_CENTERED
		glyph.mouse_filter = Control.MOUSE_FILTER_IGNORE
		badge.add_child(glyph)
	var label := Label.new()
	label.name = "Text"
	label.text = "%s: %s" % [_name(unit_id), title]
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
	if _ranked and _journal.record(event) and journal_panel.visible and not _journal_pending:
		_journal_pending = true
		_flush_journal.call_deferred()
	match event["type"]:
		"battle_started":
			_cue(tr("ui.cue.encounter") % Localization.display(event["encounter_id"]))
		"round_started":
			_cue(tr("ui.cue.round_begins") % int(event["round"]))
		"turn_started":
			if _ranked:
				_mark_turn_actor(event["actor_id"])
			_cue(tr("ui.cue.turn") % _name(event["actor_id"]))
		"turn_skipped":
			_cue(tr("ui.cue.passes") % _name(event["actor_id"]), 1)
		"action_resolved":
			_cue("%s\n%s" % [Localization.display(event["skill_id"]), Localization.display(str(event["result"]))], 1)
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
					label.tooltip_text = "%s\n%s" % [label.text, Localization.display(event["skill_id"])]
					break  # #240: the first label is this round's intent; a second one is next round's plan
			if _cue_priority == 2:
				_cue_priority = 0
		"round_ended":
			_cue(tr("ui.cue.round_ends") % int(event["round"]))
		"battle_ended":
			_cue(Localization.display(str(event["outcome"])), 5)


func _flush_journal() -> void:
	_journal_pending = false
	if journal_panel.visible:
		_journal.show_in(journal_text, true)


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


func _combat_slot(title: String, parent: Container, icon: Texture2D = null) -> Button:
	var button := Button.new()
	button.tooltip_text = title
	button.accessibility_name = title
	button.custom_minimum_size = Vector2(88, 29 if parent == skills else 22)
	button.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	COMBAT_STYLE.style_button(button)
	parent.add_child(button)
	var label := Label.new()
	label.name = "Caption"
	label.mouse_filter = Control.MOUSE_FILTER_IGNORE
	label.text = title
	label.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	label.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
	label.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	label.add_theme_font_size_override("font_size", _ranked_button_font_size())
	label.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	label.offset_left = 24 if icon != null else 3
	label.offset_right = -3
	button.add_child(label)
	if icon != null:
		var tile := TextureRect.new()
		tile.mouse_filter = Control.MOUSE_FILTER_IGNORE
		tile.texture = icon
		tile.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
		tile.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_CENTERED
		tile.position = Vector2(4, 3)
		tile.size = Vector2(18, 20)
		button.add_child(tile)
	return button


func _ranked_button_font_size() -> int:
	return 14 if GameSettings.value("text_size") == "large" else 12


func _on_ranked_text_size(key: String, _value: Variant) -> void:
	if key != "text_size" or not _ranked:
		return
	var font_size := _ranked_button_font_size()
	for row: Container in [skills, targets]:
		for button: Button in row.get_children():
			(button.get_node("Caption") as Label).add_theme_font_size_override("font_size", font_size)


func _clear(parent: Control) -> void:
	for child in parent.get_children():
		parent.remove_child(child)
		child.queue_free()
