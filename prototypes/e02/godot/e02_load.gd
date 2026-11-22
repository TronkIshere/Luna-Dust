# E-02 loader: loads every definition in one format, validates it against rules.json, prints a summary
# and an optional canonical dump (one "id|field=value" line per leaf, sorted) that the Java loader compares.
# Run: godot --headless --path prototypes/e02/godot --script res://e02_load.gd -- --format=json|tres [--data=<dir>] [--dump=<file>]
#      ... -- --make-tres   (one-off: writes data/tres/** from data/json/** with ResourceSaver)
extends SceneTree

const UNSET := -999999
const KIND_OF_CLASS := {"ClassDef": "class", "SkillDef": "skill", "StatusDef": "status"}

var rules: Dictionary
var id_re := RegEx.new()
var errors: PackedStringArray = []


func _init() -> void:
	var args := {}
	for a in OS.get_cmdline_user_args():
		var kv := a.trim_prefix("--").split("=", true, 1)
		args[kv[0]] = kv[1] if kv.size() > 1 else ""
	rules = JSON.parse_string(FileAccess.get_file_as_string("res://rules.json"))
	id_re.compile(rules.id_pattern)
	var fmt: String = args.get("format", "json")
	var dir: String = args.get("data", ProjectSettings.globalize_path("res://data/" + fmt))
	var t0 := Time.get_ticks_usec()
	var defs := load_dir(dir, fmt)
	validate(defs)
	var load_ms := (Time.get_ticks_usec() - t0) / 1000.0
	if not errors.is_empty():
		for e in errors:
			print("E02 ERROR ", e)
		print("E02 FAIL format=%s errors=%d" % [fmt, errors.size()])
		quit(1)
		return
	if args.has("make-tres"):
		make_tres(defs)
	var lines := dump_lines(defs)
	var counts := {"class": 0, "skill": 0, "status": 0}
	for d in defs:
		counts[d.kind] += 1
		print("E02 DEF %s %s (%s)" % [d.kind, d.obj.id, d.file])
	var text := "\n".join(lines) + "\n"
	print("E02 OK format=%s defs=%d class=%d skill=%d status=%d lines=%d sha256=%s load_ms=%.1f" % [
		fmt, defs.size(), counts["class"], counts["skill"], counts["status"], lines.size(), text.sha256_text(), load_ms])
	if args.has("dump"):
		FileAccess.open(args.dump, FileAccess.WRITE).store_string(text)
	quit(0)


func err(file: String, field: String, msg: String) -> void:
	errors.append("%s: %s: %s" % [file, field, msg])


# Returns [{file, kind, obj}] for every *.json / *.tres under dir, found recursively (paths never matter).
func load_dir(dir: String, fmt: String) -> Array:
	var out := []
	for path in list_files(dir, "." + fmt):
		var rel := path.trim_prefix(dir).trim_prefix("/")
		var obj = load_json(path, rel) if fmt == "json" else load_tres(path, rel)
		if obj == null:
			continue
		var kind := ""
		if fmt == "tres":
			kind = obj.kind
			obj = obj.obj
		else:
			var m = id_re.search(str(obj.get("id", ""))) if obj.get("id") is String else null
			if m == null:
				err(rel, "id", "missing or not a namespaced id (%s)" % rules.id_pattern)
				continue
			kind = m.get_string(1)
		out.append({"file": rel, "kind": kind, "obj": obj})
	return out


func list_files(dir: String, ext: String) -> PackedStringArray:
	var out: PackedStringArray = []
	var da := DirAccess.open(dir)
	if da == null:
		err(dir, "-", "cannot open data directory")
		return out
	for f in da.get_files():
		if f.ends_with(ext):
			out.append(dir.path_join(f))
	for sub in da.get_directories():
		out.append_array(list_files(dir.path_join(sub), ext))
	out.sort()
	return out


func load_json(path: String, rel: String):
	var j := JSON.new()
	if j.parse(FileAccess.get_file_as_string(path)) != OK:
		err(rel, "line %d" % j.get_error_line(), "JSON parse error: " + j.get_error_message())
		return null
	if not j.data is Dictionary:
		err(rel, "-", "top level is not an object")
		return null
	return j.data


func load_tres(path: String, rel: String):
	var res := ResourceLoader.load(path, "", ResourceLoader.CACHE_MODE_IGNORE)
	if res == null or res.get_script() == null:
		err(rel, "-", "could not load as a definition Resource")
		return null
	var kind: String = KIND_OF_CLASS.get(res.get_script().get_global_name(), "")
	if kind == "":
		err(rel, "-", "unknown Resource class " + res.get_script().get_global_name())
		return null
	return {"kind": kind, "obj": res_to_dict(res)}


# Unset values (UNSET, "", []) are dropped, so a missing .tres field looks the same as a missing JSON key.
func res_to_dict(res: Resource) -> Dictionary:
	var d := {}
	for p in res.get_property_list():
		if not p.usage & PROPERTY_USAGE_SCRIPT_VARIABLE:
			continue
		var v = res.get(p.name)
		if (v is int and v == UNSET) or (v is String and v == "") or (v is Array and v.is_empty()):
			continue
		if v is Array:
			v = v.map(func(x): return res_to_dict(x) if x is Resource else x)
		d[p.name] = v
	return d


func validate(defs: Array) -> void:
	var refs := []  # [file, field, id]
	var seen := {}  # id -> file
	for d in defs:
		validate_obj(d.file, d.kind, d.obj, "", refs)
		var id = d.obj.get("id")
		if id is String:
			if seen.has(id):
				err(d.file, "id", "duplicate id %s (also defined in %s)" % [id, seen[id]])
			else:
				seen[id] = d.file
	for r in refs:
		if not seen.has(r[2]):
			err(r[0], r[1], "unknown referenced id " + r[2])


func validate_obj(file: String, kind: String, obj: Dictionary, prefix: String, refs: Array) -> void:
	var spec: Dictionary = rules.kinds[kind]
	for key in obj:
		if not spec.has(key):
			err(file, prefix + key, "unknown field")
	for field in spec:
		var s: Dictionary = spec[field]
		var path: String = prefix + field
		if not obj.has(field) or (obj[field] is Array and obj[field].is_empty()):
			if s.get("required", false):
				err(file, path, "missing required field")
			continue
		var v = obj[field]
		match s.type:
			"int":
				if not (v is int or (v is float and v == floorf(v))):
					err(file, path, "wrong type: expected int, got %s" % type_string(typeof(v)))
				elif v < s.min or v > s.max:
					err(file, path, "out of range: %d not in [%d, %d]" % [v, s.min, s.max])
			"string", "enum", "id":
				if not v is String:
					err(file, path, "wrong type: expected string, got %s" % type_string(typeof(v)))
				elif s.type == "enum" and not v in s.values:
					err(file, path, "out of range: '%s' not one of %s" % [v, s.values])
				elif s.type == "id":
					if id_re.search(v) == null:
						err(file, path, "not a namespaced id: " + v)
					elif s.has("ref"):
						refs.append([file, path, v])
			"string_list", "id_list", "object_list":
				if not v is Array:
					err(file, path, "wrong type: expected array, got %s" % type_string(typeof(v)))
					continue
				for i in v.size():
					var item = v[i]
					var ip := "%s[%d]" % [path, i]
					if s.type == "object_list":
						if item is Dictionary:
							validate_obj(file, s.item, item, ip + ".", refs)
						else:
							err(file, ip, "wrong type: expected object")
					elif not item is String:
						err(file, ip, "wrong type: expected string, got %s" % type_string(typeof(item)))
					elif s.type == "id_list":
						refs.append([file, ip, item])


func dump_lines(defs: Array) -> PackedStringArray:
	var lines: PackedStringArray = []
	for d in defs:
		flatten(d.obj.id + "|", d.obj, lines)
	lines.sort()
	return lines


func flatten(prefix: String, v, lines: PackedStringArray) -> void:
	if v is Dictionary:
		var keys: Array = v.keys()
		keys.sort()
		for k in keys:
			flatten(prefix + ("" if prefix.ends_with("|") else ".") + k, v[k], lines)
	elif v is Array:
		for i in v.size():
			flatten("%s[%d]" % [prefix, i], v[i], lines)
	elif v is float:
		lines.append("%s=%d" % [prefix, int(v)])
	else:
		lines.append("%s=%s" % [prefix, v])


func make_tres(defs: Array) -> void:
	var cls := {"class": ClassDef, "skill": SkillDef, "status": StatusDef}
	for d in defs:
		var path: String = "res://data/tres/" + d.file.get_basename() + ".tres"
		var r: Resource = build_res(cls[d.kind].new(), d.obj)
		var e := ResourceSaver.save(r, path)
		print("E02 MAKE %s -> %s (%s)" % [d.obj.id, path, error_string(e)])


func build_res(r: Resource, obj: Dictionary) -> Resource:
	for k in obj:
		var v = obj[k]
		if v is Array:
			var arr: Array = r.get(k)
			if v.size() > 0 and v[0] is Dictionary:
				var sub := EffectEntry if k == "effects" else StatModifier
				v = v.map(func(x): return build_res(sub.new(), x))
			arr.assign(v)
		elif v is float:
			r.set(k, int(v))
		else:
			r.set(k, v)
	return r
