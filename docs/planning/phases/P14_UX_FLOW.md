# P14 UX-01 wallet and item flow

Implements [#448](https://github.com/TronkIshere/Luna-Dust/issues/448) `P14-UX-01`. Page: `/custody/v1/items.html` (`server/service/src/main/resources/wallet/items.{html,js}`). Shared logic for this page and the P15 browser client: `custody-core.mjs`, tested by `server/service/src/test/js/custody-core.test.mjs` (run in CI by `scripts/ci/test_custody_js.py`). API: `/custody/v1` ([contract](../../../contracts/chain-assets/v1/README.md)).

## 1. One entry point

The item page is the single place for every item route. After sign-in it shows the linked wallet (or **Link wallet**: challenge, sign on `/wallet/link.html`, **Check link**), the items in game, and the items on chain.

| Intent | Where | Recipient confirmation | Quote / fee preview | Signing | Status shown |
|---|---|---|---|---|---|
| **In-game transfer** (to another account) | Sanctuary trade in the game client. The page says so and offers no wallet step | Trade confirmation in game | None (no chain) | None | Trade result |
| **Export to wallet** | In-game list, **Export to wallet** | The linked wallet shown above | "Server pays the network fee" | None by the player (service-signed) | submitted → applied; the item is locked in game meanwhile |
| **Wallet gift** | On-chain item held by you, recipient address, **Gift via wallet** | `recipient_linked` says whether the address belongs to a Luna Dust account (without naming it); a final confirm names item, address and fee and warns that it cannot be undone | Network fee `5,000` lamports of test SOL, paid by your wallet | One wallet signature (Core transfer, no program call) | Explorer link; the recipient sees the item after the holder refresh |
| **Sale** | On-chain item held by you, price, **See sale fees** | The buyer is anyone; the escrow pays on `buy` | Buyer pays the price in test LD; seller receives the price minus 3% royalty, 1% treasury and 1% burn | Seller signs `list_item` once; the buyer signs `buy` once | Listing and sale events |
| **Return to game** | On-chain item held by you, **Return to game** | Your own account (destination commitment) | Network fee `5,000` lamports, paid by your wallet | One wallet signature (`return_item`) | submitted → finalized_not_applied → applied; the item reappears unlocked in game |

These are separate intents: a gift is a plain wallet-to-wallet transfer and never goes through the market; the market is only for sales. Wallet signing uses Wallet Standard `solana:signTransaction` on `solana:devnet` with server-built legacy transactions (fresh blockhash, the wallet as fee payer); the page sends the signed bytes to devnet.

**Status.** An operation's state comes from receipts, not from the send reply. The page polls `GET /custody/v1/operations/{id}` and keeps polling with backoff when the call or the RPC fails, so the status catches up by itself when the RPC recovers. `network` (`up`, `degraded`, `out_of_service`) is shown next to the state. The operation ID is kept in `localStorage` per account and in the URL (`?op=<id>`); reload, a closed tab or a cancelled signature resumes the same operation.

**Retry.** A retried export or return reuses the stored `Idempotency-Key`, so the server returns the same operation. Before asking for a new signature, the page rechecks the operation. If it is `applied` or a receipt is recorded, the page follows it and asks for no signature. If the last signature is younger than 120 s (it may still land), it refuses with `retry_wait`. Only after that window is the same operation signed again. An export whose transaction failed or expired (`incomplete`) can also be cancelled with **Huỷ xuất, giữ trong game** (`POST /custody/v1/operations/{id}/cancel`). The server first checks on chain that nothing happened (no asset for a first export, still in program custody for a release). It then unlocks the item and reports the operation as `cancelled`. A later retry with the same key never revives it ([#472](https://github.com/TronkIshere/Luna-Dust/issues/472)).

**Currencies.** Gold (game), LD (game market balance), *LD thử nghiệm (devnet)* (Token-2022 test mint, 6 decimals) and *SOL thử nghiệm (devnet)* (fees, 9 decimals) always carry distinct labels.

**Unsupported or not yet wired.** The sale row shows the fee preview. The seller's `list_item` and the buyer's `buy` are program instructions (MKT-01); their page buttons arrive with the P15 browser client, which reuses `custody-core.mjs`.

## 2. Receipt view

Each on-chain item in the page shows:

- the game item ID
- the asset address (Explorer)
- the state, with *legacy P9 asset* where it applies
- its history: every operation with kind, state, the wallet involved and the Explorer transaction

So the ownership evidence reads A → B on one item ID. Devnet example (2026-12-03), item `account:13:knight_1.weapon`, asset [`3HhG2TCW…csb4`](https://explorer.solana.com/address/3HhG2TCWuuyTLhLKApnxT1GcwMuTjGsnoTFbKUATcsb4?cluster=devnet):

| Step | Wallet | Transaction |
|---|---|---|
| Export by account A | A `9HGjhBvJ…49c9` | [export](https://explorer.solana.com/tx/3rqs2Jou2EGVNdPY8vJkr7mjAb26YGsoB8CfhQZksoUacgJzWhzfLBpc1aHrbBHf8TZQT8dJAqbHarQ5yicXifZC?cluster=devnet) |
| Wallet gift A → B (server-built transaction signed by A's key) | B `pD1bgDtq…ytK3` | [gift](https://explorer.solana.com/tx/3YFpouxz64hMPyY7p5ZpHriPZXTuuT9avA7RKPRKeLQKZhFkJ4abhzEts7vor78wsg3Mn2uP2LzEt7o9DK2WKATY?cluster=devnet) |
| Return to account B (server-built transaction signed by B's key) | B | [return](https://explorer.solana.com/tx/46No9nKRSZWRcjcdQLbv94vDxa3uGy3yG6fsy1UcZ2on3L9RRa2dLxNb6zrsQ7JBjZvNUmVxA9FjFUJi1m27dzG1?cluster=devnet); `applied`; the item is in B's inventory, unlocked |

## 3. Error codes and retry actions

HTTP problems carry a stable `code`. Wallet codes are raised by `custody-core.mjs` before anything is sent.

| Code | Where | HTTP | Meaning | Retry action |
|---|---|---|---|---|
| `wallet_missing` | page | — | No Wallet Standard Solana wallet | Install a wallet, reload |
| `wallet_devnet_unsupported` | page | — | The wallet or the chosen account does not offer `solana:devnet` | Enable devnet in the wallet or choose another |
| `wallet_wrong_account` | page | — | The connected account is not the linked wallet | Switch account in the wallet, retry |
| `wallet_connect_cancelled` | page | — | Connection refused | Retry |
| `wallet_signing_cancelled` | page | — | Signature refused; nothing sent | Retry: the same operation is reused |
| `retry_wait` | page | — | A signature from less than 120 s ago may still land | Wait; the status updates by itself |
| `invalid_request` | API | 400 | Missing or oversized key or item | Fix the request |
| `invalid_recipient` | API | 400 | Not a Solana address | Correct the address |
| `link_wallet_first` | API | 409 | No linked wallet | Link a wallet |
| `custody_disabled` | API | 409 | No assets program on this server | None (operator) |
| `ineligible_item` | API | 409 | The item cannot be exported | None |
| `item_in_transition` | API | 409 | Another operation on the item is not finished | Follow that operation |
| `idempotency_key_reused` | API | 409 | The key was used for another item or kind | New key |
| `wallet_not_holder` | API | 409 | The linked wallet does not hold the asset | Use the holding wallet, or link it |
| `gift_to_self` | API | 409 | The recipient is your own wallet | Choose another recipient |
| `unknown_item` / `unknown_operation` | API | 409 / 404 | Not found (another account's operation also answers 404) | None |
| `bridge_reconciliation` | API | 409 | Reconciliation found a mismatch; writes are frozen | Retry later |
| `bridge_migrating` | legacy `/bridge/v1` | 409 | Legacy writes are frozen for migration | Use the item page |
| `chain_unavailable` | API | 503 (retryable) | The RPC did not answer while the transaction was being built | Retry the same request |
| `expedition_active` | API | 409 | The account is on an expedition | Return to Sanctuary |
| `insufficient_capacity` | receipt apply | — (shown as `finalized_not_applied`, `detail`) | The pack is full when the return lands | Free a slot; the return applies by itself |
| `not_cancellable` | API (`POST /custody/v1/operations/{id}/cancel`) | 409 | Only an export whose transaction failed or expired, with no receipt, can be cancelled | Wait for the status |
| `chain_state_unexpected` | API (cancel) | 409 | The chain shows the export took effect (asset exists, or no longer in custody) | None: reconciliation follows the receipt (operator) |
