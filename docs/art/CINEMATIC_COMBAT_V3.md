# Cinematic Combat V3.0

V3.0 uses the existing 640×360 tactical viewport and its 640×220 combat field. Preserve pixel density, closed facial silhouettes where approved, material ramps, phase identity and the combat floor pivot. The cinematic view assembles body, shadow, weapon trail, local impact, status and HUD at runtime. The rules server owns every hit, status, position and phase change.

## Audit and reference lock

[Character and ability asset manifest](combat_v3_manifest.json) inventories all 28 combatant types from the Canto I, ranked and vertical-slice packs. Four ranked class aliases reuse the identical Canto I kits. The two summons, Dust Root and Tide-Eye, reuse combatant entries. The ranked elite encounters reuse existing ranked enemy types.

| Group | Coverage |
|---|---|
| Canto I party | 5 classes, 1 prologue protagonist, 2 companions, 43 active abilities |
| Canto I opposition | 10 ordinary enemies, 4 bosses, 40 abilities and 8 phase-two rows |
| Ranked and vertical slice | 6 combatant types with fallback art, 6 unique skills |
| Existing runtime library | 91 six-key rows, 24 shared VFX strips, 13 status icons |

The manifest binds each available phase reference to a source atlas and exact crop. It records facing, native canvas, silhouette bounds, floor pivot, portrait, supported reactions, palette guidance, clip timing, F04 and authoritative effects. Each skill has a generation brief based on its actual owner and targeting. A source reference locks identity, while the separate approval field records visual sign-off.

All 91 existing body rows contain six distinct transparent images. Fifteen contain pixels touching an edge. Review those clips at game scale for possible cropping. The automated silhouette-delta metric is an inspection aid, especially for actions whose main change is a gesture. Each visually approved revision should still be checked at motion speed and at F04.

## Shared library

Three original authored strips use the 3×2 format with six 128×128 runtime cells, binary alpha, indexed material ramps and nearest filtering. The high-resolution authoring sources remain under [cinematic-v3 reference artwork](../../art/ref/phase65/cinematic-v3). Each runtime recipe records the source hash, pivot, independently timed frames and F04 peak.

| Effect | Tested uses | Stage |
|---|---|---|
| Physical Slash | Knight Strike and Repeater Cut | Generated, imported, integrated, rendered and tested |
| Sea Sweep | Tide-Eye Matriarch High Tide with a resolved pull | Generated, imported, integrated, rendered and tested |
| Heavy Impact | Tidewarden Crush | Generated, imported, integrated, rendered and tested |

The shared effects keep their own sprites, palette and anchors. Physical recipes select from strength and dexterity actions. Sea Sweep reverses toward the caster when the same action confirms that the target moves to a nearer rank. The prelude plays F01–F03. On contact, a separate instance starts at F04 and plays decay. Reduced motion preserves the contact frame. The older effect path remains available for missing resources and unsupported recipes. Recoil uses a heavier presentation mass for bosses and heavy armor.

The Knight Strike and Repeater Cut body sources are F04 studies awaiting continuity review. Knight's extension reaches outside a 256×256 registration at the current body height. The pixel-registered review study fits the width at 161 px against the current 173 px pose. Repeater fits its 128×160 cell at the current 75 px pose height. Review Knight's sword arc and Repeater's rear arm against F03 and F05 before replacing their respective runtime clips.

## Production queue

| Batch | Current state | Remaining review and production |
|---|---|---|
| P0 · Global audit | Manifest and phase references attached to current assets | Lock distinct identities for six legacy combatants and review existing non-approved reference rows |
| P1 · Shared library | Three effect recipes integrated | Claw, piercing, hook, toxic, psychic, summoning, status, phase debris and screen overlays. Review light, heavy, guarded and anatomy-specific reactions |
| P2 · Party | 43 runtime rows and eight portraits. Knight F04 study available | Build contrasting F03/F04 and follow-through where visual review identifies gaps |
| P3 · Enemies and summons | Ten Canto I enemies and their reusable summon types represented. Repeater F04 study available | Finish old ranked and slice fallbacks and approve reactions per species |
| P4 · Bosses | Four bosses, 21 abilities and eight phase-two variants in the manifest | Inspect edge-marked poses, phase-final anatomy and unique transformation effects in full encounters |
| P5 · In-game polish | Controlled F04 captures, visual comparison and regression checks for shared VFX | Full-encounter and platform performance testing plus visual approval of revised assets |

Current runtime assets keep their established catalog IDs. Future combatants and skills are added through the content packages and appear in the regenerated audit, with fallback status when no authored art is indexed. Record the exact phase source and its floor anchor, then draw F04, contrasting F03 and the remaining four frames. Retain source artwork separately. Review character identity, negative space, where the VFX makes contact, and continuity before assigning V3 approval.

## Verification

Run the following from the repository root. The Godot capture accepts an existing directory after the arguments separator. Use the renderer with `--fixed-fps 60` and add `--sequence` for motion frames or `--baseline` for the existing effect presentation.

```text
python tools/art/audit_cinematic_combat.py --check
python tools/art/pack_cinematic_vfx.py --check
godot --headless --fixed-fps 60 --path game --script res://tests/cinematic_v3_vfx_test.gd
```

The controlled fixture covers a class attacking, a regular enemy attacking, a resolved pull, a heavy boss hit and a miss. It tests the six effect cells, F04 alignment, pull direction, no VFX on a miss, event ordering and restoration of the tactical camera. The wider animation regression exercises 83 Canto I skills and eight phase variants.

On the local Intel renderer in Godot 4.7.2 Compatibility at 640×360, the four matched F04 captures used 36–40 draw calls for the new effect presentation and 44–47 for the earlier effect path. Reported texture memory was about 0.5 MiB higher at those four sample frames. These are scene measurements from the review fixture. Frame pacing, export performance and multiplayer loads remain part of P5.
