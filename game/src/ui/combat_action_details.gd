extends RefCounted
## Read-only projection of the content shipped with the client. Legal targets always come from the view.

const STYLE := preload("res://src/ui/combat_hud_style.gd")
const CANTO := "cantos/canto_01/"
static var _skills: Dictionary = {}
static var _items: Dictionary = {}
static var _loaded := false
static var _bandage_health := 0


static func _read(directory: String, path: String) -> Dictionary:
	var file := directory.path_join(path)
	if not FileAccess.file_exists(file):
		return {}
	var value: Variant = JSON.parse_string(FileAccess.get_file_as_string(file))
	return value if value is Dictionary else {}


static func _load_content() -> void:
	if _loaded:
		return
	_loaded = true
	var directory := ProjectSettings.globalize_path("res://../content").simplify_path() if OS.has_feature("editor") \
		else OS.get_executable_path().get_base_dir().path_join("content")
	for path: String in ["core/characters.json", CANTO + "classes.json"]:
		var pack := _read(directory, path)
		for fighter: Dictionary in pack.get("classes", []) + pack.get("prologue", {}).get("kits", []):
			for action: Dictionary in fighter.get("skills", []):
				_skills[action["id"]] = action
	_bandage_health = int(_read(directory, "core/ranked_encounters.json").get("bandage_hp", 0))
	for action: Dictionary in _read(directory, CANTO + "enemies.json").get("skills", []):
		_skills[action["id"]] = action
	for item: Dictionary in _read(directory, CANTO + "items.json").get("items", []):
		_items[item["id"]] = item


static func weapon_name(id: String) -> String:
	_load_content()
	var key: String = _items.get(id, {}).get("name", "")
	return TranslationServer.translate(key) if not key.is_empty() else Localization.display(id)


static func bandage_health() -> int:
	_load_content()
	return _bandage_health


static func target_side(id: String) -> String:
	_load_content()
	return _skills.get(id, {}).get("target", "")


static func caption(id: String, healing: Vector2i, fallback: String) -> String:
	_load_content()
	var action: Dictionary = _skills.get(id, {})
	var first := TranslationServer.translate("ui.combat.heal_short") % [healing.x, healing.y] \
		if healing.y > 0 else fallback
	var clears: Array = action.get("clears", [])
	if not clears.is_empty():
		return first + "  ·  " + TranslationServer.translate("ui.combat.removes_status") % STYLE.status_name(clears[0])
	var effects: Array = action.get("effects", [])
	if not effects.is_empty():
		return first + "  ·  " + STYLE.status_name(effects[0]["status_id"])
	return first


static func skill(id: String, legal: Array, projected_ranks: Array = []) -> String:
	_load_content()
	var lines: PackedStringArray = [Localization.display(id)]
	var action: Dictionary = _skills.get(id, {})
	if not action.is_empty():
		lines.append(_label("kind", action["kind"]))
		lines.append(TranslationServer.translate("ui.combat.skill_target") % _label("target", action["target"]))
		for effect: Dictionary in action.get("effects", []):
			lines.append(TranslationServer.translate("ui.combat.possible_status") % [
				STYLE.status_name(effect["status_id"]), int(effect["duration"])])
		if not action.get("clears", []).is_empty():
			var names: PackedStringArray = []
			for status: String in action["clears"]:
				names.append(STYLE.status_name(status))
			lines.append(TranslationServer.translate("ui.combat.removes_status") % ", ".join(names))
	var ranks := projected_ranks if not projected_ranks.is_empty() else [action["actor_ranks"], action["target_ranks"]] if not action.is_empty() else []
	if not ranks.is_empty():
		lines.append(TranslationServer.translate("ui.combat.skill_ranks") % [_rank_list(ranks[0]), _rank_list(ranks[1])])
	lines.append(legal_text(legal))
	return "\n".join(lines)


static func item(id: String, remaining: int, legal: Array) -> String:
	_load_content()
	var lines: PackedStringArray = ["%s ×%d" % [Localization.display(id), remaining]]
	var hint := {"canto1:mineral_moondew_stone": "ui.forge.raw_hint", "canto1:forge_d09": "ui.forge.moon_hint",
		"canto1:forge_d10": "ui.forge.clot_hint"} as Dictionary
	if hint.has(id):
		lines.append(TranslationServer.translate(hint[id]))
	var lore: String = _items.get(id, {}).get("lore", "")
	if not lore.is_empty():
		var translated := TranslationServer.translate(lore)
		if translated != lore:
			lines.append(translated)
	lines.append(legal_text(legal))
	return "\n".join(lines)


static func legal_text(legal: Array) -> String:
	if legal.is_empty():
		return TranslationServer.translate("ui.combat.no_legal_target")
	var names: PackedStringArray = []
	for id: String in legal:
		names.append(RankedArena.short_name(id))
	return TranslationServer.translate("ui.combat.legal_targets") % ", ".join(names)


static func _label(group: String, value: String) -> String:
	var key := "ui.combat.%s_%s" % [group, value]
	var translated := TranslationServer.translate(key)
	return translated if translated != key else Localization.display(value)


static func _rank_list(ranks: Array) -> String:
	return ", ".join(PackedStringArray(ranks.map(func(rank: Variant) -> String: return str(int(rank)))))
