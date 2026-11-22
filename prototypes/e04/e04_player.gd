## E-04 EventPlayer (R-3 REC-3): replays events in order and is the only place that awaits presenters.
## `consumed` records every event ID (seq) it finished, for the drop/duplicate check.
extends RefCounted

var consumed: Array[int] = []
var busy := false
var _stage: Node


func _init(stage: Node) -> void:
	_stage = stage


func play(events: Array) -> void:
	busy = true
	for e: Dictionary in events:
		await _stage.present(e)
		consumed.append(e.seq)
	busy = false
