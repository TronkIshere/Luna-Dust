# Project Context (stable facts for every session)

> Read this once per session, then the target issue's context document ([issue-context/INDEX.md](../issue-context/INDEX.md)). It holds only **stable, cross-project facts and hard constraints**. It does not replace the authoritative documents it links to. When it disagrees with them, the authoritative document wins: fix this file in the same PR.
> Last reviewed: 2026-11-20 (pre-production, no code exists).

## 1. The product in five lines

- **Luna Dust** is a dark-fantasy, turn-based tactical RPG in top-down pixel art.
- The player leads a company of adventurers into ruins left by a lunar catastrophe.
- **Death is permanent. Lost gear can be destroyed forever (burned).** Luna Dust is both the world's substance and its single currency.
- Releases come as narrative chapters called **Cantos**. Canto I targets approximately 90 minutes for a normal human first playthrough.
- A **World Director** lets the team evolve the live world between Cantos.

Sources: [README.md](../../../README.md) (glossary), [GAME_VISION.md](../../GAME_VISION.md), [GAME_DESIGN_DOCUMENT.md](../../GAME_DESIGN_DOCUMENT.md).

## 2. Confirmed directions (change only through the decision log)

| ID | Direction |
|----|-----------|
| C-1 | Permanent character death. No ordinary resurrection. |
| C-2 | Luna Dust is the single primary currency. |
| C-3 | Permanent item destruction (burning) is a core economic direction. |
| C-4 | Top-down pixel art. |
| C-5 | Godot engine. |
| C-6 | A dedicated backend owns important persistent and economic outcomes. |
| C-7 | Dark fantasy, turn-based tactics, dungeon exploration, psychological stress. |
| C-8 | A player-driven economy aimed at the Solana ecosystem: in-game gear marketplace first, Solana item bridge later. **Blockchain work stays on devnet (approved for P9) with no real value until G3/G4.** |
| C-9 | The game must be enjoyable without cryptocurrency speculation: fun first, earning optional. |
| C-10 | Episodic Cantos. Canto I targets approximately 90 minutes for a normal human first playthrough. #306 measures actual pacing. |
| C-11 | World Director live operations. The team controls canon. |
| C-12 | The team authors story, characters, dialogue, music, final art and detailed worldbuilding. |
| C-13 | **The backend is Java.** The framework (ADR-08) and the rules execution boundary (ADR-01) are not decided. |

Full register: [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md).

## 3. Open architecture: never assume an outcome

All ADRs are **open** until their decision issue is closed with the decision owner's recorded approval. The decision records are in [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md).

| ADR | Topic | Decision issue(s) |
|-----|-------|-------------------|
| ADR-01 | Rules execution boundary. Options: A Java-authoritative + thin client · B Godot logic + Java validation (shared spec + conformance vectors) · C A + preview mirror | #30 |
| ADR-02 | Godot client language(s) | #31 |
| ADR-03 | Client/server contract (v0, then change notes) | #32 (v1 delivered by #48) |
| ADR-04 | Content format (part 1) · Canto pack conventions (part 2) | #33 · #96 |
| ADR-05 | Prototype runtime (+ ADR-09 local transport) | #34 |
| ADR-06 | Persistence strategy | #80 |
| ADR-07 | Determinism (part 1) · effectively-once settlement (part 2) | #35 · #80 |
| ADR-08 | Java framework and backend structure | tentative #37 · final #79 |
| ADR-09 | Transport: local · online | #34 · #79 |
| ADR-10 | Solana simulation architecture | initial #36 · final #135 |
| ADR-11 | Authentication | #81 |
| ADR-12 | World Director modifier hook shape | #50 |

**Owner-only decisions** (Claude never makes them):

| Decision | Issue |
|----------|-------|
| OQ-32 team capacity | #1 |
| G1 | #77 |
| OQ-40 online-only Canto I | #89 |
| OQ-21 business model | #99 |
| D-34 Canto I envelope | #100 |
| D-32 canon process | #101 |
| OQ-05 distribution | #122 |
| OQ-39 canonisation authority | #128 |
| OQ-38/OQ-33 | #131 |
| OQ-36 cadence | #133 |

## 4. Hard constraints for every issue

1. **Java is the final authority** for persistent and economic outcomes: death, burns, loot, Luna Dust. The client is never trusted to decide them.
2. **Determinism:** same seed + commands → identical state hash. Visuals, speed, skip and accessibility never change outcomes.
3. **Effectively-once outcomes:** transactions, idempotency keys, deduplication and resumable settlement. Exactly-once *execution* is not assumed.
4. **Content is data.** Content IDs are namespaced and stable, never deleted or reused. Saves are never invalidated.
5. **Blockchain boundary:**
   - No real money, mainnet, token launch or valued NFT trading before G3/G4.
   - Devnet is approved for P9 (owner, 2026-11-25); devnet assets are test-only and never promoted as having value.
   - The game must stay fully playable with the blockchain adapter disabled.
   - P1 spikes stay standalone. The integrated simulation is P9.
6. **Creative ownership:** canonical story, characters, dialogue, quests, music and final art are written by the team, never by Claude.
7. **No invented people, capacity or decisions.** Owners are roles until #1 records the team. Never assign people without confirmation.
8. **Evidence over claims:** an AC is met only with linked evidence (a recorded local validation run with its output and commit (GITHUB_WORKFLOW §5.2), a report, a recording, a decision record). "Works locally" with no recorded output is not evidence. Hosted CI is not in use (Project Owner, 2026-11-21).

## 5. Phases and gates

P0 alignment → P1 research and spikes (G0) → P2 foundations + vertical slice (IP-1) → P3 core systems (IP-2) → P4 fun validation (**G1**) → P5 online backend (platform track after P1, authority track after G1) → P6 Canto I (pre-production after G1 + D-34, production after #102) → P7 hardening and release (**G2**) → P8 live ops. P9 is the Solana simulation, parallel after P5 and never on the critical path.

Status: [PHASE_STATUS.md](../PHASE_STATUS.md) · Definitions: [PHASE_BREAKDOWN.md](../PHASE_BREAKDOWN.md) · Detailed plans: [phases/](../phases/) · Critical path: [PARALLEL_EXECUTION_PLAN.md](PARALLEL_EXECUTION_PLAN.md).

## 6. Repository layout (planned; folders are created only when needed)

```
content/     game data + schemas (format per ADR-04)       — planned
game/        Godot project                                  — planned
server/      Java backend (framework per ADR-08)            — planned
tools/sim/   headless simulator (P3)                        — planned
contracts/   client/server contract schemas (ADR-03)        — planned
docs/        vision, design, architecture, planning         — exists
scripts/planning/  issue-context tooling                    — exists
```

Where the rules code lives follows ADR-01. Source: [TECHNICAL_ARCHITECTURE.md](../../TECHNICAL_ARCHITECTURE.md) §2.

## 7. How work flows

- **Issue → branch → PR → merge → integration → gate:** see [GITHUB_WORKFLOW.md](GITHUB_WORKFLOW.md). Branch protection is unavailable on this plan, so merge safety depends on the process checklist there.
- **Per-issue context and handoff:** [ISSUE_CONTEXT_WORKFLOW.md](ISSUE_CONTEXT_WORKFLOW.md).
- **Starting or resuming a session:** [CLAUDE_SESSION_STARTUP.md](CLAUDE_SESSION_STARTUP.md).
- **Handoff format:** [SESSION_HANDOFF_TEMPLATE.md](SESSION_HANDOFF_TEMPLATE.md).
- **Validation:**
  - `python scripts/planning/issue_context.py check` runs online (needs `gh` auth).
  - `… check --offline` checks files only.
