extends SceneTree

func _initialize() -> void:
	verify.call_deferred()

func verify() -> void:
	var scene := (load("res://review.tscn") as PackedScene).instantiate()
	root.add_child(scene)
	var ok: bool = scene._catalog.size() == 5
	for index in range(5):
		scene._stage.select(index)
		for mode in [0, 1]:
			scene._view.select(mode)
			scene._show_foreground.button_pressed = true
			scene._redraw()
			ok = ok and scene._canvas.get_child_count() == (6 if mode == 0 else 3)
			for child: Sprite2D in scene._canvas.get_children():
				ok = ok and child.texture != null
			scene._show_foreground.button_pressed = false
			scene._redraw()
			ok = ok and scene._canvas.get_child_count() == (5 if mode == 0 else 2)
	scene._view.select(2)
	scene._redraw()
	var atlas := scene._canvas.get_child(0) as Sprite2D
	ok = ok and scene._canvas.get_child_count() == 1 and atlas.texture.get_size() == Vector2(320, 64)
	print("Godot five Ruins maps, five combat plates, foreground toggle, twenty tiles: ", "PASS" if ok else "FAIL")
	quit(0 if ok else 1)
