class_name ExplorationHud
extends PanelContainer


func present(view: Dictionary) -> Error:
	if view.get("type") != "exploration" or not view.get("room_id") is String:
		return ERR_INVALID_DATA
	(%Room as Label).text = view["room_id"]
	return OK
