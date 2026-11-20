> **ARCHIVED — superseded on 2026-11-20 by the compact documentation set (see /README.md). Non-authoritative draft material, kept only as optional reference. Nothing here is canon or an approved requirement.**

# Luna Dust — Character and Combat Systems

> Labels and glossary: [README.md](README.md). **Every number in this document is provisional (PROPOSED) and untested.** Tuning targets live in [BALANCING_AND_ANALYTICS.md](BALANCING_AND_ANALYTICS.md).
> All formulas are implemented once, in the deterministic Rules Engine ([TECHNICAL_ARCHITECTURE.md §3](TECHNICAL_ARCHITECTURE.md)). Integer math is used where possible. Percentages are whole numbers and are clamped where stated.

---

## 1. Design goals

1. **Readable math.** Every percentage the player sees is the actual percentage used.
2. **Horizontal over vertical.** A level-8 veteran is about 1.5–1.8× a level-1 recruit, not 5× (Balancing §2).
3. **Position is tactics.** Skills, movement, and enemy behaviour must make rank order a decision every round.
4. **Two damage axes.** HP and Stress threaten the party in parallel. Some enemies are built to kill minds, not bodies.
5. **Fair death.** Death is always preceded by Last Breath and is usually preceded by visible intents.

---

## 2. Attributes and derived statistics

### 2.1 Attributes (scale 1–20; 10 = human average)

| Attribute | Abbr | Primary effects | Exploration checks |
|-----------|------|-----------------|--------------------|
| Strength | STR | Damage with heavy weapons. Move resist. | Force doors, carry, climb, fragile Ascents |
| Vitality | VIT | Max HP. Bleed/Blight/Stun resist. Deathblow resist. | Endure hazards, poison, cold |
| Dexterity | DEX | Accuracy, dodge, initiative, damage with finesse/ranged weapons | Disarm traps, pick locks, sneak |
| Intelligence | INT | Magic damage (Dustreader), Collegium research speed | Decipher texts, puzzles, identify relics |
| Wisdom | WIS | Stress resist, healing power, Debuff/Lunar resist, Clarity chance | Sense ambushes, hidden rooms, curio danger |
| Luck | LCK | Crit chance, event outcomes, a small loot-quality shift | Fortune events, "random" curios |

**Rule (anti-exploit):** no attribute affects the *amount* of Luna Dust emitted. LCK may shift item quality bands slightly (§2.2), capped.

### 2.2 Derived statistics

Let `mod(X) = X − 10`.

| Stat | Formula (provisional) | Clamp |
|------|-----------------------|-------|
| **Max HP** | `ClassHP + VIT + 2 × (Level − 1)` | — |
| **Physical damage** | `roll(WeaponMin..WeaponMax) × SkillDmg% × (100 + 3 × mod(STR or DEX)) / 100` | ≥ 1 |
| **Magic damage** | `roll(SkillMin..SkillMax) × (100 + 4 × mod(INT)) / 100` | ≥ 1 |
| **Healing** | `roll(HealMin..HealMax) × (100 + 3 × mod(WIS)) / 100` | — |
| **Hit chance** | `SkillACC + WeaponACC + mod(DEX) + LightACC + Effects − TargetDodge` | 5–95 |
| **Dodge** | `ClassDodge + ArmorDodge + mod(DEX)` | 0–50 |
| **Crit chance** | `WeaponCrit + SkillCrit + mod(LCK) / 2 + LightCrit + Effects` | 0–40 |
| **Crit effect** | Damage ×1.5 (heals ×1.5). Effect chance +20. | — |
| **Protection (PROT)** | `ArmorPROT + Effects`. Damage taken `= ceil(dmg × (100 − PROT) / 100)`. | 0–60 |
| **Speed (SPD)** | `ClassSPD + WeaponSPD + floor(mod(DEX) / 2)` | 0–15 |
| **Initiative (per round)** | `SPD + 1d8`. Ties: higher DEX, then party before enemies. | — |
| **Resist: Bleed / Blight / Stun** | `ClassResist + 2 × mod(VIT) + Gear` | 0–90 |
| **Resist: Move** | `ClassResist + 2 × mod(STR) + Gear` | 0–90 |
| **Resist: Debuff / Lunar** | `ClassResist + 2 × mod(WIS) + Gear` | 0–90 |
| **Effect lands** | `EffectChance − TargetResist` | 5–95 (bosses may be immune) |
| **Stress multiplier** | `(100 − 2 × mod(WIS) + Traits + Isolation) / 100` | 0.60–1.50 |
| **Deathblow resist** | `30 + 2 × mod(VIT) + Traits + Effects` | 10–60 |
| **Loot quality shift** | `+1 quality roll per 3 points of LCK above 10` | max +2 |

### 2.3 Exploration checks

`chance = clamp(50 + 4 × mod(ATTR) + Background + Supplies + Light, 5, 95)`

- The party's **best** relevant character performs the check (the player chooses who). Failure consequences hit that character first.
- Light modifies Sense checks: Bright +10, Dark −10, Pitch −20. Dustlight counts as +20 for Sense.
- Some checks are **opposed** by a hidden difficulty (e.g., trap tier adds −10 per tier).

### 2.4 Light combat modifiers

| Light | Party ACC | Party Crit | Enemy ACC | Notes |
|-------|-----------|-----------|-----------|-------|
| Bright | +0 | +0 | −5 | Intents fully shown |
| Dim | +0 | +0 | +0 | — |
| Dark | −5 | +3 | +0 | Enemy surprise chance +15 |
| Pitch | −10 | +6 | +5 | Enemy surprise chance +30. Haunting. |
| Dustlight | +0 | +0 | +0 | Intents shown truly. Lunar enemies +10 SPD. |

---

## 3. Classes (PROPOSED, OQ-01)

### 3.0 Naming note and roster plan

The brief proposed Knight, Crusader, Rogue, Plague Doctor, Occultist, Arbalist. Four of these (Crusader, Plague Doctor, Occultist, and "Arbalest/Arbalist") are recognisable Darkest Dungeon class names. To protect the game's identity (Vision §2.1), we propose original classes that **keep the intended combat roles**:

| Brief name | Proposed class | Role kept | What's new |
|-----------|----------------|-----------|-----------|
| Knight | **Knight (Oathsworn)** | Frontline protector | Oath mechanic: bond-driven protection |
| Crusader | **Penitent** | Holy frontline bruiser | Self-harm empowers. Stress healer from the front. |
| Rogue | **Rogue** | Agile striker / utility | Opportunist crits. Field skills (locks, traps). |
| Plague Doctor | **Barber-Surgeon** | Healer / debuffer | Painful field surgery, Amputate |
| Occultist | **Dustreader** | Lunar caster / support | Powers paid in Moonmark. Truth-sight. |
| Arbalist | **Lamplighter** | Ranged backline | Carries the lantern and manipulates light |

**MVP (Phase 1):** Knight, Rogue, Barber-Surgeon, Dustreader. These four cover tank, striker, healer, and caster, and exercise every core system. **Phase 2:** Penitent and Lamplighter.

**Candidate later classes** (added only if they bring new gameplay):

| Candidate | Unique gameplay | Status |
|-----------|-----------------|--------|
| **Gravedigger** | Interacts with corpses and the fallen: recovers Fallen gear without the stress cost, uses enemy corpses as cover, lays Restless Dead to rest | DEFERRED (Phase 6) |
| **Hearthkeeper (Unlit)** | Fire-only skills, *removes* Moonmark from allies, refuses Dust items | DEFERRED (Phase 6) |
| **Bell-Warden** | Sound-based crowd control, synergy with the Cathedral | REJECTED for now: overlaps the Knight and Penitent |

### 3.1 Common class data

| Class | ClassHP | SPD | Dodge | Bleed | Blight | Stun | Move | Debuff | Lunar | Weapon (dmg / ACC / crit / SPD) | Armor (PROT / Dodge) |
|-------|---------|-----|-------|-------|--------|------|------|--------|-------|----------------------------------|----------------------|
| Knight | 26 | 3 | 5 | 30 | 30 | 40 | 50 | 30 | 20 | Longsword 6–11 / +0 / 3 / 0 | Mail 20 / 0 |
| Penitent | 24 | 4 | 5 | 20 | 30 | 30 | 40 | 40 | 30 | Flail 5–12 / −5 / 4 / 0 | Hide 10 / 5 |
| Rogue | 18 | 7 | 15 | 20 | 20 | 20 | 20 | 30 | 20 | Daggers 4–8 / +5 / 6 / 1 | Leathers 5 / 10 |
| Barber-Surgeon | 18 | 5 | 10 | 40 | 40 | 20 | 20 | 30 | 20 | Bonesaw 4–7 / +0 / 3 / 0 | Apron 5 / 5 |
| Dustreader | 15 | 6 | 10 | 20 | 20 | 20 | 10 | 40 | 50 | Censer-staff 3–6 / +0 / 2 / 0 | Robes 0 / 10 |
| Lamplighter | 17 | 5 | 10 | 30 | 30 | 20 | 20 | 30 | 20 | Crossbow 5–9 / +5 / 5 / −1 | Coat 5 / 5 |

**Base attribute arrays** (before random offsets; all sum to 62):

| Class | STR | VIT | DEX | INT | WIS | LCK |
|-------|-----|-----|-----|-----|-----|-----|
| Knight | 13 | 13 | 9 | 8 | 10 | 9 |
| Penitent | 12 | 12 | 9 | 8 | 13 | 8 |
| Rogue | 9 | 9 | 14 | 10 | 8 | 12 |
| Barber-Surgeon | 8 | 10 | 11 | 13 | 11 | 9 |
| Dustreader | 7 | 9 | 10 | 14 | 12 | 10 |
| Lamplighter | 9 | 10 | 13 | 10 | 11 | 9 |

**Skill rules:** each class has 7 combat skills. A character **equips 4** before Embark (they cannot change mid-expedition). Each skill has ranks I–III (rank II: +10% effect and/or −1 cooldown; rank III: a unique upgrade). The class **Instinct** (passive) is always active.

**Skill notation:** `Use 1–2` = the user must stand in rank 1 or 2. `Tgt E1–E2` = can target enemy ranks 1–2 (single unless "both"/"all" is stated). `Ally` = any ally. `Dmg%` = % of weapon damage (or a fixed range for magic). `CD` = cooldown in rounds.

### 3.2 Knight (Oathsworn)

- **Role:** frontline protector and damage sponge. Moderate damage, best Guard.
- **Strengths:** high HP, PROT, Move resist; Guard; party stress relief.
- **Weaknesses:** slow, low dodge, few options from rank 3+, weak to Blight-heavy enemies.
- **Instinct — Oath:** at combat start, the Knight's Oath binds one chosen ally (default: last ward). While the ward is above 50% HP, the Knight takes −15% stress. If the ward dies while the Knight lives, the Knight gains **Oathbroken** (+25 stress immediately; 40% chance of the Scar *Failed Ward*).
- **Psychological vulnerability:** Temperament weights Fight 40 / Freeze 20 / Flight 10 / Fawn 30. Prone to *Devoted*.

| Skill | Use | Tgt | Dmg% | ACC | Crit | Effect | CD |
|-------|-----|-----|------|-----|------|--------|----|
| Cleave | 1–2 | E1–E2 both | 70 | 85 | 0 | — | 0 |
| Strike True | 1–2 | E1–E2 | 100 | 90 | +5 | — | 0 |
| Shield Bash | 1 | E1 | 50 | 90 | 0 | Stun 100 | 1 |
| Interpose | 1–3 | Ally | — | — | — | Guard ally 2 rds. Self PROT +15 for 2 rds. | 1 |
| Rally Cry | 1–3 | Party | — | — | — | −6 stress all, ACC +5 for 2 rds | 2 |
| Brace | 1 | Self | — | — | — | PROT +25, Move resist +50 for 2 rds. Taunt 1 rd. | 2 |
| Oathblade | 1–2 | E1–E3 | 120 | 85 | +5 | Only if the ward was hit since the Knight's last turn | 2 |

- **Synergies:** Barber-Surgeon (sustains the Knight's Guard), Penitent (stress relief stacking), Lamplighter (frontline protects the lantern-bearer).
- **Builds:** *Bulwark* (Interpose, Brace, Shield Bash, Rally Cry), *Avenger* (Oathblade, Strike True, Cleave, Interpose).

### 3.3 Penitent

- **Role:** frontline bruiser and frontline stress healer. Trades HP for power.
- **Strengths:** high burst, stress healing from rank 1–2, strong at low HP.
- **Weaknesses:** self-damage, low dodge, risky to heal-starved parties.
- **Instinct — Pain is Prayer:** each time the Penitent loses HP (any source), −2 stress (max −6 per round). At Last Breath: +20 deathblow resist and +25% damage.
- **Psychological vulnerability:** Fawn 35 / Fight 35 / Freeze 20 / Flight 10. Prone to *Devoted* and *Wrathful*. The Choir's Comforters dislike their excess (Chapel costs +25% unless Choir Standing ≥ Trusted).

| Skill | Use | Tgt | Dmg% | ACC | Crit | Effect | CD |
|-------|-----|-----|------|-----|------|--------|----|
| Flail of Contrition | 1–2 | E1–E2 both | 90 | 85 | 0 | Bleed 3/rd for 3 rds (chance 100) | 0 |
| Scourge Self | 1–3 | Self | — | — | — | Lose 15% max HP. Next attack +50% dmg. Party −5 stress. | 2 |
| Litany | 1–3 | Party | — | — | — | −8 stress all | 2 |
| Brand | 1–2 | E1–E3 | 60 | 90 | 0 | Mark (2 rds) + Burn 2/rd for 3 rds | 1 |
| Bear Their Sin | 1–3 | Ally | — | — | — | Transfer up to 15 stress from the ally to self | 1 |
| Martyr's Rush | 2–3 | E1–E2 | 120 | 85 | +5 | Self moves forward 1. Self −10% max HP. | 1 |
| Last Rite | 1–4 | Ally | — | — | — | Only while the Penitent is at Last Breath: heal ally 40% max HP | 3 |

- **Synergies:** Knight (Guard covers the Penitent's self-damage), Barber-Surgeon (heals offset Scourge), Rogue (Brand's Mark enables Backstab).
- **Builds:** *Flagellant* (Scourge, Flail, Martyr's Rush, Last Rite), *Confessor* (Litany, Bear Their Sin, Brand, Flail).

### 3.4 Rogue

- **Role:** agile striker, mark-and-execute, utility in exploration.
- **Strengths:** high SPD and crit, flexible ranks, best trap/lock skills.
- **Weaknesses:** fragile, weak to AoE and Blight.
- **Instinct — Opportunist:** +15 crit vs. Marked, Stunned, or Surprised targets. Field: +15 to Disarm and Lockpick checks.
- **Psychological vulnerability:** Flight 40 / Fight 25 / Fawn 10 / Freeze 25. Prone to *Panicked* and *Paranoid*.

| Skill | Use | Tgt | Dmg% | ACC | Crit | Effect | CD |
|-------|-----|-----|------|-----|------|--------|----|
| Shiv | 1–3 | E1–E2 | 85 | 95 | +8 | — | 0 |
| Throwing Knives | 2–4 | E2–E4 | 70 | 90 | +3 | — | 0 |
| Fan of Knives | 2–3 | E2–E3 both | 45 | 85 | 0 | Bleed 2/rd for 3 rds | 1 |
| Backstab | 1–2 | E1–E4 | 150 | 90 | +10 | Requires a Marked or Stunned target, or round 1 with Advantage | 2 |
| Smoke Step | 1–4 | Self | — | — | — | Move back up to 2. Dodge +20 for 2 rds. | 2 |
| Mark for Death | 2–4 | E1–E4 | — | 100 | — | Mark (3 rds), target Dodge −10 | 1 |
| Cut Purse | 1–2 | E1–E2 | 60 | 90 | 0 | 30% chance of one bonus loot roll (max once per combat; never LD) | 1 |

- **Synergies:** Lamplighter (Pinning Shot + Mark), Penitent (Brand), Dustreader (Silver Seams lowers resist).
- **Builds:** *Assassin* (Mark, Backstab, Shiv, Smoke Step), *Skirmisher* (Throwing Knives, Fan, Smoke Step, Cut Purse).

### 3.5 Barber-Surgeon

- **Role:** healer and attrition debuffer. Painful but potent medicine.
- **Strengths:** strongest single-target healing, Bleed/Blight cures, can save a dying ally at a permanent cost.
- **Weaknesses:** heals add stress, low HP, mediocre damage.
- **Instinct — Field Surgery:** heals on an ally at Last Breath are ×1.5. Out of combat, the Barber-Surgeon can *stabilise* an injury-in-progress (prevents Injury rolls for one ally at Settlement, once per expedition).
- **Psychological vulnerability:** Freeze 35 / Flight 25 / Fight 15 / Fawn 25. Prone to *Hopeless*. Clinical detachment: +10 stress resist vs. witnessing gore, −10 vs. an ally's death.

| Skill | Use | Tgt | Dmg% | ACC | Crit | Effect | CD |
|-------|-----|-----|------|-----|------|--------|----|
| Bonesaw | 1–2 | E1–E2 | 70 | 90 | 0 | Bleed 4/rd for 3 rds | 0 |
| Leech Jar | 2–4 | E1–E4 | 40 | 90 | 0 | Blight 3/rd for 3 rds. Self heal 3. | 0 |
| Tourniquet | 2–4 | Ally | — | — | — | Cure Bleed. Heal 4–6. | 0 |
| Field Surgery | 2–4 | Ally | — | — | — | Heal 10–14. Target +6 stress. | 1 |
| Bloodletting | 3–4 | E2–E4 both | 30 | 85 | 0 | Weaken (−20% dmg) 2 rds | 1 |
| Laudanum | 2–4 | Ally | — | — | — | −15 stress. Target ACC −10 for 2 rds. | 2 |
| Amputate | 1–3 | Adjacent ally at Last Breath | — | — | — | The ally leaves Last Breath at 50% HP but gains the permanent Injury **Maimed**. Once per expedition. | — |

- **Synergies:** Knight (sustain), Penitent (offsets Scourge), Dustreader (Laudanum offsets Moonsight stress).
- **Builds:** *Field Medic* (Tourniquet, Field Surgery, Laudanum, Amputate), *Leech* (Bonesaw, Leech Jar, Bloodletting, Field Surgery).

### 3.6 Dustreader

- **Role:** lunar caster and truth-seer. Powerful, but every great power costs Moonmark.
- **Strengths:** magic damage ignoring PROT, reveals true intents, counters hallucinations.
- **Weaknesses:** very fragile. Moonmark accumulates. The Unlit distrust them.
- **Instinct — Silvered Mind:** immune to *Haunted* hallucinations while Moonmark < 50. Dustreader magic ignores PROT.
- **Psychological vulnerability:** Fawn 40 / Freeze 30 / Fight 10 / Flight 20. Prone to *Moon-Whispered*. Long-term: Moonmark is a career clock.

| Skill | Use | Tgt | Dmg | ACC | Crit | Effect | Moonmark | CD |
|-------|-----|-----|-----|-----|------|--------|----------|----|
| Pale Bolt | 2–4 | E1–E4 | 6–10 | 90 | +3 | — | +2 | 0 |
| Silver Seams | 3–4 | E1–E4 | 3–5 | 90 | 0 | Target all resists −20, 3 rds | +1 | 1 |
| Moonsight | 2–4 | Party | — | — | — | True intents for 2 rds. Cures Haunted. | +3 | 2 |
| Weave Wounds | 2–4 | Ally | heal 0–14 | — | — | Target +1 Moonmark | +0 | 0 |
| Hush | 3–4 | E1–E4 | — | 90 | — | Daze (skip next turn) on lunar enemies, Debuff −10 ACC on others | +2 | 2 |
| Drink the Dark | 2–4 | Self | — | — | — | −20 stress | +5 | 2 |
| Unmaking | 4 | E2–E4 | 12–18 | 85 | +5 | — | +6 | 3 |

- **Synergies:** Rogue (resist shred → Bleed), Knight (protection), Barber-Surgeon (Laudanum).
- **Builds:** *Seer* (Moonsight, Weave Wounds, Hush, Silver Seams), *Unmaker* (Unmaking, Pale Bolt, Drink the Dark, Silver Seams).

### 3.7 Lamplighter

- **Role:** ranged backline damage and light controller.
- **Strengths:** reliable ranged damage, raises light mid-combat, reveals Ambushers.
- **Weaknesses:** weak in ranks 1–2. Fears the dark.
- **Instinct — Lantern-Bearer:** while the Lamplighter is in the party, light decays 25% slower. They take +50% stress from Dark/Pitch. Camp skill **Signal Flare** (GDD §8.3).
- **Psychological vulnerability:** Flight 35 / Freeze 30 / Fight 20 / Fawn 15. Prone to *Panicked* in Pitch.

| Skill | Use | Tgt | Dmg% | ACC | Crit | Effect | CD |
|-------|-----|-----|------|-----|------|--------|----|
| Bolt | 3–4 | E2–E4 | 100 | 90 | +5 | — | 0 |
| Pinning Shot | 3–4 | E1–E3 | 60 | 90 | 0 | Pin: no movement, Dodge −15, 2 rds | 1 |
| Flare Bolt | 2–4 | E1–E4 | 40 | 95 | 0 | Burn 2/rd 3 rds. Light +15. Reveals hidden enemies. | 2 |
| Trim the Wick | 2–4 | Party | — | — | — | Light +10. −4 stress all. | 2 |
| Blinding Glare | 2–4 | E1–E2 both | — | 90 | — | Blind: ACC −20, 1 rd | 2 |
| Steady Aim | 3–4 | Self | — | — | — | Next attack ACC +25, crit +15 | 1 |
| Point Blank | 1–2 | E1 | 110 | 85 | +5 | Self moves back 1 | 1 |

- **Synergies:** Rogue (Pin + Mark), Knight (frontline), any Dark-light strategy (they counter it, which creates tension).
- **Builds:** *Sharpshooter* (Bolt, Steady Aim, Pinning Shot, Flare Bolt), *Warden of the Wick* (Trim the Wick, Flare Bolt, Blinding Glare, Bolt).

---

## 4. Character generation (PROPOSED)

### 4.1 Attributes

1. Start from the class base array (§3.1).
2. For each attribute: `offset = round_toward_zero((d6 + d6 − 7) / 2)`, giving −2..+2 with a bell curve.
3. **Guardrail:** the sum of offsets must lie in **[−3, +5]**. Reroll the whole set otherwise. No recruit is objectively unusable.
4. **Gifted** (5% chance, paid recruits only): one random attribute +3 (may exceed the class array).
5. Wayfarer (free) recruits: the offset sum is clamped to [−3, +2] and they are never Gifted.

### 4.2 Traits

Each recruit has **1 positive + 1 negative visible trait, and 0–1 hidden trait** (40% chance). Trait pool target: 30 positive, 30 negative, and 15 hidden at Phase 2. Examples:

| Type | Trait | Effect |
|------|-------|--------|
| Positive | Steady Hands | +5 ACC |
| Positive | Night-Eyed | Ignores the Dark ACC penalty |
| Positive | Iron Gut | Hunger penalty halved |
| Positive | Devout | Chapel recovery +25% |
| Positive | Light Sleeper | +15 to Night Watch rolls |
| Positive | Stubborn | +10 deathblow resist |
| Negative | Nyctophobic | +50% stress from Dark/Pitch |
| Negative | Glutton | Counts as 2 for rations |
| Negative | Light-Fingered | 10% chance per expedition to pocket one unsecured loot item (it is gone) |
| Negative | Brittle Mind | Stress multiplier +0.10 |
| Negative | Squeamish | +5 stress when an ally is Bleeding |
| Negative | Superstitious | Refuses Dustlight (stress +10 when it is used) |
| Hidden | Coward's Heart | Temperament forced to Flight. Revealed at first break. |
| Hidden | Lunar Blood | Moonmark gain halved. Revealed at first Moonmark 25. |
| Hidden | Death Wish | +10% damage, −10 deathblow resist. Revealed at first Last Breath. |
| Hidden | Whisper-Bound | Secret Midwife sympathiser. Hears Abyss whispers (events). |
| Hidden | Second Wind | Once per career, survives a failed Deathblow at 1 HP. Revealed when triggered. |

**Rare characteristics (≈3%):** *Moon-Born* (born on the Weeping Night's anniversary; Lunar resist +30, start Moonmark 10), *Twice-Returned* (survived a lost chapter; begins with one Scar and one Clarity memory), *Unlit-Raised* (immune to Dust temptation events; refuses Dust items).

**Balance rule:** rare traits are *sidegrades with story*, never raw power above the guardrail.

### 4.3 Temperament (hidden)

Drawn from the class weights (§3.2–3.7) and modified by background and traits. It can be revealed by: the first Break, the Collegium "Reading" service (Phase 2), or certain events.

### 4.4 Backgrounds

| Background | Check bonus | Flavour |
|-----------|------------|---------|
| Gravedigger's Child | +10 to Sense in the Catacombs | Unafraid of the dead (−25% stress from undead) |
| Deserter | +10 Sneak | Flight Temperament +15 weight |
| Disgraced Novice | +10 Decipher (Choir texts) | Chapel costs −10% |
| Compact Debtor | +10 Appraise | Starts with debt flavour events |
| Ex-Miner | +10 Force / Climb | Abyss Depth 1 stress −25% |
| Hunter | +10 Forage / Hunt | Forest Sense +10 |
| Collegium Apprentice | +10 Identify | Moonmark gain −10% |
| Penitent Convert | +10 Endure | Fawn Temperament +10 weight |
| Moonsick Orphan | +10 Sense (lunar) | Start Moonmark 5 |
| Wanderer | none | Free choice of a trait reroll on recruit (paid recruits only) |

### 4.5 Starting equipment and history

- Starting equipment: class-standard weapon and armor (Common, unsealed), no trinkets.
- History: a generated 2–3 sentence backstory from background + region tables. It is shown on the character sheet and seeds their Chronicle's first entry ("*Came to Lanternhold in the 301st winter, owing the Compact 40 measures.*").

---

## 5. Progression (PROPOSED)

### 5.1 Experience and levels

| Level | Cumulative XP | Unlocks |
|-------|---------------|---------|
| 1 | 0 | — |
| 2 | 100 | Skill rank point |
| 3 | 250 | +1 attribute point. Eligible for Inscription (with 3 expeditions survived). |
| 4 | 450 | Skill rank point |
| 5 | 700 | +1 attribute point. *Veteran* title (with ≥ 8 expeditions survived). |
| 6 | 1000 | Skill rank point |
| 7 | 1400 | +1 attribute point |
| 8 | 1900 | Skill rank point. *Legend* title (with ≥ 20 expeditions survived). |

- **XP per expedition** (survivors only): Catacombs 60–100, Forest 100–160, Cathedral 150–230, Abyss 220–320, scaled by completion (0.4 on Desperate Retreat).
- **Tier dampening:** characters ≥ 2 levels above a region's recommended band gain 50% XP there.
- Skill rank points buy rank II/III at the Forge's training yard (LD cost; Economy §5).
- Level 8 is a **hard cap**. Further growth is through gear, traits, Bonds, and Renown.

### 5.2 Injuries

- A character who **survives Last Breath** has a 30% chance at Settlement of gaining an Injury (Barber-Surgeon stabilisation prevents it).

| Injury | Effect | Treatment |
|--------|--------|-----------|
| Broken Arm | −20% damage | Surgeon's Hall, 2 Weeks |
| Cracked Ribs | −10% max HP | 2 Weeks |
| Concussion | −10 ACC, +10% stress | 1 Week |
| Lung Wound | −2 SPD | 2 Weeks |
| Maimed (Amputate) | Permanent: −15% damage and −5 dodge. Character gains *Survivor's Grit* (+10 deathblow resist). | Permanent |

### 5.3 Records

Every character keeps a **Chronicle** (Items §9 uses the same system): expeditions, regions, kills by family, bosses, Last Breath survivals, breaks and Clarities, deaths witnessed, Bonds, notable finds. **Renown** = weighted Chronicle score (Balancing §3.6). It unlocks titles, Echo eligibility, and Ledger prominence.

### 5.4 What is on-chain vs. off-chain (summary; detail in Tech §10)

| Data | Where |
|------|-------|
| Class, generation seed hash, birth date, status (ALIVE/DEAD/TAKEN), death date/place | On-chain attributes (if sealed) |
| Level, attributes, traits, skills | Off-chain DB (authoritative). A metadata snapshot is refreshed at Settlement. |
| Chronicle | Off-chain append-only log. A periodic hash is anchored on-chain. |

---

## 6. Combat system

### 6.1 Structure

- 4 party ranks (1 = front, 4 = back) vs. 4 enemy ranks. Large enemies occupy 2 ranks.
- **Rounds:** at round start, every living unit rolls Initiative (§2.2). Enemies **commit and display intents** (§8.3). Units act in initiative order.
- **On a unit's turn:** status ticks (DoTs, durations), then one action: a skill, Move (swap with an adjacent ally; costs the turn), Use Item (from the party pack, consumes the turn), Pass, or Retreat (§6.7).
- **Death of a unit:** it is removed. Remaining units shift forward to fill ranks (enemy *and* party), unless a skill or effect pins them.

### 6.2 Position mechanics

- **Displacement:** Push (back N), Pull (forward N), Shuffle (random reorder), and Swap. Resisted by Move resist.
- Being displaced into an unusable rank leaves a character with only Move/Pass options. This is the core positional threat.
- **Guard:** the guarding ally takes single-target attacks aimed at the ward (not AoE).
- **Taunt:** single-target enemy attacks must target the taunter if possible.

### 6.3 Resolution of an attack

1. Validate the user rank and target rank.
2. Roll hit: `d100 ≤ HitChance` (§2.2). A miss shows "Miss".
3. Roll crit: `d100 ≤ CritChance`.
4. Damage roll → apply crit (×1.5) → apply PROT → apply to HP.
5. For each effect: `d100 ≤ EffectChance − Resist` (+20 on crit).
6. Stress events (§7.1), Chronicle events, death checks.

All rolls draw from the **expedition RNG stream** in a fixed order (Tech §9). This order is part of the rules contract and is versioned.

### 6.4 Status effects (MVP set)

| Effect | Behaviour | Resisted by |
|--------|-----------|-------------|
| Bleed | X damage at turn start, N rounds | Bleed |
| Blight | X damage at turn start, N rounds (stacks with Bleed) | Blight |
| Burn | X damage at turn start, and −5 PROT | Blight (shared) |
| Stun | Skip next turn. Afterwards +50 Stun resist for 1 round. | Stun |
| Daze | Skip next turn (lunar). Lunar creatures only, or debuffs. | Lunar |
| Mark | Enables mark-synergy skills | Debuff (enemies only) |
| Weaken | −20% damage | Debuff |
| Blind | −20 ACC | Debuff |
| Pin | No movement, −15 dodge | Move |
| Guarded / Guarding | §6.2 | — |
| Fear | +3 stress at turn start, N rounds | Debuff |
| Moonmark exposure | +X Moonmark at Settlement | Lunar |

### 6.5 Stress damage in combat

Enemy skills may deal **stress damage** (`base × target stress multiplier`). Combat stress events: §7.1.

### 6.6 Last Breath and death

- At 0 HP a character enters **Last Breath**: −10 ACC, −2 SPD, a heartbeat audio cue, and a red rim on the portrait.
- **While at Last Breath, any HP damage (including DoTs)** triggers a **Deathblow check**: `d100 ≤ DeathblowResist` → survives (HP stays 0), else **dies**.
- Healing any amount above 0 HP ends Last Breath.
- On entering Last Breath: the character +10 stress, allies +5 stress.
- **AI cruelty budget** (§8.4) limits focus-fire on Last Breath targets in early regions.

### 6.7 Retreat

- Any character may use Retreat as their action (not in sealed rooms, and not in round 1 while Surprised).
- `chance = clamp(60 + 3 × (avgPartySPD − avgEnemySPD) + Light (Bright +5 / Pitch −10), 10, 90)`.
- Success: combat ends. The party returns to the previous room, with +5 stress each. The enemies stay and are alerted (no Advantage next time).
- Failure: the turn is lost and the party takes +4 stress.

### 6.8 Surprise and Advantage

| Condition | Effect |
|-----------|--------|
| **Advantage** (party contacts undetected) | The party acts first in round 1. Enemy intents are hidden for round 1 (they were not ready). |
| **Surprised** (ambush / detected first) | Enemies act first in round 1. 30% chance to shuffle the party ranks. No Retreat in round 1. |

### 6.9 Environmental modifiers

Rooms may carry combat modifiers from the region template: *Narrow* (only ranks 1–3 usable on both sides), *Flooded* (−2 SPD, Blight +), *Silver Pool* (Moonmark +2 per round to anyone in rank 1), *Bell Tower* (stress +3 per round), *Spore Vent* (Blight 2 to all every other round unless burned).

---

## 7. Stress, affliction, and the mind (PROPOSED; MVP core)

### 7.1 Stress sources (provisional values, before the multiplier)

| Source | Stress |
|--------|--------|
| Room transition — Dark / Pitch | +2 / +4 |
| Crit received | +8 |
| Ally enters Last Breath | +5 (allies), +10 (self) |
| **Ally dies** (witnessed) | +20 (each survivor). Bonded partner +25 more. |
| Boss reveal | +10 |
| Enemy stress skill | 4–15 |
| Missed meal | +12 |
| Trap triggered | +5 |
| Failed curio check | +3–10 |
| Cursed item (per expedition room, if Curse > 0) | +Curse%/10 per room (Items §4) |
| Long expedition (past 60% of contract length) | +1 per room |
| Isolation (party of 3 / 2) | stress ×1.10 / ×1.25 |
| Failed Retreat | +4 |
| Desperate Retreat | +15 |
| The Bell (Cathedral) | +5 |
| Tics of an ally (§7.3) | +2 |

**Stress relief:** party crit dealt (−3 to the attacker), killing a boss (−15 all), skills, Vigil, items (Laudanum-type consumables), and events.

### 7.2 Stress tiers

Note: the brief's 75–99 label "Afflicted" conflicts with Affliction occurring *at* 100. We rename 75–99 to **Fraying** and reserve "Afflicted" for the post-break state. (Logged as resolved inconsistency R-01 in Open Questions.)

| Tier | Range | Effects |
|------|-------|---------|
| **Calm** | 0–24 | None. Eligible for "Composed" bonuses (some skills +5 ACC when the user is Calm). |
| **Uneasy** | 25–49 | Flavour barks. −5 to exploration checks. |
| **Distressed** | 50–74 | Tics: 10% chance per turn. Exploration checks −10. Camp skill effects on self −25%. |
| **Fraying** | 75–99 | Tics: 20% chance per turn. **Unreliable Interface** when this character is selected (§7.5). Cannot be the target of "Composed" skills. |
| **Breaking Point** | 100 | Immediate Break resolution (§7.4) |

### 7.3 Tics

Small involuntary behaviours flavoured by Temperament. A Tic replaces part of the character's turn, or adds a side effect:

| Temperament | Tic examples |
|-------------|-------------|
| Fight | Lashes out (attacks a random valid enemy instead of the chosen target, 50% of the time), snaps at an ally (+2 stress to the ally) |
| Flight | Hesitates (acts last this round), edges back (moves back 1) |
| Freeze | Stares (loses the action, but gains +10 dodge this round) |
| Fawn | Clings (Guards the nearest ally automatically, overriding the chosen skill) |

### 7.4 Breaking Point resolution

At 100 stress:

1. **Clarity check:** `chance = clamp(10 + mod(WIS) + BondBonus + VeteranBonus + Traits, 5, 30)%`.
   - `BondBonus`: +5 if a Trust-bonded ally is present and not at Last Breath.
   - `VeteranBonus`: +5 if the character has broken before and survived.
2. If the check passes → a **Clarity** (virtue), chosen by the stress *source* tag that tipped them over plus a weighted random choice.
3. Else → an **Affliction** drawn from their Temperament's pair, chosen by the source tag (e.g., a stress-attacker voice → *Haunted*, an ally's death → *Hopeless* or *Wrathful*).
4. Stress is set to **70** after either outcome (Clarity: set to 40).
5. **Collapse:** if an Afflicted character reaches 100 stress again in the same expedition, they **collapse**: HP is set to 0, so they enter Last Breath. Collapse is not instant death, but it is extremely dangerous.

**Afflictions** (last until the end of the expedition):

| Temperament | Affliction | Behaviour |
|-------------|-----------|-----------|
| Fight | **Wrathful** | +20% damage. 25% chance to ignore orders and attack the lowest-HP enemy. Allies +3 stress when the Wrathful character misses. |
| Fight | **Reckless** | Refuses Guard/Retreat. Moves forward when possible. +10 crit, −15 dodge. |
| Flight | **Panicked** | 30% chance per turn to move to rank 4 instead of acting. Refuses to be Guarded. May attempt Retreat on their own (normal roll). |
| Flight | **Paranoid** | 50% chance to refuse heals/buffs from allies. **Unreliable Interface** (§7.5). |
| Freeze | **Hopeless** | 30% chance per turn to Pass. Spreads despair: +2 stress to allies at the start of their turn. |
| Freeze | **Haunted** | Sees phantoms: 25% chance that a single-target skill targets a phantom (wasted). **Unreliable Interface**. |
| Fawn | **Devoted** | Fixates on one ally: always Guards them, refuses to leave them. If that ally dies: +40 stress immediately. |
| Fawn | **Moon-Whispered** | 20% chance per turn to cast a random Dust ability (strong) and gain +4 Moonmark. May obey enemy Whisperers (skip a turn when targeted by one). |

**Clarities** (last until the end of the expedition):

| Clarity | Effect |
|---------|--------|
| **Steadfast** | Stress taken −50%. Guards adjacent allies from stress attacks. |
| **Lucid** | True intents shown for the party. Hallucinations are removed party-wide. |
| **Kindled** | −3 stress to all allies at the start of the Kindled character's turn |
| **Grim** | +15 crit. Immune to Last Breath stress. Deathblow resist +15. |
| **Unbowed** | Cannot be displaced. +20 PROT while in rank 1–2. |

### 7.5 The Unreliable Interface (signature system; MVP: 2 effects)

When the **selected character** is Fraying, Paranoid, or Haunted, the information shown *for that character's actions* may lie:

| Effect | What lies | Constraint |
|--------|-----------|-----------|
| False intent | One enemy's intent icon is shown as a different action | Never hides an intent that would push a Last Breath ally to a deathblow check (fairness) |
| Phantom enemy | A phantom unit appears in an empty enemy rank | Targetable. It wastes the action. |
| Misread vitals | An ally's HP bar shows ±20% | Never shows a Last Breath ally as healthy |
| Wrong hit chance | The hit % displays ±15 | — |
| Whisper text | Tooltips are replaced with intrusive text | Cosmetic |

**Rules:** a **fractured-frame** UI border and a distinct audio drone always signal that the interface may be unreliable. Moonsight, Dustlight, and *Lucid* remove all distortions. An accessibility toggle replaces visual distortion with a plain "UNRELIABLE" label (GDD §16).

### 7.6 After the expedition: Scars and recovery

- At Settlement, each character who was Afflicted has a **35%** chance of a **Scar**: a persistent quirk tied to the cause and place ("*Fear of Bells*: +5 stress whenever the Bell tolls"). Clarities have a 15% chance of a positive memory trait ("*Saw Clearly at the Cathedral*: +5 Lunar resist").
- Stress persists between expeditions. Recovery options:

| Service | Effect | Duration | Cost (LD, provisional) | Slots |
|---------|--------|----------|------------------------|-------|
| Passive (benched) | −5 stress | per Week | 0 | unlimited |
| Chapel of Tears — Prayer | −35 stress | 1 Week | 10 | 2 (upgradable to 4) |
| Chapel of Tears — Penance | −60 stress; 20% chance of a negative trait (*Self-Punishing*) | 1 Week | 14 | 1 (2) |
| Drowned Lantern — Drink & Company | −45 stress; 15% chance of an event (absent an extra Week, or trait *Drinker*) | 1 Week | 10 | 2 (4) |
| Collegium — Calm Draught | −30 stress **instantly** (no Week); +5 Moonmark | instant | 12 | 1 per Week |
| Surgeon's Hall — Scar treatment | Removes one Scar | 2 Weeks | 25 | 1 (2) |

Trade-offs: time (Weeks) vs. LD vs. Moonmark vs. risk. **No service can be repeated within the same Week. LD cannot buy extra slots beyond the upgrade cap. Nothing skips time.**

### 7.7 Moonmark (long-term corruption; Phase 2)

- **0–100 per character, persistent across expeditions.** Sources: Dust skills, Dustlight, cursed relics, silver pools, the Abyss, Calm Draughts, Moon-Whispered.
- Shown on the character sheet only once > 0.

| Moonmark | Effect |
|----------|--------|
| 25 | **Lunar Sight:** +10 Sense. Sees seams (hidden rooms). Barks become strange. |
| 50 | **First Mutation:** choose 1 of 2 offered (sidegrade + drawback; e.g., *Silver Blood*: immune to Bleed, but healing −25%) |
| 75 | **Second Mutation.** The Unlit refuse service. Choir services cost +50%. |
| 90 | **Calling:** the character hears the Daughter. +1 Moonmark per room in any region. |
| 100 | **Taken:** at the end of the current expedition (immediately in the Abyss), the character walks into the dark. Status `TAKEN`. This counts as death for all rules. |

- **Removal:** the Unlit Purification (−20 Moonmark; costs LD *and* requires burning one Dust-infused item; Economy §5) and rare events. It takes 1 Week.

---

## 8. Enemy design and AI

### 8.1 Enemy stat blocks (examples, provisional)

| Enemy | Tier | HP | SPD | Dodge | PROT | Dmg | Key skills |
|-------|------|----|----|-------|------|-----|-----------|
| Rattling Dead | 1 | 10 | 3 | 5 | 10 | 2–4 | Claw (E→P1–2) |
| Candle-Keeper | 1 | 12 | 4 | 5 | 0 | 1–3 | Snuff (−10 light), Dirge (stress 5, P1–4) |
| Grave Whisperer | 1 | 9 | 6 | 15 | 0 | — | Speak Their Name (stress 8, single), Hush (Daze) |
| The Sexton (mini) | 1 | 40 | 5 | 5 | 20 | 4–7 | Inter (removes a target for 2 rds, +10 stress to them), Shovel (P1–2) |
| Pale Wolf | 2 | 16 | 8 | 15 | 0 | 3–6 | Savage (+50% vs. Bleeding), Howl (stress 4 all) |
| Reliquary Knight | 3 | 34 | 3 | 0 | 35 | 6–10 | Guard ally, Censure (Stun) |
| Argent Construct | 4 | 45 | 2 | 0 | 45 | 8–12 | Immune to stress mechanics; weak to Burn (PROT −20 while Burning) |

### 8.2 Archetypes

| Archetype | Goal | Behaviour |
|-----------|------|-----------|
| **Aggressive** | Maximise HP damage | Targets the lowest effective HP within reach, prefers crit-able targets |
| **Defensive** | Protect allies | Guards the most valuable ally (Support/Boss), Taunts, buffs PROT |
| **Support** | Keep the group alive | Heals below 50%, buffs, cleanses. Positions in ranks 3–4. |
| **Ambusher** | Burst from hiding | Hidden until it acts. Bonus on round 1. Targets ranks 3–4. |
| **Manipulator** | Break formation | Displaces party members into unusable ranks, Pins, Shuffles |
| **Stress attacker** | Break minds | Targets the highest-stress character not yet broken, or the one closest to a threshold |
| **Boss controller** | Orchestrate the fight | Phase logic, summons, room hazards, scripted beats |

### 8.3 Decision model: weighted utility with committed intents

At **round start**, each enemy selects an action:

```
score(action, target) = BaseWeight[archetype][action]
                      × TargetValue(target)        // archetype-specific (low HP, high stress, rank)
                      × Feasibility               // valid ranks, cooldowns, hit chance
                      × Situational               // phase, light, party composition counters
```

- The top 3 options are sampled with probability proportional to score (unpredictable, but not random).
- The chosen action **and target** are shown as the **intent** (icon over the enemy + a target highlight).
- If the intended target becomes invalid (dead, moved), the enemy re-selects *within the same action type*.
- **Counter-awareness:** AI weights respond to the party (e.g., Manipulators weight displacement higher against parties whose skills are rank-restricted; Stress attackers weight higher when no party member has stress-heal skills). This is computed once per combat.

### 8.4 Cruelty budget (difficulty and fairness)

| Region tier | Weight on Last Breath targets | Focus-fire limit |
|-------------|-------------------------------|------------------|
| 1 | ×0.5 | Max 1 enemy intent on the same Last Breath target per round |
| 2 | ×0.75 | Max 2 |
| 3 | ×1.0 | None |
| 4 | ×1.25 | None |

### 8.5 Boss design rules

Every boss must:

1. Have **≥ 2 phases**, with phase changes telegraphed one round in advance.
2. Introduce **one mechanic the region taught** and **one mechanic that subverts it** (e.g., the Bone Choir uses stress; killing order changes it).
3. Offer a **non-damage solution or interaction** (hearing the confession, silencing a voice, splitting damage).
4. Have an explicit **escape condition**: either a sealed room (flagged before entry) or a retreat that works at a cost.
5. Reveal one **narrative truth** (World §2.3).
6. Have stress pressure **and** HP pressure, but never both at full intensity in the same phase.
7. Be beatable by a well-played party of the recommended level with **common gear** (tested in simulation; Balancing §4).

Boss narrative and phase descriptions: [WORLD_AND_LORE.md §5](WORLD_AND_LORE.md).

---

## 9. Worked example

A Knight (STR 13, DEX 9, level 3) uses **Strike True** on a Rattling Dead (Dodge 5, PROT 10) in **Dark** light.

- Hit: `90 (skill) + 0 (weapon) + (9−10) + (−5 Dark) − 5 = 79%`.
- Crit (LCK 9): `3 (weapon) + 5 (skill) + 0 (mod(LCK)/2 = −0.5, rounded toward zero) + 3 (Dark) = 11%`.
- Damage: roll 6–11, say 9 → `9 × 100% × (100 + 3×3)/100 = 9.81 → 9` (floor) → PROT 10% → `ceil(9 × 0.9) = 9`. Crit: `floor(9 × 1.5) = 13` → `ceil(13 × 0.9) = 12`.
- The Rattling Dead (10 HP) dies on a crit or on a damage roll ≥ 11 before PROT.

Rounding order (floor after multipliers, ceil after PROT) is part of the rules contract and is unit-tested.
