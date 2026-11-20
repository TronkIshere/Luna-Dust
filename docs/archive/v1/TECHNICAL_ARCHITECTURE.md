> **ARCHIVED — superseded on 2026-11-20 by the compact documentation set (see /README.md). Non-authoritative draft material, kept only as optional reference. Nothing here is canon or an approved requirement.**

# Luna Dust — Technical Architecture

> Labels and glossary: [README.md](README.md). C-5 (Godot) and C-6 (dedicated backend) are CONFIRMED. Everything else is **PROPOSED**.
> **Current state (verified 2026-11-20):** the repository contains only `README.md` and these docs. No Godot project, rules code, backend, or chain code exists yet.
> Library and feature claims about third-party tools (Godot, Metaplex Core plugins, Solana SDKs, KMS providers) must be **re-verified against current versions** at the start of the phase that uses them. Items marked ⚠ need verification.

---

## 1. Architectural principles

1. **One rules implementation.** Every gameplay outcome is computed by a single deterministic library (the Rules Engine), used by the client (prototype/offline, preview) and the server (authority).
2. **Server authority over everything that matters** (brief §14.2): combat, damage, loot, encounters, death, extraction, rewards, burns. The client renders events and sends intents.
3. **Database is the source of truth for gameplay. The chain is the source of truth for ownership and existence of sealed assets.** Gameplay never waits on the chain except at the Embark lock and at chain-visible settlement steps.
4. **Exactly-once outcomes** through idempotency keys, sequence numbers, a transactional outbox, and append-only logs.
5. **Boring technology where possible.** A modular monolith, PostgreSQL, and Redis. One small isolated chain service.
6. **Build for Phase 1 without blocking Phase 3.** The offline prototype already uses the command/event rules architecture, so moving authority to the server is a relocation, not a rewrite.

---

## 2. Godot client

### 2.1 Engine version strategy

- Use the **latest stable Godot 4.x, .NET edition**, at the start of Phase 0. Pin the exact version in `game/project.godot` and CI.
- Upgrade only between milestones, after a branch test. Never mid-milestone.
- Targets: Windows and Linux (Phase 1), macOS (Phase 3). ⚠ C# projects have historically **not supported Web export** in Godot 4. A browser build is therefore out of scope unless this changes. Mobile is DEFERRED.

### 2.2 Language: C# vs. GDScript

| Criterion | GDScript | C# |
|-----------|----------|----|
| Iteration speed in the editor | Excellent | Good |
| Sharing code with the backend | No | **Yes**: the Rules Engine as a plain .NET library |
| Determinism control (integer math, PRNG, testing) | Possible | Strong (xUnit, property tests) |
| Static typing and refactoring at scale | Partial | Strong |
| Web export | Yes | ⚠ Historically no |
| Hiring pool | Godot-specific | Broad .NET |

**Recommendation:** **C#** for all game code, including presentation. The Rules Engine is a separate .NET class library with **no Godot dependencies**. GDScript is allowed only for editor tooling where it is clearly simpler. One language avoids context switching for a small team. (OQ-02)

### 2.3 Repository layout (monorepo)

```
/
├─ docs/                         # these documents
├─ content/                      # game data (JSON) + JSON Schemas — shared by client, server, sim
│  ├─ schemas/
│  ├─ classes/ skills/ traits/ enemies/ items/ affixes/ regions/ rooms/ events/ contracts/
│  └─ strings/                   # localisation tables
├─ rules/
│  ├─ LunaDust.Rules/            # deterministic engine (.NET class library, no Godot refs)
│  └─ LunaDust.Rules.Tests/      # unit, property, golden-replay tests
├─ game/                         # Godot project root (project.godot)
│  ├─ addons/
│  ├─ assets/                    # sprites, tiles, portraits, ui, audio, fonts, shaders
│  ├─ scenes/                    # .tscn, mirroring src/Presentation
│  ├─ src/
│  │  ├─ Core/                   # autoloads: Game, EventBus, SceneRouter, Settings, Log
│  │  ├─ Presentation/
│  │  │  ├─ Exploration/  Combat/  Dungeon/  Settlement/
│  │  │  ├─ Characters/   Items/   UI/
│  │  ├─ Audio/
│  │  ├─ Session/                # LocalSession (Phase 1–2) / RemoteSession (Phase 3+)
│  │  └─ Wallet/                 # Phase 4: wallet hand-off UI only; never holds keys
│  └─ tests/
├─ server/                       # Phase 3
│  ├─ LunaDust.Server/
│  └─ LunaDust.Server.Tests/
├─ chain/                        # Phase 4: TypeScript chain service
├─ tools/
│  ├─ sim/                       # headless expedition simulator (C#, uses Rules)
│  ├─ econ-sim/                  # economy agent-based simulation
│  └─ content-lint/              # schema + reference validation
└─ .github/workflows/
```

**Phase 1 creates only** `content/`, `rules/`, `game/`, and `tools/sim/`. Nothing else is created until needed.

### 2.4 Scene and node architecture

- **SceneRouter** (autoload) swaps top-level scenes: `Boot → Title → Lanternhold → ExpeditionPrep → Expedition (Exploration ⇄ Combat) → Settlement → Lanternhold`.
- **Session abstraction:** presentation code talks only to `ISession` (`Embark`, `SendCommand`, `GetState`, …).
  - `LocalSession` runs the Rules Engine in-process (Phase 1–2, offline).
  - `RemoteSession` calls the backend (Phase 3+). **Presentation does not change between them.**
- **Event-driven presentation:** the Rules Engine returns `DomainEvent`s (e.g., `AttackResolved`, `StressChanged`, `EnteredLastBreath`, `CharacterDied`, `LightChanged`). Presenters animate events in order through an **event playback queue**. Presentation never computes outcomes.
- **Exploration:** a `Room` scene per room chunk (`TileMapLayer` + prop sockets + interaction areas). The party is a `CharacterBody2D` leader with followers. Enemies are `Node2D` patrol actors driven by deterministic patrol data from the rules state.
- **Combat:** a `CombatStage` scene with 8 rank anchors. A `UnitView` per combatant. `IntentView`s. An initiative ribbon.
- **UI:** Godot `Control` scenes using one shared `Theme` resource. A screen stack in `UI/ScreenStack`. Data binding is done by presenters that subscribe to state changes (no heavy MVVM framework).

### 2.5 Content pipeline

- All gameplay data lives in **`content/*.json`**, validated by JSON Schemas (`tools/content-lint` in CI). Godot `Resource`s are **not** used for rules data, because the server must read the same data.
- The Godot side has thin presentation resources that map content IDs to sprites, sounds, and scenes (`content id → presentation resource`), validated for missing mappings.
- A **content hash** (SHA-256 over the normalised content set) identifies each build. Expeditions record `rules_version` and `content_hash` (§9).

### 2.6 Save/load

| Phase | Model |
|-------|-------|
| 1–2 (offline) | Local JSON save, versioned schema with migrations. One autosave per room transition and Settlement. **No manual save slots** (no save-scumming even offline). Command log + seed, so a save is replayable. |
| 3+ (online) | The server holds all state. The client caches only presentation (settings, seen tutorials). |
| Offline practice mode | DEFERRED: a sandbox with no economy, never synced |

### 2.7 Client networking

- `HttpRequest`-based REST client with retries (idempotent requests only) and JSON (de)serialisation via `System.Text.Json`.
- `WebSocketPeer` for server push (notifications, chain confirmations, market events) (§6.4).
- Reconnect: exponential backoff. On reconnect, call `GET /expeditions/active` and resume from the returned state and `last_seq`.

### 2.8 Wallet integration (Phase 4)

- The game client **never handles private keys or seed phrases.**
- Linking and signing is done through a wallet hand-off: (a) a browser page (`link.<domain>`) using the standard Solana wallet adapter with a deep link or QR from the game, or (b) the Solana Mobile Wallet Adapter on mobile (DEFERRED). The game polls or receives a push when signing completes.
- ⚠ Evaluate any Godot-native Solana plugins for security and maintenance before considering them. The default is the browser hand-off.

---

## 3. Rules Engine (`LunaDust.Rules`)

### 3.1 Responsibilities

Character generation, dungeon generation, exploration resolution (room transitions, checks, curios, traps, events, hunger, light), combat, stress/afflictions, Moonmark, loot generation, reward computation inputs, item loss rules, and Chronicle event emission.

### 3.2 Design

```csharp
// Pure, deterministic. No I/O, no clocks, no global state.
public interface IRulesEngine
{
    ExpeditionState CreateExpedition(ExpeditionSetup setup, Seed expeditionSeed, ContentSet content);
    Resolution Apply(ExpeditionState state, Command command);  // => (newState, IReadOnlyList<DomainEvent>)
    SettlementResult Settle(ExpeditionState finalState);       // deaths, burns, secured loot, XP, reward basis
}
```

- **State:** immutable records (or copy-on-write), serialisable, hashable (`StateHash` = SHA-256 of canonical serialisation).
- **Commands:** `MoveToRoom`, `Interact`, `UseSupply`, `StartCombat`, `UseSkill`, `MoveRank`, `Pass`, `Retreat`, `RecoverFallen`, `BeginVigil`, `UseCampSkill`, `Extract`, `DesperateRetreat`.
- **Integer arithmetic only**, with documented rounding (Char §9). No `float`/`double` in rules.
- **PRNG:** an in-house implementation of a small, well-specified generator (e.g., PCG32) so the behaviour can never drift across .NET versions. **Per-action seeding:** `rng(seq) = PCG32(SHA-256(expeditionSeed ‖ seq))`. A retried command therefore always produces identical results, and no single roll can affect a later action's stream.
- **Versioning:** `RulesVersion` (semver) plus the content hash. The server keeps old rules versions loadable for replay verification of old expeditions. An active expedition continues on the version it started with.

### 3.3 Real-time exploration and the authority boundary

Exploration movement is real-time on the client, but outcomes are discrete:

| Interaction | Authority |
|-------------|----------|
| Walking within a room | Client (cosmetic) |
| Room transition (light, hunger, stress) | Server command `MoveToRoom` |
| Interacting with an object | Server command `Interact(objectId, option)` |
| Engaging an enemy group (Advantage vs. Surprised) | **Server**: the client submits a compact movement trace for the room. The server validates it (speed, collision, timestamps) against the deterministic patrol schedule and computes detection. |

⚠ Trace validation adds complexity. **Fallback** (decide in Phase 3, OQ-31): the server rolls surprise from light, Sneak, and approach-side metadata only, with no positional stealth precision.

---

## 4. Backend

### 4.1 Stack evaluation (OQ-03)

| Requirement | ASP.NET Core (C#) | Spring Boot (Java/Kotlin) | Node.js / TypeScript | Headless Godot server |
|-------------|-------------------|---------------------------|----------------------|----------------------|
| Run the *same* Rules Engine as the client | **Native** | Port needed (dual implementation) | Port needed | Native |
| Transactions, PostgreSQL | Excellent (Npgsql, EF Core/Dapper) | Excellent | Good | Poor fit |
| Solana SDK maturity | ⚠ Community SDKs, less mature | ⚠ Limited | **Best** (official JS/TS SDKs, Metaplex Umi) | n/a |
| Performance | High | High | Good | Adequate |
| Ops simplicity | Good | Good | Good | Weak |
| Team familiarity | OPEN | OPEN (the brief mentions it) | OPEN | — |

**Recommendation:** an **ASP.NET Core modular monolith** (current .NET LTS) hosting the Rules Engine in-process, plus a **small TypeScript chain service** (Phase 4) for Solana operations. If the team is strongly Java-skilled, the alternative is Spring Boot for platform services plus a .NET "rules service", which adds a network hop and another deployable. We do not recommend it unless team skills demand it. **Porting the rules to another language is REJECTED** (desync risk is unacceptable for permadeath and burns).

### 4.2 Modules (inside the monolith)

| Module | Responsibilities |
|--------|------------------|
| Identity | Accounts, auth, sessions, 2FA |
| Wallets | Wallet linking (SIWS), Proven status |
| Roster | Characters, attributes, traits, skills, bonds, status |
| Inventory | Items, stacks, equipment, Chronicle writes |
| Lanternhold | Buildings, services, Weeks, recruit pool |
| Contracts and LiveOps | Contract offers, Moon Phase, Night's Contract, seasons |
| Expeditions | Embark, action processing, suspension, settlement orchestration |
| Economy | Double-entry ledger, Stipend, Favor, `m` controller, sink splits |
| Marketplace | Listings, escrow, trades |
| Chain Gateway | Outbox to the chain service, chain mirror tables, reconciliation |
| Social | Ledger of the Fallen, Expedition Records, Echo selection, profiles |
| Anti-abuse | Rate limits, bot signals, risk scores |
| Admin | Support tools (audited), feature flags, emergency controls |
| Telemetry | Event ingestion → analytics store |

Modules communicate through in-process interfaces and domain events. Each module owns its tables, and there are no cross-module writes except through module APIs.

---

## 5. Data layer

### 5.1 Technologies

- **PostgreSQL** (managed, point-in-time recovery): all authoritative state.
- **Redis**: rate limiting, short-lived caches (content, profiles), distributed locks for singleton jobs, WebSocket fan-out. **Never authoritative.**
- **Analytics store**: a columnar store or warehouse fed by an event pipeline (§12). It is not queried by gameplay.

### 5.2 Core schema (abridged DDL; PROPOSED)

```sql
-- Accounts & identity
CREATE TABLE accounts (
  id UUID PRIMARY KEY, display_name TEXT NOT NULL UNIQUE,
  status TEXT NOT NULL CHECK (status IN ('ACTIVE','SUSPENDED','CLOSED')),
  proven_at TIMESTAMPTZ, created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE TABLE wallets (
  id UUID PRIMARY KEY, account_id UUID NOT NULL REFERENCES accounts(id),
  pubkey TEXT NOT NULL, linked_at TIMESTAMPTZ NOT NULL, unlinked_at TIMESTAMPTZ,
  link_signature TEXT NOT NULL
);
CREATE UNIQUE INDEX one_active_wallet_per_pubkey ON wallets(pubkey) WHERE unlinked_at IS NULL;

-- Company / settlement
CREATE TABLE companies (
  account_id UUID PRIMARY KEY REFERENCES accounts(id),
  week_number INT NOT NULL DEFAULT 0, renown INT NOT NULL DEFAULT 0, roster_cap INT NOT NULL DEFAULT 8
);
CREATE TABLE buildings (account_id UUID, building_id TEXT, level INT NOT NULL,
  ready_at_week INT, PRIMARY KEY (account_id, building_id));
CREATE TABLE faction_standing (account_id UUID, faction_id TEXT, standing INT NOT NULL,
  PRIMARY KEY (account_id, faction_id));

-- Characters
CREATE TABLE characters (
  id UUID PRIMARY KEY, account_id UUID NOT NULL REFERENCES accounts(id),
  class_id TEXT NOT NULL, name TEXT NOT NULL, level INT NOT NULL, xp INT NOT NULL,
  life_status TEXT NOT NULL CHECK (life_status IN ('ALIVE','DEAD','TAKEN','DEPARTED')),
  lock_state TEXT NOT NULL CHECK (lock_state IN
    ('AVAILABLE','LOCK_PENDING','LOCKED','SETTLING','LISTED','RECOVERING','MEMORIAL')),
  stress INT NOT NULL CHECK (stress BETWEEN 0 AND 100),
  moonmark INT NOT NULL CHECK (moonmark BETWEEN 0 AND 100),
  temperament TEXT NOT NULL,            -- hidden from client until revealed
  str INT, vit INT, dex INT, int_ INT, wis INT, lck INT,
  generation_seed_hash BYTEA NOT NULL,
  sealed_asset TEXT UNIQUE,             -- Core asset address if sealed
  current_expedition UUID,
  version INT NOT NULL DEFAULT 0,       -- optimistic concurrency
  created_at TIMESTAMPTZ NOT NULL, died_at TIMESTAMPTZ, death_record JSONB,
  CHECK (life_status = 'ALIVE' OR lock_state IN ('MEMORIAL','SETTLING'))
);
CREATE TABLE character_traits (character_id UUID, trait_id TEXT, revealed BOOL NOT NULL,
  source TEXT, acquired_at TIMESTAMPTZ, PRIMARY KEY (character_id, trait_id));
CREATE TABLE character_skills (character_id UUID, skill_id TEXT, rank INT NOT NULL,
  equipped BOOL NOT NULL, PRIMARY KEY (character_id, skill_id));   -- ≤4 equipped enforced in module
CREATE TABLE bonds (char_a UUID, char_b UUID, value INT NOT NULL CHECK (value BETWEEN -100 AND 100),
  PRIMARY KEY (char_a, char_b), CHECK (char_a < char_b));

-- Items
CREATE TABLE items (
  id UUID PRIMARY KEY, account_id UUID NOT NULL REFERENCES accounts(id),
  def_id TEXT NOT NULL, rarity TEXT NOT NULL, tier INT NOT NULL, affixes JSONB NOT NULL,
  status TEXT NOT NULL CHECK (status IN ('OWNED','FALLEN','BURN_PENDING','BURNED','SALVAGED')),
  lock_state TEXT NOT NULL,
  equipped_by UUID REFERENCES characters(id), slot TEXT,
  sealed_asset TEXT UNIQUE, renown INT NOT NULL DEFAULT 0, version INT NOT NULL DEFAULT 0
);
CREATE UNIQUE INDEX one_item_per_slot ON items(equipped_by, slot) WHERE equipped_by IS NOT NULL;
CREATE TABLE stacks (account_id UUID, def_id TEXT, qty INT NOT NULL CHECK (qty >= 0),
  PRIMARY KEY (account_id, def_id));    -- consumables, materials

-- Chronicle (append-only, hash-chained)
CREATE TABLE chronicle_entries (
  id BIGSERIAL PRIMARY KEY, subject_type TEXT NOT NULL, subject_id UUID NOT NULL,
  seq INT NOT NULL, event_type TEXT NOT NULL, payload JSONB NOT NULL,
  prev_hash BYTEA, hash BYTEA NOT NULL, created_at TIMESTAMPTZ NOT NULL,
  UNIQUE (subject_type, subject_id, seq)
);

-- Expeditions (event-sourced)
CREATE TABLE expeditions (
  id UUID PRIMARY KEY, account_id UUID NOT NULL REFERENCES accounts(id),
  contract JSONB NOT NULL, rules_version TEXT NOT NULL, content_hash BYTEA NOT NULL,
  seed_commit BYTEA NOT NULL, server_seed_enc BYTEA NOT NULL, client_seed BYTEA,
  state TEXT NOT NULL CHECK (state IN ('CREATED','LOCK_PENDING','ACTIVE','SUSPENDED',
    'ENDED','SETTLING','SETTLED','EMBARK_FAILED')),
  outcome TEXT, last_seq INT NOT NULL DEFAULT 0, reward_preview JSONB NOT NULL,
  created_at TIMESTAMPTZ NOT NULL, ended_at TIMESTAMPTZ, settled_at TIMESTAMPTZ
);
CREATE UNIQUE INDEX one_open_expedition_per_account ON expeditions(account_id)
  WHERE state IN ('CREATED','LOCK_PENDING','ACTIVE','SUSPENDED','ENDED','SETTLING');
CREATE TABLE expedition_members (expedition_id UUID, character_id UUID, rank INT,
  PRIMARY KEY (expedition_id, character_id));
CREATE TABLE expedition_items (expedition_id UUID, item_id UUID, location TEXT,
  carried_by UUID, PRIMARY KEY (expedition_id, item_id));
CREATE TABLE expedition_events (
  expedition_id UUID, seq INT, command JSONB NOT NULL, events JSONB NOT NULL,
  state_hash BYTEA NOT NULL, created_at TIMESTAMPTZ NOT NULL,
  PRIMARY KEY (expedition_id, seq)
);
CREATE TABLE expedition_snapshots (expedition_id UUID, seq INT, state BYTEA,
  PRIMARY KEY (expedition_id, seq));
CREATE TABLE settlements (expedition_id UUID PRIMARY KEY, status TEXT NOT NULL,
  result JSONB, attempts INT NOT NULL DEFAULT 0, completed_at TIMESTAMPTZ);

-- Economy: double-entry ledger (amounts in micro-LD, BIGINT)
CREATE TABLE ledger_accounts (id UUID PRIMARY KEY, owner_type TEXT NOT NULL, -- PLAYER, RESERVE, RECYCLE, TREASURY, OPS, BURN, ESCROW, CUSTODY, STIPEND
  owner_id UUID, currency TEXT NOT NULL CHECK (currency IN ('LD','BD')),
  balance BIGINT NOT NULL DEFAULT 0, version INT NOT NULL DEFAULT 0,
  UNIQUE (owner_type, owner_id, currency));
CREATE TABLE ledger_tx (id UUID PRIMARY KEY, kind TEXT NOT NULL, ref_type TEXT, ref_id UUID,
  idempotency_key TEXT NOT NULL UNIQUE, created_at TIMESTAMPTZ NOT NULL);
CREATE TABLE ledger_entries (id BIGSERIAL PRIMARY KEY, tx_id UUID NOT NULL REFERENCES ledger_tx(id),
  account_id UUID NOT NULL REFERENCES ledger_accounts(id), amount BIGINT NOT NULL);
-- Invariants: Σ amount per tx_id = 0 (deferred constraint trigger); PLAYER balances >= 0;
-- LD and BD never mix within a tx.

CREATE TABLE stipend_days (account_id UUID, day DATE, amount BIGINT, credited_at TIMESTAMPTZ,
  PRIMARY KEY (account_id, day));
CREATE TABLE favor_weeks (account_id UUID, iso_week TEXT, earned BIGINT, rested_carry BIGINT,
  PRIMARY KEY (account_id, iso_week));

-- Marketplace
CREATE TABLE listings (id UUID PRIMARY KEY, seller UUID NOT NULL, asset_kind TEXT, asset_id UUID,
  price BIGINT NOT NULL CHECK (price > 0), state TEXT NOT NULL, state_hash BYTEA NOT NULL,
  created_at TIMESTAMPTZ, expires_at TIMESTAMPTZ);
CREATE UNIQUE INDEX one_live_listing_per_asset ON listings(asset_id) WHERE state IN ('ACTIVE','PENDING');
CREATE TABLE trades (id UUID PRIMARY KEY, listing_id UUID UNIQUE REFERENCES listings(id),
  buyer UUID, price BIGINT, fee BIGINT, status TEXT, chain_tx TEXT, created_at TIMESTAMPTZ);

-- Chain integration
CREATE TABLE chain_outbox (id UUID PRIMARY KEY, kind TEXT NOT NULL, payload JSONB NOT NULL,
  idempotency_key TEXT NOT NULL UNIQUE, status TEXT NOT NULL, attempts INT NOT NULL DEFAULT 0,
  last_error TEXT, tx_signature TEXT, created_at TIMESTAMPTZ, updated_at TIMESTAMPTZ);
CREATE TABLE chain_assets (address TEXT PRIMARY KEY, collection TEXT, owner TEXT,
  frozen BOOL, burned BOOL, attrs JSONB, last_slot BIGINT);

-- Audit (append-only; UPDATE/DELETE revoked from app role)
CREATE TABLE audit_log (id BIGSERIAL PRIMARY KEY, actor_type TEXT, actor_id TEXT, action TEXT,
  target_type TEXT, target_id TEXT, before JSONB, after JSONB, reason TEXT, created_at TIMESTAMPTZ);
```

Also defined (omitted for brevity): `quests`, `quest_progress`, `contract_offers`, `recruit_pool`, `ossuary_plaques`, `expedition_records`, `echo_candidates`, `seasons`, `risk_scores`, `refresh_tokens`.

### 5.3 Consistency rules

- **Single-transaction state changes:** Embark (locks + supply debit + expedition creation) and Settlement (all outcomes + ledger + Chronicle + outbox rows) each commit atomically.
- **Optimistic concurrency** (`version`) on characters, items, and ledger accounts. **Row locks** (`SELECT … FOR UPDATE`) on the expedition row during action processing.
- **Ledger:** double-entry, with BIGINT micro-units and no floating point. Every transaction has a unique idempotency key.
- **No hard deletes** of characters, items, Chronicle entries, ledger rows, or audit rows. Status transitions only.

---

## 6. APIs and communication

### 6.1 Style

- **REST/JSON over HTTPS** for all request/response interactions, versioned under `/v1`.
- **WebSocket** (one per session) for **server push only**: notifications, chain confirmations, market events, and Ledger feed. Gameplay commands go over REST. Turn-based play does not need real-time channels.

### 6.2 Key endpoints (abridged)

| Method & path | Purpose | Idempotent by |
|---------------|---------|---------------|
| `POST /v1/auth/login`, `/refresh`, `/logout` | Sessions | — |
| `POST /v1/wallets/link/nonce` → `POST /v1/wallets/link` | SIWS wallet linking | nonce |
| `GET /v1/company` | Company, buildings, roster summary | — |
| `GET /v1/characters/{id}` | Character sheet (hidden fields stripped) | — |
| `POST /v1/lanternhold/services` | Book a service | `Idempotency-Key` header |
| `POST /v1/lanternhold/recruit` | Recruit | `Idempotency-Key` |
| `GET /v1/contracts` | Contract offers | — |
| `POST /v1/expeditions` | Embark step 1: validate, create, return `seed_commit` | `Idempotency-Key` |
| `POST /v1/expeditions/{id}/start` | Embark step 2: submit `client_seed`, lock assets | expedition state |
| `GET /v1/expeditions/active` | Resume state + `last_seq` | — |
| `POST /v1/expeditions/{id}/commands` | `{ seq, command }` → events + `state_hash` | `(id, seq)` |
| `GET /v1/expeditions/{id}/replay` | After settlement: revealed seed + command log | — |
| `POST /v1/market/listings`, `DELETE …/{id}`, `POST …/{id}/buy` | Marketplace | `Idempotency-Key` |
| `POST /v1/ledger/withdrawals` | Withdraw LD (Phase 6) | `Idempotency-Key` |

### 6.3 Authentication and sessions

- Accounts: email+password (Argon2id) and/or OAuth providers, with 2FA (TOTP) required before withdrawals and selling.
- **Access token:** short-lived (15 min) signed JWT. **Refresh token:** opaque, stored hashed, rotated on every use, with reuse detection (reuse revokes the whole token family).
- Device binding: refresh tokens are tied to a device ID. Sensitive actions require recent re-authentication.
- **Wallet linking (SIWS-style):** the server issues a nonce. The wallet signs a message containing domain, account ID, nonce, issued-at, and expiry. The server verifies the Ed25519 signature, consumes the nonce, and stores the link. Re-linking triggers the withdrawal cooldown (Economy §10).

### 6.4 Errors, rate limits, validation

- Errors use RFC 9457 problem+json with stable error codes (`SEQ_CONFLICT`, `ASSET_LOCKED`, `INSUFFICIENT_FUNDS`, `RULES_INVALID_COMMAND`, …).
- Rate limits: Redis token buckets per account, IP, and endpoint class (e.g., commands 10/s burst 20; market 2/s).
- Validation: JSON Schema at the edge and domain validation in modules. The Rules Engine is the final validator of commands.

---

## 7. Lanternhold and settlement-time services

Non-expedition actions (recruit, services, crafting, building) are ordinary transactional REST operations. Week advancement happens inside the Expedition Settlement transaction (`companies.week_number += 1`), followed by recovery and construction ticks in the same transaction.

---

## 8. Expedition runtime

### 8.1 Lifecycle

```mermaid
stateDiagram-v2
    [*] --> CREATED: POST /expeditions (validate, seed_commit)
    CREATED --> LOCK_PENDING: /start (client_seed received)
    LOCK_PENDING --> ACTIVE: all assets locked (sealed: freeze confirmed)
    LOCK_PENDING --> EMBARK_FAILED: freeze failed / timeout (nothing debited)
    ACTIVE --> SUSPENDED: client idle / disconnect
    SUSPENDED --> ACTIVE: resume
    ACTIVE --> ENDED: Extract / Desperate Retreat / Wipe
    ENDED --> SETTLING: settlement job claims
    SETTLING --> SETTLED: DB outcome committed + outbox rows created
    SETTLED --> [*]
```

- Supplies are debited at the `LOCK_PENDING → ACTIVE` transition, in the same transaction that marks the locks final.
- **Chain operations after SETTLED** (thaw, burn, attribute updates) are asynchronous via the outbox (§10.6). Gameplay is already final.

### 8.2 Command processing

1. Authenticate. Rate-limit.
2. `BEGIN`. `SELECT … FROM expeditions WHERE id = $1 FOR UPDATE`.
3. If `seq ≤ last_seq` → return the stored result for that `seq` (idempotent replay).
4. If `seq ≠ last_seq + 1` → `409 SEQ_CONFLICT` with the current `last_seq`.
5. Load state (latest snapshot + events since). Cache it in memory with a version check.
6. `Rules.Apply(state, command)` (per-action RNG from `seq`).
7. Insert into `expedition_events`, update `last_seq`, and snapshot every 25 commands.
8. If the command ended the expedition → `state = ENDED` and enqueue settlement.
9. `COMMIT`. Return events + `state_hash`.

### 8.3 Idempotency and replay protection

- Commands: `(expedition_id, seq)` is the natural idempotency key.
- Other mutations: an `Idempotency-Key` header stored with the response for 24h.
- Settlement: keyed by `expedition_id` (a primary key in `settlements`).
- Ledger: `ledger_tx.idempotency_key` (e.g., `reward:{expedition_id}`, `sink:{service_booking_id}`).
- Chain: `chain_outbox.idempotency_key` (e.g., `burn:{item_id}`) plus on-chain checks before resubmitting (an asset already burned → mark done).

### 8.4 Disconnects and abandonment

| Case | Behaviour |
|------|-----------|
| Disconnect at any point | Nothing advances. State is at `last_seq`. |
| Reconnect | `GET /expeditions/active` → resume |
| Abandon outside combat | Client sends `DesperateRetreat` |
| Abandon inside combat | Not offered. Exits are via in-game commands only. |
| 30 days idle | On the next login the player is offered a Desperate Retreat. Never auto-applied silently. (GDD §8.2, OQ-14) |

### 8.5 Crash recovery

- A command either committed (persisted and replayable) or did not (it never happened). Per-action RNG means a retried command yields identical results, so crash-timing exploits are impossible.
- The settlement job is resumable. Each step checks whether it has already been completed.

---

## 9. Randomness and verifiability

### 9.1 Commit-reveal expedition seeds

1. `POST /expeditions`: the server generates `server_seed` (32 bytes, CSPRNG), stores it encrypted, and returns `seed_commit = SHA-256(server_seed ‖ expedition_id)`.
2. `POST /expeditions/{id}/start`: the client sends `client_seed` (16 random bytes), *after* seeing the commit.
3. `expedition_seed = SHA-256(server_seed ‖ client_seed ‖ expedition_id)`. Dungeon generation uses `H(expedition_seed ‖ "gen")`. Each action uses `H(expedition_seed ‖ seq)`.
4. At Settlement the server reveals `server_seed`. Anyone with the public Replay Verifier (an open-source build of `LunaDust.Rules` + content for that `content_hash`) can replay the command log and confirm every outcome, including deaths and burns.

**What this proves:** the server could not choose outcomes after the commit, and could not grind seeds against the client seed. **What it does not prove:** that the rules themselves are fair. That is addressed by publishing the rules and content for each version.

**The Night's Contract:** a shared seed is committed a day in advance and revealed the day after.

### 9.2 The centralised-death trust problem (brief §14.2)

A centralised server decides that a player's NFT character dies. Mitigations, in order of implementation:

1. **Published rules + Replay Verifier** (Phase 3). Any death can be independently replayed.
2. **Daily on-chain anchors** (Phase 4): the Merkle root of settled expedition results (expedition ID, command-log hash, final state hash, outcome) is posted on-chain. History cannot be rewritten afterwards.
3. **Bug-restoration log** (Phase 3): if a server bug wrongly killed a character or burned an item, restoration is the *only* permitted exception to C-1/C-3. It is published, with the replay showing the bug.
4. **On-chain policy program** (DEFERRED, Phase 6+): the burn/freeze authority is a program that only burns assets that were frozen for an expedition and carry a signed settlement attestation, rather than an unconstrained key.
5. **Multi-party attestation** (DEFERRED): independent verifiers co-sign settlements.

---

## 10. Solana integration (Phase 4+; all PROPOSED, OQ-04)

### 10.1 Scope

| On-chain | Off-chain (DB) | Metadata JSON (served) | Immutable logs/anchors |
|----------|----------------|------------------------|------------------------|
| LD SPL token (Phase 6 mainnet; Phase 4 devnet) | All gameplay state | Stats, affixes, level, traits, art, lore | Chronicle hash chains |
| Sealed asset existence, ownership, frozen/burned | Ledger balances, BD | Chronicle summary + `chronicle_root` | Daily Merkle anchors (settlements, Chronicle, ledger proof-of-reserves) |
| Core Attributes: status, class/type, rarity, tier, sealed_at, died_at | Market listings/escrow state | | Burn batch reports |

**Not on-chain:** individual actions, combat, stress, kills, or anything per-turn.

### 10.2 Chain service (TypeScript)

- A single-purpose worker using the official Solana JS SDK and Metaplex tooling for Core assets (⚠ verify current package names and versions).
- It **consumes `chain_outbox`** rows (polling with `FOR UPDATE SKIP LOCKED`, or via a queue) and writes results back.
- Jobs: `mint_asset`, `update_attributes`, `freeze`, `thaw`, `burn`, `transfer_listing`, `ld_transfer`, `ld_burn_batch`, `anchor_root`.
- It owns no gameplay logic, and never decides *whether* to burn. It executes decisions already committed in the DB.
- Commitment: `confirmed` for UX transitions. `finalized` for crediting deposits and completing withdrawals.
- RPC: a commercial RPC provider with a failover provider. DAS-style asset APIs or webhooks feed the `chain_assets` mirror (⚠ verify provider capabilities).

### 10.3 Asset model: delegate authority options

C-3 requires that a sealed item can be **reliably locked during an expedition and burned on loss**. Options:

| Model | How | Pros | Cons |
|-------|-----|------|------|
| **A. Vault (custodial)** | Assets are transferred into a game escrow wallet while "in game" and withdrawn to play elsewhere | Simplest enforcement | Custodial: regulatory (custody), hot-wallet risk, poor ownership story |
| **B1. Owner-approved delegates** | At Bind, the owner approves Freeze and Burn delegates to the game authority. Assets stay in the owner's wallet. | Non-custodial | ⚠ Must verify the owner **cannot revoke** delegates while frozen. If revocation is possible, burns cannot be guaranteed. |
| **B2. Permanent delegates at mint** | Assets are minted by the game with Permanent Freeze and Permanent Burn delegate plugins held by the game authority (⚠ verify Core plugin semantics) | Guaranteed enforcement. No per-asset approval step. Assets stay in the owner's wallet. | The game authority can freeze or burn **any** sealed asset, so it must be strictly governed and disclosed (§9.2 items 3–4) |
| **C. Policy program** | A custom on-chain program holds delegate authority and enforces rules (burn only with a settlement attestation for a frozen asset) | Best trust properties | Program development + audit cost. Phase 6+. |

**Recommendation:** prototype **B1 and B2 on devnet in Phase 4**. Choose B2 if B1 cannot guarantee non-revocability while frozen. Disclose the authority clearly at Inscription. Plan C as the trust upgrade. Transfers for listings use an owner-signed, non-permanent Transfer Delegate (never a permanent transfer authority).

### 10.4 Asset lock state machine (authoritative)

```mermaid
stateDiagram-v2
    [*] --> AVAILABLE
    AVAILABLE --> LOCK_PENDING: Embark requested
    LOCK_PENDING --> LOCKED: unsealed: immediate / sealed: freeze tx confirmed + on-chain owner re-verified
    LOCK_PENDING --> AVAILABLE: freeze failed / timeout → expedition EMBARK_FAILED
    LOCKED --> SETTLING: expedition SETTLED
    SETTLING --> AVAILABLE: survived/recovered → thaw confirmed (sealed) / immediate (unsealed)
    SETTLING --> MEMORIAL: character DEAD/TAKEN → attributes updated (status DEAD)
    SETTLING --> BURN_PENDING: item lost (Fallen unrecovered / wipe)
    BURN_PENDING --> BURNED: burn confirmed (sealed) / tombstone (unsealed)
    AVAILABLE --> LISTED: listing created (sealed only)
    LISTED --> AVAILABLE: cancel / expiry / sold (owner changes)
    AVAILABLE --> RECOVERING: booked into a service (characters)
    RECOVERING --> AVAILABLE: Week completes
    MEMORIAL --> [*]
    BURNED --> [*]
```

**Prevention properties:**

| Threat | Prevented by |
|--------|--------------|
| Transfer during an expedition | On-chain freeze before `ACTIVE`. The DB refuses listing/transfer of non-AVAILABLE assets. |
| Duplicate settlement | `settlements` primary key + idempotent steps |
| Replay attacks | `(expedition_id, seq)`, Idempotency-Keys, nonces |
| Double claiming of rewards | `ledger_tx.idempotency_key = reward:{expedition_id}` |
| Item duplication | Items are rows with unique IDs. Loot materialises only at Settlement. A sealed asset is unique on-chain. `sealed_asset UNIQUE`. |
| Disconnect exploits | Server-held state, no auto-resolution, per-action deterministic RNG |
| Manipulating death/extraction | Server authority + commit-reveal + replay + anchors |

### 10.5 Inscription (mint) flow

1. The player requests Inscription. The server checks eligibility and debits the fee (ledger tx).
2. The outbox `mint_asset` job: the chain service mints a Core asset to the player's linked wallet with the plugins (§10.3), Attributes, and URI.
3. On confirmation: `sealed_asset` is set and a Chronicle entry "Sealed" is recorded.
4. On permanent failure: refund the fee (compensating ledger tx).

### 10.6 Settlement and the outbox

```mermaid
sequenceDiagram
    participant C as Client
    participant API as Expeditions module
    participant R as Rules Engine
    participant DB as PostgreSQL
    participant W as Chain service
    participant S as Solana
    C->>API: command Extract (seq n)
    API->>R: Apply → ExpeditionEnded
    API->>DB: commit events, state=ENDED
    API->>R: Settle(finalState)
    R-->>API: deaths, burns, secured loot, XP, reward basis
    API->>DB: TX: statuses, items, loot rows, ledger (reward × m × Favor), Chronicle,<br/>week+1, outbox rows (thaw/burn/attrs), state=SETTLED
    API-->>C: settlement summary (+ revealed server_seed)
    W->>DB: claim outbox rows
    W->>S: thaw / burn / update attributes
    S-->>W: confirmed
    W->>DB: mark done, record tx signatures, Chronicle tombstones
```

**Failure semantics:**
- A chain job fails → retry with exponential backoff and alert after N attempts. **The gameplay outcome stands.**
- Burn pending but not yet confirmed → the asset stays **frozen**. It never thaws. The DB status shows BURN_PENDING, and the asset is unusable and untradable.
- Thaw pending → the asset is shown "Returning" and cannot embark until the thaw is confirmed.

### 10.7 Anchoring

A daily job builds Merkle roots over the day's settlements, new Chronicle entries, and the ledger balance snapshot (for proof-of-reserves). It posts them with the SPL Memo program (or a minimal anchor account) and publishes the leaves and proofs via API.

### 10.8 LD token and custody (Phase 6, if G4 passes)

- An SPL token (⚠ evaluate Token-2022 extensions vs. the classic SPL Token. Avoid extensions that complicate wallets/DEXs unless needed).
- Genesis mint into allocation vaults. Revoke the mint authority. Freeze authority per OQ-27.
- **Custody account** (multisig-controlled, with an operational hot wallet holding a capped float for withdrawals). Daily reconciliation enforces the custody invariant (Economy §9.5).
- Withdrawals: ledger debit (pending) → outbox `ld_transfer` → finalized → complete. Failure → compensating credit.
- Deposits: monitored addresses or memo-tagged deposits → finalized → ledger credit.

### 10.9 Key management

| Key | Storage | Use |
|-----|---------|-----|
| Collection update authority | Multisig (e.g., Squads) for structural changes. A KMS-held operational delegate for attribute updates. | Attributes, metadata |
| Freeze/Burn delegate authority | KMS/HSM with Ed25519 support (⚠ verify provider) and a policy engine (rate limits, allowlisted job types, anomaly alerts) | Lock, thaw, burn |
| Custody hot wallet | KMS, with a capped float | Withdrawals |
| Treasury, vaults | Multisig with independent signers | Treasury operations |
| Mint authority (LD) | Revoked after genesis | — |

### 10.10 Ownership synchronisation

- On Embark the server **re-reads on-chain ownership** of every sealed asset (owner = the account's linked wallet) before freezing.
- Webhooks/indexer events update `chain_assets`. A reconciliation job runs every 15 minutes and on demand.
- An external sale of an AVAILABLE sealed asset → the asset detaches from the seller's account. It attaches to the buyer's account when they link the wallet that owns it (the *Stranger* rule applies).

---

## 11. Security

| Threat | Controls |
|--------|----------|
| Client tampering / memory editing | Server authority. The client cannot assert outcomes. |
| Speed hacks / bots | Server-side plausibility (command rates, trace validation), behavioural signals, rate limits, Favor caps |
| Session hijacking | Short-lived JWTs, rotating refresh tokens with reuse detection, device binding, re-auth for sensitive actions, TLS everywhere |
| Replay | `seq`, Idempotency-Keys, SIWS nonces with expiry |
| Wallet spoofing | Ed25519 signature verification of SIWS messages. A domain-bound message. |
| Fake deposits | Credit only after `finalized` confirmation from two RPC providers |
| NFT ownership spoofing | On-chain re-verification at Embark/listing. The mirror is not trusted alone. |
| Sybil farms | Economy §10 (Proven, Favor, BD non-transferable, device/wallet graph analysis) |
| Insider abuse | Audited admin tools (append-only `audit_log`), four-eyes approval for balance/asset changes, no direct prod DB writes, the bug-restoration log |
| Key compromise | KMS/HSM, multisig for high-value authorities, the delegate policy engine, hot-wallet float caps, incident runbooks |
| DB inconsistency | Constraints (§5.2), transactional settlement, reconciliation jobs (ledger sums, custody invariant, chain mirror vs. DB) |
| Supply-chain (dependencies) | Lockfiles, dependency scanning, pinned versions, reproducible builds of the Replay Verifier |
| Economic exploits | Anomaly detection on emission per account/content, automatic `m = 0` kill switch per contract type (Economy §9.6) |

**Blockchain does not make the game secure.** Most attack surface is classic web/game security.

Before mainnet: an external security audit (backend + chain service + any program) and a bug bounty (Roadmap G5).

---

## 12. Telemetry and analytics

- The client and server emit structured events (`expedition_started`, `room_entered`, `combat_ended`, `character_died`, `break_resolved`, `extraction`, `sink_spent`, `reward_emitted`, `listing_created`, …) with a schema registry.
- Server events are authoritative for economy metrics. Client events are for UX (session length, screen time).
- Pipeline: the server writes to an events table/queue, then a batch loader feeds the analytics store and dashboards ([BALANCING_AND_ANALYTICS.md](BALANCING_AND_ANALYTICS.md)).
- Privacy: pseudonymous account IDs in analytics. Wallet addresses are never put in analytics tables.

---

## 13. Deployment and operations

| Concern | Proposal |
|---------|----------|
| Environments | `dev` (local Docker Compose), `staging` (Solana devnet), `prod` |
| Packaging | Containers. Stateless API instances behind a load balancer. The chain service runs as a single leader with a standby. |
| Database | Managed PostgreSQL with point-in-time recovery and daily logical backups. Restore drills every quarter. |
| Targets | RPO ≤ 5 min, RTO ≤ 1 h (provisional) |
| CI/CD | Build → unit + property tests → golden replay tests → content lint → integration tests (Testcontainers PostgreSQL) → deploy to staging → manual promotion to prod |
| Observability | OpenTelemetry traces and metrics, structured logs, dashboards, alerts (settlement backlog, outbox failures, custody invariant, emission anomalies) |
| Capacity | Rough estimate: 10k DAU × 1.5 expeditions × ~300 commands ≈ 4.5M commands/day ≈ 50/s average. A modest monolith deployment handles this. Scale out the API horizontally. |
| Client distribution | OQ-05 (storefront policies vs. blockchain features) |
| Feature flags | Server-driven flags for every chain feature, the marketplace, and new content |

---

## 14. Testing strategy

| Layer | Tests |
|-------|-------|
| Rules Engine | Unit tests per formula. Property tests (e.g., "HP never < 0", "stress in 0..100", "a generated dungeon always has a reachable extraction"). **Golden replays** (a recorded seed + commands must reproduce an identical state hash across platforms and .NET versions). |
| Content | Schema validation, reference integrity, balance lint (power budget sums) |
| Simulation | Headless batch runs (`tools/sim`), e.g., 100k expeditions per region per build, comparing outcome distributions against targets (Balancing §4) |
| Server | Integration tests (Testcontainers), concurrency tests (duplicate commands, parallel settlement), chaos tests (kill a process mid-settlement) |
| Chain | Devnet end-to-end: mint → freeze → burn/thaw → transfer. Failure injection (RPC down, tx dropped). |
| Client | GdUnit-style scene tests for presenters. Automated smoke runs (boot, embark, combat, settle). |
| Security | Threat-model review per phase, dependency scanning, external audit before mainnet |
| Load | Simulated 2× target concurrency before each public test |

---

## 15. Scope check (is this realistic for a small team?)

| Component | Phase | Effort note |
|-----------|-------|-------------|
| Rules Engine + content pipeline | 1–2 | The core investment. It pays off in every later phase. |
| Godot presentation | 1–2 | The largest effort (art integration, UI) |
| Backend monolith | 3 | Moderate. Settlement and the ledger need the most care. |
| Chain service | 4 | Small code, high risk. Mostly verification and operations. |
| Policy program (C) | 6+ | Deferred. Requires an audit. |

The architecture deliberately avoids microservices, real-time netcode, custom blockchains, and on-chain gameplay. The risk concentrates in **settlement correctness**, **determinism**, and **key management**, and that is where testing effort goes.
