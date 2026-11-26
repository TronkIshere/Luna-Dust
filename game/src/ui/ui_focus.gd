class_name UiFocus
extends RefCounted
## Moves keyboard and controller focus after the current frame, only if the control is still on screen (a menu
## choice can change the scene before a deferred focus would run).


static func later(control: Control) -> void:
	(func() -> void:
		if is_instance_valid(control) and control.is_inside_tree() and control.is_visible_in_tree():
			control.grab_focus()).call_deferred()
