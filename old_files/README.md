# Old files

Retired art sources, drawing tools and reference images. The finished assets under `game/assets/art/` and their current build tools (`tools/art/build_*`, `tools/art/pack_*`) replaced them. Nothing in the game, the server, the build or CI reads this folder, and the game export never includes it.

The folders keep their original paths, so `old_files/art/src/samples/` was `art/src/samples/`.

| Path | What it was |
|---|---|
| `art/src/{characters,enemies,environment,frontend,items,samples,skills}/*.px.js` | Code-drawn placeholder art (Phase 6, #292): the knight sample, item and skill icons, enemy, title and loading placeholders, the UI kit and room kits |
| `tools/art/build.py` | One-command renderer for those sources. Paths inside it assume its old location, so it does not run from here. |
| `tools/art/pxl/` | The vendored pxl renderer used by `build.py` |
| `tools/art/detail_check.py` | Detail-tier check for the retired knight portrait |
| `art/ref/environment/ruins-review/` | Review images from earlier Ruins generations |
| `art/ref/environment/stages/legacy_slice/` | The Phase 2 slice backdrop study |
| `art/ref/environment/canto-dungeon-v4/` | Dungeon layout study images |
| `art/ref/characters/{knight,awakened}/` | Earlier knight and Awakened sheets |
| `art/ref/skills/rogue_backstab_keyframes.png` | Earlier rogue backstab keyframes |

The evidence images these sources produced stay in `docs/planning/phases/evidence/`. Generation records in `art/pixellab/` that cite these images now point here. Records that cite an image at a fixed commit keep their original path.

Do not add new files here. Delete this folder when nobody needs the history in the working tree, since git keeps it either way.
