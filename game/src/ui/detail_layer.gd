class_name DetailLayer
extends RefCounted
## The native-resolution presentation layer for 2x-density art (D-43). Gameplay renders the 640x360 world grid
## into one buffer scaled by whole numbers (content scale mode "viewport", checked by exploration_room_test). While
## a front-end screen made of detail art is shown (title, loading), the window switches to "canvas items": the same
## 640x360 layout, drawn at the screen's resolution, so an art pixel scaled by 0.5 lands on one screen pixel at 720p.
## At an odd factor such as 1080p (x3, 1.5 screen px per art pixel) detail art is filtered linearly, the nearest
## stand-in for D-49's sharp-bilinear.

static var _users := 0


static func enter(tree: SceneTree) -> void:
	_users += 1
	tree.root.content_scale_mode = Window.CONTENT_SCALE_MODE_CANVAS_ITEMS


static func exit(tree: SceneTree) -> void:
	_users = maxi(_users - 1, 0)
	if _users == 0:
		tree.root.content_scale_mode = Window.CONTENT_SCALE_MODE_VIEWPORT


## Art density is the number of source pixels per world pixel (Art Bible v2, §2).
static func world_scale(density: int) -> Vector2:
	return Vector2.ONE / density


## Linear filtering for detail art when one art pixel would cover an uneven number of screen pixels.
static func filter_for(tree: SceneTree) -> CanvasItem.TextureFilter:
	var factor := tree.root.get_final_transform().get_scale().x
	return CanvasItem.TEXTURE_FILTER_LINEAR if int(round(factor)) % 2 == 1 and factor > 1.0 else CanvasItem.TEXTURE_FILTER_NEAREST
