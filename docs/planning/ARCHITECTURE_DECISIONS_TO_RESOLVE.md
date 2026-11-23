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

## ADR-03 — Client/server contract

Covers commands (player intents), domain events (ordered outcomes for presentation), client-visible state (hidden information stripped), action options and previews (possibly distorted by the Unreliable Interface), and versioning (contract, rules, content).

Under option B the contract also covers **what the client submits for validation** and how the server rejects disagreement.

**Schema options:** JSON + JSON Schema (evaluate first), Protocol Buffers (⚠ Godot support via plugin), or hand-written DTOs with contract tests.
**Criteria:** E-09 (an outdated side fails CI), E-05 (hidden truth never leaks).
**Decision:** v0 at the end of P1. Frozen for P2. Changed by change note afterwards.

## ADR-04 — Content data format and Canto pack conventions

**Part 1, format (end of P1, E-02):** Godot Resources vs. JSON vs. both (e.g., gameplay definitions in JSON readable by Java, plus presentation in Resources keyed by the same IDs). The choice depends partly on ADR-01: under A, Java must read gameplay definitions.

**Part 2, Canto packs (before P6 content production, E-16):** pack manifest, namespaced stable IDs, versioning, deprecation, server-side activation, and save migration. This builds on D-31 (proposal), which stays **provisional** until E-16.

## ADR-05 — How the playable prototype runs the rules

Depends on ADR-01.

| Option | Notes |
|--------|-------|
| A local Java process bundled with the prototype | Matches A/C. Packaging and startup costs measured by E-07. |
| Rules in Godot only for the prototype, with Java validation added in P5 | Matches B |
| A shared online dev server for playtests | Needs infrastructure early. Testers need connectivity. |

**Principle:** whatever the choice, the prototype runtime **must not become a permanent architecture constraint** for Canto I.
**Decision:** end of P1 (E-07).

## ADR-06 — Persistence strategy

**Direction (proposal):** PostgreSQL as the source of truth. An append-only expedition command log with snapshots. A double-entry ledger. No hard deletes. Redis optional for caches and rate limits.
**To decide:** data access approach (JPA/Hibernate, jOOQ, plain JDBC; ledger and settlement code may favour explicit SQL), migration tooling, event-log granularity, snapshot policy.
**Decision:** when the **P5 platform track begins** (which may be during P2). **Evidence:** E-10.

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

**Consequences:** Rule implementations document draw order and rounding for each action. P2 builds reproducible replay fixtures. The P5 settlement and effectively-once decision remains separate.

## ADR-08 — Java framework and backend structure

| Option | Notes |
|--------|-------|
| Spring Boot | Mature ecosystem (security, data, testing). Abundant references. |
| Quarkus / Micronaut | Faster startup, lower memory. Smaller ecosystem. |
| A lightweight HTTP library (e.g., Javalin) | Minimal. More glue to write. |

**Structure (proposal):** a modular monolith. Any rules module stays framework-free so it can run inside the server and, if ADR-01 = A, as a local process. Build tool and Java LTS version chosen with the framework (⚠ verify current LTS).
**Decision:** tentative at the end of P1. Final when the **P5 platform track begins**.

## ADR-09 — Client-server transport

**Proposal:** HTTP/JSON request/response for commands (local and online). WebSocket push only when live events need it (post-launch).
**Criteria:** E-07 latency, E-11 robustness (retries, token refresh, resume).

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

## ADR-11 — Authentication approach

Options: own accounts (strong password hashing) vs. an external identity provider (OIDC). Token strategy: short-lived access + rotating refresh with reuse detection. Wallet linking (later) via signed messages (E-13).
**Decision:** when the **P5 platform track begins**.

## ADR-12 — World Director modifier hook shape

**Context.** D-33 (proposal) defines World Director events as data built from a modifier vocabulary pinned at Embark. To avoid retrofitting, the rules need **lightweight hook points** early. The full World Director (activation, world state, scheduling, operations) stays in its later phases.
**Proposal:** a small set of modifier hook points (e.g., light decay, enemy weighting, stress source scaling, reward scaling) applied at Embark and readable by the authoritative rules, whatever ADR-01 decides.
**Decision:** P2 (E-15). D-33 remains provisional until then.
