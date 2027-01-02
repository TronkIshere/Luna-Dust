extends RefCounted
## Shared validation for the optional, player-visible Phase 3 view.

const BANDS := ["bright", "dim", "dark", "pitch"]
const FEATURES := ["none", "curio", "trap", "encounter", "treasure", "camp", "authored_event", "objective"]
const ACTIONS := ["move", "interact", "approach", "avoid", "camp", "discard", "use_oil", "use_field_item", "patch_in_camp", "extract", "desperate_retreat", "recover_gear"]
const DIRECTIONS := ["north", "east", "south", "west"]
const ITEM_KINDS := ["supply", "found_loot", "recovered_gear", "mineral"]
const PACK_CAPACITY := 16
static var _room_row_pattern := RegEx.create_from_string("^[.#~]+$")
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
	if data.has("room_plan") and (data.has("room_seed") or not _valid_room_plan(data["room_plan"], view.get("exits"))):
		return false
	if data.has("ossuary_station"):
		var station: Variant = data["ossuary_station"]
		if not station is Dictionary or not is_integer(station.get("step"), 1, 3) \
				or not station.get("started") is bool or not is_integer(station.get("remaining_ms"), 0, 180000):
			return false
		if station.has("input"):
			if not is_id(station["input"]) or not is_integer(station.get("total"), 1, 15) \
					or not is_integer(station.get("beats"), 0, int(station["total"]) - 1) \
					or not is_integer(station.get("window_ms"), 0, 32000):
				return false
			if station.get("mechanism", "water") not in ["water", "rope", "counterweight", "lamp",
					"baffle", "echo", "bell", "roots", "sluice", "cocoon"]:
				return false
	if data.has("ossuary_shift") and not is_integer(data["ossuary_shift"], 0, 2147483647):
		return false
	if data.has("ossuary_reinforcements") and not data["ossuary_reinforcements"] is bool:
		return false
	if data.has("ossuary_evidence") and not data["ossuary_evidence"] is bool:
		return false
	if data.has("dust_budget"):
		var budget: Variant = data["dust_budget"]
		if not is_integer(budget, 10, 110) or int(budget) not in [10, 30, 60, 110] \
				or not is_integer(data.get("dust_carried"), 0, int(budget)):
			return false
	if data.has("ossuary_seals") and not is_integer(data["ossuary_seals"], 0, 2):
		return false
	if data.has("tidewarden_anchors") and not is_integer(data["tidewarden_anchors"], 0, 3):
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
	var deposits: Variant = data.get("mineral_deposits", [])
	if not deposits is Array or deposits.size() > 20:
		return false
	var seen := {}
	for node: Variant in deposits:
		if not node is Dictionary or not is_id(node.get("id")) or not is_id(node.get("mineral")) \
				or not is_integer(node.get("quantity"), 1, 10) or seen.has(node["id"]):
			return false
		seen[node["id"]] = true
	var veins: Variant = data.get("dust_veins", [])
	if not veins is Array or veins.size() > 55:
		return false
	for vein: Variant in veins:
		if not vein is Dictionary or not is_id(vein.get("id")) or not DescentGateArt.is_dust_vein(vein["id"]) \
				or not is_integer(vein.get("strikes"), 0, DescentGateArt.DUST_STRIKES) or seen.has(vein["id"]):
			return false
		seen[vein["id"]] = true
	return _valid_party(data.get("party")) and _valid_pack(data.get("pack")) and _valid_chart(data, view["room_id"])


static func _valid_room_plan(plan: Variant, exits: Variant) -> bool:
	if not plan is Dictionary or not exits is Array:
		return false
	var rows: Variant = plan.get("rows")
	if not rows is Array or rows.size() < 9 or rows.size() > 19 or not rows[0] is String:
		return false
	var width: int = rows[0].length()
	if width < 13 or width > 29:
		return false
	for row: Variant in rows:
		if not row is String or row.length() != width or _room_row_pattern.search(row) == null:
			return false
	var doors: Variant = plan.get("doors")
	if not doors is Dictionary or doors.size() != exits.size():
		return false
	for direction: Variant in doors:
		if direction not in exits or not _room_point(doors[direction], rows, width):
			return false
	for key: String in ["spawn", "foe"]:
		if not _room_point(plan.get(key), rows, width):
			return false
	# Direct travel has no station mechanics. A puzzle plan still needs all three groups.
	var travel: bool = plan.get("stations") == []
	for key: String in ["stations", "relays", "resonators", "current"]:
		var points: Variant = plan.get(key)
		if not points is Array:
			return false
		if travel and not points.is_empty():
			return false
		if not travel and (points.size() > 8 if key == "current" else points.size() != 3):
			return false
		for site: Variant in points:
			if not _room_point(site, rows, width):
				return false
	return true


static func _room_point(site: Variant, rows: Array, width: int) -> bool:
	return site is Array and site.size() == 2 and is_integer(site[0], 1, width - 2) \
		and is_integer(site[1], 1, rows.size() - 2) and rows[int(site[1])][int(site[0])] == "."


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
		if item["kind"] == "mineral" and not is_integer(item.get("quantity"), 1, 10):
			return false
		if item.has("template_id") and not is_id(item["template_id"]):
			return false
	return true


static func _valid_chart(data: Dictionary, room_id: String) -> bool:
	var cells: Variant = data.get("map")
	var mode: Variant = data.get("chart_mode", "")
	if not cells is Array or mode not in ["", "provided", "sketch", "none"]:
		return false
	if mode == "none":
		return cells.is_empty() and not data.has("chart_links")
	if mode == "sketch" and cells.size() != 1:
		return false
	var rooms := {}
	var positions := {}
	for cell: Variant in cells:
		if not cell is Dictionary or not is_id(cell.get("room_id")) or not cell.get("visited") is bool:
			return false
		if cell.has("template") and not is_id(cell["template"]):
			return false
		if not is_integer(cell.get("x"), -32768, 32767) or not is_integer(cell.get("y"), -32768, 32767):
			return false
		var point := Vector2i(int(cell["x"]), int(cell["y"]))
		if rooms.has(cell["room_id"]) or positions.has(point):
			return false
		rooms[cell["room_id"]] = cell["visited"]
		positions[point] = true
	if not rooms.get(room_id, false):
		return false
	if mode != "provided":
		return not data.has("chart_links")
	var links: Variant = data.get("chart_links")
	if not links is Array:
		return false
	for link: Variant in links:
		if not link is Array or link.size() != 2 or not rooms.has(link[0]) or not rooms.has(link[1]) or link[0] == link[1]:
			return false
	return true
