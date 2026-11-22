extends Node2D
# E-06 mood piece (issue #21). Disposable prototype; all placeholder art is generated here at runtime.
# Keys: 1-4 = Bright/Dim/Dark/Pitch, arrows = move the 16x24 character.
# User args (after `--`):
#   --state=bright|dim|dark|pitch   start in this light state
#   --capture=<file.png>            save the 640x360 frame after warm-up, then quit
#   --bench=<file.csv>              70 s scripted run: camera moves, state cycles every 5 s, every frame time logged

const TILE := 16
const ROOM := Vector2i(52, 30)  # tiles; larger than the 40x22.5-tile view so the camera scrolls
const STATES := ["bright", "dim", "dark", "pitch"]
# ambient (CanvasModulate), lantern radius px, lantern energy, flicker amount, fog density
const LIGHT := {
	"bright": [Color(0.20, 0.19, 0.24), 176.0, 1.25, 0.03, 0.14],
	"dim": [Color(0.11, 0.10, 0.14), 128.0, 1.10, 0.05, 0.20],
	"dark": [Color(0.055, 0.05, 0.075), 88.0, 1.0, 0.08, 0.26],
	"pitch": [Color(0.02, 0.018, 0.03), 52.0, 0.9, 0.14, 0.32],
}
const BENCH_SECONDS := 70.0
const STATE_SECONDS := 5.0
const CENTER := Vector2(416, 250)

var state := "dim"
var ambient: CanvasModulate
var lantern: PointLight2D
var brazier_light: PointLight2D
var fog_mat: ShaderMaterial
var player: Sprite2D
var label: Label
var radius := 128.0
var energy := 1.0
var flicker := 0.05
var rng := RandomNumberGenerator.new()
var bench_path := ""
var capture_path := ""
var t0_us := 0
var last_us := 0
var rows := PackedStringArray()


func _ready() -> void:
	rng.seed = 6  # fixed seed: identical room and art on every run
	for a in OS.get_cmdline_user_args():
		if a.begins_with("--state="):
			state = a.trim_prefix("--state=")
		elif a.begins_with("--capture="):
			capture_path = a.trim_prefix("--capture=")
		elif a.begins_with("--bench="):
			bench_path = a.trim_prefix("--bench=")
	assert(state in STATES, "unknown --state")
	Engine.max_fps = 0
	DisplayServer.window_set_vsync_mode(DisplayServer.VSYNC_DISABLED)
	_build()
	_set_state(state)
	if capture_path != "":
		for i in 90:  # let particles, fog and flicker settle
			await get_tree().process_frame
		var err := get_viewport().get_texture().get_image().save_png(capture_path)
		print("capture %s -> %s (err %d)" % [state, capture_path, err])
		get_tree().quit(err)
	if bench_path != "":
		t0_us = Time.get_ticks_usec()
		last_us = t0_us


func _build() -> void:
	ambient = CanvasModulate.new()
	add_child(ambient)

	var map := TileMapLayer.new()
	map.tile_set = _make_tileset()
	add_child(map)
	for y in ROOM.y:
		for x in ROOM.x:
			var wall := x == 0 or y < 2 or x == ROOM.x - 1 or y == ROOM.y - 1
			wall = wall or (Rect2i(14, 8, 2, 2).has_point(Vector2i(x, y))) or (Rect2i(36, 8, 2, 2).has_point(Vector2i(x, y)))
			wall = wall or (Rect2i(14, 20, 2, 2).has_point(Vector2i(x, y))) or (Rect2i(36, 20, 2, 2).has_point(Vector2i(x, y)))
			wall = wall or (y == 13 and x >= 3 and x <= 8)  # a broken inner wall to throw long shadows
			wall = wall or Vector2i(x, y) == Vector2i(26, 14)  # pillar at the bench orbit centre: shadows sweep as the lantern circles
			var floor_tile := 0 if rng.randf() < 0.7 else (1 if rng.randf() < 0.6 else 3)
			map.set_cell(Vector2i(x, y), 0, Vector2i(2 if wall else floor_tile, 0))

	var units := Node2D.new()
	units.y_sort_enabled = true
	add_child(units)
	# exploration scale 16x24
	player = _unit(units, _figure(16, 24, false), Vector2(370, 236))
	_unit(units, _figure(16, 24, true), Vector2(476, 206))
	# staged combat scale 32x48: party left, enemy right (GDD §10)
	_unit(units, _figure(32, 48, false), Vector2(330, 280))
	_unit(units, _figure(32, 48, true), Vector2(490, 280))
	var brazier := _unit(units, _brazier(), Vector2(420, 184))

	lantern = PointLight2D.new()
	lantern.texture = _radial()
	lantern.color = Color(1.0, 0.86, 0.62)
	lantern.shadow_enabled = true
	lantern.shadow_filter = Light2D.SHADOW_FILTER_NONE  # hard-edged shadows read as pixel art
	lantern.position = Vector2(5, -10)
	player.add_child(lantern)

	brazier_light = PointLight2D.new()
	brazier_light.texture = lantern.texture
	brazier_light.color = Color(1.0, 0.5, 0.2)
	brazier_light.texture_scale = 120.0 / 128.0
	brazier_light.shadow_enabled = true
	brazier_light.shadow_filter = Light2D.SHADOW_FILTER_NONE
	brazier_light.position = Vector2(0, -8)
	brazier.add_child(brazier_light)

	var fog := ColorRect.new()
	fog.size = Vector2(ROOM * TILE)
	fog.z_index = 10
	fog.mouse_filter = Control.MOUSE_FILTER_IGNORE
	fog_mat = ShaderMaterial.new()
	fog_mat.shader = load("res://fog.gdshader")
	fog.material = fog_mat
	add_child(fog)

	# pale "luna dust" motes over the whole room, self-lit
	_particles(Vector2(ROOM * TILE) / 2, Vector3(ROOM.x * 8, ROOM.y * 8, 0), 160, 8.0, Vector3(0, -1, 0), 4.0, Color(0.75, 0.85, 1.0, 0.7))
	# brazier embers
	_particles(Vector2(420, 172), Vector3(4, 1, 0), 40, 1.6, Vector3(0, -1, 0), 26.0, Color(1.0, 0.55, 0.2, 1.0))

	var cam := Camera2D.new()
	cam.limit_left = 0
	cam.limit_top = 0
	cam.limit_right = ROOM.x * TILE
	cam.limit_bottom = ROOM.y * TILE
	player.add_child(cam)

	var hud := CanvasLayer.new()
	label = Label.new()
	label.position = Vector2(4, 2)
	label.add_theme_font_size_override("font_size", 8)
	hud.add_child(label)
	add_child(hud)


func _set_state(s: String) -> void:
	state = s
	var p: Array = LIGHT[s]
	ambient.color = p[0]
	radius = p[1]
	energy = p[2]
	flicker = p[3]
	fog_mat.set_shader_parameter("density", p[4])
	label.text = "LIGHT: %s   [1-4]" % s.to_upper()


func _process(_delta: float) -> void:
	var t := Time.get_ticks_msec() / 1000.0
	# flicker: two incommensurate sines, so it never visibly loops
	var f := 1.0 + flicker * (sin(t * 13.0) * 0.6 + sin(t * 31.7) * 0.4)
	lantern.texture_scale = radius * f / 128.0
	lantern.energy = energy * f
	brazier_light.energy = 1.1 + 0.15 * sin(t * 17.0) * sin(t * 5.3)

	if bench_path != "":
		_bench_frame()
	elif capture_path == "":
		var dir := Input.get_vector("ui_left", "ui_right", "ui_up", "ui_down")
		player.position += dir * 60.0 * _delta


func _bench_frame() -> void:
	var now := Time.get_ticks_usec()
	var elapsed := (now - t0_us) / 1e6
	if now > last_us:
		rows.append("%.6f,%.4f,%s" % [elapsed, (now - last_us) / 1000.0, state])
	last_us = now
	# slow ellipse around the room centre: continuous camera motion with all four units in view
	player.position = CENTER + Vector2(cos(elapsed * 0.5) * 90.0, sin(elapsed * 0.5) * 40.0 - 14.0)
	var want: String = STATES[int(elapsed / STATE_SECONDS) % 4]
	if want != state:
		_set_state(want)
	if elapsed >= BENCH_SECONDS:
		var fa := FileAccess.open(bench_path, FileAccess.WRITE)
		fa.store_line("# adapter=%s | vendor=%s | api=%s | method=%s | window=%s | vsync=%d | max_fps=%d | godot=%s" % [
			RenderingServer.get_video_adapter_name(), RenderingServer.get_video_adapter_vendor(),
			RenderingServer.get_video_adapter_api_version(),
			ProjectSettings.get_setting("rendering/renderer/rendering_method"),
			DisplayServer.window_get_size(), DisplayServer.window_get_vsync_mode(), Engine.max_fps,
			Engine.get_version_info().string])
		fa.store_line("t_s,frame_ms,state")
		fa.store_string("\n".join(rows) + "\n")
		fa.close()
		print("bench -> %s (%d frames)" % [bench_path, rows.size()])
		get_tree().quit()


func _unhandled_input(e: InputEvent) -> void:
	if e is InputEventKey and e.pressed and e.keycode >= KEY_1 and e.keycode <= KEY_4:
		_set_state(STATES[e.keycode - KEY_1])


func _unit(parent: Node, tex: Texture2D, pos: Vector2) -> Sprite2D:
	var s := Sprite2D.new()
	s.texture = tex
	s.offset = Vector2(0, -tex.get_height() / 2.0)  # feet on the position, for y-sort
	s.position = pos
	parent.add_child(s)
	return s


func _particles(pos: Vector2, box: Vector3, amount: int, life: float, dir: Vector3, speed: float, col: Color) -> void:
	var p := GPUParticles2D.new()
	var m := ParticleProcessMaterial.new()
	m.emission_shape = ParticleProcessMaterial.EMISSION_SHAPE_BOX
	m.emission_box_extents = box
	m.direction = dir
	m.spread = 25.0
	m.initial_velocity_min = speed * 0.5
	m.initial_velocity_max = speed
	m.gravity = Vector3.ZERO
	m.color = col
	var fade := Gradient.new()
	fade.set_color(0, Color(1, 1, 1, 0))
	fade.set_color(1, Color(1, 1, 1, 0))
	fade.add_point(0.2, Color.WHITE)
	fade.add_point(0.8, Color.WHITE)
	var ramp := GradientTexture1D.new()
	ramp.gradient = fade
	m.color_ramp = ramp
	p.process_material = m
	var img := Image.create(1, 1, false, Image.FORMAT_RGBA8)
	img.fill(Color.WHITE)
	p.texture = ImageTexture.create_from_image(img)
	p.amount = amount
	p.lifetime = life
	p.preprocess = life
	p.position = pos
	p.z_index = 11
	p.visibility_rect = Rect2(-box.x - 64, -box.y - 64, box.x * 2 + 128, box.y * 2 + 128)
	var unshaded := CanvasItemMaterial.new()
	unshaded.light_mode = CanvasItemMaterial.LIGHT_MODE_UNSHADED
	p.material = unshaded
	add_child(p)


func _radial() -> GradientTexture2D:
	var g := Gradient.new()
	g.set_color(0, Color.WHITE)
	g.set_color(1, Color(1, 1, 1, 0))
	g.add_point(0.55, Color(1, 1, 1, 0.55))
	var t := GradientTexture2D.new()
	t.gradient = g
	t.width = 256
	t.height = 256
	t.fill = GradientTexture2D.FILL_RADIAL
	t.fill_from = Vector2(0.5, 0.5)
	t.fill_to = Vector2(1.0, 0.5)
	return t


# --- placeholder art (self-made, procedural) ---

func _make_tileset() -> TileSet:
	var img := Image.create(TILE * 4, TILE, false, Image.FORMAT_RGBA8)
	for i in 4:
		for y in TILE:
			for x in TILE:
				img.set_pixel(i * TILE + x, y, _tile_pixel(i, x, y))
	var ts := TileSet.new()
	ts.tile_size = Vector2i(TILE, TILE)
	ts.add_occlusion_layer()
	var src := TileSetAtlasSource.new()
	src.texture = ImageTexture.create_from_image(img)
	src.texture_region_size = Vector2i(TILE, TILE)
	ts.add_source(src, 0)
	for i in 4:
		src.create_tile(Vector2i(i, 0))
	var occ := OccluderPolygon2D.new()
	occ.polygon = PackedVector2Array([Vector2(-8, -8), Vector2(8, -8), Vector2(8, 8), Vector2(-8, 8)])
	var wall := src.get_tile_data(Vector2i(2, 0), 0)
	wall.set_occluder_polygons_count(0, 1)
	wall.set_occluder_polygon(0, 0, occ)
	return ts


func _tile_pixel(i: int, x: int, y: int) -> Color:
	var n := rng.randf() * 0.05
	if i == 2:  # wall, 3/4 view: lit top face over a darker brick front
		if y < 5:
			return Color(0.36, 0.34, 0.40).lightened(n)
		var mortar := y == 5 or y == 10 or (x == (0 if y < 10 else 8))
		return Color(0.12, 0.11, 0.14) if mortar else Color(0.24, 0.22, 0.27).darkened(n)
	# floors: flagstones with seams; 1 = cracked, 3 = dusty
	var seam := x == 0 or y == 0 or (y == 8 and x < 9) or (x == 9 and y > 8)
	var c := Color(0.20, 0.19, 0.22).lightened(n)
	if seam:
		c = Color(0.11, 0.10, 0.12)
	if i == 1 and (x == y or x == y + 1) and x > 3 and x < 12:
		c = Color(0.08, 0.07, 0.09)
	if i == 3 and rng.randf() < 0.12:
		c = Color(0.42, 0.44, 0.50)
	return c


func _figure(w: int, h: int, enemy: bool) -> ImageTexture:
	var s := w / 16.0  # 1 at 16x24, 2 at 32x48: shapes defined on a 16x24 grid, drawn at full resolution
	var img := Image.create(w, h, false, Image.FORMAT_RGBA8)
	var skin := Color(0.85, 0.70, 0.58)
	var cloak := Color(0.30, 0.36, 0.52)
	if enemy:
		skin = Color(0.62, 0.68, 0.58)
		cloak = Color(0.40, 0.33, 0.30)
	for py in h:
		for px in w:
			var x := (px + 0.5) / s
			var y := (py + 0.5) / s
			var c := Color(0, 0, 0, 0)
			if enemy:
				if _ell(x, y, 8, 15, 6, 6.5):
					c = cloak
				if _ell(x, y, 8, 8, 4, 3.6):
					c = skin
				if y > 20 and (abs(x - 5) < 1.4 or abs(x - 11) < 1.4):
					c = cloak.darkened(0.4)
				if y > 13 and y < 18 and (abs(x - 1.8) < 1.0 or abs(x - 14.2) < 1.0):
					c = skin.darkened(0.2)  # claws
				if abs(y - 8) < 0.9 and (abs(x - 6.3) < 0.8 or abs(x - 9.7) < 0.8):
					c = Color(1.0, 0.25, 0.15)  # eyes
			else:
				if y > 19 and (abs(x - 6) < 1.3 or abs(x - 10) < 1.3):
					c = Color(0.18, 0.15, 0.14)
				var hw := 2.5 + (y - 9.0) * 0.35
				if y >= 9 and y <= 20 and abs(x - 8) < hw:
					c = cloak
				if _ell(x, y, 8, 6, 4.2, 4.2):
					c = cloak.darkened(0.25)  # hood
				if _ell(x, y, 8, 6.6, 2.6, 2.6):
					c = skin
				if abs(y - 6.5) < 0.6 and (abs(x - 7) < 0.5 or abs(x - 9.2) < 0.5):
					c = Color(0.1, 0.08, 0.1)
				if x > 12 and x < 15 and y > 13 and y < 17:
					c = Color(1.0, 0.82, 0.4)  # lantern
			if c.a > 0 and x > 8.5 and c != Color(1.0, 0.82, 0.4) and c != Color(1.0, 0.25, 0.15):
				c = c.darkened(0.22)  # light from the left
			if s >= 2 and c == cloak and int(py) % 6 == 0 and int(px) % 3 == 0:
				c = cloak.lightened(0.12)  # extra fold detail only the 32x48 sprite has room for
			img.set_pixel(px, py, c)
	_outline(img)
	return ImageTexture.create_from_image(img)


func _brazier() -> ImageTexture:
	var img := Image.create(16, 16, false, Image.FORMAT_RGBA8)
	for y in 16:
		for x in 16:
			var c := Color(0, 0, 0, 0)
			if y >= 6 and y <= 9 and x >= 2 and x <= 13:
				c = Color(0.30, 0.27, 0.25)
			if y > 9 and (x == 4 or x == 11 or (y == 15 and x > 3 and x < 12)):
				c = Color(0.22, 0.20, 0.19)
			if y < 6 and abs(x - 7.5) < (6 - y) * 0.9:
				c = Color(1.0, 0.6 + y * 0.05, 0.2)
			img.set_pixel(x, y, c)
	_outline(img)
	return ImageTexture.create_from_image(img)


func _ell(x: float, y: float, cx: float, cy: float, rx: float, ry: float) -> bool:
	return pow((x - cx) / rx, 2) + pow((y - cy) / ry, 2) <= 1.0


func _outline(img: Image) -> void:
	var src := img.duplicate()
	for y in img.get_height():
		for x in img.get_width():
			if src.get_pixel(x, y).a > 0:
				continue
			for d in [Vector2i(1, 0), Vector2i(-1, 0), Vector2i(0, 1), Vector2i(0, -1)]:
				var q: Vector2i = Vector2i(x, y) + d
				if q.x >= 0 and q.y >= 0 and q.x < img.get_width() and q.y < img.get_height() and src.get_pixel(q.x, q.y).a > 0:
					img.set_pixel(x, y, Color(0.04, 0.03, 0.05))
					break
