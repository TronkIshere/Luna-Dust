# P13 — Solana Ecosystem Expansion (Detailed Phase Plan)

> Source: [milestone 15](https://github.com/TronkIshere/Luna-Dust/milestone/15) · builds on [P9](P9_SOLANA_SIMULATION.md) ([weapon bridge evidence](evidence/P9_WEAPON_MARKET.md)) and [P12.3](P12_3_SANCTUARY_MATERIALS_MARKET.md) ([test LD pilot](evidence/P12_3C_MARKET_LD_PILOT.md)) · Estimate: provisional
> **Devnet only.** No real money, no mainnet, no token launch, no real NFT trading. Any real-value rollout is subject to the G3/G4 decision gates. The game must remain fully playable with the blockchain adapter disabled, and players with game accounts only must be able to take part in every order.

## 1. Overview

| Item | Content |
|------|---------|
| Purpose | Extend the P9 devnet weapon bridge into an ecosystem for portable ownership, funded crafting orders, guild treasuries and third-party integrations |
| Objectives | Connect on-chain demand to the Sanctuary economy so players using only game accounts can supply materials and crafted goods |
| Entry criteria | P12 closed ([milestone 14](https://github.com/TronkIshere/Luna-Dust/milestone/14)): the forge, the materials market and the test LD bridge are merged and reconciled |
| Exit criteria | A devnet order starts with a wallet-free supplier, proceeds through crafting and funded settlement, and ends with the gear usable in an expedition. One external integration is demonstrated. Recovery from failed or repeated actions is verified. Game inventory reconciles with on-chain ownership. |
| Phase-level acceptance | [#424](https://github.com/TronkIshere/Luna-Dust/issues/424) `P13-GATE-01` |
| Definition of Done | Exit criteria verified with devnet evidence, the adapter-disabled regression passes, and the owner's expansion decision is recorded in §10 |

## 2. Scope

- **In scope:** eligible asset classes, custody states, the withdraw → transfer → deposit flow, devnet escrow for guild-funded crafting orders, cancellation, expiry and refunds, published schemas and events, one external integration, adoption and safety metrics.
- **Out of scope:** mainnet, real money, a token launch, tokenomics, production marketplaces, real-value guild treasuries.
- **Constraints:** devnet only, feature flag default off, chain code stays behind `BlockchainPort`. The wallet-free path is never a lesser path: same eligibility and prices for both account types.
- **Replanning triggers:** reconciliation mismatches that cannot be recovered automatically; a required escrow behaviour that needs an on-chain program the team cannot review; capacity needed for Canto work.

## 3. Workstreams

| Checkpoint | Issue |
|-----------|-------|
| Design | [#420](https://github.com/TronkIshere/Luna-Dust/issues/420) `P13-DESIGN-01` |
| 13.1 Ownership and return to play | [#421](https://github.com/TronkIshere/Luna-Dust/issues/421) `P13-OWN-01` |
| 13.2 Escrow and guild-funded orders | [#422](https://github.com/TronkIshere/Luna-Dust/issues/422) `P13-ORDER-01` |
| 13.3 Ecosystem integrations | [#423](https://github.com/TronkIshere/Luna-Dust/issues/423) `P13-ECO-01` |
| 13.4 Expansion decision | [#424](https://github.com/TronkIshere/Luna-Dust/issues/424) `P13-GATE-01` |

## 4. Task dependencies

| Task | Hard | Feeds |
|------|------|-------|
| `P13-DESIGN-01` | P12 closed | OWN-01, ORDER-01, ECO-01 |
| `P13-OWN-01` | DESIGN-01 | ECO-01, GATE-01 |
| `P13-ORDER-01` | DESIGN-01 | ECO-01, GATE-01 |
| `P13-ECO-01` | DESIGN-01, OWN-01, ORDER-01 (publishes their asset and order schemas) | GATE-01 |
| `P13-GATE-01` | OWN-01, ORDER-01, ECO-01 | Phase closure |

## 5. Parallel development

OWN-01 ∥ ORDER-01 after DESIGN-01. **Shared:** `BlockchainPort`, the chain outbox and the reconciler. Changes to them need a change note and the owner's approval.

## 6. Design decisions

Owned by [#420](https://github.com/TronkIshere/Luna-Dust/issues/420). Decided on 2026-12-02: the Project Owner asked for P13 to be implemented end to end on that date, which accepts these decisions for devnet. The owner can revise any row at the 13.4 review ([#424](https://github.com/TronkIshere/Luna-Dust/issues/424)); a revision reopens the affected issue.

| Question | Decision |
|----------|----------|
| Which first use case will drive repeat demand? | **Guild-funded crafting orders** (§6.2). A guild posts a funded request for materials or forged gear; any account, with or without a wallet, can fill it. |
| Which assets and versions qualify? | **Withdrawal (portable ownership):** unbound weapon instances whose template is `tradeable: true` in `content/cantos/canto_01/items.json`. The version is the template ID at withdrawal. Forged gear (`bound`), armour, trinkets, materials and supplies stay in game. **Orders:** tier 2/3 minerals, the P12.3 market supplies, and forged weapons and armour (recipe codes `V*`, `T*`). |
| Who controls an asset in each state? | §6.1 |
| What is a guild treasury? | §6.3. Each account is one guild today: one guild name and emblem per account, and the recruits are NPCs. The guild treasury is that account's Luna Dust balance in the game ledger. Only the account holder can fund or cancel orders from it. |
| Which actions may third parties perform? Which need a Luna-Dust attestation? | §6.4 |
| Which thresholds justify expansion? | §6.5 |

### 6.1 Custody states (portable ownership)

```text
                withdraw (in town; unbound, tradeable weapon)
   IN GAME ──────────────────────────────────────────▶ WITHDRAWN
   owner: account                                       on chain: Core asset held by a wallet
   ▲   │ embark                                         in game: item locked; it cannot be equipped,
   │   ▼                                                traded, used for crafting or taken on an expedition
 LOCKED FOR EXPEDITION                                    │ transfer or sale (wallet to wallet)
   owner: account; cannot be withdrawn                    ▼
   │ defeat with permanent loss                       WITHDRAWN (new holder)
   ▼                                                      │ holder signs a transfer to its custody address;
 LOST (removed by settlement; never withdrawable)         │ the server checks the finalized transaction
                                                          ▼
                                                      DEPOSITED = IN GAME for the holder's account
                                                      same instance ID, template, wear and history
```

| State | Game record | Chain record | Who controls it |
|---|---|---|---|
| In game | Inventory item, unlocked | None, or a Core asset in custody after an earlier deposit | Account holder |
| Locked for an expedition | Equipped or packed on an active run | — | Account holder. The server refuses withdrawal. |
| Withdrawn | Item locked by the withdrawal ID | Core asset owned by a wallet. Luna-Dust is the update authority. | The wallet that holds the asset. Luna-Dust controls the metadata only. |
| Deposited | Item moved to the account linked to the depositing wallet | Core asset owned by that wallet's custody address | The depositing account |
| Lost | Removed by expedition settlement | — | Nobody. It cannot be withdrawn or deposited. |

While an asset is withdrawn, the chain is the source of truth for its holder. The reconciler records the observed holder and reports a missing or burned asset. While an asset is deposited, any owner other than the custody address is a mismatch. An open mismatch blocks new withdrawals, deposits and listings until an operator resolves it.

### 6.2 Funded crafting order lifecycle

```text
 FUND ──▶ OPEN ──accept──▶ ACCEPTED ──deliver──▶ SETTLED
            │  ▲               │ the claim lapses after 24 h
            │  └───────────────┘
            ├──cancel (funder, while unclaimed)──▶ CANCELLED ──▶ refund
            └──expiry (72 h after funding)───────▶ EXPIRED   ──▶ refund
```

- **Fund.** The funder chooses one item, a quantity and a price in LD. One ledger transaction moves the price from the guild treasury to order escrow. A wallet holder first deposits test LD through the [P12.3c bridge](evidence/P12_3C_MARKET_LD_PILOT.md), so wallet funds reach escrow by the same route.
- **Accept.** One supplier claims the order for 24 hours, or until the order expires if that is sooner. A lapsed claim reopens the order. To claim an order, the supplier needs the same smith milestones as the P12.3 market requires for that item.
- **Deliver and settle.** The server checks the delivered item against the order: item ID and quantity, and for gear, the forged template, unequipped, unlocked and not on an expedition. In one database transaction it moves the items to the funder, pays the supplier from escrow, takes the P12.3 fee (2.5 % to the fee fund, 2.5 % burned) and marks the order settled. There is no state where one side has been paid and the other has not.
- **Cancel, expire and refund.** The funder may cancel an order that is open and not under a live claim. Expiry refunds automatically. Each refund is one ledger transaction keyed by the order, so it happens exactly once.
- **Idempotency.** Every command takes an `Idempotency-Key`. A repeated command returns the first receipt.
- **Devnet escrow.** Escrow is a ledger account inside the test LD reserve. The P12.3c reserve report counts open escrow as an obligation. The devnet custody wallet must therefore hold at least player balances, pending withdrawals, fees and escrow combined. P13 adds no on-chain program, because an unreviewed escrow program is a replanning trigger (§2).
- **Forged gear.** Delivered forged gear stays bound to its new holder. Orders are the only way a forged item changes account.

### 6.3 Guild treasury

- **Definition.** The LD balance of the guild's own account in the game ledger (`player:<account>`). It grows from campaign rewards, market sales and order income. For invited wallet holders, it also grows from test LD deposits.
- **Funding and spending.** Only the account holder can fund or cancel orders and receive refunds. Escrowed LD cannot be spent elsewhere. Guilds with several players and a shared treasury do not exist and are out of scope; adding them needs a new design issue.
- **Devnet custody.** LD backed by a wallet deposit is held by the existing test LD custody wallet and covered by the reserve check. LD earned in game exists only in the ledger and can be withdrawn only under the P12.3c pilot rules.

### 6.4 Third-party permission matrix

An integration acts for one account through an integration key. The account holder creates the key and can revoke it. Keys are stored hashed and never grant a session.

| Action | Anonymous | Integration key | Account session | Luna-Dust attestation |
|---|---|---|---|---|
| Read the order board, asset metadata and settlement events | Yes | Yes | Yes | Settlement events and asset records are signed |
| Fund an order from the key owner's treasury, within a per-key LD limit | — | Yes | Yes | Order receipt signed |
| Cancel an order the key created | — | Yes | Yes | — |
| Accept or deliver an order | — | No | Yes | Settlement signed |
| Withdraw, deposit, list or transfer items | — | No | Yes, plus a wallet signature | Ownership read from the finalized chain |
| Move LD to or from a wallet | — | No | Yes, plus a wallet signature | — |

Attestations are Ed25519 signatures over the canonical JSON of each event. The server publishes the public key at a stable endpoint. The schemas are versioned under `contracts/` ([#423](https://github.com/TronkIshere/Luna-Dust/issues/423)).

### 6.5 Thresholds for the 13.4 review

Measured on devnet over one 14-day window after #423 merges.

| Metric | Expand if | Stop or hold if |
|---|---|---|
| Fulfilled orders | ≥ 20 | < 5 |
| Repeat funders (≥ 2 fulfilled orders) | ≥ 3 | 0 |
| Fulfilled orders whose supplier has no linked wallet | ≥ 50 % and ≥ 3 distinct suppliers | < 25 % |
| Active integrations (≥ 5 funded orders each) | ≥ 1 | 0 |
| Reconciliation | 0 unresolved mismatches; 0 duplicate credits or settlements | Any duplicated or lost item or LD |
| Safety incidents | 0 | Any |

A result between the two columns means hold: keep the devnet scope and measure again. Any real-value step still requires G3/G4.

## 7. Testing strategy

- Exactly-once credit and settlement under retries, replays, disconnects and concurrent actions.
- Reconciliation of game inventory and ledger against on-chain ownership and escrow; the bridge locks on mismatch.
- Adapter-disabled gameplay regression.
- Devnet evidence with transaction signatures for each checkpoint.

## 8. Risks

| Risk | P/I | Warning signs | Mitigation | Fallback |
|------|-----|---------------|-----------|----------|
| Item duplicated or lost across the bridge | M/H | Reconciliation mismatch | Lock before withdraw, credit once on finalized deposit | Freeze the bridge, restore from ledger |
| Partial settlement of an order | M/H | Paid without delivery or the reverse | Settle payment and ownership in one step | Refund through the escrow path |
| Wallet-free players squeezed out | M/M | Few LD-only suppliers | Same board and prices for every account type | Revisit the order design at 13.4 |
| Scope creep toward real value | M/H | Requests for mainnet or real tokens | G3/G4 rule | Stop and escalate |

## 9. Deliverables

Design decisions (§6) · ownership bridge · escrow order service and Sanctuary UI · versioned schemas under `contracts/` · one external integration demo · metrics report · closure record (§10).

## 10. Phase closure

Recorded by [#424](https://github.com/TronkIshere/Luna-Dust/issues/424).

### 10.1 Closure record — 2026-12-02

**P13 = DONE at devnet scope. Expansion decision: HOLD.** On 2026-12-02 the Project Owner asked for P13 to be implemented and closed. Under §6.5, results that do not meet the expansion column mean hold. The 14-day devnet measurement window has not run, so no expansion is approved. The owner can change this decision; a change reopens #424.

| Exit criterion | Evidence | Disposition |
|---|---|---|
| A devnet order starts with a wallet-free supplier, goes through crafting and funded settlement, and ends with the gear usable on an expedition | [#422](https://github.com/TronkIshere/Luna-Dust/issues/422) `CraftingOrderApiTest`: a supplier with no wallet forges L01 → K01 → V01 and delivers it into a funded order. Escrow pays 1.9 LD in the same transaction, and the funder equips the sword and embarks with it ([evidence](evidence/P13_FUNDED_ORDERS.md)). | Accepted against the local server. No hosted devnet run: no devnet authority keypair is configured. The devnet leg is the P12.3c test LD deposit. |
| One external integration is demonstrated | [#423](https://github.com/TronkIshere/Luna-Dust/issues/423): the Node guild bot funds an order with an integration key and verifies the signed settlement ([evidence](evidence/P13_INTEGRATION.md)) | Accepted |
| Recovery from failed or repeated actions | Repeated keys return the first receipt. Concurrent accepts and deliveries produce exactly one winner. A cancel or expiry refunds once. Withdraw and deposit survive rollbacks and ambiguous sends (`WeaponBridgeTest`, `CraftingOrderApiTest`). | Accepted |
| Game inventory reconciles with on-chain ownership | [#421](https://github.com/TronkIshere/Luna-Dust/issues/421): the reconciler follows the holder of a withdrawn asset, flags drift from custody, and freezes the bridge on any mismatch ([evidence](evidence/P13_OWNERSHIP.md)). Ledger reconciliation is empty after every P13 test. | Accepted for the tested paths. Devnet signatures are from the P9 run. |
| Observed use against §6.5 | `GET /admin/orders/v1/metrics?days=14` exists, but no hosted devnet window with players has run. Fulfilled orders, repeat funders, LD-only suppliers and active integrations are all 0 outside tests. | **Hold** (below every expansion threshold) |
| Safety incidents and reconciliation mismatches | None recorded. There was no live operation, so there was nothing to record. Test-injected mismatches were detected and froze the bridge. | Recorded |
| No real-value rollout without G3/G4 | `SolanaChainAdapter` accepts only a local validator or devnet with `luna.chain.solana.devnet-approved=true`, and refuses mainnet at startup. `luna.chain.enabled` and `luna.market.enabled` default to false. P13 adds no token, no on-chain program and no mainnet path. | Confirmed |

**Recommendation.** Do not add asset classes yet. Before the next review:

1. Configure a devnet authority keypair and `luna.attestation.*` on a hosted test server.
2. Run the 14-day window with invited players.
3. Re-read the metrics endpoint against §6.5.

If the window meets the expansion column, the next candidates are forged weapons as withdrawable assets, which needs a binding decision, and then armour. Any real-value step still needs G3/G4.

**Accepted limitations.**
- There were no new devnet transactions in P13.
- The Sanctuary board has no funding form; funding goes through the API or an integration.
- Delivery waits while the funder is on an expedition.
- The attestation key is temporary unless configured.
- Full server suite on merged master: 154 tests, 5 failures, all in `QuestBoardApiTest`, `QuestEnrollmentApiTest` and `CoopApiTest`, each returning `board_post_not_found` or `board_paper_unavailable`. `QuestEnrollmentApiTest` also fails on master without P13. These quest board tests are outside P13 scope and need their own issue.
