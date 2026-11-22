extends Node
# Godot-only baseline: same window and label as A and B, no rules, no Java. Writes the ready file once playable.

func _ready() -> void:
	$Label.text = "baseline ready"
	var args := OS.get_cmdline_user_args()
	for a in args:
		if a.begins_with("--ready-file="):
			var f := FileAccess.open(a.trim_prefix("--ready-file="), FileAccess.WRITE)
			f.store_string(str(Time.get_ticks_msec()))
			f.close()
	if "--quit" in args:
		get_tree().quit()
