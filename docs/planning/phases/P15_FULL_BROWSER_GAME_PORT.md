# P15 — Full Browser Game Port

> Planned against `550fbdf`. Port the playable Godot product surface to a browser-native TypeScript client. Godot remains the reference and existing desktop distribution during the migration. The exit covers the whole player-facing feature inventory, not just the submission route.

## 1. Overview

| Entry | Exit | Gate |
|---|---|---|
| Current Godot/Java client baseline; P14 API frozen for wallet integration. | The current playable game runs through a public HTTPS browser client: from title to full Canto I, solo/co-op, Sanctuary and all inventoried player surfaces, including the approved Solana UI. | `P15-GATE-01` |

Sources: [technical architecture](../../TECHNICAL_ARCHITECTURE.md), [ADR baseline](../ARCHITECTURE_BASELINE.md), [Canto I production](../../CANTO_I_PRODUCTION_SPEC.md), [repository layout](../../REPOSITORY_LAYOUT.md), [wire contract](../../../contracts/wire/README.md), [Godot project](../../../game/project.godot), [Java parent build](../../../server/pom.xml).

## 2. Architecture and libraries

| Boundary | Proposed implementation |
|---|---|
| Browser client | New `web-game/` workspace with npm lockfile, Vite, TypeScript strict mode and Phaser 3 for the 2D world, tilemaps, cameras, sprites, animations, lighting presentation and input. Use native HTML/CSS for menus, dialogue, settings, screen-reader announcements and accessible forms. Use Web Audio through the Phaser audio layer and retain explicit first-interaction unlock. |
| Content and assets | Vite-managed PNG/WebP, audio, fonts and versioned JSON manifests. A small Node exporter reads the Godot source assets/scene reference data and emits atlases/maps/palettes/pivots/animation timings into the browser schema. Use Phaser Tilemaps and texture atlases; use Sharp only if the exporter needs deterministic atlas transformations. Preserve existing licenses, credits, localization IDs and content-pack identity. |
| Online transport | Same-origin `/api` reverse proxy, browser `fetch` with abort/timeout, versioned commands/read models via `contracts/`, Ajv for JSON Schema runtime validation, reconnect/resume using the existing contract. Keep Spring Boot, Java rules/runtime, PostgreSQL, pack delivery and authority for combat, outcomes, inventory and economy. |
| Local story and offline | Replace the desktop-only Java process launcher with a browser adapter implementing the same session interface. Investigate TeaVM in a dedicated Worker for the pure Java rules/runtime subset, IndexedDB through `idb` for local state, service worker for pinned cached packs. TeaVM compatibility with the baseline Java 25 project is a decision to prove, including reflection/library assumptions; it is not an accepted baseline yet. If it fails, choose and document a compatible reuse path or obtain an explicit scope change. Do not silently drop current offline behavior or substitute a second rules implementation. |
| Wallet | Consume P14's signing/receipt API. Use `@solana/kit` and the Wallet Standard adapter appropriate to the accepted P14 stack, preferably `@solana/kit-plugin-wallet` after confirming interface compatibility. Browser holds no treasury credentials. |
| Hosting | Vite static build on HTTPS CDN or Render Static Site, with same-origin API proxy through the hosted service or an edge gateway. Hash immutable assets, revalidate HTML/pack pointers, retain previous deploy for rollback. The phase records exact library versions, browser support and build prerequisites once research resolves them. |

Architecture direction: hand-port GDScript presentation/state glue to TypeScript by behavior, never by bulk transpilation. Reuse the Java rules and the wire/content data. Compare the existing Compatibility renderer and the official single-thread Godot Web export during the initial decision. A Godot Web export can provide a migration/reference build; it still contains Godot/WebAssembly with browser constraints and does not satisfy the agreed browser-native output by itself.

### 2.1 Source-to-target starting map

This is the current source-reading baseline, not the complete parity register required by AUDIT-01.

| Existing source | Proposed destination and conversion |
|---|---|
| `game/project.godot`, `game/scenes/boot.tscn`, launch settings, autoloads and input map | `web-game/src/app/` with TypeScript boot/route state, named input actions, DOM settings and Vite entry. Reimplement Godot lifecycle hooks as explicit scene mount/teardown. |
| `game/src/session/game_session.gd`, `wire_contract.gd`, `remote_session.gd`, `expedition_remote.gd` | `web-game/src/session/`, shared `contracts/wire/` data and a `fetch` adapter. Translate exchange, timeouts, identity/retry and resync. Keep the current command sequence and identity semantics. |
| `game/src/session/local_runtime.gd`, `local_session.gd`, `server/rules/`, `server/runtime/` | Alternate session adapter with a browser Worker, same reducer/projection behavior and a separate offline save namespace. Replace native process creation/readiness with Worker initialization and a version handshake. |
| `game/src/exploration/canto_campaign.gd`, `canto_map.gd`, `canto_dungeon_room.gd`, combat and presentation scripts | Phaser expedition and battle scenes, renderer adapters for server snapshots, versioned tile/sprite manifests derived from scene resources. Translate only presentation logic and controls. |
| `game/src/ui/shared_sanctuary.gd`, `hosted_quest_board.gd`, `sanctuary_trade.gd`, `sanctuary_market.gd`, `sanctuary_forge.gd`, `sanctuary_recovery.gd` | DOM/Phaser Sanctuary screens over the same Java endpoints and new accepted P14 receipt contract. Map every panel action and event to an explicit UI state. |
| `game/src/i18n/loc.gd`, `game/i18n/`, project input/audio/display settings | Keep translation keys and text, load via browser adapter, replace Godot settings persistence with the approved web profile/storage boundary and browser accessibility support. |

## 3. Workstreams and dependencies

| Key | Depends on |
|---|---|
| [P15-AUDIT-01](#p15-audit-01--read-and-map-the-godot-source) | P14 interfaces can develop in parallel |
| [P15-ADR-01](#p15-adr-01--choose-the-browser-architecture) | AUDIT-01 |
| [P15-BASE-01](#p15-base-01--build-the-browser-shell-and-pipeline) | ADR-01 |
| [P15-PLAY-01](#p15-play-01--port-canto-and-combat-presentation) | BASE-01 |
| [P15-ONLINE-01](#p15-online-01--port-online-sanctuary-and-co-op) | BASE-01, PLAY-01 interfaces |
| [P15-SYSTEMS-01](#p15-systems-01--port-the-complete-player-facing-surface) | BASE-01, PLAY-01 interfaces |
| [P15-WALLET-01](#p15-wallet-01--connect-the-browser-to-devnet) | BASE-01, P14-GATE-01 |
| [P15-LOCAL-01](#p15-local-01--replace-the-native-local-runtime-path) | ADR-01, BASE-01 |
| [P15-DEPLOY-01](#p15-deploy-01--deploy-and-operate-the-browser-build) | PLAY-01, ONLINE-01, SYSTEMS-01, WALLET-01, LOCAL-01 |
| [P15-GATE-01](#p15-gate-01--verify-full-web-parity-in-one-pass) | all P15 work |

PLAY, ONLINE, SYSTEMS, LOCAL and WALLET can proceed against shared interfaces after BASE. Keep a single parity inventory and a single end-of-phase candidate.

## 4. Issue specifications

### P15-AUDIT-01 — Read and map the Godot source

Read `game/project.godot`, export presets, launch scenes, autoloads, active `.tscn/.tres`, GDScript, shaders, localization, audio and assets before implementation. Trace native runtime, Java entry points, contracts and reachable screens; separate developer fixtures from player-facing behavior.

**AC**

- [ ] Inventory each reachable route from `boot.tscn` to game/ending, and assign each a source path, Java/contract dependencies, assets, web destination and an owning issue. Include settings/inputs, portrait/UI scaling, mobile interaction scope, online/offline and accessibility.
- [ ] The inventory explicitly maps `game/src/session/{local_runtime,local_session,remote_session,wire_contract}.gd`, expedition/campaign, Sanctuary/Quest Board/trade/forge, and remaining user-facing modules to KEEP DATA, PORT, REUSE JAVA or DEV-ONLY, with evidence.
- [ ] Every Godot engine-dependent behavior that affects visuals or browser deployment is noted: process launch, filesystem, input, shader, audio, reconnect and asset import rules. Record representative screenshots/replays for parity comparison.
- [ ] Freeze the parity baseline by commit, Java API/wire schema and Canto pack version. Inventory each route against that baseline with the visible outcome, persisted effects and evidence needed to confirm parity. Include both normal and recovery paths, such as retreat through roster, inventory and the next embark.
- [ ] Refresh the source inventory against the completed P14 baseline. Mark each wallet feature as player-facing, program-only or restricted by the release decision. Identify which Java endpoints and client surfaces need implementation before the corresponding browser route can be accepted.

### P15-ADR-01 — Choose the browser architecture

Compare browser-native Phaser/TS against Godot Web export, including source adaptation cost, rendering, Wallet Standard, offline Java reuse and deployment. Prove technical viability without building the formal case suite.

**AC**

- [ ] ADR resolves exact dependency versions and rationale, shared authority, API security/topology, deployment, browser support and rollback. It distinguishes engine export from code migration.
- [ ] A minimal spike demonstrates one Godot tile/sprite/pivot/animation transfer, one contract round-trip and one rendering of the corresponding Java state.
- [ ] For local/offline parity, document a feasibility result using the actual Java source/bytecode and pack format. If TeaVM fails, identify an alternative with a decision and evidence before LOCAL starts. No parity item silently disappears.
- [ ] Record the reuse decision for new platform or library needs: existing workspace code, built-in browser/engine API, an already selected library, then a new dependency or custom code if justified. Compare compatibility, maintenance and bundle cost. Use decorators or annotations only when the selected framework supports them, the TypeScript decorator mode is stated, and they remove a concrete repetition without obscuring execution order.
- [ ] Extend the offline feasibility spike to load a real Canto pack, execute one representative authoritative decision, persist its result and restore it. Record Java/toolchain limits, required adapters and the fallback decision if parity fails.
- [ ] Freeze a performance baseline and targets with named device, browser, viewport and network. Include time to first controllable play, initial downloaded bytes, representative heavy-scene frame time and memory after repeated scene transitions. Record measurement scripts or reproducible steps for DEPLOY-01.

### P15-BASE-01 — Build the browser shell and pipeline

Create Vite/TypeScript/Phaser shell, renderer adapter, DOM UI, asset/content export and Java API/session clients.

**AC**

- [ ] Reproducible command flow `npm ci` → typecheck → Vite build generates static assets and manifests from pinned dependencies. Build output and source have explicit repo locations.
- [ ] When `web-game/` is created, update the [repo layout](../../REPOSITORY_LAYOUT.md) and the `TOP_LEVEL` convention check in the same change. Keep this application distinct from the existing landing site.
- [ ] Converter produces validated public assets with stable IDs and documented anchor/pixel scaling rules. A bad scene/content mapping fails the conversion with a source path.
- [ ] Boot, title and initial screen use shared routes, locale, accessibility/input settings and common session adapter. Network errors and update handling show actionable state.
- [ ] Deliver a feature-oriented folder map and document allowed imports. Keep browser boot/routing, feature screens, Phaser rendering, API/session adapters and shared assets/contracts in clear areas. Shared modules must not import feature screens; keep Java authoritative and avoid circular imports. Add only folders with a real consumer.
- [ ] Commit a small code conventions guide and working TypeScript strict, lint and format checks with reproducible npm commands. Share behavior at its existing boundary; add helpers only for reused logic or a meaningful boundary. Avoid per-feature HTTP clients, pass-through wrappers and copies of Java game rules.
- [ ] Implement and use one shared browser HTTP transport for auth/session hooks, timeout and cancellation, response validation and typed failures. Put typed read/write calls in feature API modules. Demonstrate a real screen that reads from and updates Java state via these modules. Keep gameplay commands as domain operations; do not introduce generic CRUD infrastructure without a shared use case.
- [ ] Handle errors where recovery or context exists. Normalize network, unauthorized, validation and server failures at the transport or adapter boundary; render expected failures from typed results. Do not silently swallow failures or repeat catch-and-rethrow across screens. Retry reads only when appropriate; retry writes only where the backend contract makes the operation idempotent.
- [ ] Make scene and route lifecycles explicit. On exit, release feature-owned listeners/timers, abort obsolete requests and prevent late responses from changing the next screen. Keep the boot path small by loading heavy feature packs when needed. Demonstrate entering, leaving and re-entering the sample screen without duplicated callbacks or stale state.
- [ ] Update the relevant README with structure, run/build/lint commands, the example API flow and its limitations. Record a representative startup or bundle baseline for P15-DEPLOY-01. Use one integrated sample and existing build checks here; the formal cross-browser cases remain in P16.
- [ ] Document the browser credential/session strategy against Java's rotating refresh tokens. Concurrent 401 responses share one in-flight refresh per session; if tokens can be shared across tabs, define coordination or separate sessions. On logout or account switch, clear tokens and private player state and prevent old requests from updating the new session.
- [ ] The real Java-backed sample must demonstrate read, domain write and recovery after an expired access token or a lost response. An eligible write retry reuses the existing Idempotency-Key and payload. Where commit status is unknown and safe retry is unavailable, query authoritative state before allowing a repeat action.

### P15-PLAY-01 — Port Canto and combat presentation

Port playable exploration and turn-based combat behavior from the Godot reference, including light, intent, stress, loss, retreat and Chronicle outcomes.

**AC**

- [ ] Entire current Canto I content can be entered, explored and finished with supported outcomes. Story, boss routes, UI cues, audio and transitions come from the mapped content.
- [ ] Client sends typed commands and animates authoritative transitions; browser frames, prediction and reconnect never determine or change combat outcome, rewards or permanent loss.
- [ ] Reference output shows matching party setup, encounter/retreat and settlement using the existing replay/fixture IDs. Include readable light/stress/intent cues and state after failure.
- [ ] Apply authoritative snapshots and events in sequence even when animation, background tabs, reconnect or reload interrupt presentation. On a new snapshot, cancel or fast-forward obsolete presentation without reissuing gameplay commands. A mid-turn reload restores current legal actions.
- [ ] Attach parity evidence for retreat or defeat through the server settlement result, roster, inventory and next available action. Keep visual transitions separate from command submission and durable consequences.

### P15-ONLINE-01 — Port online Sanctuary and co-op

Port account/session, co-op lobby/presence, join/rejoin, shared Sanctuary and synchronized expeditions using existing service paths.

**AC**

- [ ] Account, reconnect and co-op invitations/acceptance work on two independent clients under the same backend. Returning to synchronized state does not duplicate commands or rewards.
- [ ] Shared outcomes, trade and recovery follow the server's existing permissions and transaction rules, with parity rows for timeout, abandonment and rejoin behavior.
- [ ] The player can complete, fail or retreat from a co-op adventure and see consistent party/roster/inventory results on both clients.
- [ ] Cover a write committed by Java whose response never reaches the browser, plus concurrent commands from two tabs or clients. Document when to retain the command or idempotency key, reject stale actions and fetch a fresh authoritative snapshot.
- [ ] After rejoin, both clients converge on the same run, legal actions, exit result, roster and inventory. Define which pending UI state clears at resync and which receipt or sequence identifies a command that already applied.

### P15-SYSTEMS-01 — Port the complete player-facing surface

Deliver the remaining mapped systems: onboarding/tutorial, recruitment, inventory/equipment, Chronicle, guild and Quest Board, bounty/recovery, trade, forge, market/order, settings, languages and all other active player routes.

**AC**

- [ ] Every inventoried user-facing module has a reachable route, status and mapped implementation. The web client respects the existing eligibility and availability of each feature.
- [ ] Keyboard/mouse, browser focus, readable canvas/DOM scaling, localization and settings parity are demonstrable. Gamepad and touch support have explicit dispositions against the existing product targets.
- [ ] Manual browsing does not depend on locally installed Godot, Java or a developer menu. Player affordances show where a feature requires online access versus being available offline.
- [ ] Track acceptance by feature group rather than route existence alone. Each group records the supported read, mutation or explicit read-only state, eligibility or permission rejection, empty/error presentation and online/offline behavior against the parity baseline. Include at least one real write outcome per applicable group.
- [ ] Use BASE-01's shared transport, input and UI lifecycle conventions across feature groups. Record any difference from the Godot baseline with its reason and which downstream route or evidence it affects.

### P15-WALLET-01 — Connect the browser to devnet

Implement P14 wallet and item/character surfaces in the web client using the accepted SDK and versioned service contract.

**AC**

- [ ] Visible, reachable flows for applicable NFT equipment/character registration or export, wallet link, sale/transfer, return, list/order/receipt and states are mapped against P14. Explain custody and character limitations in context.
- [ ] Wrong wallet/cluster, cancelled signing, reload, delayed finality and retry display the correct status and recover via existing operation ID.
- [ ] A URL can show the same asset flow and Explorer receipts without installation. Whether mutations are open or restricted reflects P14 activation, with wallet-free play still available.
- [ ] Own the Java endpoints and browser wiring needed for P15 sale/list, character records and funded orders where P14 verified the program but does not yet expose a player flow. Build or extend only the missing preparation, status and receipt projection paths. Keep wallet-free equivalents and feature availability independent of chain readiness.
- [ ] Provide a per-action table naming the Java endpoint, transaction builder, required signer(s), authoritative state, operation identity and finalized receipt. Apply state only from verified receipts and prevent duplicate item or ledger effects across retries. Keep program-only or restricted routes labelled until the implemented path passes qualification and the applicable Owner rollout decision permits access.

### P15-LOCAL-01 — Replace the native local runtime path

Deliver current supported standalone/offline experience in browser according to the approved ADR. Browser local saves are scoped to the local profile.

**AC**

- [ ] The local session talks through the mapped contract without launching a native process. Required code/assets are cached with pack versioning and storage failure is visible.
- [ ] A supported local journey can be resumed after reload and played after network loss once cached. Offline saves can be backed up/reset, and no local save can grant online resources.
- [ ] The same golden rule outcomes are reproduced where the offline runtime is supported. Any requested change to scope is recorded explicitly before phase acceptance.
- [ ] Define save, pack and runtime compatibility and show how old supported saves open or migrate. Before an unsupported upgrade, expose backup/recovery and keep the last readable save. Store snapshots atomically so a failed write or interrupted migration preserves the prior valid state.
- [ ] Handle unavailable, full or cleared browser storage with a recoverable state and a discoverable save export/import path. Keep local saves isolated from online credentials and economy. Cache versioned static packs without caching authenticated API responses.

### P15-DEPLOY-01 — Deploy and operate the browser build

Ship a production-like HTTPS build without requiring a desktop download. Keep the previous browser artifact, deployment configuration and release manifest.

**AC**

- [ ] The URL serves immutable versioned assets, correct content types, same-origin API routing and proper caching. Fresh session, hard reload and update on a later version are documented.
- [ ] Release notes record browser/viewport support, asset-size and startup measurements, rollback/cutover steps, and hosting constraints; unsupported cases receive a clear message.
- [ ] Monitoring distinguishes frontend load/error, API readiness and chain outage, and rollback retains the last known playable browser build.
- [ ] Measure the deployed candidate against ADR-01's device/network and budgets, including time to first controllable play, initial bytes, heavy-scene frame times and memory after repeated scene changes. Attach raw observations and identify the deploy/commit measured.
- [ ] Publish the supported web build, Java API, pack and save compatibility matrix. Rehearse an old tab during deployment and rollback with existing browser caches. Namespace and retire incompatible cached packs without caching private authenticated responses; prevent service worker updates from mixing incompatible client and pack versions mid-session.
- [ ] Record enough deploy and runtime context to distinguish client load, API rejection, pack incompatibility and chain unavailability: version plus safe correlation IDs where available. Do not include tokens or player identifiers in shared evidence.

### P15-GATE-01 — Verify full web parity in one pass

Review the integrated build against the entire inventory. Reuse P3/P5/P6/P11 fixtures and the P14 evidence. New formal browser cases are authored and run once in P16.

**AC**

- [ ] All player routes in the inventory are dispositioned with evidence; no reachable feature or supported mode is silently omitted. Gates and known exceptions are recorded.
- [ ] On a fresh supported browser, record solo full Canto/ending, two-client co-op, Sanctuary/commerce, wallet-free flow, approved Solana behavior and offline/local parity.
- [ ] Compare representative Godot and browser read-model/replay outcomes. Publish the browser build SHA, bundle and code links, known limitations and exact rollback target.
- [ ] Treat loss of a supported save, duplicate command effects or credits, mismatched inventory, divergent co-op settlement and a rollback that cannot play as gate blockers. Verify the shared integrated candidate with existing fixtures and the focused recovery evidence attached to upstream issues.
- [ ] Publish one evidence manifest linking the browser and Java build, wire schema, pack, local save version, applicable Solana configuration and recovery or rollback target. Record any approved exceptions with their owner and effect on parity. Reserve the new formal cross-browser test catalogue and consolidated submission run for P16.

## 5. References and testing boundary

[Phaser TypeScript/Vite template](https://github.com/phaserjs/template-vite-ts), [Godot Web export](https://docs.godotengine.org/en/latest/tutorials/export/exporting_for_web.html), [Vite deployment](https://vite.dev/guide/static-deploy.html), [Solana frontend SDK](https://solana.com/developers/docs/frontend), [TeaVM overview](https://teavm.org/docs/intro/overview.html). Feature issues attach implementation evidence and run necessary build/compile/schema checks. Formal case authoring and the consolidated cross-browser run are P16. Performance budgets and exact support are frozen in ADR-01 from measurements, not inferred from the desktop archive.
