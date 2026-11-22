## Base class for enemies: subclasses override take_turn().
class_name InhEnemy
extends InhUnit


func take_turn(_battle: InhBattle) -> void:
	pass


func attack_weakest_hostile(battle: InhBattle) -> void:
	var target := battle.weakest_hostile(self)
	if target:
		attack(target)
