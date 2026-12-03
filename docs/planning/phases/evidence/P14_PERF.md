# P14 PERF-01 player friction and cost

Evidence for [#451](https://github.com/TronkIshere/Luna-Dust/issues/451) `P14-PERF-01`. Decision record: [D-63](../../../OPEN_QUESTIONS_AND_DECISIONS.md) (proposed, Owner approval pending on #451). Raw rows: [`p14-perf/`](p14-perf/) (`idx5000.json`, `idx1000.json`, `idx1000-fixed.json`, `summary.json`); every row carries its transaction signature.

## Method and environment

- **Where.** Devnet (genesis `EtWTRABZ…rkZBG`, public RPC `api.devnet.solana.com`). The OPS-01 pilot stack (`server/compose.devnet.yml`) ran on one Windows 11 developer machine with Docker Desktop and the WSL toolchain, on 2026-12-03, from this branch.
- **Run.** Each run uses 10 fresh accounts. Each account links a fresh holder keypair and does these single-item attempts in order:
  1. Export (new recipient: first export mints the canonical asset).
  2. Return.
  3. Re-export (returning holder: release of the same asset).
  4. Return again, or, for accounts 1–3, a wallet gift to a new recipient instead.
- **Signing.** Holder transactions are the exact server-built bytes from `/custody/v1/returns` and `/custody/v1/gifts`, signed and sent the way a wallet does it (`signTransaction`, then `sendRawTransaction`).
- **Pending.** For an export: the time until the `POST /custody/v1/exports` reply. For a return: from the wallet resolving (the send returned) to the operation status answering.
- **Finality to inventory.** From the moment the script sees `getSignatureStatuses = finalized` (polled every 0.5 s) to the operation reaching `applied`, polled every 0.1 s.
- **Chain latency.** Reported separately: request or send to finalized.
- **Size, compute, fee and rent.** From `getTransaction` (finalized). Size is the serialized transaction. Rent is lamports moved into accounts created by the transaction.
- **Before.** The legacy P9 bridge, measured on the legacy transactions created in the MIG-01 rehearsal (3 withdrawals, 1 deposit).

## Before and after per player route

| Route | Wallet prompts | RPC submissions | Size (bytes) | Compute (CU) | Network fee (lamports) | Rent (lamports) | Extra steps |
|---|---|---|---|---|---|---|---|
| **Before** first withdrawal (P9 `weapon_mint`, n=3) | 0 | 1 (service) | 719 | 20,266 | 10,000 (2 signatures: service + asset keypair) | 3,032,125 | — |
| **Before** re-withdrawal (n=2) | 0 | 1 | 719 | 20,266 | 10,000 | **3,032,125 again: a new asset every time** | — |
| **Before** deposit (transfer to memo PDA, n=1) | 1 | 1 (wallet) | 242 | 5,087 | 5,000 | 0 | **"check deposit" click with the signature**; the asset is parked for good |
| **Before** sale | 2 (seller and buyer co-sign) | 1 | — | — | — | — | seller must be online at checkout |
| **After** export, new recipient (n=10) | 0 | 1 (service) | 619 | median 31,911, p95 37,161 | 5,000 | 2,905,950 (asset + item record, once per item) | — |
| **After** re-export, returning holder (n=10) | 0 | 1 (service) | 425 | 18,045 | 5,000 | **0: the same canonical address** | — |
| **After** return to game (n=17) | 1 | 1 (wallet) | 424 | 17,573 | 5,000 | 0 | none: the receipt is applied automatically |
| **After** wallet gift to a new recipient (n=3) | 1 | 1 (wallet) | 274 | 5,848 | 5,000 | 0 | none: plain Core transfer, no listing, no project fee |
| **After** fixed-price buy | 1 (buyer only) | 1 | — | — | — | — | seller offline: `buy` has a single signer, the buyer (IDL; `market.test.mjs`) |

## Latency against the pilot budget (after, `idx1000-fixed`, n per row as above)

| Route | Pending: median / p95 / max (s) | Finality → inventory: median / p95 / max (s) | Over budget | Chain: to finalized, median / p95 (s) |
|---|---|---|---|---|
| Export, new recipient | 0.041 / 0.373 / 0.373 | 0.564 / 1.009 / 1.009 | 0 / 10 | 2.325 / 3.672 |
| Re-export, returning holder | 0.026 / 0.049 / 0.049 | 0.507 / 1.224 / 1.224 | 0 / 10 | 2.468 / 3.469 |
| Return to game | 0.010 / 0.316 / 1.393 | 0.336 / 1.167 / 2.129 | 0 / 17 | 1.138 / 1.851 |

Budget (D-63): pending within 2 s of the wallet resolving, inventory within 5 s of finality. Raw counts: 37 attempts with an inventory step, 0 over either budget.

## Traced bottleneck and decision

| Run | Configuration | Finality → inventory over 5 s | Pending over 2 s | Cause |
|---|---|---|---|---|
| `idx5000` | index every 5 s, holder refresh in each tick | 6 / 37 (p95 5.9 s) | 0 | the 5 s indexing interval alone |
| `idx1000` | index every 1 s, holder refresh in each tick | 8 / 37 (p95 6.2 s) | 4 / 37 | each tick also read 20 asset owners: about 20 extra RPC calls per second from the service rate-limited the public RPC (HTTP 429), delaying both indexing and sends |
| `idx1000-fixed` | index every 1 s, holder refresh on its own 30 s schedule | **0 / 37** | **0 / 37** | — |

Decision (proposed in D-63, pending Owner approval): index every 1 s on the pilot, and keep the holder refresh separate at 30 s. Chain inclusion and finality are outside the budget and reported in the last column above.

## Batching and sponsorship

No batching is proposed: every route is a single-item transaction of at most 619 bytes and 40,161 CU, so there is no measured player path a batch would improve. No fee sponsorship is active. Players pay 5,000 lamports of test SOL per signature, and the service pays export fees and the one-time rent. Any batch or sponsorship needs a new measurement, a rate limit and Owner approval before activation (#451 AC4).
