class_name StatusDef extends Resource
@export var id: String
@export var kinds: Array[String] = []
@export var stack_policy: String
@export var max_stacks: int = -999999
@export var duration_unit: String
@export var duration_value: int = -999999
@export var tick_phase: String
@export var tick_damage_per_stack: int = -999999
@export var skip_turn: int = -999999
@export var modifiers: Array[StatModifier] = []
@export var resist: String
