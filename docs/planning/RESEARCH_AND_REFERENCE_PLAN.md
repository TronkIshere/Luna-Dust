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

Experiments are disposable unless deliberately promoted. They are not production implementations. The criteria and thresholds below were **agreed on 2026-11-22 (P1-PLN-01, [#8](https://github.com/TronkIshere/Luna-Dust/issues/8))**, before any experiment code was written. They inform ADRs; they do not decide them.

**Rules for every experiment report:**

- Each criterion is reported as PASS or FAIL with the raw numbers and the method used. A criterion that could not be measured as written is reported as a **LIMITATION**, never as a PASS.
- A missed threshold is evidence for the ADR. It is not a reason to re-run with a changed threshold. Changing an agreed criterion after 2026-11-22 needs a recorded reason and Project Owner approval **before** the result is measured.
- **Team rubric** (used where a criterion says "team rubric"): each of the 3 team members scores each listed item 1–5 on their own, before any discussion. Pass = mean ≥ 3.5 per item and no score of 1.
- "Files touched" is counted with `git diff --stat` on the commit that makes the change.

### 5.0 Minimum target PC

The low-end PC that E-06 (and later performance checks) measure against. It is a PC-first, 2D pixel-art target at 640×360 internal resolution (GDD §10).

| Component | Minimum target |
|-----------|----------------|
| OS | Windows 10 22H2 or Windows 11, x64; Ubuntu 22.04 LTS x64 or newer |
| CPU | 4-core x64, 2017–2018 laptop class (e.g., Intel Core i5-8250U, AMD Ryzen 5 2500U) |
| RAM | 8 GB |
| GPU | Integrated, Intel UHD Graphics 620 or AMD Radeon Vega 8 class, with Vulkan 1.2 or OpenGL 3.3 |
| Display | 1920×1080 output; the game at 640×360 with ×3 integer scale, fullscreen |

- **Renderer:** Forward+/Mobile (Vulkan) or Compatibility (OpenGL) is an **E-06 finding**, not decided here.
- **Frame-rate threshold:** average ≥ 60 fps **and** 1 % low ≥ 50 fps, over a 60 s capture.
- **Method:**
  - Release export of the E-06 room, Godot 4.7.2, V-Sync off, no frame cap.
  - The capture cycles all 4 light states with the fog shader, particles, and both sprite scales on screen.
  - The first 10 s are discarded as warm-up. Every frame time is logged to CSV.
  - Average fps = frames ÷ seconds. 1 % low = 1 ÷ the 99th-percentile frame time.
  - 3 captures are run; the worst one is reported.
- **Known limitation:** the only registered machine is AM-1 (Ryzen 5 5600H, Radeon RX 5500M, 23.4 GB RAM; [DEVELOPMENT_ENVIRONMENT §5.3](../DEVELOPMENT_ENVIRONMENT.md)), which is well above this spec. A PASS needs a machine at the minimum spec. If none is available, AM-1 is measured as a proxy (on its integrated GPU if one can be selected, otherwise the RX 5500M). The proxy result is recorded as a **LIMITATION**, not a pass.

### 5.1 Godot experiments (P1)

**E-01 — Character/enemy architecture: composition vs. inheritance**
- Question: can characters and enemies be built maintainably from components, and where does inheritance genuinely help?
- Scope: a small working prototype. 1 character + 2 enemies, built twice: a component variant and an inheritance variant.
- Criteria (agreed 2026-11-22):
  - (a) Adding a third enemy with a new behaviour adds **no new base class** in the component variant. Pass/fail, by code inspection of the change commit.
  - (b) Three scripted changes are made in both variants: a third enemy with a new behaviour, a new character stat, and a change to an existing behaviour. Files touched per change are recorded for both. The component variant passes if each change modifies ≤ 3 existing files.
  - (c) Readability: team rubric on each variant ("after ≤ 15 min of reading, I can find and change a given behaviour without help").
- Limitations: small scale may hide large-scale problems.
- Decision impact: Godot architecture baseline (R-1), ADR-02.

**E-02 — Data definitions: Godot Resources vs. JSON**
- Question: should classes, skills, and statuses be defined as Godot Resources, JSON, or both?
- Scope: 1 class, 2 skills, 3 statuses, in both forms.
- Criteria (agreed 2026-11-22), each recorded per format:
  - (a) Authoring speed: a team member who did not build that format adds 1 new skill and 1 new status. Timed from opening the editor or file to the definition loading in the running prototype. Pass: ≤ 10 min per definition.
  - (b) Validation: 5 seeded errors (missing required field, wrong type, unknown referenced ID, duplicate ID, out-of-range value). Pass: **5/5** detected at load, each message naming the file and the field.
  - (c) Diff and merge: a one-field change gives a diff of ≤ 3 changed lines. Two edits to different definitions merge without conflict. Readability of the diff: team rubric.
  - (d) Java consumption (required by some ADR-01 options): a Java 25 (Temurin) program loads all 6 definitions and asserts the same field values as Godot. Pass/fail.
  - (e) ID referencing: references use stable namespaced IDs, not file paths. Test: rename and move a definition file; every reference still resolves. Pass/fail.
- Limitations: tooling maturity is not tested at scale.
- Decision impact: ADR-04 (format), ADR-01.

**E-03 — Combat-flow state machine**
- Question: what combat flow structure (rounds, turns, actions, resolution) stays readable and handles interruptions?
- Scope: 2 vs. 2 units, 2 actions each. Death mid-round. A unit dying during its own action. Retreat.
- Criteria (agreed 2026-11-22):
  - (a) Required automated test cases, pass = **8/8**:
    1. A normal round: each living unit acts once in order, then the round ends.
    2. A unit killed before its turn is skipped; no turn is created for it.
    3. A unit that dies during its own action: the action resolves, its turn ends, nothing further runs for it.
    4. The last enemy dies mid-round: combat ends in victory at once; no queued turns remain.
    5. The last ally dies: combat ends in defeat.
    6. Retreat on the party's turn: combat ends with the retreat outcome; no further turns.
    7. An invalid event for the current state is rejected and the state is unchanged.
    8. Serialise mid-round, deserialise, continue: the final state hash equals an uninterrupted run.
  - (b) Every transition is explicit: a transition table lists every (state, event) → state, and a test fails on any transition outside it.
  - (c) The state is inspectable: a dump is human-readable text or JSON.
  - (d) A new "start of round" effects phase is added. Pass: **0** existing transitions modified (additions only), ≤ 3 existing files touched, and the 8 tests still pass unchanged.
- Limitations: no AI, no full statuses.
- Decision impact: combat architecture baseline, ADR-01 (where the flow lives), ADR-03.

**E-04 — Combat feedback, and outcome independence from visuals**
- Question: can one attack feel satisfying while visuals have zero effect on the resolved result?
- Scope: 1 attack with animation, hit-stop, camera shake, floating damage numbers, particles, a death animation, fast-forward, and skip.
- Criteria (agreed 2026-11-22):
  - (a) The resolved state hash is **identical** with all effects on, all off, at 4× speed, and skipped, across ≥ 100 seeded runs (automated).
  - (b) No event is dropped or duplicated: an automated comparison of the event logs shows every event ID exactly once in all four modes.
  - (c) Feel: ≥ 3 raters, at least 1 from outside the team. Each plays the attack ≥ 5 times and scores it 1–5. Pass: mean ≥ 4.0. Without an outside rater, the result is a LIMITATION. (Changed from "≥ 5 people": the team has 3 people, OQ-32.)
- Limitations: a single attack type.
- Decision impact: presentation pipeline pattern (R-3), the event contract (ADR-03).

**E-05 — Intent, status, and Unreliable Interface representation**
- Question: how are intents and statuses represented so the client can render a *distorted* intent without knowing the truth?
- Scope: 3 statuses (DoT, stun, mark), 2 intent types, 1 distortion.
- Criteria (agreed 2026-11-22):
  - (a) A schema draft for the status and intent payloads exists as a file. Pass/fail.
  - (b) Hidden truth never reaches the client, checked by an automated scan. Over ≥ 100 seeded turns with the distortion active, every client-visible payload is captured and scanned for the true-intent fields and values. Pass: **0** leaks.
  - (c) Rendering needs no special case: distorted and undistorted intents use the same render path. Pass: 0 conditionals on distortion in the client rendering code (code inspection).
- Decision impact: ADR-03.

**E-06 — Pixel-art look (G0)**
- Question: does the visual direction hold up in Godot?
- Scope: one room using TileMapLayer, 2D lights and occluders, 4 light states, fog shader, particles, camera. One character and one enemy at both sprite scales.
- Criteria (agreed 2026-11-22):
  - (a) Team rubric against GDD §10. Items:
    - clean 640×360 integer scaling (no shimmer while the camera moves);
    - readable 16×16 tiles;
    - both sprite scales (16×24 and 32×48) readable in the same room;
    - the 4 light states clearly distinguishable;
    - a near-black ambient with a readable lantern radius;
    - fog and particles do not hide units.
  - (b) Frame rate on the minimum target PC (§5.0): average ≥ 60 fps and 1 % low ≥ 50 fps, measured by the §5.0 method. A measurement on AM-1 alone is a LIMITATION.
  - (c) Renderer used and why: recorded as a finding.
- Decision impact: Gate G0, the art pipeline.

### 5.2 Rules-boundary experiments (P1)

**E-07 — Comparative rules-boundary experiment**
- Question: which rules execution boundary should Luna Dust use?
- Scope: **the same damage formula and the same status-effect test cases** (e.g., Bleed ticking, Stun skipping a turn, a crit, a death check) implemented under:
  - **A**, Java-authoritative rules with a thin Godot client (Godot ↔ local Java process).
  - **B**, Godot gameplay logic with Java authoritative validation, using a shared specification and conformance tests (shared test vectors run against both implementations).
  - Any other option only if R-1…R-4 research supports it.
- **Evaluation criteria (agreed 2026-11-22):** measured on AM-1 unless stated.

| Criterion | Measure and method | Agreed threshold | Change from proposal |
|-----------|--------------------|------------------|----------------------|
| Packaging | Added size of the prototype export vs. a Godot-only export, per OS | ≤ 80 MB added. Per-OS packaging works on Windows and Linux. | None |
| Startup time | Cold start to playable, with no prior instance running. Median of 10 starts. | ≤ 3 s added | None |
| Latency | Command-to-resolved-result p95 over ≥ 1,000 local commands | ≤ 50 ms (A). ≤ 16 ms, with no network hop in the play path (B). | B reworded from "no added latency", which is not measurable as written. 16 ms is one frame at 60 fps. |
| Iteration speed | Save to visible in the running prototype. Median of 5 edits each. | Data ≤ 30 s, logic ≤ 2 min | None |
| Rule consistency | Conformance across ≥ 200 generated test vectors; 10 replays of a golden combat | 100 % agreement (B). Identical state hash on every replay (both). | None |
| Change effort | Time logged to add one new status effect end-to-end, plus files touched | Recorded per option and compared (no pass mark) | Method added: time log |
| Debuggability | Each of the 3 developers steps through the same seeded failing case in each option and scores it 1–5 | Mean score recorded per option and compared (no pass mark) | Changed from "qualitatively" to a scored rubric |
| Security | A note per option on where a client could tamper with an outcome | Note exists for every option | Row added: P1 plan §7 lists a security note for E-07 |

- **Equal effort:** time is logged per option. Total logged time for A and B must differ by ≤ 20 %. Otherwise the comparison is reported as a LIMITATION, and the weaker-tested option gets an extra time-boxed run (P1 plan §8).
- Limitations: a small rule set may understate B's long-term duplication cost. Developer familiarity may bias iteration-speed results.
- Decision impact: **ADR-01, ADR-02, ADR-05.**

**E-08 — Deterministic replay**
- Question: does each candidate architecture produce identical results from the same seed and commands?
- Scope: one combat. Seeded PRNG. Golden replay. Java, plus GDScript if option B.
- Criteria (agreed 2026-11-22):
  - **Environments:** Windows 11 on AM-1, and Linux. WSL2 Ubuntu-24.04 on AM-1 is acceptable as the Linux environment and is recorded as such: it is not a separate machine.
  - **JVM builds:** Temurin 25 plus one other OpenJDK 25 distribution (e.g., Microsoft Build of OpenJDK or Amazon Corretto). If no second build can be installed, this is a LIMITATION.
  - **Runs:** 10 replays per environment × JVM build (and Godot 4.7.2 on both OSs for GDScript, if B).
  - **Pass:** 0 hash mismatches across all runs, and every hash equals the committed golden hash.
- Decision impact: ADR-07, ADR-01.

**E-09 — Contract synchronisation**
- Question: how are client and server kept in sync on commands, events, and state?
- Scope: JSON Schema for 3 commands and 5 events. Contract tests on both sides.
- Criteria (agreed 2026-11-22). Hosted CI is deferred ([GITHUB_WORKFLOW §5.2](execution/GITHUB_WORKFLOW.md#52-validation-local-first)), so the checks run locally. "Local validation" means `python scripts/ci/validate_local.py` if the experiment's tests are wired into it, otherwise the experiment's own documented test command.
  - (a) Two breaking changes (add a required field to a command; rename an event field): the outdated side's contract tests **fail** in local validation, and pass once that side is updated. Pass: 2/2.
  - (b) One compatible change (add an optional field) keeps both sides passing.
- Decision impact: ADR-03.

### 5.3 Java backend experiments (P1; generic, not game economy)

**E-10 — Idempotent command handling and recovery**
- Question: how do we get *effectively-once* outcomes for commands and a settlement-like transaction?
- Scope: a generic Java service + PostgreSQL (Testcontainers). Duplicate requests, concurrent duplicates, a crash between commit and response, a crash mid-transaction.
- Criteria (agreed 2026-11-22):
  - (a) ≥ 1,000 injected-failure runs, with each of the 4 failure types in ≥ 250 of them. After every run, a database invariant query checks the result. Pass: **0** duplicate effects and **0** partial writes.
  - (b) A note documents the guarantee boundaries: what the database guarantees vs. what idempotency keys guarantee. Pass/fail.
- Limitations: a generic workload, not the real settlement.
- Decision impact: ADR-06, ADR-07 (informs, decided at P5 platform-track start).

**E-11 — Godot ↔ Java HTTP communication**
- Question: what client-side patterns make HTTP play robust?
- Scope: login and token refresh, a standard error model, timeouts, retries with idempotency keys, disconnect and resume of a session.
- Criteria (agreed 2026-11-22):
  - (a) ≥ 100 forced retries, with the response dropped after the server commits. Pass: the server-side effect count is 1 in every case (0 double-applies).
  - (b) ≥ 20 runs where the access token expires mid-session. Pass: the request succeeds after a transparent refresh in every run, with 0 errors shown to the user.
  - (c) ≥ 100 forced disconnects at random points. Pass: after resume, the client state hash equals the server state in every case.
  - (d) Every error response in these tests matches the standard error schema (automated check).
- Decision impact: ADR-09, ADR-11.

### 5.4 Solana spikes (P1; standalone, isolated from the game economy)

No real money, no mainnet, no token launch. Nothing here touches the game's ledger or inventory.

**E-12 — Mock transaction lifecycle**
- Question: what transaction states and failure modes must a backend handle?
- Scope: an in-memory state machine (built → signed → submitted → processed → confirmed → finalized, plus dropped, expired, and failed), with retries keyed by an idempotency key.
- Criteria (agreed 2026-11-22):
  - (a) ≥ 1,000 runs with drops, expiries, failures and retries injected at random states. Pass: **0** duplicate effects (at most 1 effect per idempotency key).
  - (b) Each of the 9 states is reached in at least one run, and each is observable through a status query and a logged transition. Pass: 9/9.
- Decision impact: ADR-10, P9 design.

**E-13 — Wallet message signing without funds**
- Question: how does a wallet prove ownership to a backend?
- Scope: a browser page with a wallet signs a nonce message. A Java service verifies the Ed25519 signature. No transaction is sent.
- Criteria (agreed 2026-11-22):
  - (a) Valid signatures: 20 fresh nonces signed with the wallet are all accepted (20/20).
  - (b) Negative cases, each an automated test against the Java verifier. Pass: all 5 rejected:
    - a replayed nonce;
    - an altered message (1 byte changed);
    - a signature from a different key;
    - an expired nonce (older than its TTL);
    - a malformed signature (wrong length).
  - (c) No transaction is sent: the page uses only message signing, checked by code inspection.
- Decision impact: ADR-10, ADR-11 (wallet linking later).

**E-14 — Local-validator token operations (where feasible)**
- Question: what does a real token lifecycle look like in code?
- Scope: on a local validator, create a mint, mint to an account, transfer, and burn. Use the CLI and, if feasible, a Java client (solanaj or Sava). Observe the confirmation levels.
- Criteria (agreed 2026-11-22):
  - (a) All four operations are performed on the local validator. Each has a recorded transaction signature and its observed confirmation levels. Pass: 4/4.
  - (b) A comparison table for each client tried (CLI, solanaj, Sava) records operations supported (n/4), licence, date of the last release, whether it runs on Temurin 25, and the lines of code needed for the four operations. Pass: the table is complete for every client tried. A client that cannot be run is recorded with the reason.
  - (c) A note lists each E-12 mock state as matched or not matched by what was observed.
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
