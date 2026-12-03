# P14 program design (ADR-13)

> Deliverable of [#435](https://github.com/TronkIshere/Luna-Dust/issues/435) `P14-ADR-01`. Baseline `8084feb`. Decision record: [ADR-13](../ARCHITECTURE_DECISIONS_TO_RESOLVE.md#adr-13--p14-asset-program) and D-62 in [OPEN_QUESTIONS_AND_DECISIONS.md](../../OPEN_QUESTIONS_AND_DECISIONS.md). Accepted under the owner's 2026-12-03 instruction to run P14 end to end; the owner may reopen any row. Devnet and test assets only. Mainnet, real value and token launch stay out of scope.

## 1. Inventory of the current surface

| Surface | Today (code) | Signer | Authoritative owner | P14 disposition |
|---|---|---|---|---|
| `POST /bridge/v1/weapons` withdraw | `WeaponBridge.withdraw` locks the item, writes `weapon_withdrawals` and a `weapon_mint` outbox intent. A **new Core keypair asset** each time (`asset` is `UNIQUE`). | Server authority (fee payer, issuer) | Java until finalized, then the wallet | Replaced by `export_item`: canonical PDA asset, reused on re-export. Old route kept as an alias that calls the new flow. |
| `GET/POST /bridge/v1/weapons/{id}/deposit` | Holder transfers to `findProgramAddress(["LunaDust/deposit", asset, wallet], Memo)`. Off-curve and owned by no program: **the asset can never move again**. | Holder | Java after finalized proof | Replaced by `return_item` into the program custody PDA. Legacy deposit stays readable; new legacy deposits are frozen at cutover (§8). |
| `POST /bridge/v1/weapons/{id}/list`, `GET/POST /bridge/v1/market/{id}/buy`, `DELETE /market/{id}` | Listing is a server row. Sale is one transaction **co-signed by seller and buyer**. Cancel only removes the row; a co-signed transaction can still land until its blockhash expires. | Seller + buyer | Wallet | Replaced by on-chain escrow `list`/`buy`/`cancel`/`expire` (§4.3). Old listings are closed in legacy (MIG-01). |
| `GET/POST /bridge/v1/conversion` | Holder burns tLD, worker pays devnet SOL (`devnet_sol` intent). | Holder, then server | Java ledger of payouts | Kept unchanged (test SOL conversion retained, bounded at 100,000 lamports per tLD). |
| `/wallet/v1/*` (`WalletController`) | One-time ed25519 challenge, one wallet per account. | Holder (message only) | Java | Kept. Linking stays a message signature, never a transaction. |
| `/sanctuary/market/v1/bridge/*` (`MarketDustBridgeController`) | Test-LD deposit (`TransferChecked` + memo) and withdrawal from the reserve wallet. Ledger is authoritative. | Holder / server | Java ledger | Kept. Supported mint fixed by config (§3). |
| `/sanctuary/orders/v1` (`CraftingOrderController`) | Ledger escrow `system:crafting-order-escrow`. | Server | Java ledger | Kept as the wallet-free path. Optional on-chain funding added (§4.4). |
| `/integration/v1` (`IntegrationController`) | Signed external receipts (P13 ecosystem contract v1). | Integration key | Java | Unchanged; new receipts are added as new event types. |
| `chain_outbox`, `ChainOutboxWorker`, `ChainReconciler`, `SolanaChainAdapter` | Intent → signed wire committed before send → resend same signature → reconcile. | — | — | Reused. New intent kinds and a receipt cursor (ADAPTER-01). |

Server-only claims today: issuer royalty wallet, deposit credit and the "listing open" flag exist only in PostgreSQL. After P14, custody, listing and funded-order state live in program accounts; Java mirrors them from finalized receipts.

## 2. Operation ledger (before → after)

One row per player route of [P14 §2.1](P14_SOLANA_ASSET_MOBILITY_AND_SETTLEMENT.md#21-player-routes-and-signature-budget) and the settlement surfaces of §2. "Event" is the program event Java consumes; every event carries `version`, `op_id` (16 bytes, the Java operation UUID, or zero for holder-initiated actions without one) and the item/listing/order key.

| Route | Before | After: instruction or Java transaction | Signer | Owner after finality | Event | Recovery |
|---|---|---|---|---|---|---|
| In-game gift | `trade` Java transaction | Unchanged Java transaction | — | Java | — | Java rollback |
| First export | `weapon_mint` intent, new keypair asset | Java lock + `export_item(op_id, item_key, uri)` creating the canonical PDA asset to the linked wallet | Service authority | Wallet | `ItemExported` | Outbox resend same signature; if expired with no asset at the PDA, re-submit same `op_id`; if asset exists, apply. |
| Re-export | New keypair asset | Java lock + `release_item(op_id, item_key, wallet)` moves the same asset from custody PDA | Service authority | Wallet | `ItemReleased` | Same as export. Duplicate release fails `NotInCustody`. |
| Wallet gift | Core transfer (unmanaged) | Plain Core `TransferV1` by the holder. No program call, no fee. | Holder | Wallet | none (observed by reconciliation) | Reconciler updates `expected_owner`. |
| Return to game | Transfer to memo PDA + `POST deposit` | `return_item(op_id, item_key, dest_commitment)`; holder moves asset into custody PDA. | Holder | Custody (Java credits `dest`) | `ItemReturned` | Java applies once per `op_id`; finalized receipt without a pending op → quarantine. |
| List | Server row | `list_item(item_key, price, mint, expires_at)`; asset moves holder → custody PDA, `Listing` PDA created | Seller | Program escrow | `Listed` | Cancel or expire returns asset to seller. |
| Buy | Co-signed transfer | `buy(listing, expected_price, expected_mint)`; Token-2022 transfers + burn + Core transfer to buyer | Buyer | Buyer wallet | `Sold` | Atomic; failure changes nothing. |
| Cancel listing | Delete row | `cancel_listing` | Seller | Seller wallet | `ListingClosed{reason: cancel}` | — |
| Expire listing | Not possible | `expire_listing` after `expires_at` | Anyone (worker) | Seller wallet | `ListingClosed{reason: expire}` | Any keeper can run it. |
| Fund order on chain (optional) | Ledger escrow only | `fund_order(order_id, amount, deadline)`; tLD → order vault | Funder | Program vault | `OrderFunded` | Expire refunds to recorded funder ATA. |
| Settle order | Ledger | `settle_order(order_id, payout)` after Java delivery commit | Service authority (delivery attestation) | Payout account | `OrderSettled` | Before `deadline` only; Java delivery is already committed. |
| Cancel / expire order | Ledger | `cancel_order` (funder, unaccepted) / `expire_order` (anyone after deadline) | Funder / anyone | Funder | `OrderClosed` | — |
| Character record | none | `enrol_character`, `snapshot_character`, `retire_character` | Service authority | Account-bound (§6) | `Character*` | Retire is idempotent. |
| Test LD deposit / withdraw / conversion | P12.3c / P9 | Unchanged | Holder / server | Java ledger | — | Unchanged |

## 3. Identities, roles and configuration

| Item | Rule |
|---|---|
| Program | One Anchor program `luna_assets` at `server/chain-programs/`, modules `registry`, `custody`, `market`, `orders`, `characters`. IDL in `contracts/chain-assets/v1/`. Split only if an upgrade-isolation need appears. |
| `Config` PDA | Seeds `["config"]`. Holds `admin`, `service`, `treasury`, `royalty`, `allowed_mint`, `equipment_collection`, `character_collection`, fee schedule, `paused`, `version`. Exactly one per deployment. |
| Roles | **Upgrade authority** (program deploy key, offline file, never on the service host). **Admin** (`set_config`, `pause`; separate key). **Service** (export, release, settle, character records; the hosted signer, rotatable by admin). **Holder** (return, list, cancel, buy, fund). **Anyone** (expire). The service cannot change fees, mints or the admin. |
| Cluster | `localnet` and `devnet` only. Java readiness compares `getGenesisHash` with the configured value and refuses writes on mismatch (OPS-01). |
| Allowed mint | One Token-2022 mint per deployment (the tLD test mint). `buy`, `fund_order` reject any other mint (`MintNotAllowed`). |
| Stable item ID | `item_key = sha256("luna:item:" ‖ instance_id)` (32 bytes). The game instance UUID never appears in clear on chain. |
| Canonical Core address | Asset PDA `["asset", item_key]` created by Core `CreateV2` with the program signing. One address per `item_key` forever. Duplicate export fails because the account exists. |
| `ItemRecord` PDA | `["item", item_key]`: `asset`, `state` (`AtWallet`, `InCustody`, `Listed`, `Retired`), `last_op`, `exports` counter, `legacy` flag. |
| Custody PDA | `["custody"]`, the Core owner of every returned or listed asset. Only the program can sign for it. |
| `Listing` PDA | `["listing", asset]`: seller, price, mint, `expires_at`. At most one open listing per asset. |
| `Order` PDA + vault | `["order", order_id]`; vault is the order PDA's Token-2022 ATA. |
| Character PDA | `["character", character_key]`, `character_key = sha256("luna:character:" ‖ character_id)`; asset PDA `["character-asset", character_key]` in the character collection. |
| Account destination | `dest_commitment = sha256(account_id ‖ server_salt)`. Java checks it against the pending return op. No account ID is on chain. |

### 3.1 Fees, amounts and rent

| Flow | Rule |
|---|---|
| Sale | Basis points from `Config`: royalty 300 to `royalty`, treasury 100, burn 100, seller remainder (P9 split: 100 tLD → 95/3/1/1). Price 100 ≤ p ≤ 1,000,000,000 minor units. |
| Funded order | 9,500 supplier payout, 250 treasury, 250 burned (P13 split). Max 1,000,000,000 minor units. |
| Direct gift | No program call, no fee. Holder pays only the network fee. |
| Rent | Service pays rent for asset, `ItemRecord` and character accounts. Seller pays `Listing` rent and recovers it at close. Buyer pays its own ATA creation if missing; the quote shows it. |
| Precision | Integer minor units of the mint's decimals (tLD devnet mint has 6). |

## 4. State machines and pending states

### 4.1 Item custody (one canonical asset)

```
            export_item (service)                  return_item (holder)
 [InGame] ─────────────────────────▶ [AtWallet] ─────────────────────▶ [InCustody]
    ▲         (asset created once)       │  ▲   Core transfer (gift)        │
    │                                    │  └───────────────────────────────┘ release_item (service)
    │                                    │ list_item (holder)
    │                                    ▼
    │                                [Listed] ── buy ──▶ [AtWallet, new holder]
    │                                    └── cancel / expire ─▶ [AtWallet, seller]
    └── Java restores play only after ItemReturned is finalized and matches a pending return op
```

`InGame` is a Java state: the item has no asset yet, or its asset is `InCustody` and Java has applied the return. Play access exists **only** in Java `InGame` with the item unlocked. Every chain-facing state keeps the Java item locked, so an equipped or expedition-locked item can never be both outside and inside the game: export and list need the Java lock first (`ItemLocks` refuses during an expedition, co-op run or hunt), and Java unlocks only after the finalized return.

### 4.2 Pending states (Java side)

| Pending state | Deadline | Legal next | Evidence needed to unlock |
|---|---|---|---|
| `export_pending` | Blockhash expiry (~150 slots) per attempt; operator alert at 10 min | `exported`, `export_failed` | Unlock **only** when the asset PDA does not exist at `finalized` commitment after the signed wire expired. Otherwise stay locked (chain truth wins). |
| `exported` (`AtWallet`) | none | `return_pending`, observed `listed`/transferred | Never unlocks in game. |
| `return_pending` (op created, waiting for holder) | 30 min to sign; op stays valid until used | `returned`, `return_abandoned` | Abandoned op changes nothing: the item stays at the wallet. |
| `returned_unapplied` (finalized `ItemReturned`, not yet applied) | Applied by the next worker pass | `in_game` | `op_id` matches a pending op, `dest_commitment` matches the account, asset is `InCustody`. Mismatch → `quarantine`. |
| `release_pending` | As export | `exported`, `release_failed` | Unlock only if the asset is still owned by the custody PDA at `finalized` after expiry. |
| `listed` | `expires_at` ≤ 30 days | `sold`, `cancelled`, `expired` | Read from the `Listing`/`ItemRecord` account. |
| `quarantine` | Operator | `in_game`, `at_wallet`, `retired` | Operator decision with linked chain evidence (admin audit). |

`signed-but-unknown` (ambiguous submit) keeps the previous lock and polls the stored signature; it never re-signs before blockhash expiry (ADR-10 rule).

### 4.3 Listing escrow

`list_item` moves the asset to the custody PDA and creates the `Listing`. `buy`, `cancel_listing` and `expire_listing` all close that same `Listing` account, so only one of them can succeed. `buy` takes `expected_price` and `expected_mint`; a stale quote fails with `PriceMismatch` before any transfer. `expires_at` is at most 30 days ahead. Cancel and expiry always pay out to the recorded `seller`. `paused` blocks `list_item` and `buy`; cancel and expiry stay open so value can always leave.

### 4.4 Funded orders

| State | Entered by | Exits |
|---|---|---|
| `Funded` | `fund_order` (funder signs; tLD → vault) | `Accepted` (service, on behalf of a wallet-free supplier), `cancel_order` (funder), `expire_order` (anyone after `deadline`) |
| `Accepted` | `accept_order` (service) | `settle_order` (service, delivery attested by Java after the in-game delivery commit), `expire_order` |
| Closed | settle / cancel / expire | Vault closed; rent to funder |

Settlement pays the supplier share to the **game reserve** ATA (the P12.3c custody wallet) because the supplier has no wallet; Java credits the supplier's ledger LD in the same worker pass that applies `OrderSettled`. Expiry and cancel refund only to the funder ATA recorded at funding. Deadline ≤ 14 days.

### 4.5 Finality, pause, expiry

- Java applies gameplay effects only at `finalized`. `confirmed` is shown as "settling" in UI.
- `paused` blocks: export, release, return, list, buy, fund, accept, settle. It never blocks cancel, expire or character retire.
- Expiry of listings and orders is permissionless; the worker runs it, and any other keeper may.

## 5. Legacy assets: two Core addresses for one sword

The RC2 record ([report §Solana](../../RC2_SOLANA_QA_REPORT.md)) shows the Knight Sword withdrawn in S4-03, deposited, then withdrawn again in S8-01. P9 created a new keypair asset per withdrawal, and each P9 deposit sent the asset to a memo-program PDA that **no key or program can move**. So the first asset is permanently parked in its custody address and the second is a separate asset.

Representation:

- Both addresses stay in `weapon_withdrawals` and are listed in the migration ledger under the same `item_id`, with disposition `historical` (in legacy custody, not playable) or `import canonical` (the one address that currently represents the item, if it is at a wallet).
- An asset in legacy custody is never imported as playable and never counted as a second copy: play access is decided by the Java item row, not by asset count.
- If the item is in game and all its legacy assets are in legacy custody, its next export issues the canonical PDA asset; the `ItemRecord.legacy` flag and the `ItemExported` event list the historical address count so an outsider can see the lineage. That is an explicit, recorded re-issue, not a silent replacement.
- If a legacy asset is at a wallet, it is imported canonical: `register_legacy(item_key, asset)` records it in `ItemRecord` with `legacy=true` (service-signed, refuses if a record exists). Its return then goes to the new custody PDA, and its re-export reuses it.

## 6. Character matrix

Playable rights are **account-bound** (default). Character NFTs are opt-in records, never a roster slot.

| Class / kind | Eligible for a record | Re-enterable into play | Commemorative | Who can transfer | Death / retirement |
|---|---|---|---|---|---|
| Playable classes `canto1:knight`, `rogue`, `barber_surgeon`, `dustreader`, `priestess` (living) | Yes, opt-in, after first completed expedition | — (the character never leaves the roster) | No | **Nobody**: asset is frozen by the program (Core Permanent Freeze Delegate held by the custody PDA) | On death Java calls `retire_character`; record becomes `Retired` |
| Same classes, dead or retired | Record kept | **Never**: no instruction or receipt restores a roster slot (GDD: death is permanent) | Yes, memorial snapshot (name, class, history, cause of death) | Holder, after retirement thaws the asset (OQ-08 default "transferable, zero use") | Final; retire is idempotent |
| Prologue kits (Awakened, Julian, Alice) | No | — | — | — | — |
| Account / roster | Never on chain | — | — | — | — |

The asset metadata carries `status: "memorial"` or `"active-record"` and `"grants_gameplay": false`. Java never reads character assets to decide the roster. A transferred memorial gives the recipient a collectible only. Export, equip and expedition do not apply to character records. OQ-08 and OQ-09 stay open for any change to this default.

## 7. IDL, events and versioning

- IDL published as `contracts/chain-assets/v1/luna_assets.json` with a `version` field; the program's `Config.version` and every event's `version` start at 1.
- Events are Anchor `emit!` (logged as `Program data:`). Java decodes them from `getTransaction` at `finalized` and keys each by `(signature, event_index)`.
- Breaking changes add a new instruction or event name; old names stay decodable until no pending op references them. The IDL hash is recorded in the gate evidence.
- Error codes are stable numbers (6000+) and are listed with the IDL.

## 8. Migration ledger and deploy / rollback

**Migration ledger (MIG-01 dry run produces it):** one row per legacy `item_id` with all its Core addresses, owner observed on chain, legacy custody address, open listing, LD obligation and disposition (`import canonical`, `holder action required`, `close/settle in legacy`, `quarantine`, plus `historical` for parked addresses).

**Deploy order:**

1. Deploy program with a fresh upgrade key; `initialize` `Config` with `paused = true`.
2. Create the equipment and character collections (service is update authority).
3. Run the MIG-01 dry run; abort on any unmatched holder or extra playable copy.
4. Freeze legacy writes (`luna.chain.legacy-writes=false`: withdraw/list/buy/deposit on `/bridge/v1` return `bridge_migrating`), keep legacy reads.
5. Close legacy listings in legacy; register canonical imports.
6. Unpause; route `/bridge/v1` aliases to the new flow.

**Rollback:** set `paused = true` and `luna.chain.assets-program=false` (exact steps and per-operation recovery: [runbook § Legacy migration](../../OPERATIONS_RUNBOOK.md#legacy-migration-p14-mig-01)). Reads stay available from both old and new tables. Committed on-chain changes are not rolled back by restoring a database; each committed operation keeps its recovery action from §2 (cancel/expire for escrow, release or quarantine for custody). The program can be upgraded but never closed while any asset is in custody.

## 9. P13 expansion disposition (separate from this design)

P13 closed with expansion **HOLD**: no 14-day devnet window ran, and no wider activation was approved. This design does not change that. On 2026-12-03 the owner authorized installing the Solana toolchain and running devnet transactions for P14 qualification (private test wallets and a test mint only). That authorizes the restricted P14 candidate, not the P13 widening; GATE-01 records the activation decision separately.
