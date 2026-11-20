> **ARCHIVED — superseded on 2026-11-20 by the compact documentation set (see /README.md). Non-authoritative draft material, kept only as optional reference. Nothing here is canon or an approved requirement.**

# Luna Dust — Open Questions and Decisions

> Labels and glossary: [README.md](README.md). This is the single register of decisions, open questions, resolved inconsistencies, rejected ideas, assumptions, and risks. Other documents reference entries here by ID.
> **How to change a decision:** add a dated entry to §2 with the decision maker and rationale, and update the referencing docs in the same change.

---

## 1. Confirmed decisions and the issues they raise

| ID | Confirmed decision | Issue it creates | Proposed handling (not a change to the decision) |
|----|--------------------|------------------|-----------------------------------------------|
| C-1 | Permanent death | Tradable veterans risk buy-to-win. Dead NFTs could become exploitable. | Account-gated regions, the Stranger rule, Legacy kept account-bound, dead tokens have zero utility (GDD §9–10) |
| C-2 | Single primary token: Luna Dust | A daily allowance paid in LD inflates supply and attracts sybils | **Bound Dust**: a non-transferable *credit*, not a token. Needs confirmation that this is compatible with C-2 (OQ-10). |
| C-3 | Item burning is core | Burning a player-held NFT needs an authority able to burn it, which is a centralisation and trust issue. It also risks players refusing to equip valuable gear. | Delegate models B1/B2 with transparency. A policy program later (Tech §10.3). Fallen recovery. Real power for gear (Items §7). |
| C-4 | Pixel art, top-down | Combat readability at 16×24 is hard | Combat at 32×48 within the same perspective. The art cost risk is flagged (Art §2.1). |
| C-5 | Godot | C# Web export is historically unsupported | Desktop-first targets (Tech §2.1) |
| C-6 | Dedicated backend | The offline Phases 1–2 risk a retrofit | Shared Rules Engine + Session abstraction from day 1 (Tech §1, §2.4) |
| C-7 | Genre blend incl. blockchain economy | Storefront bans. Audience stigma. | Chain optional and late, Gate G4, a possible chain-free build (OQ-05) |

---

## 2. Decision log (PROPOSED unless marked otherwise)

| ID | Decision | Status | Where |
|----|----------|--------|-------|
| D-01 | Original class names (Penitent, Barber-Surgeon, Dustreader, Lamplighter) replacing DD-derived names | PROPOSED (OQ-01) | Char §3.0 |
| D-02 | 4 classes in Phase 1, 6 in Phase 2B | PROPOSED | Roadmap |
| D-03 | Stress tiers renamed: 75–99 = *Fraying*. "Afflicted" is the post-break state. | PROPOSED (resolves R-01) | Char §7.2 |
| D-04 | Temperament-based breaks (Fight/Flight/Freeze/Fawn) | PROPOSED | Char §7.4 |
| D-05 | Collapse rule (second 100 → Last Breath), not instant death | PROPOSED | Char §7.4 |
| D-06 | Item loss Model C: Fall and Recover | PROPOSED (OQ-07) | Items §8 |
| D-07 | Loadouts fixed at Embark | PROPOSED | Items §8.2 |
| D-08 | Unsecured loot is *forfeited* (never owned), not burned | PROPOSED | Items §8.2 |
| D-09 | Sealed character NFTs are not burned on death. Status becomes DEAD/TAKEN. | PROPOSED (aligned with brief §7.5) | Items §10.4 |
| D-10 | Mint on demand (Inscription). Only Rare+ items and veterans (L3+, 3 expeditions) are eligible. | PROPOSED | Items §10.1 |
| D-11 | The Scale trades sealed assets only | PROPOSED | Economy §8.1 |
| D-12 | Stipend paid in Bound Dust, triggered by play, banking 3 days | PROPOSED (OQ-10, OQ-13) | Economy §3 |
| D-13 | No NPC buyback of items or materials | PROPOSED | Economy §6.1 |
| D-14 | Rewards target net LD/hour rising ~1.4× per tier. The brief's placeholder values are replaced. | PROPOSED (OQ-11; resolves R-03) | Economy §6.3 |
| D-15 | Favor weekly bands with Rested carry-over | PROPOSED | Economy §6.4 |
| D-16 | Reward Budget Factor `m`, locked at Embark | PROPOSED | Economy §6.5 |
| D-17 | Sink split default 40/35/15/10 (burn/recycle/treasury/ops) | PROPOSED | Economy §7.2 |
| D-18 | Marketplace fee 2.5%, split 40/30/15/15 | PROPOSED (OQ-15) | Economy §8.3 |
| D-19 | Fixed max supply of 1B LD, mint authority revoked after genesis | PROPOSED (only if G4 passes) | Economy §9 |
| D-20 | Allocation 45/20/12/8/8/7 | PROPOSED (OQ-16) | Economy §9.3 |
| D-21 | Play-driven Weeks. No real-time settlement clock. No time skips for LD. | PROPOSED | GDD §3.1 |
| D-22 | Region access gated by Company Renown | PROPOSED | GDD §10.1 |
| D-23 | C# for the client and the Rules Engine | PROPOSED (OQ-02) | Tech §2.2 |
| D-24 | ASP.NET Core modular monolith + TS chain service | PROPOSED (OQ-03) | Tech §4.1 |
| D-25 | PostgreSQL authoritative. Redis non-authoritative. | PROPOSED | Tech §5 |
| D-26 | Commit-reveal seeds + per-action RNG + public Replay Verifier | PROPOSED | Tech §9 |
| D-27 | Metaplex Core for sealed assets. No cNFTs for gameplay assets. | PROPOSED (OQ-04) | Items §10.2, Tech §10 |
| D-28 | Single-player-first with an async shared world. PvP rejected. | PROPOSED | GDD §14 |
| D-29 | Internal resolution 640×360, 16 px tiles | PROPOSED | Art §2 |
| D-30 | Gate G4 decides whether a token launches at all | PROPOSED | Roadmap |

---

## 3. Open questions

| ID | Question | Options | Recommendation | Owner | Needed by |
|----|----------|---------|----------------|-------|-----------|
| OQ-01 | Approve the original class names? | Keep the brief's names / adopt the proposed names / other | Adopt the proposed names | Creative Director | Phase 0 |
| OQ-02 | Client language? | C# / GDScript / mixed | C# | Tech Architect | Phase 0 |
| OQ-03 | Backend stack? (Depends on team skills.) | ASP.NET Core / Spring Boot + .NET rules service / Node + ported rules | ASP.NET Core | Tech Architect | End of Phase 2A |
| OQ-04 | Chain asset delegate model? | A Vault / B1 owner delegates / B2 permanent delegates / C policy program | Prototype B1 + B2 in Phase 4. C later. | Blockchain Architect | Phase 4 |
| OQ-05 | Distribution: which storefronts, given that some prohibit blockchain games? | Own launcher / itch.io / storefronts that permit blockchain games / a chain-free storefront build | Decide before Phase 3 marketing. Verify current policies. | Product | Phase 3 |
| OQ-06 | Is Solana confirmed as the chain? | Solana / another chain / none | Solana (direction). Revisit at G4. | Blockchain Architect | Phase 4 |
| OQ-07 | Item loss model? | A / B / C (D rejected) | C: Fall and Recover | Lead Designer | Phase 1 |
| OQ-08 | Can dead (memorial) character NFTs be transferred? | Transferable collectible / soulbound (permanent freeze) | Transferable, zero utility | Product + Legal | Phase 4 |
| OQ-09 | Adopt the Stranger rule for traded characters? | Yes / no / longer duration | Yes, 2 expeditions | Lead Designer | Phase 4 |
| OQ-10 | Is Bound Dust compatible with C-2 ("single primary token")? | Yes (it is a credit, not a token) / replace with free supplies | Yes | Creative Director + Economy | Phase 3 |
| OQ-11 | Final reward values per tier | — | Use Economy §6.3 as the sim starting point | Economy | Phase 5 |
| OQ-12 | Adopt the Dust Index (Measures × k)? | Yes / no | Evaluate in sim | Economy | Phase 5 |
| OQ-13 | Stipend amount and banking | 20–40 BD/day, 2–5 days banking | 30 BD, 3 days | Economy | Phase 3 |
| OQ-14 | Handling expeditions abandoned for 30+ days | Offer Desperate Retreat on return / auto-resolve at 90 days / never | Offer at 30 days, support-only resolution at 90 days for chain-locked assets | Lead Designer | Phase 3 |
| OQ-15 | Marketplace fee and split | 2% 50/30/20 (brief) / 2.5% 40/30/15/15 | 2.5% proposed | Economy | Phase 5 |
| OQ-16 | Token allocation | Brief's / proposed / other | Proposed (45/20/12/8/8/7) | Product + Legal | G4 |
| OQ-17 | Custom epitaph text? | Templates only / templates + filtered 60 chars | Templates + filtered short line | Narrative | Phase 2A |
| OQ-18 | Echo default: opt-in or opt-out per character? | Opt-in / opt-out | Opt-out (default on, with a clear toggle) | Lead Designer | Phase 4 |
| OQ-19 | Narrative lock: when are names and canon frozen? | — | Lock 1 at the end of 2B | Narrative | Phase 2B |
| OQ-20 | Endgame Resolutions: per-Company only, or community-aggregate seasonal effects? | Per-Company / aggregate / both | Both: per-Company endings, with aggregate choices colouring the next season | Creative Director | Phase 6 |
| OQ-21 | Business model | Premium purchase / F2P + cosmetics / premium + cosmetics / marketplace fees only | Premium or premium + cosmetics. Never sell power or LD. | Product | Phase 3 |
| OQ-22 | Can cosmetics be sealed and traded? | Yes / no | No at launch | Product | Phase 6 |
| OQ-23 | Keep the "ATK" display metric? | Keep as an average / drop | Drop, or keep only for comparison tooltips | Systems | Phase 2A |
| OQ-24 | Tradable materials? | No / yes, on The Scale | No (anti-bot) | Economy | Phase 5 |
| OQ-25 | Enforced royalties on external secondary sales? | None / Core Royalties with enforcement | Legal + community input | Product + Legal | Phase 4 |
| OQ-26 | Who pays Solana network fees for freeze/thaw/burn? | Game absorbs / passed into LD fees | Game absorbs, funded by the Ops share | Economy | Phase 4 |
| OQ-27 | Keep LD freeze authority? | Revoke / multisig-held for compliance | Legal input required | Legal | G5 |
| OQ-28 | Investors and their allocation? | None / private round | Unknown; must not reduce the player reserve | Product | G4 |
| OQ-29 | KYC requirements for withdrawals/selling | Jurisdiction-dependent | Legal opinion | Legal | G5 |
| OQ-30 | Pixel font: custom or licensed? | Custom / licensed open font | Verify licence | Art | Phase 1 |
| OQ-31 | Stealth authority: movement-trace validation or a server surprise roll? | Trace / roll | Try trace in Phase 3. Fall back to the roll. | Tech Architect | Phase 3 |
| OQ-32 | Team size and skills | — | Re-plan the roadmap after Phase 0 | Producer | Phase 0 |
| OQ-33 | Moon Phase: real-world lunar calendar or a game calendar? | Real / game | Real (shared world feel) | Creative Director | Phase 2A |
| OQ-34 | Multiple concurrent expeditions per account? | One / several parties | One (simplicity, roster tension) | Lead Designer | Phase 3 |
| OQ-35 | Bloodlines / Legacy recruits | Deferred / never | Deferred. Needs a farming analysis. | Lead Designer | Phase 6 |

---

## 4. Rejected ideas (with reasons)

| Idea | Reason |
|------|--------|
| Resurrection / revival / paid restoration | Violates C-1 |
| Item insurance | Turns C-3 into a fee. Pay-to-avoid-risk. |
| Corpse runs (gear stays in the dungeon) | Non-deterministic, long-lived locks, exploit surface, conflicts with C-3 |
| Equipment durability | Duplicates the burn sink, adds chores |
| Transferable daily LD (login reward) | Sybil and bot magnet. Claim-and-sell loop. |
| Per-kill or time-online LD | Bot-farmable. Rewards the wrong behaviour. |
| NPC buyback of loot | Creates a farmable faucet |
| Second on-chain token | Violates C-2. Regulatory surface. |
| Settlement vouchers, dungeon marks (MVP) | Currency fragmentation without purpose |
| Minting every item as an NFT | Cost, spam, no meaning |
| Compressed NFTs for gameplay assets | Burn/transfer complexity for high-churn assets |
| Paid random packs / loot boxes | Gambling risk |
| Treasury buybacks to support price | Price support is financial engineering, not game design. Also a regulatory risk. |
| Competitive PvP | Unfair with permadeath and a tradable economy. Wealthy players would dominate. |
| Renown granting stats | Inflation and exploit risk |
| Porting the rules to a second language for the server | Desync risk is unacceptable for death and burns |
| Pay to skip Weeks / recovery | Pay-to-win |
| A/B testing of reward rates or death odds | Fairness: all players play by the same rules |
| Bell-Warden class | Overlaps the Knight and Penitent |

---

## 5. Resolved inconsistencies (found while writing these docs)

| ID | Inconsistency | Resolution |
|----|---------------|-----------|
| R-01 | The brief named 75–99 stress "Afflicted", but Afflictions occur at 100 | 75–99 renamed *Fraying* (D-03) |
| R-02 | Four of the brief's class names are Darkest Dungeon's, which conflicts with the brief's own "do not copy" instruction | Original names proposed (D-01, OQ-01) |
| R-03 | The brief's dungeon rewards ignore supply and death costs, which would make low tiers unprofitable and high tiers unattractive | Reward model based on net LD/hour (D-14) |
| R-04 | The brief's "Daily Luna Dust allowance" conflicts with "players return because they want to play" if paid on login | Play-triggered Bound Dust (D-12) |
| R-05 | The repository README title is "dev3pack", not Luna Dust | Left unchanged (not a doc-scope decision). Recommend renaming when the project is set up. |
| R-06 | The brief lists "Special artifacts" as a category separate from Relics | Modelled as Relics with a unique flag (Items §2) |
| R-07 | The Last Eclipse's "ATK 42" is not comparable with per-hit damage ranges | ATK kept as a display average only (OQ-23) |
| R-08 | The brief's allocation separates "Development 15%" and "Team 5%", which blurs the insider share | Explicit Development 12% / Team 8% with vesting (D-20) |
| R-09 | The brief's state machine `AVAILABLE → LOCKED_IN_EXPEDITION → EXTRACTED/DEAD → SETTLED` lacks pending chain states and item-specific outcomes | Refined state machine with LOCK_PENDING, SETTLING, BURN_PENDING, MEMORIAL (Tech §10.4) |
| R-10 | The brief places the backend after the core game (Phase 3), which risks retrofitting server authority | Rules Engine + Session abstraction from Phase 0 (Tech §1) |
| R-11 | The glossary's original "Bind = approve delegates" assumed a single delegate model | Glossary updated to be model-neutral (OQ-04) |

---

## 6. Assumptions

| ID | Assumption | If wrong |
|----|-----------|----------|
| A-01 | A team of 4–6 (Roadmap) | Re-plan durations, apply the cut order |
| A-02 | The primary audience is PC tactical/roguelite players | Re-evaluate platform and UX |
| A-03 | Metaplex Core supports the needed freeze/burn/attribute semantics (⚠ verify) | Fall back to Vault (A) or a policy program (C) |
| A-04 | A turn-based design needs no real-time netcode | — |
| A-05 | Players accept being online-only after Phase 3 | Consider an offline practice mode |
| A-06 | Legal structures for a game token exist in target markets | G4/G5 may conclude "no token" |
| A-07 | 16×24 exploration sprites are readable enough | Move to 16×32 (art cost up) |

---

## 7. Risk register

| ID | Risk | Likelihood | Impact | Mitigation | Owner |
|----|------|-----------|--------|-----------|-------|
| K-01 | The core loop is not fun enough | Medium | Critical | Phase 1 Gate G1. Iterate before content. | Lead Designer |
| K-02 | Perceived as derivative of DD/F&H | Medium | High | Original systems and names. Art direction G0. | Creative Director |
| K-03 | Blockchain stigma reduces the audience | High | High | Chain optional and late. Messaging. Possible chain-free build. | Product |
| K-04 | Regulatory action / unlawful structure | Medium | Critical | Gates G4/G5, legal review, no token sale, no yield | Product + Legal |
| K-05 | Storefront rejection | High | High | OQ-05 | Product |
| K-06 | Settlement bugs causing wrongful deaths, burns, or duplication | Medium | Critical | Idempotency, chaos tests, replay, bug-restoration log | Tech Architect |
| K-07 | Key compromise (burn authority, custody) | Low | Critical | KMS, multisig, policy engine, float caps, audit | Blockchain Architect |
| K-08 | Economic collapse (inflation, or deflation that starves new players) | Medium | High | `m`, Favor, splits, sim, Dust Index | Economy |
| K-09 | Bots and sybils | High | Medium | BD, Proven, Favor, detection | Economy + Tech |
| K-10 | Players hoard instead of risking gear (C-3 equilibrium) | Medium | Medium | Items §7, metric "sealed-gear risk aversion" | Systems |
| K-11 | Art throughput (two sprite scales) | High | Medium | G0 validation, fallback ×2 scaling | Art |
| K-12 | Scope too large | High | High | Strict phases, cut order, Abyss staged | Producer |
| K-13 | Determinism breaks across platforms or .NET versions | Low | High | Integer math, in-house PRNG, golden replays in CI | Tech Architect |
| K-14 | The Unreliable Interface feels unfair | Medium | Medium | Always signalled, never on lethal-certainty info, accessibility toggle | Lead Designer |
| K-15 | Themes of self-harm (Penitent) handled poorly | Low | Medium | Content warnings, tone review, no glorification | Narrative |
