class_name DetailLayer
extends RefCounted
## Fit an embedded scene to the window density and keep its controls in logical units.
static func fit_viewport(frame: SubViewportContainer, view: SubViewport, logical_size: Vector2) -> void:
	var density := frame.get_tree().root.get_final_transform().get_scale().x
	var pixels := (logical_size * density).round().max(Vector2(2, 2))
	frame.scale = logical_size / pixels
	frame.size = pixels
	view.size_2d_override = Vector2i(logical_size)
	view.size_2d_override_stretch = true


## Art density is the number of source pixels per world pixel (Art Bible v2, §2).
static func world_scale(density: int) -> Vector2:
	return Vector2.ONE / density


## Linear filtering for detail art when one art pixel would cover an uneven number of screen pixels.
static func filter_for(tree: SceneTree) -> CanvasItem.TextureFilter:
	var factor := tree.root.get_final_transform().get_scale().x
	return CanvasItem.TEXTURE_FILTER_LINEAR if int(round(factor)) % 2 == 1 and factor > 1.0 else CanvasItem.TEXTURE_FILTER_NEAREST
