# Canto I map NPCs

[Godot gameplay capture](../../../../docs/planning/phases/evidence/P65_ART03_NPC_GAMEPLAY.gif) shows the actual map positions of Julian and Alice in Z1a, the Dust Merchant in Z3, and Corwin, Marta, Sister Ines, Odo, Pell, the old woman and the child in Z4.

Each atlas uses two 64×96 art frames at 2× density and at most 16 colours. Both poses keep the feet at y=92 with no baked cast shadow. The renderer reads the diffuse and derived normal textures together. The SpriteFrames hold three seconds at rest before a brief individual gesture. The child is 22.5 world pixels high.

[Generation records](../../../pixellab/characters/npcs.json) include the prompt, source hashes and output paths. Run python tools/art/build_npc_art.py --check to verify the generated atlas, derived normal texture and SpriteFrames for each NPC.

Julian, Alice, the Dust Merchant, the old woman and the child also have a [four-direction walk](../../../../docs/planning/phases/evidence/P65_ART03_NPC_WALK.gif). Each direction uses four frames registered to the existing y=92 foot line and the original idle colours. The two side views preserve the held items without relying on left/right mirrors. The [walk generation records](../../../pixellab/characters/npcs-walk.json) list the original source sheets and generated runtime files.

The child moves to the nearby authored refuge after their B14 line. [Godot scene capture](../../../../docs/planning/phases/evidence/P65_ART03_CHILD_B14.gif).
