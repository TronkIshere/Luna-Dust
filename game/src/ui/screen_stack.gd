class_name ScreenStack
extends Control
## Owns the visibility of the active screen and its overlays.


func push(screen: Control) -> Error:
	if screen == null or screen.get_parent() != null:
		return ERR_INVALID_PARAMETER
	var current := get_child(-1) as Control if get_child_count() > 0 else null
	if current != null:
		current.hide()
	add_child(screen)
	screen.show()
	return OK


func pop() -> Error:
	if get_child_count() <= 1:
		return ERR_UNAVAILABLE
	var top := get_child(-1)
	remove_child(top)
	top.queue_free()
	(get_child(-1) as Control).show()
	return OK
