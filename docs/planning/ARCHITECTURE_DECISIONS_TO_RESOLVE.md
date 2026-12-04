# Architecture Decisions to Resolve

> Status: **all decisions below are OPEN** unless they restate a confirmed direction. This document records options, evaluation criteria, evidence, and the decision point. It does not decide. Decisions are recorded in [OPEN_QUESTIONS_AND_DECISIONS.md](../OPEN_QUESTIONS_AND_DECISIONS.md).
> **Confirmed input:** the backend is **Java** (C-13). ADR-01 selects Java-authoritative rules and a thin Godot client. Experiments (`E-xx`) are in [RESEARCH_AND_REFERENCE_PLAN.md](RESEARCH_AND_REFERENCE_PLAN.md). Phases (`P-x`) are in [PHASE_BREAKDOWN.md](PHASE_BREAKDOWN.md).

## Summary

| ADR | Decision | Decide at | Evidence |
|-----|----------|-----------|----------|
| ADR-01 | Rules execution boundary between Godot and the Java backend | End of P1 | E-07, E-08, E-02, E-03, R-1–R-4 |
| ADR-02 | Godot client language(s): GDScript / C# boundaries | End of P1 | E-01, E-03, E-04, E-07 |
| ADR-03 | Client/server contract (commands, events, state, previews) | v0 at end of P1, revised per phase | E-04, E-05, E-09 |
| ADR-04 | Content data format (P1) and Canto pack conventions/versioning (before P6) | Format: end of P1. Packs: before P6 content production. | E-02, E-16 |
| ADR-05 | How the playable prototype runs the rules | End of P1 | E-07 |
| ADR-06 | Persistence strategy | **P5 platform-track start** (may be during P2) | E-10 |
| ADR-07 | Determinism and effectively-once outcomes | Determinism: end of P1. Settlement model: P5 platform-track start. | E-08, E-10 |
| ADR-08 | Java framework and backend structure | Tentative end of P1. Final at **P5 platform-track start**. | R-4, E-10, E-11 |
| ADR-09 | Client-server transport | End of P1 (local), P5 (online) | E-07, E-11 |
| ADR-10 | Solana simulation architecture | Initial at end of P1. Final at P9 start. | E-12, E-13, E-14 |
| ADR-11 | Authentication approach | **P5 platform-track start** | R-4, E-11, E-13 |
| ADR-12 | World Director modifier hook shape | P2 | E-15 |
| ADR-13 | P14 asset program: canonical Core custody, escrow, funded orders, character records | P14 start | [P14 program design](phases/P14_PROGRAM_DESIGN.md) |
| ADR-14 | P15 browser architecture: code migration to Phaser/TypeScript, Java rules in the browser through TeaVM | P15 start | [E-18](../research/experiments/E-18.md), [P15 source inventory](phases/P15_SOURCE_INVENTORY.md) |

---

## ADR-01 — Rules execution boundary

**Context.** The earlier docs assumed one C#/.NET rules engine shared by a C# Godot client and an ASP.NET Core server (old D-23/D-24, PA-2). With the Java backend confirmed (C-13), that premise is withdrawn. It is **not** replaced by an assumed answer.

**Hard constraints (from confirmed directions):**
- Persistent and economically important outcomes (death, item loss and burning, Luna Dust, loot) must be decided or validated by the Java backend (C-6, C-13).
- Outcomes must be reproducible (deterministic replay) so disputes and bugs can be investigated.
- Animation timing must never change a result.
- The game must remain playable without blockchain.
- Avoid a second backend language, and avoid duplicating critical logic without justification.

**Options:**

| Option | Description | Strengths | Weaknesses / costs |
|--------|-------------|-----------|--------------------|
| **A. Java-authoritative rules, thin Godot client** | One rules implementation in Java. Godot sends commands and replays resolved events. Previews are computed by Java. | One implementation. Authority by construction. No drift. | A Java process is needed even for the prototype (packaging, startup, two processes). Every rules change needs a Java rebuild. Round-trip on every action. |
| **B. Godot gameplay logic + Java authoritative validation** | Rules run in Godot for immediate play. Java re-executes or validates the same rules for persistent outcomes. A shared specification and **conformance test vectors** keep both in agreement. | Fast local iteration. Rich client-side play. Offline-capable prototype. | Two implementations of critical logic. Conformance discipline is required forever. Validation design must prevent a tampered client from forcing outcomes. |
| **C. Java-authoritative rules + a non-authoritative Godot mirror for previews** | Like A, but the client mirrors a subset (hit %, previews) for responsiveness | Snappier UX than A | Partial duplication. Previews can disagree with outcomes. |
| *Other options* | e.g., a third language compiled for both sides, or keeping a separate .NET rules service | Only if P1 research shows a compelling reason | Adds a language or deployable. Contradicts "avoid a second backend language". |

**Evaluation criteria:** the comparative experiment **E-07** (packaging, startup, latency, iteration speed, rule consistency, change effort, debuggability), with thresholds agreed **before** implementation. Also E-08 (determinism) and security analysis (can a modified client force an outcome under each option?).

### ADR-01 decision and evidence

**Status:** Decided, 2026-11-23, by the Project Owner. [Approval record](https://github.com/TronkIshere/Luna-Dust/issues/30#issuecomment-7107033815)

**Decision:** Adopt **A**. Keep one Java rules implementation for authoritative resolution and previews. Godot sends commands and presents the resulting ordered events and state. A met the measured prototype thresholds and avoids maintaining a second rules implementation. Revisit C only if a later measurement shows a preview responsiveness problem.

| Evidence | Result and consequence |
|---|---|
| Packaging and startup | A added 45.09 MB on Windows and 55.54 MB on Linux/WSL2 against the 80 MB ceiling. Median added startup was 0.662 s against the 3 s ceiling. B added 0.01 MB with no measured startup penalty. Both passed packaging and startup. |
| Command latency and iteration | A measured 0.795 ms p95 against its 50 ms local threshold. B measured 0.011 ms against its 16 ms threshold. Both passed the data and logic iteration thresholds. These were local measurements on AM-1. |
| Conformance and replay | B matched Java across 500/500 vectors. E-08 reproduced the same golden hash in 5,000 replays across Windows, Linux, Java and GDScript. Final-state hashing alone missed 40 of 60 negative controls, so golden replay checks should include ordered events. |
| Change effort and debuggability | The sampled status change touched two files under A and five under B. Debuggability was scored by one rater. The implementation effort gap was 64.3% against a 20% target, an accepted limitation of the comparison. |
| Trust boundary | Both options require server-owned setup and seed for persistent outcomes. In B, the validator accepted forged setup when it trusted the claimant's setup. It rejected that claim when it used stored server setup. B's client can still predict its local rolls. |
| Option C | E-07 compared A and B. The value and drift cost of a client-side preview mirror remain unmeasured. |

Source: [E-07 results and limitations](../research/experiments/E-07.md#41-results-table), [E-07 security note](../research/experiments/E-07.md#48-security-note-can-a-modified-client-force-an-outcome), [E-08 replay evidence](../research/experiments/E-08.md#41-results-raw-output-json).

**Consequences:**

- **P2:** Build the deterministic foundation in Java and pair it with Godot command and event presentation. ADR-05 and ADR-09 still select the prototype runtime and local transport.
- **P3:** Implement gameplay rules and authoritative previews in Java. Godot owns presentation, accessibility and animation playback. Replays compare ordered events as well as final state, subject to ADR-07.
- **P5:** Host the authoritative rules in the Java backend. Bind inputs to server-owned expedition setup, seed and version. Measure network and operational costs separately from E-07's loopback measurements.

**Effect on phases:** P2–P5 are written architecture-neutrally, with per-option notes ([PHASE_BREAKDOWN.md](PHASE_BREAKDOWN.md) §6).

## ADR-02 — Godot client language(s)

Depends on ADR-01. Under A or C the client mostly presents. Under B it also runs gameplay logic.

| Option | Notes |
|--------|-------|
| Typed GDScript throughout | Native workflow. Fastest iteration. Broad export support. |
| C# throughout | Stronger tooling. Extra runtime. Export limitations (⚠ verify). No code sharing with Java. |
| GDScript + C# for justified modules | Each C# module needs a written justification |

**Criteria:** E-01/E-03/E-04 experience, E-07 iteration-speed results, team skills (OQ-32). **Decision:** end of P1.

### ADR-02 decision and evidence

**Decided by the Project Owner on 2026-11-23.** [Approval](https://github.com/TronkIshere/Luna-Dust/issues/31#issuecomment-7107489158)

**Decision:** Use typed GDScript throughout the P1/P2 Godot client. A C# module requires a new recorded exception with measured benefit and supported export targets.

[E-01](../research/experiments/E-01.md) exercised scene/component composition in GDScript. [E-03](../research/experiments/E-03.md) implemented a data-driven combat flow, and [E-04](../research/experiments/E-04.md) separated playback from outcomes. [E-07](../research/experiments/E-07.md#41-results-table) measured GDScript logic iteration at 0.116 s in B and matched 500 Java conformance vectors. Those measurements do not compare GDScript against C#.

ADR-01 gives the Godot client presentation, input and event playback. GDScript meets that scope with the native Godot export workflow. C# throughout adds a runtime and no shared implementation with Java. A mixed client adds tooling and boundary costs. P2 uses typed scripts for the session adapter, event queue, input and views. Java owns authoritative previews and outcomes.

## ADR-03 — Client/server contract

Covers commands (player intents), domain events (ordered outcomes for presentation), client-visible state (hidden information stripped), action options and previews (possibly distorted by the Unreliable Interface), and versioning (contract, rules, content).

Under option B the contract also covers **what the client submits for validation** and how the server rejects disagreement.

**Schema options:** JSON + JSON Schema (evaluate first), Protocol Buffers (⚠ Godot support via plugin), or hand-written DTOs with contract tests.
**Criteria:** E-09 (an outdated side fails CI), E-05 (hidden truth never leaks).
### ADR-03 decision and evidence

**Format and projection decided by the Project Owner on 2026-11-23.** Adopt JSON Schema Draft 2020-12 with closed message types and a viewer-specific projection. [Approval](https://github.com/TronkIshere/Luna-Dust/issues/32#issuecomment-7107564762)

[Contract v0](https://github.com/TronkIshere/Luna-Dust/blob/f3f0f9b9dda6f0f184dff069d1b86ac6277d5802/contracts/v0/README.md) covers starting a run, exploration, combat, previews, ordered results, recovery and terminal outcomes. The schema is frozen for P2 with [client and rules approval](https://github.com/TronkIshere/Luna-Dust/pull/190#issuecomment-7107624874). Later revisions follow the documented change-note process.

P2 froze [contract v1 and its change note](https://github.com/TronkIshere/Luna-Dust/blob/f3f0f9b9dda6f0f184dff069d1b86ac6277d5802/contracts/v1/README.md) for P3. Both consumer suites and the packaged integration #52 met the owner's freeze conditions, recorded by #54.

[E-05](../research/experiments/E-05.md) scanned 25,352 projected payloads with zero unintended leaks and detected both seeded leaks. [E-09](../research/experiments/E-09.md) detected both breaking edits and accepted the optional-field edit. JSON Schema provides an inspectable shared source and explicit negative fixtures. Protocol Buffers would require a Godot integration decision and hand-written DTOs alone would leave schema drift less visible. Closed DTOs constrain shape, while the rules side must still verify that projected fields never contain hidden truth.

## ADR-04 — Content data format and Canto pack conventions

**Part 1, format (end of P1, E-02):** Godot Resources vs. JSON vs. both (e.g., gameplay definitions in JSON readable by Java, plus presentation in Resources keyed by the same IDs). The choice depends partly on ADR-01: under A, Java must read gameplay definitions.

**Part 2, Canto packs (before P6 content production, E-16):** pack manifest, namespaced stable IDs, versioning, deprecation, server-side activation, and save migration. Decided on 2026-11-25; see [ADR-04 part 2 decision and evidence](#adr-04-part-2-decision-and-evidence).

### ADR-04 decision and evidence

**Decided by the Project Owner on 2026-11-23.** [Approval](https://github.com/TronkIshere/Luna-Dust/issues/33#issuecomment-7107499560)

**Decision:** Use versioned JSON for authoritative gameplay definitions and Godot Resources for presentation, joined by stable content IDs.

[E-02](../research/experiments/E-02.md#6-decision-impact) found that both formats passed the measured diff/merge checks. Java and Godot read the same JSON identically using a small reader, and strict checks rejected invalid field types. Godot JSON parsing was more lenient. Resource-only data has strong Godot editor integration but would require a second loader or conversion for Java.

Java reads and validates gameplay definitions, including classes, skills, statuses, numerical values and references. Godot loads Resources for sprite, animation, audio and other presentation mappings and receives gameplay views over ADR-03. Resource fields cannot override authoritative values. Keep version and IDs stable and reject duplicate IDs, unresolved references and unsupported versions. This establishes the format boundary. Schema implementation is P2, and pack activation and migration remain ADR-04 part 2.

### ADR-04 part 2 decision and evidence

**Decided by the Project Owner on 2026-11-25** (recorded on the owner's behalf). [Approval](https://github.com/TronkIshere/Luna-Dust/issues/96#issuecomment-7159675214)

**Decision:** Canto content ships as versioned packs. This confirms D-31.

| Concern | Rule |
|---|---|
| IDs | `<pack>:<id>`, for example `core:knight_sword` or `canto1:ashen_blade`. Each pack owns its namespace. Bare IDs written before packs existed map to `core:`. |
| Manifest | `pack`, `version`, `requires` (other packs with minimum versions), `content_hash`, and `deprecated` (ID → replacement ID). |
| Versioning | An integer `version` per pack, increased by one for every content change after release. Saves and expeditions store the version of each pack they use. Migrations run from v to v+1. |
| Deprecation | Released IDs are never deleted or reused. An unused ID is deprecated with a replacement that exists in the pack. Owned items stay in inventories; deprecated items are not generated as new loot or rewards. The content build rejects a pack that drops an earlier ID. |
| Activation | The server holds the active version of each pack. Expeditions pin the versions active at Embark. A client without the required pack version gets "update required", never broken data. |
| Save migration | Per character, idempotent, in one transaction. A character is migrated only when it is not in an active expedition. A migration refuses an ID that is in no pack. |

**Options and evidence:**

| Option | Evidence | Outcome |
|---|---|---|
| `<pack>:<id>`, integer versions, deprecate-never-delete, server activation with per-character migration | [E-16](../research/experiments/E-16.md#4-results): 1,001 saves migrated with 0 bare IDs left, 224 kept the deprecated `core:barber_saw`, a second run changed nothing, and an active expedition resolved v1 data while v2 was active (deliberate failure shown) | Selected |
| `<pack>/<type>/<id>` IDs | Longer IDs; not exercised by E-16 | Not selected |
| Semantic versions | Extra comparison and migration rules; not exercised | Not selected |
| Replace deprecated items during migration | Players would lose the exact item they owned | Not selected |
| Maintenance-window migration of all saves | Downtime and open expeditions to resolve; not exercised | Not selected |

**Consequences:** [#97](https://github.com/TronkIshere/Luna-Dust/issues/97) implements activation, the pack version per save and expedition, and the "update required" path in the service and client. The content build gains a successor-pack check (no deleted IDs, replacements present). E-16 covered one namespace, one version step and gear only (E-16 §5); #97 extends it to the pack types Canto I needs.

## ADR-05 — How the playable prototype runs the rules

Depends on ADR-01.

| Option | Notes |
|--------|-------|
| A local Java process bundled with the prototype | Matches A/C. Packaging and startup costs measured by E-07. |
| Rules in Godot only for the prototype, with Java validation added in P5 | Matches B |
| A shared online dev server for playtests | Needs infrastructure early. Testers need connectivity. |

**Principle:** whatever the choice, the prototype runtime **must not become a permanent architecture constraint** for Canto I.
**Decision:** end of P1 (E-07).

### ADR-05 decision and evidence

**Decided by the Project Owner on 2026-11-23.** [Approval](https://github.com/TronkIshere/Luna-Dust/issues/34#issuecomment-7107509951)

**Decision:** Bundle a Java process for the prototype and use HTTP/JSON request-response over loopback. Keep online transport for P5.

[E-07](../research/experiments/E-07.md#41-results-table) measured +45.09 MB on Windows and +55.54 MB on Linux/WSL2, +0.662 s median startup, and 0.795 ms p95 local action latency, within the agreed limits. [E-11](../research/experiments/E-11.md#measured-result) passed 100 retry, 20 refresh and 100 resume scenarios in the loopback spike.

Godot starts the bundled Java process, waits for an explicit readiness response and connects only to its loopback address. Set a finite startup timeout and present a clear startup error; terminate the owned process on normal shutdown. The session adapter keeps request types and ordered outcomes independent of the transport endpoint. P5 hosts the same rules core in the online backend and replaces the endpoint and lifecycle, adding TLS, production authentication and durable operations under their own ADRs. A Godot-only rules implementation conflicts with ADR-01. A shared dev server introduces early infrastructure and connectivity dependencies. Local results do not establish online latency.

## ADR-06 — Persistence strategy

**Direction (proposal):** PostgreSQL as the source of truth. An append-only expedition command log with snapshots. A double-entry ledger. No hard deletes. Redis optional for caches and rate limits.
**To decide:** data access approach (JPA/Hibernate, jOOQ, plain JDBC; ledger and settlement code may favour explicit SQL), migration tooling, event-log granularity, snapshot policy.
**Decision:** when the **P5 platform track begins** (which may be during P2). **Evidence:** E-10.

### ADR-06 decision and evidence

**Decided by the Project Owner on 2026-11-25** (recorded on the owner's behalf). [Approval](https://github.com/TronkIshere/Luna-Dust/issues/80#issuecomment-7156659002)

**Decision:**
- PostgreSQL is the source of truth. Redis, if added, holds only caches, rate limits and locks.
- Data access is explicit SQL through Spring `JdbcClient` on every path, with no ORM. Queries for ledger, settlement and commands stay visible and reviewable.
- Migrations use Flyway open-source edition: one run before the service takes traffic, validate on migrate, no out-of-order migrations, no mixed transactional and non-transactional groups.
- Expeditions keep an append-only command log ordered by a per-expedition log position. Each accepted command is one row unique on `(expedition_id, seq)`, holding the command and its stored response. Rejected commands are logged in replay order with their reason and no `seq`, so they never advance or collide with it (ADR-07 part 1).
- A state snapshot is written at suspend and at settlement. Resume loads the latest snapshot and replays the later log rows.
- The ledger has one row per leg in integer minor units (`bigint`), grouped by a transaction ID. Corrections are reversal entries only. Legs sum to zero and balances stay non-negative, checked inside the transaction and by an invariant query in every test run.
- Characters, items, Chronicles, ledger rows and audit rows are never hard-deleted: `DELETE` is revoked on those tables and state changes use status columns.

**Options and evidence:**

| Option | Evidence | Outcome |
|---|---|---|
| `JdbcClient` + Flyway | [R-4](../research/R-4_JAVA_BACKEND.md#5-recommendations-input-not-decisions) REC-2: explicit SQL for ledger, settlement and command paths. [E-10](../research/experiments/E-10.md#measured-result) used plain JDBC on PostgreSQL. | Selected |
| jOOQ + Flyway | Type-safe SQL, but code generation against a live schema adds a build step. Not measured. | Not selected |
| `JdbcClient` + JPA for plain CRUD | Two data-access styles. JPA needs Open-in-View and `ddl-auto` disabled (R-4 §4.1). | Not selected |
| Log with periodic snapshots, or log only | Periodic snapshots add a tuning parameter; log-only resume slows as expeditions grow. | Not selected |

**Consequences:** [#83](https://github.com/TronkIshere/Luna-Dust/issues/83) writes the baseline schema and Flyway migrations and runs integration tests on Testcontainers PostgreSQL with a pinned image (R-4 REC-7). [#85](https://github.com/TronkIshere/Luna-Dust/issues/85) builds the command log and idempotency store, and [#86](https://github.com/TronkIshere/Luna-Dust/issues/86) the ledger. Game-specific tables are designed in their implementation issues.

## ADR-07 — Determinism and effectively-once outcomes

- **Determinism (P1, E-08):** decided. Use the per-action integer replay rules below. Run golden replay checks through local validation before enabling hosted CI.
- **Effectively-once outcomes (P5 platform-track start, E-10):** networks and processes can fail and retry. "Exactly-once execution" is **not** assumed. Instead:
  - database transactions give atomic commit;
  - idempotency keys and sequence numbers give **deduplication** of retried requests;
  - stored results let duplicates return the original response;
  - settlement is keyed by expedition ID, so a crashed settlement **resumes or re-runs without duplicate effects**.

  The guarantee boundaries (what the database guarantees vs. what application logic guarantees) are documented explicitly.

### ADR-07 part 1 decision and evidence

**Status:** Decided by the Project Owner on 2026-11-23. [Approval record](https://github.com/TronkIshere/Luna-Dust/issues/35#issuecomment-7107161704)

**Replay rules**

1. Each expedition pins the rules version, content version and seed. The accepted-action sequence starts at zero. Increment it once before executing each accepted command. Record rejected commands and their reasons in replay order without advancing the accepted-action sequence.
2. Derive one PRNG stream per accepted command. Treat `x` as an unsigned 32-bit value and `>>` as a logical right shift. With `M = 0xFFFFFFFF`, initialize `x = (seed XOR (seq * 0x9E3779B1)) AND M`, then apply `x ^= x >> 16`, `x = (x * 0x045D9F3B) AND M`, and `x ^= x >> 16`. Substitute `0x6D2B79F5` if zero. Advance with `x ^= (x << 13) AND M`, `x ^= x >> 17`, and `x ^= (x << 5) AND M`. Interpret output as unsigned. The tested mapping uses `next() % n` for positive bounds and `next() % 100 + 1` for d100. It has a small modulo bias and is unsuitable for cryptographic uses.
3. Use integer gameplay arithmetic. Division truncates toward zero. A rule that needs a different rounding direction must specify it in the rule and include signed boundary cases. For example, the measured protection formula applies ceiling division to a nonnegative numerator with `(value + 99) / 100`. Only PRNG operations wrap modulo 2³². Check overflow in gameplay formulas and reject content or inputs that exceed their defined bounds.
4. Golden fixtures compare the initial state and versions, ordered command inputs including rejects, ordered events, and final state. Compare canonical records or separately hash each using a pinned serialization before building a golden corpus. Include negative controls for altered seeds and dropped or reordered commands. The prototype's FNV-1a final-state hash remains a fixture reference. Production replay format and hash IDs should be versioned before fixtures are frozen.

**Evidence and alternatives:** E-08 reproduced `6d22c951` in 5,000 replays across five environment/runtime combinations, including Java and GDScript, with zero mismatches. A changed seed was detected. Final-state hashing alone detected only 20 of 60 single-command omissions, so final state is insufficient as a replay assertion. Platform-specific RNG, floating-point math and a single shared RNG stream would require independent conformance evidence. Comparing ordered records extends the measured approach and needs a new negative-control test. [E-08 results](../research/experiments/E-08.md#41-results-raw-output-json) · [Negative controls](../research/experiments/E-08.md#42-negative-controls-output) · [Prototype specification](https://github.com/TronkIshere/Luna-Dust/blob/0083842/prototypes/e07/shared/SPEC.md)

**Consequences:** Rule implementations document draw order and rounding for each action. P2 builds reproducible replay fixtures. The P5 settlement decision is recorded below.

### ADR-07 part 2 decision and evidence

**Decided by the Project Owner on 2026-11-25** (recorded on the owner's behalf). [Approval](https://github.com/TronkIshere/Luna-Dust/issues/80#issuecomment-7156659002)

**Exactly-once execution is not assumed.** Networks and processes fail, and a client may retry after an ambiguous result. Luna Dust makes each outcome **effectively-once** instead:

1. **One transaction per outcome.** The dedup record, the effect, the ledger legs and the stored response commit together or not at all. Side effects outside the database go through an outbox and run after commit.
2. **Client-supplied keys.** An expedition command is keyed by its `seq`; every other mutation carries an `Idempotency-Key` scoped by account and operation. The server never generates a key per request.
3. **Deduplication.** A unique constraint arbitrates concurrent duplicates. A repeated key or `seq` returns the stored response; a `seq` gap returns `409` with `last_seq`.
4. **Ordered commands.** A row lock on the expedition serialises writers; the service checks `seq = last_seq + 1` before applying the rules.
5. **Resumable settlement.** Settlement is keyed by expedition ID. A crashed settlement resumes or re-runs and finds its prior effects through that key, so effects are never duplicated.

**Guarantee boundaries:** the database guarantees atomic commit, durability with `fsync` on, and uniqueness. The application guarantees one transaction per outcome, key scope and stored responses. The client reuses the same key or `seq` for every retry of one intent. Full table: [R-4 §2](../research/R-4_JAVA_BACKEND.md#2-guarantee-boundary-table-database-vs-application-vs-client).

**Evidence:** [E-10](../research/experiments/E-10.md#measured-result) passed 1,000/1,000 runs with zero duplicate effects and zero partial writes: 250 sequential and 250 concurrent duplicates, 250 crashes after commit and 250 crashes mid-transaction. E-10 covers one database and a synthetic effect; remote effects, failover and pool exhaustion are not measured.

**Consequences:** [#85](https://github.com/TronkIshere/Luna-Dust/issues/85) implements the dedup store and its crash tests with `fsync` on. [#91](https://github.com/TronkIshere/Luna-Dust/issues/91) applies the settlement key. [#94](https://github.com/TronkIshere/Luna-Dust/issues/94) tests duplicates, crashes and disconnects online.

## ADR-08 — Java framework and backend structure

| Option | Notes |
|--------|-------|
| Spring Boot | Mature ecosystem (security, data, testing). Abundant references. |
| Quarkus / Micronaut | Faster startup, lower memory. Smaller ecosystem. |
| A lightweight HTTP library (e.g., Javalin) | Minimal. More glue to write. |

**Structure (proposal):** a modular monolith. Any rules module stays framework-free so it can run inside the server and, if ADR-01 = A, as a local process. Build tool and Java LTS version chosen with the framework (⚠ verify current LTS).
**Tentative P1 recommendation:** Spring Boot as the online shell for a modular monolith, keeping the rules module framework-free. This is a framework candidate for P5 evaluation. [Baseline rationale](ARCHITECTURE_BASELINE.md#tentative-adr-08-recommendation)

### ADR-08 decision and evidence

**Decided by the Project Owner on 2026-11-25** (recorded on the owner's behalf). [Approval](https://github.com/TronkIshere/Luna-Dust/issues/79#issuecomment-7156294561)

**Decision:** Use Spring Boot as the online shell of a single-deployable modular monolith. Build with Maven as a multi-module project and target Java 25 LTS. The rules module stays framework-free: the Spring application depends on it, and the prototype's local process keeps running it without Spring.

**Module boundaries** (package-by-feature, one root package; cross-module calls go through each module's public API, enforced with Spring Modulith or package-private classes):

| Module | Owns | Decided under |
|---|---|---|
| `identity` | Accounts, credentials, sessions and tokens | ADR-11 |
| `persistence` | Data source, transactions, migrations and idempotency records shared by the other modules | ADR-06, ADR-07 part 2 |
| `expeditions` | Embark, command log, suspend/resume and settlement; calls the framework-free rules module | ADR-01, ADR-07 |
| `economy` | Double-entry Luna Dust ledger, items, burns and loot outcomes | ADR-06, ADR-07 part 2 |
| `content` | Content and Canto pack loading, versions and activation | ADR-04 |
| `worldstate` | World state and World Director modifiers pinned at Embark | ADR-12 |
| `audit` | Append-only audit log of authoritative outcomes | ADR-06 |
| `rules` (framework-free) | Deterministic gameplay resolution and previews; no Spring dependency | ADR-01, ADR-07 part 1 |

**Options and evidence:**

| Option | Evidence | Outcome |
|---|---|---|
| Spring Boot | [R-4 §3](../research/R-4_JAVA_BACKEND.md#3-framework-comparison-input-to-the-adr-08-tentative-recommendation): the only option with verified references for security, data access, migrations and real-database tests, plus a ledger/idempotency precedent (Apache Fineract). P1 tentative recommendation ([#37](https://github.com/TronkIshere/Luna-Dust/issues/37)). | Selected |
| Quarkus / Micronaut | Not studied in R-4. No measured footprint or startup data. | Not selected |
| Javalin or the JDK HTTP server | Not studied in R-4. The prototype runtime uses `jdk.httpserver`, but authentication, error contract and data-access wiring would be written by hand. | Not selected |

[E-10](../research/experiments/E-10.md#measured-result) passed 1,000/1,000 duplicate and crash runs on real PostgreSQL with a Maven build and no framework, so the effectively-once baseline does not depend on Spring. [E-11](../research/experiments/E-11.md#measured-result) passed retry, refresh and resume over HTTP/JSON. Neither experiment benchmarks Spring Boot against the alternatives.

**Known gap:** R-4 REC-1 asked for verified references or a spike for Quarkus, Micronaut and Javalin before this decision. They remain unstudied rather than rejected. Revisit if measured startup time or memory of the online service becomes a problem.

**Consequences:**
- [#82](https://github.com/TronkIshere/Luna-Dust/issues/82) creates the Maven multi-module skeleton, pins the Spring Boot and dependency versions that support Java 25, and moves `server/rules` into a Maven module without adding a Spring dependency.
- JPA "Open EntityManager in View" and schema auto-creation stay off outside tests. The data-access style stays with ADR-06 ([#80](https://github.com/TronkIshere/Luna-Dust/issues/80)).
- Integration tests use Testcontainers with a pinned PostgreSQL image (R-4 REC-7).
- Spring Security provides the request filter chain. Token issuance and refresh rotation stay with ADR-11 ([#81](https://github.com/TronkIshere/Luna-Dust/issues/81)).
- The local prototype keeps its current `javac` build and loopback runtime until #82 migrates it.

## ADR-09 — Client-server transport

**Local transport:** HTTP/JSON request-response over loopback (decided with ADR-05). Online transport: HTTP/JSON over TLS, push deferred (decided below).
**Criteria:** E-07 latency, E-11 robustness (retries, token refresh, resume).

### ADR-09 online decision and evidence

**Decided by the Project Owner on 2026-11-25** (recorded on the owner's behalf). [Approval](https://github.com/TronkIshere/Luna-Dust/issues/79#issuecomment-7156294561)

**Decision:** Confirm HTTP/JSON request-response for online commands, over TLS. Online play uses the same request types and ordered outcomes as the loopback transport; only the endpoint, lifecycle and security change. Expedition commands deduplicate by `seq`, other mutations carry an `Idempotency-Key`, and errors use problem+json with a stable `code` and a Boolean `retryable`. Server push (WebSocket or SSE) stays deferred until live events need it.

**Evidence:** [E-11](../research/experiments/E-11.md#measured-result) passed 100/100 retries after a lost response with one effect per session, 20/20 transparent access-token refreshes, 100/100 resumed state hashes after a forced disconnect, and 20/20 error bodies matching the schema. [E-07](../research/experiments/E-07.md#41-results-table) measured 0.795 ms p95 action latency on loopback. Turn-based play needs no real-time channel ([TECHNICAL_ARCHITECTURE §6](../TECHNICAL_ARCHITECTURE.md#6-api-and-communication-a)).

**Options:** keep HTTP/JSON (selected); add WebSocket now (infrastructure before any live event needs it); add SSE now (no evidence, not needed for Canto I).

**Limits and consequences:** E-11 ran on loopback with an in-memory backend. Online latency, TLS, server restart and concurrent refresh are not measured; [#82](https://github.com/TronkIshere/Luna-Dust/issues/82) and the IP-3 online loop measure them. Production authentication and reconnection limits stay with ADR-11 ([#81](https://github.com/TronkIshere/Luna-Dust/issues/81)).

## ADR-10 — Solana simulation architecture

**Context.** Educational simulation only. No real money, mainnet, token launch, or real NFT trading. The game domain must not depend on the chain.

**Proposal for evaluation:**
- A `BlockchainPort` interface in the Java backend. The game domain writes intent records to an outbox and never calls the chain directly.
- Adapters: a mock (in-memory lifecycle with injected failures), a local-validator adapter, and devnet only with explicit approval.
- Reconciliation between game records and simulated chain state.
- Wallet ownership via message signing (no funds).

**Two stages:**
1. **P1 spikes** (E-12 mock lifecycle, E-13 message signing, E-14 local-validator token operations) inform the boundary and the Java client choice (solanaj vs. Sava vs. raw JSON-RPC). They are isolated from the game economy.
2. **P9 complete simulated module** integrates the port, adapters, outbox, and reconciliation with settlement, behind a feature flag (off by default).

**Decision:** initial shape at the end of P1. Final at P9 start.

### ADR-10 decision and evidence

**Decided by the Project Owner on 2026-11-23.** [Approval](https://github.com/TronkIshere/Luna-Dust/issues/36#issuecomment-7107520497)

**Decision:** Use a Java BlockchainPort behind a transactional outbox with a deterministic mock and an optional local-validator adapter. Gameplay remains fully playable with the adapter disabled.

[R-5](../research/R-5_SOLANA.md) establishes the ownership, signing and RPC split. [E-12](../research/experiments/E-12.md) reported 1,200 injected cases, nine observed mock states and zero duplicate effects. [E-13](../research/experiments/E-13.md) accepted 20 fresh signatures and rejected five negative cases without broadcasting a transaction. [E-14](../research/experiments/E-14.md) completed four operations each with CLI and solanaj, and records the local validator differences and Java runtime limits.

The Java domain writes intent to the outbox with the game transaction. The adapter records idempotency key, attempt identity and observed commitment separately. Reconciliation handles missing or ambiguous status before a replacement attempt. The Java database remains the authority for gameplay, and the adapter never decides gameplay outcomes. Wallet linking uses one-time signed challenges, independently of transaction submission. A mock-only approach covers failure injection but cannot validate RPC behavior. Direct chain calls or a mandatory validator would couple ordinary gameplay to chain availability. Use the mock by default for P9 tests, the CLI for diagnostics and the validator to check fidelity. The final SDK, provider and P9 architecture remain open. No real funds or public deployments are authorized.

### ADR-10 final decision and evidence (P9)

**Decided by the Project Owner on 2026-11-25** (recorded on the owner's behalf). [Approval](https://github.com/TronkIshere/Luna-Dust/issues/135#issuecomment-7167381477)

**Context.** The owner set the economy direction: a player-driven gear economy in the Solana ecosystem, fun first and earning optional, with an in-game marketplace first and a Solana item bridge later. Real value stays behind G3/G4. P9 builds and tests the bridge on devnet.

**Decision:**

| Concern | Rule |
|---|---|
| Authority | PostgreSQL decides gameplay. Settlement commits first and writes an outbox intent (P5 #91); the adapter submits asynchronously and never decides outcomes. Chain ownership governs only items that are on chain. |
| Independence | A feature flag, off by default. With it off, or with devnet or RPC down, the game runs fully. Tested by the regression suite with the adapter disabled (#142). |
| Networks | Mock adapter for automated tests; local validator for fidelity; devnet approved as the on-chain verification network, opt-in and never a required validation step. |
| Java client | solanaj (E-14: 4/4 operations on the local validator). |
| LD token | One SPL mint on devnet: `LunaDust (Devnet Test)`, symbol `tLD`, decimals 0 (game LD is whole units), mint authority from a server secret, no freeze authority, metadata "test only, no value". Awards mint to the linked wallet, keyed by the game event. |
| NFT standard | Metaplex Core, conditional on a Java spike: create a collection, mint an asset with Permanent Freeze Delegate, and show a transfer of a frozen asset is rejected, on the local validator and devnet. If Java cannot, the choice returns to the owner (Node sidecar or Token Metadata). |
| Weapon bridge | Withdraw locks the item in game and mints an NFT with its stats and history; deposit locks or burns the NFT and restores the item to the holder's account. Items on chain cannot enter expeditions, so C-3 burns apply only in game. |
| NFT groups | Weapons and gear via the bridge (transferable); achievements non-transferable, enforced by the standard; characters and territory deferred (OQ-08, OQ-09). |
| Marketplace simulation | Devnet listing, purchase with tLD, a fee with a burned share, royalty, transfer, and a simulated tLD to devnet SOL conversion. No value, never promoted. |
| Wallets | One wallet per account; an expiring one-time ed25519 challenge signed on a small web page (E-13); unlink and relink audited; a wallet cannot link to two accounts; no player keys on the server. |
| Transactions | Created, Submitted, Confirmed, Finalized, or Failed, Expired, Unknown then Reconciliation. Resubmit only after a definite failure or blockhash expiry. A server fee payer funded from the devnet faucet. |
| Storage | Metadata and images on free storage (Irys devnet or a project static host); no paid permanent storage. |

**Options and evidence:**

| Option | Evidence | Outcome |
|---|---|---|
| solanaj | [E-14](../research/experiments/E-14.md): create mint, mint, transfer and burn all finalized on the local validator | Selected |
| Sava | Java 25 native and newer, but unmeasured in E-14 and its source build needs extra plugin resolution | Not selected |
| Raw JSON-RPC | No SDK, but Luna Dust would own serialization, signing and error classification | Not selected |
| Metaplex Core | Plugin-based non-transferability (Permanent Freeze Delegate) and one account per asset; no Java SDK. [E-17](../research/experiments/E-17.md) (2026-11-26): created, transferred and blocked a frozen transfer from Java on the local validator and devnet | Selected; condition met |
| Token Metadata | Widely supported; the fallback if the Core spike fails | Fallback |
| Mock or local validator only | [E-12](../research/experiments/E-12.md) and E-14 cover failure injection and fidelity but not public RPC behaviour | Kept for tests; devnet added |

**Consequences:** #136 builds the port and outbox; #137 the mock with E-12's lifecycle; #138 a local-validator and devnet adapter; #139 wallet linking with the web signing page; #140 reconciliation of game records and chain state; #141 the IP-6 integration of settlement, outbox, chain and reconciliation under injected failures, with a devnet tLD mint; #283 (split from #141) the weapon bridge and the devnet marketplace simulation, after the item-ownership model is decided; #142 adds devnet-down and adapter-disabled regressions; #143 records the gap to a real integration (value, conversion, legal, storefront, anti-bot). The in-game marketplace, affixes and rarity, boss drop tables and crafting are new gameplay systems for later, after gameplay and the Solana module are stable.

## ADR-11 — Authentication approach

Options: own accounts (strong password hashing) vs. an external identity provider (OIDC). Token strategy: short-lived access + rotating refresh with reuse detection. Wallet linking (later) via signed messages (E-13).
**Decision:** when the **P5 platform track begins**.

### ADR-11 decision and evidence

**Decided by the Project Owner on 2026-11-25** (recorded on the owner's behalf). [Approval](https://github.com/TronkIshere/Luna-Dust/issues/81#issuecomment-7156659523)

**Decision:** Luna Dust runs its own accounts; no external identity provider.
- Passwords are hashed with Argon2id. Plain passwords are never stored or logged.
- Access tokens are short-lived JWTs validated by the Spring Security resource server: signature, `exp`, `nbf` and `iss`. Every request is authenticated by default, and unknown paths are denied.
- Refresh tokens are opaque random values stored hashed as PostgreSQL rows, grouped by family. Each use rotates the token. Reuse of a rotated token revokes the whole family.
- Login is rate-limited per account and per IP, with a temporary lockout after repeated failures.
- Wallet linking (P9) attaches a wallet to an existing account through an expiring, single-use signed message (E-13). It never replaces the account.

**Threats and mitigations:**

| Threat | Mitigation |
|---|---|
| Access-token theft | Short lifetime, signature and `iss` checks, TLS only (ADR-09), tokens kept out of logs and exports |
| Refresh-token theft or reuse | Opaque, hashed at rest, rotated on each use; reuse of a rotated token revokes the family and forces a new login |
| Brute-force and credential stuffing | Rate limits per account and IP, temporary lockout, Argon2id cost |
| Lockout abuse (locking a victim out) | Lockout is temporary and counted per account and source IP, so one attacker cannot lock an account from every address |
| Signing-key exposure | The JWT signing key comes from the environment, never the repository; tokens carry a key ID so the key can be rotated |
| Password database leak | Argon2id with per-password salt; no reversible storage |
| Inconsistent error paths | One problem+json schema with stable codes, also on 401 and 403 (R-4 REC-6) |

**Options and evidence:**

| Option | Evidence | Outcome |
|---|---|---|
| Own accounts + JWT access + opaque rotating refresh | [R-4](../research/R-4_JAVA_BACKEND.md#5-recommendations-input-not-decisions) REC-5: the resource server validates JWTs but does not provide refresh rotation, so rotation is our code. [E-11](../research/experiments/E-11.md#measured-result) passed 20/20 transparent refreshes and the full 401 → refresh → retry trace. | Selected |
| Self-hosted OIDC server (for example Keycloak) | Rotation and MFA built in, but one more service to operate. Not studied. | Not selected |
| Managed identity provider | Least code, but cost, vendor lock-in and an unclear fit with wallet linking. Not studied. | Not selected |

**Consequences:** [#84](https://github.com/TronkIshere/Luna-Dust/issues/84) implements accounts, token issuance, refresh rotation and rate limits, with tests for reuse detection and lockout. The client refreshes once on 401 and retries with the same idempotency key (E-11). E-11 used synthetic token invalidation in memory; clock-based expiry and concurrent refresh are tested in #84 and #94.

## ADR-12 — World Director modifier hook shape

**Context.** D-33 (proposal) defines World Director events as data built from a modifier vocabulary pinned at Embark. To avoid retrofitting, the rules need **lightweight hook points** early. The full World Director (activation, world state, scheduling, operations) stays in its later phases.
**Proposal:** a small set of modifier hook points (e.g., light decay, enemy weighting, stress source scaling, reward scaling) applied at Embark and readable by the authoritative rules, whatever ADR-01 decides.
**Decided 2026-11-24** under the [Project Owner's conditional approval](https://github.com/TronkIshere/Luna-Dust/issues/54#issuecomment-7113038037). [E-15](../research/experiments/E-15.md) met the condition with 1,000 unchanged mid-run activation controls and 1,000 matching replays.

**Decision.** The first production vocabulary is a single authoritative integer hook, `light_decay_per_move`. It is a positive number from 1 to 100. Only accepted moves consume light, and the result is floored at zero. At Embark, Java pins the chosen modifier's ID, revision and concrete value. The replay records this snapshot. A later source update affects new expeditions.

**Format and versions.** A definition has `format: "world-modifier-v1"`, `id`, positive integer `revision` and `light_decay_per_move`. Changing the value needs a new revision for that ID. New vocabulary or a changed shape requires a new format version and an explicit change note. Reject unsupported formats, unknown fields and invalid values before Embark.

**Alternatives and consequences.** An always-current lookup breaks replay isolation. Shipping both light decay and enemy weights now would expand encounter behavior beyond the first slice. E-15 measured both in its research harness. Only light decay is selected for P2. Gameplay uses the Java value and Godot displays the projected result. Event scheduling, world state and activation remain later work. #53 verifies the hook in the packaged slice.

## ADR-13 — P14 asset program

**Decided under delegation** 2026-12-03 (P14 run, owner instruction to execute P14 end to end; [#435](https://github.com/TronkIshere/Luna-Dust/issues/435)). Recorded as D-62. The owner may reopen any row.

**Context.** P9/P12 created a new Core asset per withdrawal, parked deposits at an immovable memo-program address, and needed seller and buyer to co-sign a sale. P14 needs one canonical asset per item, seller-offline sales and one-prompt returns.

**Decision.** One Anchor program `luna_assets` (`server/chain-programs/`) with registry, custody, market, orders and character modules, CPI to Metaplex Core and Token-2022. Canonical asset is the PDA `["asset", sha256("luna:item:" + instance_id)]`; custody is one program PDA; listings and funded orders are program escrow closed by exactly one of buy/cancel/expire or settle/cancel/expire. Java stays authoritative for play and applies only finalized, matching receipts. Character playable rights are account-bound; records are frozen while alive and become transferable memorials only after death. Full rules, ledger, pending states, migration and rollback: [P14 program design](phases/P14_PROGRAM_DESIGN.md).

**Alternatives.** Keep the co-signed server listing (rejected: seller must be online). Keypair assets with a registry mapping (rejected: duplicates stay possible on retries). Separate programs per module (deferred: no authority isolation need yet).

## ADR-14 — P15 browser architecture

**Decided under delegation** 2026-12-04 (P15 run, owner instruction to execute P15 issue by issue; [#437](https://github.com/TronkIshere/Luna-Dust/issues/437)). Recorded as D-65 (architecture), D-66 (offline rules) and D-67 (reuse order and libraries). The owner may reopen any row.

**Context.** P15 ports the Godot 4.7.2 client ([inventory](phases/P15_SOURCE_INVENTORY.md): 34 routes, 25 controllers, 9 shaders, Light2D with normal maps, 183 MB of assets) to the browser. Java stays authoritative. Local play currently launches `runtime/bin/java -jar rules.jar` beside the game, which a browser cannot do. Evidence: [E-18](../research/experiments/E-18.md).

**Engine export versus code migration.**

| | Godot Web export (engine export) | Phaser/TypeScript (code migration) |
|---|---|---|
| What ships | The Godot engine as WebAssembly, plus the 133 MB `.pck`, drawn into one canvas | A Vite build of hand-ported presentation code; Java rules and wire/content data reused |
| Local play | `LocalRuntime` needs `OS.create_process`, which the web platform lacks. It would still need the TeaVM Worker below, reached through `JavaScriptBridge`. | The TeaVM Worker sits behind the same session interface |
| UI and accessibility | Godot Controls inside the canvas; screen readers see no DOM | DOM/CSS menus, dialogue and forms; native focus, text scaling and screen readers |
| Wallet Standard | Only through a `JavaScriptBridge` shim | `@solana/kit` directly |
| Load | Engine WASM plus a full `.pck` before the first frame, unless the project is split by hand | 790 KB before the first controllable scene in the spike; per-zone loading |
| Rendering parity | Highest: same shaders and lights | Shaders and Light2D are ported to Phaser 4 lighting and filters; PLAY (#445) carries the parity work |
| Hosting | Threads need COOP/COEP headers, or the slower single-thread export | Plain static hosting |

Decision: **code migration** to Phaser/TypeScript, porting GDScript by behaviour and never by bulk transpilation (P15 plan §2). No Godot Web export is built. The packaged Godot desktop build stays the parity reference until the P16 gate. The export was not measured because no web template is installed; the comparison above comes from the source.

**Shared authority.** Java decides every outcome. Online play uses the Spring service. Local and offline play run the same `server/rules` and `server/runtime` source, compiled by TeaVM 0.17.0 and run in one dedicated module Worker. This is not a second rules implementation: E-18 replays all six #434 traces to the JVM state hashes. The browser code only renders views and sends commands. The TypeScript client validates every response with Ajv against `contracts/wire/schema.json`, and it never computes outcomes or previews.

**Versions** (pinned exactly in `web-game/package-lock.json`; Node ≥ 22.12, tested on 26.13.1; JDK 25 builds the rules with `--release 21`):

| Package | Version | Reason |
|---|---|---|
| `vite` | 8.4.1 | Build, dev server, hashed assets, Worker bundling |
| `typescript` | 6.0.3 | 7.0.2 is newer, but `typescript-eslint` 8.74.0 supports only `<6.1`. Revisit when it supports 7. |
| `phaser` | 4.2.1 | The plan proposed Phaser 3, but 3.90.0 is the last 3.x release and Phaser 4 adds the lighting with normal maps that Light2D parity needs. E-18 proved atlases, animations and pivots on 4.2.1. |
| `ajv` | 8.20.0 | JSON Schema 2020-12 checks of every wire response (the schema uses the 2020-12 dialect) |
| `idb` | 8.0.4 | IndexedDB promises for the save and seed cursors (LOCAL) |
| `@solana/kit`, `@solana/kit-plugin-wallet`, `@wallet-standard/app` | 8.6.0, 0.23.0, 1.1.1 | Wallet Standard over P14's API. WALLET (#453) confirms that the plugin's interface fits before relying on it. |
| `eslint`, `typescript-eslint`, `prettier` | 10.16.0, 8.74.0, 3.10.2 | Lint and format |
| `vitest`, `@playwright/test` | 5.1.2, 1.65.2 | Unit tests and browser runs |
| TeaVM (`teavm-maven-plugin`, `-classlib`, `-jso`) | 0.17.0 | Java to an ES module; SHA-256 shim and I/O adapters as in E-18 §3 |

**API security and topology.** The browser talks only to its own origin. `/api` is reverse-proxied to the Spring service, so there is no CORS. Access and refresh tokens are held in memory only, as in `remote_session.gd`, and never in `localStorage` or IndexedDB. A page reload therefore asks the player to sign in again, which is the same as restarting the desktop client. Persistent sign-in would need an `HttpOnly` refresh cookie in Java and is not part of P15. The CSP allows `'self'` scripts and workers only, and in `connect-src` only `'self'` and the approved Solana RPC. The client keeps the existing headers: `Idempotency-Key`, `X-Content-Packs`, one request in flight and the `{seq, command}` resync. No secret or treasury key reaches the browser; wallet signing stays in the user's wallet (P14 rules).

**Deployment.** `vite build` produces static files on an HTTPS static host or CDN: Render Static Site, or the service's own static handler. Hashed assets are served `immutable`. `index.html` and the pack pointer are revalidated on each load. A service worker pins the current packs and `rules.js` for offline play and checks the content hash handshake before using a cached pack. DEPLOY (#454) owns the host and the headers.

**Browser support.** Desktop: current and previous major versions of Chrome, Edge and Firefox, plus Safari 17 or later. Required features: WebGL 2, module Workers, IndexedDB, Web Locks, ES2022. A browser that lacks one gets a clear unsupported notice, not a broken game. Mobile and touch stay outside the baseline, as in the inventory §6. E-18 ran Chrome 158 only; GATE (#455) runs the list.

**Rollback.** Each deploy is kept, and rollback repoints the host to the previous build. Packs are content-addressed, so an old build still finds its packs. The save keeps `settlements-v1.json` byte-for-byte, so desktop and browser saves stay interchangeable in both directions. If the TeaVM path fails a parity check later, LOCAL stops and asks for a scope decision instead of dropping local play (D-66). The Godot desktop package stays buildable from `game/` until the P16 gate signs off the browser client.

**Consequences.** `server/rules` and `server/runtime` must keep compiling at `--release 21` and keep their I/O inside the adapted calls (E-18 §3). LOCAL makes the TeaVM build and the six-trace replay a CI check, so a rules change that breaks the browser build fails in review. Phaser 4 instead of 3 changes the P15 plan's library line; the issues that name Phaser follow this record.
