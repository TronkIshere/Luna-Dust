# P9 — Solana Simulated Integration Module (Detailed Phase Plan)

> Source: [PHASE_BREAKDOWN.md](../PHASE_BREAKDOWN.md) §4 P9 · ADR-10 · P1 spikes E-12/E-13/E-14 · Issues: [PHASE_ISSUE_INDEX.md](../execution/PHASE_ISSUE_INDEX.md#p9--solana-simulated-integration-module) · Estimate 6–10 weeks part-time, parallel (provisional)
> **Simulation only.** No real money, no mainnet, no token launch, no real NFT trading. Devnet only with explicit owner approval. The game must remain fully playable with the blockchain adapter disabled. Never on the Canto I critical path.

## 1. Overview

| Item | Content |
|------|---------|
| Purpose | Build the complete simulated integration module on what P1 taught, showing what a real integration looks like in code |
| Objectives | Final ADR-10. BlockchainPort + outbox (flag off). Mock adapter. Local-validator adapter. Simulated wallet linking. Reconciliation. IP-6. Failure suite. Gap analysis. |
| Why it exists | C-8 direction, gated by G3/G4. The team needs a tested boundary before any real decision. |
| Expected outcomes | A tested, isolated integration boundary and a documented gap list for a future G3 |
| Entry criteria | [#36](https://github.com/TronkIshere/Luna-Dust/issues/36) `P1-ADR-10` (initial) and [#98](https://github.com/TronkIshere/Luna-Dust/issues/98) `P5-GATE-01` |
| Exit criteria | IP-6 passes under injected failures. Reconciliation detects mismatches. Gap analysis published. |
| Phase-level acceptance | [#142](https://github.com/TronkIshere/Luna-Dust/issues/142) `P9-QA-01`, [#143](https://github.com/TronkIshere/Luna-Dust/issues/143) `P9-DOC-01`, then [#144](https://github.com/TronkIshere/Luna-Dust/issues/144) `P9-GATE-01` |
| Definition of Done | The adapter-disabled regression passes. Nothing is enabled in shipping builds. |

## 2. Scope

- **In scope:** port/adapters/outbox/reconciliation, simulated wallet linking, tests, documentation.
- **Out of scope:** mainnet, a real token, real NFT trading, real money, tokenomics, custody, a production marketplace, recommending a token launch.
- **Assumptions:** the P5 outbox/settlement design is available. The chosen Java client works on the local validator (P1 E-14).
- **Constraints:** feature flag default off. Devnet requires explicit owner approval.
- **Open:** ADR-10 final, OQ-08, OQ-09, OQ-10, OQ-42 (findings only).
- **Replanning triggers:** the Java client cannot support required operations → ADR-10 alternative (raw JSON-RPC) recorded. Capacity needed for P6/P7 → pause P9 (it is never critical path).

## 3. Workstreams

| Workstream | Issues |
|-----------|--------|
| Architecture decision | [#135](https://github.com/TronkIshere/Luna-Dust/issues/135) `P9-ADR-10` |
| Solana simulation | [#136](https://github.com/TronkIshere/Luna-Dust/issues/136) `P9-SOL-01`, [#137](https://github.com/TronkIshere/Luna-Dust/issues/137) `P9-SOL-02`, [#138](https://github.com/TronkIshere/Luna-Dust/issues/138) `P9-SOL-03`, [#139](https://github.com/TronkIshere/Luna-Dust/issues/139) `P9-SOL-04`, [#140](https://github.com/TronkIshere/Luna-Dust/issues/140) `P9-SOL-05` |
| Integration and QA | [#141](https://github.com/TronkIshere/Luna-Dust/issues/141) `P9-INT-01`, [#142](https://github.com/TronkIshere/Luna-Dust/issues/142) `P9-QA-01` |
| Documentation and closure | [#143](https://github.com/TronkIshere/Luna-Dust/issues/143) `P9-DOC-01`, [#144](https://github.com/TronkIshere/Luna-Dust/issues/144) `P9-GATE-01` |

## 4. Task dependencies

| Task | Hard | Feeds |
|------|------|-------|
| [#135](https://github.com/TronkIshere/Luna-Dust/issues/135) `P9-ADR-10` | [#36](https://github.com/TronkIshere/Luna-Dust/issues/36) `P1-ADR-10`, [#98](https://github.com/TronkIshere/Luna-Dust/issues/98) `P5-GATE-01` | SOL-01, SOL-04 |
| [#136](https://github.com/TronkIshere/Luna-Dust/issues/136) `P9-SOL-01` | ADR-10 | SOL-02, SOL-03, INT-01 |
| [#137](https://github.com/TronkIshere/Luna-Dust/issues/137) `P9-SOL-02` → [#140](https://github.com/TronkIshere/Luna-Dust/issues/140) `P9-SOL-05` | SOL-01 | INT-01 |
| [#138](https://github.com/TronkIshere/Luna-Dust/issues/138) `P9-SOL-03` | SOL-01 | QA-01 |
| [#139](https://github.com/TronkIshere/Luna-Dust/issues/139) `P9-SOL-04` | ADR-10, [#98](https://github.com/TronkIshere/Luna-Dust/issues/98) `P5-GATE-01` | QA-01 |
| [#141](https://github.com/TronkIshere/Luna-Dust/issues/141) `P9-INT-01` | SOL-01, SOL-02, SOL-05 | QA-01 |
| [#142](https://github.com/TronkIshere/Luna-Dust/issues/142) `P9-QA-01` | INT-01, SOL-03, SOL-04 | DOC-01 |

## 5. Parallel development

SOL-02 ∥ SOL-03 after SOL-01. SOL-04 runs in parallel with SOL-01. **Shared:** the port interface (owned by SOL-01). Adapter changes to the port need its owner's approval. The whole phase runs in parallel with P6–P8 at capped capacity.

## 6. Integration checkpoints

| Checkpoint | Upstream | Result | Tests | Failure/recovery |
|-----------|----------|--------|-------|------------------|
| [#141](https://github.com/TronkIshere/Luna-Dust/issues/141) `P9-INT-01` IP-6 | SOL-01, SOL-02, SOL-05 | Minted-item lock/settle/burn via the mock inside settlement | Injected failures, and the full gameplay regression with the adapter disabled | Disable the flag. Fix in the adapter, never in gameplay code. |

## 7. Testing strategy

- Failure injection on both adapters.
- Reconciliation mismatch detection.
- Signature replay and alteration tests.
- Adapter-disabled gameplay regression.
- Local-validator runs in CI, or documented manual runs.

## 8. Risks

| Risk | P/I | Warning signs | Mitigation | Fallback | Gate |
|------|-----|---------------|-----------|----------|------|
| Chain logic leaking into the domain | M/H | Gameplay code imports chain types | Port boundary, review | Refactor before merge | [#141](https://github.com/TronkIshere/Luna-Dust/issues/141) `P9-INT-01` |
| Scope creep toward a real launch | M/H | Requests for devnet/mainnet | Explicit owner-approval rule | Stop and escalate | [#135](https://github.com/TronkIshere/Luna-Dust/issues/135) `P9-ADR-10` |
| Java client immaturity | M/M | Missing operations | E-14 evidence | Raw JSON-RPC | [#138](https://github.com/TronkIshere/Luna-Dust/issues/138) `P9-SOL-03` |

## 9. Deliverables

ADR-10 final · port + outbox · mock adapter · local-validator adapter · wallet-link simulation · reconciliation job · IP-6 evidence · test report · `SOLANA_REAL_INTEGRATION_GAPS.md`.

## 10. Phase closure

[#144](https://github.com/TronkIshere/Luna-Dust/issues/144) `P9-GATE-01` accepted with IP-6 evidence, passing failure suites, the adapter-disabled regression, and the published gap analysis.
