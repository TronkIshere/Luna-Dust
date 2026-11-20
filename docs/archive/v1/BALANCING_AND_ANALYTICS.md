> **ARCHIVED — superseded on 2026-11-20 by the compact documentation set (see /README.md). Non-authoritative draft material, kept only as optional reference. Nothing here is canon or an approved requirement.**

# Luna Dust — Balancing and Analytics

> Labels and glossary: [README.md](README.md). Formulas live in [CHARACTER_AND_COMBAT_SYSTEMS.md](CHARACTER_AND_COMBAT_SYSTEMS.md). Economic values live in [ECONOMY_AND_TOKENOMICS.md](ECONOMY_AND_TOKENOMICS.md). This document defines **targets, measurements, simulations, and the tuning process**. **All targets are provisional hypotheses** to be validated in playtests.

---

## 1. Tuning methodology

```mermaid
flowchart LR
    T[Targets<br/>this doc] --> S[Headless simulation<br/>tools/sim]
    S --> C{Within band?}
    C -->|no| A[Adjust content data]
    A --> S
    C -->|yes| P[Playtest]
    P --> M[Telemetry + interviews]
    M --> C2{Feels right<br/>and in band?}
    C2 -->|no| R[Revise targets or data]
    R --> S
    C2 -->|yes| L[Lock for milestone]
```

**Rules:**
1. **Data, not code.** All tunables live in `content/`. A balance change is a content diff with a changelog entry.
2. **Simulate first.** Every change is run through `tools/sim` (≥ 10k expeditions per affected region) before playtest.
3. **Feel overrides numbers, but explicitly.** If playtests contradict a target, change the target in this document. Don't silently ignore it.
4. **No A/B testing of fairness-critical values.** Reward rates, death odds, drop rates, and prices are identical for all players at any time. (A/B testing of UI and onboarding is fine.)
5. **Patch cadence:** balance changes ship with seasons or announced patches. Changes to an active expedition's rules never apply mid-expedition (rules version is pinned per expedition, Tech §3.2).

---

## 2. Power curve targets

| Comparison | Target effectiveness ratio | Measured as |
|-----------|---------------------------|-------------|
| Level 8 vs. Level 1 (same gear) | **1.5–1.8×** | Sim: win rate and HP/stress remaining in standard encounters |
| Full Rare kit vs. full Common (same level) | **1.20–1.25×** | Same |
| Full Legendary kit vs. full Rare | **≤ 1.12×**, plus *specialisation* (excels in a niche) | Same |
| Best vs. worst generated recruit of a class (guardrail) | **≤ 1.25×** | Monte Carlo over 100k generated recruits |
| Traded veteran (Stranger) vs. own veteran | 0.9× for 2 expeditions | Design rule |

**Effectiveness index** (sim): `EI = 0.5 × normalised win rate + 0.3 × HP remaining + 0.2 × (1 − stress gained normalised)`, measured over a fixed encounter suite per tier.

---

## 3. Gameplay targets

### 3.1 Combat

| Metric | T1 | T2 | T3 | T4 |
|--------|----|----|----|----|
| Rounds per standard combat (median) | 3–4 | 4–5 | 4–6 | 5–7 |
| Rounds per boss | 8–12 | 10–14 | 12–16 | 14–20 |
| Real time per standard combat | 2–3 min | 2.5–4 | 3–5 | 4–6 |
| Party HP lost per standard combat (median, % of total) | 15% | 20% | 25% | 30% |
| Stress gained per standard combat (median, per char) | 4 | 6 | 8 | 10 |
| Last Breath entries per expedition (party) | 0.5 | 1.0 | 1.5 | 2.0 |
| Miss rate (party attacks, Dim light) | 15–20% | 15–20% | 18–22% | 20–25% |

### 3.2 Expedition outcomes (must match Economy §6.3)

| Metric (Medium contract, recommended level, typical play) | T1 | T2 | T3 | T4 |
|-----------------------------------------------------------|----|----|----|----|
| Complete extraction | 80% | 68% | 58% | 48% |
| Incomplete extraction | 12% | 17% | 20% | 22% |
| Desperate Retreat | 6% | 10% | 13% | 15% |
| Party wipe | 2% | 5% | 9% | 15% |
| Character death rate per member | 3% | 6% | 9% | 13% |
| At least one break per expedition | 25% | 40% | 55% | 70% |
| Clarity share of breaks | 10–15% | 10–15% | 12–18% | 15–20% |
| Fallen gear recovered (when possible) | 60–75% | — | — | — |

**New players** (first 10 expeditions): T1 complete extraction ≥ 75%, wipe ≤ 3%. The first permadeath should usually happen in expedition 3–8, early enough to teach and late enough to have attachment.

### 3.3 Stress and mind

| Metric | Target |
|--------|--------|
| Average stress at extraction (per character) | 35–55 |
| Characters needing a recovery service after an expedition | 40–60% |
| Collapse (second 100) per 100 expeditions | ≤ 4 (T1–T2), ≤ 10 (T3–T4) |
| Share of a typical roster that is unavailable (recovering) in a given Week | 20–35%. This forces roster depth. |
| Unreliable Interface events per expedition (T2+) | 1–3, never on lethal-certainty information (rule) |

### 3.4 Progression pacing (free player, no market use)

| Milestone | Target play time |
|-----------|-----------------|
| First Tier-1 boss | 3–5 h |
| Unlock Hollow Forest | 5–8 h |
| First character at level 5 | 12–20 h |
| Unlock Bleeding Cathedral | 25–35 h |
| Unlock Lunar Abyss | 60–80 h |
| First Resolution | 120–160 h |

A player who buys assets on The Scale must **not** reach region unlocks faster (unlocks are Company-Renown gated; GDD §10.1).

### 3.5 Economy per player (Phase 3+ telemetry; Phase 5 sim)

| Metric | Target |
|--------|--------|
| Contract LD income : Stipend BD (engaged players, ≥ 5h/week) | ≥ 3 : 1 |
| Share of players at the 0.1 Favor band in a week | < 3% (else check bots or raise thresholds) |
| Median days for a free player to afford a Standard recruit and a full T2 supply load without the Stipend | ≤ 3 days |
| Share of sink spending that is supplies + recovery (necessities) | 45–60% |
| Median LD balance after 30 days (active free players) | 150–600 LD (meaningful, not hoarded) |

### 3.6 Renown weights (Chronicle score, Items §9.2 / Char §5.3)

| Event | Character | Item |
|-------|-----------|------|
| Expedition survived (T1/T2/T3/T4) | 2 / 4 / 7 / 12 | 1 / 2 / 3 / 5 |
| Boss killing blow | 20 | 20 |
| Survived Last Breath | 5 | — |
| Clarity | 8 | — |
| Saved an ally (heal/guard on a Last Breath ally who then survives) | 10 | 10 |
| Carried out of a wipe-adjacent fight (≤ 1 survivor) | 15 | 15 |
| Previous wielder was a Legend | — | 25 |
| Recovered from the fallen | — | 10 |

Renown thresholds: *Known* 50, *Notable* 150, *Storied* 400, *Legendary* 1,000.

---

## 4. Simulation (gameplay)

### 4.1 Headless expedition simulator (`tools/sim`)

- Uses the **real Rules Engine** and content. No reimplementation.
- **Policy agents** of three skill levels:
  - *Novice*: greedy targeting, no retreats, overextends.
  - *Competent*: heuristic play (focus-fire, heal thresholds, extract at 60% supplies).
  - *Expert*: lookahead on intents, optimal positioning heuristics, risk-aware extraction.
- Outputs per region/contract/party template: outcome distribution, deaths, breaks, rounds, HP/stress curves, loot, and reward basis.
- **CI gate:** a content change fails the build if a Competent agent's metrics move outside the §3 bands by more than a tolerance (e.g., ±5 percentage points).

### 4.2 Boss validation

- With **common gear at the recommended level**, a Competent agent must beat each boss in **≥ 40%** of attempts, and an Expert agent in **≥ 70%** (Char §8.5 rule 7).
- With full Rare gear: Competent ≥ 60%.
- Each boss mechanic must change the Expert agent's action distribution measurably (it proves the mechanic matters).

### 4.3 Waning modifiers (seasonal difficulty for veterans)

Optional seasonal contract modifiers (e.g., *Thin Oil*: light decays 20% faster; *Hungry Season*: hunger every 4 rooms; *Loud Dead*: Restless Dead rise in Dark light) with reward multipliers of 1.1–1.3, emitted within the same `m` budget. They are validated in sim to keep veteran win rates in the §3.2 bands.

---

## 5. Analytics dashboard

Events are defined in Tech §12. Each metric has a **definition**, a **target band**, and an **action trigger**.

### 5.1 Gameplay

| Metric | Definition | Target / watch | Trigger → action |
|--------|-----------|----------------|------------------|
| DAU / WAU / MAU | Unique accounts with ≥ 1 command | Trend | — |
| Session duration | Median minutes per session | 35–70 | < 25 → onboarding/loop friction review |
| Dungeon completion rate | Complete extractions / expeditions | §3.2 | ±8pp from band → region review |
| Extraction rate | (Complete + incomplete) / expeditions | §3.2 | — |
| Party wipe rate | Wipes / expeditions | §3.2 | > band +3pp → difficulty spike review |
| Character death rate | Deaths / member-expeditions | §3.2 | — |
| Average expedition length | Rooms, minutes | §2.1 GDD | Long-tail > 120 min → pacing |
| Character retention | Median expeditions survived per character | 5–9 | < 3 → too lethal |
| Class selection | Share of party slots per class | Each 10–25% | > 30% → class overtuned or others under |
| Skill usage | Share of equips and uses per skill | No skill < 3% of its class's equips | → rework dead skills |
| Affliction frequency | Breaks per expedition, by Temperament | §3.3 | One Affliction > 30% of all → adjust triggers |
| Decision time at extraction | Seconds spent on the extract prompt | Rising = tension (good) | Near 0 → the decision is trivial |
| Desperate Retreat use | Share of expeditions | §3.2 | 0% → retreat too punishing. > 20% → too cheap. |

### 5.2 Economy

| Metric | Definition | Trigger → action |
|--------|-----------|------------------|
| LD emission (daily/weekly) | Σ reward ledger tx | vs. budget `B_w` → `m` |
| LD burn | Σ burn entries | Burn/emission outside 30–60% for a season → sink split |
| Net supply change | Emission − burn | Persistent outside band → Economy §12 scenarios |
| Circulating supply | Σ player ledger + wallet LD | Trend |
| Token velocity | Σ LD spent or traded / circulating (weekly) | Falling + stagnant balances → sinks/content |
| Average and median balance | Per active account | Median ≫ target → hoarding (add sinks). ≪ → scarcity. |
| Concentration | Top 1% / top 10% share. Gini. | Top 1% > 40% → whale scenario |
| Marketplace volume / fees | LD volume, trades, fee splits | Wash-trade flags excluded |
| Stipend distribution | BD issued, BD spent, % accounts at the cap | > 30% at the cap → BD not being used (check sinks) |
| Daily allowance cost | BD issued + displaced LD sink revenue | Trend |
| NFT minting | Inscriptions per day by class/rarity | Spikes → check for farming |
| NFT burning | Sealed burns per day, by cause | Compare with unsealed loss rates (do players avoid risking sealed gear?) |
| Item scarcity | Live count per design × rarity | Mythic singularity integrity check |
| Sealed-gear risk aversion | % of sealed Rare+ items embarked ≥ once in 30 days | < 30% → risk aversion problem (Items §7) |
| Favor saturation | % accounts in the 0.4 / 0.1 bands | > 3% in 0.1 → bots or thresholds |
| `m` history | Weekly value | At the floor for 4 weeks → manual levers |

### 5.3 Retention

| Metric | Target (provisional; genre-dependent) |
|--------|---------------------------------------|
| D1 retention | ≥ 40% |
| D7 retention | ≥ 18% |
| D30 retention | ≥ 8% |
| New player progression funnel | Tutorial complete → first extraction → first boss → Forest unlock. Find the largest drop. |
| **Return after character death** | % of players who start another expedition within 24h of losing a character with ≥ 5 expeditions survived. **Target ≥ 75%.** |
| Return after party wipe | Same within 48h. **Target ≥ 60%.** |
| Churn reasons | Exit survey + last-session context (died? wiped? out of LD?) |
| Retention by market participation | Compare cohorts. Non-traders must not churn faster (Vision §8). |

---

## 6. Economy simulation plan (Phase 5; required by Roadmap Gate G4)

### 6.1 Model

- An **agent-based simulation** (`tools/econ-sim`), in daily ticks over 180 days, with 1,000 / 5,000 / 10,000 agents.
- Expedition outcomes are **sampled from distributions produced by `tools/sim`** (real Rules Engine), per tier and agent skill.
- It models Stipend, Favor, `m`, sinks and splits, the marketplace (simple order book with reservation prices), recruitment, deaths and burns, withdrawals (Phase 6 assumptions), and new-player inflow and churn.

### 6.2 Agent archetypes

| Archetype | Share (base) | Sessions/day | Skill | Market behaviour |
|-----------|-------------|--------------|-------|-----------------|
| Casual | 45% | 0.6 | Novice→Competent | Rarely trades |
| Regular | 30% | 1.5 | Competent | Occasional buyer |
| Grinder | 10% | 4 | Expert | Sells surplus |
| Collector/Trader | 8% | 1.5 | Competent | Active buy/sell, chases Renown items |
| Whale | 2% | 1.5 | Competent | Buys heavily, holds |
| Bot farm | 5% (scenario-dependent) | 8–20 | Competent (scripted) | Sells everything, withdraws |

### 6.3 Scenarios

Baseline · low population (1k flat) · rapid growth (×5 in 60 days) · high activity · low activity · bot surge (20% bots) · whale entry (1% of accounts holding 30% of LD) · falling demand (−50% market buyers) · excessive emission (`m` controller disabled) · excessive burning (burn share 80%).

### 6.4 Pass criteria (must all pass for Gate G4)

1. Net supply change within the Economy §7.3 band (baseline, growth, decline).
2. Reserve runway ≥ 6 years (baseline growth).
3. Free agents reach Tier 3 within the §3.4 targets (± 20%).
4. Top-1% concentration < 40% at day 180 (baseline).
5. Bot farm EV negative under the 50% detection assumption. Bounded under zero detection (Economy §13).
6. `m` stays within [0.75, 1.15] for ≥ 80% of weeks in baseline.
7. No scenario produces a death spiral (median free-agent balance → 0 with an inability to field a party). The Stipend must prevent this by design, so verify it.

---

## 7. From metrics to decisions

| Observation | Likely cause | First lever | Second lever |
|-------------|-------------|-------------|--------------|
| Wipe rate high in one region | Enemy spike, unclear telegraphs | Enemy stats / AI cruelty budget | Room content weights |
| Players never use Dark light | Penalty > reward | Loot band bonus in Dark | Stress cost |
| One class > 30% of slots | Overtuned or the others are unappealing | Nerf outliers | Buff alternatives, new skills |
| Return-after-death < 60% | Death feels unfair or too costly | Telegraph clarity, Last Breath tuning | Recruit quality / Wayfarers |
| Sealed gear never embarked | Burn fear > benefit | Power gap Rare→Common in T3+ | Recovery cost down |
| Median balance climbing fast | Emission > sinks | Burn share, new sinks | `m` |
| Free players stuck at T2 | LD scarcity | Rewards T2, supply prices | Stipend amount |
| Many players hit the Favor 0.1 band | Bots, or a thresholds-too-low problem | Bot review | Raise thresholds |

---

## 8. Playtesting plan

| Phase | Test | Size | Focus |
|-------|------|------|-------|
| 0–1 | Internal + friends | 5–15 | Is the core loop fun? Extract-or-continue tension. Readability. |
| 1 end | Closed prototype test | 30–60 | Gate G1 metrics: return-after-death, session feel, interviews |
| 2 | Closed alpha | 100–300 | Progression pacing, class balance, Afflictions, Forest |
| 3 | Online closed beta (no chain) | 500–2,000 | Server stability, the ledger economy, Stipend, retention |
| 5 | Economy closed test (devnet) | 1,000+ | Marketplace behaviour, sealing, burns, sim validation |

Interviews always include: "Tell me about a character you lost", "When did you decide to extract, and why?", and "Did anything feel unfair?"
