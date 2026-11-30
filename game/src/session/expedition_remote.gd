class_name ExpeditionRemote
extends GameSession
## Online expedition transport (#93, ADR-03 change note on #90): the same v2 envelopes as the local runtime, sent as
## {seq, command} to /expeditions/{id}/commands, and queries to /expeditions/queries. The seq starts from the
## server's last_seq, so a restarted client resumes where the log ends.

var remote: RemoteSession
var contract: WireContract
var _seq := -1
var quest_paper_id := ""


func _init(signed_in: RemoteSession, wire_contract: WireContract = null) -> void:
	remote = signed_in
	contract = wire_contract


func exchange(envelope: Dictionary) -> Dictionary:
	if contract != null and not contract.valid_request(envelope):
		return {"transport_error": "invalid_contract_request"}
	var result: Dictionary
	if envelope.get("type") == "query_request":
		result = await remote.call_api(HTTPClient.METHOD_POST, "/expeditions/queries", envelope)
	else:
		if _seq < 0 and not await _resync():
			return {"transport_error": "unavailable"}
		_seq += 1
		var path := "/expeditions/%s/commands" % str(envelope.get("session_id", "")).uri_encode()
		var body := {"seq": _seq, "command": envelope}
		if envelope.get("command", {}).get("type") == "start_run" and not quest_paper_id.is_empty():
			body["quest_paper_id"] = quest_paper_id
		result = await remote.call_api(HTTPClient.METHOD_POST, path, body)
		if result.get("status", 0) != 200:
			_seq = -1
		if result.get("status") == 409 and result["response"].get("code") == "seq_gap":
			_seq = -1  # another client advanced the log; resync before the next command
			return {"transport_error": "seq_gap"}
	if result.has("transport_error"):
		if envelope.get("type") != "query_request":
			_seq = -1  # unknown outcome: resync so a retry cannot skip or reuse a seq
		return result
	if result["status"] != 200:
		return {"transport_error": str(result["response"].get("code", "unexpected_http_status"))}
	if contract != null and not contract.valid_response(result["response"]):
		return {"transport_error": "incompatible_contract_response"}
	return {"response": result["response"]}


func _resync() -> bool:
	var active := await remote.call_api(HTTPClient.METHOD_GET, "/expeditions/active")
	if active.get("status") != 200:
		return false
	_seq = int(active["response"].get("last_seq", "0"))
	return true
