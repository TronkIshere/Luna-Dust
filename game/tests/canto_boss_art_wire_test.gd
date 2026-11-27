extends SceneTree
## Consumes the authority replies and phase events exported by CantoEnemiesTest.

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
		var stage := RuinsArt.combat_id("hall", view["combatants"])
		var arena := RankedArena.new()
		root.add_child(arena)
		arena.set_ruins_stage(stage)
		arena.set_lighting(view["light"], 1.0)
		if stage != STAGES[boss] or arena.present(view) != OK:
			_fail("Authority view failed to select the stage for " + boss)
			return
		var event: Dictionary = item["transition"]
		var actor := arena.sprites().get(event["actor_id"]) as AnimatedSprite2D
		var art := PhaseArt.frames(boss, "enemies", true)
		if actor == null or art == null or actor.sprite_frames != art:
			_fail("Authority actor failed to resolve sprite by type for " + boss)
			return
		var feedback := CombatFeedback.new()
		arena.add_child(feedback)
		var queue := PresentationQueue.new()
		arena.add_child(queue)
		if feedback.attach(queue, arena.sprites(), null) != OK:
			_fail("Could not attach combat feedback for " + boss)
			return
		feedback.set_closeups_enabled(false)
		var timeline := feedback._show_action(event)
		if timeline == null or actor.animation != &"phase_change" or art.get_frame_count(&"phase_change") != 4:
			_fail("Authority action did not play four transition frames for " + boss)
			return
		timeline.kill()
		if capture:
			actor.pause()
			actor.set_frame_and_progress(2, 0.0)
			await RenderingServer.frame_post_draw
			if root.get_texture().get_image().save_png(args[2].path_join(stage + ".png")) != OK:
				_fail("Could not save the transition for " + boss)
				return
		root.remove_child(arena)
		arena.queue_free()
		print("PASS ", boss, " uses ", stage, " and plays ", event["skill_id"])
	quit()


func _fail(message: String) -> void:
	push_error(message)
	quit(1)
