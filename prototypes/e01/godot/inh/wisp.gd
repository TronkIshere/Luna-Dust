## Heals the most damaged living ally (never itself); attacks the weakest hostile if nobody is hurt.
class_name InhWisp
extends InhEnemy

@export var heal_amount: int = 3


func take_turn(battle: InhBattle) -> void:
	var ally := battle.most_damaged_ally(self, false)
	if ally:
		ally.heal(heal_amount)
		return
	attack_weakest_hostile(battle)
