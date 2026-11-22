class_name SkillDef extends Resource
@export var id: String
@export var class_id: String
@export var max_rank: int = -999999
@export var cost: int = -999999
@export var target_side: String
@export var target_scope: String
@export var accuracy: int = -999999
@export var crit: int = -999999
@export var damage_kind: String
@export var damage_min: int = -999999
@export var damage_max: int = -999999
@export var skill_pct: int = -999999
@export var scaling: String
@export var effects: Array[EffectEntry] = []
@export var tags: Array[String] = []
