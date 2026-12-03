# P14 GATE-01 integrated devnet qualification

Evidence for [#452](https://github.com/TronkIshere/Luna-Dust/issues/452) `P14-GATE-01`. Raw results: [`p14-gate/run.json`](p14-gate/run.json) (every step, signatures included), [`p14-gate/ledger.json`](p14-gate/ledger.json) (legacy dry run and reconciliation after the fix), [`p14-gate/run1-aborted.json`](p14-gate/run1-aborted.json) (the first run, stopped by finding 1).

## Baseline (one build)

| Item | Value |
|---|---|
| Baseline commit | `334f2f48eefbeaaf96c8f1cc0e29816287f3d670` (master after #471) plus this PR's ledger fix (finding 2); the pilot service was rebuilt from this branch for the ledger rerun |
| Cluster | devnet, genesis `EtWTRABZaYq6iMfeYKouRu166VU2xqa1wcaWoxPkrZBG`, public RPC `api.devnet.solana.com` |
| Program | `GkYNXmZ2NcS1t4bTtXoHbXsYWFRBjxWQF7KiWRWTqA56`, programdata `5Q4yT3H3tdP5VkbV3oFieGKQJf1gptYGi4quN33GN3jF`, deployed in slot 529021369 |
| Program binary | on-chain bytes equal `target/deploy/luna_assets.so`, SHA-256 `ed752747151b9ff27f977966ba638a8e943f024af90d929d1dfed17b58d566b3` |
| IDL | [`contracts/chain-assets/v1/luna_assets.json`](../../../../contracts/chain-assets/v1/luna_assets.json), file SHA-256 `644a2a23af45bc161b3c77292bda4b765b03eb9af7a7b9fbb6b9fc0211c5ca2f`; same content as the built IDL (canonical JSON SHA-256 `46b46f92157c3f5510181e9b55ea044371e4a14e659d07406422e97ef5a11ee6`) |
| Database schema | Flyway version 34 (`V34__legacy_migration.sql`) |
| Stack | `server/compose.devnet.yml` on one Windows 11 machine, `LUNA_LEGACY_WRITES=false`, `LUNA_INDEX_MS=1000` (D-63) |
| Run | 2026-12-03T14:13:15Z → 2026-12-03T14:16:47Z; accounts A, B, D linked to fresh wallets, buyer C a wallet with no account |

## AC1 player routes on that build

| Route | Result | Evidence |
|---|---|---|
| Canonical sword export to A | `applied`; asset [`Co8nvuTd…`](https://explorer.solana.com/address/Co8nvuTd9e2G33LxJiYdMnCT54q49gLuVDLQz63XGBGR?cluster=devnet); the item left A's inventory | [3bNGmxJ9…](https://explorer.solana.com/tx/3bNGmxJ9Rm3HwyJV2qHyxCtHezJd5bCgpA7hLnjKHP5zvw5sJSWMhANbvUDHyEBRxmGZvx3RtrSFE7HbU6G1xwfX?cluster=devnet) |
| Direct wallet gift A → B | Plain Core transfer signed by A. Fee 5,000 lamports, paid by the wallet; project fee 0. B saw the item 26.1 s later (30 s holder refresh, D-63); A is no longer the holder | [369a7tB7…](https://explorer.solana.com/tx/369a7tB7QvK4Pi7FqBV6q9A8qcgvMzd7563f4WjZv7wmJCrrfongCfMX4haaivj1cT9XGkmBvLva6sceus6Z5ETF?cluster=devnet) |
| Return by B | `applied`; the sword is in **B's** inventory, not A's | [2d8DZ8ni…](https://explorer.solana.com/tx/2d8DZ8niEPLQmo1pbE1t8cT9hAdM2LzUt198jAKJgHmtbXF2QTm5QxHS1dxgxow9AphD4SnpEb1U7X7ykDiEuN9y?cluster=devnet) |
| Repeat release to B | `applied`; **same asset address**, rent 0, one `chain_assets` row | [3hAWxKA2…](https://explorer.solana.com/tx/3hAWxKA2BYpXxVXYXfJNyq7JJm8g8cLEzLVkt6ZJpsAW7P5QTDNfKQM7tSSaYmTJAa4pP6BRcdC2PPtwQqL6dqqM?cluster=devnet) |
| Seller-offline sale | B listed for 100 tLD and signed nothing afterwards. C bought with one signature: C paid 100, B received 95, royalty 3, treasury 1, 1 burned. The listing closed and the asset is owned by C. Java moved the holder to C on the next refresh and kept the sword out of B's inventory | list [4QJwxm9J…](https://explorer.solana.com/tx/4QJwxm9JKn9qXfzJ6DnWfYecfbPpCvobNWDQfgRk3JWi5ihpQcwtg7t4GFBEW3ssiasboEmDYibwzXUrwMbMwYb2?cluster=devnet) · buy [M7jxxBBg…](https://explorer.solana.com/tx/M7jxxBBgswQx8MmziG3JQruN5UxbENsXXxRGkPo3sJZTMqxZdZgxLsvaCXLngRTzVPTwCGK7c8Ch2mRaZuCHbzi?cluster=devnet) |
| Character record issue and retire | Record enrolled to A's wallet, then retired as a memorial (state `retired`) | [enrol](https://explorer.solana.com/tx/53bbWuFrfuBb98LGcuoSdhgE1S9Uj473meniKaZuo8nfsQLzsufwz2Tno8you6QYLvyW6qEtGoggDozosmoyjzhh?cluster=devnet) · [retire](https://explorer.solana.com/tx/5Nf6UoiHQmwdC1piHiqwGiVfTCe5LH6xP2Lk2DzPRcBGMizXCgLSrDhJJiBmTWzbYX3zsWE82bjHGkGjM4Rowihc?cluster=devnet) |
| Funded order settlement | C funded 2 tLD. The service accepted for a wallet-free supplier and settled: 1.9 tLD to the game reserve, the order closed | [fund](https://explorer.solana.com/tx/5eJkNus1Qb1s2hC3xvBLAJFssaJbXs4N1AzhWEHC6QM1qMd42D5D6Mr8oHphhrFeYpxsDAaFPye7wDyiuacAuuT9?cluster=devnet) · [accept](https://explorer.solana.com/tx/2SjjP8dFPwexEZMAFa35DtaWRj7RE9ci1PULvqXDxueUYi7h8HK3QC7MzxyMXY6E6u7xKNJ44QR7h94LNf7mNAqY?cluster=devnet) · [settle](https://explorer.solana.com/tx/3tzerq6YMFvEzzqxXo5Wm11o9CeFyqgTLNvFzXBB7z2Ka8msn9ss4V4Q9PWuujvoxzrfPhxSewkRes3xYrr4VcYe?cluster=devnet) |
| Wallet-free play, healthy and degraded chain | Same stack: registration and play with the chain `healthy`, and with the primary RPC unreachable (`DEGRADED`, `POST /auth/register` 201) | [OPS pilot](P14_OPS_PILOT.md#qualification-run), [adapter](P14_ADAPTER.md#wallet-free-play-ac4) |

The sale, the character record and the order were driven straight against the program with test keys (the service key signs where the design says it does). The Java service does not build these transactions yet: listing and buy buttons arrive with the P15 browser client (`P14_UX_FLOW.md` §1). Java records their receipts and follows the holder.

## AC2 reconciliation

| Case | Result |
|---|---|
| Wrong holder | The gift and the sale both moved the asset to a holder Java did not expect. Java followed the chain (B, then C) and never put a second copy in the game: the sword stayed out of A's and B's inventories while held in a wallet |
| Duplicate delivery | The export request was sent twice with the same `Idempotency-Key`: one operation. The return's signed bytes were sent a second time: the cluster refused it (already processed), and there is one receipt for the signature |
| Worker restart | The service was restarted right after D's export was queued. Ready in 14.5 s; the operation was `applied`, outbox `finalized attempts=1`, one `chain_assets` row |
| Legacy dry run | After the fix (finding 2): 2 items, 3 addresses, dispositions import canonical 2, historical 1, **0 blocking**, open listing total 0, no pending legacy intent |
| Whole database after the run | 0 items with more than one asset row, 0 asset addresses used twice, 0 new quarantined operations, 0 unapplied receipts |
| Operations not terminal | 2 at the time of the run, both from #446 development before the name fix (finding 3). They were cancelled after the #472 fix, and 0 remain |

Running reconcile again much later reports `treasury balance changed` (0 → 1,900,000). That is the order settlement from this run paying the reserve. Reconcile compares against the cutover moment and is meant to run right after it ([migration evidence](P14_MIGRATION.md)).

## Findings

1. **Sales could not complete on devnet (fixed in this PR).** The deployed config used the admin wallet for both royalty and treasury. `buy` takes both token accounts as mutable, so Anchor refused every purchase with `ConstraintDuplicateMutableAccount`. The localnet tests used distinct wallets and did not catch this.
   - Fix: `scripts/initialize.mjs` now takes a separate royalty wallet and refuses one equal to the treasury.
   - Devnet: [set_config](https://explorer.solana.com/tx/4eqM7siyNAd7AaKAkm7gSgrVnMm3MamuTpprE6oGpafMk2G7oDD2Dc2JVWxkpa6yMJ3xsX1Sz8CLUPFuCusAYkpt?cluster=devnet) set royalty to `GxyVTMJM…` (key kept outside the repository, `luna_assets-royalty.json`).
   - The listing left open by the first run was then [bought](https://explorer.solana.com/tx/2QNgjLET1xNr8n4frtD56o9PNz8sAvjUxp1MovRYfrVSmKeF6fBNVsNkP2KcjJxTMaxTuQhGViwxBEhg1AKsoV2H?cluster=devnet) with the same 95/3/1/1 split.
2. **The legacy dry run flagged a migrated item as a blocking "additional playable copy" (fixed in this PR).** After an imported legacy asset was returned through the new program, its game item was unlocked. The ledger checked the lock before checking whether the asset was imported, so it reported the item as a blocking copy, and any later cutover or reconcile would abort.
   - Fix: the import check now comes first in `LegacyMigration`.
   - `LegacyMigrationTest` returns the imported asset and asserts `already imported` with 0 blocking rows. It fails without the fix.
3. **A permanently rejected export kept the item locked (fixed in [#472](https://github.com/TronkIshere/Luna-Dust/issues/472)).** A retry resent the first payload, so two pre-fix development operations on the pilot could never complete. An `incomplete` export can now be cancelled by the player or by an operator (`/admin/chain/operations/{id}/cancel`) once the chain shows it never took effect. Both pilot operations were cancelled on 2026-12-03: the swords are unlocked, and no operation on the pilot is pending.

## AC3 evidence kept together

| Evidence | Where |
|---|---|
| Baseline commit, program ID, binary and IDL hash, schema version | [Baseline](#baseline-one-build) |
| Checkout receipts | [AC1](#ac1-player-routes-on-that-build) sale row and `run.json` |
| Pilot deployment and recovery | [P14_OPS_PILOT.md](P14_OPS_PILOT.md) |
| Migration and rollback | [P14_MIGRATION.md](P14_MIGRATION.md) and [AC2](#ac2-reconciliation) |
| PERF-01 before and after | [P14_PERF.md](P14_PERF.md) (D-63, approved by the Owner) |
| Adapter, receipts, recovery | [P14_ADAPTER.md](P14_ADAPTER.md) |
| Wallet UX and error codes | [P14_UX_FLOW.md](../P14_UX_FLOW.md) |
| **Two wallets in two independent browsers** | **Not done: needs a person with two browser wallet extensions** (Owner action). This run used two throwaway keypairs signing the exact server-built bytes, which checks the transactions but not the browser wallet integration |

## AC4 Owner activation decision

**Decided by the Owner on 2026-12-03: HOLD** ([D-64](../../../OPEN_QUESTIONS_AND_DECISIONS.md)). The P13 widening condition (the 14-day devnet window with invited players, measured against [P13 §6.5](../P13_SOLANA_ECOSYSTEM_EXPANSION.md)) has not been met, because that window has never run. The evidence therefore stays on the restricted candidate.

| Rollout | Available |
|---|---|
| Restricted candidate: team-run test wallets, test mint, local pilot stack, demo data created by the team | Yes |
| Invited or public players, hosted public server, wider devnet activation | **No**, until the 14-day window runs and the Owner decides again |
| Mainnet, real value | No (G3/G4) |
