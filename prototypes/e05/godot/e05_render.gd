# E-05 disposable prototype (#20). Not production code.
# Headless renderer: builds Control nodes from the PRESENTED client payloads only, then dumps the label texts.
# It has no code path for distortion: the frame flag and every intent go through the same lookups (criterion (c)).
# Usage: godot --headless --path prototypes/e05/godot --script res://e05_render.gd -- --in=DIR --out=FILE
extends SceneTree

const FRAME_STYLE := {
	"normal": {"border": Color(0.45, 0.45, 0.5), "width": 1, "caption": "[frame]"},
	"fractured": {"border": Color(0.75, 0.25, 0.9), "width": 3, "caption": "[frame /\\/ fractured /\\/]"},
}
const INTENT_ICON := {"attack": "ATK", "debuff": "DBF"}
const SKILL_NAME := {
	"core:skill.rend": "Rend", "core:skill.daze": "Daze", "core:skill.brand": "Brand", "core:skill.strike": "Strike",
}
const STATUS_ICON := {"core:status.bleed": "BLD", "core:status.stun": "STN", "core:status.mark": "MRK"}
const LAST_BREATH_TAG := {true: " LAST-BREATH", false: ""}

var out := PackedStringArray()
var views := 0
var labels := 0
var payloads := 0


func _init() -> void:
	var args := {}
	for a in OS.get_cmdline_user_args():
		var kv := a.split("=", true, 1)
		args[kv[0]] = kv[1]
	var handlers := {"round_view": _render_round_view}
	var files := Array(DirAccess.get_files_at(args["--in"])).filter(func(f): return f.ends_with(".client.jsonl"))
	files.sort()
	for f in files:
		out.append("== " + f)
		for line in FileAccess.get_file_as_string(args["--in"].path_join(f)).split("\n", false):
			var msg: Dictionary = JSON.parse_string(line)
			payloads += 1
			handlers.get(msg["msg"], _skip).call(msg)
	FileAccess.open(args["--out"], FileAccess.WRITE).store_string("\n".join(out) + "\n")
	print("E05 RENDER files=%d payloads=%d views=%d labels=%d" % [files.size(), payloads, views, labels])
	quit(0)


func _skip(_msg: Dictionary) -> void:
	pass


func _label(parent: Control, text: String) -> void:
	var l := Label.new()
	l.text = text
	parent.add_child(l)
	labels += 1


func _render_round_view(v: Dictionary) -> void:
	var style: Dictionary = FRAME_STYLE[v["frame"]]
	var panel := PanelContainer.new()
	var box := StyleBoxFlat.new()
	box.border_color = style["border"]
	box.set_border_width_all(style["width"])
	panel.add_theme_stylebox_override("panel", box)
	var col := VBoxContainer.new()
	panel.add_child(col)
	_label(col, "%s round %d, viewer %s, border %dpx" % [style["caption"], v["round"], v["viewer_id"], box.border_width_top])
	for i in v["intents"]:
		_label(col, "  %s %s -> %s : %s" % [INTENT_ICON[i["intent_type"]], i["enemy_id"], i["target_id"], SKILL_NAME[i["skill_id"]]])
	for c in v["combatants"]:
		var st := PackedStringArray()
		for s in c["statuses"]:
			st.append("%s x%d (%d)" % [STATUS_ICON[s["status_id"]], s.get("stacks", 1), s["remaining"]])
		_label(col, "  %s HP %d/%d ST %d%s %s" % [c["id"], c["hp"], c["max_hp"], c["stress"], LAST_BREATH_TAG[c["last_breath"]], " ".join(st)])
	for l in col.get_children():
		out.append((l as Label).text)
	views += 1
	panel.free()
