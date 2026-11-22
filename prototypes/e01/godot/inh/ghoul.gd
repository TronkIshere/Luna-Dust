## Attacks the living hostile with the lowest HP.
class_name InhGhoul
extends InhEnemy


func take_turn(battle: InhBattle) -> void:
	attack_weakest_hostile(battle)
