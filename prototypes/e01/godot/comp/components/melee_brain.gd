## Attacks the living hostile with the lowest HP.
class_name CompMeleeBrain
extends CompBrain


func act(unit: CompUnit, battle: CompBattle) -> void:
	var target := battle.weakest_hostile(unit)
	if target:
		(unit.find_component(CompAttack) as CompAttack).hit(target)
