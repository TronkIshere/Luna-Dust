> **ARCHIVED — superseded on 2026-11-20 by the compact documentation set (see /README.md). Non-authoritative draft material, kept only as optional reference. Nothing here is canon or an approved requirement.**

# Luna Dust — Game Vision

> Labels and glossary: see [README.md](README.md). This document is about *why* and *what*. The *how* lives in the system documents.

## 1. One-line pitch

**A dark fantasy expedition RPG where you lead a doomed company of adventurers into the ruins beneath a broken moon. Every descent is a gamble with their bodies, their minds, and the things they carry, and nothing you lose ever comes back.**

## 2. Identity

| Aspect | Direction | Status |
|--------|-----------|--------|
| Genre | Turn-based tactical RPG + roguelite expedition crawler + roster management | CONFIRMED (C-7) |
| Tone | Dark fantasy, psychological horror, grief, dread, rare hope | PROPOSED |
| Perspective | Top-down pixel art (¾ view) for exploration. Combat uses a staged lineup view built from the same art language. | C-4 CONFIRMED / combat view PROPOSED |
| Engine | Godot (4.x, .NET build) | C-5 CONFIRMED / .NET build PROPOSED |
| Online | Single-player-first experience on an online, server-authoritative account, with an asynchronous shared world | C-6 CONFIRMED / async model PROPOSED |
| Economy | Luna Dust as the single primary currency. An optional blockchain layer for ownership and trading. | C-2 CONFIRMED / chain layer PROPOSED |
| Platforms | PC first (Windows, Linux; macOS later) | PROPOSED, see OQ-05 (distribution) |

### 2.1 Creative references (not templates)

- **Fear & Hunger**: the oppressive darkness, cruelty of the environment, and feeling that the world does not care about you. Discovery through grim environmental detail.
- **Darkest Dungeon**: the roster-as-resource structure, positional party combat, stress as a second health axis, and the hamlet-between-expeditions rhythm.

We take *lessons*, not assets, names, UI layouts, or systems wholesale. Where the original brief borrowed reference names directly, we propose originals. For example, four of the six proposed class names were Darkest Dungeon class names. See [CHARACTER_AND_COMBAT_SYSTEMS.md §3](CHARACTER_AND_COMBAT_SYSTEMS.md) and OQ-01.

### 2.2 What makes Luna Dust distinct

These are the features we expect people to describe when they tell a friend about the game:

1. **The broken moon is always in the sky.** It is a cracked, bleeding moon visible in every outdoor scene. Its wound changes over seasons in response to the world's real economy: Dust drawn up deepens it, and Dust burned heals it (*The Moon Ledger*, PROPOSED, later phase).
2. **Two lights.** Warm firelight is human, safe, and finite. Cold Dustlight is powerful, revealing, and corrupting. Every step in the dark is a choice between them.
3. **Minds that break by temperament.** Characters break according to a hidden Temperament: Fight, Flight, Freeze, or Fawn. You learn who your people are by watching them crack.
4. **The interface can lie.** When a character is Fraying or Haunted, the information you see *through* them becomes unreliable, and the UI shows that it might be. The horror reaches the player, not just the sprite.
5. **The dead stay in the world.** Fallen characters are recorded forever. Their journals turn up on corpses in other players' dungeons, and some return as Echoes wearing their names.
6. **Objects remember.** Every item carries a Chronicle. A plain sword carried by a legendary survivor becomes a different object from a fresh one, without any stat changes.

## 3. Core pillars

Every feature must serve at least one pillar. Features that serve none are cut.

| Pillar | Statement | Test question for features |
|--------|-----------|---------------------------|
| **P1. Risk and consequence** | Decisions are irreversible and matter. Greed is punished. Caution has a cost. | Does this create a meaningful decision with a real downside? |
| **P2. Psychological tension** | The mind is a resource as fragile as the body, and it shapes behaviour, perception, and story. | Does this make the player *feel* pressure, not just track a number? |
| **P3. Permanent loss, fair death** | Death is final, but never arbitrary. The player saw it coming and could have acted. | Can the player understand, after a death, why it happened and what they could have done? |
| **P4. Emergent legend** | The best stories come from systems colliding, and the game remembers them. | Does this produce a story worth retelling, and does the game record it? |
| **P5. A world worth uncovering** | Mystery is revealed through place, object, and inference, not exposition. | Is the player discovering, or being told? |
| **P6. An economy that grows out of play** | Value comes from risk taken, discoveries made, and history accumulated. It is never the reason to play. | Would this still be fun if Luna Dust had zero market value? |

## 4. Player fantasy

> *"I am the Captain of a ruined chapter of the Lantern Company, in the last lit town at the edge of the Abyss. I send people I have come to care about into the dark. Some come back rich. Some come back wrong. Some don't come back, and their names go into the Ledger, and I remember them."*

The player is **not** the adventurer. The player is the one who decides who goes, and who carries the guilt. This separation matters:

- It justifies roster management and permadeath. You lose people, not *yourself*.
- It makes character attachment come from history, not avatar identity.
- It frames economic decisions as command decisions: what you can afford to risk.

## 5. Target audience

| Segment | What they want | What we must give them |
|---------|----------------|------------------------|
| **Primary: tactical/roguelite RPG players** (Darkest Dungeon, Fear & Hunger, Slay the Spire, XCOM, Battle Brothers audiences) | Tension, meaningful loss, build depth, atmosphere | A game that is excellent with the blockchain layer switched off |
| **Secondary: dark-fantasy atmosphere seekers** | Lore, mystery, horror, environmental storytelling | Hand-authored set pieces, layered mysteries, strong audiovisual identity |
| **Tertiary: collectors and traders** | Ownership, provenance, rare finds, a market | Optional sealing, provenance, a fair marketplace, no power-for-money |
| **Not targeted: yield farmers** | Daily payouts, passive income | Nothing. Our economy is deliberately unrewarding to this behaviour (see Economy §6). |

If the primary segment does not love the game in Phase 1–2 playtests, **no amount of economy design will save it.** See the Roadmap gates.

## 6. Design philosophy

### 6.1 The game first, the economy second, the chain third

The blockchain layer is a **bolt-on to a complete game**, not the foundation. Concretely:

- Phases 1–3 contain **no blockchain**. Luna Dust is an ordinary server-side currency.
- All gameplay works for unsealed (non-NFT) characters and items.
- Whether to launch an on-chain token at all is an **explicit decision gate** (Roadmap Gate G4), not an assumption.

### 6.2 Things Luna Dust will never do (PROPOSED as standing principles)

| We will not | Why |
|-------------|-----|
| Sell combat power for money or LD | Destroys P1 and P3. Death becomes a wallet check. |
| Sell resurrection, revival, or "death insurance" | Violates C-1. |
| Sell randomised paid packs or loot boxes with tradable contents | Gambling risk (legal and ethical). See Economy §11. |
| Promise or imply token price appreciation or financial return | Ethics, and securities risk. |
| Pay players for logging in | It creates a claim-and-sell loop and attracts bots. The Stipend requires play and is non-transferable. |
| Punish players for taking breaks | Fear-of-missing-out retention erodes trust. Stipend banking and Rested Favor reward returning. |
| Require NFTs for any content | Free players must be able to reach and complete all content. |
| Write every action on-chain | Cost, latency, and no player benefit. |

### 6.3 Fairness of death

Permadeath is only good when it is fair. Our fairness contract with the player:

1. **Telegraphed lethal threats.** Enemy intents are visible (unless the viewing character is Haunted, and then the UI *says so*).
2. **A buffer before death.** 0 HP enters *Last Breath*, not death. Death requires a further failed Deathblow check.
3. **A way out, at a price.** A Desperate Retreat is always available outside combat, and combat retreat is available except in sealed boss rooms that are flagged *before* entry.
4. **No hidden rerolls.** Server-side deterministic RNG. You cannot save-scum, and neither can we. Seeds are committed and verifiable (Tech §9).
5. **No offline death.** Nothing kills your character while you are not playing. Disconnects pause the expedition.

## 7. Experience goals (the emotional arc of one expedition)

```mermaid
flowchart LR
    A[Hope<br/>Preparing the party] --> B[Curiosity<br/>First rooms, first finds]
    B --> C[Tension<br/>Light fading, stress rising]
    C --> D{Greed vs fear<br/>Extract or push on?}
    D -->|Push| E[Dread<br/>Deeper, darker, richer]
    D -->|Extract| F[Relief<br/>Loot secured]
    E --> G[Catastrophe or triumph]
    G --> H[Grief or legend<br/>Ledger of the Fallen / Chronicle]
    F --> I[Reflection<br/>Recovery, planning, attachment]
    H --> I
    I --> A
```

## 8. Success criteria for the vision

| Signal | Measured by | Phase |
|--------|-------------|-------|
| Players tell stories about specific characters by name | Playtest interviews, community posts | 1–2 |
| Players return after losing a favourite character | "Return after character death" retention metric (Balancing §5) | 2+ |
| Players hesitate at the extract-or-continue decision | Decision-time telemetry, interviews | 1 |
| Players who never touch the market rate the game as highly as those who do | Segmented satisfaction surveys | 5 |
| LD earned from play dwarfs Stipend income for engaged players | Economy dashboard | 3+ |

## 9. Vision risks

| Risk | Mitigation |
|------|-----------|
| Perceived as "Darkest Dungeon with NFTs" | Original classes, Temperament breaks, Moonmark, the Two Lights, top-down exploration, and Echoes. Avoid DD/F&H vocabulary. |
| Blockchain stigma alienates the primary audience | Chain layer optional and late. It can ship as an ordinary game. Clear "no pay-to-win" messaging. |
| Permadeath plus a tradable economy encourages risk-aversion (players never equip valuable gear) | Recovery of Fallen gear, the value of Renown, and real power differences that make gear worth risking (Items §7). |
| Scope is too large for a small team | Strict MVP (Roadmap), with Phase 1 proving fun before anything else. |
