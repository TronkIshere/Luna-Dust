# Phase 6.5 gothic comic character references

The owner approved the exploration and combat sprite sets below. Use them together when reviewing silhouette, proportions, equipment and colour continuity. The [scale comparison](scale-comparison.png) shows the earlier approved neutral poses side by side.

| Character | Exploration | Combat | Godot resources |
|-----------|-------------|--------|-----------------|
| Knight | [8-direction walk](knight/walk.png) | [Base poses](knight/combat-poses.png) · [Six skill keyframe sets](knight/combat-skills.png) | [Map](../../../game/assets/art/characters/heroes/knight/knight_map.tres) · [Combat](../../../game/assets/art/characters/heroes/knight/knight_combat.tres) |
| The Awakened (Người Tỉnh Dậy) | [8-direction walk](awakened/walk.png) | [Base poses](awakened/combat-poses.png) · [Four prologue skill keyframe sets](awakened/combat-skills.png) | [Map](../../../game/assets/art/characters/heroes/awakened/awakened_map.tres) · [Combat](../../../game/assets/art/characters/heroes/awakened/awakened_combat.tres) |

Both Godot sets use transparent 64×64 exploration cells, four walk frames per direction, and transparent 256×256 combat cells. The scene origins are at (32, 58) and (128, 244), respectively. The shared [16-colour swatch](d54-characters-16.hex) is drawn from the project's [palette](../../palette.json).

Keep the Knight's helmet closed and the visor dark. Keep the Awakened's eyes in the hair shadow and preserve the asymmetric equipment, right-handed sword and empty vial on the left hip. The Awakened's missing cast shadow is a runtime lighting rule.

The exploration presenter uses these walk clips when the lead member is Knight or the Awakened. The combat presenter selects the skill clip by the authoritative skill ID and uses the same clip in close-ups. Knight is available in the existing ranked and expedition roster. The Awakened's clips can be exercised with projected prologue data while the prologue roster and skills are pending on the server.

See the [Phase 6.5 plan](../../../docs/planning/phases/P6_5_REFACTOR_ASSETS.md) for the remaining work.
