# Unset ints are -999999 so a field missing from the .tres is distinguishable from a real value (Godot omits defaults on save).
class_name ClassDef extends Resource
@export var id: String
@export var display_name: String
@export var class_hp: int = -999999
@export var attr_str: int = -999999
@export var attr_vit: int = -999999
@export var attr_dex: int = -999999
@export var attr_int: int = -999999
@export var attr_wis: int = -999999
@export var attr_lck: int = -999999
@export var skill_ids: Array[String] = []
@export var tags: Array[String] = []
