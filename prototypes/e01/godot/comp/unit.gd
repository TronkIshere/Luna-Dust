## Component variant: a unit is a plain body; its behaviour comes from child component nodes.
class_name CompUnit
extends Node2D

@export var side: StringName = &"enemy"


func find_component(type: Script) -> Node:
	for child in get_children():
		if is_instance_of(child, type):
			return child
	return null


func health() -> CompHealth:
	return find_component(CompHealth) as CompHealth


func is_alive() -> bool:
	return health().hp > 0
