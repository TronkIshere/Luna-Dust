## When the owning unit dies, deals damage once to every living hostile.
class_name CompDeathBurst
extends Node

@export var damage: int = 4


func _ready() -> void:
	var unit := get_parent() as CompUnit
	unit.health().died.connect(_on_died.bind(unit))


func _on_died(unit: CompUnit) -> void:
	# The battle is the unit's parent (same layout the battle relies on to find its units).
	var battle := unit.get_parent() as CompBattle
	for hostile in battle.hostiles_of(unit):
		hostile.health().take_damage(damage)
