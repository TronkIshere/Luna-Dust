# Canto I map NPCs

[Godot gameplay capture](../../../../docs/planning/phases/evidence/P65_ART03_NPC_GAMEPLAY.gif) shows the actual map positions of Julian and Alice in Z1a, the Dust Merchant in Z3, and Corwin, Marta, Sister Ines, Odo, Pell, the old woman and the child in Z4.

Each atlas uses two 64×96 art frames at 2× density and at most 16 colours. Both poses keep the feet at y=92 with no baked cast shadow. The renderer reads the diffuse and derived normal textures together. The SpriteFrames hold three seconds at rest before a brief individual gesture. The child is 22.5 world pixels high.

[Generation records](../../../pixellab/characters/npcs.json) include the prompt, source hashes and output paths. Run python tools/art/build_npc_art.py --check to verify the generated atlas, derived normal texture and SpriteFrames for each NPC.
