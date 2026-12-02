# Luna Dust — Technical Architecture

> Labels: [/README.md](../README.md). Godot, a dedicated backend, and a **Java backend (C-13)** are CONFIRMED. The rest is PROPOSED.
> **Client and rules contract:** Java owns authoritative rules and previews. The Godot client and the Java authority share one wire contract, [`contracts/wire`](../contracts/wire/README.md), whose payloads carry the version tag `v2`. The P2 contracts v0 and v1 and the P2 vertical slice that used them were removed in the repository cleanup. [Architecture baseline](planning/ARCHITECTURE_BASELINE.md)
> **Current state (2026-11-20):** no code exists. Third-party claims marked ⚠ must be re-verified when the work starts.
> The earlier full draft (DDL schema, endpoint list, Solana delegate analysis, key management, deployment) is in `archive/v1/TECHNICAL_ARCHITECTURE.md`.

## 1. Principles [A]

1. **One authoritative rules definition.** A deterministic Java rules layer resolves outcomes and computes authoritative previews. Godot sends commands and presents the returned ordered events and state (ADR-01).
2. **The Java backend is the final authority** for persistent and economic outcomes: loot, death, extraction, rewards, burns, Luna Dust. The client is never trusted to decide them.
3. **Effectively-once outcomes:** database transactions for atomic commit, plus sequence numbers, idempotency keys, deduplication, and resumable settlement (ADR-07). Exactly-once *execution* is not assumed.
4. **Content is data.** Classes, enemies, items, regions, quests, dialogue references, and modifiers live in data files. A new Canto or live event is mostly new data, not new code.
5. **Boring technology.** A modular monolith, PostgreSQL, Redis. No microservices, no real-time netcode, no on-chain gameplay.
6. **Reuse the rules core online.** The prototype starts a bundled Java runtime and uses loopback HTTP/JSON. P5 can host the same framework-free rules with the online backend.

---

## 2. Godot client [A]

- **Version:** pinned Godot 4.7.2 standard edition. Upgrade only between milestones. Desktop first.
- **Language:** typed GDScript per **ADR-02**.
- **Architecture** (to be refined by P1 research R-1…R-3):
  - `SceneRouter` (autoload) moves between Boot → Title → Sanctuary → Prep → Expedition (Exploration ⇄ Combat) → Settlement.
- **Session abstraction:** the local session uses the bundled Java runtime over loopback HTTP/JSON. The remote Java session is planned for P5. Both use the same presentation path.
  - **Event-driven presentation:** the authoritative rules layer returns domain events (`AttackResolved`, `StressChanged`, `EnteredLastBreath`, `CharacterDied`…). Presenters animate them from a queue and never compute outcomes.
  - UI: Godot `Control` scenes with one shared Theme. No heavy UI framework.
- **Repository layout (create folders only when needed):**

```
content/               # authoritative JSON gameplay data and schemas (ADR-04)
  core/                # systems data: classes, skills, traits, status effects, modifier vocabulary
  cantos/canto_01/     # regions, rooms, enemies, items, quests, dialogue refs, strings
game/                  # Godot project (assets/, scenes/, src/)
server/                # Java backend (framework per ADR-08)
tools/sim/             # headless balance simulator using the authoritative rules
docs/
```

The authoritative rules live in Java (ADR-01). Folder names are illustrative.

- **Saves:** in the prototype, a local versioned save with no manual slots (no save-scumming). From Canto I, the server holds the state and the client caches only settings.
- **Offline is not a shipping mode.** The local session exists for the prototype, tests, and the simulator. It must not shape Canto I architecture. Canto I is planned as online with an account (provisional, OQ-40).

### 2.1 Localisation (D-42, #287)

- **Languages:** English (default) and Vietnamese. The title "Luna Dust" is never translated.
- **String tables:** `luna-strings-v1` JSON, one file per pack and locale: `{"format": "luna-strings-v1", "pack": "<pack>", "locale": "en"|"vi", "strings": {"<id>": "<text>"}}`. Client tables are `game/i18n/ui.<locale>.json`; a Canto pack ships its own as `content/cantos/<dir>/strings/<locale>.json` (pack `canto1`, etc.).
- **IDs:** client `ui.<screen>.<name>`; content `<pack>:<area>.<name>` (ADR-04 part 2, e.g. `canto1:item.itm_003.name`). Lowercase `a-z 0-9 _ .` only. IDs follow pack versioning: never reused, deprecated not deleted. Formatted strings use `%s`/`%d` with the same placeholders in both languages.
- **Runtime:** the `Loc` autoload (`game/src/i18n/loc.gd`) loads every table into Godot `Translation`s; `Loc.load_table(path)` adds a pack's tables when the pack loads. A Control whose text is an ID is translated by Godot and follows a language switch at once; code that formats text uses `tr(id) % args` and re-renders on `NOTIFICATION_TRANSLATION_CHANGED`. `Loc.set_language(code)` switches without a restart and saves `user://settings.cfg [general] language`. Missing Vietnamese falls back to English (`internationalization/locale/fallback`).
- **Overflow boxes:** `game/i18n/ui.boxes.json` gives each client ID the width and line count of the Control that shows it. Strings wrap and never truncate.
- **Fonts:** Be Vietnam Pro Regular for UI and dialogue text, Ark Pixel for pixel-art titles and signs, and GNU Unifont for headings and fallback glyphs. Licences: `game/assets/fonts/LICENSES.md`.
- **Checks:** `scripts/ci/validate_strings.py` (format, EN/VI parity, IDs, placeholders, untranslated title, boxes, and a scan for hard-coded UI text) and `game/tests/i18n_test.gd` (glyph coverage, overflow in both languages, runtime switch). `game/tests/capture_glyphs.gd` renders every Vietnamese letter at 13 and 16 px.

### 2.2 Settings, front end and the detail layer (#299)

**Settings**
- `GameSettings` (`game/src/settings/game_settings.gd`) is the only owner of player options (spec §4.4 item 1).
- `GameSettings.value(key)` reads an option. `set_value(key, v, persist := true)` validates, saves to `user://settings.cfg` and applies at once. With `persist` false the change lasts one session; command-line QA flags use this.
- Global options apply in the class: window mode and scale, the Master, Music, SFX and Ambience buses (`default_bus_layout.tres`), language (via `Localization`), text size (13 px or 16 px Be Vietnam Pro on the project theme), and controls.
- Local consumers listen to `GameSettings.bus.changed(key, value)` through a method, so the link ends when the node is freed:
  - `CombatFeedback`: shake, flicker reduction, close-ups;
  - `StressPresentation`: plain warnings, distortion off;
  - `CombatHud`: colour-blind status colours;
  - `OnboardingPanel`: tutorial hints;
  - the play scene: brightness.
- Shared state is kept in `Engine` metadata, because Godot can unload a static-only script and re-run its static initializers. Tests call `GameSettings.use_file(scratch)` so they never touch the player's file.
- **Controls:** `GameSettings.ACTIONS` can be rebound to one keyboard key and one controller button each, saved in `[controls]`.
  - `ui_accept` and `ui_cancel` carry controller A and B.
  - Walking has D-pad defaults, run is X and strike is Y.

**Screens** (UI kit theme #298)
- **Title:** `scenes/boot.tscn` with `runtime_boot.gd`. It reports each choice on `menu_chosen`. The QA flags still open play scenes directly.
- **Settings:** `SettingsScreen`.
- **Pause:** `PauseMenu`, opened by Esc, B or the Menu button in `ranked_combat.gd`. In an expedition, quitting sends a Desperate Retreat after a warning. In combat, quitting is not offered.
- **Loading:** `LoadingScreen.change_scene(tree, path, region)` uses a threaded load. `report(fraction)` takes download progress. It shows no fake delay.
- **Other:** `ConfirmPanel` (confirm left, cancel right), `CreditsScreen`, the one-time playtest consent, and `KitSelector`. `UiFocus.later` moves focus safely after a scene change.
- **Online** on the title adds `--online=<luna_dust/online/url>` through `LaunchOptions` (default `http://localhost:8080`, local staging).

**Detail layer** (D-43, D-49)
- Gameplay keeps content scale mode `viewport`: the 640×360 world grid, scaled by whole numbers.
- While a screen made of 2×-density art shows (the title or loading screen), `DetailLayer.enter()` switches the window to `canvas_items`. The same layout is then drawn at screen resolution, so a 2× art pixel (scale 0.5) covers one screen pixel at 720p.
- At odd factors (1080p) detail art uses linear filtering, standing in for sharp-bilinear.

**Tests:** `game/tests/frontend_test.gd` covers:
- every title and pause path by keyboard, mouse and controller;
- real loading progress with no delay;
- every option persisting and applying;
- a scan that finds no switch, checkbox or toggle outside Settings.

`game/tests/capture_screens.gd` renders the captures and checks that window scale applies live.

**Scene lighting** ([#328](planning/issue-context/ISSUE-0328.md))

`SceneLighting` builds the warm lamps, cold moonlight and crystal glow using the
material roles and regional tints in `assets/art/palette.tres`. Exploration
and combat combine those sources with a `CanvasModulate` driven by the same
four light bands used by combat. Existing skill flashes and distortion remain
in the presentation layer. Reduced flicker holds animated light energy steady.

Exploration casts shadows from authored prop footprints or blocked tiles.
On the map, actor occluders follow the sprite's footprint. In combat, each
ground shadow projects the active animation frame from its resting foot line
and fades with distance. The Awakened stays shadowless. The approved Knight and Awakened
atlases supply deterministic normal maps via `tools/art/derive_hero_normals.py`.
The sprite colour atlases and rule data are unchanged. The expedition
validator's `--compare-lighting` mode replays the same route with light enabled
and bypassed and checks the authoritative hashes.

[Light-band captures](planning/phases/evidence/P65_GD01_LIGHTING.png) ·
[Lighting comparison](planning/phases/evidence/P65_GD01_LIGHT_COMPARE.png) ·
[Stress frame timings](planning/phases/evidence/P65_GD01_FRAME_TIMINGS.json)

## 3. Authoritative rules layer [A principles and ADR-01]

Illustrative interface (language-neutral):

```
create(setup, seed, content, activeModifiers) -> ExpeditionState
apply(state, command)                         -> (newState, domainEvents)
settle(finalState)                            -> SettlementResult   // deaths, burns, loot, XP, reward basis
```

- Pure and deterministic: no I/O, no clock, **integer math only**, an in-house PRNG. **Per-action seeding** (`hash(expeditionSeed, seq)`) means a retried action yields the same result, so there are no crash-reroll exploits.
- Keep authoritative resolution and previews in the same Java rules implementation. Bind persistent outcomes to server-owned setup, seed and versions.
- **Modifier vocabulary** (first hooks in P2, ADR-12): the rules support a fixed, versioned set of modifier types (e.g., light decay ×, enemy family weight ×, stress source ×, reward ×, hazard on/off, room-tag weight). World Director events and Canto content combine these by data. **A new combination needs no client update. A new modifier *type* needs a code release.**
- **Versioning:** each expedition records `rules_version` and `content_version`, and finishes on the version it started with.
- **Tests:** formula unit tests, property tests (invariants), golden replays (same seed + commands → identical state hash on every OS), and dungeon-generation invariants.

The framework-free P2 module lives in `server/rules/`. Its exploration reducer takes a state and a move, and returns new state with ordered events or the original state with an explicit error. The first state hash is SHA-256 of the seed, accepted sequence and room ID as UTF-8 fields, each terminated by LF. Golden replays compare the command and event trace as well as this state hash. Java's unsigned remainder preserves the measured xorshift32 draws; ordinary integer division truncates toward zero. Run the golden replay with `python scripts/ci/validate_local.py --java-only`.

The 1v1 battle consumes the same catalog. Enemy actions and round initiative rolls are resolved within the current accepted command's random stream. The preview reads the same hit function as resolution. The P2 placeholders use neutral attributes (10), with a provisional −10 accuracy penalty at Last Breath and an already-authored effective deathblow resistance. Protection rounds up after base and critical damage use integer truncation. These placeholder values are available for later GDD validation.

## 4. Canto content architecture [A]

The core catalogue is `content/core/catalog.json`, with shape declared in `content/schemas/catalog.schema.json`. Run `python scripts/ci/validate_content.py` to check the schema and IDs. The validator identifies missing references and orphan definitions. Java's `ContentCatalog` also validates the file at load time and owns the gameplay values. Godot's `ContentPresentation` uses the IDs for presentation Resources, with a placeholder by side for a new valid unit that has no dedicated sprite. Both compute SHA-256 over the exact same UTF-8 content bytes. The release export copies the pack beside each executable. Keep that pack intact when distributing either build.

Goal: future Cantos can be added **without rewriting core systems or breaking saves**, and without building a DLC platform.

| Concern | Approach |
|---------|----------|
| **Modularity** | Each Canto is a content pack (`content/cantos/canto_NN/`) plus its assets (`game/assets/cantos/canto_NN/`). Core systems data stays in `content/core/`. A Canto may reference earlier packs, never the reverse. |
| **IDs** | `<pack>:<id>` (`core:knight_sword`, `canto1:catacombs`), one namespace per pack ([ADR-04 part 2](planning/ARCHITECTURE_DECISIONS_TO_RESOLVE.md#adr-04-part-2-decision-and-evidence)). **Released IDs are never deleted or reused**, only deprecated with a replacement (not generated as new loot, still loadable and kept in inventories). The content build rejects a pack that drops an earlier ID. |
| **Versioning** | Each pack has a manifest: `pack`, integer `version`, `requires` (other packs with minimum versions), `content_hash`, `deprecated` (ID → replacement). Content changes after release bump the version by one. Expeditions pin the versions active at Embark. |
| **Assets** | Assets ship in the client build. A Canto release is a **client update + server data deploy**. Remote asset streaming is [C]. |
| **Dialogue and quests** | Stored as data (dialogue trees/lines keyed by ID, quest steps referencing triggers and world-state conditions). Localisation strings are per pack. The authoring tool is the team's choice (e.g., an existing Godot dialogue plugin or a simple spreadsheet/JSON pipeline, ⚠ evaluate in pre-production). |
| **Regions and dungeons** | Region definitions, room chunks, and set pieces belong to the Canto pack that introduces them. Later Cantos can add rooms or states to an existing region through their own pack. |
| **Activation** | The server holds the active version of each pack and `content_flags`. A Canto's content becomes reachable when the server activates it *and* the client has the matching pack version. Old clients get "update required", never broken data. |
| **Save compatibility** | Characters, items, and progress store content IDs and pack versions. **Migrations** run from v to v+1 per character, idempotently, and only for characters not in an active expedition ([E-16](research/experiments/E-16.md)). Saves are never invalidated. A deprecated item stays in the player's inventory. |
| **Backward compatibility** | Earlier Cantos remain playable. Progress flags are per Canto (e.g., `c01.completed`). A new Canto may require an earlier one's completion only when the story demands it. |
| **Business model** | [OQ-21](OPEN_QUESTIONS_AND_DECISIONS.md#oq-21-business-model-decision) grants all mainline Cantos to the normal game account. Content progression applies. No paid Canto entitlement or wallet gate is needed. Future cosmetic purchase entitlements are separate from story access and combat authority. |

**Explicitly not built now:** a DLC store, runtime content download, modding support, a content editor beyond simple validation tooling.

## 5. Backend [A for Canto I]

### 5.1 Stack
**Java (C-13).** The online backend hosts the authoritative rules (ADR-01). **ADR-08 (decided 2026-11-25):** Spring Boot as the shell of a single-deployable modular monolith, Maven multi-module, Java 25 LTS. Modules: identity, persistence, expeditions, economy, content, worldstate, audit, plus a framework-free rules module ([module table](planning/ARCHITECTURE_DECISIONS_TO_RESOLVE.md#adr-08-decision-and-evidence)). **ADR-09 (online, decided 2026-11-25):** HTTP/JSON over TLS, push deferred (§6). P5 still decides persistence (**ADR-06**), authentication (**ADR-11**) and settlement recovery (**ADR-07 part 2**).

### 5.2 Responsibilities

| Responsibility | Canto I | Later |
|----------------|---------|-------|
| Accounts, authentication, sessions | ✔ | 2FA, account linking |
| Server persistence (company, roster, items, progress) | ✔ | |
| Expedition runtime (embark, commands, suspend/resume, settlement) | ✔ | |
| LD ledger (double-entry, server-side) | ✔ | Bound Dust, earning bands, emission budget |
| Content activation and server-driven config (active Cantos, modifiers) | ✔ | Full World Director (LIVE_OPERATIONS) |
| Memorial / records of the dead | ✔ (per account) | Shared Ledger of the Fallen |
| Telemetry | ✔ (basic) | Dashboards |
| Anti-abuse | Rate limits | Bot detection, sybil resistance |
| Marketplace, wallets, chain | — | §10 |
| Leaderboards, guilds | — | [B/C] |

### 5.3 Data [A]
- **PostgreSQL** is authoritative. **Redis** holds caches, rate limits, and locks only.
- Core entities: `accounts`, `companies` (week, progress flags), `characters` (attributes, traits, stress, life status, lock state, version), `items` (definition, rarity, affixes, status, equipped_by, version), `stacks` (supplies/materials), `chronicle_entries` (append-only), `expeditions` (rules/content version, seed, state, last_seq, pinned modifiers, reward preview), `expedition_events` (command log), `settlements`, `ledger_accounts` + `ledger_entries` (double-entry), `world_state`, `audit_log` (append-only). `world_events` is added post-launch with the event scheduler.
- Key constraints: one open expedition per account. One item per equipment slot. Non-negative player balances. Ledger transactions sum to zero. Unique idempotency keys. **No hard deletes** of characters, items, Chronicles, or ledger rows (status changes only).
- The full draft DDL is in archive v1 §5.2. Write the real schema with the first server milestone, not before.

## 6. API and communication [A]

The [P5 two-client checkpoint](planning/phases/P5_ONLINE_BACKEND_FOUNDATION.md#61-two-client-online-play) adds shared Sanctuary presence, two-player expeditions and direct trades. Under ADR-01, Java owns movement state, encounter membership, character command ownership and turn deadlines. Godot renders each player's authorized view and submits intents. ADR-09 must cover ordered updates and reconnect to the correct encounter and deadline. ADR-06 and ADR-07 part 2 must cover atomic trade, inventory locks and retries of trades and per-account expedition settlement. Evaluate the new messages at P5 contract design.

- **REST/JSON** for everything request/response. A **WebSocket** for server push only (event announcements, notifications) is not required for Canto I. It is added with live events. Turn-based play needs no real-time channel.
- **Expedition commands:** `POST /expeditions/{id}/commands {seq, command}`. Duplicate `seq` → returns the stored result. A gap → `409` with the current `last_seq`. Processing holds a row lock, applies or validates the command with the authoritative rules, appends to the log, and commits.
- Other mutations carry an `Idempotency-Key` (1–128 characters, scoped per account and operation, kept 7 days). A duplicate returns the stored response; the same key with a different request is `422 idempotency_key_reused`.
- **Effectively-once infrastructure (#85, ADR-07 part 2):** `lunadust.server.persistence.Idempotency` and `SequencedCommands` commit the claim or log entry, the caller's effect and the stored response in one transaction. A unique key arbitrates concurrent duplicates and a row lock serialises commands per resource. Their guarantee boundaries are documented in the class Javadoc. `EffectivelyOnceTest` runs 1,000 injected-failure runs for each (sequential and concurrent duplicates, abort before commit, response lost after commit) with zero duplicate effects and zero partial writes.
- **Auth:** short-lived access tokens and rotating refresh tokens with reuse detection.
- Rate limits per account/IP. Problem+json errors with stable codes.
- **Reconnect:** `GET /expeditions/active` returns the state and `last_seq`, and the client resumes.
- **Co-op expeditions (#309):** `/coop/v1/current` reads the forming party or the player's current expedition. Both players submit two local character IDs to `POST /coop/v1/parties/{id}/ready`. The leader starts the shared run with `POST /coop/v1/parties/{id}/embark`. `GET /coop/v1/expeditions/{id}` is participant-only. Exploration requests carry the group revision and a rules action. Decisions carry the encounter and decision IDs and a rules action. The decision view reports its controller, the caller's controlled IDs and the UTC deadline. The PostgreSQL clock is sampled after the locks, so the automatic action wins at expiry. The journal stores the chosen action and the following window for exact replay. A shared run pins its content, layout and each participant's company journal boundary. Member settlement and release commit together and preserve the client's solo sequence.
- **Shared Sanctuary (#307):** request-response, polled by the client about five times a second (push stays deferred, ADR-09). Every call acts for the token's account only. `POST /sanctuary/enter` and `POST /sanctuary/leave` set presence; `GET /sanctuary` returns the snapshot `{you, area {width, height, max_speed}, players [{account, x, y, seq}], invitations [{id, from, to}], party {id, leader, status, members} | null}`. `POST /sanctuary/moves {seq, x, y}` proposes the caller's own next position and returns the snapshot. A seq at or below the stored one changes nothing, so updates stay ordered. The server keeps the result inside the area and within 140 px/s (plus 24 px of jitter) of the last accepted position. Presence is one row per account and expires 15 s after the last contact. Re-entering after a reconnect replaces it and never duplicates it, and the seq continues from the server's value. Invitations: `POST /sanctuary/invitations {to}` (both players present, neither in a party), then `POST /sanctuary/invitations/{id}/accept`, `decline` (the invitee) or `cancel` (the inviter). Accepting forms a party of two, with the inviter as leader. `POST /parties/current/embark` (leader only) marks the party `embarked` and moves both members out of the town. Each member then embarks their own company through the expedition endpoints. `POST /parties/current/leave` disbands the party. Invitation and party calls take an `Idempotency-Key`; enter, leave and moves are idempotent by state and seq. The Sanctuary has no combat. Parties, members and invitations are never deleted. Two-player expeditions (#309) reference `parties.id`. Client: `game/src/ui/shared_sanctuary.gd` (the Town tab, online only). Co-op is optional, and a solo player embarks from Prep as before.

## 7. Expedition runtime [A]

```mermaid
stateDiagram-v2
    [*] --> CREATED: validate party, gear, supplies
    CREATED --> ACTIVE: assets locked, supplies debited, modifiers + reward preview pinned
    ACTIVE --> SUSPENDED: disconnect / idle
    SUSPENDED --> ACTIVE: resume
    ACTIVE --> ENDED: extract / retreat / wipe
    ENDED --> SETTLED: one atomic transaction (deaths, burns, loot, LD, Chronicle, week+1, unlocks)
    SETTLED --> [*]
```

- Solo expeditions wait for player input. Co-op turns continue through server timeouts during disconnects. Combat cannot be abandoned through the menu.
- Settlement is keyed by expedition ID and is **effectively-once**: retries and crash recovery never duplicate effects (ADR-07).
- A long-abandoned expedition is resolved only by the player's choice on return (Desperate Retreat offered).

## 8. Security essentials [A]

Server authority. Input validation at the edge with the authoritative rules as the final validator. Replay protection (`seq`, idempotency keys). Session security. An audited admin and World Director tooling (every action in `audit_log`). No direct production DB edits. Backups with point-in-time recovery. **Blockchain does not make the game secure.** Most of the risk is ordinary web and game security.

## 9. Deployment and testing [A-lite]

- Environments: local (Docker Compose), staging, production. Containers. Managed PostgreSQL.
- CI: build → rules tests and golden replays → content validation (schemas, ID references, manifests) → server integration tests → staging.
- Load is small (turn-based). A single API deployment with horizontal scaling is enough for Canto I.

## 10. Future blockchain integration [B framework / C research]

Kept deliberately thin until the token/NFT decision (Roadmap G3). Current work is **educational simulation only**: standalone spikes in P1, the complete simulated module in P9 (ADR-10).

- **Isolation:** a `BlockchainPort` interface in the Java backend, with mock, local-validator, and (only with approval) devnet adapters. The game domain writes intent records to a transactional **outbox**. The adapter executes decisions already committed in the database (mint, freeze, thaw, burn, transfer) and never decides outcomes. A non-Java sidecar is not planned. It would need a recorded justification (ADR-10).
- **Truth split:** the database is the truth for gameplay. The chain is the truth for ownership and existence of minted assets.
- **Locking:** minted assets must be frozen on-chain before an expedition becomes ACTIVE (Embark fails otherwise), and are thawed or burned after Settlement. A failed burn leaves the asset frozen forever, never thawed.
- **Trust:** when the server can "kill" a player-owned NFT character, players need verifiability. **[B]** Commit-reveal expedition seeds plus a public replay verifier, and periodic on-chain anchoring of settlement results.
- **[C] research:** which authority model can reliably freeze and burn player-held assets (owner-approved delegates vs. permanent delegates vs. a custom policy program), key management, custody, withdrawals, proof-of-reserves. Draft analysis: archive v1 §10.
