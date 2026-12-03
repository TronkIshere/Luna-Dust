# Luna Dust

![Luna Dust banner showing Aeloria across the sea beneath a fractured moon](docs/media/luna-dust-banner.png)

**Luna Dust** is an online dark fantasy RPG with top-down pixel art and turn-based tactical combat. Lead a company of adventurers into ruins left by a lunar catastrophe. Read enemy intent, manage stress and supplies, and decide when to push deeper or extract. Death is permanent. Fallen equipment can be recovered in the same expedition or lost forever.

The story unfolds through **Cantos**, authored chapters that introduce new regions, characters and expeditions. Every mainline Canto is free through a standard game account. **Canto I has a verified private release candidate.** The public release is on hold. [Release evidence](docs/planning/phases/evidence/P7_PRIVATE_RC.md) · [Development status](docs/planning/PHASE_STATUS.md)

## See a sword change hands

A player who finds a sword can give that exact sword to a friend, and the friend can bring it back into their own game. Here is one run of that, a **gift made through the item page** in two separate browsers on the restricted devnet pilot (2026-12-03):

1. **Player A exports the sword to their wallet.** The game locks the item and the server pays the fee. → [export transaction](https://explorer.solana.com/tx/3H8tAx3gV2RWk7NhtcGvDgzNAw5w1xFb2qURYj1r1nYcKDoUKqYUmXyTtYdmVEdVbEVpWP5GFatKvUQGPct4w5rQ?cluster=devnet) · [the sword's asset](https://explorer.solana.com/address/9uaLKXudczu6JPYwoJivUg4PEMizUQHpKMiNosg87sZV?cluster=devnet)
2. **A gifts it to player B's wallet.** Wallet A signs one transaction; no listing and no project fee. → [gift transaction](https://explorer.solana.com/tx/4xCFekyejRGZqXMRHu7bqt6zd5MbWjkXvHdS2qSQ61QyKp1Y1DGPuGaQp5DCZjfcsW5WyK2QnygubH1ffz43yCZz?cluster=devnet)
3. **B returns it into the game.** Wallet B signs once, and the same sword appears in **B's** inventory, gone from A's. → [return transaction](https://explorer.solana.com/tx/4ohbq6xadJmRxwxi9ueRaePc9jnTTM6RUyfSfRMZGroo8HQWqiEK8csBs8KduNeVZwuh6qk7PHq2TF8rpEUw8HCs?cluster=devnet)

![B's item page after the return: the sword is in B's in-game list, and its history shows the export by wallet A and the return by wallet B](docs/planning/phases/evidence/p14-gate/ac3/B-4-returned.png)

What each kind of proof shows:
- **Explorer** proves the chain part: the asset was created, changed owner and went into program custody.
- **The screenshot and the game API** show the game part. Which inventory holds the sword, whether it can be equipped and what it does on an expedition are decided by the game server, not the chain.

**Sales are verified at the program level only.** An escrowed sale, with the seller offline and the buyer signing once, was verified against the program on devnet, but the item page has no buy or list buttons yet. [All evidence for this run](docs/planning/phases/evidence/P14_GATE.md#ac3-two-wallets-in-two-independent-browsers)

## Play or verify

| You want to | Go to | Needs |
|---|---|---|
| Play Canto I without a wallet | [Demo v0.2.0-demo.1](https://github.com/TronkIshere/Luna-Dust/releases/tag/v0.2.0-demo.1): choose **New Game** to play offline | Windows x64 or Linux x86-64. Nothing to install: the Java runtime is bundled. Solana is not used |
| Check the devnet run above | The Explorer links above, and the [gate evidence](docs/planning/phases/evidence/P14_GATE.md) with a link for every transaction, screenshots and raw logs | A browser. The devnet pilot is not public (see [Scope and limits](#scope-and-limits)) |
| Read the on-chain program | [`luna_assets` on Explorer](https://explorer.solana.com/address/GkYNXmZ2NcS1t4bTtXoHbXsYWFRBjxWQF7KiWRWTqA56?cluster=devnet), its [IDL and interface](contracts/chain-assets/v1/README.md) and [source](server/chain-programs/) | — |
| Run the server and the item page yourself | [Development environment](docs/DEVELOPMENT_ENVIRONMENT.md) and the [devnet pilot runbook](docs/OPERATIONS_RUNBOOK.md#devnet-pilot-p14) | Docker, JDK 25 and your own devnet keys, program deployment and test mint |

The devnet run above used the program binary `ed752747…d566b3` and server commit `cf3fdb2e` ([baseline](docs/planning/phases/evidence/P14_GATE.md#baseline-one-build)).

## Gameplay

- **Prepare at Sanctuary.** Recruit adventurers, assemble a party, and choose a contract, equipment and supplies.
- **Explore changing dungeons.** Follow story landmarks through seeded rooms with branching routes, discoveries and extraction points.
- **Fight in ranks.** Read enemy intent, use class skills, and choose when to guard, reposition or commit to an attack. Light, stress and attrition carry weight between fights.
- **Extract and rebuild.** Secure what you found, recover what you can, and bring home a company with a history. The Chronicle records the expeditions and losses that shaped it.

## Screenshots

### Fallen Shrine

![Top-down exploration at the Fallen Shrine in Canto I](docs/media/fallen-shrine.png)

### Sanctuary Guild Hall

![The Sanctuary Guild Hall with NPCs, an oak floor and the lit Luna Dust hearth](docs/planning/phases/evidence/P65_GUILD_HALL_OAK.png)

### Tidewarden

![A turn-based boss encounter with Tidewarden, showing the party formation and combat HUD](docs/media/tidewarden.png)

## Logo

![Transparent Luna Dust wordmark with a fractured moon forming the letter D](game/assets/art/ui/title/wordmark.png)

## Long-Term Play and Community

Luna Dust aims to extend its lifespan by giving players reasons to return for tactical combat, the next chapter, and the people they play with. The game is designed to welcome players who have no interest in play-to-earn (P2E). An expedition should be worth repeating for its choices, discoveries and consequences. The Chronicle preserves the stories players build around their companies, including runs that end in loss.

Free mainline Cantos keep friends on the same story. Between chapters, the long-term plan is to use the World Director for rotating expedition conditions and shared objectives. Guild challenges, newcomer runs and creator showcases can give players practical ways to participate. The team is exploring how collective choices could leave visible consequences in later story beats. The closed beta will measure voluntary repeat play, return after a loss, and day-7 and day-30 retention to learn what brings players back. [Business model and player retention](docs/planning/phases/evidence/P7_99_BUSINESS_MODEL.md) · [Live operations plan](docs/LIVE_OPERATIONS.md)

## Solana Integration

Luna Dust uses Solana as the **ownership and settlement layer for things that leave the game**. If you want to hand an item you earned to a friend, you export it to your wallet, gift it, and your friend brings that same item back into their game. A sword taken out of the game is a Solana asset in the player's own wallet. Explorer shows who holds it and every transfer and custody move, with no need to trust the studio for those. Which inventory the item is in, whether it can be equipped and what it does in play are game-server decisions, shown by the game itself. Combat, exploration, progression and the LD economy stay on the Java game server. That keeps play fast, deterministic and fully playable without a wallet: the game reads the chain to verify it, and never waits on it to play.

Everything runs on **Solana devnet** with test assets that have no value. The server refuses mainnet at startup. Every chain feature is off by default (`luna.chain.enabled=false`), and devnet needs an explicit approval flag (`luna.chain.solana.devnet-approved=true`).

### What runs on Solana today

**Two kinds of state.** *Ran through the item page in the restricted devnet pilot* means the flow was used end to end through the real page, and the evidence is there to inspect. *Verified at program level, no player flow yet* means the instruction was exercised on devnet against the deployed program, but the game has no button for it. Wider activation (invited or public players, a hosted server with Solana) is **on hold** ([D-64](docs/OPEN_QUESTIONS_AND_DECISIONS.md)), so nobody outside the team can try the pilot yet.

| Capability | On chain | In the game | State |
|---|---|---|---|
| Export a weapon to a wallet | `export_item` creates one canonical [Metaplex Core](https://developers.metaplex.com/core) asset per game item. Later exports release that same asset (`release_item`) | The item is locked in the game while it is outside, and the server pays the fee | Ran through the item page in the restricted devnet pilot |
| Bring it back into the game | `return_item`: the holder signs once and the asset moves into program custody | A finalized receipt restores the item to the returning account | Ran through the item page in the restricted devnet pilot |
| Gift wallet to wallet | A plain Core transfer, with no program call and no project fee | The server follows the new holder; the recipient can return the item to their own account | Ran through the item page in the restricted devnet pilot |
| Fixed-price sale | On-chain escrow: `list_item` once by the seller, `buy` with one buyer signature. Payment, royalty, treasury fee and burn settle atomically | The item page shows the fee preview only | Verified at program level, no player flow yet |
| Funded crafting orders | `fund_order` puts test LD in an order vault. The server attests delivery for a supplier with no wallet (`accept_order`, `settle_order`); cancel or expiry refunds the funder | Orders run in the game ledger (no wallet needed); the on-chain variant is not offered | Verified at program level, no player flow yet |
| Character records | `enrol_character` issues a frozen record of a living character in the player's wallet. `retire_character` turns it into a transferable memorial after death | Records carry no gameplay. The roster and permadeath stay in the game | Verified at program level, no player flow yet |
| Wallet link | The player signs a one-time challenge message; no transaction is sent | One wallet per account | Ran through the link page in the restricted devnet pilot |
| LD and test tokens | Token-2022 test mint: an expedition reward mirror (tLD), test LD deposits and withdrawals, a tLD → devnet SOL conversion | The game's double-entry LD ledger is authoritative | Implemented; test LD deposits ran on devnet with Phantom ([LD pilot](docs/planning/phases/evidence/P12_3C_MARKET_LD_PILOT.md)) |
| Signed public data | — | Ed25519 attestations on orders, ownership records and settlements, for outside tools | Implemented and tested against a local server |

### Devnet deployment

| Item | Value |
|---|---|
| Program `luna_assets` (Anchor) | [`GkYNXmZ2NcS1t4bTtXoHbXsYWFRBjxWQF7KiWRWTqA56`](https://explorer.solana.com/address/GkYNXmZ2NcS1t4bTtXoHbXsYWFRBjxWQF7KiWRWTqA56?cluster=devnet). Source: [`server/chain-programs/`](server/chain-programs/) · IDL and interface: [`contracts/chain-assets/v1/`](contracts/chain-assets/v1/README.md) |
| Binary and IDL | The on-chain binary matches `luna_assets.so` (SHA-256 `ed752747…d566b3`); the IDL file SHA-256 is `644a2a23…c5ca2f` ([gate evidence](docs/planning/phases/evidence/P14_GATE.md#baseline-one-build)) |
| Config | `ChS45zA1ve4pitTRn7wkXASr8oevxnjGXcDEVqZ1JBtp` |
| Collections | Equipment `8j2QWH7RS5f6WwpaTHXsaKEZdnvnmR7cTuQK9TVkbsBp` · characters `48RykZAqNbBpR7Jpmxudp1tu2WiTincZFS8xMMFFuzcQ` |
| Test mint (Token-2022, 6 decimals) | `F17MYzzeHW1wZ8obidydUbR7PS6SVcK1kVdin85YN1J2` |
| Roles | Upgrade authority `3SZuhTGo…` and admin `8sbKHAh2…` are offline keys, never on the server. The service signer `mzvn2N6w…` is the only key the server holds. Royalty `GxyVTMJM…`, treasury (admin), and reserve (service) are separate wallets |

No keypair is stored in the repository.

### The `luna_assets` program

Design and reasoning: [ADR-13](docs/planning/ARCHITECTURE_DECISIONS_TO_RESOLVE.md#adr-13--p14-asset-program) and the [program design](docs/planning/phases/P14_PROGRAM_DESIGN.md), which compare it with the earlier bridge and justify each account and instruction.

**Addresses.** Every game item has exactly one asset address forever:
- `item_key = sha256("luna:item:" + instance_id)`.
- The asset PDA is `["asset", item_key]`, with an `ItemRecord` at `["item", item_key]` holding `asset`, `state` (`AtWallet`, `InCustody`, `Listed`, `Retired`), the export count and the last operation.
- A single program PDA, `["custody"]`, owns every returned or listed asset and is the update authority of both collections.

No game account ID is written on chain. A return names its destination with a commitment, `sha256("luna:dest:" + account + ":" + op_id)`, and order suppliers appear only as a salted hash.

| Area | Instructions | Who signs |
|---|---|---|
| Custody | `export_item`, `release_item`, `return_item`, `register_legacy`, `recover_stray`, `retire_item` | Service for exports, releases, legacy registration and stray recovery; holder for returns; admin for retirement |
| Market | `list_item`, `buy`, `cancel_listing`, `expire_listing` | Seller lists and cancels, buyer buys, anyone can expire |
| Orders | `fund_order`, `accept_order`, `settle_order`, `cancel_order`, `expire_order` | Funder funds and cancels, the service attests and settles, anyone can expire |
| Characters | `enrol_character`, `snapshot_character`, `retire_character` | Service |
| Admin | `set_config`, `set_paused` | Admin |

- **Sale.** The price is 100 to 1,000,000,000 minor units in the one allowed mint. Listings last at most 30 days. The split is 95 % seller, 3 % royalty, 1 % treasury and 1 % burned. Buy, cancel and expiry all close the same listing account, so exactly one can succeed. The buyer's quote (price and mint) is checked on chain.
- **Orders.** The split is 95 % to the game reserve for the supplier, 2.5 % treasury and 2.5 % burned. The deadline is at most 14 days. A refund can only go to the funder's recorded token account.
- **Character records.** A record is offered only for a living character of a playable class, after its first completed expedition, and only if the player opts in. Prologue kits are never enrolled. A snapshot updates the record's metadata on an approved request. Metadata always says `status: active-record` or `memorial` and `grants_gameplay: false`. Owning or buying a record never adds a character to anyone's roster.
- **Guards.** Fees are capped at 20 % in `set_config`, and the program can be paused. Every event carries a version and the 16-byte operation ID, so the game can match it to its own operation.
- **Tests.** Localnet Anchor tests cover custody, market and characters ([`server/chain-programs/tests/`](server/chain-programs/tests/)).

### How the game server uses the chain

[`AssetCustody`](server/service/src/main/java/lunadust/server/chain/AssetCustody.java) connects the game to the program.

1. **Operation first.**
   - The server writes an export or return operation, and for an export takes the item lock, before anything touches the chain.
   - Chain writes go through a transactional outbox ([`ChainOutbox`](server/service/src/main/java/lunadust/server/chain/ChainOutbox.java)). It stores the signed transaction and its expiry before sending, so a retry or a restart resends the same signature and never mints or pays twice.
   - Requests carry an `Idempotency-Key`.
2. **The wallet signs only what the server built.**
   - For a return or a gift, the server builds the unsigned transaction with the player's wallet as the only signer and fee payer.
   - The page asks the wallet to sign it, then sends it to devnet itself.
3. **Finalized receipts only.**
   - An indexer reads the program's signatures from a durable cursor and decodes events with the IDL.
   - It records each event once, keyed by (signature, event index), and only when `getTransaction` and `getSignatureStatuses` both say `finalized`.
   - A receipt changes the game only if the operation, item key, canonical asset and owner or destination commitment all match. Anything else is quarantined, never applied.
4. **The holder follows the chain.** Gifts and sales have no game event. A separate job reads the Core owner of exported assets every 30 seconds, so the recipient sees the item and can return it to their own account.
5. **Recovery.**
   - If an export's transaction failed or expired, the player can retry it with the same key, or cancel it.
   - Cancel first checks on chain that nothing happened (no asset for a first export, or still in program custody for a release), then gives the item back to the game.
   - An operator has the same path for any account.
6. **Player-visible states.**
   - `submitted`, `incomplete`, `finalized_not_applied`, `applied`, `quarantine` and `cancelled`.
   - RPC trouble is reported separately (`up`, `degraded`, `out_of_service`), so a slow network is never shown as a failed action.

API: `POST /custody/v1/exports`, `POST /custody/v1/returns`, `POST /custody/v1/gifts`, `GET /custody/v1/items`, `GET /custody/v1/operations/{id}`, `POST /custody/v1/operations/{id}/cancel`.

### Player experience

`/custody/v1/items.html` is a single item page for the whole flow.
- **Wallets.** The page finds any [Wallet Standard](https://github.com/wallet-standard/wallet-standard) Solana wallet and links it by a signed message.
- **Items.** It lists in-game items with **export**, and on-chain items with **return**, **gift**, the sale fee preview and a receipt history with Explorer links for each wallet that held the item.
- **Gifts.** A gift asks for confirmation that names the recipient, whether that wallet belongs to a Luna Dust account, and the fee.
- **Currencies.** Gold, LD, *test LD (devnet)* and *test SOL (devnet)* always carry distinct labels.
- **Errors.** Each one maps to a player message and a retry action (missing wallet, wrong account, no devnet support, cancelled signing, RPC down) ([UX spec](docs/planning/phases/P14_UX_FLOW.md)).
- **Interruptions.** A reload or a closed tab resumes the same operation. A retry never asks for a second signature while the first could still land.

**Signatures per action.**

| Action | Player signatures |
|---|---|
| Export | 0 (the server pays) |
| Return | 1 |
| Gift | 1 |
| Buy | 1 (the seller can be offline) |
| Wallet-free supplier delivering an order | 0 |

### Measured on devnet

Single-item attempts on the public devnet RPC, 10 accounts per run ([measurements](docs/planning/phases/evidence/P14_PERF.md)).

| Route | Size | Compute | Network fee | Rent | Inventory after finality (median / p95) |
|---|---|---|---|---|---|
| First export | 619 B | ~32k CU | 5,000 lamports (server) | 2,905,950 lamports once per item | 0.56 s / 1.01 s |
| Re-export of the same item | 425 B | 18,045 CU | 5,000 lamports (server) | **0**: same address | 0.51 s / 1.22 s |
| Return | 424 B | 17,573 CU | 5,000 lamports (player) | 0 | 0.34 s / 1.17 s |
| Wallet gift | 274 B | 5,848 CU | 5,000 lamports (player) | 0 | — |

- **Budgets.** "Pending" is shown within 2 s, and the inventory updates within 5 s of finality ([D-63](docs/OPEN_QUESTIONS_AND_DECISIONS.md)). In the final pilot configuration, **0 of 37** exports, re-exports and returns went over either budget.
- **Gifts take longer to show.** A gift has no game event, so the recipient sees it after the next holder refresh (every 30 s). In the two-browser run, **B saw the gifted sword 48.6 s after the gift**.
- **Chain time is separate.** Time from sending to `finalized` was 1–4 s in the measured runs (median about 1.1–2.5 s by route). It is not part of the budgets above.
- **Batching and sponsorship.** None. They are not needed for these single-item routes ([decision D-63](docs/OPEN_QUESTIONS_AND_DECISIONS.md)).

### Verified end to end on devnet

One build was qualified on devnet ([gate evidence](docs/planning/phases/evidence/P14_GATE.md), with an Explorer link for every transaction):
- canonical export, gift, return and repeat release of a sword;
- a seller-offline sale;
- a character record issued and retired;
- a funded order settled to the game reserve;
- a worker restart with an export in flight;
- duplicate requests and duplicate signed transactions.

There was no duplicate asset, no duplicate credit, no lost item and no unresolved mismatch. The item page was also driven in two independent browsers (Chromium and Firefox), each with its own Wallet Standard wallet: link, export, gift A → B, and B returns the item into B's account.

### Weapons from the earlier bridge

An earlier bridge minted a new keypair asset for every withdrawal, and parked deposits at an address that could never move them again. [`LegacyMigration`](server/service/src/main/java/lunadust/server/chain/LegacyMigration.java) moves those weapons onto the program.
- **Dry run.** It produces a reproducible ledger with one row per legacy address: observed owner, open listing, LD obligation and disposition. Dispositions are `import canonical`, `holder action required`, `close/settle in legacy`, `quarantine` and `historical`.
- **Cutover.** It runs only while legacy writes are frozen (`bridge_migrating`) and no row blocks. A weapon still in a wallet is registered as its item's canonical asset (`register_legacy`), and no replacement is minted.
- **Afterwards.** A reconciliation compares the result with the cutover. Imported weapons then return through the normal flow ([migration evidence](docs/planning/phases/evidence/P14_MIGRATION.md)).

### LD, test tokens and outside tools

| Flow | How it works |
|---|---|
| Reward mirror | When an expedition settles, the game credits LD in its ledger. For an account with a linked wallet, the same amount of tLD is queued to that wallet in the same database transaction ([`Settlements`](server/service/src/main/java/lunadust/server/expeditions/Settlements.java)) |
| LD bridge | Test LD deposits use a server-built `TransferChecked` with a per-quote Memo and are credited only after finality. Withdrawals go out through the outbox, one pending per player. An admin reserve report compares the treasury with player balances, fees, pending withdrawals and escrow ([`MarketDustBridge`](server/service/src/main/java/lunadust/server/forge/MarketDustBridge.java)) |
| tLD → devnet SOL | The player signs a tLD burn. After finality the server pays 100,000 lamports per tLD, once per burn signature |
| Crafting orders | Funded from the LD ledger into a ledger escrow. A supplier with no wallet delivers; the supplier gets the price minus 2.5 % fee and 2.5 % burn, and expiry or cancel refunds the funder ([`CraftingOrders`](server/service/src/main/java/lunadust/server/forge/CraftingOrders.java)) |
| Ecosystem API | [Contract v1](contracts/ecosystem/v1/README.md). Public endpoints cover open orders, a settlement feed and asset ownership records, all with Ed25519 attestations whose envelope holds the exact signed payload. Keyed endpoints fund and cancel orders within a spending limit. [`guild-order-bot.mjs`](tools/integrations/guild-order-bot.mjs) is a standalone example that verifies every signature |

### Security and reliability

- **Wallet ownership.** A link challenge names the account, a nonce and an expiry. It works once, within 5 minutes, and the server verifies the Ed25519 signature. A wallet links to one account only ([`Wallets`](server/service/src/main/java/lunadust/server/wallet/Wallets.java)).
- **Exact verification.**
  - Legacy deposits, token deposits and burns are accepted only when the finalized transaction succeeded and matches the instructions the server built, signed by the linked wallet.
  - Asset receipts are accepted only when they match the operation exactly.
  - Every action reads the current on-chain owner first (`wallet_not_holder`).
- **No double effects.** Item records are deterministic and an outbox signature is reused on retry. Receipts apply once per (signature, event index), and each deposit quote and burn signature is accepted once. Program accounts close atomically, so a listing can be bought or cancelled, never both.
- **Reconciliation.** [`ChainReconciler`](server/service/src/main/java/lunadust/server/chain/ChainReconciler.java) compares asset owners and token balances with the server's records. A mismatch writes an audit alert, and new bridge actions are refused until a clean run.
- **Network safety.**
  - On every endpoint the server checks the cluster's genesis hash, and an endpoint of another cluster receives no write.
  - An unreachable primary RPC fails over to a verified fallback.
  - Health reports `healthy`, `degraded` or `mismatch`. With the chain degraded the game stays ready and wallet-free play continues.
  - Metrics and alert rules ship with the server ([`server/ops/`](server/ops/)).
  - The devnet pilot runs as one Compose stack ([`server/compose.devnet.yml`](server/compose.devnet.yml)). The [runbook](docs/OPERATIONS_RUNBOOK.md) covers deployment, a restart with transactions in flight, a degraded RPC, a refused wrong-cluster configuration and the legacy migration. The pilot measured a cold start to ready in 13 s and recovery after a restart in 14 s, with every in-flight transaction finalized once ([pilot evidence](docs/planning/phases/evidence/P14_OPS_PILOT.md)).
- **Keys.** The server holds only the service signer. It cannot change the program config, fees, mint or admin. No security audit has been performed.

### On-chain and off-chain responsibilities

| Solana devnet | Game server |
|---|---|
| Canonical item assets and who holds them | Combat, exploration, expeditions and permadeath |
| Program custody of returned and listed items | Inventory, equipment, wear and item locks |
| Wallet gifts and escrowed sales (payment, royalty, fee, burn) | Crafting, the Forge and the LD double-entry ledger |
| Funded-order vaults and settlement | Deciding a delivery and attesting it |
| Character records and memorials (no gameplay) | The roster, progression and loadouts |
| Test token balances, deposits, withdrawals, burns | Receipt matching, reconciliation, attestations and the audit log |

### Scope and limits

- Devnet only. Wider devnet activation, such as invited or public players or a hosted public server, is **on hold**. It needs a 14-day devnet measurement window ([plan](docs/planning/phases/P13_SOLANA_ECOSYSTEM_EXPANSION.md)) and a new owner decision ([D-64](docs/OPEN_QUESTIONS_AND_DECISIONS.md)). Mainnet, real-value trading and new tokens are behind separate approval gates.
- Sale, character-record and on-chain order transactions are verified against the program. The game server does not yet build them for players.
- **Wallet testing scope.** The item-page run used Wallet Standard test wallets in Chromium and Firefox; commercial extensions were not driven in it. Phantom was used separately, for test LD deposits in the earlier LD pilot ([evidence](docs/planning/phases/evidence/P12_3C_MARKET_LD_PILOT.md)), which is a different flow.
- The gift recipient sees the item after the next holder refresh, up to 30 s.

Luna Dust targets Solana devnet for its hackathon build. It does not claim production readiness, a mainnet deployment or a security audit.

## Financial Plan

The studio budgets each free Canto against unrestricted cash and committed funding, with **zero assumed crypto proceeds or NFT marketplace fees** in the base case. Production includes writing, engineering, art, audio, localization, and QA. Operating costs cover hosting, backups, support, moderation, software, and contingency. Each scope review protects an operating reserve. Optional cosmetics and supporter offers are candidates for testing. Real-value trading remains conditional on separate approval and G3/G4 validation.

### Four-Month Canto Budget

Illustrative USD scenarios with **$24,000 in opening cash**. The reserve equals two months of operating costs.

| Scenario | Canto production | Monthly operations | Monthly settled receipts | Closing cash by month (M1 / M2 / M3 / M4) | Required reserve |
| --- | ---: | ---: | ---: | --- | ---: |
| Zero crypto, no other receipts | $12,000 | $2,000 | $0 | $19,000 / $14,000 / $9,000 / $4,000 | $4,000 |
| Conditional future marketplace | $12,000 | $2,000 | $1,000 | $20,000 / $16,000 / $12,000 / $8,000 | $4,000 |
| Cost overrun, no receipts | $14,400 | $2,500 | $0 | $17,900 / $11,800 / $5,700 / −$400 | $5,000 |

The base case reaches its reserve exactly. The overrun case needs **$5,400** in additional unrestricted cash or equivalent savings to preserve its reserve.

### Twelve-Month Operating Example

This separate zero-revenue scenario requires **$52,000** in opening cash, including $24,000 for two Cantos, $24,000 for a year of operations, and a $4,000 year-end reserve.

| Quarter | Planned work in the example | Production | Operations | Closing cash |
| --- | --- | ---: | ---: | ---: |
| Q1 | Build the first chapter | $9,000 | $6,000 | $37,000 |
| Q2 | Finish the chapter, support players, and review scope | $3,000 | $6,000 | $28,000 |
| Q3 | Build the second chapter if funding and delivery checks pass | $9,000 | $6,000 | $13,000 |
| Q4 | Finish the second chapter, support players, and plan the next cycle | $3,000 | $6,000 | $4,000 |

At $24,000 in opening cash, this schedule has a $28,000 funding gap against the reserve. Both tables use illustrative figures. Actual costs, committed cash, payment timing, and settled receipts determine when a chapter can be funded. [Detailed financial model and approval criteria](docs/planning/phases/evidence/P7_371_FINANCIAL_PLAN.md)

## Docs

| Document | What it covers |
|----------|----------------|
| [GAME_VISION.md](docs/GAME_VISION.md) | Identity, pillars, player experience, principles |
| [GAME_DESIGN_DOCUMENT.md](docs/GAME_DESIGN_DOCUMENT.md) | Core gameplay systems: loop, exploration, combat, characters, stress, death, extraction, presentation |
| [WORLD_AND_CANTOS.md](docs/WORLD_AND_CANTOS.md) | World premise, canon rules, narrative frameworks, the Canto template, Canto I framework, what the team authors |
| [ECONOMY_AND_ITEMS.md](docs/ECONOMY_AND_ITEMS.md) | Luna Dust, currencies, equipment, item loss and burning, the future marketplace and NFT layer |
| [TECHNICAL_ARCHITECTURE.md](docs/TECHNICAL_ARCHITECTURE.md) | Godot client, Rules Engine, backend, persistence, Canto content architecture, future blockchain integration |
| [LIVE_OPERATIONS.md](docs/LIVE_OPERATIONS.md) | The World Director, world state, live events, monitoring |
| [Development Environment](docs/DEVELOPMENT_ENVIRONMENT.md) | Local setup, testing and exports |
| [Repository Layout](docs/REPOSITORY_LAYOUT.md) | Where code, content and assets belong, and the naming rules CI enforces |
| [Art Bible](docs/ART_BIBLE.md) | Pixel art direction, lighting, materials and asset standards |
| [Financial and Economy Plan](docs/planning/phases/evidence/P7_371_FINANCIAL_PLAN.md) | Cash runway, funding assumptions, player incentives and decision gates |
| [ROADMAP.md](docs/ROADMAP.md) | Development milestones vs. Canto releases, gates, priorities |
| [OPEN_QUESTIONS_AND_DECISIONS.md](docs/OPEN_QUESTIONS_AND_DECISIONS.md) | Confirmed directions, decisions awaiting approval, open questions, deferred and rejected ideas, risks |

### Planning

| Document | What it covers |
|----------|----------------|
| [PHASE_BREAKDOWN.md](docs/planning/PHASE_BREAKDOWN.md) | Development phases P0–P9, dependencies, integration points, estimates |
| [PHASE_STATUS.md](docs/planning/PHASE_STATUS.md) | Phase status tracker |
| [RESEARCH_AND_REFERENCE_PLAN.md](docs/planning/RESEARCH_AND_REFERENCE_PLAN.md) | Research areas, reference repositories (verification pending), experiments E-01…E-16 |
| [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](docs/planning/ARCHITECTURE_DECISIONS_TO_RESOLVE.md) | Open architecture decisions ADR-01…13 (rules boundary, client language, contracts, persistence, Solana simulation, the asset program) |
| [phases/](docs/planning/phases/) | Detailed Phase Plans P0–P9 (scope, workstreams, dependencies, parallel groups, integration checkpoints, tests, risks, closure) |
| [execution/PHASE_ISSUE_INDEX.md](docs/planning/execution/PHASE_ISSUE_INDEX.md) | Every GitHub issue by phase, with dependencies and readiness |
| [execution/ISSUE_DEPENDENCY_GRAPH.md](docs/planning/execution/ISSUE_DEPENDENCY_GRAPH.md) | Phase and cross-phase dependency graphs |
| [execution/PARALLEL_EXECUTION_PLAN.md](docs/planning/execution/PARALLEL_EXECUTION_PLAN.md) | Parallel work groups and the critical path |
| [execution/INTEGRATION_CHECKPOINTS.md](docs/planning/execution/INTEGRATION_CHECKPOINTS.md) | All integration issues and their combined acceptance |
| [execution/GITHUB_WORKFLOW.md](docs/planning/execution/GITHUB_WORKFLOW.md) | Labels, milestones, branches, PRs, integration and merge rules |
| [issue-context/INDEX.md](docs/planning/issue-context/INDEX.md) | One execution-context and handoff document per GitHub issue (#1–#144) |
| [execution/PROJECT_CONTEXT.md](docs/planning/execution/PROJECT_CONTEXT.md) | Stable cross-project facts and hard constraints for every work session |
| [execution/CLAUDE_SESSION_STARTUP.md](docs/planning/execution/CLAUDE_SESSION_STARTUP.md) | Paste-ready session start, continuation and recovery procedure |
| [execution/ISSUE_CONTEXT_WORKFLOW.md](docs/planning/execution/ISSUE_CONTEXT_WORKFLOW.md) | When and how context documents are created, updated and invalidated |
| [execution/SESSION_HANDOFF_TEMPLATE.md](docs/planning/execution/SESSION_HANDOFF_TEMPLATE.md) | Handoff formats: single issue, multiple prerequisites, integration, recovery |
| [execution/EXECUTION_READINESS_AUDIT.md](docs/planning/execution/EXECUTION_READINESS_AUDIT.md) | Execution-readiness audit and verdict (2026-11-20); issue audit matrix in [ISSUE_AUDIT_REPORT.md](docs/planning/execution/ISSUE_AUDIT_REPORT.md) |

Validate the context system with `python scripts/planning/issue_context.py check` (needs `gh`), or `check --offline` (files only).

`docs/archive/v1/` is **archived, historical material and not the current source of truth.** It holds the earlier, much longer draft documents: full skill tables, formulas, database schema, tokenomics, and draft lore. They are **non-authoritative**: nothing in them is canon or an approved requirement. Use them only as optional reference when a topic is picked up. The owner decided on 2026-11-21 to keep the archive in the repository, so do not delete it.

### How to read the labels

**Status** (what has been decided):

| Label | Meaning |
|-------|---------|
| **CONFIRMED** | A project direction set by the project owner. Change only via the decision log. |
| **PROPOSED** | A recommendation awaiting team approval |
| **OPEN** | Unresolved. Tracked as `OQ-xx`. |
| **DEFERRED** | Intentionally postponed |
| **REJECTED** | Considered and rejected, with a reason |

**Planning level** (how much design it gets now):

| Level | Meaning |
|-------|---------|
| **[A] Design now** | Defined enough for the team to start building |
| **[B] Framework only** | Purpose, place, and relationships are defined. Details come later, mostly from the team. |
| **[C] Deferred / research later** | Recorded so it isn't forgotten. It must not consume development time now. |

A documented future possibility is **not** an approved requirement. **All numbers are provisional** unless marked CONFIRMED.

### Glossary

| Term | Meaning |
|------|---------|
| **Luna Dust (LD)** | The primary currency, and the lunar residue in the lore. A server-side currency until a blockchain integration is justified. |
| **Canto** | A narrative release that adds a defined portion of story, locations, and content |
| **World Director** | The team's ability to schedule and steer live world events and conditions (LIVE_OPERATIONS) |
| **World state** | Server-held variables describing the live world (regional threat, faction pressure, active modifiers) |
| **Modifier** | A data-defined change to gameplay conditions (e.g., "darker dungeons") built from a fixed vocabulary the Rules Engine supports |
| **Company / Captain** | The player's roster and account. The player is the Captain. |
| **Sanctuary** | The hub settlement between expeditions (working name). The team names it. |
| **Expedition** | One run into a dungeon, from Embark to Settlement |
| **Contract** | An expedition offer chosen at the Sanctuary: region, objective, reward preview |
| **Week** | Hub time step. One Week passes per completed expedition, not in real time. |
| **Embark** | Commit a party, gear, and supplies. They become locked. |
| **Extraction** | Leaving through an extraction point. It secures loot. |
| **Desperate Retreat** | Leaving anywhere outside combat. Survivors live, but found loot is forfeited. |
| **Settlement (of an expedition)** | The server step that finalises outcomes **effectively once**: retries and crash recovery never duplicate effects |
| **Stress / Break** | 0–100 psychological pressure. At 100 a character Breaks into an Affliction (or, rarely, a Clarity). |
| **Temperament** | A character's hidden stress-response type (Fight, Flight, Freeze, Fawn) |
| **Last Breath** | The state at 0 HP. Further harm can kill. |
| **Fallen** | Gear of a dead character. It can be recovered during the expedition, or it is burned. |
| **Burn** | Permanent destruction. An on-chain burn for items minted as NFTs. **A transfer to a treasury is never a burn.** |
| **Authoritative rules layer** (also "Rules Engine") | The deterministic rules that decide or validate gameplay outcomes. The Java backend is the final authority for persistent outcomes (C-13). Where the rules execute is open (ADR-01). |
| **Chronicle** | The automatically recorded history of a character or item |
