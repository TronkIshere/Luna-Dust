## Component variant battle: holds the units as children, runs the hero command and the enemy phase.
class_name CompBattle
extends Node2D


func units() -> Array[CompUnit]:
	var out: Array[CompUnit] = []
	for child in get_children():
		if child is CompUnit:
			out.append(child)
	return out


func find(unit_name: String) -> CompUnit:
	return get_node(unit_name) as CompUnit


func hp_of(unit_name: String) -> int:
	return find(unit_name).health().hp


func hostiles_of(unit: CompUnit) -> Array[CompUnit]:
	var out: Array[CompUnit] = []
	for u in units():
		if u.side != unit.side and u.is_alive():
			out.append(u)
	return out


func weakest_hostile(unit: CompUnit) -> CompUnit:
	var best: CompUnit = null
	for u in hostiles_of(unit):
		if best == null or u.health().hp < best.health().hp:
			best = u
	return best


func most_damaged_ally(unit: CompUnit, include_self: bool = true) -> CompUnit:
	var best: CompUnit = null
	for u in units():
		if u.side == unit.side and u.is_alive() and (include_self or u != unit) and u.health().missing() > 0:
			if best == null or u.health().missing() > best.health().missing():
				best = u
	return best


func hero_attack(target_name: String) -> void:
	for u in units():
		if u.side == &"party" and u.is_alive():
			(u.find_component(CompAttack) as CompAttack).hit(find(target_name))
			return


func enemy_phase() -> void:
	for u in units():
		var brain := u.find_component(CompBrain) as CompBrain
		if brain and u.is_alive():
			brain.act(u, self)
	queue_redraw()


func _draw() -> void:
	var i := 0
	for u in units():
		var pos := Vector2(40 + i * 150, 80)
		draw_rect(Rect2(pos, Vector2(130, 80)), Color.STEEL_BLUE if u.side == &"party" else Color.FIREBRICK)
		draw_string(ThemeDB.fallback_font, pos + Vector2(8, 30), u.name)
		draw_string(ThemeDB.fallback_font, pos + Vector2(8, 60), "HP %d" % u.health().hp)
		i += 1
