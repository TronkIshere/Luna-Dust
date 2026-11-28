extends RefCounted
## Shared validation for the optional, player-visible Phase 3 view.

const BANDS := ["bright", "dim", "dark", "pitch"]
const FEATURES := ["none", "curio", "trap", "encounter", "treasure", "camp", "authored_event", "objective"]
const ACTIONS := ["move", "interact", "approach", "avoid", "camp", "discard", "use_oil", "extract", "desperate_retreat", "recover_gear"]
const DIRECTIONS := ["north", "east", "south", "west"]
const ITEM_KINDS := ["supply", "found_loot", "recovered_gear"]
const PACK_CAPACITY := 16
static var _id_pattern := RegEx.create_from_string("^[A-Za-z0-9][A-Za-z0-9_.:/-]{0,127}$")


static func valid(view: Dictionary) -> bool:
	if view.get("type") != "exploration" or not is_id(view.get("room_id")):
		return false
	if not view.has("expedition"):
		return true
	if not view["expedition"] is Dictionary or not is_integer(view.get("light"), 0, 100):
		return false
	var data: Dictionary = view["expedition"]
	if not is_id(data.get("room_template")) or data.get("feature") not in FEATURES:
		return false
	if data.has("room_seed") and not is_integer(data["room_seed"], -2147483648, 2147483647):
		return false
	if data.get("light_band") != band_of(int(view["light"])):
		return false
	if not _valid_list(view.get("exits"), DIRECTIONS) or not _valid_list(data.get("actions"), ACTIONS):
		return false
	var hunger: Variant = data.get("hunger")
	if not hunger is Dictionary or not is_integer(hunger.get("rooms_until_meal"), 1, 6) or not is_integer(hunger.get("rations_required"), 0, 2):
		return false
	var fallen: Variant = data.get("fallen_gear", [])
	if not fallen is Array or ("recover_gear" in data["actions"]) != (not fallen.is_empty()):
		return false
	for gear: Variant in fallen:
		if not gear is Dictionary or not is_id(gear.get("id")) or not is_id(gear.get("template_id")) or not is_id(gear.get("member_id")):
			return false
	var peer_corpse: Variant = data.get("peer_corpse_gear", [])
	if not peer_corpse is Array:
		return false
	for gear: Variant in peer_corpse:
		if not gear is Dictionary or not is_id(gear.get("id")) or not is_id(gear.get("template_id")) \
				or not is_id(gear.get("member_id")) or gear.get("room_id") != view["room_id"]:
			return false
	return _valid_party(data.get("party")) and _valid_pack(data.get("pack")) and _valid_map(data.get("map"), view["room_id"])


static func band_of(light: int) -> String:
	if light > 75:
		return "bright"
	if light > 50:
		return "dim"
	return "dark" if light > 25 else "pitch"


static func is_integer(value: Variant, minimum: int, maximum: int) -> bool:
	if not (value is int or value is float):
		return false
	return value >= minimum and value <= maximum and float(value) == floorf(float(value))


static func is_id(value: Variant) -> bool:
	return value is String and _id_pattern.search(value) != null


static func _valid_list(values: Variant, allowed: Array) -> bool:
	if not values is Array or values.size() > allowed.size():
		return false
	var seen := {}
	for value: Variant in values:
		if not value is String or value not in allowed or seen.has(value):
			return false
		seen[value] = true
	return true


static func _valid_party(party: Variant) -> bool:
	if not party is Array or party.is_empty() or party.size() > 4:
		return false
	var seen := {}
	for member: Variant in party:
		if not member is Dictionary or not is_id(member.get("id")) or seen.has(member["id"]):
			return false
		if not is_integer(member.get("max_hp"), 1, 10000) or not is_integer(member.get("hp"), 0, int(member["max_hp"])) or not is_integer(member.get("stress"), 0, 100):
			return false
		seen[member["id"]] = true
	return true


static func _valid_pack(pack: Variant) -> bool:
	if not pack is Array or pack.size() > PACK_CAPACITY:
		return false
	for item: Variant in pack:
		if not item is Dictionary or not is_id(item.get("id")) or item.get("kind") not in ITEM_KINDS:
			return false
		if item.has("template_id") and not is_id(item["template_id"]):
			return false
	return true


static func _valid_map(cells: Variant, room_id: String) -> bool:
	if not cells is Array:
		return false
	var rooms := {}
	var positions := {}
	for cell: Variant in cells:
		if not cell is Dictionary or not is_id(cell.get("room_id")) or not cell.get("visited") is bool:
			return false
		if not is_integer(cell.get("x"), -32768, 32767) or not is_integer(cell.get("y"), -32768, 32767):
			return false
		var point := Vector2i(int(cell["x"]), int(cell["y"]))
		if rooms.has(cell["room_id"]) or positions.has(point):
			return false
		rooms[cell["room_id"]] = cell["visited"]
		positions[point] = true
	return rooms.get(room_id, false)
