extends Node2D
## Production scale board. Every asset is shown in native world pixels at 1×.

const FONT := preload("res://assets/fonts/body_12.tres")
@export var golden := false

const ENTRIES := [
	["Knight · H = 38.25", "actor", "knight"],
	["Awakened", "actor", "awakened"],
	["Julian", "npc", "julian"],
	["Stone arch", "structures", "portal"],
	["Patched house", "structures", "patched_house"],
	["Cliff face", "structures", "cliff_face"],
	["Table", "props", "table_broken"],
	["Chair", "existing", "chair"],
	["Barrel", "props", "barrel"],
	["Well", "props", "well"],
	["Pillar", "props", "fallen_column"],
	["Broken wall", "structures", "broken_wall"],
	["Stone · 32 px", "terrain", "flagstone"],
	["Street · 32 px", "terrain", "cobbles"],
	["Timber · 32 px", "terrain", "timber"],
]

const GOLDEN := [
	["Knight · H = 38.25", "actor", "knight"],
	["Awakened", "actor", "awakened"],
	["Julian (legacy)", "npc", "julian"],
	["Patched house", "new", "patched_house"],
	["Chapel", "new", "chapel"],
	["Trestle", "new", "trestle"],
	["Bench", "new", "bench"],
	["Market stall", "new", "market_stall"],
	["Hearth", "new", "hearth"],
	["Well", "props", "well"],
	["Bedrock · 32 px", "patch", "bedrock"],
	["Cobbles · 32 px", "patch", "street"],
	["Oak · 32 px", "patch", "oak"],
]

func _ready() -> void:
	texture_filter = CanvasItem.TEXTURE_FILTER_NEAREST
	var entries := GOLDEN if golden else ENTRIES
	for i in entries.size():
		var entry: Array = entries[i]
		var x := 64 + i % 5 * 128
		@warning_ignore("integer_division")
		var y := 123 + (i / 5) * 105
		var baseline := Line2D.new()
		baseline.width = 1
		baseline.default_color = Color("#5a5a4e")
		baseline.points = PackedVector2Array([Vector2(x - 49, y), Vector2(x + 49, y)])
		add_child(baseline)
		var sprite := Sprite2D.new()
		sprite.position = Vector2(x, y)
		var category: String = entry[1]
		match category:
			"actor":
				sprite.texture = CharacterArt.frames(entry[2], false).get_frame_texture(&"walk_S", 0)
				CharacterArt.place_sprite(sprite, sprite.texture, CharacterArt.map_extent(), 0.0)
			"npc":
				var frames := PlaceholderArt.character_map_frames(entry[2])
				if frames != null:
					sprite.texture = frames.get_frame_texture(frames.get_animation_names()[0], 0)
			"new", "patch":
				sprite.texture = CantoTerrain.texture_for(entry[2])
			"existing":
				sprite.texture = PlaceholderArt.prop_texture(entry[2], "intact")
			_:
				sprite.texture = CantoMap.module_texture(category, entry[2])
		if sprite.texture != null and category != "actor":
			if category in ["terrain", "patch"]:
				sprite.region_enabled = true
				sprite.region_rect = Rect2(0, 0, 32, 32)
				sprite.offset.y = -16
			else:
				sprite.offset.y = -floorf(sprite.texture.get_height() / 2.0)
		add_child(sprite)
		var label := Label.new()
		label.add_theme_font_override("font", FONT)
		label.add_theme_font_size_override("font_size", 12)
		label.text = entry[0]
		label.position = Vector2(x - 62, y + 5)
		label.custom_minimum_size.x = 124
		label.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
		add_child(label)
