# Luna Dust — World and Cantos

> Labels: [/README.md](../README.md). This document defines the **structure** the narrative team works within: the world premise systems rely on, canon rules, content templates, and the Canto release model. **It intentionally does not contain the story.** The plot, cast, dialogue, questlines, reveals, music, and detailed worldbuilding are authored by the team.
> Earlier draft lore (timeline, factions, NPCs, region descriptions, a hidden truth) is archived in `archive/v1/WORLD_AND_LORE.md` as **non-canon inspiration** the team may use or discard.

---

## 1. Who creates what

| The docs define (structure) | The team creates (content) |
|-----------------------------|----------------------------|
| The world premise that systems depend on (§2) | The main story and every Canto's narrative |
| Canon rules and continuity process (§3) | The canon itself: history, truths, reveals |
| Templates: Canto, region, faction, NPC, enemy (§4–§5) | Characters, personalities, important NPCs, dialogue |
| How narrative plugs into systems (quests, events, barks, the Chronicle) | Questlines, cinematics, environmental storytelling |
| Audio states the game exposes (GDD §10) | Soundtrack, ambience, sound effects |
| Technical needs per Canto (TECHNICAL_ARCHITECTURE §4) | Final art direction, names, locations |

---

## 2. World premise [A: only what systems rely on]

Premises 1, 2, 6, and 7 restate CONFIRMED directions. Premises 3–5 are PROPOSED. These statements are load-bearing for the game's systems. The team may reframe them in fiction, but changing them changes the design:

1. **Dark fantasy setting shaped by a lunar catastrophe.** The cause and true nature are the team's central mystery.
2. **Luna Dust** is a real substance in the world. It is valuable, powerful, and connected to the catastrophe. It is also what people use as money (CONFIRMED: Dust is both lore substance and primary currency).
3. **Exposure to the Dust and the dark wears on the mind.** This justifies Stress and future corruption systems.
4. **Civilisation survives in a few lit places.** The Sanctuary hub is one of them. Beyond it lie ruins and wilds worth plundering.
5. **People go into the dark for Dust, relics, and answers**, organised as a company the player commands.
6. **Death is final, and the dead are remembered.** The world has a place and a custom for this (it gives the memorial system its meaning).
7. **Burning destroys.** Items lost in the dark are gone. The fiction should make burning meaningful, but *how* is the team's choice (e.g., a draft idea: burned Dust returns to the moon).

Candidate regions from the original concept (**not assigned to any Canto**): *Forgotten Catacombs* (introductory), *Hollow Forest*, *Bleeding Cathedral*, and *Lunar Abyss* (endgame-tier). Candidate faction *types*: a moon-worshipping faith, Dust merchants, researchers of corruption, an adventurers' organisation, a cult seeking to restore the lunar entity, and people who reject the Dust.

---

## 3. Canon and continuity rules [A] (D-32, decided 2026-11-26)

Episodic releases and a live World Director can easily produce contradictions. These rules prevent that.

### 3.1 Canon tiers

| Tier | What it is | Who decides | Can change? |
|------|-----------|-------------|-------------|
| **Core canon** | Foundational truths of the world (some may still be secret to players) | Narrative lead | Only by explicit team decision, recorded in the Canon Bible |
| **Canto canon** | What a released Canto establishes | Narrative team, at release | Can be expanded, reinterpreted, or revealed as a lie in-world. Not retconned silently. |
| **Live canon** | Outcomes of World Director events the team chooses to make canonical | Team, after an event concludes | Becomes Canto canon once referenced in a release |
| **Player history** | Individual companies' deeds, deaths, and Chronicles | Systems | Never canon. Recorded as *history* (memorials, records). |

### 3.2 Continuity practices
- **Canon Bible:** a team-owned living document listing core truths, what each Canto revealed, and open mysteries. It is the single reference for writers and the World Director. For Canto I it is the owner's Lore Bible, imported verbatim to [canon/LORE_BIBLE_CANTO_I.md](canon/LORE_BIBLE_CANTO_I.md). Rulings that change it are recorded as errata at its top, never as silent edits. The owner canonises (D-32).
- **Mystery ledger:** every major question has an entry: who knows the answer internally, when (which Canto) it is planned to be developed, and what has been shown so far. **Each Canto should develop at least one existing question and open at least one new one.**
- **Unreliable sources:** in-world texts may contradict each other. This gives future Cantos room to reinterpret without retconning.
- **Stable content IDs:** a released location, NPC, item, or enemy ID is never reused for something else (save compatibility, TECHNICAL_ARCHITECTURE §4).
- **Live events stay inside canon:** World Director events may only use established places and factions, or ones the team pre-approved for introduction (LIVE_OPERATIONS §3).

---

## 4. Content frameworks [B: templates the team fills in]

These templates define the *fields systems need*. Writers fill them with content.

### 4.1 Region template
| Field | Purpose |
|-------|---------|
| Name, narrative purpose, introducing Canto | Where it fits the story |
| Visual identity notes, palette subset | Art direction (team) |
| Difficulty tier, recommended level | Balancing |
| Signature mechanic (optional) | What the region teaches or tests |
| Room-chunk library + set pieces | Generation (GDD §5) |
| Enemy families, boss(es) | Combat content |
| Hazards, light/hunger rates | Exploration tuning |
| Rewards: material types, loot bands, LD range | Economy |
| World-state variables it exposes (e.g., threat level) | The World Director |
| Mysteries it carries | The Mystery ledger |

### 4.2 Faction template
| Field | Purpose |
|-------|---------|
| Name, beliefs, goals, internal tension | Narrative (team) |
| Relationship to the Dust | Thematic link |
| Relationships with other factions | Conflict source for events |
| Services offered at the Sanctuary (if any) | Systems hook |
| Standing track (if any): tiers and unlocks | Progression [B] |
| World Director hooks: operations it can launch, world-state variables it influences | Live events |
| Key NPCs (references to the NPC template) | — |

### 4.3 NPC / character template
For authored characters (not generated recruits): role, personality notes, voice reference, dialogue set (keyed to quest state and world state), quest hooks, mortality (can they die or leave? under which canon tier?), and portrait/sprite references. **Generated recruits** use the system hooks in GDD §7.2 (background tag, history line, Temperament-keyed barks).

### 4.4 Enemy template
Family, archetype (GDD §6.6), stats, skills, intents, fiction note, silhouette and readability requirements, the region and Canto that introduce it, and a drop table.

### 4.5 Quest template
Contract or questline step, its trigger (Canto, world state, standing, item), objective type (explore, defeat, recover, survey, escort), the dungeon/set piece used, dialogue hooks, rewards, and world-state effects. **Quests reuse the expedition system.** There is no separate quest gameplay engine.

---

## 5. The Canto model [A]

### 5.1 What a Canto is
A major narrative release that adds a defined slice of story and content on top of the same core game. The number of Cantos is not fixed. Each Canto ships as a **client update plus server content activation** (TECHNICAL_ARCHITECTURE §4). Earlier Cantos stay playable.

### 5.2 Canto planning template (one page per Canto)

| Field | Content |
|-------|---------|
| Narrative purpose | What this chapter is *for* in the overall story |
| Intended player experience | The emotional arc and what players should feel |
| New locations | Regions, set pieces, hub changes |
| New gameplay features | Only if the Canto needs them (each must name the pillar it serves) |
| New characters / factions | If any |
| Narrative questions | Introduced / developed / answered (Mystery ledger IDs) |
| Approximate scope | Playtime, rooms, enemies, bosses, items, lines of dialogue, music cues |
| Technical requirements | New rules-engine capabilities, new modifier types, new data types, server changes |
| Dependencies | On previous Cantos (canon, systems, save data) |
| Live hooks | World-state variables and event types this Canto adds for the World Director |
| Exit state | What the world looks like after this Canto (for the next one) |

### 5.3 Canto I framework (structure only; the story is the team's)

**D-37, decided by the owner 2026-11-26** (supersedes D-34; [CANTO_I_PRODUCTION_SPEC.md](CANTO_I_PRODUCTION_SPEC.md) §1 and §5). The delegated Owner revised C-10 to approximately 90 minutes for a normal human first playthrough on 2026-11-28 ICT. #115 supplies machine evidence and #306 measures human pacing before G2. [Owner revision](https://github.com/TronkIshere/Luna-Dust/issues/116#issuecomment-7233653777).

| Field | Framework |
|-------|-----------|
| Narrative purpose | Establish the world, its atmosphere, the Dust, the company, and the first mystery. End with a meaningful revelation or turn that makes players want Canto II. |
| Intended experience | Arrive → learn to survive → first losses → understand what's at stake → first major confrontation → a hook |
| Playtime | **Approximately 90 minutes** for a normal human first playthrough. Replayable expeditions can extend play. Human pacing evidence is due at #306. |
| Locations (D-37) | The prologue (Z0–Z5) and the Sanctuary (poor quarter and guild hall) + **two regions**: Ancient Ruins and Tidecaves |
| Gameplay | The full core loop: exploration, light, hunger, combat, stress with Breaks, Last Breath, permadeath, extraction, item loss. A tutorial woven into the first expedition. |
| Cast (D-37, D-41) | **5 playable classes**. Julian, Alice and the Sanctuary NPCs. 4–5 enemy types and 2 two-rank bosses per region. |
| Items (D-37) | 20–25 items in the first stage (Common–Rare plus story items), each with EN/VI lore text. LD as an in-game currency only. |
| Narrative questions | At least one central question opened. At least one partly answered by the boss/ending. |
| Technical requirements | The authoritative rules layer, Canto content pack structure, accounts, Java backend persistence, server-authoritative outcomes (per ADR-01), basic memorial, World Director *foundation* (server-delivered modifiers; LIVE_OPERATIONS §7) |
| Dependencies | None (first release) |
| Live hooks | At least one regional world-state variable and a few modifier types usable after launch |
| Exit state | Defined by the team, and recorded in the Canon Bible before Canto II planning begins |

**Canto I planning page:** [docs/canon/CANTO_I_PLAN.md](canon/CANTO_I_PLAN.md) (#103 `P6-NAR-01`) fills every field above, confirms or renames the working roster and carries the beat list, mystery ledger and visual cards.

### 5.4 Future Cantos
Each gets a §5.2 page when planning starts. Not before. The candidate regions and factions in §2 are a pool, not a plan. A Canto may also *deepen* existing places (new depths, changed states) rather than add new ones.
