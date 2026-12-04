# Luna Dust — Economy and Items

> Labels: [/README.md](../README.md). Nothing here is financial, investment, legal, or tax advice, and no statement here implies value or price for Luna Dust or any asset. Numbers are provisional.
> Detailed drafts (full price lists, reward tables, marketplace flows, supply/allocation analysis, simulation plan, NFT metadata) are archived in `archive/v1/ECONOMY_AND_TOKENOMICS.md` and `archive/v1/ITEMS_AND_EQUIPMENT.md`.

## Gold and Luna Dust in online Canto I

| Source or use | Rule |
|---|---|
| Dungeon encounters | 8 gold per victory, banked on full or partial extraction |
| Extraction | 100 gold for full extraction. Partial extraction adds 40 gold if the party won a fight or secured loot. |
| Guild quests | 50 extra gold on full extraction of a guild quest route |
| Quartermaster in Z5 | Ration 10 gold, bandage 15 gold, lantern oil 20 gold |
| Sanctuary rest | 10 gold |
| Abandonment bounty | 40 gold per successful hunt, from a budget of 240 gold |
| Luna Dust | Mine dungeon veins for 2 LD per completed vein. Easy has 10 LD, Medium 30 LD, Hard 60 LD, and Hell 110 LD per run. The same limits apply to a co-op party, with each completed vein going to the player who finished it. |
| Devnet conversion | 10,000 tLD burns for 1 devnet SOL, or 100,000 lamports per tLD. |

Full and partial extraction bank the Luna Dust carried from completed veins. Missions pay gold. Desperate retreat and wipes forfeit collected Luna Dust and award no gold. Purchased supplies are stored by the server and selected before embarking. See the [weapon bridge and devnet flow](planning/phases/evidence/P9_WEAPON_MARKET.md).

Sections 0–2 retain the original economy proposals and historical values. Use the table above for current online prices and rewards. Previously settled receipts retain their recorded balances.

## 0. Principles [A] (PROPOSED unless marked CONFIRMED)

1. **The economy is a consequence of play.** Luna Dust comes from mining dungeon veins and extracting with the haul.
2. **One primary currency: Luna Dust** (CONFIRMED). Other resources are ordinary game data unless there is a strong reason otherwise.
3. **Power cannot be bought.** LD buys preparation, recovery, and services. It never buys stats beyond what play gives, time skips, or revival.
4. **The game is complete without crypto.** Blockchain features are a planned later layer (§6), added when justified.
5. **Burning is real** (CONFIRMED direction). Lost items are destroyed, not moved somewhere.

---

## 1. Currencies and resources

| Unit | Level | On-chain? | Tradable? | Notes |
|------|-------|-----------|-----------|-------|
| **Luna Dust (LD)** | A | Not in Canto I. Possibly later (§6). | Not in Canto I | Server-side ledger currency |
| Materials (monster parts, relic fragments, …) | A (few) | No | No | For future crafting. Canto I may only need a handful. |
| Supplies / consumables | A | No | No | Expedition preparation |
| Faction standing | B | No | No | A reputation track, **not** spendable |
| Bound Dust (non-transferable allowance credit) | B | Never | Never | See §5 |
| Second token, settlement vouchers, dungeon marks | — | — | — | **REJECTED** (fragments the economy, violates single-currency) |

---

## 2. Canto I economy [A]

A small, closed, server-side economy with direct player trade in Sanctuary. Luna Dust (LD) and traded gear stay inside the game economy. Withdrawals are outside Canto I.

**Sources of LD**
- Contract completion + extraction (the main source). Partial reward for extraction without the objective. Nothing for a retreat or wipe.
- One-time story and boss rewards.
- **No** per-kill rewards, **no** NPC buyback of loot (a bot-farmable faucet), **no** login rewards.

**Sinks**
- Recruits (Wayfarers are free), supplies, stress recovery, injury treatment.

**Starting values (provisional)**
| Item | LD |
|------|----|
| Lantern oil / ration / bandage | 2 each |
| Herbs / tool / key | 3 / 4 / 6 |
| Standard recruit | 15–30 |
| Stress recovery service | 10–14 |
| Typical supply cost of a medium expedition | ≈ 20 |
| Reward, medium expedition, complete extraction | ≈ 30–50 |

**Reward principle:** what matters is reward relative to *costs* (supplies + expected replacement of the dead), not absolute numbers. Net LD per hour should rise modestly with difficulty (~1.4× per tier) so harder regions are worth the risk without making easy ones pointless. The original placeholder ranges (5–15 … 70–150) ignored costs, so they are replaced by this principle.

**Emission controls** (needed once LD can be traded, **[B]**): a weekly reward budget with a bounded multiplier locked at Embark, plus a per-account weekly earning band with rested carry-over. Drafted in archive v1 §6.

---

### 2.1 Direct player trade [A]

Players in the shared Sanctuary can barter eligible carried items or agree on an LD price. A sale transfers existing LD between accounts. Trade is available only in Sanctuary and uses server-verified ownership, item eligibility, inventory capacity and balance. A trade records both sides together in one committed operation. Active expedition gear and bound items cannot be traded.

P5 validates this with two clients and reconciles balances and items after retries and disconnects. Limit eligible gear in the Canto I content pack and review reward, price and trade volume during P6–P7. See the [P5 two-client checkpoint](planning/phases/P5_ONLINE_BACKEND_FOUNDATION.md#61-two-client-online-play).

## 3. Items and equipment [A]

### 3.1 Slots
Weapon (class-restricted) · Armor (class-restricted) · 2 Trinkets · Relic (later Cantos, **[B]**). Consumables and materials sit in the pack or storage.

### 3.2 Rarity
Common · Uncommon · Rare · Epic · Legendary · Mythic.
- **Rarity buys identity and complexity, not raw power.** The design power budget grows only ~40% from Common to Mythic. Higher rarities get more affixes, unique effects, and usually drawbacks. A fitting Rare can beat an unsuitable Legendary.
- Canto I: Common–Rare plus a few unique story items. Epic and above arrive in later Cantos.
- Mythic as *singular*, world-unique items: **[B]** idea (archive v1).

### 3.3 Item model
`id, definition, rarity, tier, affixes, unique effect, drawback/curse, lore text (team), owner, status, chronicle`.
**Curse** (optional stat) trades power for stress or corruption. Example (from the original concept):

> **The Last Eclipse** (Greatsword, Legendary): +12% crit, +8 accuracy, Curse 15%. Damage greatly increased while the wielder is below 30% HP, but they gain stress every turn. *(Later-Canto content. Kept as the reference for the item philosophy.)*

### 3.4 Item history
Each item records a Chronicle from day one (found where, by whom, carried on which expeditions, notable deeds, wielders who died, recovered from the fallen, burned). Storied items are valued for their history **without stat bonuses** (history granting stats is REJECTED). Display can be simple in Canto I.

### 3.5 Item loss and burning rules (D-06 confirmed at G1, revised by D-39 on 2026-11-26)

| Situation | Outcome |
|-----------|---------|
| Stored at the Sanctuary | Never at risk |
| Equipped by a survivor | Safe |
| Equipped by a character who dies | Becomes **Fallen**. After a **won** fight, a survivor may recover it into the pack (costs a slot and stress). In co-op the partner may loot it into their own pack. Gear nobody recovered stays on the corpse for **60 real-time minutes** after the expedition, recoverable through a same-map recovery contract, and then it is **burned** (D-39, 2026-11-26). |
| Pack items brought from home | Safe if anyone extracts or retreats. Burned on a wipe. |
| Loot found this expedition | Secured on extraction. **Forfeited** on Desperate Retreat or wipe (it was never owned, so nothing is burned). |
| Changing gear mid-expedition | Not allowed |

Why this model: it keeps permanent destruction central while turning a death into a dramatic choice ("I carried her blade out") rather than pure punishment. Alternatives considered: destroy-on-death (harsher), wipe-only loss (too soft), and open-ended corpse runs (REJECTED: exploitable, long-lived locks). D-39 allows only a bounded recovery: a server-owned 60-minute window on the same map and seed, after which the gear burns, so no lock outlives an hour.

**Burn definition:** in Canto I, burning is a permanent database destruction with an audit record and a Chronicle "tombstone". For an item minted as an NFT later, it must be a verifiable on-chain burn.

D-39 records custody from the originating adventurer through partner looting, Sanctuary recovery or expiry. A transfer preserves the instance ID. The journal and inventory commit together, and expiry burns only gear still on the corpse. [Hosted recovery contract](../contracts/recovery/v1.md).

### 3.6 Crafting, upgrades, salvage [B]
Planned for later Cantos. Rules of thumb already decided: Epic+ cannot be crafted (discovery stays meaningful), and there is no item insurance (REJECTED).

---

## 4. Item lifecycle (compact)

```mermaid
stateDiagram-v2
    [*] --> Unsecured: found in expedition
    Unsecured --> Owned: extraction
    Unsecured --> [*]: retreat / wipe (forfeited)
    [*] --> Owned: reward / purchase
    Owned --> Locked: Embark
    Locked --> Owned: survived / recovered
    Locked --> Fallen: wearer dies
    Fallen --> Locked: recovered
    Fallen --> Burned: unrecovered at end
    Locked --> Burned: wipe
    Burned --> [*]
```

---

## 5. Daily allowance [B]

- **Purpose:** let free and returning players always field a party, without creating a claim-and-sell loop.
- **Recommendation:** pay it as **Bound Dust**, a non-transferable, non-withdrawable credit spendable only on basic sinks (supplies, basic recruits, basic recovery). It is granted for *returning from an expedition* (not for logging in), banks a few days so breaks aren't punished, and has a balance cap. Because it never becomes tradable LD, it adds nothing to the tradable supply and is worthless to bot farms.
- Transferable daily LD is **REJECTED** (a sybil magnet and inflation source).
- **When needed:** only once LD has trade value. In Canto I, free Wayfarer recruits provide the same safety net.
- Whether Bound Dust is compatible with "one primary currency" needs confirmation: **OQ-10**.

---

## 6. Blockchain layer [B framework / C details]

CONFIRMED direction: blockchain integration and a player-driven economy. Solana is the *preferred* chain, not a final decision. **Timing and scope are not approved.** Nothing below is in Canto I.

### 6.1 What would go on-chain
| On-chain | Off-chain (game DB) |
|----------|---------------------|
| LD as a fungible token (if launched) | All gameplay state, combat, stress, progression |
| Existence and ownership of minted characters and items | Full stats, Chronicles (with periodic hash anchoring) |
| Status attributes (e.g., a character marked DEAD) | Market escrow state, ledger balances |

### 6.2 Proposed rules (carried from v1, not approved)
- **Mint on demand ("Inscription"):** only veterans and Rare+ items, by player choice and for a fee. Most items never become NFTs.
- **Locking:** minted assets are frozen on-chain while in an expedition, so they cannot be transferred to escape death or burning.
- **Dead characters' NFTs are not burned.** They become permanent records with zero gameplay use. Whether they stay transferable: OQ-08.
- **Marketplace (future):** only minted, available (not locked) assets can be listed in the proposed marketplace. Listed assets cannot change. A fee in LD, part of which is burned (a transfer to the treasury is not a burn). Direct in-game trade is specified in §2.1.
- **Anti-buy-to-win:** region access is gated by company progress, not character level. Traded veterans may arrive as "strangers" for a few expeditions (OQ-09).

### 6.3 Token supply and allocation [B]
The original illustrative allocation (players 40 / treasury 20 / development 15 / community 10 / liquidity 10 / team 5) and a revised proposal (45 / 20 / 12 dev / 8 team / 8 / 7, with vesting and a fixed supply with mint authority revoked) are recorded in archive v1 §9. **Neither is a decision.** Whether a token launches at all is a gate (Roadmap G3).

### 6.4 Deferred [C]
Mainnet launch · token economics simulation at scale · delegate-authority models for burning player-held NFTs · on-chain governance · royalties · withdrawal/KYC design · proof-of-reserves. Each needs legal review first.

---

## 7. Economic health and risk [B]

- `Net Supply Change = Emission − Actual Burn`. Track it from Canto I even while LD is off-chain, so the habits and data exist.
- Monitoring metrics: LIVE_OPERATIONS §6.
- Main risks once trade exists: bots/sybils, inflation, deflation that starves new players, whale concentration, and regulatory classification (securities, EU MiCA, gambling-like random rewards, AML). **No token launch without a legal review** (Roadmap G4).
