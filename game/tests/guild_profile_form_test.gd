extends SceneTree

const FORM := preload("res://src/ui/guild_profile_form.gd")


class AccountSession extends RemoteSession:
	var calls: Array = []
	var current := {"status": 200, "response": {"named": false}}
	var saved := {"status": 409, "response": {"code": "guild_name_taken"}}

	func _init() -> void:
		super("http://127.0.0.1", "")

	func is_logged_in() -> bool:
		return true

	func call_api(method: int, path: String, body: Variant = null, _extra_header: String = "") -> Dictionary:
		calls.append([method, path, body])
		return current if method == HTTPClient.METHOD_GET else saved


func _initialize() -> void:
	_check_form.call_deferred()


func _check_form() -> void:
	var account := AccountSession.new()
	var form := FORM.new()
	root.add_child(account)
	root.add_child(form)
	var completions: Array[Dictionary] = []
	form.named.connect(func(profile: Dictionary) -> void: completions.append(profile))
	await form.open(account)
	if not completions.is_empty() or form._emblem.item_count != 9:
		_fail("Opening an unnamed profile must show the nine existing emblems")
		return
	form._name.text = "Hội Mây"
	form._emblem.select(1)
	await form._save_profile()
	if not completions.is_empty() or form._notice.text != "ui.guild.taken":
		_fail("A rejected name cannot complete naming")
		return
	var wanted := {"name": "Hội Mây", "emblem": "aeloria"}
	if account.calls[1] != [HTTPClient.METHOD_PUT, "/sanctuary/guild", wanted]:
		_fail("The form must pass the account's proposed name and existing emblem ID")
		return
	var accepted := wanted.merged({"named": true})
	account.saved = {"status": 200, "response": accepted}
	await form._save_profile()
	if completions.size() != 1 or completions[0] != accepted:
		_fail("Only the persisted profile completes T15")
		return
	account.current = account.saved
	await form.open(account)
	if completions.size() != 2 or completions[1] != accepted:
		_fail("The form must restore the persisted profile on return")
		return
	print("PASS guild profile form: nine faction swatches, rejected save, accepted name and persisted restore")
	quit(0)


func _fail(reason: String) -> void:
	push_error(reason)
	quit(1)
