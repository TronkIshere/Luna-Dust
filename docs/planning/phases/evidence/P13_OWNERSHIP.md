# P13.1 portable ownership

Evidence for [#421](https://github.com/TronkIshere/Luna-Dust/issues/421) `P13-OWN-01`. It implements the custody rules in [§6.1 of the phase plan](../P13_SOLANA_ECOSYSTEM_EXPANSION.md#61-custody-states-portable-ownership). The flow reuses the P9 weapon bridge ([evidence](P9_WEAPON_MARKET.md), [API steps](P9_WEAPON_MARKET.md#try-it)).

## What P13 changed

- **Free transfers while withdrawn.** A withdrawn weapon may move from wallet to wallet without the game being involved. The reconciler records the holder it observes on chain (`weapon_withdrawals.expected_owner`) and reports a mismatch only when the asset is missing or burned. Before this change, a plain wallet-to-wallet transfer was reported as `asset_owner_mismatch`.
- **Custody check after deposit.** Once a weapon is deposited, its asset must be held by the custody address of the depositing wallet. Any other owner is a mismatch.
- **Bridge freeze.** When the latest reconciliation report has any open problem, new withdrawals, deposits and listings fail with `bridge_reconciliation`. They resume after a clean report, either from a new reconciliation run or from an operator's resolution.

## Acceptance evidence

| Criterion | Evidence |
|---|---|
| Withdraw to a devnet wallet. While withdrawn, the item cannot be equipped, sold or lost. | `WeaponBridgeTest`: `items.equip` refuses the locked sword. `TradeApiTest` checks that locked items stay out of trades and expeditions. `ItemLocks` refuses to lock while an expedition, co-op run or hunt is active. |
| Transfer to a second wallet and deposit into a second account. The same item arrives and works on an expedition. | `WeaponBridgeTest` moves the asset to `second-wallet` and then to the buyer. The buyer's deposit returns the original instance ID with the same template and wear, unlocked. It is equipped, and the expedition settlement lists it in `equipped_gear`. |
| Ownership is verified on deposit and credited exactly once | Before crediting, `WeaponBridge.deposit` checks the finalized transaction against the expected transfer and checks the custody owner on chain. `WeaponBridgeTest` replays the deposit, rolls it back mid-way and repeats it; the item is redeemed once. |
| Ineligible and locked assets are rejected | `ineligible_weapon` for templates that are not tradeable weapons. `item_ineligible` for bound items, which includes all forged gear. `expedition_active` while on a run. |
| Reconcile, and freeze the bridge on a mismatch | `WeaponBridgeTest`: a missing asset and a deposited asset held by a foreign wallet are both reported as `asset_owner_mismatch`, and the next withdraw or list fails with `bridge_reconciliation`. A transfer between wallets is reported as clean. |

## Devnet transactions

No new devnet run was made for P13. This machine has no devnet authority keypair (`%USERPROFILE%\.luna-dust\devnet-authority.json`). The P13 change touches only reconciliation and the freeze check. The chain instructions are the same ones the P9 devnet run finalized:

[Mint (withdraw)](https://explorer.solana.com/tx/45fQTye2mgbdCXSFsqBLPcaXnNtXPc1PnETuDg5j18LHCMSPLLXu2bG3U2g8Fj3EKH3rpQqhnk5nBuYgGbEUdH2a?cluster=devnet) · [Sale to a second wallet](https://explorer.solana.com/tx/64NxjKsezufZojJQi7H4ybfptp3Rg1BQzA3ykHDWm3uLW3HiBzS2iYvaQvHEdRVaqucp2sDFNPHAHibEWVqWFXUr?cluster=devnet) · [Deposit to custody](https://explorer.solana.com/tx/2zf11PJ36pZXWfS22EwnvmiWUv3HVvKQNzW2zbYwB4w3zx1JkdsKuQxc7NfEsSCmpJE8356Vwjrz6YbZww6mPk1s?cluster=devnet)

To refresh this evidence with a funded authority:

```sh
LUNA_WEAPON_MARKET_DEVNET=true LUNA_SOLANA_DEVNET_KEYPAIR=<authority file outside the repo> \
LUNA_SOLANA_DEVNET_MINT=<Token-2022 tLD mint> ./mvnw -pl service test -Dtest=WeaponMarketDevnetTest
```
