# Phase 6.5 recruit references

[Godot review](../../../../docs/planning/phases/evidence/P65_ART03_RECRUITS.png) shows both recruit bodies, black silhouettes and four stress expressions for each of the five classes. Each pair shares a root and source scale. Height, stance, shoulder line and held equipment set the two silhouettes apart.

The stills use transparent 192×192 cells with a shared foot line and at most 16 palette colours. Knight uses the approved D-54 palette. Dustreader preserves its teal lens across both recruits. These stills are the source reference for the directional walks and the pending combat poses.

The game uses one 96×96 four-frame strip per recruit in the runtime portrait folder. The order is steady, strained, afraid and dying. Existing explicit portrait IDs take precedence. Hired wayfarers alternate the two variants by their persistent roster ordinal, including in co-op. The four founder slots keep their base portraits.

[Godot walk preview](../../../../docs/planning/phases/evidence/P65_ART03_RECRUIT_WALK.gif) shows eight headings for each recruit at the native 64×64 raster size. In exploration, both walk and portrait use the same variant from the persistent ID, including peer-qualified IDs. Each heading has two authored contacts and two passing frames. The original contact studies, final atlas hashes and heading order are recorded in [recruit_walks.json](../../../pixellab/characters/recruit_walks.json). Run `python tools/art/build_recruit_walks.py --check` to verify all ten atlases and Godot resources.

The merchant strip has steady, surprised and doubtful in the existing authored dialogue order. [Prologue capture](../../../../docs/planning/phases/evidence/P65_ART03_MERCHANT_DIALOGUE.png) shows the surprised expression in B13.

Sources, prompts, reference revisions and output hashes are in the [generation record](../../../pixellab/characters/recruits.json). Run python tools/art/build_recruit_art.py --check to check the packed results against the source. The silhouette comparison uses the intersection divided by the union of the two registered alpha masks. The five pairs measured 0.499 to 0.580.
