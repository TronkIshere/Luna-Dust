> **ARCHIVED — superseded on 2026-11-20 by the compact documentation set (see /README.md). Non-authoritative draft material, kept only as optional reference. Nothing here is canon or an approved requirement.**

# Luna Dust — Game Design Document

> Labels, glossary, and the list of CONFIRMED decisions: [README.md](README.md). All numbers are **provisional**.
> Detailed systems live in companion documents. This GDD defines the game as a whole and links to them rather than duplicating them.

---

## 0. Executive summary

**Luna Dust** is a dark fantasy, turn-based tactical RPG about leading a company of expendable, and then not-so-expendable, adventurers into ruins beneath a broken moon. The player runs the company from **Lanternhold**, the last lit town on the rim of the **Lunar Abyss**. From there they send parties of up to four on **expeditions** into four regions: the Forgotten Catacombs, the Hollow Forest, the Bleeding Cathedral, and the Lunar Abyss.

**The core loop:** prepare in Lanternhold → embark → explore top-down, semi-procedural dungeons where light, food, and sanity run down → fight position-based turn-based battles → decide when to **extract** → live with the consequences. Characters die permanently (C-1). Their equipped gear can be destroyed forever (C-3). Their minds fray under **Stress**, breaking into Afflictions shaped by a hidden **Temperament**, and over many expeditions they accumulate **Moonmark**, a corruption that grants power until it takes them.

**What makes it distinct:** the Two Lights (warm fire vs. corrupting Dustlight), Temperament-based breaks, an interface that becomes unreliable when the viewing character's mind does, item and character **Chronicles** that turn history into value, and an asynchronous shared world where the fallen leave journals and Echoes in other players' dungeons.

**The economy:** **Luna Dust (LD)** is the single primary currency (C-2). It is earned mainly by completing and extracting from expeditions, and spent on recruitment, supplies, recovery, crafting, and services. A daily **Company Stipend** is paid in non-transferable **Bound Dust**, so free and returning players can always field a party without inflating the tradable supply. An optional blockchain layer (Solana proposed) lets players **inscribe** veteran characters and rare items as NFTs, trade them on **The Scale**, and hold LD on-chain. Burns are real on-chain operations. The game is designed to be complete and enjoyable with that layer ignored.

**Architecture:** a Godot (.NET) client presents. A deterministic C# **Rules Engine**, shared by the client and an ASP.NET Core backend, decides every outcome on the server. PostgreSQL is the source of truth. A small, isolated TypeScript chain service handles Solana. Expedition RNG is commit-reveal seeded and replay-verifiable.

**Plan:** prove the fun offline first (Phase 1), build the full game loop (Phase 2), move authority to the server (Phase 3), integrate blockchain on devnet only (Phase 4), simulate and closed-test the economy (Phase 5), and consider mainnet only after explicit gameplay, security, economy, and legal gates (Phase 6). **Launching a token is a decision, not an assumption** (Gate G4).

**Recommended MVP (end of Phase 2A, the closed alpha):** two regions (Catacombs, Hollow Forest), four classes, stress with Temperament breaks, light and food, extraction rules, permadeath with the Ossuary, unsealed items with loss and burn rules, Lanternhold with five buildings, and no blockchain. See [ROADMAP.md](ROADMAP.md).

---

## 1. Document map

| Topic | Where |
|-------|-------|
| Vision, pillars, principles | [GAME_VISION.md](GAME_VISION.md) |
| World, factions, regions, enemies (narrative) | [WORLD_AND_LORE.md](WORLD_AND_LORE.md) |
| Attributes, formulas, classes, skills, stress, combat, AI, bosses | [CHARACTER_AND_COMBAT_SYSTEMS.md](CHARACTER_AND_COMBAT_SYSTEMS.md) |
| Items, rarity, crafting, provenance, loss, burning, NFT representation | [ITEMS_AND_EQUIPMENT.md](ITEMS_AND_EQUIPMENT.md) |
| Currencies, Stipend, emissions, sinks, supply, marketplace | [ECONOMY_AND_TOKENOMICS.md](ECONOMY_AND_TOKENOMICS.md) |
| Art and audio direction | [ART_AND_AUDIO_DIRECTION.md](ART_AND_AUDIO_DIRECTION.md) |
| Architecture, data, APIs, chain, security | [TECHNICAL_ARCHITECTURE.md](TECHNICAL_ARCHITECTURE.md) |
| Tuning targets and analytics | [BALANCING_AND_ANALYTICS.md](BALANCING_AND_ANALYTICS.md) |
| Phases and gates | [ROADMAP.md](ROADMAP.md) |
| Open questions and decision log | [OPEN_QUESTIONS_AND_DECISIONS.md](OPEN_QUESTIONS_AND_DECISIONS.md) |

---

## 2. Core gameplay loop (PROPOSED)

```mermaid
flowchart TD
    subgraph LH[Lanternhold]
        R[Recruit] --> M[Manage roster<br/>stress, injuries, Moonmark]
        M --> EQ[Equip / craft / buy]
        EQ --> C[Choose contract]
    end
    C --> P[Expedition prep<br/>party of ≤4, ranks, supplies]
    P --> EMB[Embark<br/>assets LOCKED]
    EMB --> X[Explore rooms<br/>light ↓ food ↓ stress ↑]
    X --> EV{Room content}
    EV -->|enemies| CB[Turn-based combat]
    EV -->|event / trap / loot| X
    EV -->|Safe Room| V[Vigil]
    V --> X
    CB -->|win| X
    CB -->|retreat| X
    CB -->|party wipe| WIPE[Wipe]
    X --> D{Extract?}
    D -->|reach Extraction Point| EXT[Extraction]
    D -->|Desperate Retreat| DR[Retreat: forfeit unsecured loot]
    D -->|continue| X
    EXT --> S[Expedition Settlement]
    DR --> S
    WIPE --> S
    S --> W[Week passes<br/>recovery, events, Ledger]
    W --> R
```

### 2.1 Session shapes

| Session | Length | Content |
|---------|--------|---------|
| Short | 20–35 min | Settlement chores + one Short contract (8–12 rooms) |
| Standard | 45–75 min | Settlement + one Medium contract (13–18 rooms, one Vigil) |
| Long | 90+ min | Long contract (19–25 rooms, two Vigils, boss) |

An expedition can be **suspended and resumed** at any room transition (server-held state, Tech §8). Players never need to finish in one sitting.

---

## 3. Lanternhold — the hub (PROPOSED)

Lanternhold is a ruined frontier town that the Captain slowly restores. It is the safe space: nothing here can kill a character. Death risk exists only in expeditions.

### 3.1 Settlement time: Weeks

- **One Week passes each time the player completes an expedition** (any outcome). Real time does not advance the settlement.
- Recovery, building projects, recruit rotation, and settlement events tick per Week.
- **Why:** time becomes a resource the player spends by playing, not by waiting. Nobody is punished for logging off. LD can never buy time skips (REJECTED: "pay to finish recovery now").

### 3.2 Buildings

| Building | Faction | Function | MVP? |
|----------|---------|----------|------|
| **Muster Hall** | Lantern Company | Recruit pool (rotates weekly), roster cap, dismissal | Yes |
| **Chapel of Tears** | Weeping Choir | Stress recovery (prayer, penance) | Yes |
| **The Drowned Lantern** (tavern) | none | Stress recovery (drink, company), rumours (quest hooks) | Yes |
| **Surgeon's Hall** | Collegium | Injury treatment, Scar treatment, Moonmark diagnosis | Yes |
| **Forge & Bench** | Lantern Company | Crafting, salvage, upgrades | Yes |
| **Provisioner** | Assayers' Compact | Supplies shop | Yes |
| **Ossuary** | none | Memorial hall, Ledger of the Fallen, epitaphs | Yes (basic) |
| **Collegium Annex** | Collegium | Relic identification, Codex, research unlocks | Phase 2 |
| **The Scale** | Assayers' Compact | Marketplace | Phase 4 |
| **Unlit Hearth** (outside walls) | The Unlit | Moonmark purification | Phase 2 |
| **Watchtower** | Lantern Company | Scouting: reveals contract modifiers, Moon Phase forecast | Phase 2 |

Buildings upgrade with **materials + LD + Weeks** (construction takes time). Upgrades add *capacity and options* (more recovery slots, better recruit pool, more recipes), **not raw combat stats**. This keeps long-term progression from trivialising danger (§10.3).

### 3.3 Roster

- Roster cap: 8 at start, expandable to 20 (Muster Hall).
- Characters in Lanternhold have one status per Week: Available, Recovering (in a building), Injured, or Absent (event).
- Characters **not** on an expedition and not in a service recover **−5 stress per Week** passively. This is a deliberately small figure, so that services still matter.
- Dismissing a character is permanent. They leave with a farewell line and are recorded in the Ledger as *Departed* (not dead).

### 3.4 Recruitment

- The Muster Hall offers 3–6 recruits per Week (by upgrade level).
- **At least two recruits per Week are free "Wayfarers"** (lower attribute rolls, no rare traits). A broke company can always field a party (new-player and setback protection).
- Paid recruits cost LD (or Bound Dust) based on generated quality. See Economy §5.
- Recruit cards show class, visible traits, attributes, and backstory. **Temperament and hidden traits are not shown.** They are learned through play or revealed by Collegium research.

---

## 4. Expedition preparation (PROPOSED)

### 4.1 Contracts

Expeditions are taken as **contracts** from the Lantern Company board. Each contract specifies region, length, objective, modifiers, and a **reward preview locked at Embark** (Economy §6.3).

| Contract type | Objective | Notes |
|---------------|-----------|-------|
| **Delve** | Explore ≥ N% of rooms and extract | Baseline. Rewards scale with exploration. |
| **Purge** | Defeat the region boss or a mini-boss and extract | Sealed boss room flagged in advance |
| **Recover** | Find a specific object or person (often a lost NPC or a previous expedition's remains) and extract with it | Narrative carrier |
| **Survey** | Locate X hidden rooms or landmarks | Rewards WIS/INT parties, Codex progress |
| **Faction contract** | Faction-specific objectives (relic return, purification, sabotage) | Grants Standing (§11) |
| **The Night's Contract** (daily) | Shared-seed dungeon for all players that day | §13 |

### 4.2 Party

- Up to **4 characters** in ranks 1 (front) to 4 (back). Rank order matters for skills (Combat §5).
- Up to 4 is a maximum. Smaller parties are allowed but take extra stress from Isolation (−1 member: +10% stress taken; −2: +25%).

### 4.3 Supplies

A party pack has **16 slots** (provisional). Supplies and loot compete for the same slots. This is the core greed tension.

| Supply | Use | Stack | Price (LD, provisional) |
|--------|-----|-------|-------------------------|
| Lantern Oil | +25 light | 4 | 2 |
| Rations | Hunger checks, Vigil | 4 | 2 |
| Bandages | Cure Bleed, small heal | 4 | 2 |
| Herb Poultice | Cure Blight, small heal | 4 | 3 |
| Pick & Shovel | Clear obstacles, dig caches | 2 | 4 |
| Holy Water | Ward a room / cleanse curse effects (Cathedral) | 3 | 5 |
| Skeleton Key | Open locked chests and doors without a check | 2 | 6 |
| **Dust Candle** | Dustlight (§5.3) | 2 | crafted (8 LD + materials) |

Region screens show **recommended supplies**. Prices vary slightly by Moon Phase and Provisioner upgrade.

### 4.4 Risk indicators (shown before Embark)

| Indicator | Example |
|-----------|---------|
| Region tier and contract length | Hollow Forest · Medium |
| Threat level (1–5 skulls) vs. party power | ☠☠☠ — "Your company is under-prepared" |
| Known enemy families | Hollows, Mothkin, Rootwives |
| Environmental threats | Spore Bloom (Blight), Shifting Paths |
| Moon Phase effect | *Gibbous*: +15% reward, +1 ambush chance tier |
| Boss present / sealed rooms | Purge: The Antlered Mother (sealed) |
| Extraction points | 1 guaranteed (entry) + 1–2 Ascents |
| Reward preview | LD range, material types, loot quality band |

**Fairness rule:** the game never hides the existence of a boss or a sealed room from the preview. It may hide *details*.

### 4.5 Embark

On Embark:
1. The server validates the party, gear, and supplies against ownership and availability.
2. All committed characters and items transition **AVAILABLE → LOCKED_IN_EXPEDITION** (for sealed assets, after an on-chain freeze is confirmed; Tech §10).
3. Supply costs are debited (Bound Dust first, then LD).
4. The expedition seed commitment is created (Tech §9).
5. The reward preview is locked.

Embark is **irreversible**. There is no refund for cancelling after Embark. You can Desperate Retreat in room 1 (supplies consumed, no rewards).

---

## 5. Dungeon exploration (PROPOSED)

### 5.1 Presentation and movement

- Exploration is **real-time top-down movement** through hand-authored rooms connected into a procedural graph (§6). The party is shown as the leader sprite with followers trailing.
- Movement within a room is free. **Time costs (light, hunger, stress) are charged per room transition**, not per tile, so there is no punishment for careful looking. Real-time movement never causes death by reflexes. All danger resolves through turn-based systems.
- Interaction: examine, search, loot, use supply, use a class field skill (e.g., Rogue disarms, Lamplighter re-lights a brazier).

### 5.2 Encounters

- Enemies are **visible** in rooms (roaming or stationary), except Ambushers, who are hidden until triggered or Sensed.
- **Detection:** each enemy group has a sight cone and radius scaled by light level (bright light = you see further *and are seen further*).
- Contact from behind or while undetected → **Advantage** (party acts first in round 1). Being spotted first or triggering an ambush → **Surprised** (enemies act first, party ranks may be shuffled).
- Some groups can be **avoided** by routing around them. Avoidance is a valid strategy, but rooms with unavoidable guardians gate key loot and objectives.

### 5.3 Light — the Two Lights

The lantern holds **Light 0–100**, decreasing per room transition (−6 per room, provisional) and through certain events.

| Light state | Range | Effects (provisional) |
|-------------|-------|-----------------------|
| **Bright** | 76–100 | Enemy intents fully shown, party detection radius large, ambush chance low. Loot quality −1 band. |
| **Dim** | 51–75 | Neutral |
| **Dark** | 26–50 | Party ACC −5, party crit +3. Enemy surprise chance up. Stress +2 per room. Hidden caches more common. |
| **Pitch** | 0–25 | Party ACC −10, crit +6. Stress +4 per room. Haunting events. In the Catacombs the Restless Dead rise. Best loot bands. |

**Dustlight** (burning a Dust Candle, 4 rooms): a cold silver light that ignores the lantern state. It reveals hidden rooms, Ambushers, and true enemy intents (it overrides hallucination). However, it adds **+2 Moonmark per room** to every party member and draws *lunar* enemies. In the Lunar Abyss the roles invert: firelight attracts the Moonborn, and Dustlight is the safer light. Darkness is a **choice with upside**, not a pure penalty. This is the "Two Lights" identity in mechanics.

### 5.4 Hunger

- A **Hunger Check** occurs every 6 room transitions (provisional): the party consumes 1 Ration per 2 members (rounded up).
- Missing a ration: every member takes **+12 stress and 10% max HP damage** and gains *Starving* (−5 ACC) until fed.
- The Hollow Forest allows **foraging** (WIS check) and **hunting** (an optional combat with wildlife) to obtain food: a renewable but risky source.

### 5.5 Room contents (per room, weighted by region template)

| Content | Typical weight | Notes |
|---------|----------------|-------|
| Empty / atmosphere | 25% | Environmental storytelling. Never truly "empty". |
| Combat | 30% | Visible group, possible avoidance |
| Curio (searchable object) | 20% | Risk/reward interactions (§5.6) |
| Trap | 8% | Detected by Sense (WIS) before triggering, disarmed by DEX |
| Event | 10% | Authored narrative events with choices |
| Treasure | 4% | Often guarded or locked |
| Safe Room | 1–2 per Medium+ contract | Vigil allowed |
| Hidden room | Placed, not rolled | Requires Sense / Dustlight / a key item |

### 5.6 Curios and checks

Curios (altars, corpses, chests, strange growths, journals) offer choices: *search, use item, leave, or a class-specific option*. Checks use the exploration formula (Character §2.3): `chance = clamp(50 + 4×(ATTR−10) + mods, 5, 95)`.

Using the *right supply* on a curio (Holy Water on a profane altar, Bandage on a dying stranger) turns a gamble into a guaranteed good outcome. This rewards preparation and knowledge, and feeds the Codex.

### 5.7 Expedition Records (real players' dead) — PROPOSED, Phase 3+

When a character dies, the server generates a short **expedition record** from their Chronicle (name, class, last room, cause of death, a few log lines). Other players in the same region may find it on a corpse curio ("*Journal of Maren Ashby, Rogue. Day 2. The light is nearly gone and Thom will not stop laughing...*"). Reading it grants a small Codex hint about that room type, and may let the reader recover a **memento** (a no-power keepsake) to place in their own Ossuary. Text is auto-generated from templates, with no free text, so no moderation burden.

### 5.8 Vigil (camping)

- Allowed in Safe Rooms only, at most once per Safe Room.
- Costs 2 Rations (party of 4) and passes 1 hunger cycle.
- Grants **12 Vigil Points**. Each class has 3–4 camp skills costing 2–5 points (heal, stress relief, buffs for the next 3 rooms, cure Scars-in-progress, "keep watch").
- **Night Watch:** after the Vigil, a watch roll (affected by "keep watch" skills and light) may trigger a night event: an ambush, a nightmare (stress), a visitor (merchant or ghost), or nothing.
- Camp skills also deepen **Bonds** between characters (§10.4).

---

## 6. Dungeon generation (PROPOSED)

**Goal:** expeditions vary, but every room feels hand-made.

### 6.1 Structure

1. **Region Template** (authored): room-chunk library, enemy tables, event tables, light/hunger rates, special mechanic, boss pool.
2. **Graph generation** (procedural, seeded): build a room graph with
   - a **Spine** from Entry to Objective (length set by contract);
   - **Branches** (dead ends with rewards) and **Loops** (alternate routes back);
   - **Locks and keys** (a key on a branch opens a shortcut or treasure);
   - **Extraction Points**: Entry is always one. 1–2 *Ascents* are placed at ≥50% spine depth;
   - **Hidden rooms**: attached to rooms with a "seam" tag, revealed by Sense, Dustlight, or a key item.
3. **Room filling**: each graph node gets an authored **room chunk** (a 20×12-tile to 40×24-tile pixel map with prop sockets) whose tags match the node type, then content rolls (§5.5) dressed by prop sockets.
4. **Set pieces**: each region has 6–12 unique authored set-piece rooms (a hanged grove, a drowned choir loft) that the generator places at most once per expedition, with a rarity weight. Set pieces carry most environmental storytelling.

### 6.2 Generation guarantees (invariants tested in CI)

- Objective reachable from Entry with no required key behind the objective.
- At least one Extraction Point reachable from any room without passing through a sealed boss room.
- A Safe Room exists for Medium+ contracts before 60% spine depth.
- Hidden rooms are never on the critical path.
- Same seed + same contract → identical dungeon (determinism).

### 6.3 Region mechanics (summary; narrative detail in World §5)

| Region | Tier | Signature mechanic | Teaches |
|--------|------|-------------------|---------|
| Forgotten Catacombs | 1 | **Restless Dead**: corpses on the floor rise as enemies in Pitch light or if left unblessed | Light, stress basics, extraction |
| Hollow Forest | 2 | **Shifting Paths**: the room graph re-links once mid-expedition (the map becomes partly unreliable). Foraging and hunting. | Food economy, map reading, adaptability |
| Bleeding Cathedral | 3 | **The Bell**: every 4 rooms the bell tolls. Frozen Congregation enemies wake and rooms change state. Praying grants blessings but raises *Attention*. | Tempo, risk timing, faith/curse trade-offs |
| Lunar Abyss | 4 | **Descent**: layered depths, with Ascents getting rarer by depth. Moonmark accumulates per room. Light inverts (§5.3). *Dream rooms* make hallucinations real. | Mastery of everything |

---

## 7. Combat (summary)

Full rules in [CHARACTER_AND_COMBAT_SYSTEMS.md](CHARACTER_AND_COMBAT_SYSTEMS.md) §5–§8.

- Turn-based, 4 party ranks vs. 4 enemy ranks. Initiative each round from Speed + roll.
- Skills have usable ranks, target ranks, accuracy, damage, effects, and cooldowns.
- Damage to HP and **stress damage** are parallel threats. Light modifies accuracy and crits.
- 0 HP → **Last Breath**. Further harm → Deathblow check. Fail → death.
- Enemy intents are telegraphed (unless the viewing character is Haunted or Paranoid, in which case the UI signals unreliability).
- **Retreat** is available outside sealed rooms, and can fail.

---

## 8. Extraction, failure, and edge cases (PROPOSED rule set)

**Principle:** outcomes are deterministic, server-decided, and settled exactly once. Item-specific consequences are in [ITEMS_AND_EQUIPMENT.md §8](ITEMS_AND_EQUIPMENT.md).

### 8.1 Ways an expedition ends

| Ending | Trigger | Survivors | Unsecured loot | Equipped items of survivors | Fallen items (of dead) | LD reward | Supplies |
|--------|---------|-----------|----------------|-----------------------------|------------------------|-----------|----------|
| **Extraction (complete)** | Use an Extraction Point with the objective done | Return | Secured | Safe | Burned unless recovered into the pack (Items §8) | Full contract reward × modifiers | Unused returned |
| **Extraction (incomplete)** | Use an Extraction Point without the objective done | Return | Secured | Safe | As above | Partial: exploration share only (Economy §6.3) | Unused returned |
| **Desperate Retreat** | Leave from any non-combat room | Return, +15 stress each | **Forfeited** (left behind; not burned, it never existed as owned) | Safe | Burned | None | Unused returned |
| **Party wipe** | All members dead or Taken | None | Destroyed | n/a | Burned (all) | None | Lost |

### 8.2 Edge cases

| Case | Rule |
|------|------|
| **Death during combat, party wins** | Fallen gear can be recovered after combat (Items §8). |
| **Death during combat, party retreats** | No recovery. Fallen gear is burned at settlement. |
| **Character Taken by Moonmark** | Taken at the end of the expedition (or immediately in the Abyss). Treated as dead for item rules. Status `TAKEN`. |
| **Client disconnect** | The expedition **pauses** server-side at the last committed action. Nothing advances without player input. There is no timeout death. On reconnect, the player resumes in the same state. |
| **Abandon from menu during combat** | Not allowed. The only exits from combat are victory, Retreat (normal success roll), or wipe. |
| **Abandon from menu outside combat** | = Desperate Retreat. |
| **Player never returns** | Expedition stays suspended; assets stay locked. After **30 days** (provisional), an automatic Desperate Retreat is offered on the next login, never applied silently. A support path exists to force-resolve after 90 days for chain-locked assets. OQ-14. |
| **Server crash mid-action** | Actions are atomic. A crash before commit means the action never happened. After commit it is persisted. The RNG is seeded per action index, so a retry produces an identical result (no reroll by crash). |
| **Duplicate request / replay** | Every action carries `(expedition_id, seq)`. Duplicates return the original result. Stale `seq` is rejected (Tech §8.3). |
| **Settlement failure** | Settlement is an idempotent job keyed by `expedition_id`. Partial completion resumes. Chain operations retry via the outbox. The game outcome is final in the DB before chain execution (Tech §10.6). |
| **Asset ownership changed mid-expedition** | Impossible for sealed assets: they are frozen on-chain at Embark. If the chain freeze is not confirmed, Embark fails. |

### 8.3 Extraction Points

- **Entry** is always available.
- **Ascents** (rope, ladder, a collapsed well) are placed by the generator. Some are *single-use* or *fragile* (a STR check, or one use).
- Using an Extraction Point requires the room to be **clear of enemies** and takes one *Hold* action. In Tier 3–4 regions there is a chance of a final **Pursuit** encounter (escape-or-fight) when extracting from deep rooms.
- The Lamplighter's *Signal Flare* (camp skill) can convert a Safe Room into a one-time Extraction Point. This is a build choice that trades combat power for safety.

---

## 9. Death, memory, and legacy (PROPOSED)

C-1 is absolute: **no resurrection, no paid revival, no admin restoration** (except reversing a verified server bug, which is logged publicly; see Tech §9.2).

### 9.1 What happens when a character dies

1. Status becomes `DEAD` (or `TAKEN`). The character is removed from the playable roster at Settlement.
2. A **Death Record** is written: date, expedition, region, room, cause (killing blow source), last words (template), companions present, and Chronicle summary.
3. If sealed, the NFT is **not burned**. Its on-chain attributes are updated to `status: DEAD` with the death date and location. The token becomes a permanent record (Items §10).
4. The character enters the **Ledger of the Fallen** in the Ossuary.
5. Surviving witnesses take stress and may gain a Scar or a Bond effect ("Swore to avenge Maren").

### 9.2 The Ossuary and the Ledger

- Every dead character gets a **plaque**: portrait, class, level, expeditions survived, kills, notable Chronicle lines, cause of death, and an **epitaph** the player picks from templates plus a short constrained custom line (profanity-filtered, ≤60 chars; OQ-17).
- The global **Ledger of the Fallen** (Phase 3+) lists notable deaths across all players: highest-Renown deaths, first deaths in new content, last stands.
- **Mementos** (from §5.7 or a character's own belongings) can be placed in the Ossuary. They are purely decorative and are account-bound.

### 9.3 Legacy (avoiding exploitable death)

Death must not be a resource. Rules:

- **Legacy is account-bound, never attached to the dead character's NFT.** A dead character's token confers no gameplay power to any holder.
- When a character with ≥5 expeditions dies, the Company gains a **Remembrance**: a small, non-stacking *narrative* benefit for the next Week (e.g., the Muster Hall offers one recruit inspired by them: "*came because they heard of Maren*"). This has no stat power, only a story hook.
- **Bloodlines** (DEFERRED, Phase 6+): recruits related to the fallen, inheriting a cosmetic and one trait. Deferred because of farming risk; needs analysis.

---

## 10. Progression (PROPOSED)

The guiding constraint: **progression adds options and knowledge, not overwhelming power.** A veteran should be roughly 1.5–1.8× as effective as a fresh recruit, not 5×. See Balancing §2.

| Layer | Bound to | What grows | Danger-preserving cap |
|-------|----------|-----------|-----------------------|
| Character | Character (travels with NFT) | Level 1–8, skill ranks, 3 attribute points, traits, Scars, Bonds, Renown, Chronicle | Level cap 8. Attribute gains +3 total. |
| Company (account) | Account | Company Renown (unlocks regions/contracts), Codex, Favor rate, roster cap | Unlocks *access*, never stats |
| Settlement | Account | Buildings, recruit quality, service slots, recipes | Capacity and options only |
| Faction | Account | Standing per faction → services, recipes, questlines | Mutually exclusive branches |
| Cosmetic | Account (some sealable) | Banners, Ossuary decor, lantern skins, epitaph frames | Zero power |

### 10.1 Region access is account-gated

A purchased level-8 veteran cannot take a new account into the Lunar Abyss. Regions unlock by **Company Renown** (earned by completing contracts). This prevents buying past the learning curve and protects new players from economic shortcuts that would get them killed.

### 10.2 Traded veterans: the "Stranger" rule

A character acquired through trade arrives with **Stranger** (2 expeditions): no Bonds, +10% stress taken, and camp skills restore 25% less. **Why:** this preserves the meaning of history ("they don't know your company yet") and dampens buy-to-win without blocking trade. (PROPOSED, OQ-09.)

### 10.3 Keeping danger alive over time

- Region difficulty does not scale down as the company grows.
- Higher-tier regions demand mastery, not just numbers.
- Seasonal **Waning modifiers** (Balancing §4) keep veterans challenged.
- Power is bounded (level cap, small attribute gains, item power budget; Items §3).

### 10.4 Bonds (PROPOSED, Phase 2)

- Pairs of characters develop **Bond** values (−100 to +100) from shared events: Vigil skills, saving each other, witnessing breaks, or squabbling Afflictions.
- Thresholds create relationships: **Trust** (+50: guard each other, stress relief when adjacent), **Rivalry** (−50: compete for kills, +dmg, stress spikes when the rival outperforms them).
- When a bonded character dies, the partner takes +25 extra stress and gains a permanent memorial trait (a Scar or *Vow*).
- Bonds are a primary engine of **attachment** (P4). They make *pairs* of characters valuable together, a story neither the market nor a stat sheet can buy.

---

## 11. Factions, quests, and reputation (PROPOSED)

Narrative detail in [WORLD_AND_LORE.md §4](WORLD_AND_LORE.md).

### 11.1 Standing

Per faction: **Hostile (−2) · Distrusted (−1) · Neutral (0) · Known (1) · Trusted (2) · Sworn (3)**, with numeric Standing 0–1000 per tier band.

| Faction | Services unlocked by Standing | Conflicts with |
|---------|------------------------------|----------------|
| Weeping Choir | Chapel slots, blessings, Penitent recruits, Holy Water recipes | Collegium (heresy), Midwives |
| Assayers' Compact | Provisioner discounts, The Scale fee tiers, vault slots, Inscription | The Unlit |
| Lantern Company | Recruit quality, contract variety, roster cap | none (home faction) |
| Collegium of the Tether | Relic identification, Dustreader recruits, Moonmark treatments, Codex research | Weeping Choir |
| The Unlit | Purification, foraging lore, Unlit recruits (Phase 3+ class), fire-based gear | Assayers' Compact, Midwives |
| Midwives of the Second Moon | Forbidden recipes, Moonmark mutations, the "Dawning" ending path | Everyone (hidden faction) |

Faction contracts **affect each other**. A Collegium contract to retrieve a Cathedral relic lowers Choir Standing. Players cannot max everyone, which forces identity choices.

### 11.2 Quest structure

- **Contracts** (repeatable, procedural) are the backbone (§4.1).
- **Questlines** (authored, 5–8 steps per faction) unlock at Standing thresholds and deliver the main mysteries. Steps are *contract variants* with authored set pieces, so they reuse the expedition system rather than requiring separate content tech.
- **Main mystery arc** (World §7): revealed through four region bosses plus faction questlines, ending in branching resolutions in the Abyss.
- **Rumours** (Tavern): short hooks pointing to hidden rooms and set pieces. These drive curiosity (P5).

---

## 12. Narrative delivery (PROPOSED)

| Channel | Use |
|---------|-----|
| Environmental storytelling | Primary: props, corpses, room set pieces, inscriptions, blood trails |
| Readable documents | Short (≤120 words). Journals, ledgers, sermons, lab notes. Collected into the Codex. |
| NPC dialogue in Lanternhold | Faction voice, questlines, changes over time (NPCs age, sicken, die) |
| Character barks | Stress-tier and Affliction barks, Bond banter, Temperament-flavoured lines |
| Boss encounters | Each boss reveals one major truth |
| Codex | Aggregates knowledge. Entries have *contradicting sources* to encourage interpretation. |

**Rule:** no lore dump longer than 120 words anywhere in the game.

---

## 13. Live rhythm: daily, weekly, seasonal (PROPOSED)

Design target: *a reason to come back, never a penalty for staying away.*

| Cadence | Feature | Purpose | Anti-FOMO safeguard |
|---------|---------|---------|---------------------|
| Real lunar cycle (~29.5 days) | **Moon Phase**: global modifier (New Moon: darker, more hidden rooms; Full Moon: more Dust, more lunar enemies) | World feels alive and in sync | Cycles repeat monthly. Nothing is exclusive. |
| Daily | **The Night's Contract**: one shared-seed dungeon. Leaderboard by depth/extraction. Shared Ledger of who died in it. | Social comparison, shared stories | Small rewards. One attempt per day, and it does not bank. |
| Daily | **Company Stipend** (Bound Dust) | Free players can always play | Banks up to 3 days. Requires play, not login. |
| Daily | **Rotating Provisioner stock / Tavern rumour** | Freshness | Not time-limited power |
| Weekly | **Deep Contract**: hard, long, unique modifier, better loot band | Goal for engaged players | Available all week |
| Weekly | **Favor reset** (Economy §6.4) | Emission control | Rested Favor carries over (up to 2 weeks) |
| Season (~10–12 weeks) | **Waning**: a seasonal world arc with a new set piece, a new questline chapter, Moon Ledger shifts, cosmetic rewards | Content cadence | Seasonal *cosmetics* only. Power items return in later seasons. |

---

## 14. Multiplayer and social (PROPOSED roadmap)

| Mode | Recommendation | Phase |
|------|---------------|-------|
| Single-player with online account | **Launch mode** | 3 |
| Asynchronous shared world (Ledger, Expedition Records, Echoes, Night's Contract, provenance) | **Core social layer**: high story value, low netcode cost | 3–4 |
| Shared marketplace | With the chain layer | 4–5 |
| Public profiles (company page, Ossuary, Chronicles) | Yes | 3 |
| Guilds ("Lodges") | Shared Ossuary wall, lodge contracts, chat | DEFERRED to 6 |
| Co-op expeditions (two Captains, two characters each) | DEFERRED to 6+. Turn-based co-op is feasible but doubles UX and settlement complexity. | 6+ |
| Competitive PvP | **REJECTED.** Undermines permadeath fairness, attracts optimisation-only play, and conflicts with "wealthy players must not dominate". | — |

### 14.1 Echoes (PROPOSED, Phase 4+)

- When a character with Renown ≥ threshold dies or is Taken, they may become an **Echo**: a hostile apparition built from their class, skills, and a stat template (*not* their gear's power), appearing rarely in other players' expeditions in the region where they fell.
- The Echo bears their name and epitaph. Defeating it yields a memento and adds a line to the *original owner's* Ossuary plaque ("*Laid to rest by the Captain of Ninth Lantern*").
- Opt-out per character (some players will not want this).
- Risk: griefing via names. Mitigation: names pass the same filter as character naming, and Echoes are only made from characters that had Renown.

---

## 15. New system proposals (evaluation summary)

Requested by brief §21. Each is evaluated on purpose, mechanics, interactions, complexity, risks, and placement. Details are in the linked sections.

| # | System | Why it's needed | How it works | Interactions | Complexity | Risks | Placement |
|---|--------|----------------|--------------|--------------|-----------|-------|-----------|
| N1 | **Temperament breaks** (Fight/Flight/Freeze/Fawn) | Makes breaks characterful and learnable. Differentiates from DD's flat roll. | Hidden per-character type determines Affliction pool (Char §7) | Traits, Bonds, Collegium reveal | Medium | Too predictable once known → two Afflictions per type, selected by stress source | **MVP** |
| N2 | **Unreliable Interface** | Brings psychological horror to the player | Haunted/Paranoid viewers see distorted intents/HP, with a visible "fractured frame" signal (Char §7.5) | Dustlight and *Lucid* clarity counter it | Medium | Feels unfair → always signalled, never on lethal-certainty info | **MVP (2 effects)** |
| N3 | **Two Lights / Dustlight** | Ties the currency's lore to moment-to-moment play | §5.3 | Moonmark, Abyss inversion, Dust Candle sink | Low | Dustlight dominance → Moonmark cost | **MVP (lantern)**, Dustlight Phase 2 |
| N4 | **Moonmark** | A long-term risk/reward axis. Makes "powerful but unstable" characters real. | Persistent 0–100. Mutations at 50/75. Taken at 100 (Char §7.7). | Dustreader, cursed relics, Unlit purification | Medium | Another meter to track → shown only when > 0 | Phase 2 |
| N5 | **Chronicle + Renown** | Value from history, not scarcity (P4, P6) | Auto-logged notable events on characters and items (Items §9) | Provenance, Echoes, Ledger, marketplace inspection | Medium | Log bloat → curated event types | **MVP (basic log)** |
| N6 | **Fallen gear recovery** | Makes C-3 dramatic rather than purely punitive | Survivors may recover a dead ally's gear after a won fight, at a cost (Items §8) | Pack slots, Vigil, stress | Low | Reduces burn rate → tune by cost | **MVP** |
| N7 | **Bound Dust Stipend** | Free play without inflating tradable supply | Non-transferable credit (Economy §3) | Sinks, sybil resistance | Low | Perceived as "fake currency" → clear UI | Phase 3 |
| N8 | **Inscription (mint on demand)** | Avoids minting junk. Makes NFTs mean "this one mattered". | Seal eligible veterans and Rare+ items for an LD fee (Items §10) | Marketplace, burn, provenance | Medium | Fee too high/low | Phase 4 |
| N9 | **Expedition Records** | Real deaths become environmental storytelling | §5.7 | Ledger, Codex | Low–Medium | Content repetition | Phase 3 |
| N10 | **Echoes** | The shared world remembers the fallen | §14.1 | Ledger, Renown | Medium | Griefing names; balance | Phase 4+ |
| N11 | **Moon Phase** | A living world tied to the real sky. Gentle daily variety. | Real lunar phase → global modifiers | Rewards, light, enemies | Low | Players wait for "good" phases → modest modifiers, trade-offs both ways | Phase 2 |
| N12 | **The Moon Ledger** | Makes the economy visible as world state, not a price chart | The moon's wound reflects net LD burn vs. emission per season | Seasons, lore | Low (visual) + careful messaging | Could read as price marketing → framed purely as world state, never paired with price | DEFERRED to Phase 6 |
| N13 | **Bonds** | Attachment between characters | §10.4 | Stress, Vigil, death | Medium | Combinatorial testing | Phase 2 |
| N14 | **Stranger rule** | Dampens buy-to-win | §10.2 | Marketplace | Low | Annoys traders | Phase 4 (OQ-09) |
| N15 | **Weeks (play-driven time)** | Time as resource without real-time punishment | §3.1 | Recovery, construction | Low | Fast players outpace content → construction also needs materials | **MVP** |
| N16 | **Lamplighter Signal Flare** | Safety as a build choice | §8.3 | Class design | Low | — | Phase 2 |

Rejected proposals are logged in OPEN_QUESTIONS_AND_DECISIONS §4 (e.g., PvP, corpse runs, durability, paid revival, mint-every-item).

---

## 16. UX, accessibility, and player respect (PROPOSED)

- **Information honesty:** all formulas visible in tooltips (hit %, crit %, deathblow resist %), except where a character's state intentionally makes them unreliable, and then the unreliability itself is shown.
- **Accessibility options:** disable screen distortion (replaced by a non-visual indicator), reduce flicker, colour-blind palettes for status icons, text size, slower animations, remappable controls, full keyboard/controller play.
- **Content warnings:** at first launch (gore, self-harm themes via the Penitents, body horror, psychological distress).
- **Grief-friendly:** the death screen is respectful, with no mockery and no "buy now" prompts anywhere near it. **Never show a store or marketplace offer on a death or wipe screen.** (Rule.)
