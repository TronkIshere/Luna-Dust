# P13.2 guild-funded crafting orders

Evidence for [#422](https://github.com/TronkIshere/Luna-Dust/issues/422) `P13-ORDER-01`. It implements [§6.2 and §6.3 of the phase plan](../P13_SOLANA_ECOSYSTEM_EXPANSION.md#62-funded-crafting-order-lifecycle).

## How it works

- **API:** `/sanctuary/orders/v1`. Enabled with `luna.market.enabled=true`, the same switch as the materials market. Every command takes an `Idempotency-Key`.

  | Request | Body | Effect |
  |---|---|---|
  | `GET` | — | Open board, your orders, guild treasury balance |
  | `POST` | `{"item","quantity","price_minor"}` | Fund an order from the guild treasury into escrow |
  | `POST /{id}/accept` | — | Claim the order for 24 hours, or until it expires if that is sooner |
  | `POST /{id}/deliver` | optional `{"gear":[ids]}` | Deliver and settle. For gear, the server picks matching pieces if none are listed. |
  | `POST /{id}/cancel` | — | Funder only, while the order is unclaimed. Refunds the escrow. |

- **Orderable items:** tier 2 and 3 minerals, the P12.3 market supplies, and forged weapons and armour (`canto1:forge_v*`, `canto1:forge_t*`, at most 5 per order). A supplier needs the same milestones the market requires for that item, or for gear, the forge recipe.
- **Settlement:** one database transaction under both accounts' locks. It covers:
  - the ledger post: escrow → supplier 95 %, 2.5 % to the fee fund, 2.5 % burned;
  - the move of the items or the gear instances to the funder;
  - the change of the order to `settled`.

  Delivered forged gear keeps its instance ID and wear, and stays bound to its new holder.
- **Escrow and devnet custody:**
  - Escrow is held in the ledger account `system:crafting-order-escrow`.
  - The P12.3c reserve report counts escrow as an obligation, so the test LD custody wallet must cover it.
  - A wallet holder funds orders by depositing test LD through the [P12.3c bridge](P12_3C_MARKET_LD_PILOT.md) first. A finalized devnet deposit is on record there.
- **Sanctuary board:** the market panel has an **Orders** tab. Any account can accept and deliver from it; the funder of an order sees a cancel button instead. The tab also lists closed orders. Funding uses the API or an integration (#423); the panel does not include a funding form.

## Acceptance evidence

| Criterion | Evidence |
|---|---|
| A guild treasury funds an order into escrow, and every account type sees it on the board | `CraftingOrderApiTest.walletFreeSupplierCraftsAFundedWeaponThatTheFunderTakesOnAnExpedition`: the funder's balance drops from 3 to 1 LD and escrow rises by 2. The order appears on the board of a supplier with no linked wallet. `MarketDustBridgeApiTest`: after a wallet-funded LD balance pays for an order, the reserve liability is unchanged. |
| A wallet-free supplier fulfils the order, and the delivery is checked | The same test: the supplier crafts L01 → K01 → V01 at the forge and delivers. A wrong gear ID is rejected with `order_delivery_mismatch`. For material orders, the supplier must hold the quantity. |
| Payment and ownership settle atomically | Delivery runs in a single transaction. The supplier receives 1.9 LD and the funder receives the sword in the same commit, and escrow returns to its earlier value. The funder equips the sword, and it appears in `forge_gear` on the next expedition. `ledger.reconcile()` is empty. |
| Cancellation, expiry and refunds happen exactly once | `cancellationExpiryAndRacesSettleOrRefundExactlyOnce`: a repeated cancel returns the same receipt, and a cancel with a new key gets `order_unavailable`. `expireDue()` runs twice but posts one refund transaction. A delivery after expiry is refused, and the supplier keeps its quartz. |
| Repeated, concurrent and failed actions are idempotent and reconcile | Two suppliers accepting at once: one succeeds and one gets 409. Two deliveries with different keys at once: one settles, and the stock moves once (4 + 4). A lapsed claim reopens the order. Repeated keys return the first receipt. Ledger reconciliation is empty after each test. |

## Verification

- Server: `./mvnw -pl service -am test`, the full suite, including `CraftingOrderApiTest` (2 tests), `MaterialMarketApiTest`, `ForgeApiTest`, `MarketDustBridgeApiTest` and `WeaponBridgeTest`.
- Godot: `shared_sanctuary_test.gd` renders the Orders tab: accept for an open order, deliver for an order you have claimed, and a disabled cancel button while a supplier holds the order. `i18n_test.gd` passes. `scripts/ci/validate_strings.py` reports 0 errors.

## Limits

- No new devnet transaction was made for P13: this machine has no devnet authority keypair. The devnet part of an order is the P12.3c deposit into the custody wallet. Escrow itself is ledger-only by design (§6.2).
- When the funder is on an expedition, delivery is refused with `order_funder_away`. Refunds for expired orders wait until the funder returns to Sanctuary.
