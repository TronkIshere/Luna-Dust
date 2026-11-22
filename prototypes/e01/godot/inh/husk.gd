## Attacks the weakest hostile; when it dies, deals damage once to every living hostile.
class_name InhHusk
extends InhEnemy

@export var burst_damage: int = 4


func _ready() -> void:
	super()
	died.connect(_on_died)


func take_turn(battle: InhBattle) -> void:
	attack_weakest_hostile(battle)


func _on_died() -> void:
	# The battle is the unit's parent (same layout the battle relies on to find its units).
	var battle := get_parent() as InhBattle
	for hostile in battle.hostiles_of(self):
		hostile.take_damage(burst_damage)
