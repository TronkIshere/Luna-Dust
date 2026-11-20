# Research and Reference Plan

> Purpose: learn from real implementations **before** committing to Luna Dust's architecture, and turn the learning into decisions ([ARCHITECTURE_DECISIONS_TO_RESOLVE.md](ARCHITECTURE_DECISIONS_TO_RESOLVE.md)) through small experiments with pre-defined evaluation criteria.
> All external research is **read-only**: no repositories created, no pull requests, issues, or contributions to external projects.
> Research and experiments run in **P1**. A few experiments are scheduled later on purpose: E-16 before P6 content production, and the complete Solana module in P9 ([PHASE_BREAKDOWN.md](PHASE_BREAKDOWN.md)).

## 1. Reference selection criteria

A reference qualifies only if it meets most of these. Popularity alone is not enough.

| Criterion | Why |
|-----------|-----|
| Readable, well-structured source code | We study structure, not features |
| Maintained, or historically significant (state which) | Avoid learning abandoned patterns by accident |
| Engine/language version close to ours (Godot 4.x, current Java LTS) | Godot 3 or old-Java patterns may not transfer |
| Relevant problem (RPG systems, turn-based combat, authoritative servers, ledgers, Solana clients) | Transferable lessons |
| **Known licence** | Copyleft (GPL/AGPL) code is **study only, never copied**. Permissive (MIT/Apache) code may be adapted with attribution, only if the team approves. Non-standard licences need review. |
| Has tests, docs, or design notes | Shows reasoning, not just results |

## 2. Verification status of references

**No reference in §4 has had its source code reviewed yet.**

| Mark | Meaning |
|------|---------|
| **EXISTS** | The repository was seen in a web search on 2026-11-20. Nothing else is verified. |
| **NAMED** | Named from general knowledge. Even its existence is unverified. |

For **every** reference, the licence, maintenance status, engine/language version, and module/file locations are **UNVERIFIED**. They are the first thing checked in P1. "Modules to inspect" describes *what to look for*, not confirmed paths. A reference that fails §1 is dropped and replaced.

## 3. Research record template

Each area produces one internal note (`docs/research/<area>.md`, created in P1):

```
Reference: <name> — <repository URL>
Verified on <date>: licence / last activity / engine-language version / commit studied
Modules and files studied (actual paths):
Patterns found:
What we learn:
What we must NOT copy (and why):
Applicability to Luna Dust:
Recommended decision(s) → ADR-xx:
Open doubts → experiment E-xx:
```

## 4. Research areas and references

### R-1 Godot architecture
**Questions:**
- Project and scene organisation. Node hierarchy.
- Autoloads (what belongs there and what must not).
- Signals vs. direct calls vs. an event bus.
- Inheritance vs. composition (component nodes, Resources as components).
- State machines (node-based, code, plugin).
- AnimationPlayer and AnimationTree.
- TileMap/TileMapLayer, 2D lighting and occluders, shaders, particles, camera effects.
- Save/load. Scene transitions. UI/gameplay separation.

| Reference | URL | Status | Inspect for | Study, don't copy |
|-----------|-----|--------|-------------|-------------------|
| Godot demo projects (official) | https://github.com/godotengine/godot-demo-projects | NAMED (official repo) | 2D demos: lights and shadows, tilemaps, particles, GUI, scene loading, save/load. Autoload and signal usage. | Idiomatic engine usage. Not an RPG-scale architecture. |
| Godot documentation, best-practices section | https://docs.godotengine.org | NAMED (official) | Scene organisation, autoloads vs. regular nodes, data preferences, Resources | Official guidance |
| GDQuest Godot Open RPG | https://github.com/gdquest-demos/godot-open-rpg | EXISTS | Overall project layout, field ↔ combat scene transitions, UI separation, Resource usage | Structure and naming. A work-in-progress per its README. |
| Godot State Charts (plugin) | https://github.com/derkork/godot-statecharts | NAMED | State chart model vs. hand-rolled state machines | When a plugin is worth it |
| LimboAI (plugin) | https://github.com/limbonaut/limboai | NAMED | Hierarchical state machines and behaviour trees in Godot 4 | Whether enemy AI structure needs this (depends on ADR-01: AI may live in Java) |
| Phantom Camera (plugin) | https://github.com/ramokz/phantom-camera | NAMED | Camera follow, shake, transitions | Camera feedback patterns |

### R-2 RPG systems (in Godot, and rules-heavy references elsewhere)
**Questions:** classes and attributes, progression, equipment and inventory, skills and abilities as data, effect pipelines, status effects (stacking, duration, tick order), enemy representation and behaviour.

**Studied in Godot regardless of where authoritative rules end up (ADR-01).**

| Reference | URL | Status | Inspect for | Study, don't copy |
|-----------|-----|--------|-------------|-------------------|
| GDQuest Godot Open RPG | https://github.com/gdquest-demos/godot-open-rpg | EXISTS | Battler/character representation, actions/skills as data, turn queue, status handling | Data and composition patterns |
| Godot Tactical RPG (ramaureirac) | https://github.com/ramaureirac/godot-tactical-rpg | EXISTS | Tactical unit, turn, and map organisation | Tactical structure (3D, but logic patterns transfer) |
| 2D Tactical RPG Demo (HopeMetal) | https://github.com/HopeMetal/2DTacticalRPGDemo | NAMED (asset-library entry seen) | 2D combatant and turn handling | Small-scale structure |
| SelinaDev Godot 4 roguelike tutorial | https://github.com/SelinaDev/Godot-Roguelike-Tutorial | EXISTS | Component-based entities, items, inventory, save/load (13-part written series) | Composition-first entity design |
| GLoot (inventory plugin) | https://github.com/peter-kish/gloot | NAMED | Inventory and item data models in Godot 4 | Item and inventory modelling |
| Shattered Pixel Dungeon (Java) | https://github.com/00-Evan/shattered-pixel-dungeon | NAMED | Buff/debuff classes, item hierarchy, mob behaviour (Java package structure) | **GPL: study only.** Effect modelling ideas. |
| XMage (Java) | https://github.com/magefree/mage | NAMED | Rules resolution and effect layering (target the game-engine modules only; the repo is very large) | Complex-effect resolution patterns |
| Forge (Java) | https://github.com/Card-Forge/forge | NAMED | Game-rules engine module | **GPL: study only** |

### R-3 Turn-based combat and visual feedback
**Questions:**
- Turn order and action resolution. Enemy intent telegraphing. Skill execution pipelines.
- Damage and status resolution.
- Animation synchronisation with already-resolved outcomes. Awaiting completion via signals and `await`.
- Combat state transitions.
- Hit feedback, hit-stop, camera shake, floating damage numbers.
- Particles and shaders. Death and impact animations.
- Fast-forward and skip.

| Reference | URL | Status | Inspect for |
|-----------|-----|--------|-------------|
| GDQuest Godot Open RPG | https://github.com/gdquest-demos/godot-open-rpg | EXISTS | Combat flow, action sequencing, animation/feedback hooks |
| 3D Turn-Based Combat template | https://github.com/Cute-Fame-Studio/3D-TurnBasedCombat | EXISTS | Turn system and UI flow (3D, logic patterns only) |
| Godot docs: AnimationPlayer, AnimationTree, Tween, GPUParticles2D, CanvasItem shaders | https://docs.godotengine.org | NAMED (official) | Feedback toolkit primitives |
| Godot demo projects | https://github.com/godotengine/godot-demo-projects | NAMED | Particle and shader demos |

**Target outcome:** a "rules resolve, presentation replays" pattern that works under *any* ADR-01 option. Outcomes are fixed before animation, and presentation consumes an ordered event list.

### R-4 Java game backend and Godot ↔ Java communication
**Questions:**
- Server architecture (modular monolith layout).
- Authentication and authorization.
- Persistence and transaction management.
- Idempotency keys, request deduplication, and recovery after crashes.
- **Effectively-once outcomes** (rather than assuming "exactly-once" delivery).
- Double-entry ledger design. Inventory consistency.
- Security and anti-cheat boundaries.
- Integration testing with a real database.
- Godot ↔ Java over HTTP: auth token handling (access/refresh), error models, timeouts, retries, reconnect and resume.

| Reference | URL | Status | Inspect for | Study, don't copy |
|-----------|-----|--------|-------------|-------------------|
| Spring Boot reference docs and guides | https://spring.io/guides | NAMED (official) | Project structure, transactions, security, testing | — |
| Spring Security reference | https://docs.spring.io/spring-security/reference/ | NAMED (official) | Token-based auth, authorization | — |
| Testcontainers for Java | https://github.com/testcontainers/testcontainers-java | NAMED | Real-PostgreSQL integration tests | — |
| Flyway | https://github.com/flyway/flyway | NAMED | Schema migrations | Licence editions differ: check |
| XMage server | https://github.com/magefree/mage | NAMED | Authoritative turn-based server/client split, session handling | Turn-based authority patterns |
| Lichess server (Scala/JVM) | https://github.com/lichess-org/lila | NAMED | Move validation, game state persistence at scale | **AGPL: study only** |
| Apache Fineract | https://github.com/apache/fineract | NAMED | Double-entry accounting and journal entries | Ledger concepts. Enterprise-scale, so take ideas only. |

### R-5 Solana (source-code study + P1 spikes; complete module in P9)
**Questions:**
- Accounts and ownership. Programs and instructions.
- Wallets and signing (message vs. transaction).
- Transaction construction, lifecycle, confirmation levels, and expiry.
- SPL Token concepts. NFT/Metaplex concepts.
- Backend-to-chain boundaries. Java client options.
- Game-side inventory vs. on-chain ownership.
- Mock and local-validator workflows.

| Reference | URL | Status | Inspect for | Notes |
|-----------|-----|--------|-------------|-------|
| Solana documentation | https://solana.com/docs | EXISTS (official) | Core concepts, transactions, tokens, client SDK pages (incl. Java community SDKs) | Primary source |
| Solana program examples | https://github.com/solana-foundation/program-examples | EXISTS (org location to confirm) | Small programs showing accounts, instructions, tokens | Read the code. No deployment needed. |
| Anchor framework | https://github.com/solana-foundation/anchor | EXISTS (formerly coral-xyz/anchor) | Program/instruction/account structure, IDLs | Apache-2.0 per listing (verify) |
| Wallet Adapter | https://github.com/anza-xyz/wallet-adapter | NAMED | Wallet connection and message signing in a browser | For E-14 |
| Agave validator (includes `solana-test-validator`) | https://github.com/anza-xyz/agave | NAMED | Local validator usage (docs, not internals) | For E-15 |
| SPL Token program and docs | https://spl.solana.com/token (docs). Programs under https://github.com/solana-program | NAMED | Mint, token account, transfer, burn semantics | Repo organisation may have changed: verify |
| Metaplex Core | https://github.com/metaplex-foundation/mpl-core | NAMED | Current NFT asset model, freeze/burn concepts | **Metaplex has used non-standard licences: review before any reuse** |
| solanaj (Java) | https://github.com/skynetcap/solanaj | EXISTS | RPC client, transaction building in Java | MIT per listing (verify). Maturity to assess. |
| Sava (Java) | https://github.com/sava-software/sava | EXISTS (via its docs/site) | Modern Java SDK, RPC, transaction building | Requires a recent Java and GitHub Packages access per its docs (verify) |

### R-6 Content and dialogue tooling (supports OQ-41)
| Reference | URL | Status | Inspect for |
|-----------|-----|--------|-------------|
| Dialogic | https://github.com/dialogic-godot/dialogic | NAMED | Dialogue authoring for writers, data format, localisation |
| Dialogue Manager | https://github.com/nathanhoad/godot_dialogue_manager | NAMED | Script-based dialogue, data references to game state |

## 5. Experiments

Every experiment records six things:

1. **Question.**
2. **Scope** (a hard limit).
3. **Evaluation criteria**, written and agreed **before implementation**.
4. **Measured result** (recorded after).
5. **Limitations.**
6. **Decision impact.**

Experiments are disposable unless deliberately promoted. They are not production implementations. Thresholds below are **proposed**. The team confirms or edits them at P1 start, before any experiment code is written.

### 5.1 Godot experiments (P1)

**E-01 — Character/enemy architecture: composition vs. inheritance**
- Question: can characters and enemies be built maintainably from components, and where does inheritance genuinely help?
- Scope: a small working prototype. 1 character + 2 enemies, built twice: a component variant and an inheritance variant.
- Criteria: adding a third enemy with a new behaviour requires no new base class (component variant). Count of files/classes touched per change. A team readability review.
- Limitations: small scale may hide large-scale problems.
- Decision impact: Godot architecture baseline (R-1), ADR-02.

**E-02 — Data definitions: Godot Resources vs. JSON**
- Question: should classes, skills, and statuses be defined as Godot Resources, JSON, or both?
- Scope: 1 class, 2 skills, 3 statuses, in both forms.
- Criteria: editor authoring speed for a designer, validation and error reporting, diff and merge readability, **whether a Java process can consume the definitions** (required by some ADR-01 options), and the ID-referencing approach.
- Limitations: tooling maturity is not tested at scale.
- Decision impact: ADR-04 (format), ADR-01.

**E-03 — Combat-flow state machine**
- Question: what combat flow structure (rounds, turns, actions, resolution) stays readable and handles interruptions?
- Scope: 2 vs. 2 units, 2 actions each. Death mid-round. A unit dying during its own action. Retreat.
- Criteria: every transition is explicit. Death interrupts correctly with no orphan turns. The state is inspectable and serialisable. A new phase (e.g., "start of round" effects) can be added without restructuring.
- Limitations: no AI, no full statuses.
- Decision impact: combat architecture baseline, ADR-01 (where the flow lives), ADR-03.

**E-04 — Combat feedback, and outcome independence from visuals**
- Question: can one attack feel satisfying while visuals have zero effect on the resolved result?
- Scope: 1 attack with animation, hit-stop, camera shake, floating damage numbers, particles, a death animation, fast-forward, and skip.
- Criteria: (a) the resolved state hash is **identical** with all effects on, all off, at 4× speed, and skipped, across ≥ 100 seeded runs. (b) No event is dropped or duplicated. (c) Playtester rating of "feel" (≥ 4/5 from ≥ 5 people).
- Limitations: a single attack type.
- Decision impact: presentation pipeline pattern (R-3), the event contract (ADR-03).

**E-05 — Intent, status, and Unreliable Interface representation**
- Question: how are intents and statuses represented so the client can render a *distorted* intent without knowing the truth?
- Scope: 3 statuses (DoT, stun, mark), 2 intent types, 1 distortion.
- Criteria: a schema draft exists. Hidden truth never appears in client-visible data. Rendering needs no special-case logic.
- Decision impact: ADR-03.

**E-06 — Pixel-art look (G0)**
- Question: does the visual direction hold up in Godot?
- Scope: one room using TileMapLayer, 2D lights and occluders, 4 light states, fog shader, particles, camera. One character and one enemy at both sprite scales.
- Criteria: team review against GDD §10. Stable frame rate on the minimum target PC (to be defined at P1 start).
- Decision impact: Gate G0, the art pipeline.

### 5.2 Rules-boundary experiments (P1)

**E-07 — Comparative rules-boundary experiment**
- Question: which rules execution boundary should Luna Dust use?
- Scope: **the same damage formula and the same status-effect test cases** (e.g., Bleed ticking, Stun skipping a turn, a crit, a death check) implemented under:
  - **A**, Java-authoritative rules with a thin Godot client (Godot ↔ local Java process).
  - **B**, Godot gameplay logic with Java authoritative validation, using a shared specification and conformance tests (shared test vectors run against both implementations).
  - Any other option only if R-1…R-4 research supports it.
- **Evaluation criteria (proposed thresholds, to be confirmed before implementation):**

| Criterion | Measure | Proposed threshold |
|-----------|---------|--------------------|
| Packaging | Added size of the prototype build vs. a Godot-only build | ≤ 80 MB added. Per-OS packaging works on Windows and Linux. |
| Startup time | Cold start to playable | ≤ 3 s added |
| Latency | Command round-trip p95 (local) | ≤ 50 ms (A). No added latency for local play (B). |
| Iteration speed | Edit-to-see time: data change / logic change | Data ≤ 30 s, logic ≤ 2 min |
| Rule consistency | Conformance across ≥ 200 generated test vectors | 100% agreement (B). Deterministic replay (both). |
| Change effort | Time to add one new status effect end-to-end | Recorded per option, compared |
| Debuggability | Developer assessment of stepping through a failing case | Recorded qualitatively |

- Limitations: a small rule set may understate B's long-term duplication cost. Developer familiarity may bias iteration-speed results.
- Decision impact: **ADR-01, ADR-02, ADR-05.**

**E-08 — Deterministic replay**
- Question: does each candidate architecture produce identical results from the same seed and commands?
- Scope: one combat. Seeded PRNG. Golden replay. Java, plus GDScript if option B.
- Criteria: identical state hash across runs, machines (Windows and Linux), and two JVM builds if available.
- Decision impact: ADR-07, ADR-01.

**E-09 — Contract synchronisation**
- Question: how are client and server kept in sync on commands, events, and state?
- Scope: JSON Schema for 3 commands and 5 events. Contract tests on both sides.
- Criteria: a schema change breaks the CI of whichever side is outdated.
- Decision impact: ADR-03.

### 5.3 Java backend experiments (P1; generic, not game economy)

**E-10 — Idempotent command handling and recovery**
- Question: how do we get *effectively-once* outcomes for commands and a settlement-like transaction?
- Scope: a generic Java service + PostgreSQL (Testcontainers). Duplicate requests, concurrent duplicates, a crash between commit and response, a crash mid-transaction.
- Criteria: zero duplicate effects and zero partial writes across ≥ 1,000 injected-failure runs. Documented guarantee boundaries (what the database guarantees vs. what idempotency keys guarantee).
- Limitations: a generic workload, not the real settlement.
- Decision impact: ADR-06, ADR-07 (informs, decided at P5 platform-track start).

**E-11 — Godot ↔ Java HTTP communication**
- Question: what client-side patterns make HTTP play robust?
- Scope: login and token refresh, a standard error model, timeouts, retries with idempotency keys, disconnect and resume of a session.
- Criteria: retry never double-applies. An expired token refreshes transparently. Resume restores state after a forced disconnect.
- Decision impact: ADR-09, ADR-11.

### 5.4 Solana spikes (P1; standalone, isolated from the game economy)

No real money, no mainnet, no token launch. Nothing here touches the game's ledger or inventory.

**E-12 — Mock transaction lifecycle**
- Question: what transaction states and failure modes must a backend handle?
- Scope: an in-memory state machine (built → signed → submitted → processed → confirmed → finalized, plus dropped, expired, and failed), with retries keyed by an idempotency key.
- Criteria: no duplicate effect under injected drops and retries. Each state is observable.
- Decision impact: ADR-10, P9 design.

**E-13 — Wallet message signing without funds**
- Question: how does a wallet prove ownership to a backend?
- Scope: a browser page with a wallet signs a nonce message. A Java service verifies the Ed25519 signature. No transaction is sent.
- Criteria: valid signatures accepted. Replayed or altered messages rejected.
- Decision impact: ADR-10, ADR-11 (wallet linking later).

**E-14 — Local-validator token operations (where feasible)**
- Question: what does a real token lifecycle look like in code?
- Scope: on a local validator, create a mint, mint to an account, transfer, and burn. Use the CLI and, if feasible, a Java client (solanaj or Sava). Observe the confirmation levels.
- Criteria: all four operations performed and observed. A comparison of the Java client options. Notes on how this differs from the E-12 mock.
- Limitations: a local validator is not a real network.
- Decision impact: ADR-10 (Java client choice, mock fidelity).

### 5.5 Scheduled later on purpose

| ID | Question | When | Why not P1 |
|----|----------|------|-----------|
| E-15 | World Director modifier hook shape: can a modifier change light decay and enemy weights through data only? | P2 | Needs the rules foundation |
| E-16 | Canto pack versioning and save migration: does a content-version bump keep old saves valid? | End of P4 / during P5, **before P6 content production** | Needs persistence and real content IDs |
| — | Game-specific settlement and economy under failure | P5, **after G1** | Avoid building economy settlement before gameplay is validated |
| — | Complete simulated Solana module | P9 | Builds on P1 spikes and the P5 backend |

## 6. Outputs of P1 research

1. Research notes R-1…R-6, with verified reference facts.
2. Experiment reports E-01…E-14 with all six fields.
3. Decisions brought to the team: ADR-01, 02, 03 (v0), 04 (format), 05. ADR-08 tentative.
4. An **architecture baseline** note for P2.

Research is time-boxed. Unanswered questions become recorded risks or follow-up experiments, not open-ended extensions.
