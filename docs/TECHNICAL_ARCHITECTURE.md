# Luna Dust — Technical Architecture

> Labels: [/README.md](../README.md). Godot, a dedicated backend, and a **Java backend (C-13)** are CONFIRMED. The rest is PROPOSED.
> **Open architecture (2026-11-20):** the earlier C#/.NET shared-rules proposal is **withdrawn**. *Where* gameplay rules execute (ADR-01), the client language (ADR-02), the prototype runtime (ADR-05), and the Java framework (ADR-08) are **open** and decided with P1 evidence. See [planning/ARCHITECTURE_DECISIONS_TO_RESOLVE.md](planning/ARCHITECTURE_DECISIONS_TO_RESOLVE.md). This document states the language-neutral principles. Code shown is illustrative only.
> **Current state (2026-11-20):** no code exists. Third-party claims marked ⚠ must be re-verified when the work starts.
> The earlier full draft (DDL schema, endpoint list, Solana delegate analysis, key management, deployment) is in `archive/v1/TECHNICAL_ARCHITECTURE.md`.

## 1. Principles [A]

1. **One authoritative rules definition.** A deterministic **authoritative rules layer** decides or validates every outcome. Whether it runs only in Java (thin client), or in Godot with Java validation against a shared specification and conformance tests, is ADR-01. Unchecked duplication of rules is rejected.
2. **The Java backend is the final authority** for persistent and economic outcomes: loot, death, extraction, rewards, burns, Luna Dust. The client is never trusted to decide them.
3. **Effectively-once outcomes:** database transactions for atomic commit, plus sequence numbers, idempotency keys, deduplication, and resumable settlement (ADR-07). Exactly-once *execution* is not assumed.
4. **Content is data.** Classes, enemies, items, regions, quests, dialogue references, and modifiers live in data files. A new Canto or live event is mostly new data, not new code.
5. **Boring technology.** A modular monolith, PostgreSQL, Redis. No microservices, no real-time netcode, no on-chain gameplay.
6. **Build the prototype so it doesn't block the server.** The prototype already uses the command/event architecture, whatever runtime ADR-05 chooses.

---

## 2. Godot client [A]

- **Version:** latest stable Godot 4.x at project start, pinned (standard or .NET edition per ADR-02). Upgrade only between milestones. Desktop first.
- **Language:** GDScript and/or C# per **ADR-02**, decided at the end of P1.
- **Architecture** (to be refined by P1 research R-1…R-3):
  - `SceneRouter` (autoload) moves between Boot → Title → Sanctuary → Prep → Expedition (Exploration ⇄ Combat) → Settlement.
  - **Session abstraction:** a local session (prototype runtime per ADR-05) and a remote session (Java backend). Presentation code is identical for both.
  - **Event-driven presentation:** the authoritative rules layer returns domain events (`AttackResolved`, `StressChanged`, `EnteredLastBreath`, `CharacterDied`…). Presenters animate them from a queue and never compute outcomes.
  - UI: Godot `Control` scenes with one shared Theme. No heavy UI framework.
- **Repository layout (create folders only when needed):**

```
content/               # game data (format per ADR-04) + schemas
  core/                # systems data: classes, skills, traits, status effects, modifier vocabulary
  cantos/canto_01/     # regions, rooms, enemies, items, quests, dialogue refs, strings
game/                  # Godot project (assets/, scenes/, src/)
server/                # Java backend (framework per ADR-08)
tools/sim/             # headless balance simulator using the authoritative rules
docs/
```

Where the rules code lives (a Java module, Godot scripts with a Java validator, or both) follows ADR-01. Folder names are illustrative.

- **Saves:** in the prototype, a local versioned save with no manual slots (no save-scumming). From Canto I, the server holds the state and the client caches only settings.
- **Offline is not a shipping mode.** The local session exists for the prototype, tests, and the simulator. It must not shape Canto I architecture. Canto I is planned as online with an account (provisional, OQ-40).

## 3. Authoritative rules layer [A principles; location per ADR-01]

Illustrative interface (language-neutral):

```
create(setup, seed, content, activeModifiers) -> ExpeditionState
apply(state, command)                         -> (newState, domainEvents)
settle(finalState)                            -> SettlementResult   // deaths, burns, loot, XP, reward basis
```

- Pure and deterministic: no I/O, no clock, **integer math only**, an in-house PRNG. **Per-action seeding** (`hash(expeditionSeed, seq)`) means a retried action yields the same result, so there are no crash-reroll exploits.
- If ADR-01 places rules in more than one language: a **shared specification and conformance test vectors** are mandatory, and Java validation is final for persistent outcomes.
- **Modifier vocabulary** (first hooks in P2, ADR-12): the rules support a fixed, versioned set of modifier types (e.g., light decay ×, enemy family weight ×, stress source ×, reward ×, hazard on/off, room-tag weight). World Director events and Canto content combine these by data. **A new combination needs no client update. A new modifier *type* needs a code release.**
- **Versioning:** each expedition records `rules_version` and `content_version`, and finishes on the version it started with.
- **Tests:** formula unit tests, property tests (invariants), golden replays (same seed + commands → identical state hash on every OS), and dungeon-generation invariants.

## 4. Canto content architecture [A]

Goal: future Cantos can be added **without rewriting core systems or breaking saves**, and without building a DLC platform.

| Concern | Approach |
|---------|----------|
| **Modularity** | Each Canto is a content pack (`content/cantos/canto_NN/`) plus its assets (`game/assets/cantos/canto_NN/`). Core systems data stays in `content/core/`. A Canto may reference earlier packs, never the reverse. |
| **IDs** | Namespaced, stable IDs (`c01.region.catacombs`, `c01.enemy.sexton`). **Released IDs are never deleted or reused**, only deprecated (hidden from new generation, still loadable). |
| **Versioning** | Each pack has a manifest: `canto_id, version, requires (core version, earlier packs), content hash`. Content changes after release bump the pack version. Expeditions pin the version they started on. |
| **Assets** | Assets ship in the client build. A Canto release is a **client update + server data deploy**. Remote asset streaming is [C]. |
| **Dialogue and quests** | Stored as data (dialogue trees/lines keyed by ID, quest steps referencing triggers and world-state conditions). Localisation strings are per pack. The authoring tool is the team's choice (e.g., an existing Godot dialogue plugin or a simple spreadsheet/JSON pipeline, ⚠ evaluate in pre-production). |
| **Regions and dungeons** | Region definitions, room chunks, and set pieces belong to the Canto pack that introduces them. Later Cantos can add rooms or states to an existing region through their own pack. |
| **Activation** | The server holds `active_cantos` and `content_flags`. A Canto's content becomes reachable when the server activates it *and* the client has the matching pack version. Old clients get "update required", never broken data. |
| **Save compatibility** | Characters, items, and progress store content IDs and pack versions. **Migrations** are written for any schema or ID change. Saves are never invalidated. A deprecated item stays in the player's inventory. |
| **Backward compatibility** | Earlier Cantos remain playable. Progress flags are per Canto (e.g., `c01.completed`). A new Canto may require an earlier one's completion only when the story demands it. |
| **Business model** | Whether Cantos are free updates or paid episodes is a business decision (OQ-21). The architecture supports both through entitlement flags, which are not built until needed. |

**Explicitly not built now:** a DLC store, runtime content download, modding support, a content editor beyond simple validation tooling.

## 5. Backend [A for Canto I]

### 5.1 Stack
**Java (C-13).** Framework (e.g., Spring Boot vs. alternatives) and structure (a modular monolith is proposed) per **ADR-08**. Persistence approach per **ADR-06**. Auth per **ADR-11**. All three are decided when the P5 platform track begins. Whether the backend *hosts* the gameplay rules or *validates* client-run rules is **ADR-01**.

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

- **REST/JSON** for everything request/response. A **WebSocket** for server push only (event announcements, notifications) is not required for Canto I. It is added with live events. Turn-based play needs no real-time channel.
- **Expedition commands:** `POST /expeditions/{id}/commands {seq, command}`. Duplicate `seq` → returns the stored result. A gap → `409` with the current `last_seq`. Processing holds a row lock, applies or validates the command with the authoritative rules, appends to the log, and commits.
- Other mutations carry an `Idempotency-Key`.
- **Auth:** short-lived access tokens and rotating refresh tokens with reuse detection.
- Rate limits per account/IP. Problem+json errors with stable codes.
- **Reconnect:** `GET /expeditions/active` returns the state and `last_seq`, and the client resumes.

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

- Nothing advances without player input, so there is no offline death. Combat cannot be abandoned through the menu.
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
