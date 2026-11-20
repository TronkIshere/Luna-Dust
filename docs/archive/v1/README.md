> **ARCHIVED — superseded on 2026-11-20 by the compact documentation set (see /README.md). Non-authoritative draft material, kept only as optional reference. Nothing here is canon or an approved requirement.**

# Luna Dust — Documentation Index

> Status: **Pre-production.** As of 2026-11-20 the repository contains no game code, no Godot project, and no backend. Every system in these documents is a **design**, not an implementation. Nothing here claims that a feature already exists.

## Documents

| # | Document | Purpose | Primary owner |
|---|----------|---------|---------------|
| 1 | [GAME_VISION.md](GAME_VISION.md) | Identity, pillars, audience, player fantasy, what we refuse to be | Creative Director |
| 2 | [GAME_DESIGN_DOCUMENT.md](GAME_DESIGN_DOCUMENT.md) | Executive summary + full gameplay design (loop, expeditions, death, extraction, quests, retention, social) | Lead Game Designer |
| 3 | [WORLD_AND_LORE.md](WORLD_AND_LORE.md) | Setting, timeline, catastrophe, factions, regions, NPCs, enemies, mysteries | Narrative Designer |
| 4 | [CHARACTER_AND_COMBAT_SYSTEMS.md](CHARACTER_AND_COMBAT_SYSTEMS.md) | Attributes, formulas, classes, skills, generation, stress, afflictions, combat, AI, bosses | RPG Systems Designer |
| 5 | [ITEMS_AND_EQUIPMENT.md](ITEMS_AND_EQUIPMENT.md) | Slots, rarity, affixes, crafting, provenance, item loss, burning, NFT representation | RPG Systems / Economy |
| 6 | [ECONOMY_AND_TOKENOMICS.md](ECONOMY_AND_TOKENOMICS.md) | Luna Dust, Bound Dust, sinks, emissions, daily stipend, supply, marketplace, simulations | Economy Designer |
| 6b | [ART_AND_AUDIO_DIRECTION.md](ART_AND_AUDIO_DIRECTION.md) | Resolution, palette, lighting, psychological effects, UI/HUD, audio, art budget | Creative Director / Art Lead |
| 7 | [TECHNICAL_ARCHITECTURE.md](TECHNICAL_ARCHITECTURE.md) | Godot client, rules engine, backend, database, APIs, Solana, security, deployment | Technical Architect / Blockchain Architect |
| 8 | [BALANCING_AND_ANALYTICS.md](BALANCING_AND_ANALYTICS.md) | Tuning targets, metrics dashboard, simulation plan, tuning methodology | Systems + Economy |
| 9 | [ROADMAP.md](ROADMAP.md) | Phases, milestones, gates, acceptance criteria, what not to build yet | Product Strategist |
| 10 | [OPEN_QUESTIONS_AND_DECISIONS.md](OPEN_QUESTIONS_AND_DECISIONS.md) | Decision log, open questions, assumptions, risks | Product Strategist |

Reading order for a new team member: Vision → GDD executive summary → Roadmap → whichever system doc you own.

## Status labels

Every significant statement in these docs carries one of these labels, either inline or in the section header.

| Label | Meaning |
|-------|---------|
| **CONFIRMED** | Explicit project decision. Change only through the decision log. |
| **PROPOSED** | Design team recommendation awaiting approval. |
| **OPEN** | Unresolved. Tracked in `OPEN_QUESTIONS_AND_DECISIONS.md` with an ID (`OQ-xx`). |
| **DEFERRED** | Considered and postponed to a named later phase. |
| **REJECTED** | Considered and rejected, with the reason recorded. |

**All numeric values (stats, prices, rewards, percentages, supply, timings) are provisional unless explicitly marked CONFIRMED.** No number in these documents has been playtested.

### Confirmed decisions (the only CONFIRMED items)

| ID | Decision |
|----|----------|
| C-1 | Permanent character death. No ordinary resurrection. |
| C-2 | A single primary fungible token/currency: **Luna Dust**. |
| C-3 | Item loss includes permanent burning/destruction as a core mechanic. |
| C-4 | Pixel art, top-down perspective. |
| C-5 | Godot is the engine. |
| C-6 | A dedicated backend/server is required. |
| C-7 | Genre blend: dark fantasy, turn-based tactical RPG, dungeon exploration, psychological tension, blockchain-integrated player economy. |

Everything else, including Solana, SPL Token, Metaplex, the class list, formulas, supply, and allocations, is a **design direction**, not a decision.

## Glossary

Use these terms consistently in docs, code, UI, and data. Code identifiers are in `code`.

| Term | Definition |
|------|-----------|
| **Luna Dust (LD)** | The single primary currency. In lore, the silver residue of the broken moon. Economically, the transferable fungible unit (`LD`). Before blockchain integration it is a normal server-side currency. |
| **Bound Dust (BD)** | A *non-transferable, non-withdrawable* off-chain credit denominated in LD, granted by the Company Stipend. It can be spent only on approved in-game sinks. It is not a token and not part of LD supply. See Economy §3. |
| **Ledger balance** | A player's server-side LD balance. After token launch it is backed 1:1 by on-chain LD in the Custody account. |
| **Sealed / Unsealed** | A *sealed* asset has been minted as an NFT ("Inscription"). An *unsealed* asset exists only in the game database. Both are fully playable. |
| **Inscription** | The optional act of minting a character or eligible item as an NFT (sealing it). |
| **Bind / Unbind** | Registering (or de-registering) a sealed asset in the player's linked wallet for use by their game account. Depending on the delegate model chosen (Tech §10.3, OQ-04), Binding may also require the owner to approve freeze/burn delegates. |
| **Burn** | Permanent destruction. For a sealed asset, an on-chain burn transaction. For an unsealed asset, a database tombstone plus an immutable audit event. For LD, an on-chain token burn that reduces total supply. **A transfer to the treasury is never a burn.** |
| **Company** | The player's roster, settlement, and account progression. The player is the **Captain**. |
| **Lanternhold** | The hub settlement. |
| **Expedition** | One run into a dungeon, from Embark to Settlement. |
| **Embark** | Commit a party, equipment, and supplies to an expedition. Assets become locked. |
| **Extraction** | Successfully leaving the dungeon through an Extraction Point. Secures loot. |
| **Desperate Retreat** | Leaving the dungeon outside an Extraction Point. Survivors live, but unsecured loot is forfeited. |
| **Party wipe** | Every party member dead (or Taken). |
| **Settlement (of an expedition)** | The server process that finalises outcomes: rewards, deaths, burns, unlocks. Not to be confused with *Lanternhold*, the settlement town. In code: `ExpeditionSettlement`. |
| **Secured / Unsecured loot** | Loot found during an expedition is *unsecured* until extraction. |
| **Party pack** | Shared expedition inventory carried by the party. |
| **Fallen** | The state of a dead character's equipped items until recovered or burned. |
| **Stress** | 0–100 short-term psychological pressure. |
| **Breaking Point / Break** | Reaching 100 stress, which resolves into an Affliction or a Clarity. |
| **Temperament** | A character's hidden stress-response type (Fight, Flight, Freeze, Fawn). It determines which Afflictions are possible. |
| **Affliction** | A negative break state that lasts the rest of the expedition. |
| **Clarity** | A rare positive break state (a virtue). |
| **Scar** | A long-term quirk left by an Affliction or a traumatic event. |
| **Last Breath** | The state at 0 HP. Further harm triggers a Deathblow check. |
| **Moonmark** | 0–100 *long-term* lunar corruption that persists across expeditions. At 100 the character is **Taken**. |
| **Taken** | Lost to the moon. A form of permanent loss equivalent to death (`status = TAKEN`). |
| **Lantern / Light** | The party's light level (Bright, Dim, Dark, Pitch), fuelled by Lantern Oil. |
| **Dustlight** | Light produced by burning Dust Candles. It reveals hidden things but raises Moonmark. |
| **Vigil** | Camping at a Safe Room during an expedition. |
| **Week** | One settlement time step. A week passes each time the player completes an expedition, not in real time. |
| **Moon Phase** | A real-world lunar-phase-driven global modifier shared by all players. |
| **Chronicle** | The automatically recorded history of a character or item. |
| **Renown** | Accumulated notability on a character or item, derived from Chronicle events. |
| **Echo** | A hostile apparition of a real player's dead or Taken character, appearing in other players' expeditions. |
| **The Scale** | The in-game marketplace, run by the Assayers' Compact. |
| **Ossuary** | Lanternhold's memorial hall. It contains the **Ledger of the Fallen**. |
| **Reward Budget Factor (`m`)** | The global multiplier that keeps LD emission within the weekly budget. |
| **Favor** | The per-account weekly LD earning allowance at full reward rate. |
| **Proven** | Account status required for LD withdrawal to a wallet. |
| **Rules Engine** | The deterministic, engine-independent C# library that resolves all gameplay outcomes (`LunaDust.Rules`). |
