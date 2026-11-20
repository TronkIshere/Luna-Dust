> **ARCHIVED — superseded on 2026-11-20 by the compact documentation set (see /README.md). Non-authoritative draft material, kept only as optional reference. Nothing here is canon or an approved requirement.**

# Luna Dust — Development Roadmap

> Labels and glossary: [README.md](README.md). Status: **PROPOSED**. Durations are rough estimates for the assumed team below and must be re-planned after Phase 0.
> **Current state (2026-11-20):** no code or assets exist. The project starts at Phase 0.

## Team assumption (OQ-32)

4–6 people: 2 programmers (one gameplay/client, one systems/backend), 1–2 pixel artists, 1 designer-writer, a part-time audio designer, and a part-time producer. A blockchain-experienced engineer joins (contract or hire) for Phase 4. If the team is smaller, phases stretch. **Scope is cut before quality** (cut order in §9).

---

## Phase overview

```mermaid
flowchart LR
    P0[Phase 0<br/>Pre-production] --> G0{G0}
    G0 --> P1[Phase 1<br/>Playable prototype]
    P1 --> G1{G1: Is it fun?}
    G1 --> P2A[Phase 2A<br/>MVP loop]
    P2A --> G2{G2: MVP alpha}
    G2 --> P2B[Phase 2B<br/>Core content]
    G2 --> P3[Phase 3<br/>Backend + online]
    P2B --> G3{G3: Online beta}
    P3 --> G3
    G3 --> P4[Phase 4<br/>Solana devnet]
    P4 --> P5[Phase 5<br/>Economy sim + closed test]
    P5 --> G4{G4: Launch a token at all?}
    G4 -->|yes| G5{G5: Mainnet readiness<br/>legal, audit, security}
    G4 -->|no| L[Launch as an online RPG<br/>ledger-only LD]
    G5 --> P6[Phase 6<br/>Mainnet + live ops]
```

| Phase | Estimate | Goal |
|-------|----------|------|
| 0 Pre-production | 1–2 months | Lock pillars, art target, tech skeleton |
| 1 Playable prototype | 3–4 months | **Prove the game is fun** |
| 2A MVP loop | 4–5 months | A complete, replayable two-region loop |
| 2B Core content | 5–7 months | Cathedral, 6 classes, Moonmark, Bonds, factions |
| 3 Backend and online | 4–6 months (overlaps 2B) | Server authority, persistence, the ledger economy |
| 4 Solana devnet | 3–4 months | Validate the chain architecture without real value |
| 5 Economy sim and closed test | 3+ months | Prove sustainability. Decide G4. |
| 6 Mainnet and live ops | ongoing | Only after G4 + G5 |

---

## Phase 0 — Pre-production

- **Objectives:** turn these docs into a buildable plan, and validate the riskiest creative and technical assumptions cheaply.
- **Features / work:**
  - The Godot .NET project skeleton, and the `rules/` library with one formula and a test, wired to CI.
  - Determinism spike: the PRNG, integer math, and a golden-replay test running on Windows and Linux.
  - Art target: one Catacomb room chunk, a Knight and a Rattling Dead in both sprite scales, the lantern lighting, and the Pitch-darkness look.
  - Greybox combat: one skill each for 2 characters vs. 2 enemies, with intents.
  - Decide OQ-01 (class names), OQ-02 (C#), OQ-03 (backend stack, provisional).
- **Dependencies:** none.
- **Deliverables:** a vertical-slice *mood piece* (30 seconds of walking + one combat), the repo structure, CI.
- **Acceptance criteria (G0):** the team agrees the look and feel is distinct (not F&H/DD-derivative). A golden replay is identical across two OSes. The combat greybox reads clearly to someone with no explanation.
- **Risks:** art direction churn. Mitigation: a hard timebox of two iterations.
- **Must not implement yet:** backend, accounts, any blockchain, procedural generation, the economy.

## Phase 1 — Playable prototype (no blockchain)

- **Objectives:** **prove that the game is fun.** Specifically, that the extract-or-continue tension, stress, and permadeath create stories.
- **Features:**
  - Top-down movement, room transitions, interactions, the lantern (4 light states, no Dustlight).
  - One region: **Forgotten Catacombs** (~25 room chunks, 3 set pieces), with semi-procedural generation (Spine, branches, one Ascent).
  - **4 classes** (Knight, Rogue, Barber-Surgeon, Dustreader without Moonmark: its costs are stubbed as stress), with 7 skills each and an equip-4 rule.
  - Attributes and the derived formulas. Character generation with guardrails. ~10 traits.
  - Turn-based combat: ranks, intents, status effects (MVP set), Last Breath, Retreat.
  - 8 enemies, 1 mini-boss (Sexton), 1 boss (Bone Choir).
  - Stress with tiers, Tics, Temperament breaks (8 Afflictions, 3 Clarities), and the Unreliable Interface (2 effects).
  - Hunger, supplies, the party pack (16 slots), Vigil (basic).
  - Inventory and equipment (Common/Uncommon/Rare, simple affixes).
  - Permadeath, Fallen gear recovery, item loss rules (Model C), and a basic Ossuary.
  - Extraction (Entry + Ascent), Desperate Retreat, wipe.
  - A minimal Lanternhold: recruit (Muster Hall), Chapel, Tavern, Provisioner, Weeks.
  - Local save (no manual slots) and `tools/sim` v1.
- **Dependencies:** Phase 0.
- **Deliverables:** a downloadable build of 3–5 hours of content, a telemetry log file, and sim reports.
- **Acceptance criteria (G1):**
  - ≥ 70% of playtesters (30–60) want to keep playing after the session.
  - ≥ 60% can name and describe a specific character they lost or nearly lost.
  - Return-after-death in-session ≥ 75%.
  - Testers hesitate at extraction decisions (decision-time telemetry + interviews).
  - No "unfair death" complaints that are not traceable to a telegraph or a clear choice.
  - Sim: T1 outcome bands within ±10pp of Balancing §3.2.
- **Risks:** combat is too shallow with 4 classes, or too DD-like (mitigation: lean on Temperament, the Unreliable Interface, and the Two Lights). Art throughput.
- **Must not implement yet:** server, accounts, LD as anything but a local number, the marketplace, NFTs, Moonmark, Bonds, factions, a second region.

## Phase 2A — MVP loop

- **Objectives:** a complete, replayable loop across two regions: the **recommended MVP**.
- **Features:** the Hollow Forest (Shifting Paths, foraging), the Antlered Mother, ~24 enemies total, contracts (Delve, Purge, Recover), risk indicators, the full Lanternhold MVP buildings (Muster, Chapel, Tavern, Surgeon's Hall, Forge, Provisioner, Ossuary), crafting and salvage, progression to level 8, injuries, Scars, the Chronicle (basic) and Renown, the Codex (basic), Moon Phase, two faction Standing tracks (Choir, Company), accessibility options v1, and the content-lint/sim CI gates.
- **Dependencies:** G1.
- **Deliverables:** a closed-alpha build (≈ 15–25 hours of content).
- **Acceptance criteria (G2):** Balancing §3.1–3.4 bands met in sim. Alpha D7 ≥ 18% (closed cohort). The class usage spread is within 10–30% each. A full playthrough to the Forest boss has no blocking bugs.
- **Risks:** content production speed. Shifting Paths complexity.
- **Must not implement yet:** chain features, the marketplace, Echoes, Expedition Records (they need a server).

## Phase 2B — Core content

- **Objectives:** complete the core game's systems and main content.
- **Features:** Penitent and Lamplighter, the Bleeding Cathedral (Bell, Attention) and the Last Bishop, Lunar Abyss Depths 1–2, Moonmark (mutations, Taken), Dustlight and Dust Candles, Bonds, all six factions' Standing + the first questline chapters, Epic/Legendary items, Purification, the Collegium Annex, Unlit Hearth, the Watchtower, and the Night's Contract (local version).
- **Dependencies:** G2. Phase 3 runs in parallel.
- **Deliverables:** content-complete core (Abyss Depths 3–5 and Resolutions remain for Phase 6 seasons).
- **Acceptance criteria:** boss validation rules (Balancing §4.2) for all bosses. Narrative lock 1 (OQ-19).
- **Risks:** scope creep. The Abyss is the largest content risk, which is why only Depths 1–2 are in scope.
- **Must not implement yet:** chain features.

## Phase 3 — Backend and online infrastructure

- **Objectives:** make the game reliable as an online, server-authoritative product.
- **Features:** the ASP.NET Core modular monolith, PostgreSQL schema, accounts/auth/2FA, `RemoteSession` in the client, expedition runtime (commands, seq, suspension), commit-reveal seeds + the public Replay Verifier, settlement, the double-entry ledger (LD as a server currency), the Company Stipend (Bound Dust), Favor, the `m` controller (against a simulated budget), anti-abuse v1 (rate limits, bot signals), the audit log, admin tools, telemetry pipeline + dashboards (Balancing §5), the Ledger of the Fallen, Expedition Records, and public profiles.
- **Dependencies:** a stable Rules Engine from 2A. Can begin during 2B.
- **Deliverables:** an online closed beta (500–2,000 players), no chain.
- **Acceptance criteria (G3):** zero duplicate-settlement or duplicate-item incidents in chaos tests and beta. Ledger reconciliation passes daily. 99.5% uptime over the beta. Command p95 latency < 250 ms. Replay Verifier reproduces 100% of sampled expeditions. Economy telemetry is live.
- **Risks:** settlement bugs (mitigation: chaos tests, idempotency everywhere). Trace-validation complexity (fallback per OQ-31).
- **Must not implement yet:** wallets, tokens, NFTs, the marketplace, withdrawals.

## Phase 4 — Solana devnet integration

- **Objectives:** validate the blockchain architecture **with zero real economic value.**
- **Features:** the chain service (TypeScript) and outbox, SIWS wallet linking via browser hand-off, the LD SPL token on devnet with custody accounting, Inscription (Core assets) for characters and items, delegate model prototypes B1/B2 (Tech §10.3) → choose one, Embark freeze / Settlement thaw/burn / death attribute updates, The Scale (marketplace) on devnet, ownership sync (indexer + reconciliation), daily anchoring, Echoes (they need the shared world), and KMS key handling.
- **Dependencies:** G3.
- **Deliverables:** devnet-integrated beta build. A chain runbook.
- **Acceptance criteria:** 10,000+ devnet expeditions with sealed assets and zero lock/burn/duplication inconsistencies. Failure-injection tests pass (RPC outage, dropped tx, double submit). Verified that sealed assets cannot be transferred while locked. OQ-04 resolved.
- **Risks:** Core plugin semantics differ from assumptions (verification is the point of this phase). Wallet UX friction.
- **Must not implement yet:** mainnet anything, real-value withdrawals, any token sale or listing.

## Phase 5 — Economy simulation and closed testing

- **Objectives:** determine whether the economy can remain sustainable, and decide whether to launch a token at all.
- **Features:** `tools/econ-sim` (Balancing §6) with 1k–10k agents. A closed economy test (devnet or ledger-only) with 1,000+ players. Tuning of rewards, sinks, Favor, Stipend, and fees. Dust Index evaluation (OQ-12). A legal opinion process in parallel.
- **Dependencies:** Phase 4 (for chain behaviour) and Phase 3 telemetry.
- **Deliverables:** an economy report. A recommendation memo for G4.
- **Acceptance criteria (G4):** all Balancing §6.4 pass criteria. Retention of non-traders ≥ traders. Gameplay retention at G3 levels or better. **G4 answers: "Should Luna Dust become an on-chain token?" "No" is a valid, planned outcome.**
- **Risks:** pressure to launch because the integration "works". The rule is that technical readiness is not a reason to launch.
- **Must not implement yet:** mainnet.

## Phase 6 — Mainnet and live operations (only after G4 = yes and G5)

- **G5 prerequisites:** a written legal review for target jurisdictions (securities, MiCA, AML/KYC, gambling, consumer protection, tax, data protection), an external security audit (backend, chain service, any programs), a bug bounty live, multisig and KMS operations rehearsed, incident runbooks, emergency controls tested, and the distribution strategy settled (OQ-05).
- **Features:** mainnet LD (fixed supply, mint authority revoked), custody + proof of reserves, withdrawals (Proven + KYC as required), the production Scale, treasury reporting, seasonal content (Abyss Depths 3–5, Resolutions, the Moon Ledger), guilds/Lodges (deferred), co-op evaluation, the policy program (Tech §10.3 C).
- **Acceptance criteria:** custody invariant green daily. Quarterly economy reports published. No unresolved critical audit findings.
- **Must not implement:** token sales by the studio, yield/staking, paid random packs, PvP.

---

## 7. Dependency map (systems)

```mermaid
flowchart TD
    RE[Rules Engine + content pipeline] --> CB[Combat]
    RE --> EX[Exploration + generation]
    CB --> ST[Stress / Temperament]
    EX --> LT[Light / hunger]
    ST --> PD[Permadeath + Fallen recovery]
    PD --> OS[Ossuary / Chronicle]
    EX --> EXT[Extraction rules]
    EXT --> SET[Settlement logic]
    SET --> LH[Lanternhold / Weeks]
    LH --> ECO["Economy (local)"]
    SET --> SRV[Server runtime]
    SRV --> LED[Ledger + Stipend + Favor]
    SRV --> SOC[Ledger of the Fallen / Records]
    LED --> CH[Chain service]
    OS --> CH
    CH --> MKT[The Scale]
    CH --> ECHO[Echoes / anchors]
    LED --> SIM[Economy simulation]
    MKT --> SIM
    SIM --> G4{{Gate G4}}
```

## 8. Priority order (what gets built first, and why)

1. Rules Engine determinism. Everything later depends on it.
2. Combat + stress. This is the identity: test it first.
3. Exploration + light + extraction. This is the tension engine.
4. Permadeath, Fallen recovery, Ossuary. This is the attachment.
5. Lanternhold loop. Repetition with meaning.
6. Content breadth (Forest, classes).
7. Server authority + ledger.
8. Chain (devnet), then simulation, then the G4 decision.

## 9. Scope cut order (if behind schedule)

Cut first → last: Echoes · Moon Ledger · Abyss Depth 2 · the Hearthkeeper/Gravedigger candidates (already deferred) · the Watchtower · Bonds (simplify to Trust only) · the fourth and fifth factions' questlines · the Unreliable Interface beyond 2 effects · the Cathedral's Attention mechanic. **Never cut:** fair-death guarantees, server authority, settlement idempotency, accessibility basics.
