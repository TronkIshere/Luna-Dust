extends RefCounted

const STYLE := preload("res://src/ui/combat_hud_style.gd")
const LIMIT := 80
const EVENT_TYPES := [
	"battle_started", "round_started", "action_resolved", "turn_skipped", "last_breath",
	"last_breath_ended", "unit_died", "status_applied", "status_tick", "status_expired",
	"rank_changed", "item_used", "intent_changed", "stress_changed", "retreat_resolved", "battle_ended",
]

var _events: Array[Dictionary] = []


func record(event: Dictionary) -> bool:
	var type: String = event["type"]
	if type not in EVENT_TYPES or (type == "stress_changed" and event.get("source") != "enemy_stress"):
		return false
	if type == "battle_started":
		_events.clear()
	_events.append(event.duplicate(true))
	if _events.size() > LIMIT:
		_events.pop_front()
	return true


func show_in(output: RichTextLabel, keep_position := false) -> void:
	var scroll := output.get_v_scroll_bar()
	var previous := scroll.value
	var reading_history := keep_position and previous < scroll.max_value - scroll.page - 1.0
	output.clear()
	if _events.is_empty():
		output.add_text(TranslationServer.translate("ui.combat.journal_empty"))
		return
	for event: Dictionary in _events:
		var type: String = event["type"]
		var tone := STYLE.GOLD if type in ["round_started", "battle_started", "battle_ended"] else STYLE.TEXT
		if type in ["unit_died", "last_breath"] or event.get("result") == "critical":
			tone = STYLE.ENEMY
		elif type == "action_resolved" and int(event.get("hp_delta", 0)) > 0:
			tone = STYLE.HEALTH
		var lines := _text(event).split("\n", true, 1)
		output.push_color(STYLE.TEXT if type == "action_resolved" else tone)
		output.add_text(lines[0])
		output.pop()
		if lines.size() == 2:
			output.newline()
			output.push_color(tone if tone != STYLE.TEXT else STYLE.TEXT.darkened(0.20))
			output.add_text(lines[1])
			output.pop()
		output.newline()
	if reading_history:
		scroll.set_deferred("value", previous)


func _text(event: Dictionary) -> String:
	var type: String = event["type"]
	var unit := RankedArena.short_name(str(event.get("unit_id", "")))
	var actor := RankedArena.short_name(str(event.get("actor_id", "")))
	var target := RankedArena.short_name(str(event.get("target_id", "")))
	var key := ""
	var args: Array = []
	match type:
		"battle_started":
			key = "ui.cue.encounter"
			args = [Localization.display(event["encounter_id"])]
		"round_started":
			key = "ui.cue.round_begins"
			args = [int(event["round"])]
		"action_resolved":
			key = "ui.combat.journal_action"
			args = [actor, Localization.display(event["skill_id"]), target, Localization.display(event["result"])]
			var delta := int(event.get("hp_delta", 0))
			if delta != 0:
				args[3] += ", " + (TranslationServer.translate("ui.combat.journal_damage" if delta < 0 else
					"ui.combat.journal_heal") % absi(delta))
		"turn_skipped":
			key = "ui.cue.passes"
			args = [actor]
		"last_breath", "last_breath_ended", "unit_died":
			key = "ui.cue." + ("fallen" if type == "unit_died" else type)
			args = [unit]
			if event.get("source") == "stilled":
				key = "canto1:boss.tidewarden.stilled"
				args = []
		"status_applied", "status_tick", "status_expired":
			var status: String = event["status"]["status_id"] if type == "status_applied" else event["status_id"]
			var title := STYLE.status_name(status)
			key = "ui.cue.status_gained" if type == "status_applied" else "ui.cue." + type
			args = [title, unit] if type == "status_expired" else [unit, title]
		"rank_changed":
			key = "ui.cue.rank_changed"
			args = [unit, int(event["to_rank"])]
		"item_used":
			key = "ui.cue.item_used"
			args = [actor, Localization.display(event["item_id"])]
		"intent_changed":
			key = "ui.cue.target_changed"
			args = [RankedArena.short_name(event["enemy_id"]), target]
		"stress_changed":
			key = "ui.combat.journal_stress"
			args = [RankedArena.short_name(event["member_id"]), int(event["delta"])]
		"retreat_resolved":
			key = "ui.cue.retreat_succeeded" if event["result"] == "escaped" else "ui.cue.retreat_failed"
		"battle_ended":
			return Localization.display(event["outcome"])
	var translated := TranslationServer.translate(key)
	return translated if args.is_empty() else translated % args
