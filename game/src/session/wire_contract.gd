class_name WireContract
extends RefCounted
## Checks request and response DTOs against a versioned, bundled schema.

var _definitions: Dictionary


static func load_from(path: String) -> WireContract:
	if not FileAccess.file_exists(path):
		return null
	var parsed: Variant = JSON.parse_string(FileAccess.get_file_as_string(path))
	if not parsed is Dictionary or not parsed.get("$defs") is Dictionary:
		return null
	var schema := WireContract.new()
	schema._definitions = parsed["$defs"]
	return schema


func valid_request(value: Variant) -> bool:
	return _validate(value, _definitions["request"])


func valid_response(value: Variant) -> bool:
	return _validate(value, _definitions["response"])


func _validate(value: Variant, shape: Dictionary) -> bool:
	if shape.has("$ref"):
		return _validate(value, _definitions[shape["$ref"].trim_prefix("#/$defs/")])
	if shape.has("oneOf"):
		var matches := 0
		for choice: Dictionary in shape["oneOf"]:
			if _validate(value, choice):
				matches += 1
		return matches == 1
	if shape.has("const"):
		if typeof(value) != typeof(shape["const"]) or value != shape["const"]:
			return false
	if shape.has("enum"):
		if typeof(value) != typeof(shape["enum"][0]) or value not in shape["enum"]:
			return false
	match shape.get("type", ""):
		"":
			return true
		"object":
			return value is Dictionary and _object_matches(value, shape)
		"array":
			if not value is Array:
				return false
			if value.size() < int(shape.get("minItems", 0)) or value.size() > int(shape.get("maxItems", value.size())):
				return false
			for item: Variant in value:
				if not _validate(item, shape["items"]):
					return false
			return true
		"string":
			return value is String and _string_matches(value, shape)
		"integer":
			return _integer_matches(value, shape)
		"boolean":
			return value is bool
	return false


func _object_matches(value: Dictionary, shape: Dictionary) -> bool:
	for required: String in shape["required"]:
		if not value.has(required):
			return false
	var properties: Dictionary = shape["properties"]
	for field: Variant in value:
		if shape.has("propertyNames") and not _validate(field, shape["propertyNames"]):
			return false
		var field_shape: Variant = properties.get(field, shape.get("additionalProperties"))
		if not field_shape is Dictionary or not _validate(value[field], field_shape):
			return false
	return true


func _string_matches(value: String, shape: Dictionary) -> bool:
	if value.length() < int(shape.get("minLength", 0)) or value.length() > int(shape.get("maxLength", value.length())):
		return false
	if not shape.has("pattern"):
		return true
	var pattern := RegEx.new()
	if pattern.compile(shape["pattern"]) != OK:
		return false
	var found := pattern.search(value)
	return found != null and found.get_start() == 0 and found.get_end() == value.length()


func _integer_matches(value: Variant, shape: Dictionary) -> bool:
	if not (value is int or value is float):
		return false
	if not is_finite(float(value)) or floorf(float(value)) != float(value):
		return false
	return value >= shape.get("minimum", value) and value <= shape.get("maximum", value)
