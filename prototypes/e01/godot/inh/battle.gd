## Inheritance variant battle: holds the units as children, runs the hero command and the enemy phase.
class_name InhBattle
extends Node2D


func units() -> Array[InhUnit]:
	var out: Array[InhUnit] = []
	for child in get_children():
		if child is InhUnit:
			out.append(child)
	return out


func find(unit_name: String) -> InhUnit:
	return get_node(unit_name) as InhUnit


func hp_of(unit_name: String) -> int:
	return find(unit_name).hp


func hostiles_of(unit: InhUnit) -> Array[InhUnit]:
	var out: Array[InhUnit] = []
	for u in units():
		if u.side != unit.side and u.is_alive():
			out.append(u)
	return out


func weakest_hostile(unit: InhUnit) -> InhUnit:
	var best: InhUnit = null
	for u in hostiles_of(unit):
		if best == null or u.hp < best.hp:
			best = u
	return best


func most_damaged_ally(unit: InhUnit, include_self: bool = true) -> InhUnit:
	var best: InhUnit = null
	for u in units():
		if u.side == unit.side and u.is_alive() and (include_self or u != unit) and u.missing() > 0:
			if best == null or u.missing() > best.missing():
				best = u
	return best


func hero_attack(target_name: String) -> void:
	for u in units():
		if u.side == &"party" and u.is_alive():
			u.attack(find(target_name))
			return


func enemy_phase() -> void:
	for u in units():
		if u is InhEnemy and u.is_alive():
			(u as InhEnemy).take_turn(self)
	queue_redraw()


func _draw() -> void:
	var i := 0
	for u in units():
		var pos := Vector2(40 + i * 150, 80)
		draw_rect(Rect2(pos, Vector2(130, 80)), Color.STEEL_BLUE if u.side == &"party" else Color.FIREBRICK)
		draw_string(ThemeDB.fallback_font, pos + Vector2(8, 30), u.name)
		draw_string(ThemeDB.fallback_font, pos + Vector2(8, 60), "HP %d" % u.hp)
		i += 1
