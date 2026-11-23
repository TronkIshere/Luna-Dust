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
		if not _skipping and presenter.is_valid():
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
