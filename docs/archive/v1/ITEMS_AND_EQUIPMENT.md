> **ARCHIVED — superseded on 2026-11-20 by the compact documentation set (see /README.md). Non-authoritative draft material, kept only as optional reference. Nothing here is canon or an approved requirement.**

# Luna Dust — Items and Equipment

> Labels and glossary: [README.md](README.md). Numbers are provisional. Economic values are in [ECONOMY_AND_TOKENOMICS.md](ECONOMY_AND_TOKENOMICS.md). Chain mechanics are in [TECHNICAL_ARCHITECTURE.md §10](TECHNICAL_ARCHITECTURE.md).

---

## 1. Item philosophy (PROPOSED)

1. **Rarity is complexity and identity, not raw power.** A Rare item that fits your build beats a Legendary that doesn't.
2. **Items are worth risking.** Good gear gives real but bounded advantage (§3), so equipping it is a meaningful bet against C-3 (burning).
3. **Objects remember.** History (Chronicle, Renown) adds value without adding power.
4. **Not everything is an NFT.** Consumables, materials, and most Common/Uncommon gear never touch the chain.
5. **Found, not bought.** Legendary and Mythic items come only from expeditions. They cannot be crafted or bought from NPCs.

---

## 2. Categories and slots

| Category | Slots per character | Examples | Sealable (NFT-eligible)? |
|----------|---------------------|----------|--------------------------|
| **Weapon** | 1 (class-restricted type) | Longsword, flail, daggers, bonesaw, censer-staff, crossbow | Rare+ |
| **Armor** | 1 (class-restricted weight) | Mail, hide, leathers, apron, robes, coat | Rare+ |
| **Trinket** (accessory) | 2 | Rings, charms, pendants, lantern-hooks | Rare+ |
| **Relic** | 1 (unlocked at level 3) | Saint's knuckle, Concord astrolabe, silver tear | Rare+ (most relics are Rare+) |
| **Consumable** | Party pack | Supplies (GDD §4.3), tonics, bombs | Never |
| **Material** | Company storage / pack | Bone-ash, silver sap, antler, Argent alloy | Never |
| **Key item** | Party pack | Quest objects, keys | Never |
| **Memento** | Ossuary | Keepsakes of the dead | Never (account-bound) |
| **Cosmetic** | Account | Lantern skins, banners, epitaph frames | DEFERRED / OQ-22 |

**Special artifacts** (brief §11) are modelled as Relics with a unique flag, rather than as a separate slot.

---

## 3. Rarity and power budget

| Rarity | Affixes | Power budget (points) | Drawback? | Source |
|--------|---------|----------------------|-----------|--------|
| Common | 0 | 10 | No | Craft, buy, find |
| Uncommon | 1 random | 11 | No | Craft, find |
| Rare | 2 random | 12 | Optional (+1 budget if present) | Craft (with rare materials), find |
| Epic | 2 random + 1 signature effect | 13 | Usually | Find (Tier 2+), questlines |
| Legendary | Fixed unique effect + 1 random affix + lore | 14 | Always | Find (Tier 3+), bosses |
| Mythic | Unique, singular (one exists per world) | 14 + a *transformative* effect | Always, severe | Abyss, seasonal discoveries |

- **Power budget** is a design-time accounting unit. Each stat point and effect has a point cost (e.g., +5 ACC = 1 point, +10% damage = 2 points, +5 crit = 1.5 points). The budget increases only **~40% from Common to Mythic**. A higher rarity buys *more interesting* allocations, not overwhelming totals.
- **Item tier** (by region: T1–T4) scales base damage/PROT by about +12% per tier. This is the main vertical axis and is modest.

### 3.1 Mythic: "Singular" items

- Each Mythic item design exists as **exactly one instance per world**. When one is burned it is gone, and a *new* Mythic design can enter the drop pool only in a later season.
- Discovery is announced in the global Ledger ("*The Lantern of Edda Morrow has been found by the Ninth Lantern of Captain [name]*", with opt-out naming).
- Singularity creates desirability without artificial mint caps: **the scarcity is the world's story, not a supply schedule.**

---

## 4. Stats and affixes

### 4.1 Item stat vocabulary

| Stat | Meaning |
|------|---------|
| DMG (range) / ATK | Weapon damage range (ATK is shown as the average for comparison) |
| ACC | Added to hit chance |
| CRIT | Added to crit chance (%) |
| SPD | Added to Speed |
| PROT | Damage reduction (%) |
| DODGE | Added to dodge |
| HP | Max HP |
| Resists | Per resist type |
| STRESS | Stress multiplier modifier (e.g., −10% stress taken) |
| **CURSE** | **Curse %**: adds `+Curse% / 10` stress per room transition while equipped, and adds `Curse% / 5` Moonmark at Settlement (rounded down). Curse makes powerful items psychologically and spiritually costly. |

### 4.2 Affix pool (examples; target 40 prefixes/suffixes by Phase 2)

| Affix | Effect | Budget |
|-------|--------|--------|
| *Keen* | +5 CRIT | 1.5 |
| *Steady* | +6 ACC | 1 |
| *Of the Vigil* | Camp skills on the wearer restore +20% | 1 |
| *Bonewarded* | +15 Blight resist | 1 |
| *Lanternlit* | Dark light ACC penalty halved | 1.5 |
| *Penitent's* | +10% damage while below 50% HP | 1.5 |
| *Of Quiet Nerves* | −8% stress taken | 2 |
| *Silvered* | +10% damage vs. lunar enemies, Curse +5% (the curse refunds 0.5 budget) | 1.5 |
| *Of the Ninth* | +5 deathblow resist | 1.5 |

Affixes are **rolled at drop or craft** using the expedition RNG (server). Rerolling affixes is a Phase 2+ Forge service (LD + materials; one reroll per item per Week).

---

## 5. Example items

### 5.1 The Last Eclipse — Greatsword (from the brief; Legendary)

| Field | Value |
|-------|-------|
| Type | Weapon, greatsword (Knight, Penitent) |
| Tier / rarity | T3 / Legendary |
| DMG | 9–15 (ATK 42 shown as *sum of avg damage across a standard 3-round rotation*; see note) |
| CRIT | +12% |
| ACC | +8 |
| CURSE | 15% |
| Unique effect | **Totality:** while the wielder is below 30% HP, damage +40%. At the start of each of the wielder's turns while Totality is active: +4 stress. |
| Random affix | 1 (e.g., *Of the Ninth*) |
| Drawback | Curse 15% → +1.5 stress per room (rounded per Rules Engine) and +3 Moonmark at Settlement |
| Lore | "*Forged from a Concord observatory's gnomon on the night the moon split. Its first wielder, Ser Calder Vey, fought until his shadow left him.*" |
| Narrative hook | Equipping it in the Cathedral triggers a unique Last Bishop line (he knew Calder). |

Note on **ATK**: the brief's ATK 42 is not comparable to our per-hit ranges. We keep ATK as a *display* metric (average damage per 3 turns) for comparison tooltips. OQ-23 asks whether to keep ATK at all.

### 5.2 Further examples

| Item | Rarity | Slot | Key effect | Drawback | Why it's interesting |
|------|--------|------|-----------|----------|---------------------|
| **Sexton's Lantern-Hook** | Rare | Trinket | +15% light duration | −5 dodge | A Lamplighter-less party's answer to darkness |
| **Choirbone Rosary** | Rare | Trinket | Litany/Rally Cry heal +3 stress | +5% stress from undead | Stress-heal build piece |
| **Rootwife's Needle** | Epic | Weapon (bonesaw) | Bleeds also Blight | Heals on self −20% | Attrition build enabler |
| **Concord Astrolabe** | Epic | Relic | Reveals one hidden room per expedition | Curse 10% | Exploration over combat |
| **Ysolde's Ashen Veil** | Legendary | Armor (robes) | Immune to Haunted; Dustlight Moonmark ×0 for the wearer | −20% max HP | Makes a fragile Dustreader a Dustlight specialist |
| **The Lantern of Edda Morrow** | Mythic (singular) | Relic | Party light never drops below Dim | All party stress +10% at Calm/Uneasy; the wielder hears Edda (events) | A legendary object with a story everyone knows |

---

## 6. Crafting, salvage, and upgrades (PROPOSED)

| Action | Inputs | Output | Limits |
|--------|--------|--------|--------|
| **Craft** | Recipe + materials + LD | Common–Rare unsealed item of the recipe's tier | Rare requires rare materials. **Epic+ cannot be crafted.** |
| **Upgrade** (Phase 2) | Item + materials + LD | Item tier +1 (max region T of unlocked content), once | Changes base stats only. History is preserved. |
| **Reroll affix** (Phase 2) | Item + materials + LD | One affix rerolled | One per item per Week |
| **Salvage** | Unsealed item | Materials (30–50% of the craft cost) | **For a sealed item, salvage = burn** (on-chain) with confirmation |
| **Infuse** | Item + Dust Candle-grade material | Adds "Dust-infused" (enables Purification sacrifice; Char §7.7) | — |

Recipes come from the Forge (base), the Collegium (Dust and relic work), faction Standing, and Codex discoveries.

---

## 7. Why players will risk good gear

C-3 risks a "never equip anything valuable" equilibrium. Countermeasures:

1. **Real but bounded power:** Rare/Epic gear meaningfully improves survival in Tier 3–4 (Balancing §2 target: a full Rare kit ≈ +20–25% party effectiveness vs. Common).
2. **Region requirements:** Tier 3–4 content is tuned so that Common gear is *possible but very hard*.
3. **Fallen gear recovery** (§8.3): death is not guaranteed loss.
4. **Renown accrues only on use:** an item's Chronicle grows only when it is carried on expeditions. Vault-kept items stay "unstoried".
5. **Insurance is REJECTED:** no paid item insurance. It would invert C-3 into a fee.

---

## 8. Item loss and burning rules (PROPOSED unified rule set, OQ-07)

### 8.1 Models evaluated

| Model | Rule | Pros | Cons |
|-------|------|------|------|
| **A. Brief's initial** | A character's death destroys their equipped items. The shared pack survives if anyone survives. A wipe destroys everything carried. Extracted/stored items are safe. | Simple, strong C-3 | Death is purely punitive. No dramatic choice. |
| **B. Wipe-only** | Items are lost only on a full wipe. A dead character's gear drops into the pack. | Gentle | Burning becomes rare, weakening C-3 and the economy sinks |
| **C. Fall and Recover** (recommended) | A dead character's equipped gear becomes **Fallen**. Survivors may recover it at a cost after a won fight. Unrecovered Fallen gear is **burned** at Settlement. A wipe burns everything. | Keeps C-3. Creates in-dungeon decisions and stories ("I carried her blade out"). | Slightly more rules. Lower burn rate than A (tunable via recovery cost). |
| **D. Corpse run** | Gear stays in the dungeon for later retrieval | Memorable | Non-deterministic, long-lived locked assets, exploit surface, conflicts with C-3. **REJECTED.** |

### 8.2 Recommended rules (Model C)

| Situation | Outcome |
|-----------|---------|
| Changing equipment mid-expedition | **Not allowed.** Loadouts are fixed at Embark. Only Fallen-gear recovery moves equipment into the pack. This prevents stripping a doomed character. |
| Item **stored in Lanternhold** (not embarked) | Never at risk |
| Item **equipped** by a character who **survives** an extraction or Desperate Retreat | Safe. Unlocked at Settlement. |
| Item **equipped** by a character who **dies** | Becomes **Fallen** (still locked) |
| Fallen item **recovered** into the pack (§8.3) | Treated as pack contents |
| Fallen item **not recovered** by the end of the expedition | **Burned** at Settlement |
| **Party pack** item, at least one survivor extracts | Safe (secured) |
| **Party pack** item, Desperate Retreat | *Pre-owned* items (brought from Lanternhold) are safe. *Unsecured loot* (found this expedition) is **forfeited** (never becomes owned; no burn needed because it was never minted). |
| **Any** item, party wipe | Burned (pre-owned) / discarded (unsecured loot) |
| Item of a character **Taken** by Moonmark | Treated exactly like death. Taken mid-expedition (Abyss): gear becomes Fallen and can be recovered. Taken at Settlement: the character walks into the dark *with* their equipped gear, which is burned. Pack items are unaffected. |

**Clarification of "burn":** only **pre-owned** items can be burned. Unsecured loot is not an asset until extraction, so there is nothing to destroy. It simply does not materialise. Burned items leave a **tombstone** (a provenance record) visible on the original owner's profile and the Ledger.

### 8.3 Recovering Fallen gear

- Available **after a combat the party wins**, in the room where the death occurred. It is not available during or after a Retreat, nor if the death happened in a room the party then fled.
- Each item recovered costs: **1 pack slot** (it competes with loot), **+6 stress** to the recovering character ("taking it from her body"), and one interaction (no time cost).
- The character's body itself cannot be carried (no resurrection loophole).
- Recovered items gain a Chronicle entry: "*Recovered from the body of Maren Ashby, Hollow Forest, Week 34.*"

### 8.4 Item lifecycle

```mermaid
stateDiagram-v2
    [*] --> UnsecuredLoot: dropped in expedition
    UnsecuredLoot --> Owned: extraction (secured)
    UnsecuredLoot --> [*]: retreat / wipe (forfeited)
    [*] --> Owned: craft / buy / reward
    Owned --> Sealed: Inscription (mint)
    Owned --> Locked: Embark
    Sealed --> Locked: Embark (on-chain freeze confirmed)
    Locked --> Owned: Settlement (survived / recovered)
    Locked --> Fallen: wearer dies
    Fallen --> Locked: recovered into pack
    Fallen --> BurnPending: expedition ends unrecovered
    Locked --> BurnPending: party wipe
    BurnPending --> Burned: DB tombstone + (if sealed) on-chain burn confirmed
    Owned --> Listed: list on The Scale (sealed only)
    Listed --> Owned: cancel / sold (new owner)
    Owned --> Salvaged: salvage (sealed → burn)
    Burned --> [*]
    Salvaged --> [*]
```

(Sealed and unsealed share states. For a sealed asset, `Locked` additionally requires an on-chain freeze. Tech §10.4 has the authoritative state machine with chain sub-states.)

---

## 9. Provenance, Chronicle, and Renown (PROPOSED; MVP basic)

### 9.1 Chronicle events (items)

| Event | Recorded data |
|-------|---------------|
| Created | Source (drop/craft/reward), expedition ID, region, room, finder character, date |
| Equipped on expedition | Character, expedition ID |
| Notable use | Killing blow on a boss, crit that saved a Last Breath ally, survived a wipe-adjacent fight (≤1 survivor) |
| Wielder died while holding it | Character, place |
| Recovered from the fallen | Recovering character |
| Upgraded / rerolled | Before/after |
| Sealed | Mint address, date |
| Ownership transfer | From/to (account display names; wallet addresses on-chain only) |
| Burned | Cause, place, date |

### 9.2 Renown

- `Renown = Σ(event weight)`, e.g., boss kill 20, saved ally 10, carried through a wipe-adjacent fight 15, previous wielder was a Legend 25.
- Renown tiers give **titles** ("*the Bishop's Bane*") and a **visual patina** in the item icon. Renown grants **no stats** (REJECTED: stat growth from Renown, because it compounds inflation and exploit risk).
- On The Scale, item pages show the Chronicle and Renown. We expect storied items to command premiums. That is emergent value from play (P6).

### 9.3 Integrity

- Chronicles are append-only rows in the DB, hashed per entry (a hash chain per asset).
- A daily Merkle root of all new Chronicle entries is anchored on-chain (Tech §10.7), so a sealed item's provenance can be verified against the anchor.

### 9.4 Lore and real-world tokens rule

Item lore may never reference real-world or exchange-listed cryptocurrencies, and nothing may imply that an item is backed by, redeemable for, or linked to any external token. (Brief §11.2. Also a legal precaution; Economy §11.)

---

## 10. NFT representation (PROPOSED; Phase 4)

### 10.1 What is sealed

| Asset | Eligibility for Inscription | Fee |
|-------|----------------------------|-----|
| Character | Level ≥ 3 and ≥ 3 expeditions survived, status ALIVE | LD fee (Economy §5) |
| Weapon / Armor / Trinket / Relic | Rare or above | LD fee scaled by rarity |
| Mythic | Auto-eligible. Sealing is recommended to the finder but optional. | Waived |

Inscription is **optional**. Unsealed assets are fully playable but account-bound (not tradable). See Economy §8 for the trading rules.

### 10.2 Standard

- **Proposed:** Metaplex **Core** assets (single-account assets with a plugin system), in collections per asset class (Characters, Weapons, Armor, Trinkets, Relics).
- Plugins used (to be verified on devnet; Tech §10.3): **Attributes** (status, class/type, rarity, tier, sealed-date; updated by the game's update authority), **Freeze and Burn delegates** (either owner-approved at Bind time, or permanent delegates set at mint; the model is chosen in Phase 4, OQ-04), an owner-signed **Transfer Delegate** (for listings on The Scale), and **Royalties** (only if external-market royalties are chosen; OQ-25).
- **Compressed NFTs** are not used for gameplay assets. Their burn and transfer require proofs and more complex delegate handling. They could be considered for zero-value commemoratives (DEFERRED).

### 10.3 Metadata split

| Data | Location |
|------|----------|
| Name, collection, image, off-chain JSON URI | On-chain (core asset fields) |
| `status`, `class`/`type`, `rarity`, `tier`, `sealed_at`, `died_at` | On-chain Attributes plugin |
| Full stats, affixes, level, traits | Off-chain JSON (served by the backend, cached/pinned; refreshed at Settlement) |
| Chronicle | Backend DB + anchored hash. The JSON includes a summary and a `chronicle_root`. |
| Lore text | Off-chain JSON (static per design) |

**Rule:** the game DB is authoritative for gameplay stats. On-chain data is authoritative for **ownership** and **existence** (burned or not). The metadata is a *view*.

### 10.4 Dead characters

- A sealed character that dies is **not burned**. The Attributes plugin is updated to `status: DEAD` (or `TAKEN`), with `died_at` and `died_in`, and the artwork switches to a memorial variant.
- Gameplay: a DEAD character asset has **zero** utility in any account (GDD §9.3).
- Transferability of dead characters: **OPEN (OQ-08).** Recommendation: allow transfer as a collectible (it is a record), with no gameplay effect and Legacy kept account-bound. The alternative is a permanent freeze (soulbound memorial).

### 10.5 Burning a sealed item

1. The game decides `BurnPending` at Settlement (DB, final).
2. The chain service submits a Core `burn` using the game's burn-delegate authority (Tech §10.3). The asset is already frozen (locked) and so cannot move in the meantime.
3. On confirmation, the DB transitions to `Burned` and records the transaction signature in the Chronicle tombstone.
4. On failure: retry with backoff. The asset remains frozen, and gameplay treats it as burned. It can never thaw (Tech §10.6).
