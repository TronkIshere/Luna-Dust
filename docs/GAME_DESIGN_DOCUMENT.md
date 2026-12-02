# Luna Dust — Game Design Document (core systems)

> Labels: [/README.md](../README.md). This document covers the **[A] Design now** systems the team needs to build the prototype and Canto I. Story, characters, dialogue, music, and final art are authored by the team (see [WORLD_AND_CANTOS.md](WORLD_AND_CANTOS.md)). **Numbers are provisional starting values for the prototype, to be tuned in playtests.**
> Earlier draft detail (full skill tables, extra traits, enemy stat blocks) lives in `archive/v1/CHARACTER_AND_COMBAT_SYSTEMS.md` as optional starting data.

## 0. Executive summary

The player runs a company from a **Sanctuary** hub and sends parties of up to four on **expeditions** into dark, partly hand-built dungeons. Exploration is real-time and top-down. Light, food, and sanity drain room by room. Combat is turn-based and position-driven, with telegraphed enemy intents. HP and **Stress** are parallel threats. Stress breaks characters according to a hidden **Temperament**. At 0 HP a character enters **Last Breath**, and further harm can kill them permanently. Loot is safe only after **extraction**. A dead character's gear can be recovered by survivors or is **burned**. **Luna Dust** is earned by completing and extracting from expeditions, and spent on recruits, supplies, and recovery.

The game ships episodically. **Canto I** (approximately 90 minutes for a normal human first playthrough under C-10) contains one region, a small cast of classes and enemies, and the full core loop. A **World Director** steers the live world afterwards (LIVE_OPERATIONS). Blockchain features are a planned later layer (ECONOMY_AND_ITEMS §6).

---

## 1. Core loop [A]

```mermaid
flowchart TD
    S[Sanctuary<br/>recruit · recover · buy · equip] --> P[Prepare<br/>party ≤4, ranks, supplies]
    P --> E[Embark<br/>assets locked]
    E --> X[Explore rooms<br/>light ↓ food ↓ stress ↑]
    X -->|enemies| C[Turn-based combat]
    C -->|win / retreat| X
    C -->|all dead| W[Wipe]
    X -->|extraction point| EXT[Extract]
    X -->|anywhere outside combat| DR[Desperate Retreat]
    EXT --> ST[Settlement: rewards, deaths, burns]
    DR --> ST
    W --> ST
    ST --> S
```

Session target: 20–60 minutes per expedition. Expeditions can be suspended at any room transition and resumed later. The state is held by the server from Canto I, and by the local save in the offline prototype.

## 2. Sanctuary (hub) [A minimal / B expansion]

- The safe space. Nothing here can kill a character.
- **Canto I services (proposed minimum):** recruit, two stress-recovery options, a supply shop, equipment management, and a memorial (the record of the dead). The team names, designs, and populates the hub.
- **Weeks:** one *Week* passes per completed expedition, not in real time. Recovery and recruit rotation tick per Week. LD can never buy a time skip.
- **Recruits:** a few per Week. At least two are always free ("Wayfarers", with modest stats), so a broke company can still field a party.
- Building upgrades, faction services, crafting stations: **[B]**. They arrive with later Cantos.

## 3. Expedition preparation [A]

- **Contract:** the player picks an expedition offer at the Sanctuary (region, difficulty tier, objective, reward preview). The tier (Easy, Medium, Hard, Hell) only makes the region's own enemies stronger and adds new enemy types (§7.3, [#235](https://github.com/TronkIshere/Luna-Dust/issues/235)). Each fight draws 1 to 4 enemies at random. Treasure guards and the final fight usually bring 3–4. The aim is random tension, not exact balance (owner, [#239](https://github.com/TronkIshere/Luna-Dust/issues/239)). Authored quest steps use the same structure (WORLD_AND_CANTOS §4.5).
- **Party:** up to 4 characters in ranks 1 (front) to 4 (back). Smaller parties take extra stress (Isolation).
- **Pack:** 16 shared slots (provisional). Supplies and found loot compete for space. This is the core greed tension.
- **Supplies (prototype set):** lantern oil, rations, bandages, herbs, a tool for obstacles, keys. Prices: ECONOMY_AND_ITEMS §2.
- **Risk preview before Embark:** threat level, known enemy types, hazards, whether a boss or sealed room exists, extraction points, the reward range, and **any active World Director modifiers**. The game never hides a boss's existence.
- **Embark is irreversible.** Characters, equipped items, and supplies are locked. The modifiers and reward preview are fixed at Embark.

## 4. Exploration [A]

- **Movement:** real-time top-down within rooms. Room transitions charge time costs (light, hunger, stress), so careful looking is never punished. Reflexes never cause death: all danger resolves through turn-based systems.
- **Light (lantern, 0–100, −6 per room):**

| State | Range | Effect (provisional) |
|-------|-------|----------------------|
| Bright | 76–100 | Intents fully shown, fewer ambushes, slightly worse loot |
| Dim | 51–75 | Neutral |
| Dark | 26–50 | Party ACC −5, crit +3, stress +2 per room, more ambushes, better hidden finds |
| Pitch | 0–25 | Party ACC −10, crit +6, stress +4 per room, frequent ambushes, best loot |

  Darkness is a choice with upside, not just a penalty. A second, corrupting "Dust light" is a strong identity candidate **[B]** (archive v1).
- **Hunger:** every 6 room transitions the party eats (1 ration per 2 members). Missing a meal causes stress and HP loss.
- **Room contents** (weighted per region): empty or atmospheric, combat, searchable objects (curios), traps, authored events, treasure, safe rooms (camping), hidden rooms.
- **Checks:** `chance = clamp(50 + 4 × (ATTR − 10) + modifiers, 5, 95)`. The player picks who attempts. Using the *right supply* on a curio guarantees the good outcome (rewards knowledge).
- **Encounters:** the foe waits in its room.
  - It sees the party only inside the party's own light, so darkness lets the party creep close. Once it sees the party, it chases.
  - **Striking it first** (walk up and strike) gives **Advantage**: the party acts first.
  - **Being caught** means **Surprised**: the enemies act first.
  - Visible groups can sometimes be avoided. **Avoid** keeps the roll, which the Rules Engine modifies by light and skills.
  - Reflexes decide only the opening turn, never a death.
  - Owner direction, 2026-11-25 ([#257](https://github.com/TronkIshere/Luna-Dust/issues/257)). The client reports who struck first, so online play (P5) must re-verify it on the server.
- **Camping (safe rooms):** spend rations to heal a little, relieve stress, and use simple camp skills. There is a chance of a night event. **[A-lite]** in Canto I.

## 5. Dungeons [A for Canto I / B advanced]

- **Canto I approach:** hand-authored room chunks assembled by a simple seeded generator (a main route from entry to objective, a few side branches, 1–2 extraction points, optional hidden rooms), plus fixed set-piece rooms where the team places story. *The world should feel handcrafted.*
- **Invariants:** the objective is always reachable. An extraction point is always reachable without passing a sealed boss room. Same seed → same dungeon.
- **Prototype implementation (#61):** seed a dedicated room-generation stream. Lay an orthogonal main route through authored entry, objective and extraction chunks. Connect optional sealed and hidden chunks as side leaves, then fill open side sockets until there are 15 rooms. A room's exits are reciprocal. Sealed and hidden branches never gate the objective or extraction. The Java invariant suite checks 12,000 seeds and exact same-seed reproduction.
- **Advanced procedural generation** (loops, key-lock structures, region-specific mechanics such as shifting paths): **[B]**, designed per region in later Cantos.

## 6. Combat [A]

### 6.1 Structure
- 4 party ranks vs. 4 enemy ranks. Large enemies take 2 ranks.
- Each round: everyone rolls initiative (`SPD + 1d8`). **Enemies commit and display intents** (action + target). Units act in order. The next round is rolled and committed at the last party decision of the current round, so an enemy that acts first next round is shown before the player commits (#240).
- Turn actions: a skill, Move (swap with an adjacent ally), Use Item, Pass, or Retreat.
- Dead units are removed and remaining units shift forward.
- Displacement (push, pull, shuffle) is a core threat: a character pushed out of their skills' ranks has few options.

### 6.2 Resolution and core formulas (provisional)
Integer math. The percentages shown are the percentages used. Let `mod(X) = X − 10`.

| Stat | Formula | Clamp |
|------|---------|-------|
| Max HP | `ClassHP + VIT + 2 × (Level − 1)` | |
| Physical damage | `weapon roll × skill% × (100 + 3·mod(STR or DEX)) / 100` | ≥ 1 |
| Magic damage | `skill roll × (100 + 4·mod(INT)) / 100` | ≥ 1 |
| Healing | `roll × (100 + 3·mod(WIS)) / 100` | |
| Hit % | `skillACC + weaponACC + mod(DEX) + light − target dodge` | 5–95 |
| Crit % | `weaponCrit + skillCrit + mod(LCK)/2 + light` | 0–40 |
| Crit | ×1.5 damage/heal | |
| Protection | damage taken `= ceil(dmg × (100 − PROT)/100)` | PROT 0–60 |
| Effect lands | `effect chance − target resist` | 5–95 |
| Stress multiplier | `1 − 0.02·mod(WIS)` (± traits) | 0.6–1.5 |
| Deathblow resist | `30 + 2·mod(VIT)` (± traits) | 10–60 |

Attack order: hit roll → crit roll → damage → PROT → effects → stress and death checks. The roll order is part of the rules contract.

### 6.3 Status effects (prototype set)
Bleed, Blight (damage over time), Stun (skip a turn), Mark (enables synergy skills), Weaken (−damage), Blind (−accuracy), Guard (an ally takes hits for another), Taunt. In Canto I, **Blight is the dust infection** (D-40): dust creatures apply it and the Priestess cleanses it.

### 6.4 Last Breath and death
- At 0 HP a character enters **Last Breath**: weaker, with a clear audio-visual cue. Any further HP damage triggers a **Deathblow check** (`d100 ≤ resist` → survives at 0 HP, else dies). Any healing ends Last Breath.
- **Cruelty budget:** in early content, enemy AI de-prioritises Last Breath targets (Canto I: ×0.5 weight, at most one intent per round on the same dying target).

### 6.5 Retreat and surprise
- **Retreat** (any character's action): `clamp(60 + 3 × (party avg SPD − enemy avg SPD) ± light, 10, 90)`. Success returns the party to the previous room with stress. Failure wastes the turn. Not available in sealed boss rooms (always flagged before entry).
- Advantage and Surprise: §4.

### 6.6 Enemy AI [A framework / B catalog]
- **Archetypes:** Aggressive, Defensive (guards), Support (heals and buffs), Ambusher, Manipulator (displaces), Stress attacker, Boss controller.
- **Decision:** at round start each enemy scores its options (archetype weight × target value × feasibility) and samples among the top 3. The choice is shown as an intent. If the target becomes invalid, it re-picks within the same action type.
- **Boss rules:** ≥ 2 telegraphed phases. Uses one mechanic the region taught and one twist. Offers at least one non-damage interaction. Has a clear escape condition. Beatable with common gear by a good player.
- The enemy roster, bosses, and their fiction are **authored by the team** per Canto.

## 7. Characters [A]

### 7.1 Attributes (1–20, 10 = average)
| Attribute | Combat | Exploration |
|-----------|--------|-------------|
| STR | Heavy-weapon damage, move resist | Force, climb |
| VIT | HP, Bleed/Blight/Stun resist, deathblow resist | Endure hazards |
| DEX | Accuracy, dodge, speed, finesse/ranged damage | Traps, locks, stealth |
| INT | Magic damage | Decipher, identify |
| WIS | Stress resist, healing, debuff resist | Sense danger, hidden rooms |
| LCK | Crit, event outcomes | Fortune events |

No attribute affects the *amount* of Luna Dust earned.

### 7.2 Generation
- Class base array + small bell-curve offsets (−2..+2 per attribute). The sum of offsets is clamped so no recruit is useless (guardrail: best vs. worst of a class ≤ 1.25× effectiveness).
- **Traits:** 1 positive + 1 negative visible, sometimes 1 hidden (revealed by play). The trait catalog is authored by the team. The system supports stat modifiers, behaviour hooks (e.g., "fears the dark"), and reveal conditions.
- **Temperament** (hidden): Fight / Flight / Freeze / Fawn, weighted by class and traits. It determines how the character breaks (§8).
- **Personality and history hooks:** each recruit gets a generated background tag, a short history line, and bark sets keyed to Temperament and stress tier. The *system* supports personality. The *content* (backgrounds, voice, barks) is written by the team.
- **Chronicle:** notable events (expeditions survived, bosses, near-deaths, breaks, deaths witnessed) are recorded from day one. This is what makes a veteran *theirs*.

### 7.3 Progression
- Levels 1–10 (Canto I cap, owner direction on [#235](https://github.com/TronkIshere/Luna-Dust/issues/235)). Small gains: +2 HP per level, a skill rank point on even levels, and +1 attribute at levels 3, 5, 7, and 9.
- A veteran should be about **1.5–1.8×** as effective as a recruit, not 5×. Long-term depth comes from traits, gear, and history, not stat inflation.
- **Experience comes from difficulty, not kills.** A survivor gains +1, +2 or +3 experience per expedition by its tier (Easy, Medium, Hard, Hell). It does not depend on enemies killed or stress taken. Reaching level L + 1 costs 2 × L (provisional).
- **Willingness by level (anti-farming).** Inexperienced characters take Easy, go on Medium with a fearful line, and refuse Hard and above out of fear. Veterans refuse Easy. At the cap they demand Hard or above. This stops endless farming of easy expeditions, which would inflate Dust and harm the later trade economy (ECONOMY_AND_ITEMS). The level bands are content data, and the prototype values are in `contracts/wire/README.md`.
- **Recruiting.** Each Week, 4 random recruits of random classes appear. The player hires or dismisses each one. The roster has a limit. Upgrades to the roster limit and to the level of new recruits are planned later, because they need an economy cost.
- Injuries and scars from near-death and breaks: **[A-lite]** (one or two examples in Canto I) / **[B]** catalog.

### 7.4 Classes [A for the prototype / B roster]
**Class design rules:** a clear combat role, a signature mechanic, 6–7 skills with rank restrictions (a character equips 4 per expedition), and a psychological vulnerability (Temperament weighting).

**Canto I classes (D-41, decided 2026-11-26; resolves OQ-01):** the prototype's four roles plus the Priestess. Names are working names. The brief's "Crusader / Plague Doctor / Occultist / Arbalist" are recognisable class names from a genre peer, so original names are used (D-44):

| Working name | Role | Signature mechanic |
|--------------|------|--------------------|
| Knight | Front-line protector | **Oath**: binds to one ally, gains stress resistance protecting them, suffers greatly if they die |
| Rogue | Agile striker, utility | **Opportunist**: crits against marked or stunned targets. Best at traps and locks. |
| Barber-Surgeon | Healer and attrition | Painful field surgery (heals add stress). **Amputate** saves a dying ally at a permanent cost. |
| Dustreader | Lunar caster, truth-seer | Powerful magic that reveals true enemy intents, paid for in stress or HP (or in corruption, if Moonmark is adopted later) |
| Priestess | Faith support, cleanser | Prayers that may fail (no guaranteed result), and **Cleanse Dust** removes Blight. Heals without the Barber-Surgeon's stress cost, but weaker and less reliable. |

**Canto I ships all five** (D-41, owner 2026-11-26). Each has 6–7 skills usable and targeting only from certain ranks. The story NPCs Julian (a mercenary knight) and Alice (a priestess) are guests in the prologue, not recruits. The player's **Awakened** avatar is an observer who never dies permanently and fights only in the prologue. Town and guild NPCs cannot be attacked and do not die. Recruited adventurers die permanently (D-38). See [CANTO_I_PRODUCTION_SPEC.md](CANTO_I_PRODUCTION_SPEC.md).

Further roles (e.g., a holy self-harming front-liner, a ranged lantern-bearer) are **[B]** candidates for later Cantos. Draft skill tables for all six: `archive/v1/CHARACTER_AND_COMBAT_SYSTEMS.md` §3.

## 8. Stress and the mind [A]

### 8.1 Sources and relief (provisional)
| Source | Stress | | Relief | Stress |
|--------|--------|-|--------|--------|
| Dark / Pitch room transition | +2 / +4 | | Landing a crit | −3 (attacker) |
| Taking a crit | +8 | | Killing a boss | −15 (all) |
| Ally enters Last Breath | +5 (+10 self) | | Support skills | varies |
| **Ally dies** | +20 each | | Camping | varies |
| Enemy stress attacks | 4–15 | | Sanctuary services | large, costs time and LD |
| Missed meal / trap / failed check | +3–12 | | | |
| Desperate Retreat | +15 | | | |

### 8.2 Tiers
| Tier | Range | Effect |
|------|-------|--------|
| Calm | 0–24 | — |
| Uneasy | 25–49 | Barks. Small exploration penalty. |
| Distressed | 50–74 | **Tics** (10% per turn): small involuntary behaviours flavoured by Temperament |
| Fraying | 75–99 | Tics 20%. The **Unreliable Interface** may affect this character (§8.4). |
| Breaking Point | 100 | A Break (§8.3) |

("Fraying" replaces the brief's "Afflicted" for 75–99, because Affliction happens *at* 100.)

### 8.3 Breaks
- At 100: a **Clarity** chance of `clamp(10 + mod(WIS) + bonuses, 5, 30)%`. Otherwise an **Affliction** from the character's Temperament, chosen by what broke them.
- Afflictions (proposed set; Canto I may ship 4 of these):

| Temperament | Afflictions |
|-------------|------------|
| Fight | *Wrathful* (more damage, ignores orders), *Reckless* (refuses retreat and guard) |
| Flight | *Panicked* (flees to the back, may retreat alone), *Paranoid* (refuses help; unreliable UI) |
| Freeze | *Hopeless* (skips turns, spreads despair), *Haunted* (sees phantoms; unreliable UI) |
| Fawn | *Devoted* (fixates on protecting one ally), *Moon-Whispered* (spontaneous dangerous power) |

- Clarities (proposed): *Steadfast*, *Lucid* (reveals truth), *Kindled* (heals allies' stress).
- After a Break, stress goes to 70 (40 after a Clarity). Reaching 100 again in the same expedition causes **Collapse**: the character drops to 0 HP and enters Last Breath (dangerous, not instant death).
- Afflictions end with the expedition but may leave a **scar** (a lasting quirk tied to what happened).

### 8.4 The Unreliable Interface (signature; Canto I: 1–2 effects)
When the selected character is Fraying, Paranoid, or Haunted, some information shown *for that character's actions* may lie: a false enemy intent, or a phantom enemy. Rules: a visible fractured UI frame always signals it. It never lies about lethal certainty (e.g., never hides an attack on a dying ally). Truth-revealing skills remove it. An accessibility toggle replaces the distortion with a plain label.

### 8.5 Recovery
- Benched characters recover a little each Week. Sanctuary services recover a lot but take the character out for a Week and cost LD. Some services have side effects. Nothing skips time.
- **Long-term lunar corruption** ("Moonmark": power with drawbacks, until the character is lost) is a strong **[B]** candidate for a later Canto (archive v1 §7.7).

## 9. Extraction, death, and consequences [A]

| Ending | Survivors | Found loot | Survivors' gear | Dead characters' gear | LD reward |
|--------|-----------|-----------|-----------------|----------------------|-----------|
| Extraction, objective done | Return | Secured | Safe | Partner may loot (co-op); else 60-min recovery window, then burned | Full |
| Extraction, objective not done | Return | Secured | Safe | Partner may loot (co-op); else 60-min recovery window, then burned | Partial |
| Desperate Retreat | Return, +15 stress | **Forfeited** | Safe | Partner may loot (co-op); else 60-min recovery window, then burned | None |
| Party wipe | — | Lost | — | 60-min recovery window (or a co-op partner loots it), then burned | None |

**Edge cases:**
- **Disconnect:** the expedition pauses server-side and nothing advances. Resume on reconnect.
- **Quitting mid-combat:** not possible via the menu. Combat ends only by victory, Retreat, or wipe.
- **Quitting outside combat:** counts as a Desperate Retreat.
- **Server crash:** an action either committed or never happened. Deterministic per-action RNG means a retry gives the same result (no rerolls).
- **Loadouts** are fixed at Embark. Gear cannot be stripped from a doomed character.
- **Long-abandoned expedition:** the player is offered a Desperate Retreat on return. Never silently.

**Death is permanent** (CONFIRMED). No resurrection, paid revival, or admin restoration. The only exception (PROPOSED) is reversing a verified server bug, which is publicly logged. The dead get a memorial entry: name, portrait, history, cause and place of death, and an epitaph. A dead character has no gameplay use and is never an economic resource. Item rules are in ECONOMY_AND_ITEMS §3. **Fallen gear (D-39):** in co-op the partner may loot a dead adventurer's gear. Otherwise the corpse keeps it for 60 real-time minutes after the expedition, recoverable through a same-map recovery contract, and then it is burned. The window applies to every ending, including a wipe, and the server owns the timer and every transfer.

The Sanctuary recovery board returns the survivor to the original layout and seed. A co-op partner can loot only in the corpse's room and outside combat. The recovery window starts after the final party member settles. [Hosted recovery contract](../contracts/recovery/v1.md).

## 10. Presentation [A technical / team: final art and audio]

| Element | Proposal |
|---------|----------|
| Internal resolution | 640×360, integer-scaled (×2, ×3, ×4, ×6), letterboxed otherwise. A 2× detail tier is used for the logo, key art, illustrations and portraits (D-43, decided 2026-11-26). If 1080p (1.5×) shows uneven pixels in the #292 check, the detail tier moves to 3× density. |
| Tiles | 32×32, ¾ top-down |
| Exploration sprites | 32×48 |
| Combat | A side-view layered stage (640×272 over an 88 px decision bar, ranks 72 px apart) built from the room's kit: party left, enemies right, 144–160 px sprites, bosses take 2 ranks up to 208 px. 11 backdrops, each in 4 light tones by overlay (D-46). |
| Signifiers | Original turn marker (dust halo and moon shard), crescent target brackets, dust-vial HP bar, cracked stress crescent, initiative ribbon with enemy intents, expression portrait on the decision bar (D-44, D-47; [CANTO_I_PRODUCTION_SPEC.md](CANTO_I_PRODUCTION_SPEC.md) §4.2). |
| Text | Pixel font with full Vietnamese and Latin-1: 12 px body line, 16 px headings, 24 px titles. EN default, VI (D-42). Text size is an accessibility option. |
| Palette | The Luna Dust palette: max 16 colours per world sprite, 24 per scene, 32 per detail-tier piece; 1 px `#060707` outline; no pure black or white |
| Lighting | Godot 2D lights and occluders, near-black ambient, lantern radius by light state, flicker |
| Stress visuals | Effects follow the selected character's tier (desaturation → fractured frame). All have accessibility toggles. |
| UI screens | Exploration HUD (portraits, HP, stress, light, pack, minimap), combat (initiative, intents, skill bar, hit/crit preview), character sheet (stats, traits, Chronicle), memorial, dialogue |
| Accessibility | Distortion off, flicker reduction, colour-blind status icons, text size, remapping. Every option lives in Settings only (spec §4.4). |

**Audio framework (the team composes):** music and ambience are *state-driven*. The game exposes states (region, exploration/combat/boss, light level, party stress tier, Last Breath, Break, safe room) and the audio system blends layers by state. Proposed rules: silence is a tool (music can drop out in Pitch darkness), every enemy intent type has a distinct audio cue (tension and accessibility), and stress may distort the mix. The soundtrack, palette, and final art direction are team decisions.

## 11. Balancing approach [A]

- All tunables live in content data, never in code.
- A headless simulator runs the real Rules Engine with scripted player agents. Changes are simulated before playtests.
- **Prototype target bands** (to be revised in playtests): new-player extraction ≥ 75%, party wipe ≤ 3% in the first region, character death roughly 3% per character-expedition, first permanent death usually in expedition 3–8, and median 3–4 rounds per standard fight.
- Reward rates and death odds are never A/B tested. All players play by the same rules.
- The full target tables and analytics list are in `archive/v1/BALANCING_AND_ANALYTICS.md`. Live monitoring is in LIVE_OPERATIONS §6.

## 12. Online play and future systems

### 12.1 Sanctuary and two-player expeditions [A]

Sanctuary is a walkable shared town where players meet, trade and form a pair. Each player selects two ready characters. The leader embarks after both selections fit the four allied ranks. A companion in the same room who is free to fight joins at the first accepted trigger. Separated players fight independently, then regroup for a later joint fight. The roster and command ownership stay fixed throughout each encounter.

Each co-op decision has 30 seconds on the server clock. Reconnect keeps the same decision and deadline. On expiry, the rules select legal protection in rank order or Pass. The next decision gets a fresh timer. Personal gear, supplies and permanent losses follow their owning company. Each shared collectible can be claimed once. It goes to the acting company or, if its pack is full, to a companion in the same room with space. Joint LD is divided in whole units, with any remainder going to the account that triggered the joint fight. See the [P5 checkpoint](planning/phases/P5_ONLINE_BACKEND_FOUNDATION.md#61-two-client-online-play) for participation and timeout rules.

### 12.2 Bounty hunts [A]

Sanctuary posts bounties for server-verified incidents such as extracting early after a partner requests assistance in a qualifying dungeon emergency. A hunter can earn in-game Luna Dust by defeating the wanted player in a designated hunt. Hunts are turn-based and carry no permanent character death or PvP item transfer. See [P5 bounty rules and acceptance](planning/phases/P5_ONLINE_BACKEND_FOUNDATION.md#62-abandonment-bounties).

The server qualifies danger when a partner has a living member at Last Breath in an unresolved encounter. The request for assistance is specific to that encounter and can be withdrawn. Agreed extraction, splitting the party and extraction during reconnect grace do not qualify. The grace ends 30 seconds after the partner's last recorded contact. Regular polling remains live within a two-second heartbeat tolerance. Early extraction before the objective displays a consequence warning tied to the current expedition revision and request. The endangered partner can agree to that issued warning. A contract is posted only after the warned extraction is accepted while the danger remains.

The Sanctuary board shows bounty targets and availability before players opt into the designated hunt area. Both players must opt in with two eligible members and take their own turns in a temporary match with a 30-second decision timer. A timeout expires the hunt without a reward. A hunter victory can pay 4 LD once per contract from the 24 LD budget. The same pair can generate at most one payout per UTC day, regardless of who hunts. The ledger links each reward to its hunt and the originating expedition event.

### 12.3 Future systems (not approved requirements)

| System | Purpose | Level |
|--------|---------|-------|
| Bonds between characters (trust/rivalry) | Attachment between pairs | B |
| Moonmark corruption | Long-term risk/reward | B |
| Dust light | Ties lore to the light mechanic | B |
| Faction standing and services | Identity choices. Ties to the World Director. | B (WORLD_AND_CANTOS §4) |
| Crafting, upgrades | Item depth | B (ECONOMY_AND_ITEMS) |
| Expedition records of real players' dead in others' dungeons | Shared-world storytelling | B |
| Echoes (fallen characters return as enemies elsewhere) | Shared-world legend | B |
| Daily shared-seed contract | Social comparison | B |
| Guilds | Social | B/C |
| Multiplayer beyond two-player expeditions | Larger groups or modes | C |
| Positional stealth validated by the server | Precision stealth | C |
| Open or competitive PvP | — | **REJECTED** (unfair with permadeath and a tradable economy) |
