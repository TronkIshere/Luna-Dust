class_name SettingsBus
extends RefCounted
## The settings change signal (#299). One instance lives in Engine metadata (GameSettings.bus) for the whole run.

signal changed(key: String, value: Variant)
