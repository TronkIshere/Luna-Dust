extends SceneTree
## #298: the front-end art is imported and the UI kit theme maps every component state onto its strip.
## Headless: python scripts/ci/validate_local.py runs it after --import.

const STRIPS := {   # strip: frame size; 5 frames each, state order normal, hover, pressed, focus, disabled
	"panel": Vector2i(24, 24), "button": Vector2i(32, 16), "tab": Vector2i(32, 14), "tooltip": Vector2i(16, 16),
	"dialog": Vector2i(32, 32), "list_row": Vector2i(32, 14), "focus_frame": Vector2i(16, 16),
	"slider_track": Vector2i(16, 6), "slider_fill": Vector2i(16, 6), "slider_grabber": Vector2i(8, 12),
	"selector_left": Vector2i(8, 12), "selector_right": Vector2i(8, 12), "toggle_off": Vector2i(12, 12),
	"toggle_on": Vector2i(12, 12), "cursor": Vector2i(12, 12),
}
const STYLES := {   # theme type: style items that must be strip regions
	"Button": ["normal", "hover", "pressed", "disabled", "focus"],
	"OptionButton": ["normal", "hover", "pressed", "disabled", "focus"],
	"PanelContainer": ["panel"], "Panel": ["panel"],
	"TabBar": ["tab_unselected", "tab_hovered", "tab_selected", "tab_disabled", "tab_focus"],
	"TabContainer": ["tab_unselected", "tab_hovered", "tab_selected", "tab_disabled", "tab_focus", "panel"],
	"HSlider": ["slider", "grabber_area", "grabber_area_highlight", "focus"],
	"TooltipPanel": ["panel"], "PopupPanel": ["panel"], "AcceptDialog": ["panel"],
	"ItemList": ["panel", "hovered", "selected", "selected_focus", "cursor"],
	"CheckBox": ["focus"],
}
const ICONS := {
	"HSlider": ["grabber", "grabber_highlight", "grabber_disabled"],
	"CheckBox": ["checked", "unchecked", "checked_disabled", "unchecked_disabled"],
	"OptionButton": ["arrow"],
}

var failures: Array[String] = []


func _initialize() -> void:
	_run.call_deferred()


func _run() -> void:
	for strip in STRIPS:
		var texture := UiArt.texture("controls", strip)
		_check(texture != null, "strip %s loads" % strip)
		if texture:
			_check(texture.get_size() == Vector2(STRIPS[strip].x * 5, STRIPS[strip].y), "strip %s has 5 state frames" % strip)
	for id: String in ["bleed", "blight", "stun", "mark", "weaken", "blind", "guard", "taunt"]:
		for table: String in ["status", "status_cb"]:
			var glyph := UiArt.texture(table, id)
			_check(glyph != null and glyph.get_size() == Vector2(24, 24), "%s/%s is a 12x12 detail glyph" % [table, id])
		_check(UiArt.texture("status", id) != UiArt.texture("status_cb", id), "%s has a distinct accessible glyph" % id)
	for id: String in ["common", "uncommon", "rare", "story"]:
		_check(UiArt.texture("status", id).get_size() == Vector2(16, 16), "%s uses an 8x8 detail glyph" % id)
	for table: String in ["title", "loading"]:
		for key: String in UiArt.table(table):
			_check(UiArt.texture(table, key) != null, "%s/%s is imported" % [table, key])
	for key: String in ["under", "mask", "glass"]:
		_check(UiArt.texture("vial", key).get_size() == Vector2(84, 34), "The vial has a registered " + key + " layer")
	var icon := UiArt.texture("title", "icon")
	_check(icon != null and icon.get_size() == Vector2(64, 64), "the logo icon is 64x64")

	var theme: Theme = load("res://assets/ui/ui_kit_theme.tres")
	_check(theme != null, "ui_kit_theme.tres loads")
	if theme:
		for type in STYLES:
			for item in STYLES[type]:
				var box := theme.get_stylebox(item, type)
				var tex := box as StyleBoxTexture
				_check(tex != null and tex.texture != null, "%s/%s is a kit StyleBoxTexture" % [type, item])
				if tex and tex.texture:
					var r := tex.region_rect
					_check(r.size.x > 0 and r.end.x <= tex.texture.get_width() and r.end.y <= tex.texture.get_height(),
						"%s/%s region lies inside its strip" % [type, item])
					_check(tex.texture.resource_path.begins_with(UiArt.ROOT + "ui/controls/"), "%s/%s uses the Phase 6.5 kit" % [type, item])
					if item in ["focus", "tab_focus", "cursor"]:
						_check(not tex.draw_center, "%s/%s is an overlay (centre not drawn)" % [type, item])
		for type in ICONS:
			for item in ICONS[type]:
				var atlas := theme.get_icon(item, type) as AtlasTexture
				_check(atlas != null and atlas.atlas != null, "%s icon %s is a kit frame" % [type, item])
		# the five Button states use five different frames of the button strip
		var xs := {}
		for item in ["normal", "hover", "pressed", "focus", "disabled"]:
			xs[(theme.get_stylebox(item, "Button") as StyleBoxTexture).region_rect.position.x] = true
		_check(xs.size() == 5, "Button states map to 5 distinct frames")
		_check(theme.default_font == preload("res://assets/fonts/body_readable.tres") and theme.default_font_size == 13,
			"kit uses the 13 px readable body font")

	var backdrop: TitleBackdrop = (load("res://scenes/ui/title_backdrop.tscn") as PackedScene).instantiate()
	root.add_child(backdrop)
	await process_frame
	_check(backdrop.sea.sprite_frames.get_frame_count(&"default") == 4, "the sea has 4 frames")
	_check(backdrop.sea.is_playing(), "the sea animates")
	_check((backdrop.dust.material as CanvasItemMaterial).particles_animation, "dust picks frames from the dust sheet")
	_check(backdrop.shards.autoscroll != Vector2.ZERO and backdrop.shards.repeat_size.x == TitleBackdrop.SIZE.x, "shards drift and wrap")
	var start: float = (backdrop.shards.get_child(0) as Node2D).global_position.x
	await create_timer(0.5).timeout
	_check((backdrop.shards.get_child(0) as Node2D).global_position.x < start, "the shard layer moves on screen")
	_check(backdrop.get_node_or_null("Logo/Emblem") != null and backdrop.get_node_or_null("Logo/Title") != null, "the logo sits on the key art")

	if failures.is_empty():
		print("ui_kit_test: PASS")
		quit(0)
	else:
		for failure in failures:
			push_error("ui_kit_test: FAIL " + failure)
		quit(1)


func _check(ok: bool, what: String) -> void:
	if not ok:
		failures.append(what)
