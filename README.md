# Luna Dust

![Luna Dust banner showing Aeloria across the sea beneath a fractured moon](docs/media/luna-dust-banner.png)

**Luna Dust** is an online dark fantasy RPG with top-down pixel art and turn-based tactical combat. Lead a company of adventurers into ruins left by a lunar catastrophe. Read enemy intent, manage stress and supplies, and decide when to push deeper or extract. Death is permanent. Fallen equipment can be recovered in the same expedition or lost forever.

The story unfolds through **Cantos**, authored chapters that introduce new regions, characters and expeditions. Every mainline Canto is free through a standard game account. **Canto I has a verified private release candidate.** The public release is on hold. [Release evidence](docs/planning/phases/evidence/P7_PRIVATE_RC.md) · [Development status](docs/planning/PHASE_STATUS.md)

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

Luna Dust uses Solana for three things:
- weapon ownership that players can carry outside the game;
- a devnet marketplace for those weapons;
- moving Luna Dust (LD) between the game and player wallets.

The Java game server stays authoritative for combat, inventory, crafting and the LD ledger. Every chain feature is off by default (`luna.chain.enabled=false`) and runs only on **Solana devnet**. The server code has no mainnet path.

**Status:**
- **Devnet:** the weapon bridge, the marketplace, tLD conversion and the LD deposit and withdrawal bridge are implemented and covered by automated tests, and each has run on devnet. Receipts are in [P9_WEAPON_MARKET.md](docs/planning/phases/evidence/P9_WEAPON_MARKET.md) and [P12_3C_MARKET_LD_PILOT.md](docs/planning/phases/evidence/P12_3C_MARKET_LD_PILOT.md).
- **Phase 13:** implemented and tested against a local server. It created no new devnet transactions.

### Network and asset architecture

| Item | Implementation |
|---|---|
| Network | A local validator, or Solana devnet behind an explicit approval flag. The adapter rejects any other cluster. A mock adapter backs the automated tests. [`SolanaChainAdapter`](server/service/src/main/java/lunadust/server/chain/solana/SolanaChainAdapter.java) |
| Weapon standard | [Metaplex Core](https://developers.metaplex.com/core) assets under program `CoREENxT6tW1HoK8ypY1SxRMZTcVPm7R94rH4PZNhX7d` |
| Token | An SPL Token-2022 test mint (`TokenzQd…`) with six decimals. It holds the devnet mirror of LD (tLD) and the test LD used by the market bridge. |
| On-chain programs | No custom program. The server builds transactions from existing programs: Metaplex Core, Token-2022, the Associated Token Account program and Memo. There is no Anchor code, custom PDA program or on-chain escrow. |
| Asset identity | Each withdrawal derives its own asset keypair from the withdrawal ID, so a retry produces the same address. The server stores the address against the in-game item ID, template, issuing wallet and expected owner in `weapon_withdrawals`. |
| Metadata | The Core asset's attributes carry the template stats (`id`, `slot`, `rarity`, `damage`, `crit`, `accuracy`, `speed`, `classes`), the in-game `instance` ID and a `history` entry such as `withdrawal 2 / <id>`. |
| Custody | While a weapon is outside the game, its in-game item stays in the database, locked with its wear. A deposited asset is held at an address with no private key, so it can never move again. |

### Weapon ownership lifecycle

`Mint → Withdraw → External Transfer → Deposit → Verify → Reconcile`

| Step | What happens | Component |
|---|---|---|
| Mint and withdraw | In town, the holder calls `POST /bridge/v1/weapons` with an eligible weapon. The server locks the item so it cannot be equipped, traded or taken on an expedition, then queues a `WEAPON_MINT` intent. The outbox worker mints the Core asset directly to the player's linked wallet. | Game server, then Solana |
| External transfer | The asset is an ordinary Core asset, so any wallet can send it to another. A sale on the devnet marketplace is the main path (see below). | Solana |
| Deposit | The current holder fetches `GET /bridge/v1/weapons/{id}/deposit` and signs a Core transfer to a deposit address. That address is derived from the asset and the holder's wallet under the Memo program. The holder then posts the signature back. | Wallet, then game server |
| Verify | The server reads the signature at `finalized` commitment. It checks that the transaction did not fail and that its instructions match the ones the server issued: program, data and accounts. It then checks that the asset's on-chain owner is the deposit address. | Game server, reading Solana RPC |
| Restore | The original item ID, with its template and wear, returns unlocked to the depositing account. That account can be a buyer rather than the first owner. `deposited_to` is set once, so a repeated deposit returns the stored result. A later withdrawal mints a new asset with the next `history` entry. | Game server |
| Reconcile | [`ChainReconciler`](server/service/src/main/java/lunadust/server/chain/ChainReconciler.java) runs every 10 minutes and on `POST /admin/chain/reconcile`. It compares on-chain asset owners and token balances with the server's records and stores every run. | Game server, reading Solana RPC |

Source: [`WeaponBridge`](server/service/src/main/java/lunadust/server/trade/WeaponBridge.java), [`BridgeController`](server/service/src/main/java/lunadust/server/trade/BridgeController.java), [`ItemLocks`](server/service/src/main/java/lunadust/server/trade/ItemLocks.java). Tests: [`WeaponBridgeTest`](server/service/src/test/java/lunadust/server/trade/WeaponBridgeTest.java) and [`WeaponMarketDevnetTest`](server/service/src/test/java/lunadust/server/chain/solana/WeaponMarketDevnetTest.java), which is an opt-in devnet test.

### Marketplace and devnet economy

| Flow | Mechanism | Settlement and verification |
|---|---|---|
| Weapon listing | The asset's current on-chain holder lists it with `POST /bridge/v1/weapons/{id}/list`. The server checks ownership through RPC before it accepts the listing. Listings are served from `GET /bridge/v1/market`. | Off chain: a catalog row in the server. Cancelling removes it from the catalog. |
| Weapon purchase | `GET /bridge/v1/market/{listing}/buy` returns one transaction for both wallets to sign. It contains Token-2022 `TransferChecked` payments, a burn, the Core transfer and a Memo with the listing ID. The buyer then posts the finalized signature. | On chain, atomically: the seller receives 95 %, the first withdrawing wallet a 3 % royalty and the treasury 1 %, and 1 % is burned ([`WeaponChain.Sale`](server/service/src/main/java/lunadust/server/chain/WeaponChain.java)). The server records the buyer only after the instructions verify as finalized. |
| Reward mirror | When an expedition settles, the server credits LD in the game ledger. For an account with a linked wallet, it also queues a `MINT` of the same amount of tLD to that wallet. The intent commits in the same transaction as the settlement ([`Settlements`](server/service/src/main/java/lunadust/server/expeditions/Settlements.java)). | The game ledger is authoritative. The chain is a mirror that reconciliation checks. |
| tLD to devnet SOL | The player signs a tLD burn with `GET`/`POST /bridge/v1/conversion`. The server checks that the burn is finalized and then queues a payout of 100,000 lamports per tLD. | Each burn signature is accepted once (`devnet_conversions`). Repeating the request reads the payout status, or requeues the payout after a definitive failure. |
| LD market bridge | A wallet holder deposits test LD to the treasury with a server-built `TransferChecked` that carries a per-quote Memo. The game credits the deposit only after it is finalized. Withdrawals go out through the outbox to the linked wallet, with one pending withdrawal per player. The admin reserve report compares the treasury with player balances, fees, pending withdrawals and crafting escrow ([`MarketDustBridge`](server/service/src/main/java/lunadust/server/forge/MarketDustBridge.java)). | Deposits, withdrawals and fees are recorded in the game ledger. Purchases inside the Sanctuary market stay off chain. |

All chain writes go through a transactional outbox ([`ChainOutbox`](server/service/src/main/java/lunadust/server/chain/ChainOutbox.java), [`ChainOutboxWorker`](server/service/src/main/java/lunadust/server/chain/ChainOutboxWorker.java)). The worker stores the signed transaction and its expiry before broadcasting. After an ambiguous RPC response it resends the same signature, so a retry never mints or pays twice. Tests: [`ChainOutboxTest`](server/service/src/test/java/lunadust/server/chain/ChainOutboxTest.java), [`MarketDustBridgeApiTest`](server/service/src/test/java/lunadust/server/forge/MarketDustBridgeApiTest.java), [`MarketDustDevnetTest`](server/service/src/test/java/lunadust/server/forge/MarketDustDevnetTest.java).

### Security and ownership verification

1. **Wallet authorization.** `POST /wallet/challenge` stores a message that names the account, a nonce and an expiry. The player signs it in any Wallet Standard wallet, and `POST /wallet/link` verifies the Ed25519 signature against the stored message. A challenge works once, belongs to one account and expires after 5 minutes. A wallet can link to only one account (`wallet_in_use`). Source: [`Wallets`](server/service/src/main/java/lunadust/server/wallet/Wallets.java). Test: [`WalletTest`](server/service/src/test/java/lunadust/server/wallet/WalletTest.java).
2. **Transaction verification.** For every deposit, purchase, burn and LD deposit, the server rebuilds the instructions it expects. It accepts a signature only when the `finalized` transaction succeeded and matches those instructions exactly. The account calling the API must also be the linked wallet named in them.
3. **Custody validation.** Every action reads the current on-chain owner first.
   - Listing and depositing require that the caller's wallet holds the asset (`wallet_not_holder`).
   - A deposit requires the asset to sit at its deposit address (`deposit_not_finalized`).
   - A locked item cannot be equipped, traded or embarked.
4. **Replay protection.**
   - Withdrawals require an `Idempotency-Key`, and their asset addresses are deterministic.
   - A deposit is recorded once, and each conversion burn signature is unique.
   - Each LD deposit quote carries its own Memo and accepts a single signature.
5. **Reconciliation and asset locking.** Each run reports any of these mismatches:
   - an asset that is missing;
   - a deposited asset that is not at its deposit address;
   - a wallet balance that differs from the finalized intents;
   - an intent that never landed.

   A mismatch writes a `chain.reconciliation_alert` audit row. While the latest run reports a mismatch, the weapon bridge refuses withdrawals, deposits and listings with `bridge_reconciliation`. While a weapon is withdrawn, reconciliation adopts the holder it observes as the expected owner, so trading between wallets is not an error. Reconciliation never changes gameplay state. Test: [`ChainReconcilerTest`](server/service/src/test/java/lunadust/server/chain/ChainReconcilerTest.java).

No keypair is stored in the repository. The devnet authority, the treasury and the attestation key are configured outside the code. No security audit has been performed.

### Phase 13: ecosystem integration

**Portable weapon ownership.**
- The withdraw, transfer, deposit and reconcile lifecycle above is the Phase 13 ownership model.
- Phase 13 made reconciliation follow withdrawn assets across wallets and added the `bridge_reconciliation` freeze.
- A weapon keeps its instance ID, template and wear across a round trip.
- Evidence: [P13_OWNERSHIP.md](docs/planning/phases/evidence/P13_OWNERSHIP.md).

**Guild-funded crafting orders.**
1. A guild (one account) or a player creates an order with `POST /sanctuary/orders/v1`: an item, a quantity and a price in LD. Each account can have up to 10 open orders.
2. The price moves from the funder's ledger account into `system:crafting-order-escrow`. **This escrow is an account in the game's double-entry ledger, not on-chain escrow.**
3. A supplier accepts the order and delivers matching gear from their Forge inventory. The supplier needs no wallet.
4. On delivery, the supplier receives the price minus a 2.5 % fee and a 2.5 % burn. If the order is not filled within 72 hours, or is cancelled, the funder is refunded.
5. Each step posts under an idempotent ledger key, and the LD market bridge reserve report counts the escrow as a liability.

The Sanctuary market has an **Orders** tab. Source: [`CraftingOrders`](server/service/src/main/java/lunadust/server/forge/CraftingOrders.java). Test: [`CraftingOrderApiTest`](server/service/src/test/java/lunadust/server/forge/CraftingOrderApiTest.java). Evidence: [P13_FUNDED_ORDERS.md](docs/planning/phases/evidence/P13_FUNDED_ORDERS.md).

**External ecosystem API.** [Ecosystem contract v1](contracts/ecosystem/v1/README.md) ([schema](contracts/ecosystem/v1/schema.json)) lets outside tools work with Luna Dust without access to the game database.

| Access | Endpoints | Purpose |
|---|---|---|
| Public, no account | `GET /integrations/v1/public/orders`, `/settlements?after=<cursor>`, `/assets/{asset}`, `/attestation-key` | Open crafting orders, a settlement event feed (`order.settled`, `order.refunded`) read by cursor, the ownership record of a withdrawn weapon, and the server's public key |
| Integration key (`X-Integration-Key`) | `POST /integrations/v1/orders`, `POST /integrations/v1/orders/{id}/cancel` | Fund and cancel orders on behalf of the key's owner. Each key has a spending limit (`integration_limit`) and can cancel only its own orders. |
| Signed-in owner | `/integrations/v1/keys` | Create, list and revoke keys. A revoked or unknown key gets a 401. |

- **Attestations:** order receipts, asset ownership records and settlement events carry Ed25519 attestations. The envelope holds the exact signed payload string, so a verifier never re-serializes JSON. Public payloads omit internal account IDs. Source: [`Attestations`](server/service/src/main/java/lunadust/server/forge/Attestations.java), [`IntegrationController`](server/service/src/main/java/lunadust/server/forge/IntegrationController.java).
- **Example integration:** [`guild-order-bot.mjs`](tools/integrations/guild-order-bot.mjs) is a standalone Node process that shares no code with the server. It funds an order with a key, follows the public feed and verifies every signature. [`IntegrationApiTest`](server/service/src/test/java/lunadust/server/forge/IntegrationApiTest.java) runs it against a live server. In that run, a wallet-free supplier fills the order and the bot verifies the signed settlement. Evidence: [P13_INTEGRATION.md](docs/planning/phases/evidence/P13_INTEGRATION.md).

Expansion beyond Phase 13 is **on hold** until a 14-day devnet measurement window meets the thresholds in the [phase plan](docs/planning/phases/P13_SOLANA_ECOSYSTEM_EXPANSION.md).

### On-chain and off-chain responsibilities

| Solana devnet | Game server |
|---|---|
| Weapon assets (Metaplex Core) and their owners | Combat, exploration and expedition rules |
| Wallet-to-wallet transfers and marketplace sales (payments, royalty, fee, burn) | Inventory, equipment, wear and item locks |
| tLD and test LD balances, deposits, withdrawals and burns (Token-2022) | Crafting, the Forge and crafting orders with ledger escrow |
| Devnet SOL payouts for burned tLD | The double-entry LD ledger, rewards, fees and settlement |
| Finalized transaction records | Transaction verification, reconciliation, attestations and the audit log |

Gameplay stays on the server so that it remains fast, deterministic and playable without a wallet. The server can also refuse invalid actions before they happen. Solana provides ownership and transfers that players and outside tools can verify on their own. The game reads the chain to verify it, and never waits on it to play.

Luna Dust targets Solana devnet for its hackathon build. It does not claim production readiness, a mainnet deployment or a security audit. Real-value trading and new tokens stay behind separate approval gates.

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
| [ARCHITECTURE_DECISIONS_TO_RESOLVE.md](docs/planning/ARCHITECTURE_DECISIONS_TO_RESOLVE.md) | Open architecture decisions ADR-01…12 (rules boundary, client language, contracts, persistence, Solana simulation) |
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
