# Luna Dust — Phase Breakdown

> Status: **APPROVED as the execution baseline** by the Project Owner on 2026-11-21 ([record](https://github.com/TronkIshere/Luna-Dust/issues/7#issuecomment-7049041263)); revised 2026-11-20 after the alignment audit. P0 is DONE (2026-11-21, #7). The P1–P9 detailed plans still await approval ([PHASE_STATUS.md](PHASE_STATUS.md)).
> Inputs: the overall plan in `docs/`, confirmed directions C-1…C-13 including **Java backend (C-13)**, and the open decisions in [OPEN_QUESTIONS_AND_DECISIONS.md](../OPEN_QUESTIONS_AND_DECISIONS.md) and [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](ARCHITECTURE_DECISIONS_TO_RESOLVE.md).
> **Architecture neutrality:** the rules execution boundary (ADR-01) and the prototype runtime (ADR-05) are **open until P1 evidence**. Phases P2–P5 use the neutral term **"authoritative rules layer"**: wherever ADR-01 places authoritative outcome logic, with the Java backend as the final authority for persistent outcomes. Per-option differences are in §6.

---

## 1. Development strategy

1. **Learn, then commit.** P1 studies real Godot, Java, and Solana source code and runs experiments with pre-defined criteria. It ends in recorded decisions, not just notes.
2. **Contract first.** Parallel client and backend work starts only after the contract (ADR-03 v0) and content format (ADR-04 part 1) are agreed.
3. **Java is the final authority** for persistent and economic outcomes. *Where* gameplay logic runs is decided by evidence (ADR-01).
4. **Rules resolve, presentation replays.** Visuals never change outcomes, under any ADR-01 option.
5. **Vertical slices early, integration continuous.** A feature is done only when it works end-to-end in the slice.
6. **Gates with evidence:** G0 (look), G1 (fun), G2 (Canto I launch). Every phase has observable exit criteria.
7. **Blockchain independent.** Solana learning starts in P1 (isolated spikes). The complete simulated module is P9. Nothing real-money. Never needed to play.
8. **Rolling-wave planning.** P0–P4 are in most detail, P5–P7 in medium detail, P8–P9 are high-level. Every phase is re-planned at entry.

## 2. Phase list

| ID | Phase | Purpose | Gate | Effort (calendar weeks)* |
|----|-------|---------|------|--------------------------|
| **P0** | Alignment and Environment | Confirm capacity, assign research, set up the environment | — | 1–2 |
| **P1** | Research and Technical Spikes | Study Godot/Java/Solana source code, run experiments, decide the architecture baseline | G0 | 5–8 |
| **P2** | Core Foundations and First Vertical Slice | Foundations on agreed contracts. One end-to-end fight. | — | 6–9 |
| **P3** | Core Gameplay Systems | The full core loop inside the continuously integrated slice | — | 10–14 |
| **P4** | Prototype Integration and Fun Validation | Playtest, measure, decide | **G1** | 3–5 |
| **P5** | Online Backend Foundation | Java platform. After G1, game authority, shared Sanctuary, direct trade and paired expeditions. | — | Re-estimate at P5 entry |
| **P6** | Canto I Production | Canto I on validated pack conventions, targeting approximately 90 minutes of normal human first play. World Director foundation. | — | 16–24 |
| **P6.5** | Refactor Assets | Replace the Phase 6 placeholder art (D-50): art bible v2, material palette, dynamic lighting, Pixel Lab art. Opens after the P6 asset issues and runs alongside P6. | — | Set at #326 |
| **P7** | Canto I Hardening and Release | Test, harden, closed beta, launch | **G2** | 4–8 |
| **P8** | Live Operations and Next Canto | Operate, balance, grow the World Director, next Canto | — | ongoing |
| **P9** | Solana Simulated Integration Module | The complete simulated integration built on the P1 spikes. No real money. | (feeds future G3/G4) | 6–10, part-time, parallel |
| **P14** | [Solana Asset Mobility and Settlement](phases/P14_SOLANA_ASSET_MOBILITY_AND_SETTLEMENT.md) | Canonical NFT custody, smoother gifting, fixed-price sale and return, safe legacy migration and measured transfer efficiency on devnet | P14-GATE-01 | Estimate after transfer and migration design |
| **P15** | [Full Browser Game Port](phases/P15_FULL_BROWSER_GAME_PORT.md) | Port the current Godot player-facing surface to web with Java rules authority and versioned contracts | P15-GATE-01 | Estimate after source inventory |
| **P16** | [Hackathon Submission Readiness](phases/P16_HACKATHON_SUBMISSION_READINESS.md) | Finish the public demo, prove claims and deliver one accepted submission candidate | P16-GATE-01 | Estimate after organizer checklist |

\* Unverified estimates (§8). Not commitments. Re-estimated after OQ-32 and after P1.

## 3. Overall flow

```mermaid
flowchart LR
    P0[P0 Alignment<br/>and environment] --> P1[P1 Research and spikes<br/>Godot · rules boundary · Java · Solana]
    P1 -->|ADR-01..05 decided, G0| P2[P2 Foundations<br/>+ first slice]
    P2 -->|contract v1| P3[P3 Core gameplay]
    P3 --> P4[P4 Prototype<br/>validation]
    P4 -->|G1| P6[P6 Canto I<br/>production]
    P2 -.->|platform track: generic| P5[P5 Online backend]
    P4 -.->|after G1: game-specific authority| P5
    P5 -->|online loop + pack conventions validated| P6
    P6 --> P7[P7 Hardening<br/>and release]
    P6 -.->|after the P6 asset issues| P65[P6.5 Refactor<br/>assets]
    P65 -->|no placeholder art| P7
    P7 -->|G2 → Canto I| P8[P8 Live ops<br/>+ next Canto]
    P1 -.->|Solana spikes| P9[P9 Solana simulated<br/>integration module]
    P5 -.->|after P5 exit| P9
    P9 -.-> FUT[Future: G3 token decision /<br/>G4 legal + security]
```

---

## 4. Phases

### P0 — Alignment and Environment

| Field | Content |
|-------|---------|
| **Purpose** | Start P1 with known capacity, clear assignments, and working tools |
| **Why it exists** | Research must be sized to the real team, and every researcher needs an environment |
| **Objectives** | Confirm team capacity and availability (OQ-32). Record C-13 (Java backend). Agree research scope and assignments. Set up environments. |
| **Scope** | Decision log update. Repo conventions (structure, branching, review, licence policy for references). Dev environments: Godot 4.x, Java LTS, PostgreSQL (Docker), Solana CLI and local validator for the P1 spikes. A CI skeleton. Research and experiment owners. |
| **Out of scope** | Architecture decisions (P1). Content-pack conventions, the World Director modifier vocabulary, online-only Canto I, the final Canto I envelope: all **provisional** until their evidence points (§7). |
| **Workstreams** | Capacity and decisions · environment and CI · research planning |
| **Deliverables** | Capacity statement. Updated decision log. Repository skeleton and conventions. Working environments. Research and experiment assignment list. |
| **Dependencies** | Overall plan reviewed |
| **Parallel** | Art-direction exploration. The team's own narrative pre-production (Canon Bible, team-owned). |
| **Integration points** | — |
| **Entry criteria** | Owner approval of this phase breakdown |
| **Exit criteria** | OQ-32 answered (team size, roles, availability, experience). C-13 recorded. Every developer can run an empty Godot project, an empty Java service with PostgreSQL, and a local Solana validator. Local validation (GITHUB_WORKFLOW §5.2) passes every step on master, including the Godot export; hosted CI is deferred (Project Owner, 2026-11-21). Each P1 research area and experiment has an owner. |
| **Risks** | Unknown experience slows P1. Mitigation: size the P1 time-box from OQ-32. |
| **Unresolved decisions** | OQ-32 (needed here). Everything else is deferred to its evidence point. |
| **Effort** | 1–2 weeks |

### P1 — Research and Technical Spikes

| Field | Content |
|-------|---------|
| **Purpose** | Learn from real implementations and decide the architecture baseline with measured evidence |
| **Why it exists** | Committing to an RPG architecture, a rules boundary, or a backend design on assumptions is the highest early risk |
| **Objectives** | Research R-1…R-6 with **verified** reference facts. Experiments E-01…E-14 with pre-defined criteria. Decide ADR-01, 02, 03 (v0), 04 (format), 05, 07 (determinism), 09 (local), 10 (initial). ADR-08 tentative. Pass **G0**. |
| **Scope** | **Godot:** project/scene organisation, autoloads, signals, composition vs. inheritance, character and enemy architecture, RPG classes/skills/items/equipment/statuses, state machines and combat flow, Resources vs. JSON, AnimationPlayer/AnimationTree, TileMap, lighting, shaders, particles, camera, save/load, scene transitions, UI separation (E-01…E-06). **Rules boundary:** comparative experiment (E-07), determinism (E-08), contract sync (E-09). **Java:** architecture, auth, persistence, transactions, idempotency, deduplication, recovery, ledger, security, Godot ↔ Java HTTP communication (E-10, E-11). **Solana:** source-code study of accounts, programs, wallets, transactions, SPL Token, NFT/Metaplex concepts, backend boundaries, and Java clients, plus standalone spikes (E-12 mock lifecycle, E-13 message signing, E-14 local-validator token ops). |
| **Out of scope** | Production code. Real money, mainnet, token launch. Connecting any spike to the game economy. Game-specific settlement. |
| **Workstreams** | Godot architecture and RPG systems · combat flow and feedback · rules boundary · Java backend and communication · Solana research and spikes · content and dialogue tooling · art look (G0) |
| **Deliverables** | Research notes (R-1…R-6). Experiment reports (all six fields: question, scope, criteria, result, limitations, decision impact). Recorded ADR decisions with evidence. Contract v0. Content format v0. Architecture baseline note. G0 record. |
| **Dependencies** | P0 |
| **Parallel** | All research areas and experiment groups in parallel by owner. Art exploration. Team narrative pre-production. |
| **Integration points** | E-07 and E-11 are the first Godot ↔ Java touchpoints (disposable) |
| **Entry criteria** | P0 exit. **E-07 thresholds and all experiment criteria agreed before implementation.** |
| **Exit criteria** | Every reference used is verified (licence, activity, version) or dropped. Every experiment report is complete with measured results. ADR-01/02/03/04(format)/05 decisions are recorded with the evidence that justified them. The E-08 golden replay is deterministic for the chosen architecture. Solana spikes E-12…E-14 completed or documented as infeasible, with reasons. G0 passed. |
| **Risks** | Research sprawl (mitigation: time-box; leftovers become recorded risks). Licence misuse (mitigation: copyleft code is study-only). Biased comparison (mitigation: criteria fixed in advance, both options given equal effort). |
| **Unresolved decisions** | ADR-01…05, 07, 09, 10 (initial), 08 (tentative). OQ-41. |
| **Effort** | **15 weeks** for the 3-person team (36 person-weeks at the upper bounds of the issue estimates; capacity check in the [P1 plan §3](phases/P1_RESEARCH_AND_TECHNICAL_SPIKES.md#3-workstreams), set by #6 `P0-PLN-01`). This replaces 5–8 weeks, which was sized for PA-3. |

### P2 — Core Foundations and First Vertical Slice

| Field | Content |
|-------|---------|
| **Purpose** | Build reusable foundations on both sides of the agreed contract and prove them together |
| **Why it exists** | Isolated systems fail at integration. A thin slice validates the chosen architecture before feature volume grows. |
| **Objectives** | Client foundation (project structure, rendering, top-down movement, rooms, UI foundation, presentation event queue, animation/VFX pipeline). **Authoritative rules layer** foundation per ADR-01 (deterministic core, content loading, command and event processing, combat skeleton). Runtime per ADR-05. Lightweight **World Director modifier hooks** (ADR-12, E-15). **Vertical slice 1.** |
| **Scope** | One room type, room transitions, 1 party member vs. 1 enemy type, one skill each, intents, damage and death animated, data-driven definitions, golden-replay tests, contract tests (plus conformance tests if ADR-01 = B) |
| **Out of scope** | Full classes, stress, items, hub, dungeon generation, persistence, accounts, World Director activation and world state |
| **Workstreams** | Client foundation · authoritative rules foundation · contract and content pipeline · art and VFX pipeline · (P5 platform track may start) |
| **Deliverables** | **Vertical slice 1:** walk rooms, enter a fight, see the intent, use a skill, watch the resolved events animate, win or die. Contract v1. Modifier hook demo (one modifier changes light decay via data). |
| **Dependencies** | P1 decisions |
| **Parallel** | Client and rules-layer work against contract v0/v1. **P5 platform track** (generic) may begin once ADR-06/08/11 are decided at its start. |
| **Integration points** | **IP-1: vertical slice 1** |
| **Entry criteria** | P1 exit |
| **Exit criteria** | Slice 1 runs end-to-end on Windows and Linux. AM-1 may supply both platform runs for P2. Independent clean machines remain [#209](https://github.com/TronkIshere/Luna-Dust/issues/209) under the [owner's disposition](https://github.com/TronkIshere/Luna-Dust/issues/54#issuecomment-7113038037). **Authoritative outcomes are reproducible:** replaying the command log reproduces the identical state hash. **Conformance with the selected architecture:** the outcome authority defined by ADR-01 produces or validates every outcome, proven by tests. Visual effects on/off/skipped do not change the state hash. A new enemy and skill can be added through data only. |
| **Risks** | Over-built foundations (mitigation: only what slice 1 needs). Contract churn (mitigation: change notes and contract tests). |
| **Unresolved decisions** | Dungeon generation approach (P3). D-33 vocabulary beyond the first hooks (later). |
| **Effort** | 6–9 weeks |

### P3 — Core Gameplay Systems

| Field | Content |
|-------|---------|
| **Purpose** | Implement the core-loop systems of GAME_DESIGN_DOCUMENT §1–§9 |
| **Why it exists** | These are what the prototype must prove fun |
| **Objectives** | Combat (ranks, initiative, statuses, Last Breath, retreat). Tactical enemy AI (archetypes, intents, cruelty budget) **in the authoritative rules layer**. 4 prototype classes and skills. Basic equipment. Exploration (lantern, hunger, pack, curios, traps, checks). A simple seeded dungeon. Stress (tiers, Tics, Temperament breaks, 1 Unreliable Interface effect). Permadeath. Fallen-gear recovery and destruction. Retreat and extraction. Local expedition settlement. Minimal hub and memorial. Local play logs. Modifier hooks used by light and hazard rules. |
| **Scope** | Prototype-quality content (placeholders allowed) |
| **Out of scope** | Canto I story and content. Moonmark, Bonds, factions, crafting. Online persistence. World Director activation. Chain. |
| **Workstreams** | Combat and AI · characters, classes, equipment · exploration and dungeon · stress and mind · consequences · hub and memorial · presentation and UI for each |
| **Deliverables** | A playable loop. A headless simulator v1 running the authoritative rules. |
| **Dependencies** | P2 |
| **Parallel** | Workstreams in parallel, **merged into the slice at least weekly**. The P5 platform track (generic only). |
| **Integration points** | **IP-2: complete loop** |
| **Entry criteria** | P2 exit |
| **Exit criteria** | The full loop is playable for 30+ minutes without blockers. Every system works end-to-end (rules + client + presentation). Simulator outcome bands are within prototype tolerances (GDD §11). Determinism and conformance suites pass. |
| **Risks** | Systems "done" but not integrated (mitigation: done = in the slice). Weak combat feel (mitigation: the E-04 toolkit applied early). |
| **Unresolved decisions** | D-03…D-08 validated here. OQ-01, OQ-37. |
| **Effort** | 10–14 weeks |

### P4 — Prototype Integration and Fun Validation

| Field | Content |
|-------|---------|
| **Purpose** | Establish whether the core loop is fun, and decide what changes before content production |
| **Why it exists** | Content (P6) is the largest cost. Building it on an unvalidated loop is the biggest waste risk. |
| **Objectives** | Polish to playtest quality. Playtests (30–60 people). Analyse logs and interviews. Pass **G1** or decide to iterate. |
| **Scope** | Tuning, UX, onboarding, playtest builds, analysis |
| **Out of scope** | New systems (unless G1 evidence requires them). Content production. |
| **Workstreams** | Polish and tuning · playtest operations · analysis and decision |
| **Deliverables** | Playtest build. Report. G1 decision record. Change list. |
| **Dependencies** | P3 |
| **Parallel** | P5 platform track. Team narrative and art pre-production for Canto I. |
| **Integration points** | End-to-end validation with real players |
| **Entry criteria** | P3 exit |
| **Exit criteria (G1)** | ROADMAP §3 criteria met, **or** a documented decision to iterate (time-boxed P3/P4 repeat) or pivot |
| **Risks** | Not fun. Mitigation: this phase finds that out cheaply, and iteration is budgeted. |
| **Unresolved decisions** | OQ-37. Which mechanics survive. |
| **Effort** | 3–5 weeks (plus any corrective iteration) |

### P5 — Online Backend Foundation

| Field | Content |
|-------|---------|
| **Purpose** | A Java backend that is the final authority for persistent and economic outcomes, connected to the real Godot client |
| **Why it exists** | C-6, C-13. Canto I is planned online (OQ-40, **provisional**, confirmed or revised when this phase is planned in detail). |
| **Objectives** | **Platform track (generic; may start during P2):** decide ADR-06/08/11 at its start. Service structure, environments, CI/CD, database and migrations, accounts and auth, the command log, idempotency and deduplication infrastructure, a generic ledger mechanism, audit log, rate limiting. **Authority track (game-specific; after G1):** expedition lifecycle, authoritative outcome processing per ADR-01 (hosting the rules, or validating client-run rules), settlement with effectively-once outcomes, character and inventory ownership, Luna Dust accounting. Client switched to the online service. **Canto pack conventions and save-migration validation** (ADR-04 part 2, E-16) before P6 content production. |
| **Scope** | As above. After G1, add a shared walkable Sanctuary, direct barter and LD sales, and two-player expeditions with separate and joint fights, locked encounter rosters and 30-second co-op turns. Verify [two-client play](phases/P5_ONLINE_BACKEND_FOUNDATION.md#61-two-client-online-play) and [abandonment bounties](phases/P5_ONLINE_BACKEND_FOUNDATION.md#62-abandonment-bounties) before exit. |
| **Out of scope** | Before G1: game-specific settlement or economy logic. Always: public marketplace listings, wallets, chain integration (P9), withdrawals, Bound Dust, World Director activation (P6). |
| **Workstreams** | Platform and DevOps · identity · persistence · generic idempotency and ledger mechanisms · (after G1) expedition authority and settlement · ownership · client online integration · content packs and migration · security |
| **Deliverables** | **Online loop:** the real client plays a full expedition against the Java backend with an account. State persists. Two real clients pass the Sanctuary, trade and co-op checkpoint. Validated pack conventions and migration. |
| **Dependencies** | Platform track: P1 decisions. Authority track: **G1** + stable P3 contract. |
| **Parallel** | Runs alongside P2–P4 (platform) and early P6 (tail) |
| **Integration points** | **IP-3: online loop** (Godot client ↔ Java backend ↔ database). An isolated API is not acceptance. **IP-4a: pack activation + save migration test.** |
| **Entry criteria** | Platform: P1 exit, ADR-06/08/11 decided. Authority: G1 passed. |
| **Exit criteria** | The online loop passes end-to-end with the real client. Duplicate, replayed, and concurrent commands cause no duplicate effects. A crash mid-settlement leaves no partial state and recovers on retry (**effectively-once**, with guarantee boundaries documented). Disconnect at any point resumes. Ledger reconciliation passes. Hidden information never reaches the client. E-16 passes: a content-version bump keeps old saves valid. |
| **Risks** | Java capacity split between the rules layer and the backend (§9). Settlement bugs (mitigation: E-10 patterns, chaos tests). Late client integration (mitigation: IP-3 is required for exit). |
| **Unresolved decisions** | ADR-06/08/11 (at platform start). OQ-40. OQ-38 (one world-state variable is enough here). |
| **Effort** | The original backend estimate was 8–12 weeks across P2–P6. Re-estimate at P5 entry to include the two-client scope. |

### P6 — Canto I Production

| Field | Content |
|-------|---------|
| **Purpose** | Produce Canto I on the production architecture with a target of approximately 90 minutes for a normal human first playthrough (WORLD_AND_CANTOS §5.3) |
| **Why it exists** | C-10 |
| **Objectives** | Canto I content pack on the validated conventions. Server-side content activation. The hub and first region. Team-authored story rooms, encounters, NPCs, dialogue, music. Enemies, mini-boss, boss, equipment. Integration of gameplay, narrative, presentation. **World Director foundation:** world-state variable(s), activation of modifiers built on the P2/P3 hooks, modifiers pinned at Embark and shown in the risk preview, admin/config activation, audit (LIVE_OPERATIONS §7). Accessibility v1. Basic telemetry. |
| **Scope** | The D-34 envelope (**provisional estimate**, confirmed at P6 planning): 1 hub, 1 region, 3–4 classes, 6–8 enemies, 1 mini-boss + 1 boss, a small item set |
| **Out of scope** | More regions or Cantos. Factions with standing. Crafting. Moonmark and Bonds. Event scheduler. Community goals. Dashboard. Marketplace and chain. |
| **Workstreams** | Content integration · narrative and dialogue (team-authored) · level and encounter design · art and animation · audio and music (team-authored) · World Director foundation · UX and accessibility |
| **Deliverables** | A content-complete Canto I on the online backend |
| **Dependencies** | G1 (P4). The P5 online loop and E-16. The team's Canto I plan on the WORLD_AND_CANTOS §5.2 template. |
| **Parallel** | Content workstreams. P9 (capped). |
| **Integration points** | **IP-4b: Canto I pack activated by the server** with matching client assets. Narrative ↔ gameplay milestones. |
| **Entry criteria** | **Pre-production** (the team's Canto I planning page, art and audio production on the P2 pipeline): G1 passed and D-34 confirmed (narrative also needs D-32). It does not wait for P5. **Pack-dependent production and integration:** G1 passed, P5 online loop and E-16 passed, D-34 confirmed, OQ-21 decided, D-32 confirmed. (Revised 2026-11-20 to keep team pre-production off the P5 critical path. See [phases/P6_CANTO_I_PRODUCTION.md](phases/P6_CANTO_I_PRODUCTION.md).) |
| **Exit criteria** | Labelled machine runs demonstrate Canto I start-to-finish completion under P6 §11. #306 measures first-time human play against the approximately 90-minute C-10 target before G2. A content-version bump and save migration tested on real Canto I content. A World Director modifier can be activated without a client update. Content-complete sign-off by the creative leads. |
| **Risks** | Scope creep (mitigation: envelope and cut order). Art throughput (§9). |
| **Unresolved decisions** | OQ-21, OQ-41, OQ-39, OQ-05, D-34 (confirm at entry) |
| **Effort** | 16–24 weeks |

### P6.5 — Refactor Assets

Created by owner ruling D-50 (2026-11-26). The Phase 6 art is placeholder quality: it only has to run and let gameplay and flow be tested. P6.5 replaces all of it with detailed art made with Pixel Lab through MCP, following one art bible v2, a material palette and a dynamic lighting system. It opens after the Phase 6 asset issues close and runs alongside the rest of P6. Its gate, #332, must pass before G2 (#126). Detailed plan: [P6_5_REFACTOR_ASSETS.md](phases/P6_5_REFACTOR_ASSETS.md).

### P7 — Canto I Hardening and Release

| Field | Content |
|-------|---------|
| **Purpose** | Make Canto I stable and secure, then launch |
| **Objectives** | Functional, integration, persistence/migration, ledger, security, and performance testing. Closed beta. Release operations (deployment, monitoring, backups, incident runbook). Launch. |
| **Out of scope** | New features or content |
| **Workstreams** | QA and automation · security review · performance · closed beta · release and DevOps |
| **Deliverables** | Release candidate. Test reports. G2 decision. **Canto I live.** |
| **Dependencies** | P6 |
| **Parallel** | Next-Canto planning (team). P9 (capped). |
| **Integration points** | **IP-5: release candidate** in a production-like environment |
| **Entry criteria** | P6 content-complete |
| **Exit criteria (G2)** | ROADMAP §4 criteria: Canto I complete start to finish, accepted #306 human pacing evidence against the approximately 90-minute target, no duplicate settlement or item duplication under chaos tests, saves migrate, beta stability acceptable, monitoring and backups in place |
| **Risks** | Late settlement or persistence bugs (mitigation: tested since P5) |
| **Unresolved decisions** | OQ-05 (before any storefront commitment), OQ-21 |
| **Effort** | 4–8 weeks |

### P8 — Live Operations and Next Canto (high-level; re-planned at entry)

P8 is temporarily stopped for narrative development and research into community-directed story outcomes. See the [detailed P8 plan](phases/P8_LIVE_OPERATIONS_AND_NEXT_CANTO.md#temporary-pause--2026-11-28).

| Field | Content |
|-------|---------|
| **Purpose** | Operate, monitor, and balance. Grow the World Director. Prepare the next Canto. |
| **Objectives** | Monitoring and balancing (LIVE_OPERATIONS §6). World Director v1 (event definitions, scheduler, announcements) → v2 (community goals, outcomes, regional automation). Next-Canto planning and production. Pull in [B] systems only when a Canto needs them. |
| **Out of scope** | Autonomous AI director. Dashboard UI until operations justify it. Real blockchain. |
| **Dependencies** | P7 |
| **Integration points** | **IP-7: first live event** end-to-end (define → schedule → active → resolve → audit), with **human approval of any canonical outcome** (OQ-39) |
| **Exit (first cycle)** | First scheduled event run safely. Next Canto planned. Cadence decided (OQ-36). |
| **Unresolved decisions** | OQ-33, OQ-36, OQ-38, OQ-39 |
| **Effort** | Ongoing. First cycle 8–12 weeks. |

### P9 — Solana Simulated Integration Module (high-level; re-planned at entry)

| Field | Content |
|-------|---------|
| **Purpose** | Build the **complete simulated** Solana integration module on top of what the P1 spikes taught. Show what a real integration would look like in code, with **no real money**. |
| **Why it exists** | Blockchain is a confirmed direction (C-8), but real integration is gated (G3/G4). P1 provides the learning. P9 provides an integrated, tested architecture boundary. |
| **Objectives** | `BlockchainPort` in the backend (ADR-10). A mock adapter (from E-12) plus a local-validator adapter (from E-14). Outbox and reconciliation. Simulated token and NFT-related flows integrated with settlement (mint, freeze during expedition, thaw, burn). Wallet linking via message signing (from E-13). Documentation of what a real integration would additionally need. |
| **Scope** | Simulation only. Feature-flagged off in shipping builds. Devnet only with explicit approval. |
| **Out of scope** | Mainnet, real token launch, real NFT trading, real money, tokenomics, custody, a production marketplace |
| **Dependencies** | P1 spikes. P5 exit (ownership, settlement, outbox pattern). |
| **Parallel** | P6–P8, capped capacity, **never on the Canto I critical path** |
| **Integration points** | **IP-6:** an expedition with a "minted" item locks, settles, and burns through the mock adapter. The game stays fully playable with the adapter disabled. |
| **Exit** | IP-6 passes under injected failures. Reconciliation detects mismatches. The integration architecture is documented as input to the future G3 decision (including OQ-42). |
| **Unresolved decisions** | ADR-10 (final), OQ-08, OQ-09, OQ-10, OQ-42 |
| **Effort** | 6–10 weeks, part-time |

**Future horizon (not phased):** economy expansion, G3 token decision, G4 legal and security, mainnet. Planned only with P9 findings and live evidence.

---

## 5. Cross-phase dependencies and integration strategy

### 5.1 Foundations required before parallel work
1. Team capacity (P0).
2. ADR-01 (rules boundary), ADR-03 contract v0, ADR-04 format (P1).
3. The determinism approach and golden-replay CI (P1 → P2).

### 5.2 Kinds of work
| Kind | Examples | Rule |
|------|----------|------|
| **Independent** | Research areas. Solana spikes. Art exploration. Team narrative pre-production. P5 platform track. P9. | Proceed in parallel under shared conventions |
| **Dependency-driven** | Rules systems on the P2 foundation. P5 authority track after G1. P6 content after G1 + IP-3 + E-16. | Start only when the dependency's exit criteria are met |
| **Integration** | IP-1 … IP-7 | Scheduled explicitly, never left to phase end |
| **End-to-end validation** | G1 playtests, online loop, release candidate, first live event | Evidence-based exit criteria |

### 5.3 Integration points
| IP | Connected | Phase | Proves |
|----|-----------|-------|--------|
| IP-1 | Client ↔ contract ↔ authoritative rules layer (one fight) | P2 | The chosen architecture works end-to-end |
| IP-2 | All core systems in one loop | P3 | Systems work together |
| IP-3 | Godot client ↔ Java backend ↔ database | P5 | Authority and persistence with the real client |
| IP-4a / 4b | Pack conventions + save migration (P5). Canto I pack activation (P6). | P5 / P6 | The episodic model works before and with real content |
| IP-5 | Release candidate | P7 | Launch readiness |
| IP-6 | Simulated chain adapter in settlement (flag off by default) | P9 | Blockchain independence and the integration boundary |
| IP-7 | First live World Director event | P8 | Live ops pipeline with human canon control |

### 5.4 Late-integration risks
- Combat works in isolation but stalls on animation sync → IP-1 in P2, E-04 in P1.
- A backend passes API tests but fails with the client's real retries and reconnects → IP-3 required. E-11 in P1.
- Content IDs and saves break on the first content update → E-16 and IP-4a before P6.
- Chain logic leaks into the domain → port and adapter boundary. IP-6 with the adapter disabled.

## 6. Per-option notes for ADR-01

| Phase | A: Java-authoritative rules, thin client | B: Godot gameplay logic + Java validation (shared spec, conformance) | C: A + non-authoritative client preview mirror |
|-------|------------------------------------------|------------------------------------------------------------------------|-----------------------------------------------|
| P2 | Java rules foundation. Local Java runtime per ADR-05. | GDScript rules foundation + conformance-vector suite. Java validator skeleton. | As A, plus a preview subset in the client |
| P3 | Systems built in Java, presented in Godot | Systems built in Godot. Conformance vectors grow with each rule. | As A. Mirror kept minimal. |
| P5 | Java backend hosts the rules | Java implementation or validation of the rules + a conformance gate (approx. +6–10 weeks and an ongoing duplication cost) | As A |
| Capacity | Java developers carry rules **and** backend (§9) | Godot developers carry rules. Java developers carry validation and backend. | As A |

## 7. Unresolved decisions and their evidence points

| Item | Status | Decided at |
|------|--------|-----------|
| OQ-32 team capacity | Open | **P0 (only P0 blocker)** |
| ADR-01, 02, 03 v0, 04 format, 05, 07 (determinism), 09 (local), 10 (initial) | Open | End of P1 |
| ADR-08 | Open | Tentative end of P1. Final at P5 platform-track start. |
| ADR-06, ADR-11, ADR-07 (settlement) | Open | P5 platform-track start |
| ADR-12 / D-33 modifier vocabulary | Provisional | P2 (first hooks) |
| D-03…D-08, OQ-01, OQ-37 | Provisional / open | P3–P4 evidence |
| D-31 pack conventions / ADR-04 part 2 | Provisional | E-16, before P6 |
| OQ-40 online-only Canto I | Provisional (PA-1) | P5 detailed planning |
| D-34 Canto I envelope | Provisional estimate | P6 entry |
| D-32 canon tiers, OQ-39 | Provisional / open | Before P6 (canon tiers), before the first canonical event (OQ-39) |
| OQ-21 business model | Open | P6 entry |
| OQ-05 distribution | Open | Before any storefront commitment (P7 latest) |
| OQ-33, 36, 38 | Open | P8 |
| ADR-10 final, OQ-08/09/10/42 | Open | P9 |

## 8. Timeline assumptions (unverified, not a commitment)

- **Team (OQ-32, resolved 2026-11-21; OPEN_QUESTIONS §3.1):** **3 people**. All three work across every area; tasks are pulled by urgency and suitability, with no fixed role ownership. Availability is flexible and urgency-driven (rush project), with no fixed weekly hours. Experience is not yet confirmed. One registered machine (AM-1). No qualified independent reviewer. The Project Owner holds every decision role; any of the 3 can execute tasks.
- **PA-3 (4–6 FTE) is replaced** (Project Owner decision D7, "Replan"). Every estimate below that was sized for 4–6 FTE is **superseded** until it is re-estimated.
- **Former critical path, sized for PA-3 (superseded):** P0+P1+P2+P3+P4+P6+P7 ≈ 45–70 weeks (~11–17 months), assuming P5 fits within P2–P6 and G1 passes without a pivot.

**Three-person re-plan (planning assumption, not a commitment).** The existing rule "durations scale with the inverse of the FTE ratio" is applied to the PA-3 midpoint of 5 FTE, assuming 3 people working full-time-equivalent. No hour commitment is recorded: rush effort can shorten this, and unconfirmed experience can lengthen it.

| Team | Scale factor vs 5 FTE | Former 45–70 weeks becomes |
|---|---|---|
| 3 people (≈ 3 FTE, assumed) | ×1.7 | ≈ 75–117 weeks (~17–27 months) |

How the three-person team executes:
- **Pull, don't assign.** Each person takes the most urgent Ready issue, one issue per person at a time, so at most 3 issues are in progress. No permanent issue ownership. Dependencies and the one-branch-per-issue rule still apply.
- **Parallel:** up to 3 independent items, for example one Godot item, one Java/backend item and one research or documentation item. **Sequential:** anything beyond 3 concurrent items, and the parallel tracks in the phase plans (P5 platform alongside P2–P6, P9 alongside P5+), which share the same 3 people.
- **Decisions stay with the Project Owner** (ADRs, gates, owner-only decisions, reviews under GITHUB_WORKFLOW §5.1); execution is shared.
- **Candidates to reduce or defer** (recommendations only; each is a Project Owner decision): the P1 Solana spikes E-12–E-14 (standalone and time-boxed, so they can move to the end of P1 or later); P9 until after Canto I; a narrower Canto I envelope at D-34.
- The P1 time-box is **15 weeks** and the P1 owner roles are the team pool plus the Project Owner for decisions (#6 `P0-PLN-01`, [P1 plan §3](phases/P1_RESEARCH_AND_TECHNICAL_SPIKES.md#3-workstreams)). P1 does not start until #7 `P0-GATE-01` passes.
- **Not yet reflected, re-estimate after OQ-32 and P1:**
  - the ADR-01 outcome (B adds roughly 6–10 weeks plus ongoing cost);
  - corrective P3/P4 iterations (+6–10 weeks each);
  - actual art capacity;
  - part-time availability (durations scale with the inverse of the FTE ratio).

## 9. Capacity and timeline risks

| Risk | Effect | Mitigation |
|------|--------|-----------|
| **Java rules work competes with Java backend work** (especially under ADR-01 A/C) | The critical path runs through the same people in P2–P5 | Keep the P5 platform track generic and small before G1. Consider an extra Java developer. Make ADR-01 capacity-aware. |
| **Godot ↔ Java integration overhead** | Two languages and processes, contract churn, debugging across the boundary | Contract tests (E-09), IP-1 early, E-11 patterns |
| **Team learning curve** (Godot, Java servers, PostgreSQL, Solana; experience not yet confirmed) | Slower P1–P3; P1 estimates uncertain | Research-first P1. Pair on the first item in an unfamiliar stack. Time-box contingency in #6. The Project Owner confirms experience when known. |
| **Art production capacity** (two sprite scales, animation, enemies, portraits) | P6 slips | Validate the pipeline at G0. Fallback scaling. Early asset budget. |
| **P1 Solana spikes** | Add roughly 1–2 weeks of P1 effort | Strictly standalone and time-boxed. Infeasible spikes are documented, not forced. |
| **Rework if G1 fails** | Content and backend authority work wasted | Backend game-specific work only after G1. Content only after G1. |
