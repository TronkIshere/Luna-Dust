class_name CompAttack
extends Node

@export var power: int = 1


func hit(target: CompUnit) -> void:
	target.health().take_damage(power)
