# P14 ADAPTER-01 game adapter, receipts and recovery

Evidence for [#446](https://github.com/TronkIshere/Luna-Dust/issues/446) `P14-ADAPTER-01`. Code: `server/service/src/main/java/lunadust/server/chain/{AssetCustody,AssetChain,AssetCustodyController}.java`, `chain/solana/AssetProgram.java` (IDL codec), migration `V33__chain_assets.sql`. Contract: [chain-assets v1](../../../../contracts/chain-assets/v1/README.md).

## Model

| Step | Durable record first | Gameplay change |
|---|---|---|
| Export | `asset_operations` row (`pending`), item lock in the inventory event log, `chain_assets` (`exporting`), outbox intent `asset:<op>` holding the signed wire before send | none until the receipt: the item is locked (unusable, not tradeable) |
| `ItemExported` / `ItemReleased` receipt | `chain_receipts` (signature, event index) | applied once if operation, item key, canonical asset PDA and owner match: `at_wallet` |
| Return | `asset_operations` (`return`) with `dest_commitment = sha256("luna:dest:"+account+":"+op)`; the holder signs `return_item` once | none until the receipt |
| `ItemReturned` receipt | `chain_receipts` | applied once if operation, item key, asset, destination commitment and state match: the export lock is redeemed to the destination account, item unlocked, `in_game` |

The indexer reads `getSignaturesForAddress(program)` after the cursor (paged, oldest first). A transaction becomes receipts only when `getTransaction` (finalized) returns it **and** `getSignatureStatuses` reports it finalized; failed transactions give no receipts. Events are decoded only from log lines written while `luna_assets` is the executing program (an invoke stack), so data logged by another program in the same transaction is ignored. Receipts and the cursor are written in one transaction. A receipt whose game change is refused (for example a full pack) stays recorded and is retried each tick.

## Player-visible states (`GET /custody/v1/operations/{id}`)

| `state` | Meaning |
|---|---|
| `submitted` | Queued or sent; outcome not known yet (includes signed-but-unknown: the stored signature is resent, never re-signed) |
| `incomplete` | The transaction expired or failed; retrying with the same `Idempotency-Key` resends the same operation |
| `finalized_not_applied` | A matching finalized receipt is recorded but the game change is waiting (`detail` gives the reason) |
| `applied` | Done; `signature` is the receipt transaction |
| `quarantine` | A receipt did not match its operation; the item stays locked until an audited admin resolution |

`network` reports RPC health separately (`up`, `degraded`, `out_of_service`). Logs carry the operation UUID, item instance and signature; responses carry no account IDs, and another account's operation answers 404.

## Tests (CI)

- `AssetCustodyTest`: export persisted before any receipt and idempotent; expired → `incomplete` → resend with the same identity; not-yet-finalized transaction keeps the cursor; finalized matching receipt applied once; the same signature notified again and a duplicate event in a later transaction change nothing; a second pass resumes after the durable cursor; gift (another wallet holds the asset) then return to the new holder's account restores the item once and unlocked; a return receipt for another destination is quarantined; release from custody with the wrong owner quarantines the item and keeps it locked; an RPC failure stays inside the indexer.
- `AssetProgramTest`: IDL-driven event decoding, events logged by Core or another program ignored, `return_item` discriminator and account order.
- `WeaponBridgeTest`, `ChainNetworkTest` unchanged and passing.

## Devnet round trip (2026-12-03)

Pilot stack from OPS-01 (`server/compose.devnet.yml`) with this branch.

| Check | Result |
|---|---|
| Indexer from an empty cursor | Read the program's history from deployment; the unpause `Paused` event recorded, not applied |
| Export to a holder wallet | `applied` 4.0 s after the request ([export](https://explorer.solana.com/tx/3cGHEdpQkiN69dPfjHpvaVRJ6JWZSvFhBEDnpy9KvKedyztH8mgdV439EzVzWx82n6tJSxuhYkGFMRUzWJyJYW2H?cluster=devnet)); the item disappears from the usable inventory while exported |
| Holder signs `return_item` once | [return](https://explorer.solana.com/tx/5K9xdNcY6sQEQnN5X9JrAJutEe1et9XJKByg6nG7Fyzgcefb7845gVMCR6n4F7TSD3krSu74wyh3GkuCDgQ7Z5cH?cluster=devnet) finalized; `applied` 4.0 s later; the item is back in the inventory, unlocked; `chain_assets` `in_game`, holder = custody PDA |
| First attempt rejected in preflight | The display-name key (33 bytes) exceeded `MAX_NAME` 32: the operation showed `incomplete`, no change. Fixed by naming assets with the content id; the rejection reason is now logged |

## Wallet-free play (AC4)

Only `AssetCustody` uses `AssetChain`. Trade, crafting and expedition paths are unchanged: they read inventory and item locks from PostgreSQL only, and enqueuing an outbox intent is a database insert. The indexer runs on its own scheduler thread and catches RPC errors. OPS-01 measured wallet-free registration while RPC was unreachable (readiness 200, health `DEGRADED`).
