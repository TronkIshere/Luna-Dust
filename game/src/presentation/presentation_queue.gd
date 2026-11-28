class_name PresentationQueue
extends Node
## Plays authoritative events in order. event_applied also fires for skipped or interrupted visuals.

signal event_applied(event: Dictionary)
signal drained

var _pending: Array[Dictionary] = []
var _presenters: Dictionary[String, Callable] = {}
var _active: Dictionary = {}
var _tween: Tween
var _fast_forward := false
var _skipping := false
var _scheduled := false
var _covered_actions: Array[Dictionary] = []


func register(event_type: String, presenter: Callable) -> Error:
	if event_type.is_empty() or not presenter.is_valid():
		return ERR_INVALID_PARAMETER
	if _presenters.has(event_type):
		return ERR_ALREADY_EXISTS
	_presenters[event_type] = presenter
	return OK


func has_presenter(event_type: String) -> bool:
	return _presenters.has(event_type)


func enqueue(events: Array) -> Error:
	for event: Variant in events:
		if not event is Dictionary or not event.get("type") is String or event["type"].is_empty():
			return ERR_INVALID_DATA
	for event: Dictionary in events:
		_pending.append(event.duplicate(true))
	for event: Dictionary in events:
		if event["type"] == "unit_died" and _active.get("type") == "action_resolved":
			var unit: Variant = event.get("unit_id")
			if unit != null and (unit == _active.get("actor_id") or unit == _active.get("target_id")):
				_interrupt()
				break
	if not events.is_empty():
		_schedule()
	return OK

## A party skill is delivered as one result per target, with its resulting events interleaved.
func action_context(fallback: Dictionary) -> Array[Dictionary]:
	if _active.is_empty():
		return [fallback]
	var context: Array[Dictionary] = [_active]
	var targets := [_active.get("target_id")]
	for event: Dictionary in _pending:
		var type: String = event["type"]
		if type in ["turn_started", "turn_skipped", "round_started", "battle_ended", "retreat_resolved"]:
			break
		if type == "action_resolved":
			if event.get("actor_id") != _active.get("actor_id") \
					or event.get("skill_id") != _active.get("skill_id") or event.get("target_id") in targets:
				break
			targets.append(event.get("target_id"))
		context.append(event)
	return context


func cover_other_targets(context: Array[Dictionary]) -> void:
	for index in range(1, context.size()):
		if context[index]["type"] == "action_resolved":
			_covered_actions.append(context[index])


func set_fast_forward(enabled: bool) -> void:
	_fast_forward = enabled
	if _tween != null:
		_tween.set_speed_scale(4.0 if enabled else 1.0)


func skip() -> void:
	if _active.is_empty() and _pending.is_empty():
		return
	_skipping = true
	_interrupt()
	_schedule()


func _schedule() -> void:
	if not _scheduled:
		_scheduled = true
		_pump.call_deferred()


func _pump() -> void:
	_scheduled = false
	if not _active.is_empty():
		return
	while not _pending.is_empty():
		_active = _pending.pop_front()
		var presenter: Callable = _presenters.get(_active["type"], Callable())
		var covered := _covered_actions.find_custom(func(event: Dictionary) -> bool: return is_same(event, _active))
		if covered >= 0:
			_covered_actions.remove_at(covered)
		elif not _skipping and presenter.is_valid():
			_tween = presenter.call(_active.duplicate(true)) as Tween
			if _tween != null and _tween.is_valid():
				_tween.set_speed_scale(4.0 if _fast_forward else 1.0)
				_tween.finished.connect(_on_finished, CONNECT_ONE_SHOT)
				return
		_apply_active()
	_skipping = false
	drained.emit()


func _interrupt() -> void:
	if _tween != null:
		_tween.kill()
		_apply_active()


func _on_finished() -> void:
	_apply_active()
	_schedule()


func _apply_active() -> void:
	var applied := _active
	_active = {}
	_tween = null
	event_applied.emit(applied)
