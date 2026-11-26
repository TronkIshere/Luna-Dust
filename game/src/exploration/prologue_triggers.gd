class_name PrologueTriggers
extends RefCounted
## The prologue events T01-T15 (#106, Lore XVIII §3) from the pack's triggers.json. A trigger fires once, only after
## every trigger in its "after" list, when an event {on, zone, target} matches it; its flags then hold.
## Running its actions (scenes, battles, grants) is the caller's: grants and the guild name are server outcomes.

var flags := {}
var fired: Array[String] = []
var _triggers: Array = []


func _init(data: Dictionary) -> void:
	_triggers = data.get("triggers", [])


## Fires the trigger this event matches and returns it, or {} when none is due.
func handle(event: Dictionary) -> Dictionary:
	for trigger: Dictionary in _triggers:
		if trigger["id"] in fired or trigger["on"] != event.get("on") or trigger["zone"] != event.get("zone") \
				or trigger["target"] != event.get("target", ""):
			continue
		if trigger["after"].any(func(id: String) -> bool: return id not in fired):
			continue
		fired.append(trigger["id"])
		for flag: String in trigger["sets"]:
			flags[flag] = true
		return trigger
	return {}
