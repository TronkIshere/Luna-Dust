extends Node
## Switches the current presentation scene. Session state lives outside the router.


func go_to(scene_path: String) -> Error:
	if not scene_path.begins_with("res://") or not ResourceLoader.exists(scene_path, "PackedScene"):
		return ERR_FILE_NOT_FOUND
	var scene := ResourceLoader.load(scene_path, "PackedScene") as PackedScene
	if scene == null:
		return ERR_CANT_OPEN
	return get_tree().change_scene_to_packed(scene)
