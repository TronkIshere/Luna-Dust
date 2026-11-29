# Luna Dust · RC2 and Solana Devnet Test Report

- **Evidence cutoff** 29 November 2026 ICT
- **Build** Private RC2, commit `04285edfe555450807a4c3ea809183c237c367b1`
- **Scope** Canto I gameplay, staging economy, and Solana Devnet integration with developer QA accounts.

**Evidence provenance** All gameplay observations and recordings came from developer-operated test machines connected to isolated staging. The Devnet totals come from transaction receipts generated during those tests. The campaign collected no results from end-user machines and no independent end-user gameplay or experience data.

The extension verified **8/8 active QA accounts** with eight distinct linked wallets. Every account participated in barter and the weapon bridge. The four new accounts completed co-op full extraction, then each embarked with its original deposited weapon equipped. The final balances reconciled to **604 Gold, 23 in-game LD and 868 tLD**, including the QA treasury, with **zero ledger discrepancies**. [Private handoff evidence](#private-handoff-evidence)

## 1. Test milestones

| Milestone | Scope and recorded result |
|---|---|
| P1 · Technical experiments | Evaluated the asset lifecycle and Solana client options in E‑12, E‑13 and E‑14. [E‑12](research/experiments/E-12.md) · [E‑13](research/experiments/E-13.md) · [E‑14](research/experiments/E-14.md) |
| P9 · Simulated integration | Tested the blockchain port, outbox, wallet linking, failure recovery and reconciliation. The suite passed 26/26, including tests on a local validator. IP‑6 exercised 40 settlements under injected failures. [P9 test results](planning/phases/evidence/P9_SIMULATION_TESTS.md) · [Phase closure](planning/phases/P9_SOLANA_SIMULATION.md#101-closure-record--2026-11-26) |
| P7 · Economy acceptance #120 | Recorded 1,000 simulated sessions, 40 matching settlement retries and zero reconciliation discrepancies. Net change was +18 spendable LD, with a separate +5 LD staging fixture credit. [Ledger report](planning/phases/evidence/P7_LEDGER_SANITY.md) · [#120 acceptance](planning/issue-context/ISSUE-0120.md) |
| #390 · Weapon bridge | The project mint fixture recorded five finalized Devnet transactions covering a Core mint, sale, deposit, conversion burn and test SOL payout. [#390 evidence](planning/phases/evidence/P9_WEAPON_MARKET.md) |
| RC2 · Integrated game | RC2 included the accepted P6.5 assets and the #390 economy and bridge. The recorded 12/12 validation covered Windows and Linux exports, full Canto I and gameplay with the chain adapter disabled. A copy of the private #125 staging save migrated from V17 to V23. [Private handoff evidence](#private-handoff-evidence) |
| S4 · Isolated Devnet QA | Four retained accounts exercised four weapon lifecycles on a dedicated QA Token‑2022 mint. The extension added four accounts and four lifecycles using the same mint, authority and a copy of the accepted QA staging state. [Private handoff evidence](#private-handoff-evidence) |

## 2. In-game interactions

- **Preparation and supplies.** In the RC2 baseline, one developer account earned 232 Gold across three expeditions. It purchased a ration for 10 Gold and ended with 222 Gold. A party wipe consumed the ration committed at embark. The extension recorded five more ration purchases at 10 Gold each and checked stock and balances after purchase. [Private handoff evidence](#private-handoff-evidence)
- **Combat and extraction.** Dev‑5/6 and dev‑7/8 completed two co-op expeditions on QA seed 417. Each pair fought separate encounters, regrouped, fought Root‑Mother, completed the objective and fully extracted. Each new account earned 108 Gold and zero LD from those runs. An earlier route attempt ended in retreat. [Private handoff evidence](#private-handoff-evidence)
- **Trade and bounty.** The earlier integrated fixture recorded a barter, a 4 LD in-game sale and a 40 Gold bounty. In the extension, four barters paired existing and new accounts. Item ownership changed in both inventories for each trade, and aggregate Gold and LD stayed level through those exchanges. [Private handoff evidence](#private-handoff-evidence)
- **Inventory and equipment.** The extension started with 53 visible gear IDs. Two fallen characters left four item IDs accounted for in fallen‑gear records. The set of 49 visible IDs was conserved through barter and bridge restoration. Every new buyer equipped the original item after deposit and had that ID recorded in an expedition settlement. [Private handoff evidence](#private-handoff-evidence)

## 3. Weapon ownership across game and Solana

```mermaid
flowchart LR
    A["Weapon in game inventory"] --> B["Server locks item ID"]
    B --> C["Mint Metaplex Core asset on Devnet"]
    C --> D["List through the API"]
    D --> E["Both wallets sign · Core ownership transfers"]
    E --> F["Holder deposits the asset into custody"]
    F --> G["Server restores the original item ID"]
    G --> H["Equip and embark"]
```

Players linked wallets by signing a challenge. The server locked the weapon on withdrawal and checked the Core mint at finalized commitment. Both wallets signed the marketplace purchase from instructions supplied by the authenticated API. The server checked the finalized transaction and current Core owner before accepting a deposit. Deposit placed the Core asset in custody and restored the in-game item to the holder. Provision purchases have a Godot interface. The Devnet marketplace and test conversion use authenticated APIs. [Weapon bridge acceptance and API flow](planning/phases/evidence/P9_WEAPON_MARKET.md)

| Scenario | In-game item ID | Account path | After deposit |
|---|---|---|---|
| S4‑01 | `account:4:rogue_2.weapon` | dev‑4 → dev‑2 → dev‑3 | Retained in inventory through embark and return. |
| S4‑02 | `account:1:knight_1.weapon` | dev‑1 → dev‑4 | Retained in inventory through embark and return. |
| S4‑03 | `account:2:knight_1.weapon` | dev‑2 → dev‑1 | Equipped to a compatible Knight. |
| S4‑04 | `account:3:barber_surgeon_3.weapon` | dev‑3 → dev‑2 | Equipped to a compatible Barber‑Surgeon. |
| S8‑01 | `account:2:knight_1.weapon` | dev‑1 → dev‑5 → dev‑2 → dev‑5 | Dev‑5 equipped it and embarked. |
| S8‑02 | `account:2:barber_surgeon_3.weapon` | dev‑2 → dev‑6 | Dev‑6 equipped it and embarked. |
| S8‑03 | `account:3:dustreader_4.weapon` | dev‑3 → dev‑7 | Dev‑7 equipped it and embarked. |
| S8‑04 | `account:4:dustreader_4.weapon` | dev‑4 → dev‑8 | Dev‑8 equipped it and embarked. |

The two campaigns exercised **eight Core lifecycles across seven in-game item IDs**. S8‑01 withdrew the Knight Sword previously deposited in S4‑03. The two withdrawals produced distinct Core assets, and both deposited assets remained in their respective custody addresses. Replaying a withdrawal or deposit proof produced one game effect, and the bridge rejected a deposit from the wrong holder. One initial deposit attempt expired before landing. QA checked its signature and expiry before signing a replacement. [Private handoff evidence](#private-handoff-evidence)

## 4. Value and test settlement

| Unit | Role | Measured result |
|---|---|---|
| **Gold** | In-game ledger for provisions, Sanctuary rest and bounties. | Four account settlements from two co-op extractions awarded 432 Gold. Five rations cost 50 Gold. The extension balance went from 222 to **604 Gold**. |
| **LD** | In-game ledger for Sanctuary trade. Rare rewards depend on eligible boss completion and full extraction. | **23 LD** before and after the extension. The recorded co-op runs awarded zero LD. |
| **tLD** | Test Token‑2022 units for Devnet sales, royalty, fees and burns. | The QA mint held **434 tLD** after the first campaign. QA credited **440 tLD** to the four new wallets and six sales burned **6 tLD**. Final supply was **868 tLD**, including 11 in the treasury. |
| **Devnet SOL** | Test funding for wallet balances, rent-exempt account reserves and transaction fees. | The authority received **5 Devnet SOL**. The finalized balance at the end of the extension was **4.941711680 Devnet SOL**. |

[Canto I economy rules](ECONOMY_AND_ITEMS.md#gold-and-luna-dust-in-online-canto-i) · [Private handoff evidence](#private-handoff-evidence)

Each sale used a **100 tLD** test price. The seller received 95 tLD, the issuer received 3 tLD, the treasury received 1 tLD and 1 tLD was burned. A wallet serving as both seller and issuer received the combined 98 tLD. Three resales across the two QA campaigns paid royalty to a separate wallet, including two in the extension. The 11 sales settled **1,100 tLD** of test volume, including 33 tLD of royalty, 11 tLD in treasury fees and 11 tLD burned. A separate test conversion in the first campaign burned 1 tLD and paid exactly 100,000 Devnet lamports once. These measurements describe test settlement. Market pricing, cash revenue and commercial demand were outside the measured scope. [Finalized resale example](https://explorer.solana.com/tx/3EKXwjxRbqkuBZgMgrL2uLJCfNjZE7goMT6s6cyGLPLBYZCjrm1XasRXmbSWbSdMkqP8xvk8gHRhCRRsPoRHUMoF?cluster=devnet) · [Private handoff evidence](#private-handoff-evidence)

## 5. Eight-account reconciliation

| Account | Recorded extension activity | Visible gear | Gold | LD | tLD |
|---|---|---:|---:|---:|---:|
| dev‑1 | Bartered with dev‑5, bought a ration, withdrew and sold the Knight Sword. | 3 | 212 | 2 | 212 |
| dev‑2 | Bartered with dev‑6, bought and resold the Knight Sword, withdrew and sold the Barber Saw. | 7 | 0 | 12 | 196 |
| dev‑3 | Bartered with dev‑7, withdrew and sold the Dust Censer. | 2 | 0 | 8 | 205 |
| dev‑4 | Bartered with dev‑8, withdrew and sold the Dust Censer. | 5 | 0 | 1 | 209 |
| dev‑5 | Fully extracted, bought a ration, bartered, bought and resold the Knight Sword, deposited it and embarked with it equipped. | 7 | 98 | 0 | 5 |
| dev‑6 | Fully extracted, bought a ration, bartered, bought the Barber Saw, deposited it and embarked with it equipped. | 9 | 98 | 0 | 10 |
| dev‑7 | Fully extracted, bought a ration, bartered, bought the Dust Censer, deposited it and embarked with it equipped. | 7 | 98 | 0 | 10 |
| dev‑8 | Fully extracted, bought a ration, bartered, bought the Dust Censer, deposited it and embarked with it equipped. | 9 | 98 | 0 | 10 |
| **Eight accounts** | **Four completed barters** | **49** | **604** | **23** | **857** |
| **QA treasury** | **Fees from 11 sales across the two campaigns** | | | | **11** |

The eight wallets and treasury sum to the finalized mint supply of **868 tLD**. The final inventory and game balances match the staging snapshots. Four additional item IDs are individually accounted for in fallen‑gear custody. The ledger reconciliation recorded **zero discrepancies**. [Private handoff evidence](#private-handoff-evidence)

## 6. Submissions, funding and handoff

| Campaign | QA-signed and finalized | Breakdown | Devnet SOL allocated from authority | Submission upper bound |
|---|---:|---|---:|---:|
| Four accounts | 19 | Four setup transactions, four Core mints, five sales, four deposits and two conversion transactions. One additional attempt expired before landing. | 0.030509760 | 31 |
| Extension to eight accounts | 17 | Three setup transactions, four Core mints, six sales and four deposits. | 0.027778560 | 26/29 |
| **Combined** | **36** | The CSV has 38 rows, including the 36 finalized QA-signed transactions, one finalized inbound funding transfer and one expired attempt. | **0.058288320** | **57/60** |

The submission bounds include possible worker rebroadcasts. The authority draw includes internal wallet funding, rent-exempt reserves and fees. Transaction fees are recorded separately in the signed receipts. The extension stayed within its pre-recorded **0.035 Devnet SOL** limit. The five historical #390 transactions are filed under the project mint separately from the isolated RC2 campaign. [Private handoff evidence](#private-handoff-evidence)

The private handoff includes the **178-second rough cut at 1920×1080 and 30 fps**, co-op footage for both pairs, Explorer footage of the mint, resale and deposit, English scratch narration, subtitles, finalized receipts and a SHA‑256 manifest. The archive check matched all 135 listed file hashes and the ZIP's SHA‑256. [Private handoff evidence](#private-handoff-evidence)

## 7. Evidence scope

The four retained accounts handled barter and Devnet roles during the extension. The four new accounts performed the two full co-op extractions. The same-item video sequence begins with a weapon already present in inventory. Expedition footage and custody receipts document the steps executed in their respective scenarios.

The RC2 release configuration ships with blockchain disabled by default. The on-chain results in this report use test assets on Solana Devnet. The private technical acceptance and P7 administrative closure are recorded. Independent new-player evidence and distribution requirements remain G2 criteria. Canto I was still unreleased publicly at the evidence cutoff. [Phase status](planning/PHASE_STATUS.md) · [Real integration gap analysis](planning/SOLANA_REAL_INTEGRATION_GAPS.md)

### Private handoff evidence

The private handoff includes a video archive named `Luna-Dust-RC2-video-handoff.zip`. The paths below identify records in the retained private handoff directory.

| Evidence | Files |
|---|---|
| RC2 and migration | `02-rc2/RC2-RECEIPT.md`, `03-economy-acceptance/ECONOMY-ACCEPTANCE.md` |
| Co-op sessions and integrated fixtures | `05-raw-footage/devnet-qa/eight/dev-5-dev-6-co-op.json`, `05-raw-footage/devnet-qa/eight/dev-7-dev-8-co-op.json`, `05-raw-footage/combined/summary.json` |
| In-game activity and reconciliation | `04-devnet-evidence/qa-eight/in-game-receipts.json`, `04-devnet-evidence/qa-eight/fallen-gear-receipts.json`, `04-devnet-evidence/qa-eight/restored-weapon-usage.json`, `04-devnet-evidence/qa-eight/final-reconciliation.json` |
| Devnet activity, funding and conversion | `04-devnet-evidence/DEVNET-STATUS.md`, `04-devnet-evidence/new-rc2-transactions.csv`, `04-devnet-evidence/historical-390-verified.csv`, `04-devnet-evidence/qa-eight/budget.json`, `04-devnet-evidence/qa-conversion.json` |
| Media and checksums | `05-raw-footage/FOOTAGE-INDEX.md`, `06-final-video/Luna-Dust-Private-RC2-rough-cut-178s.mp4`, `ARTIFACT-MANIFEST.sha256` |
