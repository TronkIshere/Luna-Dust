# Sanctuary trade verification (#308)

[Two-client recording](P6_BE02_TRADE.mp4) shows the host on the left and the guest on the right. Two Windows release clients connected to the packaged service and PostgreSQL 18.7 in isolated local staging. The driver used the Town buttons and trade forms in both clients. The five LD of starting credit for the guest were synthetic fixture funds with a matching ledger entry. The full rendered sequences are combined side by side at five frames per second.

| Staged receipt | Host inventory change | Guest inventory change | Ledger |
|---|---|---|---|
| `trade:2`, barter | Apron `account:1:barber_surgeon_3.armor` leaves and Daggers `account:2:rogue_2.weapon` arrive. Balance 0 LD, pack 1/16. | Daggers leave and Apron arrives. Balance 5 LD, pack 1/16. | Two inventory events, zero postings. |
| `trade:3`, sale | Daggers leave. Balance 4 LD, pack 0/16. | Daggers arrive. Balance 1 LD, pack 2/16. | Two inventory events, one balanced transaction. `player:2 −4`, `player:1 +4`. |

Both clients saw revision 2 and the same committed receipt for each trade. The recording includes both sides' post-trade summaries. The runner verifies stable item ownership, pack use, both clients' balances, and the PostgreSQL inventory event counts. Ledger reconciliation found zero balance or transaction discrepancies.

Recording SHA-256 `e947b20d288c6a4e61c5a5ed2e004e855ed8a0922b3339b20b344aadf8185d6e`. Duration 14 seconds, 70 frames. The runner saves both machine logs and the reconciliation JSON alongside the source frames. The recording ran from the reviewed source rebased on `3152eb2e8dffc81a7a4675b3e6119d8fbd1d2381`.

```sh
python scripts/ci/validate_trade_pair.py build/godot/windows --output build/trade-evidence --record
```

`TradeApiTest` runs through authenticated HTTP on real PostgreSQL. Its six tests cover privacy, offer edits and stale revisions, cancellation, stale ownership, insufficient LD and capacity, leaving or expiring then re-entering, racing duplicate requests, an Embark race and rollback after both journal writes with exact-key retry. It verifies that a v2 expedition command still uses client sequence 1 after two trades and that a fresh query replays it after cache eviction. `sanctuary_trade_test.gd` passes nine checks that cover unsaved drafts, stable gear IDs, revision pinning, Vietnamese labels and receipt recovery after a previously received item has moved.
