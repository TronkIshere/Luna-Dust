# Phase 6.5 asset inventory and production routes

The [Art Bible v2](../../docs/ART_BIBLE.md) defines the art. [The manifest](../assets.json) is the inventory. Each path has one `batch` ID. The batch is a review and production group and can cover several texture outputs. Run `python scripts/ci/validate_art.py` to check the manifest and print the current placeholder count.

The baseline is the last Phase 6 art delivery at [3ba02b1](https://github.com/TronkIshere/Luna-Dust/commit/3ba02b1d92d426d6760eed21a5ed355e892c1de3). Its 241 runtime rasters are marked `placeholder: true`, including old fallback atlases. Its 16 proof images belong to the historical evidence batch. The 85 later manifest additions are outside that baseline. The two approved lead SpriteFrames packs have their own [source register](../ref/characters/README.md). Remove the flag when an asset or its fallback is replaced or remove the obsolete runtime entry when it is retired. Check callers before retiring a fallback.

## Batch groups and comparison evidence

| Batch family | Phase 6 weakness and replacement target | Evidence |
|---|---|---|
| `slice_reference`, `phase6_evidence` | The style slice tests palette and proportions on a single cast. Keep the comparison captures for the new classes, scenes and camera treatments. | [Style slice](../../docs/planning/phases/evidence/P6_ART00_slice.png) |
| `sheet_<id>`, `lineup_town`, `enemy_shared_reference` | Old actor rigs share proportions and silhouettes. Shared regular and boss atlases use one pose sequence per body type, with tints for phase. Use distinct sheets and class stance, then check direction, foot registration and boss transitions at camera size. | [Character baseline](../../docs/planning/phases/evidence/P6_ART02_characters_main.png) · [Enemy handoff](../../docs/planning/issue-context/ISSUE-0295.md#m-execution-and-handoff-state) |
| `portraits_<id>` | Shared framing and visibly repeated builds make recruits hard to distinguish. Give each profile a different contour and expression read, using pose and equipment for covered faces. | [Recruit portrait baseline](../../docs/planning/phases/evidence/P6_ART05_portraits_recruits.png) |
| `kit_<region>`, `kit_props`, `kit_damage` | Flat room plates read as a single surface. Give gates, doors and loose props separate textures, floor footprints, depth ordering and damage treatments. Test collision, transitions and tile seams on the playable layout. | [Ruins baseline](../../docs/planning/phases/evidence/P6_ART01_room_ruins_a.png) · [Prop baseline](../../docs/planning/phases/evidence/P6_ART01_props.png) · [Approved layered Ruins](../ref/environment/ruins-review/README.md) |
| `backdrop_<region>` | A flat wall and floor separate poorly under different overlays. Match world materials and define far wall, middle props, floor and a foreground edge, then light the actor and stage together. | [Stage tone baseline](../../docs/planning/phases/evidence/P6_ART01_backdrop_tones.png) |
| `fx_library` | Room masks contribute little occlusion and four shared action strips blur the distinction between skills. Define each skill's readable motion and place light and glow at the gameplay source. | [Skill placeholder contract](../../docs/planning/issue-context/ISSUE-0294.md#m-execution-and-handoff-state) · [Skill and FX spec](../../docs/art/specs/skills.md) |
| `icons_skills`, `icons_items` | Skill type icons and item slot icons are reused across IDs. Draw the actual action or item as a distinct silhouette with a matching palette and readable 1× image. | [Skill spec](../../docs/art/specs/skills.md) · [Item spec](../../docs/art/specs/items.md) |
| `ui_kit`, `title`, `loading_plates`, `vial` | Compact control states need group review for contrast, focus and bilingual fit. Add depth to title and loading plates. The old progress crop becomes a horizontal glass vial with visible falling dust and an accumulating fill specified in the Art Bible. | [UI states](../../docs/planning/phases/evidence/P6_ART07_ui_kit_states.png) · [Title](../../docs/planning/phases/evidence/P6_ART07_title_screen.png) · [Loading](../../docs/planning/phases/evidence/P6_ART07_loading_ruins.png) |

## PixelLab MCP reference

On 2026-11-27 the configured [PixelLab MCP endpoint](https://api.pixellab.ai/mcp) identified itself as PixelLab MCP Server 0.2.0. A live MCP `initialize`, `notifications/initialized` and `tools/list` exchange using protocol `2025-03-26` returned 141 tool schemas. The endpoint allowed schema discovery without authentication. Production jobs use the team's account. This check submitted no generation jobs and used no quota. Mode-specific context is in the [PixelLab MCP guide](https://api.pixellab.ai/mcp/docs).

- `create_character` exposes four or eight directions. From text, v3 uses eight directions and a 16–256 px size parameter in multiples of four. Supply a v3 reference to choose four directions. Standard and pro cap at 128 px. Reuse the same direction and equipment design on map and combat. This tool has no seed input.
- `animate_character` supports template, skeleton-v3, v3 and pixminimax modes. It takes a library animation ID where the mode supports one or an action description for a custom take. The palette is available outside template mode. Cut, register and validate the selected frames against the character card.
- On `create_character`, `create_topdown_tileset` and `animate_object`, follow the mode restrictions for `palette` and `max_colors`. The published palette parameter takes 2–256 hex values and `max_colors` takes 2–64. Apply and validate the game's actual allowed swatches on the local pass.
- `create_topdown_tileset` supports square 16, 24 and 32 px tiles in standard and 16, 32 and 64 px tiles in pro. Use 32 px for the world grid, check every join and record anchors and footprints for separate props. One-direction object sources are 16–256 px square.
- `create_ui_asset` takes 192–688 px side lengths with aspect-specific caps. Square sheets top out at 512×512 and wide 16:9 sheets at 688×384. Produce the 12 px world control grid by slicing and finishing complete UI strips.

| Target game asset | Documented source route and finishing |
|---|---|
| 32×32 world tile | Top-down tileset, slice at 32 px. For higher density, work in separate parts or compose at 64 px per tile and check at 32 px world size. |
| 32×48 map sprite | Character reference, four or eight directions as required. Use a source canvas that contains the full body and gear. Crop and pad into a 32×48 game cell with the actor's common anchor. |
| 64×64 lead map sprite | Keep the approved packs. For an authorised revision cut and register eight directions from the approved lead design. |
| 144–160 px combat body, bosses up to 208 px, or 256×256 lead cell | Use a reference-led pose source within the documented mode limits. Register the chosen take in the game cell. A smaller generated source may be composed from reviewed parts at the target canvas size. Do a detail pass before palette matching. |
| 640×272 stage | Assemble far wall, mid props, floor and foreground from separately reviewed components on the full canvas. Keep entrances, actor slots and the floor line from the stage sheet. |
| 12 px UI grid | Finish icons and controls at 2× density where the presenter supports it. Slice state strips, then verify 1× symbol readability and EN/VI fit. |

The approved art and the existing review batch record use [Codex image generation and local finishing](https://github.com/TronkIshere/Luna-Dust/blob/797f5f6/art/ref/phase65/README.md). Use the team-approved route for each new batch. For locally finished sheets, [ingest.py](../../tools/art/ingest.py) slices named cells and can snap to the project palette. Record `batch`, generator/tool and mode, prompt, source reference, seed when supported, requested canvas, directions, pose or state list, palette, processing steps, output paths, author and review evidence. Keep provenance beside the sources. Save display geometry and Godot resource metadata with the run.

## Review

Check the silhouette, registration and pixel edges at 1× world scale. Trace runtime light to its source and cast shadows to their occluders. Attach captures from the gameplay camera and check the sheet and art spec identifiers before reviewing a batch. Approve each group through the Phase 6.5 issue chain.
