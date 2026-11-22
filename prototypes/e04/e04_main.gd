## E-04 playable scene for the human feel rating (#19 criterion c). Same rules, player and stage as the tests.
## Keys: SPACE or left click = attack, S = skip the running replay, F = 4x on/off, E = effects on/off,
## K = always skip, R = new battle (next seed). Optional: -- --seed=N, -- --capture=<dir> (writes 3 PNGs, quits).
extends Node

const Rules := preload("res://e04_rules.gd")
const Stage := preload("res://e04_stage.gd")
const Player := preload("res://e04_player.gd")

var battle_seed := 1
var fast := false
var effects := true
var always_skip := false
var rules: RefCounted
var stage: Node2D
var player: RefCounted
var hud: Label
var _capture_dir := ""
var _shots := {}


func _ready() -> void:
	for a in OS.get_cmdline_user_args():
		if a.begins_with("--seed="):
			battle_seed = int(a.get_slice("=", 1))
		elif a.begins_with("--capture="):
			_capture_dir = a.get_slice("=", 1)
	var layer := CanvasLayer.new()  # the HUD does not shake with the camera
	add_child(layer)
	hud = Label.new()
	hud.position = Vector2(8, 6)
	hud.add_theme_font_size_override("font_size", 10)
	layer.add_child(hud)
	_new_battle()
	if _capture_dir != "":
		_auto_capture()


func _new_battle() -> void:
	if stage:
		stage.queue_free()
	rules = Rules.new(battle_seed)
	stage = Stage.new()
	add_child(stage)
	stage.setup(rules.state.units.duplicate(true))
	stage.vfx.randomize()  # presentation randomness is deliberately unseeded here; outcomes do not depend on it
	stage.cue.connect(_on_cue)
	player = Player.new(stage)
	_apply()


func _apply() -> void:
	stage.speed = 4.0 if fast else 1.0
	stage.effects = effects
	stage.skip = always_skip
	hud.text = ("E-04 feel test   seed %d   attacks %d%s\n" % [battle_seed, rules.state.attacks,
			"   (battle over: R for a new one)" if rules.state.ended and not player.busy else ""]) \
		+ "SPACE/click attack   S skip   F 4x [%s]   E effects [%s]   K always skip [%s]   R new battle" % [
			"on" if fast else "off", "on" if effects else "off", "on" if always_skip else "off"]


func _unhandled_input(ev: InputEvent) -> void:
	if ev is InputEventMouseButton and ev.pressed and ev.button_index == MOUSE_BUTTON_LEFT:
		_attack()
	if not (ev is InputEventKey and ev.pressed and not ev.echo):
		return
	match ev.keycode:
		KEY_SPACE, KEY_ENTER:
			_attack()
		KEY_S:
			if player.busy:
				stage.skip_now()
		KEY_F:
			fast = not fast
		KEY_E:
			effects = not effects
		KEY_K:
			always_skip = not always_skip
		KEY_R:
			if not player.busy:
				battle_seed += 1
				_new_battle()
	if not player.busy:
		_apply()


func _attack() -> void:
	if player.busy or rules.state.ended:
		return
	var events: Array = rules.attack()
	_apply()
	await player.play(events)
	_apply()  # also clears a one-replay skip


func _auto_capture() -> void:
	DirAccess.make_dir_recursive_absolute(_capture_dir)
	while not rules.state.ended:
		await _attack()
	await get_tree().create_timer(0.6).timeout
	get_tree().quit()


func _on_cue(name: String) -> void:
	if _capture_dir == "" or _shots.has(name):
		return
	_shots[name] = true
	for i in {"hit": 6, "death": 24, "victory": 30}[name]:
		await get_tree().process_frame
	await RenderingServer.frame_post_draw
	get_viewport().get_texture().get_image().save_png(_capture_dir.path_join("e04-%s.png" % name))
