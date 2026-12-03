# P14 MIG-01 legacy asset migration

Evidence for [#447](https://github.com/TronkIshere/Luna-Dust/issues/447) `P14-MIG-01`. Code: `server/service/src/main/java/lunadust/server/chain/LegacyMigration.java` (ledger, cutover, reconcile), `MigrationAdminController`, legacy write freeze in `trade/WeaponBridge.java`, `LegacyRegistered` receipts in `AssetCustody`, migration `V34__legacy_migration.sql`. Procedure, policy and rollback: [runbook § Legacy migration](../../../OPERATIONS_RUNBOOK.md#legacy-migration-p14-mig-01).

## Dispositions

| Disposition | When | Cutover effect |
|---|---|---|
| `import canonical` | Withdrawn address, mint finalized, held by a linked wallet, game item locked by this withdrawal | `register_legacy` records it as the item's asset (`legacy = true`); returns and re-exports use this address |
| `holder action required` | As above, but the holder wallet is linked to no account | Registered the same way; the holder must link a wallet and return it |
| `close/settle in legacy` | Open legacy listing (closed at cutover, then imported), or a legacy mint not final (blocking: wait) | Listing cancelled; no LD was escrowed |
| `quarantine` | Withdrawn asset missing on chain (unmatched holder), a deposited address no longer in legacy custody, or the game item not locked by the withdrawal (additional playable copy) | Blocking: cutover aborts with no change |
| `historical` | Deposited address parked in the legacy memo-PDA custody | Never imported, never playable, kept for lineage |

## Tests (CI)

`LegacyMigrationTest` builds every case: a re-withdrawn sword with one parked and one held address (the RC2 shape), a gift to an unlinked wallet, an open listing with its LD amount, a missing asset, and an unlocked item that would be a second copy. It checks that the dry run is reproducible, that the cutover refuses while legacy writes are open, and that it aborts with no change on blocking rows. It then checks that cutover closes the listing and queues one import per withdrawn address but never the parked one. Reconcile reports `aborted` before the receipts arrive and `ok` after. An imported asset returns through the new flow with its own address, and the legacy bridge answers `bridge_migrating`.

## Devnet rehearsal (2026-12-03)

The pilot stack from OPS-01 seeded real legacy P9 assets through the legacy bridge: account X withdrew, deposited (holder-signed transfer to the memo-PDA custody) and withdrew again, and account Y withdrew and listed at 100. Then the stack restarted with `LUNA_CHAIN_LEGACYWRITES=false`.

Dry run (`GET /admin/chain/migration/ledger`): 2 items, 3 addresses, 0 blocking, open listing total 100, no pending legacy intent.

| Item | Address | Role | Observed owner | LD obligation | Disposition |
|---|---|---|---|---|---|
| X sword | [`4oM5ybDU…7PNB`](https://explorer.solana.com/address/4oM5ybDUjexQRSqP1qwnjh5cHHVp1rp1uaCgqJZt7PNB?cluster=devnet) | withdrawn | X's linked wallet | 0 | import canonical |
| X sword | [`APpUT5YM…t2y`](https://explorer.solana.com/address/APpUT5YMymzNbEK7QvmdHhMHj4UZ9vyk8CnAbu1Cat2y?cluster=devnet) | deposited | legacy custody `49TZkdag…5HVhm` | 0 | historical |
| Y sword | [`8kXf4HG3…VHR1`](https://explorer.solana.com/address/8kXf4HG32xkU8RAW6UhzGw4Y9XYBmvMq6DmhCkTZVHR1?cluster=devnet) | withdrawn | Y's linked wallet | 100 (open listing) | close/settle in legacy |

| Step | Result |
|---|---|
| Legacy withdraw after the freeze | 409 `bridge_migrating` |
| Cutover | 2 imports queued; Y's listing cancelled; the parked address untouched |
| `register_legacy` receipts | Both `applied` 7.7 s after the cutover ([X](https://explorer.solana.com/tx/5RTBfhHAbARqeRdypFamRaejNKxMLq1Sg1dJotFWmnvn1XW6jQ3dvgb1GGHUNgkhkB3CiiQkfASunmh8uQm5Kb56?cluster=devnet), [Y](https://explorer.solana.com/tx/23uooaQKqWBLCM4hAddqEck6Db3Msy9o7S1A6gyaQG4WThEuFK8dr38U4sfaMh1KPziLMahPBFES3n1jgz5rF1CB?cluster=devnet)) |
| Reconcile | `ok`: 2 imports, 0 pending, addresses 3 → 3, treasury balance unchanged, no problems |
| X returns the imported legacy asset through the new flow | Holder signed [`return_item`](https://explorer.solana.com/tx/3Yn3YgM5oHknyMsy8Qj55dKUt18YWZqS4cjQZK61a2F8qtQCtC8p7vFGKm9v5DAtZMvLax8zhx6SmbfSa72Mk5XP?cluster=devnet); `applied`; the sword is back in X's inventory, unlocked. The legacy address moved into the new program custody; no new asset was minted. |

## Limits

- The treasury check compares the configured treasury token balance before and after; other activity on that account during the window would also show up as a change.
- Character records and new-market listings start empty, so no legacy data maps to them.
