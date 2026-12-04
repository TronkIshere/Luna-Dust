# P15 source inventory and parity baseline

> Deliverable of [#434](https://github.com/TronkIshere/Luna-Dust/issues/434) `P15-AUDIT-01`. It maps the Godot client that ships today to the browser port in [P15](P15_FULL_BROWSER_GAME_PORT.md). Every row cites the source file it was read from at the baseline commit below. This is the single parity inventory for P15: downstream issues update the **Status** column and attach their evidence here, and P15-GATE-01 reviews against it.

## 1. Parity baseline

| Item | Frozen value | How to check |
|---|---|---|
| Repository commit | `c43fa439` (master, 2026-12-04). It includes the client changes in #481, #482, #483 and `a68811cf`, which landed after the plan was written against `550fbdf` | `git rev-parse HEAD` |
| Engine | Godot 4.7.2 stable (`ed1daf0bf`), Compatibility renderer (`gl_compatibility`), viewport 640×360, `canvas_items` stretch, nearest texture filter | [`game/project.godot`](../../../game/project.godot) |
| Wire contract | `contracts/wire/schema.json`, "client/server contract v2", SHA-256 `3943462c89f057d3bf436ba33cedd9855548e0bc70a48cd38fc07e09dedbc4cc` | `sha256sum contracts/wire/schema.json` |
| Content packs | `core` version 1, `canto1` version 1. Runtime content hash `55f1bd4ab4bb30ffee0065291f03a62025ed298ac4c6d7b77c22df608923c5e0` (`--runtime-smoke`) | `content/manifest.json`, `content/cantos/canto_01/manifest.json` |
| Java API | The Spring service at this commit: 25 controllers (§5). The packaged local runtime is `lunadust.runtime.RuntimeServer` from `server/rules` and `server/runtime` | `server/service/src/main/java/lunadust/server/**/*Controller.java` |
| Solana baseline | P14 done: program `luna_assets` on devnet, D-63 budgets, **D-64 HOLD** (devnet restricted to the qualification candidate) | [P14 gate](evidence/P14_GATE.md), [decisions](../../OPEN_QUESTIONS_AND_DECISIONS.md) |
| Reference build | Windows package built from this commit with `validate_local.py --godot-only` and `package_local.py` (§8) | [evidence README](evidence/p15-baseline/README.md) |

**Moving baseline.** Client code is still changing on master. P15-GATE-01 must diff `game/` from `c43fa439` to the candidate. Any route that changed in between is re-inventoried before it is accepted.

## 2. How the Godot client is put together

| Piece | Source | What it does |
|---|---|---|
| Entry and autoloads | `project.godot`: main scene `scenes/boot.tscn`; autoloads `Loc` ([loc.gd](../../../game/src/i18n/loc.gd)), `SceneRouter` ([scene_router.gd](../../../game/src/scene_router.gd)), `AudioMix` ([audio_mix.gd](../../../game/src/presentation/audio_mix.gd)) | Boot, translation, whole-scene changes, the music and ambience bus mix |
| Title and launcher | [runtime_boot.gd](../../../game/src/runtime_boot.gd) | Title menu. On desktop it also starts the bundled Java rules process and keeps the QA command-line flags working |
| Session boundary | [game_session.gd](../../../game/src/session/game_session.gd): one `exchange(envelope)` | Every rules request goes through this. A transport failure never produces a rule result |
| Local rules | [local_runtime.gd](../../../game/src/session/local_runtime.gd) starts `runtime/bin/java -jar rules.jar <dir> <ready-file> <token>`, waits up to 6 s for the ready file and checks `/<token>/health` against the content hash. [local_session.gd](../../../game/src/session/local_session.gd) posts v2 envelopes to `127.0.0.1:<port>/<token>/{ranked,expedition}` | Offline play uses the same Java rules as the server, in a child process |
| Online | [remote_session.gd](../../../game/src/session/remote_session.gd): JWT access/refresh tokens in memory, one request in flight per session, up to 4 attempts with backoff, one `Idempotency-Key` per call, `X-Content-Packs` header. [expedition_remote.gd](../../../game/src/session/expedition_remote.gd): `{seq, command}` to `/expeditions/{id}/commands`, resync from `/expeditions/active` `last_seq` on an unknown outcome or `seq_gap` | Online expeditions, Sanctuary and co-op over HTTPS polling (no WebSocket) |
| Contract checks | [wire_contract.gd](../../../game/src/session/wire_contract.gd): a hand-written JSON Schema subset (`$ref`, `oneOf`, `const`, `enum`, types, lengths, `pattern`, integer bounds) | Rejects an invalid request before sending and an incompatible response after receiving |
| Play scene | `scenes/expedition.tscn` instances `ranked_combat.tscn` with `expedition_mode = true`, plus the exploration room, exploration HUD, stress presentation and Sanctuary screen. [ranked_combat.gd](../../../game/src/ranked_combat.gd) (1,588 lines) owns the whole loop: Sanctuary, embark, exploration, combat, result, co-op and the online town | One scene for local and online play |
| Story campaign | `scenes/canto_campaign.tscn` and [canto_campaign.gd](../../../game/src/exploration/canto_campaign.gd): authored Canto I zones Z0–Z5, prologue triggers T01–T15, story dialogue, five contracts and the ending | The New Game route |
| Settings | [game_settings.gd](../../../game/src/settings/game_settings.gd): 21 keys in `user://settings.cfg`; [settings_screen.gd](../../../game/src/ui/settings_screen.gd) is the only place that changes them | Display, audio, language, gameplay, motion, accessibility and privacy |

## 3. Route inventory

One row per route a player can reach from `boot.tscn`. **Web destination** is the target area inside `web-game/src/`; P15-BASE-01 fixes the final folder map. **Mode**: `L` local/offline, `O` online, `L+O` both. Every route keeps the Godot keyboard, mouse and controller paths. The browser support for each input is set in §6.

| ID | Route | Reached from | Source | Java and contract dependencies | Assets | Web destination | Owner | Mode |
|---|---|---|---|---|---|---|---|---|
| R01 | Title menu: Continue, New Game, Online, Settings, Credits, Quit | `boot.tscn` | `runtime_boot.gd`, `title_backdrop.gd`, `scenes/ui/title_backdrop.tscn` | Local runtime readiness and content hash (desktop) | `art/ui/title`, front-end art, `m01` title music | `app/` title route, DOM menu over a Phaser key-art layer | BASE-01 #442 | L+O |
| R02 | Playtest consent (first start) | R01 | `confirm_panel.gd`, `runtime_boot.gd` `_ask_consent` | None | UI kit | `ui/` dialog | SYSTEMS-01 #450 | L+O |
| R03 | Settings overlay: Display, Audio, Language, Controls (rebind), Gameplay, Motion, Accessibility, Privacy | R01, R13 | `settings_screen.gd`, `kit_selector.gd`, `game_settings.gd`, `settings_bus.gd` | None | UI kit, fonts | `settings/` DOM screen | SYSTEMS-01 #450 | L+O |
| R04 | Credits and licences | R01 | `credits_screen.gd` | None | Credit record, `m-credits` | `ui/` | SYSTEMS-01 #450 | L+O |
| R05 | Loading screen with real progress | R01 → R07, R09, R15 | `loading_screen.gd`, `loading_dust.gdshader` | None | Region illustrations, tips | `app/` route transition | BASE-01 #442 | L+O |
| R06 | Quit to desktop | R01 | `audio_mix.gd` `request_quit` | None | — | Not applicable in a tab. The browser shows no Quit; closing the tab is the exit | BASE-01 #442 (disposition) | L+O |
| R07 | New Game: Canto I story campaign (zones Z0 cliff → Z5 guild hall, prologue triggers T01–T15, story panel, choices, region map) | R01 | `canto_campaign.gd`, `canto_map.gd`, `canto_terrain.gd`, `prologue_triggers.gd`, `rising_dust.gd`, `top_down_camera.gd`, `canto_region_map.gd`, shaders `terrain_blend`, `water_drift` | `content/cantos/canto_01` maps, `triggers.json`, dialogue; local runtime for contracts | `assets/maps`, `art/environment`, `art/characters/canto_npcs`, `audio/canto1` | `world/` Phaser story scene, `ui/` dialogue | PLAY-01 #445 | L (see R08 note) |
| R08 | Guild naming (T15) and provisions shop inside the story | R07 at Z5 | `canto_campaign.gd` `_name_guild`, `_buy_provisions`, `guild_profile_form.gd`, `login_screen.gd` | `/sanctuary/guild` (GET/PUT), `/sanctuary/provisions/v1`, `/sanctuary/enter`, `/sanctuary/leave`, `/auth/*` | Faction swatches | `sanctuary/guild`, `ui/` | ONLINE-01 #449 | **O inside an L route**: the story signs in to name the guild and to buy provisions |
| R09 | Story contracts 1–5: Ruins, Ruins Well (Root Mother), Moonwatch Beast, Tide-Eye Matriarch, Tidewarden | R07 hunt gate | `canto_campaign.gd` `CONTRACTS`, `_play` → `expedition.tscn` | Local runtime `/expedition` (or `--online` session) | Boss art `art/boss_skills`, `canto_boss_*` | `world/` + `combat/` | PLAY-01 #445 | L+O |
| R10 | Canto ending: aftermath, ending, epilogue, hook dialogues after Tidewarden | R09 full extraction of `canto1:tidewarden` | `canto_campaign.gd` `_aftermath` | Ending result from the rules | Tidewarden grotto layers, `rising_dust` | `world/` story scene | PLAY-01 #445 | L+O |
| R11 | Continue: local Sanctuary hub, tabs Sanctuary, Prep, Settlement, Memorial (roster, recruits, rest, supplies, mineral stash, route, difficulty tiers, rank order, embark) | R01 Continue | `sanctuary_screen.gd`, `ranked_combat.gd` `_open_sanctuary`, `_hub_action`, `_embark` | Local runtime hub requests on `/expedition` (v2 `hub` envelopes) | Portraits, UI kit, `m03-sanctuary` | `sanctuary/` DOM hub | SYSTEMS-01 #450 (hub), LOCAL-01 #444 (session) | L |
| R12 | Expedition exploration: rooms, walking, encounters, stations, mineral veins, lantern, fog, minimap, chart, record, pack | R11 or R16 embark, R09 | `exploration_room.gd` (1,213 lines), `canto_dungeon_room.gd`, `exploration_projection.gd`, `exploration_hud.gd`, `exploration_minimap.gd`, `expedition_chart.gd`, `dungeon_lantern.gd`, `dust_mining_fx.gd`, `room_fog.gdshader`, `dungeon_lantern_flame.gdshader` | v2 `move`, `approach`, station and query envelopes | `art/environment`, `art/characters/*/walk`, `art/enemies/*_overworld` | `world/` Phaser expedition scene, `ui/` HUD | PLAY-01 #445 | L+O |
| R13 | Pause menu: Resume, Settings, Journal, Quit (Desperate Retreat warning outside combat, locked in combat) | Esc/B in R07, R11, R12, R14 | `pause_menu.gd` | `retreat` command on quit during an expedition | UI kit | `ui/` | SYSTEMS-01 #450 | L+O |
| R14 | Turn-based combat: rank slots, intents, skills, targets, pass, retreat, status cues, cinematics, boss phases | R12 encounter | `ranked_combat.gd`, `ranked_arena.gd`, `combat_hud.gd` (1,365), `combat_action_details.gd`, `combat_unit_readout.gd`, `combat_journal.gd`, `presentation_queue.gd`, `combat_feedback.gd` (1,342), `combat_cinematic_director.gd`, `combat_cinematic_vfx.gd`, `combat_status_fx.gd`, `combat_ink_trail.gd`, `canto_boss_art.gd`, `canto_boss_environment.gd`, `backdrop_stage.gd`, `scene_lighting.gd`, shaders `combat_cinematic_vignette`, `combat_ground_shadow` | v2 command/preview/query envelopes; `presentation/v1` | `art/characters/*/combat`, `art/enemies`, `art/skills`, `art/vfx`, `art/boss_skills`, `*_normal.png` normal maps | `combat/` Phaser battle scene, `ui/` HUD | PLAY-01 #445 | L+O |
| R15 | Stress presentation: tiers, breaks, barks, desaturation | R12, R14 | `stress_presentation.gd`, `stress_desaturation.gdshader` | Stress values in views/events | — | `combat/` + `ui/` | PLAY-01 #445 | L+O |
| R16 | Expedition result and settlement: full or partial extraction, Desperate Retreat, party wipe; return to Sanctuary | R12/R14 end | `ranked_combat.gd` `_show_result`, `_result_message` | Settlement in the view | — | `ui/` result | PLAY-01 #445 | L+O |
| R17 | Expedition notebook (book) and its pages | R12 (`G`), R18 toolbar | `expedition_notebook.gd`, `expedition_notebook_pages.gd` | Query envelopes | Notebook art | `ui/` | SYSTEMS-01 #450 | L+O |
| R18 | First-run onboarding | First R11 | `onboarding_panel.gd` (`user://onboarding.cfg`) | None | — | `ui/` | SYSTEMS-01 #450 | L+O |
| R19 | Online sign-in and sign-up | R01 Online, R08 | `login_screen.gd`, `remote_session.gd` | `/auth/login`, `/auth/register`, `/auth/refresh` | UI kit | `session/` + `ui/` | ONLINE-01 #449 | O |
| R20 | Shared Sanctuary street: presence, walking, other players, party invitations, toolbar (book, map) | R19 | `shared_sanctuary.gd`, `scenes/sanctuary.tscn` (`canto_map.gd`), `ranked_combat.gd` `_mount_town` | `/sanctuary/enter`, `/sanctuary/moves`, `GET /sanctuary`, `/sanctuary/leave`, `/sanctuary/invitations` | Sanctuary map, NPCs, avatar walk | `town/` Phaser scene + DOM side panel | ONLINE-01 #449 | O |
| R21 | Co-op party: invite, accept, ready, embark, resume, shared decisions, assistance | R20 | `ranked_combat.gd` `_coop_command`, `_resume_coop`, `_ready_coop`, `_poll_coop` | `/coop/v1/current`, `/coop/v1/parties/{id}/ready`, `/coop/v1/parties/{id}/embark`, `/coop/v1/expeditions/...` | — | `session/` + `combat/` | ONLINE-01 #449 | O |
| R22 | Player-to-player trade | R20 player row | `sanctuary_trade.gd` | `/sanctuary/trades/v1` (+`/inventory`) | Item icons `art/items` | `sanctuary/trade` | ONLINE-01 #449 | O |
| R23 | Fallen recovery contracts | R20 toolbar | `sanctuary_recovery.gd` | `/recovery/v1/contracts` (`start`, `move`, `claim`); [recovery contract](../../../contracts/recovery) | — | `sanctuary/recovery` | ONLINE-01 #449 | O |
| R24 | Bounties and hunts | R20 toolbar | `sanctuary_bounties.gd`, `ranked_combat.gd` `_signal_bounty_assistance` | `/bounties/v1` (`board`, `area`, `contracts/`, `hunts/`, `decide`, `claim`) | — | `sanctuary/bounties` | ONLINE-01 #449 | O |
| R25 | Guild hall interior (the story scene instanced inside the town) and guild profile | R20 hall door | `shared_sanctuary.gd` `_show_guild_hall`, `canto_campaign.gd`, `guild_profile_form.gd` | `/sanctuary/guild` | Guild hall map, oak floor | `town/` | ONLINE-01 #449 | O |
| R26 | Quest Board (hosted): posts, applications, registrations, parties, preparation | R25, R07 board | `quest_board.gd`, `quest_board_actions.gd`, `hosted_quest_board.gd`, `ranked_combat.gd` `_open_board_prep` | `/sanctuary/quest-board/v1` (13 endpoints); [quest-board contract](../../../contracts/quest-board/v1.md) | Board art | `sanctuary/quest-board` | SYSTEMS-01 #450 | O |
| R27 | Quest Board offline preview (fixture posts, no live action) | R07 board without a session | `quest_board.gd` with `quest_board_fixture.gd` | None | Board art | `sanctuary/quest-board` read-only | SYSTEMS-01 #450 | L |
| R28 | Forge: maintenance and wear | R20 smithy | `sanctuary_forge.gd` | `/sanctuary/forge`, `/sanctuary/forge/maintenance` | Smithy props | `sanctuary/forge` | SYSTEMS-01 #450 | O |
| R29 | Material market and crafting orders | R20 market stall | `sanctuary_market.gd` | `/sanctuary/market/v1` (`listings`, `buy`, `cancel`, `trace`), `/sanctuary/orders/v1` | Stall props, item icons | `sanctuary/market` | SYSTEMS-01 #450 | O |
| R30 | Provisions (online town) | R20, R11 Prep | `ranked_combat.gd` `_refresh_provisions` | `/sanctuary/provisions/v1` | — | `sanctuary/` | SYSTEMS-01 #450 | O |
| R31 | Region map | R07, R20 toolbar | `canto_region_map.gd` | None (authored) | Region map art | `ui/` | SYSTEMS-01 #450 | L+O |
| R32 | Wallet link page | Browser `/wallet/link.html` (Java-served, not in Godot) | `server/service/src/main/resources/wallet/link.html` | `/wallet/challenge`, `/wallet/link` | — | `wallet/` inside the web client | WALLET-01 #453 | O |
| R33 | Item custody page: export, return, gift, cancel, receipts | Browser `/custody/v1/items.html` | `wallet/items.html`, `items.js`, `custody-core.mjs` | `/custody/v1/*` | — | `wallet/` | WALLET-01 #453 | O |
| R34 | LD counter: test LD deposit and withdrawal | Browser `/sanctuary/market/v1/bridge/market.html` | `wallet/market.html`, `market.js` | `/sanctuary/market/v1/bridge/*` (deposits, withdrawals, confirm, transaction) | — | `wallet/` | WALLET-01 #453 | O |

**Developer-only routes (not ported as player routes).** The title's hidden `Dev/Ranked` combat test (`boot.tscn` `Dev.visible = false`), F6 map review in `canto_campaign.gd`, the QA command-line flags (`--p3-*`, `--canto-campaign-test`, `--sanctuary-pair-test`, `--runtime-smoke`) and their drivers in `game/src/qa/`, and the `game/tests/` scripts. P15 keeps their purpose through browser test hooks owned by P16; they get no player route.

## 4. Visible outcome, persisted effects and parity evidence

Each route is accepted when the browser shows the same outcome and causes the same persisted effects as the Godot reference. The recovery rows are the ones P15 asks for explicitly.

| Route | Visible outcome to match | Persisted effects | Evidence needed for parity |
|---|---|---|---|
| R01–R05 | Menu order and focus wrap, consent once, key art, language switch applied at once, real loading progress | `user://settings.cfg` keys (§6) | Side-by-side captures (§8) and a settings round trip after reload |
| R07, R10 | The story plays T01–T15 in order; each contract unlocks the next; the Tidewarden aftermath plays ending, epilogue and hook | Story flags in memory only; the guild name is on the server (R08); contract settlements go to the local save | The golden campaign capture `golden-*` (§8) and the same trigger order in the browser log |
| R11 → R12 → R14 → R16 → R11 | Embark with the chosen rank order, explore, fight, extract, return to the hub with updated roster, wear, minerals and memorial | Local: receipt and company in `settlements-v1.json`, atomically; the run itself is memory-only. Online: server tables (roster, inventory, ledger) | Same replay/fixture IDs as P3/P6 (`build/p3-*`, `ExpeditionSessions.replay`) produce identical event streams; captures before and after |
| Recovery: Desperate Retreat from R13 | Warning text, then retreat result; the party returns, the fallen go to the Memorial, loot rules applied | Online: settlement row once; local: one receipt in `settlements-v1.json` | Retreat result, then roster, inventory and the next embark offered |
| Recovery: party wipe | Party wipe result; the Memorial lists the fallen; next embark needs living members | Online: permadeath recorded once | Same |
| Recovery: lost response online | The command is resent with the same `Idempotency-Key`, or `seq_gap` triggers a resync from `last_seq` | No duplicate command or reward | `expedition_remote.gd` behavior reproduced; server log shows one applied seq |
| Recovery: reconnect mid-expedition (online) | `_resume_coop` / `/expeditions/active` restores the current room or battle with legal actions | Server state unchanged | Capture after reload shows the same legal actions |
| R20–R30 | Each panel shows the server's view and its rejections as readable messages | Server tables per endpoint | One real write per group and one rejection (P15-SYSTEMS-01 AC4) |
| R32–R34 | Same states and receipts as the P14 pages | Chain receipts and server ledger | [P14 gate](evidence/P14_GATE.md) flows repeated in the web client |

**Offline persistence today.** The local runtime keeps a durable save. `LocalSettlement` writes `settlements-v1.json` (format `p3-local-settlement-v1`) in the Godot user folder (`%APPDATA%/Godot/app_userdata/Luna Dust/` on Windows) through a temporary file, `fsync` and an atomic move. It holds every settled expedition receipt, so an expedition is settled at most once even after a restart, and the Sanctuary company: roster with levels, experience and stress, recruits, Luna Dust spent and a revision. Older files without a company open with the founding company. Beside it the runtime keeps the dungeon cursors `canto-dungeon-v4-seeds`, `ossuary-<tier>-seeds` and `layout-v9-<scenario>` (with `.lock` files), and the client keeps `settings.cfg`, `onboarding.cfg` and the opt-in playtest log. **An expedition in progress is memory-only**: quitting mid-run loses that run, never a settled one. P15-LOCAL-01 must open existing `p3-local-settlement-v1` data or provide an import from it, keep the at-most-once receipt rule and the atomic write (P15-LOCAL-01 AC4).

## 5. Module dispositions

`KEEP DATA`: data or content used as is. `PORT`: hand-ported to TypeScript by behavior. `REUSE JAVA`: the Java code stays authoritative and the browser calls it. `DEV-ONLY`: not a player feature.

| Source | Disposition | Evidence |
|---|---|---|
| `game/src/session/local_runtime.gd` | **REUSE JAVA**, transport replaced. The process launch, ready file and loopback port have no browser equivalent; the rules in `rules.jar` are what must be reused (P15-ADR-01 decides how: TeaVM Worker or an alternative) | `OS.create_process`, `FileAccess` ready file, `HTTPRequest` to `127.0.0.1` |
| `game/src/session/local_session.gd` | **PORT** as the local adapter of the session interface | 5 s timeout, schema checks before and after |
| `game/src/session/remote_session.gd`, `expedition_remote.gd` | **PORT** to the shared browser transport | Token refresh, single flight, `Idempotency-Key`, `seq` resync |
| `game/src/session/wire_contract.gd` | **PORT** by replacement: Ajv over the same `contracts/wire/schema.json` | The hand-written validator covers a JSON Schema subset |
| `game/src/session/game_session.gd` | **PORT** (the interface) | One `exchange` boundary |
| `server/rules`, `server/runtime` (13,460 lines, JDK only: `java.util`, `java.nio.file`, `java.security`, `com.sun.net.httpserver`) | **REUSE JAVA** | Imports scanned at the baseline; no third-party library |
| `server/service` controllers | **REUSE JAVA** | Online authority for every O route |
| `contracts/**`, `content/**` | **KEEP DATA** | Versioned packs and schemas |
| `game/i18n/*.json` (`luna-strings-v1`, EN/VI) | **KEEP DATA** | Loaded by `loc.gd` |
| `game/assets/**` (897 PNG, 221 WAV, 20 OGG, 8 MP3, 2 FLAC, 5 fonts, 70 `.tres`) | **KEEP DATA** through the exporter. `.tres` SpriteFrames, AtlasTextures and fonts are converted, not copied | `.import` settings: lossless, no mipmaps, `fix_alpha_border` |
| `game/scenes/*.tscn` | **PORT** by reading layout and anchors into manifests | 14 scenes |
| `exploration/*` (campaign, map, terrain, dungeon room, projection, room, triggers, camera, rising dust) | **PORT** | R07, R12 |
| `presentation/*` (combat feedback, cinematics, VFX, status FX, boss art, arena, lighting, lantern, mining, title, ruins) | **PORT** | R14, R01 |
| `ui/*` player screens (combat HUD, exploration HUD, minimap, chart, notebook, stress, Sanctuary screen and panels, quest board, login, settings, pause, credits, loading, onboarding, confirm, kit selector, region map, guild form, focus, screen stack, detail layer) | **PORT** | R01–R31 |
| `ui/quest_board_fixture.gd` | **PORT** as the offline read-only preview (R27) | Reached by players in the story without a session |
| `settings/*`, `i18n/loc.gd`, `content/content_presentation.gd`, `scene_router.gd`, `launch_options.gd` | **PORT** (launch options become URL/route state) | — |
| `playtest_log.gd` | **PORT** as an opt-in local log (IndexedDB with export), only with consent | Player-visible privacy setting |
| `presentation/placeholder_art.gd` | **PORT** only for content that still uses placeholders | D-50 |
| `game/src/qa/*`, `game/tests/*`, `boot.tscn` `Dev`, F6 map review | **DEV-ONLY** | Hidden or flag-driven |
| Java-served wallet pages (`server/service/src/main/resources/wallet/*`) | **PORT** into the web client, keeping the same endpoints | R32–R34 |

## 6. Settings, input, scaling, mobile, accessibility, online and offline

| Area | Godot baseline | Browser disposition |
|---|---|---|
| Settings keys | `window_mode`, `scale` (1–4), `brightness`, `master`, `music`, `sfx`, `ambience`, `language` (en/vi), `hints`, `closeups`, `cinematic_intensity`, `shake`, `fast_combat`, `reduced_combat_motion`, `distortion_off`, `flicker_reduction`, `colorblind_icons`, `text_size`, `plain_warning`, `playtest_consent`, `consent_asked`, plus rebinds | All kept. `window_mode` becomes the Fullscreen API; `scale` becomes integer canvas scaling inside the viewport; storage moves to the web profile boundary that P15-BASE-01 documents |
| Input actions | `ui_accept`, `ui_cancel`, `walk_left/right/up/down`, `walk_run`, `strike`, `expedition_details`, `expedition_pack` (I), `expedition_chart` (M), `expedition_record` (G), `expedition_interact` (E); keyboard by physical key, gamepad buttons | Named actions on `KeyboardEvent.code`; the Gamepad API for controllers (P15-SYSTEMS-01 states support) |
| Scaling | 640×360 world, nearest filter, `canvas_items` stretch; the detail layer draws at 2× density and the UI renders at display resolution since #482 | Integer-scaled Phaser canvas with pixel art, DOM UI at device resolution |
| Portrait and mobile | Landscape desktop only; no touch handling in `game/src` | Mobile and portrait are out of the baseline. The browser shows a clear "landscape, keyboard or controller" message on unsupported layouts. Touch is a P15-SYSTEMS-01 disposition, not a parity item |
| Accessibility | Settings › Accessibility; focus frames and wrap; colour-blind icons; large text; plain warnings; flicker and motion reduction | Same options, plus DOM focus, screen-reader announcements for menus and results |
| Online versus offline | L routes: R01–R07, R09–R18, R27, R31. O routes: R08, R19–R26, R28–R30, R32–R34 | The browser labels O features as needing a connection (P15-SYSTEMS-01 AC3) |

## 7. Engine-dependent behavior that affects the port

| Behavior | Where | Browser consequence |
|---|---|---|
| Native process launch | `local_runtime.gd` `OS.create_process`, `OS.kill`, ready file, loopback HTTP | Impossible in a tab. The local rules must run in a Worker or another approved path (P15-ADR-01, P15-LOCAL-01) |
| Filesystem | `user://` settings, onboarding, playtest log, the local save `settlements-v1.json` and dungeon cursors written by Java; content read from the executable folder (`content_presentation.gd`, `combat_action_details.gd`, `remote_session.gd` `installed_pack_header`) | Settings in browser storage; packs fetched as versioned static files; the save `settlements-v1.json` and the dungeon cursors need a browser home |
| Input | Physical keycodes, joypad indices, custom mouse cursor (`scene_router.gd`) | `KeyboardEvent.code`, Gamepad API, CSS cursor |
| Shaders | 9 `.gdshader` files: `room_fog`, `terrain_blend`, `water_drift`, `combat_cinematic_vignette`, `combat_ground_shadow`, `dungeon_lantern_flame`, `ruins_hall_clouds`, `loading_dust`, `stress_desaturation` | Rewrite as WebGL pipelines or canvas effects; each needs a capture comparison |
| 2D lighting | `PointLight2D`, `CanvasModulate`, `LightOccluder2D` and `*_normal.png` normal maps in 10 scripts (`scene_lighting.gd`, `ranked_arena.gd`, `exploration_room.gd`, …) | Needs Phaser's light pipeline with normal maps or an equivalent; P15-ADR-01 must check it |
| Audio | Buses Master, Music, SFX, Ambience (`default_bus_layout.tres`); 96 MB of audio (WAV, OGG, MP3, FLAC) | Web Audio with a first-interaction unlock; WAV and FLAC should be transcoded for size |
| Reconnect | Polling (`_poll_coop`, `_poll_ossuary`, Sanctuary `_sync`), resync on `seq_gap`, refresh on 401 | Same polling over `fetch`; one refresh in flight per session across tabs |
| Asset import | Lossless, no mipmaps, nearest filter, `fix_alpha_border`; `.tres` SpriteFrames and AtlasTextures | The exporter must reproduce frame order, pivots, timings and atlas regions; a broken mapping fails the export with its source path |
| Threaded loading | `ResourceLoader.load_threaded_*` in `loading_screen.gd` | Lazy feature bundles and fetch progress |
| Window | 1920×1080 window override, fullscreen toggle, quit | Fullscreen API; no quit |

## 8. Reference captures and replays

All made from `c43fa439` with Godot 4.7.2 and the Windows package built by `validate_local.py --godot-only` (every Godot test passed) and `package_local.py`. Files and commands: [evidence/p15-baseline](evidence/p15-baseline/README.md).

| Routes | Reference | What it fixes |
|---|---|---|
| R01–R05, R13 | `capture_screens.gd`: title EN/VI, consent, Settings (display EN/VI, controls, accessibility), pause leave warning, loading, credits | Front-end layout, focus frame, both languages |
| R07–R10 | `validate_canto_campaign.py --render`: Z0 wake, Z4 approach, Z5 cold and lit hearth, guild naming, Ruins room, the four boss fights, Tide gauge close-up, Tidewarden aftermath; `campaign.jsonl` with the five settled contracts | `CANTO CAMPAIGN PASS 15 triggers, safe overworld, Ruins survey settled, 4 extracted boss contracts, Sanctuary epilogue`, then `dlg_ending`, `dlg_epilogue`, `dlg_hook` in order |
| R11, R12, R14, R16 and the Desperate Retreat recovery | `validate_expedition.py --render`: seeds 11, 29, 47, 65, 83 (full extraction) and a Desperate Retreat; exploration, combat and result captures for seed 11; each trace replayed by `rules.jar --expedition-replay` | State hashes in the evidence README. A browser run of the same seed and commands must produce the same hash |
| R20–R25 | Earlier captures [P6_307_SHARED_SANCTUARY](evidence/P6_307_SHARED_SANCTUARY/README.md) (two clients, party, expedition). They predate #482, which moved the Sanctuary into the world | Older reference only. P15-ONLINE-01 retakes them against a staging service built from the candidate |
| R26, R28, R29 | Godot tests `quest_board_test`, `quest_board_actions_test`, `sanctuary_forge_test`, `guild_profile_form_test` (pass at the baseline) | Behavior, not visuals. P15-SYSTEMS-01 adds captures |
| R32–R34 | [P14 gate](evidence/P14_GATE.md) and its [two-browser run](evidence/p14-gate/ac3/) | Wallet pages already run in a browser |

## 9. Wallet features against the P14 baseline

Release decision: **D-64 HOLD**. Devnet use is limited to the qualification candidate, wider activation needs the P13 14-day window and a new owner decision. So every wallet route in the browser stays *restricted* until that decision changes, and wallet-free play stays available.

| Feature | P14 status | Browser classification | Missing before the browser route can be accepted |
|---|---|---|---|
| Wallet link (challenge signature) | Ran through a page in the restricted pilot | Player-facing, **restricted** by D-64 | Client only: port R32 into the web client |
| Item export, return, gift, cancel | Ran through the item page in the restricted pilot | Player-facing, **restricted** by D-64 | Client only: port R33. Java endpoints exist (`/custody/v1/exports`, `/returns`, `/gifts`, `/items`, `/operations/{id}`, `/operations/{id}/cancel`) |
| Fixed-price sale (`list_item`, `buy`, `cancel_listing`, `expire_listing`) | Program verified, no player flow | **Program-only** | Java: prepare list, buy and cancel transactions, operation status and receipt projection for listings. Client: list and buy buttons on the item route |
| Funded on-chain orders (`fund_order` … `expire_order`) | Program verified, no player flow | **Program-only** | Java: prepare fund and cancel, server attestation already exists; status and receipt projection. Client: order route next to the ledger orders of R29 |
| Character records (`enrol`, `snapshot`, `retire`) | Program verified, no player flow | **Program-only** | Java: enrolment eligibility check, opt-in endpoint, snapshot and memorial triggers, status projection. Client: roster entry point in R11/R20 |
| Test LD deposit and withdrawal (LD counter) | Ran on devnet with Phantom (P12 pilot) | Player-facing, **restricted** by D-64 | Client only: port R34 |
| tLD reward mirror | Server-side on settlement | No route (automatic) | None |
| tLD → devnet SOL conversion | Endpoint exists (`conversion`), no page | **Restricted**, no player route | Client route if the owner keeps it in scope |
| Earlier weapon bridge (`/bridge/v1`) | Frozen with `bridge_migrating` after the P14 migration | **Not ported** (retired path) | None |
| Ecosystem API (`/integrations/v1`) | For outside tools | Not a player route | None |
| Crafting orders in the LD ledger (no wallet) | Player-facing in Godot (R29) | Player-facing, independent of chain readiness | Covered by R29 |

## 10. Findings for downstream issues

- **The New Game route needs an account at Z5.** The story signs in to name the guild (T15) and to buy provisions. A fully offline browser run cannot pass T15 today. P15-LOCAL-01 must either keep this behavior and label it, or the owner changes scope.
- **A local save exists and must survive the port.** `settlements-v1.json` (`p3-local-settlement-v1`) holds receipts and the Sanctuary company; only the run in progress is memory-only (§4). Players with desktop saves need an import path into browser storage.
- **The local runtime is plain JDK code**, except `com.sun.net.httpserver` in `RuntimeServer` and `java.nio.file` for the seed cursor and replays. The rules entry points (`RankedSessions`, `ExpeditionSessions`) are the reuse target for P15-ADR-01.
- **`onboarding_panel_test.gd` depends on the machine's saved language.** With `language=vi` in the real `user://settings.cfg` it fails ("Tiếp" instead of "Next"). The reference build was made with a scratch user-data folder; the test itself is unchanged.
- **Seeds no longer change the main route.** At the baseline all five seeded expeditions take the same eight moves (`south, west, west, south, west, south, west, south`), so the last check of `validate_expedition.py` fails ("Expected different generated main routes"). Every case still passes and replays. This follows the dungeon changes in #481/`a68811cf`; whether the check or the generator is right is a design question outside P15. The browser must match whichever the candidate does.
- **Assets are large**: 96 MB of audio and 87 MB of art before conversion. P15-ADR-01 sets the download budget and P15-BASE-01 the transcoding rules.
