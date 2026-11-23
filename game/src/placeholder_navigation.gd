extends Button

@export_file("*.tscn") var destination: String


func _ready() -> void:
	pressed.connect(_navigate)


func _navigate() -> void:
	var result := SceneRouter.go_to(destination)
	if result != OK:
		text = "Could not open scene (%s)" % error_string(result)
