# Canto I · World reconstruction V4

## Geography and level design

The coastal headland leads to the ancient court, shrine and collapsed passage. A switchback climbs through the hills before the trade yard opens into Sanctuary. Z0–Z2 are personal prologue spaces. From Z3, Sanctuary and the Guild Hall are shared, with the existing entrance into Expeditions. Ordinary route encounters belong to Expeditions. The three scripted prologue encounters and their gates retain their story roles.

```text
Sea → Z0 headland → Z1a court → Z1b shrine → Z1c passage → Z2 hill road
  → Z3 trade yard → Z4 Sanctuary ⇄ Z5 Guild Hall
                       ↓ Expedition
             Ancient Ruins       Tidecaves
             survey / Ossuary    tide pool / Matriarch
             Moonwatch Temple    grotto / Tidewarden
```

Ruins and Tidecaves are connected to the surface by their existing contracts and environmental clues. Dust rises through coastal rock. The reference cross-section informed changes in elevation and the language of stone. The exact position of the Tidewarden relative to Z0 awaits a canon decision.

The earlier maps gave large areas the same visual hierarchy. A repeating surface stood in for terrain, props described buildings without shaping routes, and the coastal gate had separate jambs and a lintel without a coherent mass. Dungeon seeds picked doors, pavement and room dimensions, while several rooms felt alike at walking height. This pass changes the materials, architecture, navigable edges and composition in the actual map scene.

| Zone | Layout alternatives considered | Implemented composition and exploration |
|---|---|---|
| Z0 Cliff Outcrop | Shelf descent, horseshoe cove, raised coastal saddle | Raised saddle links the wake area, sword, pool and layered overlook. The gate sits in a joined basalt-and-masonry mass with a separate opening and collision at the jambs. |
| Z1a Ruin Court | Enclosed cloister, axial hall, breached court | Breached court with independent arcades, fire as a focal point and a walkable votive wing beyond the damaged south return. |
| Z1b Fallen Shrine | Radial crypt, roofless cross nave, axial apse | Axial apse with a processional strip, side prayer recess and separate approach to the carved hatch. |
| Z1c Collapsed Corridor | Single trench, broken bridge, bent passage with return | Bent passage under a failed vault. A lower return opens a second way around rubble before the gated end of the corridor. |
| Z2 Hill Road | Straight ridge, steep descent, climbing switchback | Switchback between raised stone banks. The new quarry overlook sits below the collection route. Cliff faces block movement at their visible edges. |
| Z3 Hill Foot | Market street, walled camp, trade fan | Trade fan with a caravan holding spur and a clear route toward Sanctuary. The merchant quest keeps its arrival and handoff. |
| Z4 Poor Quarter | Grid of stalls, gated spine, streets around a cistern | Cistern commons lead to residential alleys, dispatch and existing service anchors. Houses, workshop yards and church fronts form separate street walls. |
| Z5 Guild Hall | Single service row, courtyard, central hall with bays | Hearth and assembly floor with registrar, recruitment and supply bays. Partitions sit behind the service figures. EN and VI role names use the live label width. |

The alternate blockout grids in [the Godot geometry tests](../../../game/tests/previews/canto_layout_studies.json) are test data. The optional wings in Z1a–Z3 are contiguous parts of live maps that players can enter and leave. Z0, Z4 and Z5 use contiguous scenic or service spaces within their established bounds. The main arrival cells, narrative anchors, interactions and route gates use their existing identifiers.

## Art and construction

- Use the 640×360 logical viewport and nearest sampling. The surface grid is 32×32 world pixels. Seeded Expedition collision uses 16×16 world pixels. The world-space class reference is Knight at 0.75× source resolution. The exact map comparison uses the approved silhouette, with bosses at 1.25×. Combat uses the existing class stage multiplier of 1.2× and bosses at 2× the class silhouette.
- Top-down structures use parallel axes and a readable near face. Place their origin at ground contact. Use the lower third for support footprints, let the y-sort draw troops in front of bases and use rear draw order where a wall sits behind a service NPC. Combat objects use a separate orthographic side-view atlas and sit off the ground marks and party lanes.
- A ridge is a continuous crest, face and foot. Give the face a matching obstruction and occluder when it is a solid barrier. Water, mud and path edges blend through a short material transition. Keep the dry route separate from the active water shader. Stone, paths and the twelve new repeating surfaces use a shared world texture origin; their edge pixels match in both axes.
- Build architecture in masses. Draw the boundary, set the door and approach, close the façade into wall returns, then break stone or add timber damage. Separate architecture from floor relief, route, prop and pickup layers. Use runtime key lights and occlusion to connect pieces to the ground. The major forms are the cliff shelf, gate, apse, collapsed vault, cistern and hearth. Props stay subordinate to these forms.
- The asset pack adds 24 independent map modules and four side-view arena objects. The 12 seamless material samples and three four-layer Tidecaves stages carry source commits and hashes. Generated sprite masters are archived. Palette rules use existing scene ramps, a 24-colour ceiling and binary alpha. [Source manifest](../../../art/pixellab/environment/canto_reconstruction.json) · [Tidecaves stage provenance](../../../art/pixellab/environment/stage_tidecaves_p65.json) · [Arena packing tool](../../../tools/art/pack_canto_arena.py).

## Expedition grammar

The authority supplies room IDs, progression, feature placement, exits and `room_seed`. Declared sockets form the primary path, with a different room-type profile for each of the 18 templates. For each eligible room, the client finds a candidate near the primary floor with a compatible solid perimeter. The seeded choice adds a niche with a traversable neck. Ruins tend toward axial masonry bays and Tidecaves toward eroded edges and wet corners. No opening is cut through a room edge unless the authority declares the corresponding socket.

The original interior and room anchor random streams run before the annex step. The geometry version is 2 on the Godot side, while saved server replay remains layout version 4. Annexes append optional floor to the established footprint and add independent scenery. For 216 samples with reversed exit order, every walkway connects and the geometry reproduces exactly. Of these samples, 47 Ruins and 77 Tidecaves cases had space for an annex. See [existing authority topology and replay rules](CANTO_I_DUNGEON_V4.md).

| Territory | Approach | Fight and aftermath |
|---|---|---|
| Ossuary Well | Roots and old niches invade the vault approach | The root bed responds to Uproot; the cleared well goes quiet. |
| Moonwatch Temple | Broken instruments face the surviving opening | The iron oculus assembly responds to Break Chain; the temple uses its cleared light state on return. |
| Matriarch's tide pool | Stained stone and contours mark water height | The gauge responds to Wake Eyes, High Tide and Spring Tide; the floor remains readable through the pulse. |
| Tidewarden grotto | Rising Dust, eroded rock and salvage iron | The shard light follows the party's existing stress tiers and Shudder. The Dust settles in the cleared chamber and the story uses its existing ending. |

These are environmental responses to existing events. The selectable root bed, oculus shutter, sluice stone and alternate Tidewarden outcome require rules and protocol support outside world art. [D-61 and canon](../../OPEN_QUESTIONS_AND_DECISIONS.md) · [Canto I plan](../../canon/CANTO_I_PLAN.md).

## Story staging

The following environmental anchors follow the existing triggers and dialogue. A cue can make the player look at the right place even where the world state currently changes only in the journal or combat. Future reveals stay protected by the current trigger order.

| Beat | Approach and first visual cue | State shown after the beat |
|---|---|---|
| B01 | Z0 wake frame on a quiet flat shelf | The Awakened stands and moves with no cast shadow. |
| B02 | Coastal path between the ledges leads to the gear | The pickup disappears; its silhouette stays clear of loose stone. |
| B03 | The route climbs toward the basin | The pool is recessed into wet stone and the journal opens at its usual trigger. |
| B04 | The headland drops away at the overlook | The coast and upward Dust mark the approach to the now-open route. |
| B05 | Z1a breached arcade opens onto the fire | Alice and Julian stay by the fire before the court encounter. |
| B06 | Cool wall crack beyond the warm camp | Ranked combat replaces the map until the encounter resolves. |
| B07 | Camp and clear court become safe to cross | Passage north becomes available alongside the existing supply and guest handoff. |
| B08 | Z1b processional floor leads toward the damaged apse | The Dust-Root encounter and Julian's scripted condition stay in their existing spaces. |
| B09 | The shard stands above the worn stone strip | The shrine route leads to the existing hatch state. The torn page remains discoverable. |
| B10 | Z1c failed vault leads back into the watch passage | The rank and intent lesson uses its existing combat gate. |
| B11 | Small remains on the passage floor break the scale of the vault | The existing badge and farewell lead out of the Ruins. |
| B12 | Z2 broken cart, carved stone and the rock cut drive the switchback | The three collected shards disappear at their existing anchors. |
| B13 | Z3 trail widens at the merchant's yard | The existing debt and purchase state opens the shared route into town. |
| B14 | Z4 dark side alleys open onto the commons | The child can walk to the same story destination without crossing a new wall. |
| B15 | Z5 axial view focuses on the hearth and the guild anchor | Existing naming and crest flow lead to the teal fire state. |
| B16 | Town service fronts gather around distinct alleys and courts | Recruit, trade, memorial and guild anchors remain in the shared town. |
| B17 | Ruins survey begins at a gate and broken lintels | Seeded side paths lead to existing surface traces, a camp and extraction. |
| B18 | The approach to Pell and the memorial branches off the commons | The current Chronicle, settlement and recovery timing remain authoritative. |
| B19 | Increasing masonry and root contact mark progress toward the well | The existing patrol and ossuary objective retain their ordered campaign triggers. |
| B20 | Root-invaded niche precedes the Ossuary stage | Uproot changes the root bed accent. Returning after victory reduces the well light. |
| B21 | A ruined axial sightline leads to the dial | The existing clue points to the Temple and its observation apparatus. |
| B22 | Chain and shutter frame the temple approach and combat stage | Break Chain shifts the stage light. The cleared room and existing scene carry the aftermath. |
| B23 | Pell's dispatch is beside the route out of the commons | Existing flags govern the contract and dialogue handoff to Tidecaves. |
| B24 | Wet ledges, gauges and recesses indicate water heights | The existing light, risk and displacement rules govern fights. |
| B25 | The mining workshop and wreck fragments indicate earlier labor | Returning to a dry spur or camp gives a visual break through existing interactions. |
| B26 | Tide marks and shell-like stone draw attention to the pool | Wake Eyes and tide attacks drive the stage accent and the cleared pool loses it. |
| B27 | Salvage, salt stone and the upward Dust fissure lead to the grotto | Existing dialogue gives the story cue. No new geographical shortcut is added. |
| B28 | A narrow stretch of dry floor faces the salvaged iron and shard | Existing party stress and Shudder change the surrounding light. |
| B29 | The stage clears, then the existing ending camera returns to the grotto | Dust settles at the existing ending trigger. A new physical waking niche awaits the D-48 owner review. |
| B30 | Players return to the established guild and memorial frontage | Existing epilogue and free-play state resume. |
| B31 | The existing hook returns the view to the grotto | The current dialogue preserves the unfinished inscription. |

## Visual acceptance

Compare identical camera views at native gameplay scale. Confirm a different large silhouette per region before judging decoration. Check that floor contrast leaves the exit, loot, NPC and combat silhouette readable. Verify the base of every major sprite against its support footprint. Confirm the far wall, middle forms, actor lane and foreframe survive with lighting on and with reduced animation. Check the gate both closed by story and when its route is available. Compare two Ruins and two Tidecaves seeds for primary route, connection, water line and optional rooms. Capture boss approach, top-down boss encounter, combat, phase, return and extraction using the packaged client when available.

The independent pass flagged traversable wall faces in Z2, clipped boss approach framing, hidden guild service figures, uniform brick under the Ruins and broad empty lanes in Sanctuary. Solid face colliders, landmark capture framing, draw order, three material compositions and new façades address those findings. The project keeps the approved actors, lighting policy for the Awakened, combat HUD and combat VFX source assets.

## Godot evidence

- [Before and after at matched camera positions](evidence/CANTO_I_WORLD_V4/overworld.png) and [five views per zone](evidence/CANTO_I_WORLD_V4/zone-views.png).
- [Golden scenes captured during the campaign](evidence/CANTO_I_WORLD_V4/golden-gameplay.png).
- [Macro blockout and alternate grid studies](evidence/CANTO_I_WORLD_V4/blockout-study.png).
- [Ruins and Tidecaves samples for seeds 1 and 11](evidence/CANTO_I_WORLD_V4/dungeon-seeds.png).
- [Four combat stages with the live HUD](evidence/CANTO_I_WORLD_V4/boss-combat.png) and [approach, encounter, phase change and aftermath](evidence/CANTO_I_WORLD_V4/boss-progression.png).

The visual harness can reproduce all 40 authored-map views and the seed samples with Godot 4.7.2. Pass an existing output folder and the `cases.json` generated by the Godot CI step. The boss and campaign captures use an exported client.

```powershell
python scripts/ci/validate_local.py --godot-only
python scripts/ci/package_local.py --output build/canto-v4/package
python scripts/ci/validate_canto_bosses.py build/canto-v4/package --output build/canto-v4/boss-gameplay --layout-version 4 --render
```

## Validation and remaining decisions

| Check | Result |
|---|---|
| Godot 4.7.2 and art | Foundation suite and both exports passed. The final geometry retest passed all eight zones, optional wings, the reciprocal doors and story triggers. The art validator checked 543 entries with zero errors, with 129 existing placeholder flags across the repository. EN/VI layout, 12 seamless materials and 36 Ruins tile pairings were checked. |
| Dungeon | 288 structural samples and 216 repeatability samples connected. The same version and authority seed reproduce the same rooms. The seed renders cover six chunks in both seed 1 and seed 11. |
| Packaged campaign | A full campaign run passed from Z0 and all 15 triggers through the survey, four boss contracts, full extraction and the Sanctuary epilogue. |
| Four boss routes | Correct stage and 1.25×/2× scale, all six transition keys, cleared-room cue and full extraction in four separate packaged gameplay runs. |
| Hosted | Two Windows clients traded in Sanctuary, entered different encounters, regrouped, fought the Root-Mother together and extracted. The same run checked the early extraction warning, assistance, bounty and ledger reconciliation. |
| Online save and recovery | Three exported-client expeditions reconciled with staging PostgreSQL. Two full extractions, one wipe, one Chronicle death, recoverable gear and 48 Dust matched the client. The loop test expects the English summary; it passed in an isolated default profile. |
| Server | Maven verify passed with the existing rules, authority, service and contract checks. The standalone authority grammar runner passed 4,096 V4 layouts and replay checks for v1–v4. No contract or backend files were changed. |
| Wire QA caveat | The standalone Java enemy fixture runner uses an integer-only reader and stops on fractional art timings on both `bf54f23` and this branch. Its Godot case passed with an isolated fixture that used only the enemy ID and kind required by this Java check. The four packaged routes used the complete original art mapping. |
| Build cost | At 160 headless map builds per revision in Godot 4.7.2, the median was 28.9 → 31.9 ms and the 95th percentile was 52.2 → 51.9 ms. Godot static allocation peak was 77.0 → 78.6 MB. The comparison with `bf54f23` covers headless map construction and CPU-side allocations. |
| Product decisions | Arena commands and alternate combat outcomes remain behind D-61. A physical waking niche and exact geographical connection await the D-48 owner review. This pass does not close the separate acceptance gate. |
