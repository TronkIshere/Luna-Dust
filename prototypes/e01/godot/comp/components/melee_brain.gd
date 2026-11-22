## Attacks the living hostile with the lowest HP.
class_name CompMeleeBrain
extends CompBrain

## Attacks per turn while the unit is at or below half its max HP.
@export var attacks_when_hurt: int = 1


func act(unit: CompUnit, battle: CompBattle) -> void:
	var health := unit.health()
	var attacks := attacks_when_hurt if health.hp * 2 <= health.max_hp else 1
	for i in attacks:
		var target := battle.weakest_hostile(unit)
		if target:
			(unit.find_component(CompAttack) as CompAttack).hit(target)
