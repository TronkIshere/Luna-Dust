class_name LaunchOptions
extends RefCounted
## Command-line options plus the ones a menu chooses for this session (#299: Online on the title screen adds
## --online=<url>, so the play scene takes the same path as `-- --online=<url>` on the command line).

const ONLINE_URL_SETTING := "luna_dust/online/url"
const ONLINE_URL_DEFAULT := "http://localhost:8080"   # local staging (docs/DEVELOPMENT_ENVIRONMENT.md)

static var extra: PackedStringArray = []


static func args() -> PackedStringArray:
	return OS.get_cmdline_user_args() + extra


static func option(prefix: String) -> String:
	for flag: String in args():
		if flag.begins_with(prefix):
			return flag.trim_prefix(prefix)
	return ""


static func online_url() -> String:
	return str(ProjectSettings.get_setting(ONLINE_URL_SETTING, ONLINE_URL_DEFAULT))
