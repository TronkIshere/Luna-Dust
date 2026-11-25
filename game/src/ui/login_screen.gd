class_name LoginScreen
extends VBoxContainer
## Sign-in and sign-up for the online session (#92). Shows the server's error code as a readable message.

signal logged_in

const MESSAGES := {
	"invalid_credentials": "Email or password is incorrect.",
	"locked_out": "Too many attempts. Wait a few minutes and try again.",
	"email_taken": "An account with this email already exists.",
	"invalid_request": "Enter a valid email and a password of at least 12 characters.",
	"account_disabled": "This account is disabled.",
	"unavailable": "The server cannot be reached. Try again.",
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
	email.placeholder_text = "Email"
	email.accessibility_name = "Email"
	password.placeholder_text = "Password"
	password.accessibility_name = "Password"
	password.secret = true
	sign_in.text = "Sign in"
	sign_up.text = "Create account"
	status.autowrap_mode = TextServer.AUTOWRAP_WORD
	for control in [email, password, sign_in, sign_up, status]:
		add_child(control)
	sign_in.pressed.connect(submit.bind(false))
	sign_up.pressed.connect(submit.bind(true))
	password.text_submitted.connect(func(_text: String) -> void: submit(false))


func submit(create_account: bool) -> void:
	sign_in.disabled = true
	sign_up.disabled = true
	status.text = "Connecting…"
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
		status.text = MESSAGES.get(error, "Sign-in failed (%s)." % error)
