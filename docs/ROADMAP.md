# Luna Dust — Roadmap

> Labels: [/README.md](../README.md). PROPOSED. Durations are **unverified estimates, not commitments**. They assume the team in PA-3 (4–6 FTE: at least 1 Godot developer, at least 1 Java developer, 1–2 artists, a designer/writer, part-time audio and production) and are re-estimated after OQ-32 and after P1.
> **Detailed phase plan:** [planning/PHASE_BREAKDOWN.md](planning/PHASE_BREAKDOWN.md) (P0–P9; approved as the execution baseline by the Project Owner on 2026-11-21, [record](https://github.com/TronkIshere/Luna-Dust/issues/7#issuecomment-7049041263)) is the authoritative phase definition. This roadmap is the milestone and release summary. Mapping: Roadmap Phase 0 → P0 + P1 · Phase 1 → P2–P4 · Phase 2 → P5–P7 · Phase 3 → P8 · Phase 4 → P9 (simulation only) + the future horizon · Phase 5 → future horizon. The gates G0–G4 are unchanged.
> **Two separate tracks:** *development milestones* (what the team builds) and *narrative releases* (Cantos players receive). A Canto ships when its milestone passes its gate.

## 1. Overview

### Devnet and browser submission work

The proposed implementation phases continue the P13 baseline: [P14 Solana asset mobility and settlement](planning/phases/P14_SOLANA_ASSET_MOBILITY_AND_SETTLEMENT.md), [P15 full browser game](planning/phases/P15_FULL_BROWSER_GAME_PORT.md), and [P16 submission readiness](planning/phases/P16_HACKATHON_SUBMISSION_READINESS.md). P14/P15 qualify the integrated candidates; P16 owns the new formal test cases and final acceptance run. These development phases do not advance G2–G4 or supersede the P13 expansion decision.

```mermaid
flowchart LR
    P0[Phase 0<br/>Pre-production] --> G0{G0 look and feel}
    G0 --> P1[Phase 1<br/>Playable prototype<br/>no accounts]
    P1 --> G1{G1 is it fun?}
    G1 --> P2[Phase 2<br/>Canto I production<br/>+ minimum backend]
    P2 --> G2{G2 launch ready}
    G2 --> R1((Release:<br/>CANTO I))
    R1 --> P3[Phase 3<br/>Live foundation<br/>+ next Canto]
    P3 --> R2((Canto II …))
    P3 --> P4[Phase 4<br/>Economy expansion<br/>+ chain on devnet<br/>when justified]
    P4 --> G3{G3 launch a token?}
    G3 -->|yes| G4{G4 legal + security}
    G4 --> P5[Phase 5<br/>Mainnet]
    G3 -->|no| L[Stay ledger-only]
```

| Track | Items |
|-------|-------|
| Development milestones | Phase 0 → 1 → 2 → 3 → 4 → (5) |
| Narrative releases | Canto I (end of Phase 2) → Canto II → Canto III → … (from Phase 3 on, cadence set by the team; OQ-36) |

## 2. Phase 0 — Pre-production (≈ 6–10 weeks: P0 + P1)

- **Do:** confirm team capacity (OQ-32), then research and technical spikes (planning/RESEARCH_AND_REFERENCE_PLAN.md):
  - Godot architecture and RPG-system research.
  - The comparative rules-boundary experiment (E-07).
  - Determinism (golden replay identical on Windows and Linux).
  - Java backend and Godot ↔ Java communication spikes.
  - Standalone Solana spikes (mock lifecycle, message signing, local-validator token ops; no real money).
  - One art mood piece.
  - A combat-flow and feedback greybox with intents.

  Decide ADR-01–05 with recorded evidence.
- **G0:** the look and feel is distinct (not F&H/DD-derivative). The combat greybox reads clearly without explanation. The replay is deterministic.
- **Don't:** production backend, accounts, procedural generation, economy, any Solana work connected to the game.

## 3. Phase 1 — Playable prototype (≈ 4–7 months: P2–P4; no accounts or online services, runtime per ADR-05)

**Goal: prove exploration, combat, stress, attachment, and extraction-with-consequences.** Placeholder-quality story is fine. The real narrative is not needed yet.

| In the prototype | Not in the prototype |
|------------------|----------------------|
| Top-down rooms, lantern light (4 states), hunger, supplies, 16-slot pack | Backend, accounts |
| A simple seeded dungeon from ~15 room chunks, 1 extraction point + entry | Advanced procedural generation |
| 4 classes (GDD §7.4), equip-4 skills | Full class roster |
| ~6 enemies, 1 boss, AI archetypes with intents | Enemy catalogue |
| Combat: ranks, initiative, statuses, Last Breath, retreat | |
| Stress tiers, Tics, Temperament Breaks (≈ 4 Afflictions, 2 Clarities), 1 Unreliable Interface effect | Moonmark, Bonds |
| Permadeath, Fallen-gear recovery, item loss, a minimal memorial | Chronicle UI polish |
| Minimal hub: recruit, 1 recovery service, shop, Weeks | Factions, crafting |
| LD as a local number | Any economy beyond that |
| `tools/sim` v1 | Live ops, chain |
| Local play logs for evaluating G1 | Telemetry pipeline |

**G1 (playtest with 30–60 people):** most want to keep playing. Most can name a character they lost or nearly lost. Players start another expedition after a loss. Players hesitate at extraction. No "unfair death" complaints that can't be traced to a telegraph or a choice.

## 4. Phase 2 — Canto I production (5–8 months)

**Goal: a polished, coherent first release on a stable online foundation, targeting approximately 90 minutes for a normal human first playthrough.** The scope is the D-37 envelope (owner, 2026-11-26; [CANTO_I_PRODUCTION_SPEC.md](CANTO_I_PRODUCTION_SPEC.md) §1).

| Canto I content (team-authored within WORLD_AND_CANTOS §5.3) | Canto I systems and tech |
|---------------------------------------------------------------|--------------------------|
| The prologue (Z0–Z5) and the Sanctuary hub: poor quarter and guild hall, with Julian, Alice and named keepers | Everything proven in Phase 1, tuned and polished |
| Two regions, the Ancient Ruins and the Tidecaves, each with room chunks and set pieces | Canto content pack structure, manifest, stable IDs (Tech §4), validated before content production (E-16) |
| 5 classes (6–7 skills each), 4–5 enemy types and 2 two-rank bosses per region (8–10 types, 4 bosses) | Accounts, Java backend persistence, **server-authoritative outcomes** (per ADR-01), settlement, the LD ledger |
| 20–25 items (Common–Rare + story items), each with EN/VI lore | Item Chronicle (recorded, simple display) |
| Tutorial woven into the first expedition | Save/progress structure ready for Canto II (migrations, per-Canto flags) |
| The opening mystery and an ending hook | World Director foundation (LIVE_OPERATIONS §7) |
| Music and ambience on the audio-state framework (GDD §10) | Telemetry (basic), accessibility v1, rate limits, audit log |

**G2 (launch readiness):** Canto I is complete start to finish and #306 provides accepted human playtime evidence against C-10's approximately 90-minute target. No duplicate-settlement or item-duplication bugs in chaos tests. Saves migrate across content-version bumps in testing. Closed-beta retention and feedback are acceptable to the team. Crash rate and server stability are within agreed thresholds.

**Online play in Canto I:** shared walkable Sanctuary, direct barter and LD sales, and two-player campaign expeditions with shared and separate turn-based encounters. P5 proves the flow with two Godot clients. P6 integrates Canto I content and P7 verifies release readiness. See the [P5 checkpoint](planning/phases/P5_ONLINE_BACKEND_FOUNDATION.md#61-two-client-online-play).

**Art (D-50, 2026-11-26):** the Phase 6 art is placeholder. [P6.5 Refactor Assets](planning/phases/P6_5_REFACTOR_ASSETS.md) replaces it before G2 with Pixel Lab art on one art bible, palette and lighting system.

**Not in Canto I:** additional regions, factions with standing, crafting, Bonds, Moonmark, Bound Dust, marketplace listings, NFTs, wallets, event scheduler, dashboard, leaderboards, guilds, multiplayer beyond paired expeditions.

## 5. Phase 3 — Live foundation and the next Canto (post-launch)

Execution phase P8 is temporarily stopped while the team invests in story development and studies how community activity can directly shape the shared narrative and build anticipation between Cantos. See the [P8 pause and research direction](planning/phases/P8_LIVE_OPERATIONS_AND_NEXT_CANTO.md#temporary-pause--2026-11-28).

- World Director v1 → v2 (events, scheduler, announcements, community goals; LIVE_OPERATIONS §7).
- Canto II planning on the template (WORLD_AND_CANTOS §5.2), then production.
- Pull in **[B]** systems only when a Canto needs them (e.g., factions, Bonds, Moonmark, crafting, more classes).
- Learn from Canto I players. Revise priorities.

## 6. Phase 4 — Economy expansion and blockchain on devnet (when justified)

- **Entry condition:** the game retains players on its own, and the team decides a player-driven traded economy is the next priority.
- The **simulated** Solana integration module (P9), building on the P1 spikes: mock and local-validator adapters. Devnet only with explicit approval. No real money.
- When justified: Bound Dust, emission budget and earning bands, minting on demand, a marketplace with asset locking (simulated first), verifiable seeds and replays, an economy simulation.
- **G3:** "Should Luna Dust become an on-chain token?" "No" is a valid outcome. The game continues ledger-only.

## 7. Phase 5 — Mainnet [C]

Only after G3 = yes and **G4**: a legal review for target markets, an external security audit, key management and emergency controls rehearsed, and the distribution/storefront strategy settled (OQ-05).

## 8. Priorities and cut order

**Build order:** research and architecture decisions → authoritative-rules determinism → combat + stress → exploration + light + extraction → permadeath + memorial → hub loop → server authority → Canto I content → live foundation.

**If behind schedule, cut (first → last):** the Unreliable Interface beyond 1 effect · camping events · the mini-boss · the 4th class · set pieces beyond 3. *(Prototype order. Canto I uses the order below.)*

**Canto I cut order (D-37, revised 2026-11-26 in #100).** Applied when an asset budget overrun exceeds 15 %, the #292 slice pass rate is below one half, or the Owner directs changes in response to #306 human pacing findings against the approximately 90-minute target. Steps 1–6 stay inside the D-37 ranges. Steps 7–9 change the owner's envelope and need the owner's decision.
1. The Unreliable Interface beyond 1 effect, and camping events.
2. Animation density: fewer drawn combat frames (key frames plus code in-betweens), paper-doll reuse, fewer recruit palette variants.
3. Set pieces beyond 3 per region.
4. The 5th enemy type in each region (down to 4 per region, 8 total).
5. Items down to 20, the D-37 floor. Story items are kept.
6. Skill VFX beyond the shared library of about 20, and caster key frames down to 2 per skill.
7. *(Owner)* Each region's first boss becomes a single-rank mini-boss.
8. *(Owner)* Skills per class down to 6 (D-41 floor).
9. *(Owner)* The Tidecaves move to Canto II.

Never cut in Canto I: the five classes (D-41), the prologue, EN/VI parity (D-42), D-38/D-39 rules, the co-op flows (#307–#310), and the general list that follows. **Never cut:** fair-death guarantees, server authority, settlement correctness, save compatibility, accessibility basics.
