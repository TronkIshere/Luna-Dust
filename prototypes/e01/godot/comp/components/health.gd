class_name CompHealth
extends Node

signal died

@export var max_hp: int = 10
@export var armor: int = 0
var hp: int


func _ready() -> void:
	hp = max_hp


func take_damage(amount: int) -> void:
	if hp == 0:
		return
	hp = maxi(hp - maxi(amount - armor, 1), 0)
	if hp == 0:
		died.emit()


func heal(amount: int) -> void:
	if hp > 0:
		hp = mini(hp + amount, max_hp)


func missing() -> int:
	return max_hp - hp
