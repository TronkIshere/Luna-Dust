> **ARCHIVED — superseded on 2026-11-20 by the compact documentation set (see /README.md). Non-authoritative draft material, kept only as optional reference. Nothing here is canon or an approved requirement.**

# Luna Dust — Economy and Tokenomics

> Labels and glossary: [README.md](README.md). **All values are provisional and illustrative.** Nothing here is financial, investment, legal, or tax advice. This document makes **no claim** about the price or value of Luna Dust or any NFT, and the project must never make such claims publicly.
> Tuning methodology and the dashboard: [BALANCING_AND_ANALYTICS.md](BALANCING_AND_ANALYTICS.md). Chain mechanics: [TECHNICAL_ARCHITECTURE.md §10](TECHNICAL_ARCHITECTURE.md).

---

## 0. Economic principles (PROPOSED)

1. **The economy is a consequence of play.** LD comes from *completing and extracting* from dangerous expeditions, not from time online, kills, or logins.
2. **One tradable currency** (C-2). Everything else is either a non-tradable credit, a reputation track, or an ordinary game resource.
3. **Free players can always play.** The Company Stipend (Bound Dust) and free Wayfarer recruits guarantee a party can always embark.
4. **Emission is budgeted, sinks are real.** `Net Supply Change = Emission − Actual Burn`. Both are measured daily.
5. **Power cannot be bought.** LD buys preparation, recovery, access to services, and other players' assets. It never buys stats beyond what play provides, time skips, or revival.
6. **No financial promises.** No yield, no staking-for-rewards, no "earn" marketing.
7. **The chain is optional and late.** Phases 1–3 run the identical economy off-chain. On-chain LD is a later, gated decision (Roadmap Gate G4).

---

## 1. Currency and resource structure

### 1.1 The complete set (smallest system that works)

| Unit | Kind | On-chain? | Tradable? | Bound to | Consumable? | Purpose |
|------|------|-----------|-----------|----------|-------------|---------|
| **Luna Dust (LD)** | Primary currency | Phase 6+ (SPL token, if Gate G4 passes). Ledger-held in game. | Yes (Scale; wallet after withdrawal) | — | Spent at sinks | Core economic unit |
| **Bound Dust (BD)** | Non-transferable credit denominated in LD | **Never** | **No** | Account | Spent at approved sinks | Stipend, new-player support |
| **Faction Standing** | Reputation track | No | No | Account | **Not spendable** | Unlocks services, recipes, questlines |
| **Materials** (bone-ash, silver sap, antler, Argent alloy…) | Game resource | No | No (DEFERRED: material trading, OQ-24) | Account | Yes (crafting) | Crafting, upgrades, construction |
| **Supplies / consumables** | Game resource | No | No | Account | Yes | Expedition preparation |
| **Characters** | Asset | Optional (sealed) | Sealed only | Account if unsealed | — | Roster |
| **Equipment (Rare+)** | Asset | Optional (sealed) | Sealed only | Account if unsealed | — | Gear |
| **Equipment (Common/Uncommon)** | Asset | No | No | Account | — | Gear |

### 1.2 Rejected or deferred currencies

| Proposal | Decision | Reason |
|----------|----------|--------|
| Guild credits | DEFERRED (with Lodges, Phase 6) | No guilds at launch |
| Settlement vouchers | REJECTED | Duplicates LD and Bound Dust |
| Dungeon-specific marks | REJECTED for MVP | Materials already carry region identity. A second currency per region fragments the economy. |
| Event tokens | DEFERRED | Seasonal cosmetics can be earned directly |
| A second on-chain token (governance or "gem") | **REJECTED** | Violates C-2, doubles regulatory surface, and invites speculation |
| Premium currency bought with fiat | OPEN (OQ-21; business model) | If it exists it must be cosmetic-only and non-convertible to LD |

---

## 2. Phased reality of Luna Dust

| Phase | What LD is | Burn means | Withdrawals |
|-------|-----------|-----------|-------------|
| 1–2 | An offline/local soft currency (prototype) | Removed from balance | n/a |
| 3 | A server-side ledger currency | Ledger debit + `burned` accounting | None |
| 4 | Devnet SPL token + ledger (test only, no value) | Devnet token burn | Devnet only |
| 5 | Closed test (devnet, or ledger only) | Devnet burn | Devnet only |
| 6 (if G4 passes) | Mainnet SPL token + custodial ledger with 1:1 backing | On-chain burn from Custody, in daily batches | To linked wallet, Proven accounts only |

**If Gate G4 fails**, LD remains a ledger-only, non-withdrawable currency, and the game ships as a normal online RPG with an optional sealed-NFT collectible layer (or none). The design is complete either way.

---

## 3. Daily allowance: the Company Stipend (PROPOSED)

### 3.1 Options evaluated (brief §12.2)

| Option | Description | Advantages | Disadvantages | Verdict |
|--------|-------------|-----------|--------------|---------|
| 1. Transferable LD daily | Pay real LD every day | Simple, attractive | **Sybil magnet.** Creates a claim-and-sell loop. Direct inflation. Bot farms become profitable. Dominates income for casuals. | REJECTED |
| 2. Non-transferable off-chain credits | Bound Dust | **Zero token inflation.** Sybil-useless outside the game. Funds play, not selling. | Feels "lesser" if poorly presented | **Core of recommendation** |
| 3. Claimable LD, transferable after conditions | Vesting daily LD | A softer sybil surface | Still emission, and still a farm target once conditions are met. Complex. | REJECTED for the Stipend |
| 4. Hybrid | BD daily + a small, conditional LD component | Flexible | The LD component re-opens the farm | **Recommended: BD only.** LD comes from contracts. |

### 3.2 Recommended Stipend rules

| Rule | Value (provisional) |
|------|---------------------|
| Amount | **30 BD per day** |
| Trigger | Credited when the player **returns from an expedition** (any outcome, ≥ 4 rooms explored). This rewards play, not login. |
| Banking | Unclaimed days bank up to **3 days (90 BD)**. A weekend away costs nothing. |
| Founding Grant (new accounts) | First **14 days: 60 BD/day**, plus a one-time 100 BD |
| Balance cap | **300 BD**. The Stipend pauses at the cap (it is not lost). |
| Spend order | BD is spent **before** LD on eligible sinks |
| Eligible sinks | Supplies, Wayfarer upgrades and recruits up to Standard tier, Chapel/Tavern basic services, Common crafting, skill training rank II |
| Ineligible sinks | Inscription, The Scale (buy/sell), rerolls, building upgrades, Purification, rank III training |
| Expiry | None (beyond the cap) |
| Account age / progression scaling | None. A flat amount is fair and simple. Founding Grant only. |
| Seasonal adjustment | The amount may be adjusted per season (announced) |
| Sybil value | Zero outside the account. Farms gain only via expeditions → contract LD, which is guarded by Favor, Proven status, and bot detection (§6.5, §10). |

### 3.3 Sizing logic

- A Medium Tier-1 contract needs ≈ 20 LD of supplies (§6.2), so 30 BD funds about 1.5 casual expeditions per day.
- **Target:** for an engaged player (≥ 1 hour/day), contract LD income ≥ 3× Stipend value. For a casual (20–30 min/day), the Stipend covers most supplies, and contract income is a bonus that funds recruits and gear.
- **Daily allowance cost metric:** BD issued, plus *LD sink revenue displaced* (BD spent at sinks where LD would otherwise have been burned/recycled). Tracked in the dashboard.

---

## 4. Luna Dust utility

### 4.1 Necessary gameplay services (must remain affordable through play alone)

- Supplies (Provisioner)
- Recruitment (paid tiers)
- Basic stress recovery (Chapel, Tavern)
- Injury treatment
- Common/Uncommon/Rare crafting
- Skill training

### 4.2 Optional and depth services

- Building upgrades (with materials)
- Affix rerolls and item upgrades
- Moonmark Purification
- Scar treatment
- Collegium research (Temperament reading, relic identification)

### 4.3 Ownership and market services

- **Inscription** (sealing an asset)
- **The Scale** (buying other players' sealed assets; listing fees)
- Bind/Unbind network fees, if passed through (OQ-26)

### 4.4 Cosmetic (OQ-21)

- Lantern skins, Ossuary decor, banners, epitaph frames

### 4.5 Forbidden uses (REJECTED)

Buying stats directly · skipping Weeks or recovery time · resurrection or death insurance · item insurance · extra service slots beyond upgrade caps · rerolling expedition RNG · buying region access · paid random loot packs.

---

## 5. Sink price list (provisional)

| Sink | Price (LD) | BD eligible? | Notes |
|------|-----------|-------------|-------|
| Lantern Oil / Rations / Bandages | 2 each | Yes | GDD §4.3 |
| Herb Poultice / Pick / Holy Water / Skeleton Key | 3 / 4 / 5 / 6 | Yes | |
| Dust Candle (craft) | 8 + silver sap | No | Lore: Dust is literally burned. Its LD share burns at 100%. |
| Recruit — Wayfarer | 0 | — | At least 2 per Week |
| Recruit — Standard | 15–30 | Yes | By generated quality |
| Recruit — Gifted / rare trait | 40–80 | No | |
| Chapel Prayer / Penance | 10 / 14 | Yes | |
| Tavern | 10 | Yes | |
| Calm Draught | 12 | No | Instant (no Week) but +Moonmark |
| Injury treatment | 15 | Yes | |
| Scar treatment | 25 | No | |
| Skill training rank II / III | 20 / 45 | II only | |
| Craft Common / Uncommon / Rare | 8 / 18 / 40 + materials | Common only | |
| Affix reroll | 25 + materials | No | |
| Item upgrade (tier +1) | 60 + materials | No | |
| Building upgrade | 50–400 + materials + Weeks | No | Settlement progression |
| Purification (−20 Moonmark) | 35 + sacrifice of a Dust-infused item | No | The item is burned |
| Collegium Temperament Reading | 30 | No | |
| **Inscription** — character / Rare / Epic / Legendary item | 60 / 40 / 80 / 120 | No | Covers network costs. Anti-spam gate. |

---

## 6. Emission: where LD comes from

### 6.1 Emission sources

| Source | Status | Share of emission (target) |
|--------|--------|---------------------------|
| **Contract completion + extraction** | PROPOSED, primary | ≥ 85% |
| Boss first-kill bonuses (per Company, per boss, once) | PROPOSED | ~5% |
| Achievements (one-time, curated) | PROPOSED | ~3% |
| Faction questline steps (one-time) | PROPOSED | ~5% |
| Seasonal goals | PROPOSED | ~2% |
| Daily Stipend | **Not emission** (Bound Dust) | 0% |
| Per-kill rewards | **REJECTED** | — |
| Time-online rewards | **REJECTED** | — |
| NPC buyback of items or materials | **REJECTED** (it creates a bot-farmable faucet; loot value comes from crafting or player trade) | — |

Player-to-player trades are **transfers, not emission**.

### 6.2 Reward model per contract

```
LD_reward = Base[tier, length]
          × Completion        // 1.0 objective done; 0.3 incomplete extraction (exploration share); 0 retreat/wipe
          × Performance       // 0.9–1.1, bounded (e.g., rooms explored, no deaths bonus +5%)
          × MoonPhase         // 0.9–1.15
          × m                 // Reward Budget Factor, 0.6–1.25, locked at Embark
          × FavorRate         // 1.0 / 0.4 / 0.1 by weekly earnings band
```

**The reward preview (with `m` and MoonPhase) is locked at Embark.** Mid-expedition changes never alter a player's promised reward.

### 6.3 Evaluating the brief's placeholder rewards

The brief's ranges (Catacombs 5–15, Forest 15–35, Cathedral 35–70, Abyss 70–150) **do not account for expedition costs or death costs**. With any meaningful supply price, low tiers would be net-negative and high tiers would pay less per hour than mid tiers. What matters is the **ratio of rewards to sinks**, not absolute numbers.

**Proposed approach:** target *net LD per hour of play* rising about 1.4× per tier, after supplies and expected death costs.

| | T1 Catacombs | T2 Forest | T3 Cathedral | T4 Abyss |
|---|---|---|---|---|
| Medium contract duration (est.) | 45 min | 55 min | 65 min | 75 min |
| Supply cost S (party of 4) | 20 | 32 | 50 | 75 |
| Complete extraction rate (target) | 80% | 68% | 58% | 48% |
| Incomplete extraction rate | 12% | 17% | 20% | 22% |
| Character death rate per expedition-slot | 3% | 6% | 9% | 13% |
| Replacement cost per death (recruit + Common kit) | 25 | 40 | 70 | 110 |
| **Base reward, Medium, complete (proposed)** | **40** (30–50) | **82** (65–100) | **165** (135–195) | **330** (260–400) |
| Brief placeholder | 5–15 | 15–35 | 35–70 | 70–150 |
| Expected gross | 33.4 | 59.9 | 105.6 | 180.2 |
| Expected net after S and deaths | 10.4 | 18.3 | 30.4 | 48.0 |
| **Net LD / hour** | **≈ 14** | **≈ 20** | **≈ 28** | **≈ 38** |

- Length multipliers: Short ×0.6, Medium ×1.0, Long ×1.5 (with supply costs scaled the same way).
- Abyss depth: rewards ×(1 + 0.15 × (depth − 1)).
- These numbers are a **starting hypothesis** for the Phase 5 simulation, not a decision (OQ-11).
- Item drops (sealed or sealable) add value through *player trade*. This is not emission.

### 6.4 Favor: the per-account weekly earning band (anti-bot, anti-grind)

| Weekly contract LD earned | FavorRate |
|---------------------------|-----------|
| 0 – 1,200 | 1.0 |
| 1,200 – 2,400 | 0.4 |
| > 2,400 | 0.1 |

- **Rested Favor:** unused full-rate Favor carries over to the next week (up to 1 extra week, so a cap of 2,400 at full rate). Returning players are rewarded, not punished.
- 1,200 LD/week ≈ 6–8 hours/week of T3 play at m = 1. Above that, play still progresses characters, loot, and Renown. Only the LD faucet tapers.

### 6.5 The Reward Budget Factor `m`

- Each week has an **emission budget** `B_w = ReserveRelease_w + RecyclePool_w` (§9).
- Projected emission `E_w` is forecast from the trailing 4 weeks.
- `m_next = clamp(m × (B_w / E_w)^0.5, 0.6, 1.25)`, changing by at most **±10% per week**, published weekly in advance ("*This week's Dust yield: 0.94*").
- If `m` hits the floor for 4 consecutive weeks, the system escalates to manual levers (§12).
- Before the token exists (Phases 3–5), `m` is still computed against a simulated budget, so the controller is tested.

### 6.6 Emission limits by actor (provisional)

| Limit | Value |
|-------|-------|
| Max contracts with LD reward per account per day | 8 |
| Max boss-first-kill bonuses | Once per boss per Company |
| Night's Contract (daily) | 1 attempt. Small reward (≈ T-equivalent Short). |
| New accounts (< 7 days) | FavorRate full band 600 instead of 1,200 |

---

## 7. Sinks: where LD goes

### 7.1 Destinations (definitions)

| Destination | Meaning | Changes total supply? |
|-------------|---------|-----------------------|
| **Burn** | Destroyed. On-chain token burn (Phase 6) or a ledger debit recorded as burned (Phases 3–5). | **Yes, reduces it** |
| **Recycle Pool** | Returned to the Player Reward budget for future emission | No (it is re-emitted later) |
| **Treasury** | Ecosystem treasury (multisig). Spending is governed and reported. | No |
| **Operations** | Pays operating costs (network fees, infrastructure) | No |
| **Escrow** | Temporarily held (marketplace pending sale) | No |
| **Player transfer** | Marketplace sale proceeds to the seller | No |

**A transfer to the Treasury is not a burn.** Dashboards report the two separately.

### 7.2 Default sink split (provisional)

| Sink class | Burn | Recycle | Treasury | Operations |
|-----------|------|---------|----------|-----------|
| NPC services and supplies (default) | 40% | 35% | 15% | 10% |
| Dust Candle LD component | 100% | — | — | — |
| Inscription | 20% | 10% | 20% | 50% (network costs) |
| Marketplace fee (§8.3) | 40% | 30% | 15% | 15% |
| Purification | 60% | 20% | 10% | 10% |

- The **burn share is the main long-run lever** against inflation. The **recycle share** keeps rewards sustainable after the reserve depletes.
- BD spent at sinks has no LD destination. It simply disappears (it is not supply).

### 7.3 Net supply model

```
Net Supply Change (day) = Emission(contracts + one-time rewards) − Burn(sinks + marketplace + purification)
Circulating Supply      = Σ player ledger balances + Σ player wallet balances (on-chain, Phase 6)
Reward Pool Health      = Reserve remaining + Recycle Pool balance
```

**Target band:** across a season, burn ≈ 30–60% of emission (mild net inflation matching new-player growth). Persistent burn > emission (deflation) is also unhealthy, because it starves new players (§12).

---

## 8. Player-driven marketplace: The Scale (PROPOSED; Phase 4)

### 8.1 What can be traded

- **Sealed** characters (status ALIVE and AVAILABLE; DEAD per OQ-08)
- **Sealed** weapons, armor, trinkets, relics (AVAILABLE)
- Not tradable: unsealed assets, BD, materials (OQ-24), consumables, mementos, Standing

### 8.2 Flows

| Action | Rules |
|--------|-------|
| **List** | The seller picks the asset (must be `AVAILABLE`, not `LOCKED`, `RECOVERING`, or `FALLEN`), a price in LD, and a duration (1–14 days). The asset → `LISTED`. Sealed: the seller signs a Transfer Delegate approval for the marketplace authority. A **state hash** of the asset's stats/affixes/Chronicle head is snapshotted. |
| **While listed** | Cannot embark, upgrade, reroll, or unbind. The visible state is frozen to the snapshot. |
| **Buy** | The buyer's LD (ledger, not BD) is moved to escrow. The server re-verifies the state hash, ownership, and status. The chain service transfers the NFT via delegate. On confirmation: seller credited (price − fee), fee split per §7.2, asset ownership updated, Chronicle entry. The buyer's new character receives *Stranger* (GDD §10.2). |
| **Failure** | If the on-chain transfer fails after retries → escrow refunded, listing cancelled, both parties notified |
| **Cancel** | Any time unless a purchase is in escrow |
| **Expiry** | Returns to `AVAILABLE`. The delegate is revoked. |
| **History** | Every listing, sale, cancel, and price is public in the asset's Chronicle and the market history |

### 8.3 Fees

- Brief illustration: 2% fee, split 50% burn / 30% treasury / 20% operations.
- **Proposed:** **2.5% seller fee**, split 40% burn / 30% recycle / 15% treasury / 15% operations.
  - Routing part of the fee to **recycle** funds future player rewards from trade activity rather than only emission.
  - The burn share is slightly lower than the brief's, because the default NPC sinks already burn 40%. The marketplace is not the main sink.
  - Trade-off: a higher fee curbs wash trading and adds sinks, but pushes trades off-platform (to external marketplaces once assets are withdrawn). 2.5% is in line with common market fees.
- External marketplaces: royalties on secondary sales (Core Royalties plugin) are **OPEN (OQ-25)**. Royalty enforcement is a complex trust and legal question.

### 8.4 Restrictions and fraud prevention

| Risk | Control |
|------|--------|
| Transfer during expedition | Sealed assets are on-chain frozen while `LOCKED`. Listing requires `AVAILABLE`. |
| Bait-and-switch (stats change after listing) | State hash snapshot. Modifications are blocked while listed. The purchase verifies the hash. |
| Wash trading / self-dealing | Fee cost. Linked-account detection (device, payment, wallet graph). Flagged trades excluded from price indexes. |
| New-account mule farming | Accounts must be **Proven** to *sell* (§10). New accounts can buy. |
| Rapid flipping bots | 72-hour hold after acquisition before re-listing |
| Price manipulation for dead/legend items | Display median and last-sale prices. No algorithmic "floor" marketing. |
| Phishing via fake listings off-platform | The client only shows on-platform listings. Wallet prompts show asset IDs clearly. |
| Scam names/descriptions | Names are filtered. Descriptions are system-generated (Chronicle) only. |

### 8.5 Price discovery

Market pages show: last sale, 30-day median by asset class/rarity/tier, the item's Chronicle and Renown, the character's level/traits/Scars/stress/Moonmark, and the previous owners (account display names). **No price predictions, no "investment" language, no price charts on gameplay screens.**

---

## 9. Token supply and allocation (PROPOSED; only relevant if Gate G4 passes)

### 9.1 Supply model

| Option | Pros | Cons | Verdict |
|--------|------|------|---------|
| **Fixed max supply, mint authority revoked after genesis** | Verifiable and credible. No surprise inflation. | Reserve depletion must be planned. Less flexible. | **Recommended** |
| Controlled emission (mint authority kept, program-capped) | Flexible for growth | Trust burden. Governance risk. Regulators may view the issuer as active. | Alternative |
| Elastic supply | — | Complex, speculative-feeling | REJECTED |

- **Proposed max supply:** 1,000,000,000 LD, 6 decimals (displayed with up to 2).
- **Mint authority:** used once at genesis into allocation vaults, then **revoked**.
- **Freeze authority:** **OPEN (OQ-27).** Revoke for credibility, or keep under multisig for sanctions/compliance. Requires legal input.
- **Burn:** tokens burned are gone. Supply only declines after genesis.

### 9.2 Is the supply size reasonable? (derivation)

```
Annual gross emission ≈ DAU × contracts/day × avg reward × 365
Example: 5,000 DAU × 1.5 × 40 LD × 365 ≈ 110 M LD/year (gross)
Recycling (≈35% of sink LD; sinks ≈ 70% of emission) returns ≈ 25% of emission → net reserve draw ≈ 82 M/year
```

With a 45% player reserve (450 M) and a declining release schedule (§9.4), this supports a mid-size game (≈ 3–8k DAU) for 6–8 years with `m` near 1. **Rapid growth** beyond that is absorbed by `m` (down to 0.6) and then requires the **Dust Index** lever (§12.2).

### 9.3 Allocation

| Bucket | Brief (illustrative) | **Proposed** | Vesting / control | Rationale |
|--------|---------------------|-------------|------------------|-----------|
| Player Reward Reserve | 40% | **45%** | Program-controlled weekly release (§9.4) | Players are the economy. Most supply should reach them through play. |
| Ecosystem Treasury | 20% | **20%** | Multisig (e.g., 3-of-5 including independent signers). Spend proposals. Quarterly public reports. | Long-term operations, grants, emergency reserves |
| Development | 15% | **12%** | 48-month linear monthly vesting, time-locked | Runway. Reduced to fund the player reserve. |
| Team | 5% | **8%** | 12-month cliff, then 36-month linear | Honest team allocation with long vesting. (The brief's 5% team plus 15% "development" blurred insider share. Total insider share remains 20%.) |
| Community and Partnerships | 10% | **8%** | 24-month release, tied to playtest participation, creators, bug bounties. **No airdrop farming.** | |
| Liquidity | 10% | **7%** | Only if a listing decision is made. Locked LP. | Large upfront liquidity invites speculation and is a regulatory risk |
| Investors | — | **0% / OPEN (OQ-28)** | — | No investor round is known. If one exists, it must come from Team/Development/Treasury, not players. |

### 9.4 Player Reward Reserve release schedule (provisional)

| Year | 1 | 2 | 3 | 4 | 5 | 6 | 7 | 8 | Long tail |
|------|---|---|---|---|---|---|---|---|-----------|
| % of reserve | 18 | 16 | 14 | 12 | 10 | 9 | 8 | 7 | 6 |

Released weekly into the emission budget. Unused budget stays in the reserve (it is not burned and not given to the treasury).

### 9.5 Transparency and custody

- Public addresses for every allocation vault, the Custody account, the Treasury, and the Recycle Pool.
- **Custody invariant:** `on-chain Custody balance ≥ Σ player ledger LD + pending withdrawals`. Published daily (proof of reserves) with a Merkle tree of balances that lets players verify inclusion.
- Daily burn batches are published with transaction signatures.
- Quarterly economy reports: emission, burn, recycle, treasury flows, and concentration.

### 9.6 Emergency controls

| Control | Scope | Safeguards |
|---------|-------|-----------|
| Pause withdrawals | Game ledger → wallet | Multisig + time-limited (72h default) + public notice |
| Pause The Scale | Listing/buying | Ops on-call. Auto-triggered by anomaly detectors. |
| Freeze emission (`m = 0`) | Contract LD rewards | Only on exploit detection. Max 7 days without a public post-mortem. |
| Rollback | **Ledger only, never chain**. Limited to exploit-derived balances and logged publicly. | Never used to revive characters or restore burned items (C-1, C-3). Exception: restoring an asset destroyed by a *verified server bug*, published in the bug-restoration log. |

---

## 10. Withdrawal, deposit, and sybil resistance

| Rule | Value (provisional) |
|------|---------------------|
| **Proven** status (required to withdraw LD or to sell on The Scale) | Account age ≥ 21 days, ≥ 15 successful extractions, ≥ 1 Tier-2 contract completed, no open fraud flags. Identity verification may be legally required (OQ-29). |
| Withdrawal minimum / daily cap | 100 LD / 2,000 LD (raised with account history) |
| Withdrawal cooldown | 24h after linking a new wallet. 72h after a password or 2FA change. |
| Deposits | Credited after finalized confirmation |
| Bot detection | Behavioural telemetry (input timing, action entropy, session regularity), server-side action plausibility, device fingerprinting, CAPTCHA on anomaly. Graduated response: Favor reduction → manual review → suspension. |
| Sybil economics | BD worthless outside the account. LD faucets require real expeditions. Favor caps per account. Proven thresholds before withdrawal. Linked-account detection. |

---

## 11. Regulatory, legal, and ethical risks (summary; **not legal advice**)

A blockchain-integrated game with a transferable currency faces serious, jurisdiction-specific risks. **A qualified legal review is a hard gate before Phase 6** (Roadmap G5).

| Area | Risk | Design mitigations (to be validated by counsel) |
|------|------|--------------------------------------------------|
| Securities law (e.g., US investment-contract tests) | A token sold with expectations of profit from the team's efforts | No token sale by the studio. No yield or staking. No price marketing. Utility-first. Emission only through gameplay. |
| EU MiCA and similar regimes | Public offering or admission to trading may require a crypto-asset white paper. Custody/exchange services may require CASP authorisation. | The custodial ledger and The Scale may count as regulated services. Counsel must determine structure. |
| AML / KYC / sanctions | Withdrawals and the marketplace can be used for laundering | Proven status, withdrawal caps, sanctions screening, KYC where required |
| **Gambling** | Paid entry (LD supplies) + random outcomes (loot with tradable value) could resemble gambling in some jurisdictions | No paid random packs (REJECTED). BD allows free entry. Expedition outcomes are skill-driven. Jurisdictional review. Age gating. |
| Consumer protection | Misleading value claims, irreversible losses (burns) | Clear burn warnings at Embark ("These sealed items are at risk of permanent destruction"). No value claims. |
| Tax | Players may owe tax on trades/withdrawals | Provide transaction history exports. No tax advice. |
| Data protection (e.g., GDPR) | Wallet addresses linked to accounts are personal data. Blockchains are immutable. | Never write personal data on-chain. Display names only off-chain. |
| Platform policies | Some storefronts prohibit blockchain/NFT games (Steam has prohibited them since 2021). Mobile stores restrict NFT functionality. | OQ-05: distribution strategy. A possible chain-free build for restricted storefronts. |
| Age ratings | Crypto features can affect ratings | Rating consultation |

---

## 12. Sustainability scenarios and levers

### 12.1 Levers (ordered from least to most intrusive)

1. `m` (automatic, bounded ±10%/week)
2. Favor thresholds
3. Sink burn share (within 25–60%)
4. Recycle share
5. New optional sinks (cosmetic, settlement projects, seasonal Ossuary monuments)
6. Stipend amount (affects demand for LD sinks, not supply)
7. Prices (with notice)
8. **Dust Index** (structural, §12.2)

### 12.2 The Dust Index (PROPOSED for Phase 5 evaluation, OQ-12)

Internally, rewards and NPC prices are defined in **Measures** (balance units). `LD = Measures × k`. `k` is adjusted slowly (±5% per season at most) so that if emission budgets tighten (growth) or loosen, *both rewards and prices* scale together and gameplay balance is unchanged. This decouples game balance from token supply. Risk: player confusion. Mitigation: players only ever see LD. `k` changes are announced seasonally.

### 12.3 Scenarios

| Scenario | Symptoms (metrics) | Automatic response | Manual response |
|----------|--------------------|--------------------|-----------------|
| **Low player population** | Emission ≪ budget. Thin market liquidity. | `m` rises to 1.25 | Promote PvE events. Reduce the marketplace hold. Do not add emission to "pump" activity. |
| **Rapid growth** | Projected emission ≫ budget | `m` falls toward 0.6 | Dust Index `k` down. Open new sinks. Stagger region unlocks. |
| **High activity per player** | Favor bands saturated. Grinders hit 0.1 rates. | Favor taper | Check for bots. Add non-LD rewards (cosmetics, Renown). |
| **Low activity per player** | Balances stagnate. Sink revenue falls. | — | Content and events. Never punitive decay. |
| **Bot exploitation** | High-regularity sessions, unusual extraction rates, clustered accounts | Detection → Favor reduction | Bans, withdrawal holds, ledger rollback of exploit-derived LD (never chain rollback) |
| **Whale concentration** | Top 1% hold > 40% of circulating LD. Market dominated by a few. | — | Marketplace hold times, listing caps per account per day, and more single-player value (no PvP means whales cannot dominate *content*) |
| **Falling demand for LD** | Sink revenue down. Market volume down. | — | Content-driven sinks (settlement projects), seasonal Ossuary monuments. **No buybacks with treasury to support price** (REJECTED: price support). |
| **Excessive emission** | Net supply growth > target band for 4+ weeks | `m` down | Raise the burn share. Lower base rewards for the next season (announced). |
| **Excessive burning** | Burn > emission for 4+ weeks. New-player balances too low. | `m` up | Lower the burn share. Raise the recycle share. Make the Founding Grant more generous. |

### 12.4 Token flow

```mermaid
flowchart LR
    RR[(Player Reward<br/>Reserve)] -->|weekly release| EB[Emission Budget]
    RP[(Recycle Pool)] --> EB
    EB -->|contract rewards × m × Favor| PL[Player Ledger<br/>balances]
    PL -->|NPC sinks| SPLIT{Sink split}
    SPLIT -->|burn| BURN[[Burned<br/>supply ↓]]
    SPLIT -->|recycle| RP
    SPLIT -->|treasury| TR[(Treasury<br/>multisig)]
    SPLIT -->|ops| OPS[(Operations)]
    PL -->|buy on The Scale| ESC[(Escrow)]
    ESC -->|price − fee| PL2[Seller ledger]
    ESC -->|fee| SPLIT
    PL <-->|withdraw / deposit<br/>Proven only| W[Player wallet<br/>on-chain]
    STIP[Company Stipend] -->|Bound Dust| BD[BD balance]
    BD -->|eligible sinks| VOID[[consumed<br/>not supply]]
```

### 12.5 Daily settlement batches (Phase 6)

1. Daily close: compute ledger deltas for emission, burn, recycle, treasury, and ops.
2. On-chain: Reserve → Custody (emission top-up), Custody → burn (burn total), Custody → Recycle/Treasury/Ops vaults.
3. Publish the batch report with signatures. Verify the custody invariant.
4. Any mismatch halts withdrawals automatically until reconciled.

---

## 13. Simulation requirements (detail in Balancing §6)

Before any mainnet decision, an agent-based simulation must run **1,000–10,000 simulated players over 180 days** with archetypes (casual, regular, grinder, collector/trader, whale, bot farm), using expedition outcome distributions produced by the real Rules Engine. It must show:

- Net supply growth stays within the target band under baseline, growth, and decline scenarios.
- Free players (BD + contract LD only) reach Tier 3 within the target play time (Balancing §3.4).
- Bot farms are bounded. Under worst-case zero detection, extractable LD per bot account per week stays within the Favor cap after the Proven delay. Under a 50% detection assumption, the expected value of a farm of N accounts is negative once the setup cost per account is counted.
- The top-1% LD concentration is < 40% at day 180.
- Reserve runway is ≥ 6 years at base growth.
