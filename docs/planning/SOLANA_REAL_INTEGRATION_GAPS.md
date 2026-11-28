# Solana: gaps between the P9 simulation and a real integration

> Issue [#143](https://github.com/TronkIshere/Luna-Dust/issues/143) (P9-DOC-01). This document lists what is still missing. It recommends no token launch. G3 ("should Luna Dust become an on-chain token?", "no" is valid) and G4 (legal review, external security audit, key management and emergency controls, storefront strategy) are defined in [ROADMAP.md](../ROADMAP.md) §6–7. Real value only after both ([economy direction](../OPEN_QUESTIONS_AND_DECISIONS.md#economy-direction-and-adr-10-p9-decision-record)).

## 1. What P9 proved

| Built and tested | Where |
|---|---|
| `BlockchainPort`, transactional outbox, default-off flag; the game plays with the chain disabled | #136, `ChainDisabledTest`, full validation |
| Mock adapter with every lifecycle and failure state | #137 |
| Solana adapter: tLD (Token-2022, decimals 0) mint, transfer, burn; Metaplex Core freeze/thaw; local validator always, devnet only when approved | #138, E-17 |
| Wallet linking by a signed one-time challenge, one wallet per account | #139 |
| Reconciliation of game records with chain state; lost replies resolved by signature | #140, #141 |
| IP-6: settlement rewards reach the chain once under crashes, duplicates and chain failures | #141 `Ip6FlowTest` |
| Failure suite, including a real validator run | #142, [P9_SIMULATION_TESTS.md](phases/evidence/P9_SIMULATION_TESTS.md) |
| Official devnet tLD mint `HVSSbCtMCoC5HGKp3V5ZoprjeSHVEMSAA1kjXVt2FB6i` | #141 |

The follow-up for [#283](https://github.com/TronkIshere/Luna-Dust/issues/283) implements persistent weapon custody, a devnet marketplace and the test conversion. See [devnet evidence and API flow](phases/evidence/P9_WEAPON_MARKET.md).

## 2. Gaps

Gate: **G3** gaps decide whether a token is worth having. **G4** gaps must be closed before anything of real value goes live.

### 2.1 Economy and product

| # | Gap | Gate |
|---|---|---|
| E1 | No economic model: emission budget, earning bands, sinks, and what share of LD may leave the game. Today every settlement mint is simulated and unlimited | G3 |
| E2 | Bound vs. tradable currency undecided (OQ-10, D-35). The game ledger and tLD are already separate, so either answer fits the code | G3 |
| E3 | The v1 bridge covers five weapon templates. Affixes, broader drop tables, crafting and an in-game marketplace interface remain product work (OQ-42) | G3 |
| E4 | No anti-bot controls. Farming is hard by design, but a tradable reward still invites automation: rate limits per account, server-side anomaly detection, review before withdrawals | G3 |
| E5 | The tLD conversion operates on devnet at a playtest rate. A real conversion would require pricing, liquidity and launch decisions | G3 |
| E6 | The game still needs evidence that it retains players on its own (ROADMAP §6 entry condition); human G1 metrics are open debt (#265) | G3 |

### 2.2 Security and custody

| # | Gap | Gate |
|---|---|---|
| S1 | The mint authority is a keypair file on the service host. A real deployment needs a hardware or cloud key service, least-privilege signing, rotation and a multisig for the mint authority | G4 |
| S2 | No emergency controls: pausing the worker exists only as the flag. Needs a rehearsed kill switch, a mint cap per period, and a plan for a compromised authority (Token-2022 has no freeze authority by design, ADR-10) | G4 |
| S3 | No external security audit of the service, the outbox and the signing path. The on-chain programs are standard (Token-2022, Metaplex Core), so no custom program needs auditing yet | G4 |
| S4 | The wallet-link page and messages need a phishing review: domain binding in the signed message, a hosted HTTPS origin, and user guidance | G4 |
| S5 | Reconciliation on demand is admin-only and audited, but closing or retrying an intent is a manual database change with no endpoint, role or audit row | G4 |

### 2.3 Operations

| # | Gap | Gate |
|---|---|---|
| O1 | The public RPC rate-limits (seen on devnet). A real integration needs a paid RPC provider with failover | G4 |
| O2 | No priority fees or fee budget; transactions may stall under congestion | G4 |
| O3 | Bridge mints and devnet SOL payouts persist their signed transaction and block height. Other outbox operations still use in-memory expiry and reconciliation | G4 |
| O4 | `not_landed` and `unknown` intents wait for an operator, with no tooling or runbook to retry or close them | G4 |
| O5 | Reconciliation alerts write an audit row and a log line only; no paging, dashboards or SLOs (hosted infrastructure arrives in P7) | G4 |
| O6 | Claims use `FOR UPDATE SKIP LOCKED`, but a claim stuck for over a minute is parked as `unknown`, which assumes a submit never takes that long. Running several service instances is untested | G4 |

### 2.4 Legal, distribution and data

| # | Gap | Gate |
|---|---|---|
| L1 | No legal review for target markets: securities, gambling and loot-box rules, consumer protection, taxes | G4 |
| L2 | KYC/AML duties if LD or items convert to money | G4 |
| L3 | Storefront policies: some stores prohibit blockchain games (OQ-05); a distribution strategy is required | G4 |
| L4 | A linked wallet address is personal data tied to an account; privacy notice, retention and deletion are not defined | G4 |
| L5 | Terms of service for traded items, refunds and account bans when items have value | G4 |

## 3. Open questions: P9 findings

All four stay open. The findings are recorded in [OPEN_QUESTIONS_AND_DECISIONS.md](../OPEN_QUESTIONS_AND_DECISIONS.md#oq-08-oq-09-oq-10-and-oq-42-p9-findings).

| Question | Finding |
|---|---|
| OQ-08 Dead characters' NFTs transferable? | P9 moves weapons, not characters (ADR-10). E-17 shows a Core asset can be frozen so it cannot move, or burned, so either answer can be enforced on chain. Relevant only if characters ever become NFTs |
| OQ-09 "Stranger" penalty for traded veterans | Not exercised: the current direction trades gear, not characters. Relevant only if character trading is added |
| OQ-10 Bound Dust vs. single currency | The game ledger and tLD are separate. Settlement mints only to a linked wallet, and `Ip6FlowTest` shows game LD is unaffected by chain failures. A bound credit could stay ledger-only while only a tradable share is minted. Needs E1 first |
| OQ-42 Off-chain trading before or without NFTs | Direction recorded (in-game marketplace first). The chain lock for a bridge works (freeze/thaw on a real validator), but the marketplace and bridge are blocked by the item-ownership model (#283) |
