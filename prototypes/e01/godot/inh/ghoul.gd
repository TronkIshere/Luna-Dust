## Attacks the living hostile with the lowest HP; twice per turn at or below half its max HP.
class_name InhGhoul
extends InhEnemy


func take_turn(battle: InhBattle) -> void:
	attack_weakest_hostile(battle)
	if hp * 2 <= max_hp:
		attack_weakest_hostile(battle)
