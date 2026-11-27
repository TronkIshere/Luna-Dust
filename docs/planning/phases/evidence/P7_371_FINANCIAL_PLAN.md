# Luna-Dust financial plan and economy design

2026-11-28 · [#371](https://github.com/TronkIshere/Luna-Dust/issues/371) follows the [OQ-21 business model](../../../OPEN_QUESTIONS_AND_DECISIONS.md#oq-21-business-model-decision) and the [Phase 9 economy direction](../../../OPEN_QUESTIONS_AND_DECISIONS.md#economy-direction-and-adr-10-p9-decision-record).

Mainline Cantos stay free. Fund the next chapter against cash the studio can use. Introduce economic features when they make expeditions, ownership or community participation better. The player-facing goal is useful, attainable purchasing power in game. External token price and returns remain uncertain.

## For reviewers

| Question | Answer |
|---|---|
| Why will people return? | Tactical risk gives players a reason to start another expedition. Authored Cantos give them a reason to return after a break. Chronicle and World Director events give their company and community a history worth keeping. Measure these behaviors before scaling production. |
| How are free chapters funded? | Qualify every Canto against an unrestricted cash budget with zero assumed crypto proceeds and a visible operating reserve. Optional revenue can extend the runway after receipts settle. |
| What does Solana contribute? | A future player-controlled item bridge can preserve the provenance and portability of earned gear while the game enforces one usable copy. The shipped game can run with the chain off. |
| What prevents inflation and pay-to-win? | Govern gear and LD as separate inventories, monitor starter affordability, constrain farming and compare entire bought versus earned loadouts. Test changes in the ledger and on devnet first. |
| What is already established? | Free mainline Cantos are decided under OQ-21. Phase 9 verified the simulated Solana boundary. The figures below demonstrate the planning method. Actual studio cash, repeat play, market demand and future revenues require evidence. |

## 1. Cash required for a free Canto

Maintain a monthly cash sheet in the studio's operating currency. Update it at each Canto scope review and at month-end. Date every input and record its source and payment timing.

| Input | How to estimate and treat it |
|---|---|
| Opening unrestricted cash | Reconcile to the studio's available cash. Track any restricted grant or community fund separately. |
| Content and release costs | Estimate paid days × contracted day rate for writing, engineering, art, audio, localization and QA. Add contractor milestones, licensing, accessibility checks and release packaging. Track founder time separately to show the full production cost even when it does not consume cash. |
| Monthly operating costs | Enter hosting and backups, support, moderation, payment and software costs, and a contingency sized to the risks actually accepted. Add security audit, compliance, on-chain fees, market monitoring and fraud response only in the applicable marketplace scenario. |
| Committed inflows | Record signed funding and scheduled receipts by month. Apply any restrictions. Keep unsigned grants, expected sponsorships and unsigned creator arrangements outside committed funds. |
| Earned inflows | Enter settled net cosmetic or supporter receipts, then net marketplace fees only if the relevant feature is approved and revenue is realized. Track refunds, payouts to others and taxes separately. Treat token balances and unsold NFTs as assets with uncertain realizable proceeds, separate from operating cash. |

For each month, **closing cash = opening cash + cash received − production payments − operating payments**. The next month starts with that closing balance. Identify the lowest month-end balance and the first month it falls below the reserve. Define the reserve before greenlighting a new Canto. Before committing scope, check both the no-crypto and cost-overrun cases. If the no-crypto case fails, reduce scope, change timing or secure more unrestricted cash.

### Worked example in USD

All figures below are illustrative. No actual cash balance, commitments, rate card, costs, or revenue have been verified. Example starting cash is **$24,000** and the illustrative reserve is two months of steady operating costs. Production spending and receipts are spread evenly for illustration. Replace them with actual payment dates before using the model.

| Four-month scenario | Canto production | Monthly operations | Monthly settled receipts | Month 1 / 2 / 3 / 4 closing cash | Required closing reserve |
|---|---:|---:|---:|---|---:|
| Zero crypto, no other receipts | $12,000 | $2,000 | $0 | $19,000 / $14,000 / $9,000 / $4,000 | $4,000 |
| Future marketplace, conditional and approved | $12,000 | $2,000 | $1,000 net marketplace fees | $20,000 / $16,000 / $12,000 / $8,000 | $4,000 |
| Cost overrun with no receipts | $14,400 | $2,500 | $0 | $17,900 / $11,800 / $5,700 / −$400 | $5,000 |

The zero-revenue case hits the reserve exactly. The stress case needs **$5,400** in added unrestricted cash or equivalent cost cuts before commitment to deliver the same scope and preserve its reserve. With no new production or receipts after month four, the ending balances in the first two examples cover two and four months of ordinary operations. That money still has to fund any subsequent Canto work.

For marketplace sensitivity, **required genuine monthly trading volume = uncovered monthly cash need ÷ effective net fee rate**. At an illustrative 2% net rate, $50,000 of genuine monthly trades yields $1,000. A $3,000 monthly shortfall requires $150,000. At 1% it requires $300,000. Net rate means the studio's settled cash after burn, royalties, community allocations, trade-related charges and refunds. Count fixed market overhead in operating costs once. Use settled cash after conversion and applicable taxes. Wash trades, gross transaction volume, a token sale announcement and a marked-up treasury balance do not count as revenue. No fee rate or launch is approved by these examples.

### Twelve-month zero-revenue case

This example starts independently of the four-month example. Two chapters cost $12,000 each, operations cost $2,000 a month and the year-end reserve is $4,000. The cash requirement is **$52,000**, assuming no receipts. The builds run in months 1–4 and 7–10. That schedule is an example for cash planning rather than a published delivery commitment.

| Quarter | Work and cash timing | Production | Operations | Closing cash |
|---|---|---:|---:|---:|
| Q1 | Build the first chapter | $9,000 | $6,000 | $37,000 |
| Q2 | Finish and release the first chapter, support players, review scope | $3,000 | $6,000 | $28,000 |
| Q3 | Build the second chapter if its funding and delivery checks pass | $9,000 | $6,000 | $13,000 |
| Q4 | Finish the second chapter, support players and plan the next cycle | $3,000 | $6,000 | $4,000 |

At $24,000 starting cash, the same full-year schedule has a $28,000 funding gap against the reserve. Plan around the funded chapter. Re-scope, defer or secure additional funding before authorizing the next one. A two-month reserve only protects ordinary operations for that period. It does not buy another Canto.

### Revenue experiments and review cadence

| Stage | Cash planning rule | Evidence to proceed |
|---|---|---|
| Free release | Studio funding and signed support are the base case. Treat Solana outreach and grant applications as pipeline. | Work breakdown and dated cost estimates, unrestricted cash verified, launch and moderate ongoing costs funded. |
| Optional paid support | Test deterministic cosmetic or supporter offers only on a permitted channel. Keep story access and combat power outside the purchase. | Use actual paying players, net receipts per buyer, refunds and staffing cost. Check repeat play among non-paying players before expanding. |
| Off-chain trading | Budget feature development and moderation as costs. Use the first tests to establish demand and measure abuse. | Organic repeat counterparties, acceptable recovery times for new players, stable inventory and ledger reconciliation. |
| Real-value revenue | Model marketplace conversion, custody, platform constraints, specialist coverage and outages. Include only collected, unrestricted funds in the operating plan. | G3/G4 acceptance, policy clearance and measurable demand sufficient to support the operating burden. Pause expansion when realized net proceeds lag ongoing costs. |

Assign the owner a monthly cash review and a quarterly scope decision. Reconcile commitments against actual cash, recalculate the reserve breach month, and refresh the cost ranges. Review player return and affordability alongside receipts. If cash is tight, reduce a chapter's asset scope or delay it before relying on speculative income. If return is weak, improve the expedition or release cadence before spending on acquisition. If trade volume is high but concentrated, investigate the trades and payer advantage before using the volume for forecasts.

## 2. Demand starts with what players care about

| Player motivation | Product mechanic | What to validate |
|---|---|---|
| Care about the company and its history | Chronicle records consequential expeditions, survivals and losses. A defeated character's story remains accessible. Start by testing a memorial, portrait or legacy record that confers no combat power. Playable character NFTs and trading of living veterans require separate decisions under OQ-08/OQ-09. | Can players name a character they care about? Do they revisit or share the record without a reward? Does a collectible make the memory more valuable to them? |
| Feel pride in an earned weapon | Show where the item came from, what the player risked and which expeditions used it. Test off-chain trading first. Then test a weapon bridge that preserves provenance, keeps objects outside the expedition while on chain, and restores eligible ownership once on deposit. | Do players remember the item, understand its provenance and choose to keep, trade or use it without token incentives? Verify exclusivity and reconciliation through [#283](https://github.com/TronkIshere/Luna-Dust/issues/283). |
| Improve the next expedition | Test LD spending on meaningful choices such as crafting, scouting or supplies. Preserve affordable recovery after a failed run. More powerful gear carries meaningful drawbacks, with stacking limits and equivalent options available through play. | Can a non-paying player assemble a competitive loadout in a reasonable number of runs? Compare time to obtain equivalent gear, win and extraction rates by role and encounter, and the advantage from switching between many loadouts. |
| Return for the world and for other people | Publish free Cantos and use optional World Director events between chapters. Explore creator showcases, guides and guild challenges. If funding is later approved, report creator and community spending separately from development money. | Measure voluntary second runs, return around new content, genuine repeat traders, and participation by people without wallets. Establish targets from observed baselines before scaling. |

Keep fair warning, meaningful retreat and recovery routes. Apply the same loss rules to purchased and earned eligible gear. Keep store offers away from death screens and preserve the permadeath rules. Designing losses to increase purchases would undermine trust and make the economy dependent on frustration.

## 3. Supply controls and inflation

Track **gear and LD as separate inventories**. Permanent loss consumes usable equipment and can create demand for replacements. When a player pays another player for replacement gear, LD changes hands. A dedicated burn or permanent ledger sink is needed to reduce LD supply. A fee paid to a treasury remains transferable money until actually removed from circulation.

- **Gear stock by tier** changes with new drops and crafting, minus permanent destruction and retirement. Record bridge movements separately. If a weapon is out on chain and unavailable in game, it leaves playable inventory temporarily. Count it once in consolidated ownership. An NFT consumed as part of deposit is a bridge bookkeeping operation when the same item returns to play.
- **Spendable LD** changes with new awards and other issuance, minus permanently removed LD. Record transfers, operator corrections, bound balances and bridge reserves separately. Treat conversion between ledger and chain representations as zero net issuance only when the matching units are locked or extinguished and reconcile to the same event. Compare a ledger-only baseline with optional limited transferability before deciding OQ-10.
- **Fee split** uses separate entries for seller proceeds, gross fees, studio revenue, royalties, community allocation and any burn. Prefer small or zero fees in early off-chain tests to measure demand. A later fee must clear both studio economics and player affordability checks. Test different splits; keep allocation rates and eligible tokens open.
- **Triggers** use purchasing power and access, not price appreciation. If basic gear gets materially more expensive or fewer new players can re-equip after a loss, raise availability or reduce replacement pressure before tightening supply. If farming dominates issuance, limit anomalous rewards or eligible issuance and investigate abuse. If trade is thin, improve useful inventory and matching before changing fees.

### Example stress tests

These are deliberately simplified example flows per test period. They illustrate what to measure and are neither live data nor recommended rates.

| Test | LD issued / permanently removed / net | Gear created / destroyed / net | Expected review |
|---|---|---|---|
| Baseline | 10,000 / 9,000 / +1,000 | 100 / 90 / +10 | Compare basic gear prices in LD, replacement runs and unique marketplace participants. |
| Bot farm | 25,000 / 9,000 / +16,000 | 100 / 90 / +10 | Trace excess issuance to account cohorts and repeatable reward paths. Test rate limits, settlement deduplication and reviewed withdrawal limits. |
| Loss spike | 10,000 / 9,000 / +1,000 | 100 / 160 / −60 | Confirm that gear scarcity worsens independently of LD issuance. Compare entry-level stock, time to recover, repeat runs and churn after losses. |
| Whale or thin market | 10,000 / 9,000 / +1,000 | 100 / 90 / +10 | Same supply numbers can coexist with concentrated ownership, large spreads or little trading. Inspect related-account reversals, unique counterparties, loadout breadth and non-payer progression. |

Review weekly cohorts and compare supply, affordability and player return before changing rules. Break out gross issuance, sinks, net issuance and balances by relevant currency and cohort. Report trade volume from unrelated counterparties. Watch price and quantity for a basket of basic gear, median runs to re-equip, trade concentration and loss rates by expedition tier. Publish changes prospectively and record the reason.

## 4. What to carry forward from Axie

- Axie Origins offered free starters, reducing entry friction. Luna-Dust applies that lesson to full mainline story access and the ability to learn and play with friends without buying assets. [Axie Origins announcement](https://blog.axieinfinity.com/p/origin)
- Axie's Community Treasury receives revenue from marketplace and in-game activities. Take the lesson about transparent allocation for creators and community projects. Treat treasury funds, studio cash and burn as separate accounts. [Axie governance and treasury](https://blog.axieinfinity.com/p/the-next-chapter-of-axie-governance)
- Axie introduced SLP issuance and supply controls, then stopped SLP emissions in Origins in January 2026 because the reward structure enabled automated farming. Validate what players voluntarily spend on and how rewards can be farmed before making earnings transferable. Avoid pricing promises and do not assume tighter supply will fix weak player demand. [SLP monetary policy](https://blog.axieinfinity.com/p/slpcap) · [Sky Mavis history](https://support.axieinfinity.com/hc/en-us/articles/21397975338523-Lunacian-Homecoming-Navigating-the-History-of-Axie-Infinity-for-New-and-Returning-Players)

## 5. Delivery and decision gates

1. **Product and pitch.** Demonstrate one compelling expedition, one weapon's history and one observable ownership transition. Put the zero-crypto funding case and actual player evidence on the pitch. Track unmeasured assumptions transparently.
2. **Before Canto budgeting.** The owner replaces sample cash figures with committed inputs, selects a reserve and accepts Canto scope against the base and stress cases.
3. **Before G3.** Use [#120](https://github.com/TronkIshere/Luna-Dust/issues/120) as evidence for ledger correctness and the Phase 9 gap analysis for the economy experiment. Run the scenario tests above against beta observations. Agree thresholds for accessibility, ownership concentration, farming and reconciliation before deciding whether transferable LD makes sense. If the trade-off fails, keep LD in the ledger.
4. **Before G4 and real-value release.** Complete the [Phase 9 gaps](../../SOLANA_REAL_INTEGRATION_GAPS.md), including legal and storefront review, independent security audit and rehearsed controls. Require a separate decision for any real-valued NFT or token activity. This financial plan does not authorize a launch, a token sale, a royalty rate or real-money transactions.
