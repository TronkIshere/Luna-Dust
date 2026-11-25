extends Button

@export_file("*.tscn") var destination: String


func _ready() -> void:
	pressed.connect(_navigate)


func _navigate() -> void:
	var result := SceneRouter.go_to(destination)
	if result != OK:
		text = tr("ui.common.open_scene_failed") % error_string(result)
