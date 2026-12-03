extends SceneTree
## Consumes the authority replies and phase events exported by CantoEnemiesTest.

const SCENE := preload("res://scenes/ranked_combat.tscn")
const STAGES := {
	"canto1:root_mother": "boss_ossuary_well",
	"canto1:moonwatch_beast": "boss_moonwatch",
	"canto1:tide_eye_matriarch": "boss_tide_matriarch",
	"canto1:tidewarden": "boss_tidewarden_grotto",
}


func _initialize() -> void:
	_run.call_deferred()


func _run() -> void:
	var args := OS.get_cmdline_user_args()
	if args.size() < 2 or args.size() > 3:
		_fail("Provide the exported Canto I boss cases, v2 schema and optional capture directory.")
		return
	var capture := args.size() == 3
	if capture and (DisplayServer.get_name() == "headless" or not DirAccess.dir_exists_absolute(args[2])):
		_fail("Captures require a rendering driver and an existing output directory.")
		return
	if capture:
		root.size = Vector2i(640, 360)
	var wire := WireContract.load_from(args[1])
	var cases: Variant = JSON.parse_string(FileAccess.get_file_as_string(args[0]))
	if wire == null or not cases is Array or cases.size() != STAGES.size():
		_fail("Boss cases or schema could not be read.")
		return
	var seen := {}
	for item: Dictionary in cases:
		var boss: String = item["boss"]
		var response: Dictionary = item["response"]
		if seen.has(boss) or not STAGES.has(boss) or not wire.valid_response(response):
			_fail("Unknown, repeated or invalid authority reply for " + boss)
			return
		seen[boss] = true
		var view: Dictionary = response["view"]
		var scene := SCENE.instantiate()
		root.add_child(scene)
		await process_frame
		if not scene.call("_prepare_arena", view):
			_fail("Authority view failed to prepare gameplay for " + boss)
			return
		var stage: String = STAGES[boss]
		var arena := scene.get_node("Arena") as RankedArena
		var background := arena.get_node_or_null(stage)
		if background == null or not RuinsArt.COMBAT_LAYERS.all(func(layer: String) -> bool: return background.has_node(layer)) \
				or not background.has_node("BossEnvironment"):
			_fail("Gameplay did not select the four-layer arena for " + boss)
			return
		for name: String in RuinsArt.COMBAT_LAYERS:
			var layer := background.get_node(name) as Sprite2D
			if layer.texture == null or layer.texture.get_size() != Vector2(640, 272):
				_fail("Wrong arena layer for " + boss)
				return
		arena.set_lighting(view["light"], 1.0)
		var event: Dictionary = item["transition"]
		var actor := arena.sprites().get(event["actor_id"]) as AnimatedSprite2D
		var art := PlaceholderArt.enemy_frames(boss, true)
		if actor == null or art == null or actor.sprite_frames != art:
			_fail("Authority actor failed to resolve sprite by type for " + boss)
			return
		var knight := arena.sprites().get("knight_1") as AnimatedSprite2D
		if knight == null:
			_fail("Missing the front-rank Knight for " + boss)
			return
		var initial_scale := actor.scale
		var feedback := arena.get_node("Feedback") as CombatFeedback
		if capture:
			(scene.get_node("UI") as CanvasLayer).hide()
		feedback.set_closeups_enabled(false)
		var timeline := feedback._show_action(event)
		var clip := StringName(str(event["skill_id"]).trim_prefix("canto1:"))
		if timeline == null or actor.animation != clip or art.get_frame_count(clip) != 16:
			_fail("Authority action did not play sixteen transition keys for " + boss)
			return
		timeline.kill()
		if capture:
			actor.pause()
			actor.set_frame_and_progress(8, 0.0)
		var shadow := actor.get_node_or_null("GroundShadow") as Sprite2D
		if shadow == null or shadow.texture != art.get_frame_texture(actor.animation, actor.frame):
			_fail("Boss shadow must project its current phase frame for " + boss)
			return
		if capture:
			await RenderingServer.frame_post_draw
			if root.get_texture().get_image().save_png(args[2].path_join(stage + ".png")) != OK:
				_fail("Could not save the transition for " + boss)
				return
		feedback._apply_pose(event)
		if actor.animation != CantoBossArt.idle(2):
			_fail("Boss did not settle into its second-phase idle for " + boss)
			return
		var attacks: Array = {
			"canto1:root_mother": ["root_mother_entangle", "root_mother_corpse_pull", "root_mother_canopy"],
			"canto1:moonwatch_beast": ["moonwatch_beast_maul_chained", "moonwatch_beast_pounce", "moonwatch_beast_crescent"],
			"canto1:tide_eye_matriarch": ["tide_eye_matriarch_bite", "tide_eye_matriarch_fin", "tide_eye_matriarch_shell_ram"],
			"canto1:tidewarden": ["tidewarden_undertow", "tidewarden_current", "tidewarden_judgment"],
		}[boss]
		var final_size := Vector2(CharacterArt.silhouette(art.get_frame_texture(CantoBossArt.idle(3), 0)).size)
		for phase in range(1, 4):
			var size := Vector2(CharacterArt.silhouette(art.get_frame_texture(CantoBossArt.idle(phase), 0)).size)
			for fighter: Dictionary in view["combatants"]:
				if fighter["id"] == event["actor_id"]:
					fighter["boss_phase"] = phase
			arena.present(view)
			var arena_size := size * actor.scale
			var gap := actor.global_position.x - arena_size.x * 0.5 - knight.global_position.x
			var arena_limit := CantoBossArt.ARENA_BOSS_BOUNDS * CharacterArt.COMBAT_SCALE + Vector2(0.01, 0.01)
			if actor.animation != CantoBossArt.idle(phase) or not actor.scale.is_equal_approx(initial_scale) \
					or arena_size.x > arena_limit.x or arena_size.y > arena_limit.y or gap < 45.0:
				_fail("Phase %d uses incorrect arena framing for %s" % [phase, boss])
				return
			var strike := {"type": "action_resolved", "actor_id": event["actor_id"], "target_id": "knight_1",
				"skill_id": "canto1:" + attacks[phase - 1], "result": "hit", "hp_delta": -7}
			feedback.set_closeups_enabled(true)
			var authored_attack := feedback._show_action(strike)
			var closeup_size := final_size * feedback._closeup_actor.scale
			var closeup_limit := CantoBossArt.CLOSEUP_BOSS_BOUNDS * CharacterArt.COMBAT_SCALE + Vector2(0.01, 0.01)
			if authored_attack == null or not feedback._director.layer.visible or feedback._boss_fx.size() != 2 \
					or feedback._boss_fx[1].get_parent() != feedback._closeup_root \
					or closeup_size.x > closeup_limit.x or closeup_size.y > closeup_limit.y:
				_fail("Phase %d uses incorrect close-up framing for %s" % [phase, boss])
				return
			authored_attack.kill()
			feedback._apply_pose(strike)
			feedback.set_closeups_enabled(false)
			var tactical_attack := feedback._show_action(strike)
			if tactical_attack == null or feedback._director.layer.visible or feedback._boss_fx.size() != 2 \
					or feedback._boss_fx[1].get_parent() != feedback:
				_fail("Disabling close-ups did not restore the tactical attack for " + boss)
				return
			tactical_attack.kill()
			feedback._apply_pose(strike)
		root.remove_child(scene)
		scene.queue_free()
		print("PASS ", boss, " uses ", stage, ", fits all three phases in the arena and close-up, and plays ", event["skill_id"])
	quit()


func _fail(message: String) -> void:
	push_error(message)
	quit(1)
