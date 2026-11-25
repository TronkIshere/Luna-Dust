class_name LoginScreen
extends VBoxContainer
## Sign-in and sign-up for the online session (#92). Shows the server's error code as a readable message.

signal logged_in

const MESSAGES := {
	"invalid_credentials": "ui.login.invalid_credentials", "locked_out": "ui.login.locked_out",
	"email_taken": "ui.login.email_taken", "invalid_request": "ui.login.invalid_request",
	"account_disabled": "ui.login.account_disabled", "unavailable": "ui.login.unavailable",
}

var session: RemoteSession
var email := LineEdit.new()
var password := LineEdit.new()
var status := Label.new()
var sign_in := Button.new()
var sign_up := Button.new()


func _init(remote: RemoteSession) -> void:
	session = remote


func _ready() -> void:
	email.placeholder_text = "ui.login.email"
	email.accessibility_name = tr("ui.login.email")
	password.placeholder_text = "ui.login.password"
	password.accessibility_name = tr("ui.login.password")
	password.secret = true
	sign_in.text = "ui.login.sign_in"
	sign_up.text = "ui.login.create_account"
	status.autowrap_mode = TextServer.AUTOWRAP_WORD
	for control in [email, password, sign_in, sign_up, status]:
		add_child(control)
	sign_in.pressed.connect(submit.bind(false))
	sign_up.pressed.connect(submit.bind(true))
	password.text_submitted.connect(func(_text: String) -> void: submit(false))


func submit(create_account: bool) -> void:
	sign_in.disabled = true
	sign_up.disabled = true
	status.text = "ui.login.connecting"
	var error := ""
	if create_account:
		error = await session.register(email.text, password.text)
	if error.is_empty():
		error = await session.login(email.text, password.text)
	sign_in.disabled = false
	sign_up.disabled = false
	if error.is_empty():
		status.text = ""
		logged_in.emit()
	else:
		status.text = MESSAGES[error] if MESSAGES.has(error) else tr("ui.error.sign_in") % error
