## Heals the most damaged living ally (never itself); attacks the weakest hostile if nobody is hurt.
class_name CompHealerBrain
extends CompBrain

@export var heal_amount: int = 3


func act(unit: CompUnit, battle: CompBattle) -> void:
	var ally := battle.most_damaged_ally(unit, false)
	if ally:
		ally.health().heal(heal_amount)
		return
	var target := battle.weakest_hostile(unit)
	if target:
		(unit.find_component(CompAttack) as CompAttack).hit(target)
