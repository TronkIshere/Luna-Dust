class_name HostedQuestBoard
extends RefCounted

const PATH := "/sanctuary/quest-board/v1"
var session: RemoteSession


func _init(transport: RemoteSession) -> void:
	session = transport


func page(kind: String, locale: String, cursor: String) -> Dictionary:
	var route := "?kind=%s&locale=%s" % [kind.uri_encode(), locale.uri_encode()]
	if not cursor.is_empty():
		route += "&cursor=" + cursor.uri_encode()
	var reply := await request(route)
	return reply.get("response", {}) if reply.get("status") == 200 else {}


func post(id: String, locale: String) -> Dictionary:
	var reply := await request("/posts/%s?locale=%s" % [id.uri_encode(), locale.uri_encode()])
	return reply.get("response", {}) if reply.get("status") == 200 else {}


func request(route: String, method := HTTPClient.METHOD_GET) -> Dictionary:
	if not is_instance_valid(session):
		return {}
	return await session.call_api(method, PATH + route)
