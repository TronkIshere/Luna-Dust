## Inheritance variant: base class for every unit; stats and HP live here, behaviour in subclasses.
class_name InhUnit
extends Node2D

signal died

@export var side: StringName = &"enemy"
@export var max_hp: int = 10
@export var power: int = 1
@export var armor: int = 0
var hp: int


func _ready() -> void:
	hp = max_hp


func is_alive() -> bool:
	return hp > 0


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


func attack(target: InhUnit) -> void:
	target.take_damage(power)
