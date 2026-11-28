class_name LocalSession
extends GameSession
## HTTP/JSON adapter for an already started Java process. Packaging owns startup.


const REQUEST_TIMEOUT_SECONDS := 5.0
var port: int
var endpoint_path: String
var contract: WireContract


func _init(loopback_port: int, request_path: String, wire_contract: WireContract = null) -> void:
	port = loopback_port
	endpoint_path = request_path
	contract = wire_contract


func exchange(envelope: Dictionary) -> Dictionary:
	return await _post(endpoint_path, envelope, contract)


func presentation(envelope: Dictionary) -> Dictionary:
	return await _post(endpoint_path + "/presentation/v1", envelope, null)


func _post(path: String, envelope: Dictionary, schema: WireContract) -> Dictionary:
	if port < 1 or port > 65535 or not path.begins_with("/"):
		return {"transport_error": "invalid_endpoint"}
	if not is_inside_tree():
		return {"transport_error": "session_not_attached"}
	if schema != null and not schema.valid_request(envelope):
		return {"transport_error": "invalid_contract_request"}

	var http := HTTPRequest.new()
	http.timeout = REQUEST_TIMEOUT_SECONDS
	http.max_redirects = 0
	add_child(http)
	var started := http.request(
		"http://127.0.0.1:%d%s" % [port, path],
		PackedStringArray(["Content-Type: application/json", "Accept: application/json"]),
		HTTPClient.METHOD_POST,
		JSON.stringify(envelope),
	)
	if started != OK:
		http.queue_free()
		return {"transport_error": "request_start_failed"}

	var result: Array = await http.request_completed
	http.queue_free()
	if result[0] != HTTPRequest.RESULT_SUCCESS:
		return {"transport_error": "request_failed"}
	var status: int = result[1]
	if not ((status >= 200 and status < 300) or (status >= 400 and status < 500)):
		return {"transport_error": "unexpected_http_status", "status": status}

	var body: PackedByteArray = result[3]
	var parsed: Variant = JSON.parse_string(body.get_string_from_utf8())
	if not parsed is Dictionary:
		return {"transport_error": "invalid_response"}
	if schema != null and not schema.valid_response(parsed):
		return {"transport_error": "incompatible_contract_response"}
	return {"response": parsed}
