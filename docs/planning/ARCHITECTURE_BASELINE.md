# Phase 1 architecture baseline

[P1 integration #37](https://github.com/TronkIshere/Luna-Dust/issues/37) consolidates the approved decisions for [P2](phases/P2_FOUNDATIONS_AND_VERTICAL_SLICE.md). [Decision register](ARCHITECTURE_DECISIONS_TO_RESOLVE.md) · [Technical architecture](../TECHNICAL_ARCHITECTURE.md)

## Adopted decisions

| Decision | P2 baseline |
|---|---|
| ADR-01 and ADR-02 | Framework-free Java owns authoritative resolution and previews. Typed GDScript handles player input and presents ordered outcomes. |
| ADR-03 | [Frozen v0](https://github.com/TronkIshere/Luna-Dust/blob/f3f0f9b9dda6f0f184dff069d1b86ac6277d5802/contracts/v0/README.md) uses closed JSON Schema wire types, explicit versions, session revisions and viewer-specific projections. |
| ADR-04 part 1 | Java reads validated JSON gameplay definitions. Godot Resources map presentation assets by stable ID. |
| ADR-05 and ADR-09 local | Bundle the Java runtime and use HTTP/JSON on loopback. Keep endpoint and process lifecycle behind the Godot session adapter. |
| ADR-07 part 1 | Per-accepted-command xorshift32, integer rounding, versioned replay with ordered inputs, events and state. |
| ADR-10 initial | Java outbox and simulation port. Mock and optional local validator stay outside the core gameplay path. |

## Pairwise consistency checks

| Pair | Verified agreement |
|---|---|
| ADR-01 × ADR-02 | Java resolves rules. Godot scripts own presentation and playback; the client submits intents. |
| ADR-01 × ADR-03 | Wire commands express player intent and omit seeds; server responses carry revisioned, ordered projected events and views. |
| ADR-01 × ADR-04 | Java can read authoritative gameplay data directly. Client Resources cannot override those definitions. |
| ADR-01 × ADR-05 | The packaged Java process runs the same framework-free rules that will later be hosted online. |
| ADR-03 × ADR-04 | Both use versioned content identity. Client presentation mappings refer to stable IDs rather than mutable display labels. |
| ADR-03 × ADR-05 × ADR-09 | v0 describes messages independently of endpoint and transport lifecycle. Retries preserve idempotency key and expected revision. |
| ADR-03 × ADR-07 | Wire revision identifies a committed result. Replay command sequence, seeds and authoritative state remain on the server. |
| ADR-07 × ADR-10 | The simulation adapter executes outbox intents separately from deterministic gameplay. RPC outcomes cannot change rule resolution. |

## Tentative ADR-08 recommendation

Evaluate Spring Boot as the P5 online shell for a modular monolith. Keep rules in a framework-free Java module with the same test vectors and content rules. [R-4](../research/R-4_JAVA_BACKEND.md) provides source-level evidence for Boot's module boundaries, PostgreSQL integration and security tooling. [E-10](../research/experiments/E-10.md) exercised PostgreSQL atomicity and duplicate handling; [E-11](../research/experiments/E-11.md) exercised HTTP recovery. Those experiments do not benchmark Boot against Javalin, Quarkus or Micronaut. Revisit footprint, startup and persistence needs at the P5 decision. Framework, production authentication, storage, remote transport and settlement are still open under their respective ADRs.

## Verification boundary

The Project Owner approved P1 baseline acceptance through decision and schema checks. [Acceptance clarification](https://github.com/TronkIshere/Luna-Dust/issues/37#issuecomment-7107803883). P1 establishes consistency of the decision records, the frozen contract and the mapping to P2 tasks. E-09 provides cross-runtime contract evidence for its spike; E-11 provides loopback transport evidence. The actual P2 client and rules consumers must pass contract compatibility and packaged end-to-end scenarios in [IP-1 (#52)](https://github.com/TronkIshere/Luna-Dust/issues/52).
