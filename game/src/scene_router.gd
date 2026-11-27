extends Node
## Switches the current presentation scene. Session state lives outside the router.

func _ready() -> void:
	if DisplayServer.get_name() != "headless":
		var cursor := AtlasTexture.new()
		cursor.atlas = UiArt.texture("controls", "cursor")
		cursor.region = Rect2(0, 0, 12, 12)
		Input.set_custom_mouse_cursor(cursor, Input.CURSOR_ARROW, Vector2.ONE)


func _exit_tree() -> void:
	if DisplayServer.get_name() != "headless":
		Input.set_custom_mouse_cursor(null)


func go_to(scene_path: String) -> Error:
	if not scene_path.begins_with("res://") or not ResourceLoader.exists(scene_path, "PackedScene"):
		return ERR_FILE_NOT_FOUND
	var scene := ResourceLoader.load(scene_path, "PackedScene") as PackedScene
	if scene == null:
		return ERR_CANT_OPEN
	return get_tree().change_scene_to_packed(scene)
